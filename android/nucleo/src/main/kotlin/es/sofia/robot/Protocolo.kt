package es.sofia.robot

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.nio.ByteBuffer
import java.nio.ByteOrder

object Audio {
    const val HZ = 16000
    const val TRAMA = 1280
}

enum class TipoAudio(val codigo: Int) { CAPTURA(1), REPRODUCIR(2) }

class ErrorProtocolo(mensaje: String) : Exception(mensaje)

class TramaAudio(val tipo: TipoAudio, val meta: JsonObject, val pcm: ShortArray)

/** Lo que se dicen el satélite y el cerebro. Espejo de `pipeline/satellite_protocol.py`. */
object Protocolo {
    const val MAX_AUDIO = 3 * 1024 * 1024
    private const val CABECERA = 3
    private const val MAX_META = 0xFFFF
    private val CONTROLES = setOf("hello", "barge_in", "wake", "played", "health", "welcome", "stop", "speaking", "listen", "resume", "model", "settings")

    fun empaquetar(tipo: TipoAudio, meta: JsonObject, pcm: ShortArray): ByteArray {
        val json = meta.toString().encodeToByteArray()
        if (json.size > MAX_META) throw ErrorProtocolo("metadatos demasiado grandes")
        if (pcm.size * 2 > MAX_AUDIO) throw ErrorProtocolo("audio demasiado grande")
        val b = ByteBuffer.allocate(CABECERA + json.size + pcm.size * 2)
        b.put(tipo.codigo.toByte()).putShort(json.size.toShort()).put(json)
        b.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(pcm)
        return b.array()
    }

    fun desempaquetar(trama: ByteArray): TramaAudio {
        if (trama.size < CABECERA || trama.size > MAX_AUDIO + MAX_META + CABECERA) throw ErrorProtocolo("tamaño de trama incorrecto")
        val tipo = TipoAudio.entries.find { it.codigo == trama[0].toInt() } ?: throw ErrorProtocolo("tipo de audio desconocido")
        val inicio = CABECERA + (ByteBuffer.wrap(trama, 1, 2).short.toInt() and MAX_META)
        if (inicio > trama.size) throw ErrorProtocolo("metadatos cortados")
        val meta = objeto(trama.decodeToString(CABECERA, inicio))
        if ((trama.size - inicio) % 2 != 0) throw ErrorProtocolo("número impar de bytes de audio")
        val voz = ByteBuffer.wrap(trama, inicio, trama.size - inicio).slice().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        return TramaAudio(tipo, meta, ShortArray(voz.remaining()).also { voz.get(it) })
    }

    fun control(tipo: String, vararg campos: Pair<String, JsonElement>): String {
        if (tipo !in CONTROLES) throw ErrorProtocolo("control desconocido: $tipo")
        return JsonObject(linkedMapOf<String, JsonElement>("t" to JsonPrimitive(tipo)) + campos).toString()
    }

    fun leerControl(texto: String): JsonObject {
        val m = objeto(texto)
        val t = m["t"] as? JsonPrimitive
        if (t == null || !t.isString || t.content !in CONTROLES) throw ErrorProtocolo("control desconocido")
        return m
    }

    private fun objeto(texto: String): JsonObject = try {
        Json.parseToJsonElement(texto) as? JsonObject ?: throw ErrorProtocolo("no es un objeto JSON")
    } catch (e: SerializationException) {
        throw ErrorProtocolo("no es JSON: ${e.message?.take(80)}")
    }
}
