package es.sofia.robot

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/** Qué ha pasado con un envío y qué debe hacer el puente después. */
sealed interface ResultadoEnvio {
    /** El PC los tiene: se quitan de la cola. */
    data class Enviado(val guardados: Int) : ResultadoEnvio
    /** 403: este móvil no tiene «Puede leer mensajes» en el panel del PC (o ya no está emparejado). No insistir. */
    data object SinPermiso : ResultadoEnvio
    /** 429: demasiado seguido. Esperar. */
    data object Despacio : ResultadoEnvio
    /** Sin red, PC apagado, huella distinta o una respuesta rara: se queda en la cola y se reintenta más tarde. */
    data class Fallo(val motivo: String) : ResultadoEnvio
}

/**
 * Lote 4B: el S23 manda las notificaciones filtradas a `POST /api/movil/notificaciones` (lote 4A) con su token `Bearer`, por
 * HTTPS y solo al PC cuya clave se fijó al emparejar: con otra huella la conexión se corta antes de enviar nada.
 */
class EnvioNotificaciones(private val url: String, private val token: String, private val huella: String) {
    suspend fun enviar(lote: List<Notificacion>): ResultadoEnvio = withContext(Dispatchers.IO) {
        if (lote.isEmpty()) return@withContext ResultadoEnvio.Enviado(0)
        val cuerpo = buildJsonObject { put("items", json.encodeToJsonElement(ListSerializer(Notificacion.serializer()), lote)) }
        val peticion = Request.Builder().url(url.trimEnd('/') + "/api/movil/notificaciones").header("Authorization", "Bearer $token")
            .post(cuerpo.toString().encodeToByteArray().toRequestBody(JSON)).build()
        try {
            Cliente.clienteFijado(huella).newCall(peticion).execute().use { r ->
                when (r.code) {
                    200 -> {
                        val datos = try { json.parseToJsonElement(r.body.string()) as? JsonObject } catch (_: SerializationException) { null }
                        val guardados = (datos?.get("saved") as? JsonPrimitive)?.intOrNull
                        if (guardados == null) ResultadoEnvio.Fallo("respuesta rara del PC") else ResultadoEnvio.Enviado(guardados)
                    }
                    401, 403 -> ResultadoEnvio.SinPermiso
                    429 -> ResultadoEnvio.Despacio
                    else -> ResultadoEnvio.Fallo("el PC ha contestado ${r.code}")
                }
            }
        } catch (e: IOException) {
            ResultadoEnvio.Fallo(e.message ?: "sin conexión con el PC")
        }
    }

    private companion object {
        val json = Json { encodeDefaults = true }
        val JSON = "application/json".toMediaType()
    }
}
