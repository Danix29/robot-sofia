package es.sofia.robot

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Lo que calcula Sofía en el PC (herramientas/vectores.py). */
object Oro {
    fun bytes(nombre: String): ByteArray = checkNotNull(javaClass.getResourceAsStream("/oro/$nombre")) { "falta oro/$nombre" }.use { it.readBytes() }
    fun json(nombre: String): JsonObject = Json.parseToJsonElement(bytes(nombre).decodeToString()).jsonObject
    fun pcm(nombre: String): ShortArray {
        val b = ByteBuffer.wrap(bytes("$nombre.pcm")).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        return ShortArray(b.remaining()).also { b.get(it) }
    }
    fun tramas(nombre: String): List<ShortArray> = pcm(nombre).let { x -> (0 until x.size / Audio.TRAMA).map { x.copyOfRange(it * Audio.TRAMA, (it + 1) * Audio.TRAMA) } }
}
