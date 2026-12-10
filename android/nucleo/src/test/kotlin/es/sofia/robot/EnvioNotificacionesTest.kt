package es.sofia.robot

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** Lote 4B: el envío del S23 a POST /api/movil/notificaciones (lote 4A), con la clave del PC fijada y el token Bearer. */
class EnvioNotificacionesTest {
    private val certificado = HeldCertificate.Builder().addSubjectAlternativeName("otro-nombre").build()
    private val servidor = MockWebServer().apply {
        useHttps(HandshakeCertificates.Builder().heldCertificate(certificado).build().sslSocketFactory())
        start()
    }
    private val url = "https://127.0.0.1:${servidor.port}"
    private val huella = MessageDigest.getInstance("SHA-256").digest(certificado.certificate.publicKey.encoded).joinToString(":") { "%02X".format(it) }
    private val lote = listOf(Notificacion("whatsapp", "k1", "Ana", "Ana", "¿Cenamos?", 1_800_000_000.5, true),
                              Notificacion("discord", "k2", "Luis", "#clase", "Examen", 1_800_000_001.0, false))

    @AfterTest fun cerrar() = servidor.close()

    private fun responde(codigo: Int, cuerpo: String = "") = servidor.enqueue(MockResponse.Builder().code(codigo).body(cuerpo).build())
    private fun enviar(h: String = huella) = runBlocking { withTimeout(10_000) { EnvioNotificaciones(url, "token-s23", h).enviar(lote) } }

    @Test fun `envia el lote con su token y el formato del servidor`() {
        responde(200, """{"ok": true, "saved": 2}""")
        assertEquals(ResultadoEnvio.Enviado(2), enviar())
        val p = servidor.takeRequest(1, TimeUnit.SECONDS)!!
        assertEquals("/api/movil/notificaciones", p.url.encodedPath)
        assertEquals("Bearer token-s23", p.headers["Authorization"])
        val items = (Json.parseToJsonElement(p.body!!.utf8()) as JsonObject)["items"]!!.jsonArray
        assertEquals(2, items.size)
        val a = items[0].jsonObject
        assertEquals(setOf("source", "external_key", "sender", "conversation", "body", "ts", "can_reply"), a.keys)
        assertEquals("whatsapp", a["source"]!!.jsonPrimitive.content)
        assertEquals("true", a["can_reply"]!!.jsonPrimitive.content)
    }

    @Test fun `cada respuesta del servidor dice que hacer`() {
        responde(403); assertEquals(ResultadoEnvio.SinPermiso, enviar())
        responde(429); assertEquals(ResultadoEnvio.Despacio, enviar())
        responde(500); assertIs<ResultadoEnvio.Fallo>(enviar())
        responde(200, "no es json"); assertIs<ResultadoEnvio.Fallo>(enviar())
    }

    @Test fun `con otra huella no sale nada`() {
        val falsa = "AA:" + huella.drop(3)
        assertIs<ResultadoEnvio.Fallo>(enviar(falsa))
        assertNull(servidor.takeRequest(300, TimeUnit.MILLISECONDS), "ni el token ni los mensajes llegan a un impostor")
    }

    @Test fun `un lote vacio no llama al servidor`() {
        assertEquals(ResultadoEnvio.Enviado(0), runBlocking { EnvioNotificaciones(url, "t", huella).enviar(emptyList()) })
        assertEquals(0, servidor.requestCount)
    }
}
