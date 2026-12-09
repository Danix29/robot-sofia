package es.sofia.robot

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt

enum class Modo { ESPERA, GRABANDO, PENSANDO, HABLANDO, SIN_MICROFONO }

class Captura(val pcm: ShortArray, val puntos: Float, val finNombre: Int, val verificar: Boolean)

/**
 * Decide cuándo grabar, cuándo enviar y cuándo interrumpir. Se puede llamar desde cualquier hilo:
 * los avisos salen siempre sin el cerrojo puesto, para que nadie se quede esperando a nadie.
 */
class Oyente(
    private val nombre: PuntuaNombre,
    private val nombrePropio: PuntuaNombre,
    private val nuevoCorte: (esperaInicio: Double) -> Corte,
    private val reloj: () -> Long,
    private val alCapturar: (Captura) -> Boolean,
    private val alDespertar: () -> Unit,
    private val alInterrumpir: () -> Unit,
) {
    private val cerrojo = Any()
    private val anteriores = ArrayDeque<ShortArray>()
    private val picos = ArrayDeque<Int>()                    // lo más fuerte de cada una de las últimas tramas
    private var corte: Corte? = null
    private var despertado: Captura? = null                 // lo oído hasta el nombre; null si se ha tocado
    private var pensandoDesde: Long? = null
    private var habla = false
    private var hayMicrofono = true
    private var quiereEscuchar = false
    private var yaInterrumpida = false
    private var frasesSinRevisar = 0
    private var diceSuNombre = false

    private val modoActual = MutableStateFlow(Modo.ESPERA)
    val modo: StateFlow<Modo> = modoActual
    private val nivelActual = MutableStateFlow(0f)
    val nivel: StateFlow<Float> = nivelActual

    /** Hace cambios con el cerrojo y, ya sin él, da el aviso que devuelvan. */
    private inline fun cambiar(f: () -> (() -> Unit)?) {
        val aviso = synchronized(cerrojo) { f().also { actualizar() } }
        aviso?.invoke()
    }

    private fun actualizar() {
        if (quiereEscuchar && hayMicrofono && !habla && pensandoDesde == null && corte == null) empezar(ESPERA_TOQUE, null)
        modoActual.value = when {
            !hayMicrofono -> Modo.SIN_MICROFONO
            habla -> Modo.HABLANDO
            corte != null -> Modo.GRABANDO
            pensandoDesde != null -> Modo.PENSANDO
            else -> Modo.ESPERA
        }
    }

    private fun empezar(espera: Double, conNombre: Captura?) {
        quiereEscuchar = false
        despertado = conNombre
        corte = nuevoCorte(espera)
        anteriores.clear()
    }

    /** Una trama de 80 ms del micrófono. El detector las oye todas, también en pausa, para no perder el hilo. */
    fun trama(t: ShortArray) = cambiar {
        nivelActual.value = sqrt(t.sumOf { it.toDouble() * it } / max(1, t.size)).toFloat() / 32768f
        picos += t.maxOf { abs(it.toInt()) }
        if (picos.size > TRAMAS_ANTERIORES) picos.removeFirst()
        val oido = nombre.puntuar(t)
        val puntos = if (picos.max() < PICO_MINIMO) 0f else oido  // en un silencio casi digital el detector se equivoca
        pensandoDesde?.let { if (!habla && reloj() - it >= SIN_RESPUESTA_MS) pensandoDesde = null }
        val c = corte
        when {
            habla -> interrumpirPorVoz(puntos)
            c != null -> if (c.alimentar(t.aFloat())) terminar() else null
            pensandoDesde != null -> null
            else -> despertar(t, puntos)
        }
    }

    private fun despertar(t: ShortArray, puntos: Float): (() -> Unit)? {
        anteriores += t
        if (anteriores.size > TRAMAS_ANTERIORES) anteriores.removeFirst()
        if (puntos < nombre.umbral) return null
        val previo = unir(anteriores)
        empezar(ESPERA_NOMBRE, Captura(previo, puntos, previo.size, true))
        return alDespertar
    }

    private fun interrumpirPorVoz(puntos: Float): (() -> Unit)? {
        if (puntos < max(nombre.umbral, UMBRAL_HABLANDO)) { yaInterrumpida = false; return null }
        if (yaInterrumpida || frasesSinRevisar > 0 || diceSuNombre) return null
        yaInterrumpida = true
        return alInterrumpir
    }

    private fun terminar(): (() -> Unit)? {
        val dicho = corte?.audio()?.aPcm() ?: return null
        val d = despertado
        corte = null
        despertado = null
        val captura = if (d == null) Captura(dicho, 1f, 0, false) else Captura(d.pcm + dicho, d.puntos, d.finNombre, true)
        if (captura.pcm.size < MINIMO) return null           // el cerebro la rechazaría sin contestar
        pensandoDesde = reloj()
        return { if (!alCapturar(captura)) seguir() }
    }

    /** El botón: calla si habla, termina si graba y, si no, empieza a grabar. */
    fun tocar() = cambiar {
        when {
            habla -> alInterrumpir
            !hayMicrofono -> null
            corte != null -> terminar()
            pensandoDesde != null -> null
            else -> { empezar(ESPERA_TOQUE, null); null }
        }
    }

    /** El cerebro ha hecho una pregunta: grabar en cuanto acabe de hablar. */
    fun escuchar() = cambiar { quiereEscuchar = true; null }

    /** Suena, o deja de sonar, su voz. */
    fun hablando(si: Boolean) = cambiar {
        if (si) { corte = null; despertado = null }
        if (habla && !si) { diceSuNombre = false; yaInterrumpida = false; anteriores.clear(); if (pensandoDesde != null) pensandoDesde = reloj() }
        habla = si
        null
    }

    /** El cerebro ha terminado el turno. */
    fun seguir() = cambiar { pensandoDesde = null; null }

    fun microfono(ok: Boolean) = cambiar {
        if (!ok) { corte = null; despertado = null; anteriores.clear() }
        hayMicrofono = ok
        null
    }

    /**
     * Mira si una frase que va a sonar contiene su nombre, para no interrumpirse sola. Devuelve el trabajo pesado,
     * que conviene hacer en segundo plano: hasta que acabe, la voz no interrumpe (el toque sí).
     */
    fun vozPropia(pcm: ShortArray, hz: Int): () -> Unit {
        synchronized(cerrojo) { frasesSinRevisar++ }
        return {
            val si = try { a16k(pcm, hz).any { nombrePropio.puntuar(it) >= nombrePropio.umbral } } finally { synchronized(cerrojo) { frasesSinRevisar-- } }
            if (si) synchronized(cerrojo) { diceSuNombre = true }
        }
    }

    private fun a16k(pcm: ShortArray, hz: Int): List<ShortArray> {
        val n = (pcm.size.toLong() * Audio.HZ / hz).toInt()
        val paso = hz.toDouble() / Audio.HZ
        return List(ceil(n / Audio.TRAMA.toDouble()).toInt()) { k ->
            ShortArray(Audio.TRAMA) { i ->
                val p = (k * Audio.TRAMA + i) * paso
                val a = p.toInt()
                if (a + 1 >= pcm.size) pcm.getOrElse(a) { 0 } else (pcm[a] + (pcm[a + 1] - pcm[a]) * (p - a)).toInt().toShort()
            }
        }
    }

    private fun unir(l: Collection<ShortArray>): ShortArray {
        val r = ShortArray(l.sumOf { it.size })
        var i = 0
        for (t in l) { t.copyInto(r, i); i += t.size }
        return r
    }

    private companion object {
        const val TRAMAS_ANTERIORES = 20                     // 1,6 s
        const val PICO_MINIMO = 40                           // sobre 32.768: muy por debajo de una voz lejana
        const val ESPERA_NOMBRE = 1.2
        const val ESPERA_TOQUE = 5.0
        const val UMBRAL_HABLANDO = 0.9f
        const val MINIMO = Audio.HZ / 2
        const val SIN_RESPUESTA_MS = 90_000L
    }
}
