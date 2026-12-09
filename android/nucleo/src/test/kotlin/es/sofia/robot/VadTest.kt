package es.sofia.robot

import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

class VadTest {
    private fun vad() = Vad(RedOnnx(Oro.bytes("silero_vad.onnx")))

    @Test fun `da la misma probabilidad que el PC en cada trama`() {
        for (f in listOf("frase1", "frase2")) {
            val esperado = Oro.json("vad.json").getValue(f).jsonObject.getValue("probabilidades").jsonArray.map { it.jsonPrimitive.float }
            val v = vad()
            Oro.tramas(f).forEachIndexed { i, t -> assertEquals(esperado[i], v.probabilidad(t.aFloat()), 0.01f, "$f, trama $i") }
        }
    }

    @Test fun `reiniciar olvida lo anterior`() {
        val v = vad()
        val primera = Oro.tramas("frase1").map { v.probabilidad(it.aFloat()) }
        v.reiniciar()
        assertEquals(primera, Oro.tramas("frase1").map { v.probabilidad(it.aFloat()) })
    }

    @Test fun `termina la frase en la misma trama que el PC`() {
        for (f in listOf("frase1", "frase2")) {
            val oro = Oro.json("vad.json").getValue(f).jsonObject
            val c = Corte(vad())
            assertEquals(oro.getValue("fin").jsonPrimitive.int, Oro.tramas(f).indexOfFirst { c.alimentar(it.aFloat()) }, f)
            assertEquals(oro.getValue("muestras").jsonPrimitive.int, c.audio().size, f)
        }
    }
}
