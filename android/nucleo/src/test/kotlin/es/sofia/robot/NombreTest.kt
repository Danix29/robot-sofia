package es.sofia.robot

import kotlinx.serialization.json.float
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class NombreTest {
    private fun nombre() = Nombre(RedOnnx(Oro.bytes("melspectrogram.onnx")), RedOnnx(Oro.bytes("embedding_model.onnx")), Npz.leerNombre(Oro.bytes("wake_sofia.npz")))

    @Test fun `lee el modelo entrenado en el PC`() {
        val m = Npz.leerNombre(Oro.bytes("wake_sofia.npz"))
        assertEquals(0.5f, m.umbral)
        assertEquals(1536 * 128, m.w1.size)
        assertEquals(128, m.b1.size)
        assertEquals(128, m.w2.size)
        assertEquals(-0.045672927f, m.b2, 1e-7f)
    }

    @Test fun `un modelo roto se rechaza`() {
        val b = Oro.bytes("wake_sofia.npz")
        assertFailsWith<ErrorProtocolo> { Npz.leerNombre(b.copyOf(b.size / 2)) }
        assertFailsWith<ErrorProtocolo> { Npz.leerNombre(ByteArray(0)) }
        assertFailsWith<ErrorProtocolo> { Npz.leerNombre("no es un zip".encodeToByteArray()) }
    }

    @Test fun `puntua igual que el PC`() {
        for (f in listOf("frase1", "frase2")) {
            val esperado = Oro.json("nombre.json").getValue(f).jsonArray.map { it.jsonPrimitive.float }
            val n = nombre()
            Oro.tramas(f).forEachIndexed { i, t -> assertEquals(esperado[i], n.puntuar(t), 0.02f, "$f, trama $i") }
        }
    }

    @Test fun `oye su nombre y no lo confunde con otra orden`() {
        assertTrue(nombre().let { n -> Oro.tramas("frase1").maxOf { n.puntuar(it) } } > 0.9f)
        assertTrue(nombre().let { n -> Oro.tramas("frase2").maxOf { n.puntuar(it) } } < 0.1f)
    }

    @Test fun `ya caliente puntua desde la primera trama`() {
        val n = nombre().apply { calentar() }
        assertTrue(Oro.tramas("frase1").drop(10).maxOf { n.puntuar(it) } > 0.5f)
    }
}
