package es.sofia.robot

import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Lo que el robot suelta al terminar y la imagen de la cámara sin Bitmap: lo que importa en 8 h con 2 GB. */
class RecursosTest {
    private class RedContada : Red {
        var cerrada = 0
        override fun ejecutar(entradas: Map<String, Tensor>) = emptyList<Tensor>()
        override fun close() { cerrada++ }
    }

    @Test fun `al cerrar el detector de caras suelta su red`() { val r = RedContada(); Caras(r).close(); assertEquals(1, r.cerrada) }

    @Test fun `al cerrar el VAD suelta su red`() { val r = RedContada(); Vad(r).close(); assertEquals(1, r.cerrada) }

    private fun rgba(w: Int, h: Int, fila: Int): ByteBuffer {
        val b = ByteBuffer.allocate(fila * h)
        for (y in 0 until h) for (x in 0 until w) {
            val i = y * fila + x * 4
            b.put(i, x.toByte()); b.put(i + 1, y.toByte()); b.put(i + 2, 7); b.put(i + 3, -1)
        }
        return b
    }

    private fun ByteArray.pixel(x: Int, y: Int) = Triple(this[(y * 320 + x) * 3].toInt() and 0xFF, this[(y * 320 + x) * 3 + 1].toInt() and 0xFF, this[(y * 320 + x) * 3 + 2].toInt())

    @Test fun `la imagen de 640x480 se reduce a 320x240 respetando el relleno de cada fila`() {
        val rgb = ByteArray(320 * 240 * 3)
        assertTrue(Caras.desdeRgba(rgba(640, 480, 640 * 4 + 16), 640, 480, 640 * 4 + 16, 4, rgb))
        assertEquals(Triple(20, 40, 7), rgb.pixel(10, 20))
        assertEquals(Triple(638 and 0xFF, 478 and 0xFF, 7), rgb.pixel(319, 239))
    }

    @Test fun `si ya llega en 320x240 se copia tal cual`() {
        val rgb = ByteArray(320 * 240 * 3)
        assertTrue(Caras.desdeRgba(rgba(320, 240, 320 * 4), 320, 240, 320 * 4, 4, rgb))
        assertEquals(Triple(123, 45, 7), rgb.pixel(123, 45))
    }

    @Test fun `un buffer corto o medidas absurdas no rompen nada`() {
        val rgb = ByteArray(320 * 240 * 3)
        assertFalse(Caras.desdeRgba(ByteBuffer.allocate(100), 640, 480, 640 * 4, 4, rgb))
        assertFalse(Caras.desdeRgba(rgba(320, 240, 320 * 4), 0, 240, 320 * 4, 4, rgb))
        assertFalse(Caras.desdeRgba(rgba(320, 240, 320 * 4), 320, 240, 320 * 4, 3, rgb))
    }
}
