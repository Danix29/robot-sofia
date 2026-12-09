package es.sofia.robot

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ProtocoloTest {
    private val oro = Oro.json("protocolo.json")
    private val pcm = shortArrayOf(0, 1, -1, 32767, -32768)
    private fun oro(clave: String) = Base64.getDecoder().decode(oro.getValue(clave).jsonPrimitive.content)

    @Test fun `la trama es identica byte a byte a la de Python`() {
        val meta = buildJsonObject { put("score", 0.75); put("trigger_end", 25600); put("verify", true) }
        assertContentEquals(oro("captura"), Protocolo.empaquetar(TipoAudio.CAPTURA, meta, pcm))
    }

    @Test fun `una trama de Python se lee igual`() {
        val t = Protocolo.desempaquetar(oro("reproducir"))
        assertEquals(TipoAudio.REPRODUCIR, t.tipo)
        assertEquals(7, t.meta.getValue("id").jsonPrimitive.int)
        assertEquals(22050, t.meta.getValue("rate").jsonPrimitive.int)
        assertContentEquals(pcm, t.pcm)
    }

    @Test fun `las tramas rotas se rechazan`() {
        for (hex in listOf("", "01", "0900027b7d", "0100ff7b7d", "010003616263", "0100027b7d01", "0100025b5d"))
            assertFailsWith<ErrorProtocolo>("trama $hex") { Protocolo.desempaquetar(hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()) }
    }

    @Test fun `no se empaqueta un audio desmedido`() {
        assertFailsWith<ErrorProtocolo> { Protocolo.empaquetar(TipoAudio.CAPTURA, buildJsonObject { }, ShortArray(Protocolo.MAX_AUDIO / 2 + 1)) }
    }

    @Test fun `conoce los mismos controles que el cerebro`() {
        for (c in oro.getValue("controles").jsonArray) {
            val tipo = c.jsonPrimitive.content
            assertEquals(tipo, Protocolo.leerControl(Protocolo.control(tipo)).getValue("t").jsonPrimitive.content)
        }
        assertEquals("""{"t":"played","id":3}""", Protocolo.control("played", "id" to JsonPrimitive(3)))
    }

    @Test fun `un control desconocido se rechaza`() {
        for (t in listOf("""{"t":"borra_todo"}""", "[]", "hola", "{}", """{"t":5}""")) assertFailsWith<ErrorProtocolo>(t) { Protocolo.leerControl(t) }
        assertFailsWith<ErrorProtocolo> { Protocolo.control("borra_todo") }
    }
}
