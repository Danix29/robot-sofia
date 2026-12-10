package es.sofia.robot

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/** Lo que el robot puede decirle al cerebro. */
interface Cerebro {
    fun enviarCaptura(pcm: ShortArray, puntos: Float, finNombre: Int, verificar: Boolean): Boolean
    fun avisar(tipo: String, vararg campos: Pair<String, JsonElement>)
}

/** Los detectores que se montan con los modelos que manda el cerebro. */
/** Lo que necesita el oyente. [alCerrar] suelta lo que es solo suyo (el VAD de esta conexión). */
class Oidos(val nombre: PuntuaNombre, val nombrePropio: PuntuaNombre, private val alCerrar: () -> Unit = {}, val nuevoCorte: (Double) -> Corte) : AutoCloseable {
    override fun close() = alCerrar()
}

/**
 * Une el cerebro, la escucha, la voz y la cara. [suceso] se llama siempre desde el mismo sitio y en orden;
 * el resto, desde cualquier hilo. [revisor] debe hacer los trabajos de uno en uno.
 */
class Director(
    private val cerebro: Cerebro,
    salida: Salida,
    private val alcance: CoroutineScope,
    private val crearOidos: (Suceso.Conectado) -> Oidos,
    private val reloj: () -> Long,
    private val revisor: CoroutineContext = EmptyCoroutineContext,
    private val alOlvidar: (Suceso) -> Unit,
) {
    /** Quien aplica los ajustes que manda el móvil (el servicio de Android). */
    @Volatile var alAjustes: (Ajustes) -> Unit = {}
    private val altavoz = Altavoz(salida, alcance, ::terminada, ::suena)
    private val cerrojo = Any()
    private var modelos: Suceso.Conectado? = null
    @Volatile private var oyente: Oyente? = null
    private var oidos: Oidos? = null
    private val cerrojoOido = Any()                               // el micrófono no usa unos oídos mientras se sueltan
    @Volatile private var conectado = false
    @Volatile private var roto = false
    @Volatile private var hayMicrofono = true
    @Volatile private var dormido = false
    @Volatile private var cerebroHabla = false
    @Volatile private var altavozSuena = false
    @Volatile private var preguntaConBoton = false             // y todavía sin ninguna respuesta
    @Volatile private var confusaHasta = 0L

    private val gestoActual = MutableStateFlow(Gesto.SIN_CEREBRO)
    val gesto: StateFlow<Gesto> = gestoActual
    val modo: Modo get() = oyente?.modo?.value ?: Modo.ESPERA
    @Volatile var reconexiones = -1
        private set
    @Volatile var nombres = 0
        private set

    fun nivel(): Float = if (altavozSuena) altavoz.nivel.value else oyente?.nivel?.value ?: 0f

    fun suceso(s: Suceso) {
        when (s) {
            is Suceso.Conectado -> conectar(s)
            Suceso.SinCerebro -> desconectar()
            Suceso.Revocado, Suceso.HuellaCambiada -> { desconectar(); alOlvidar(s) }
            is Suceso.Hablando -> { cerebroHabla = s.si; avisarVoz() }
            is Suceso.Frase -> decir(s)
            Suceso.Callar -> altavoz.callar()
            Suceso.Escucha -> oyente?.escuchar()
            Suceso.Sigue -> seguir()
            is Suceso.Ajustes -> alAjustes(s.ajustes)
        }
        refrescar()
    }

    private fun conectar(s: Suceso.Conectado) {
        val antes = modelos
        if (oyente == null || antes == null || antes.modeloNombre !== s.modeloNombre || antes.modeloVoz !== s.modeloVoz) {
            val nuevos = try { crearOidos(s) } catch (_: Exception) { null }
            val nuevo = nuevos?.let { o ->
                try { Oyente(o.nombre, o.nombrePropio, o.nuevoCorte, reloj, ::capturada, ::despierta, ::interrumpida).also { it.microfono(hayMicrofono) } }
                catch (_: Exception) { o.close(); null }
            }
            soltarOidos(if (nuevo != null) nuevos else null, nuevo)
            roto = nuevo == null
            modelos = s
        }
        if (!conectado) reconexiones++
        conectado = true
    }

    private fun desconectar() {
        conectado = false
        cerebroHabla = false
        preguntaConBoton = false
        altavoz.callar()
        avisarVoz()
        oyente?.seguir()
    }

    private fun decir(f: Suceso.Frase) {
        preguntaConBoton = false
        oyente?.vozPropia(f.pcm, f.hz)?.let { revisar -> alcance.launch(revisor) { revisar() } }
        altavoz.encolar(f.id, f.pcm, f.hz)
    }

    private fun seguir() {
        cerebroHabla = false
        avisarVoz()
        if (preguntaConBoton) {                               // le hablaste con el botón y no ha dicho nada
            preguntaConBoton = false
            confusaHasta = reloj() + CONFUSA_MS
            alcance.launch { delay(CONFUSA_MS); refrescar() }
        }
        oyente?.seguir()
    }

    fun trama(t: ShortArray) { synchronized(cerrojoOido) { oyente?.trama(t) }; refrescar() }

    /** Cambia los oídos y suelta los anteriores cuando ya nadie los usa (sus sesiones ONNX son memoria nativa). */
    private fun soltarOidos(nuevos: Oidos?, nuevo: Oyente?) {
        val viejos = synchronized(cerrojoOido) { oidos.also { oidos = nuevos; oyente = nuevo } }
        viejos?.close()
    }

    /** Al cambiar de PC o cerrar el servicio: suelta los oídos actuales. */
    fun cerrar() { soltarOidos(null, null); modelos = null }
    fun tocar() { oyente?.tocar(); refrescar() }
    fun microfono(ok: Boolean) { hayMicrofono = ok; oyente?.microfono(ok); refrescar() }
    fun dormir(si: Boolean) { dormido = si; refrescar() }

    private fun capturada(c: Captura): Boolean {
        preguntaConBoton = !c.verificar
        return cerebro.enviarCaptura(c.pcm, c.puntos, c.finNombre, c.verificar).also { if (!it) preguntaConBoton = false }
    }

    private fun despierta() { nombres++; cerebro.avisar("wake") }

    private fun interrumpida() {
        cerebroHabla = false
        altavoz.callar()
        avisarVoz()
        cerebro.avisar("barge_in")
        refrescar()
    }

    private fun terminada(id: Int) = cerebro.avisar("played", "id" to JsonPrimitive(id))
    private fun suena(si: Boolean) { altavozSuena = si; avisarVoz(); refrescar() }
    private fun avisarVoz() { oyente?.hablando(altavozSuena || cerebroHabla) }

    private fun refrescar() = synchronized(cerrojo) {
        gestoActual.value = when {
            !conectado -> Gesto.SIN_CEREBRO
            roto -> Gesto.FALLO
            !hayMicrofono -> Gesto.SIN_MICROFONO
            else -> when (modo) {
                Modo.SIN_MICROFONO -> Gesto.SIN_MICROFONO
                Modo.HABLANDO -> Gesto.HABLA
                Modo.GRABANDO -> Gesto.ESCUCHA
                Modo.PENSANDO -> Gesto.PIENSA
                Modo.ESPERA -> if (reloj() < confusaHasta) Gesto.NO_ENTIENDE else if (dormido) Gesto.DORMIDO else Gesto.TRANQUILO
            }
        }
    }

    private companion object { const val CONFUSA_MS = 1500L }
}
