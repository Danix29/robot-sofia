package es.sofia.robot

import kotlinx.serialization.json.float
import kotlinx.serialization.json.jsonPrimitive
import javax.imageio.ImageIO
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CarasTest {
    private val caras = Caras(RedOnnx(Oro.bytes("caras.onnx")))
    private fun rgb(): ByteArray { val i = ImageIO.read(Oro.bytes("cara.png").inputStream()); return ByteArray(320 * 240 * 3) { (i.getRGB(it / 3 % 320, it / 3 / 320) shr (16 - it % 3 * 8)).toByte() } }

    @Test fun `encuentra la cara donde la encuentra Python`() {
        val oro = Oro.json("cara.json").mapValues { it.value.jsonPrimitive.float }
        val c = caras.buscar(rgb()).single()
        assertTrue(hypot(c.x - oro.getValue("x"), c.y - oro.getValue("y")) < 5, "centro ${c.x},${c.y}"); assertEquals(oro.getValue("ancho"), c.ancho, 5f); assertTrue(c.puntos > 0.9f)
    }

    @Test fun `en una pared gris no ve a nadie`() = assertTrue(caras.buscar(ByteArray(320 * 240 * 3) { 120 }).isEmpty())

    private fun cara(x: Float, ancho: Float = 40f, y: Float = 120f) = Cara(x, y, ancho, 0.9f)

    @Test fun `mira al lado correcto`() {
        val izquierdaDeLaImagen = assertNotNull(Mirada(0).actualizar(listOf(cara(20f, y = 20f)), 0))
        assertTrue(izquierdaDeLaImagen.first > 0.8f, "quien sale a la izquierda de la foto está a la derecha de la pantalla"); assertTrue(izquierdaDeLaImagen.second < -0.8f)
        assertEquals(0f, Mirada(0).actualizar(listOf(cara(160f)), 0)!!.first, 0.01f)
    }

    @Test fun `corrige que la camara este a un lado`() {
        // Con la cámara a la derecha de la pantalla, quien está delante del centro sale desplazado a la derecha de la foto.
        assertEquals(0f, Mirada(1).actualizar(listOf(cara(160f + 40f * 8 / 15)), 0)!!.first, 0.01f)
        assertEquals(0f, Mirada(-1).actualizar(listOf(cara(160f - 40f * 8 / 15)), 0)!!.first, 0.01f)
    }

    @Test fun `elige a la persona mas cercana y no va saltando`() {
        val m = Mirada(0); val a = cara(60f, 50f); fun ve(x: Float) = 1 - x / 160
        assertEquals(ve(60f), m.actualizar(listOf(cara(260f, 40f), a), 0)!!.first, 0.01f)
        assertEquals(ve(60f), m.actualizar(listOf(cara(260f, 60f), a), 200)!!.first, 0.01f)            // algo más ancha: no basta
        assertEquals(ve(60f), m.actualizar(listOf(cara(260f, 70f), a), 400)!!.first, 0.01f)            // 40 % más ancha, pero acaba de llegar
        assertEquals(ve(60f), m.actualizar(listOf(cara(260f, 70f), a), 1300)!!.first, 0.01f)
        assertEquals(ve(260f), m.actualizar(listOf(cara(260f, 70f), a), 1500)!!.first, 0.01f)
    }

    @Test fun `sigue a la misma persona aunque se mueva`() {
        val m = Mirada(0); m.actualizar(listOf(cara(60f, 50f), cara(260f, 52f * 0.9f)), 0)
        assertEquals(1 - 80f / 160, m.actualizar(listOf(cara(260f, 55f), cara(80f, 50f)), 200)!!.first, 0.01f)
    }

    @Test fun `si se va, espera 3 segundos antes de olvidarla`() {
        val m = Mirada(0); val v = m.actualizar(listOf(cara(60f)), 0)
        assertEquals(v, m.actualizar(emptyList(), 2900)); assertNull(m.actualizar(emptyList(), 3100)); assertNull(Mirada(0).actualizar(emptyList(), 0))
    }
}
