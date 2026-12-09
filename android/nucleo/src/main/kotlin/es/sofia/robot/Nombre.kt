package es.sofia.robot

import kotlin.math.exp
import kotlin.math.max

/** Parecido de lo último que se ha oído con el nombre del robot, de 0 a 1. */
interface PuntuaNombre {
    val umbral: Float
    fun puntuar(trama: ShortArray): Float
}

/** El mismo detector que usa el PC: características de openWakeWord y el clasificador entrenado para «Sofía». */
class Nombre(private val mel: Red, private val incrustaciones: Red, private val modelo: ModeloNombre) : PuntuaNombre {
    override val umbral get() = modelo.umbral
    private var crudo = FloatArray(0)
    private var espectro = FloatArray(FILAS * BANDAS) { 1f }
    private val ventana = FloatArray(ENTRADAS)
    private var vistas = 0

    override fun puntuar(trama: ShortArray): Float {
        require(trama.size == Audio.TRAMA)
        val x = crudo + FloatArray(trama.size) { trama[it].toFloat() }          // sin normalizar: así se entrenó
        crudo = x.copyOfRange(max(0, x.size - SOLAPE), x.size)
        val nuevo = mel.ejecutar(mapOf("input" to Tensor(x, longArrayOf(1, x.size.toLong()))))[0].datos
        val todo = espectro + FloatArray(nuevo.size) { nuevo[it] / 10f + 2f }
        espectro = todo.copyOfRange(todo.size - FILAS * BANDAS, todo.size)
        val e = incrustaciones.ejecutar(mapOf("input_1" to Tensor(espectro, longArrayOf(1, FILAS.toLong(), BANDAS.toLong(), 1))))[0].datos
        ventana.copyInto(ventana, 0, e.size)
        e.copyInto(ventana, ventana.size - e.size)
        return if (++vistas <= CALENTAMIENTO) 0f else clasificar()
    }

    /** Pasa el silencio inicial que necesita para dar puntuaciones fiables. */
    fun calentar() = repeat(CALENTAMIENTO) { puntuar(ShortArray(Audio.TRAMA)) }

    private fun clasificar(): Float {
        val capa = modelo.b1.copyOf()
        for (i in 0 until ENTRADAS) {
            val v = ventana[i]
            for (j in 0 until OCULTAS) capa[j] += v * modelo.w1[i * OCULTAS + j]
        }
        var s = modelo.b2
        for (j in 0 until OCULTAS) s += max(capa[j], 0f) * modelo.w2[j]
        return 1f / (1f + exp(-s.coerceIn(-30f, 30f)))
    }

    companion object {
        const val ENTRADAS = 16 * 96
        const val OCULTAS = 128
        private const val FILAS = 76
        private const val BANDAS = 32
        private const val SOLAPE = 480
        private const val CALENTAMIENTO = 20
    }
}
