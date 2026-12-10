package es.sofia.robot

import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Una cara en la imagen de 320 x 240, en píxeles. Solo dónde está: nunca de quién es. */
class Cara(val x: Float, val y: Float, val ancho: Float, val puntos: Float)

class Caras(private val red: Red) : AutoCloseable {
    private val entrada = FloatArray(3 * ANCHO * ALTO)

    fun buscar(rgb: ByteArray): List<Cara> {
        require(rgb.size == entrada.size)
        for (i in 0 until ANCHO * ALTO) for (c in 0..2) entrada[c * ANCHO * ALTO + i] = ((rgb[i * 3 + c].toInt() and 0xFF) - 127) / 128f
        val (puntos, cajas) = red.ejecutar(mapOf("input" to Tensor(entrada, longArrayOf(1, 3, ALTO.toLong(), ANCHO.toLong()))))
        val candidatas = (0 until puntos.datos.size / 2).filter { puntos.datos[it * 2 + 1] > UMBRAL }.sortedByDescending { puntos.datos[it * 2 + 1] }
        val buenas = mutableListOf<Int>()
        for (i in candidatas) if (buenas.none { solape(cajas.datos, i, it) > SOLAPE }) buenas += i
        return buenas.map { i ->
            val b = cajas.datos
            Cara((b[i * 4] + b[i * 4 + 2]) / 2 * ANCHO, (b[i * 4 + 1] + b[i * 4 + 3]) / 2 * ALTO, (b[i * 4 + 2] - b[i * 4]) * ANCHO, puntos.datos[i * 2 + 1])
        }
    }

    private fun solape(b: FloatArray, i: Int, j: Int): Float {
        val w = min(b[i * 4 + 2], b[j * 4 + 2]) - max(b[i * 4], b[j * 4])
        val h = min(b[i * 4 + 3], b[j * 4 + 3]) - max(b[i * 4 + 1], b[j * 4 + 1])
        if (w <= 0 || h <= 0) return 0f
        fun area(k: Int) = abs((b[k * 4 + 2] - b[k * 4]) * (b[k * 4 + 3] - b[k * 4 + 1]))
        return w * h / (area(i) + area(j) - w * h)
    }

    /** Suelta la sesión ONNX (memoria nativa que el recolector de Java no ve). */
    override fun close() = red.close()

    companion object {
        const val ANCHO = 320
        const val ALTO = 240

        /**
         * Pasa una imagen RGBA_8888 de la cámara a los 320 x 240 x 3 que pide la red, sin crear ningún Bitmap.
         * Respeta el relleno de cada fila ([filaBytes]) y escoge el píxel más cercano si el tamaño no es 320 x 240.
         * False, sin tocar [destino], si las medidas no cuadran con el buffer.
         */
        fun desdeRgba(imagen: ByteBuffer, ancho: Int, alto: Int, filaBytes: Int, pixelBytes: Int, destino: ByteArray): Boolean {
            if (ancho <= 0 || alto <= 0 || pixelBytes != 4 || filaBytes < ancho * 4 || destino.size != ANCHO * ALTO * 3) return false
            if (imagen.limit() < (alto - 1).toLong() * filaBytes + ancho * 4L) return false
            var k = 0
            for (j in 0 until ALTO) {
                val fila = (j * alto / ALTO) * filaBytes
                for (i in 0 until ANCHO) {
                    val p = fila + (i * ancho / ANCHO) * 4
                    destino[k] = imagen.get(p); destino[k + 1] = imagen.get(p + 1); destino[k + 2] = imagen.get(p + 2)
                    k += 3
                }
            }
            return true
        }
        private const val UMBRAL = 0.7f
        private const val SOLAPE = 0.5f
    }
}

/**
 * A quién mirar. Se queda con la persona más cercana y no salta a otra sin motivo.
 * [ladoCamara]: 1 si la cámara queda a la derecha de la pantalla, -1 a la izquierda, 0 en el centro.
 */
class Mirada(private val ladoCamara: Int) {
    private var actual: Cara? = null
    private var vistaMs = 0L
    private var rivalDesde = -1L

    /** Hacia dónde mirar, de -1 a 1 (derecha y abajo positivos), o null si no hay nadie. */
    fun actualizar(caras: List<Cara>, ahoraMs: Long): Pair<Float, Float>? {
        val previa = actual
        val misma = previa?.let { p -> caras.minByOrNull { hypot(it.x - p.x, it.y - p.y) }?.takeIf { hypot(it.x - p.x, it.y - p.y) < 1.5f * p.ancho } }
        val mayor = caras.maxByOrNull { it.ancho }
        when {
            misma == null -> {
                rivalDesde = -1
                if (mayor != null && (previa == null || ahoraMs - vistaMs > CAMBIO_MS)) actual = mayor
            }
            mayor !== misma && mayor!!.ancho >= 1.3f * misma.ancho -> {
                if (rivalDesde < 0) rivalDesde = ahoraMs
                actual = if (ahoraMs - rivalDesde >= CAMBIO_MS) mayor.also { rivalDesde = -1 } else misma
            }
            else -> { actual = misma; rivalDesde = -1 }
        }
        if (actual !== previa || misma != null) vistaMs = ahoraMs
        if (ahoraMs - vistaMs > OLVIDO_MS) actual = null
        return actual?.let(::haciaDonde)
    }

    private fun haciaDonde(c: Cara): Pair<Float, Float> {
        val x = c.x - ladoCamara * c.ancho * CM_CAMARA / CM_CARA
        return (1 - x / (Caras.ANCHO / 2f)).coerceIn(-1f, 1f) to (c.y / (Caras.ALTO / 2f) - 1).coerceIn(-1f, 1f)
    }

    private companion object {
        const val CAMBIO_MS = 1000L
        const val OLVIDO_MS = 3000L
        const val CM_CAMARA = 8f                              // del centro de la pantalla a la cámara
        const val CM_CARA = 15f
    }
}
