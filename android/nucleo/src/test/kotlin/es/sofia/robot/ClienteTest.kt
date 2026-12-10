package es.sofia.robot

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.security.MessageDigest
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ClienteTest {
    private val certificado = HeldCertificate.Builder().addSubjectAlternativeName("otro-nombre").build()
    private val servidor = MockWebServer().apply {
        useHttps(HandshakeCertificates.Builder().heldCertificate(certificado).build().sslSocketFactory())
        start()
    }
    private val url = "https://127.0.0.1:${servidor.port}"
    private val huella = MessageDigest.getInstance("SHA-256").digest(certificado.certificate.publicKey.encoded).joinToString(":") { "%02X".format(it) }   // la de la clave (SPKI)
    private val huellaVieja = MessageDigest.getInstance("SHA-256").digest(certificado.certificate.encoded).joinToString(":") { "%02X".format(it) }   // la del certificado, de antes de la 0.7
    private val alcance = CoroutineScope(Dispatchers.Default)
    private val recibidos = CopyOnWriteArrayList<String>()
    private val esperas = CopyOnWriteArrayList<Long>()

    @AfterTest fun cerrar() { alcance.cancel(); servidor.close() }

    private fun cliente(id: Identidad = Identidad(url, "clave-secreta", "mesa", huella)) =
        Cliente(id, alcance) { ms -> esperas += ms; if (esperas.size >= 6) awaitCancellation() }

    private fun respuesta(codigo: Int, cuerpo: String = "") = MockResponse.Builder().code(codigo).body(cuerpo).build()

    /** Un cerebro que da la bienvenida y después hace lo que diga la prueba. */
    private fun cerebro(sello: Int = 5, despues: (WebSocket) -> Unit = {}) = MockResponse.Builder().webSocketUpgrade(object : WebSocketListener() {
        override fun onMessage(webSocket: WebSocket, text: String) {
            recibidos += text
            if ("hello" in text) { webSocket.send("""{"t":"welcome","ok":true,"wake_stamp":$sello,"vad_stamp":$sello,"ready":true}"""); despues(webSocket) }
        }
        override fun onMessage(webSocket: WebSocket, bytes: ByteString) { recibidos += "audio ${bytes.size}" }
        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = Unit
        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(code, null) }
    }).build()

    private fun enCola(vararg r: MockResponse) = r.forEach(servidor::enqueue)
    private fun <T> antesDe(s: Int = 10, f: suspend () -> T): T = runBlocking { withTimeout(s * 1000L) { f() } }

    @Test fun `obtiene la huella del certificado sin pedir nada`() {
        assertEquals(huella, antesDe { Cliente.huella(url) })
        assertEquals(0, servidor.requestCount)
    }

    @Test fun `empareja con el codigo y guarda la clave`() {
        enCola(respuesta(200, """{"ok":true,"token":"abc","room":"mesa"}"""))
        assertEquals(Identidad(url, "abc", "mesa", huella), antesDe { Cliente.emparejar("$url/", "123456", "mesa", huella) })
        val p = servidor.takeRequest(1, TimeUnit.SECONDS)!!
        assertEquals("/api/pair", p.url.encodedPath)
        assertTrue(p.headers["Content-Type"]!!.startsWith("application/json"))
        assertEquals("""{"pin":"123456","kind":"satellite","room":"mesa","label":"robot mesa"}""", p.body!!.utf8())
    }

    @Test fun `la app del movil se empareja como phone y recibe su token`() {
        enCola(respuesta(200, """{"ok":true,"token":"tok-app","name":"Sofía"}"""))
        val id = antesDe { Cliente.emparejar(url, "654321", "", huella, kind = "phone", client = "app", etiqueta = "S23") }
        assertEquals(Identidad(url, "tok-app", "", huella), id)
        val p = servidor.takeRequest(1, TimeUnit.SECONDS)!!
        assertEquals("""{"pin":"654321","kind":"phone","room":"","label":"S23","client":"app"}""", p.body!!.utf8())
    }

    @Test fun `explica por que no se empareja`() {
        for ((codigo, cuerpo, texto) in listOf(
            Triple(403, """{"error":"pin"}""", "El código no es correcto"),
            Triple(409, """{"error":"closed"}""", "El emparejamiento está cerrado: ábrelo en el PC"),
            Triple(500, "vaya", "El PC ha rechazado el emparejamiento (500)"),
            Triple(200, "{}", "El PC ha contestado algo que no entiendo"))) {
            enCola(respuesta(codigo, cuerpo))
            assertEquals(texto, assertFailsWith<ErrorEmparejar> { antesDe { Cliente.emparejar(url, "1", "mesa", huella) } }.message)
        }
        assertFailsWith<ErrorEmparejar> { antesDe { Cliente.emparejar("http://127.0.0.1:1", "1", "mesa", huella) } }
    }

    @Test fun `una huella distinta corta antes de enviar el codigo o la clave`() {
        val falsa = huella.replaceFirstChar { if (it == 'A') 'B' else 'A' }
        assertFailsWith<ErrorEmparejar> { antesDe { Cliente.emparejar(url, "123456", "mesa", falsa) } }
        val c = cliente(Identidad(url, "clave-secreta", "mesa", falsa)); c.arrancar()
        assertEquals(Suceso.HuellaCambiada, antesDe { c.sucesos.first() }, "no puede distinguirlo de un impostor: hay que emparejar otra vez")
        Thread.sleep(300)
        assertEquals(0, servidor.requestCount); assertTrue(esperas.isEmpty(), "no se queda reintentando para siempre")
    }

    @Test fun `un puerto imposible se explica en vez de cerrar la app`() {
        assertFailsWith<ErrorEmparejar> { antesDe { Cliente.huella("https://127.0.0.1:87666") } }
        assertFailsWith<ErrorEmparejar> { antesDe { Cliente.emparejar("https://127.0.0.1:87666", "1", "mesa", huella) } }
    }

    /** Tapa del portátil cerrada o wifi caída: no llega ningún aviso de cierre, solo deja de contestar. */
    @Test fun `un PC que deja de contestar se nota en menos de 11 s`() {
        val cable = Cable(servidor.port)
        enCola(cerebro(), respuesta(200, "N"), respuesta(200, "V"))
        val c = cliente(Identidad("https://127.0.0.1:${cable.puerto}", "clave-secreta", "mesa", huella)); c.arrancar()
        try {
            antesDe { assertIs<Suceso.Conectado>(c.sucesos.first()) }
            cable.mudo = true
            val desde = System.nanoTime()
            assertEquals(Suceso.SinCerebro, antesDe(40) { c.sucesos.first() })
            val s = (System.nanoTime() - desde) / 1e9
            assertTrue(s < 11, "ha tardado %.1f s".format(s))
        } finally { c.parar(); cable.close() }
    }

    @Test fun `sin huella no se fia de nadie`() {
        val c = cliente(Identidad(url, "clave-secreta", "mesa", "")); c.arrancar()
        assertEquals(Suceso.HuellaCambiada, antesDe { c.sucesos.first() })
        assertEquals(0, servidor.requestCount)
    }

    @Test fun `al conectar se presenta y trae los modelos`() {
        enCola(cerebro(), respuesta(200, "NOMBRE"), respuesta(200, "VOZ"))
        val c = cliente(); c.arrancar()
        val s = assertIs<Suceso.Conectado>(antesDe { c.sucesos.first() })
        assertEquals("NOMBRE" to "VOZ", s.modeloNombre.decodeToString() to s.modeloVoz.decodeToString())
        val p = List(3) { servidor.takeRequest(1, TimeUnit.SECONDS)!! }
        assertEquals(listOf("/satellite", "/satellite/model/wake", "/satellite/model/vad"), p.map { it.url.encodedPath })
        assertTrue(p.all { it.headers["Authorization"] == "Bearer clave-secreta" })
        assertEquals("""{"t":"hello","room":"mesa","name":"mesa","version":1}""", recibidos[0])
    }

    @Test fun `al reconectar no descarga otra vez los mismos modelos`() {
        enCola(cerebro { it.close(1001, null) }, respuesta(200, "N"), respuesta(200, "V"), cerebro())
        val c = cliente(); c.arrancar()
        val s = antesDe { c.sucesos.take(3).toList() }
        assertIs<Suceso.Conectado>(s[0]); assertEquals(Suceso.SinCerebro, s[1])
        assertEquals("N", assertIs<Suceso.Conectado>(s[2]).modeloNombre.decodeToString())
        assertEquals(4, servidor.requestCount)
    }

    @Test fun `traduce lo que dice el cerebro y sobrevive a la basura`() {
        val voz = Protocolo.empaquetar(TipoAudio.REPRODUCIR, buildJsonObject { put("id", 7); put("rate", 22050) }, shortArrayOf(1, 2, 3))
        enCola(cerebro { w ->
            w.send("""{"t":"speaking","on":true}"""); w.send("basura"); w.send(byteArrayOf(9, 9).toByteString()); w.send(voz.toByteString())
            w.send("""{"t":"stop"}"""); w.send("""{"t":"listen"}"""); w.send("""{"t":"resume"}""")
        }, respuesta(200, "N"), respuesta(200, "V"))
        val c = cliente(); c.arrancar()
        val s = antesDe { c.sucesos.take(6).toList() }
        assertEquals(Suceso.Hablando(true), s[1])
        val f = assertIs<Suceso.Frase>(s[2])
        assertEquals(7 to 22050, f.id to f.hz); assertContentEquals(shortArrayOf(1, 2, 3), f.pcm)
        assertEquals(listOf(Suceso.Callar, Suceso.Escucha, Suceso.Sigue), s.drop(3))
    }

    @Test fun `envia capturas y avisos solo si hay conexion`() {
        enCola(cerebro(), respuesta(200, "N"), respuesta(200, "V"))
        val c = cliente()
        assertEquals(false, c.enviarCaptura(ShortArray(8000), 0.9f, 0, false))
        c.arrancar(); antesDe { c.sucesos.first() }
        assertEquals(true, c.enviarCaptura(ShortArray(8000), 0.9f, 0, false))
        c.avisar("played", "id" to JsonPrimitive(3))
        antesDe { while (recibidos.size < 3) kotlinx.coroutines.delay(10) }
        assertTrue(recibidos[1].startsWith("audio 160")); assertEquals("""{"t":"played","id":3}""", recibidos[2])
    }

    @Test fun `tras caerse espera cada vez mas`() {
        val c = cliente(Identidad("https://127.0.0.1:1", "k", "mesa", huella)); c.arrancar()
        antesDe(30) { while (esperas.size < 6) kotlinx.coroutines.delay(10) }
        assertEquals(listOf(1000L, 2000L, 5000L, 10000L, 30000L, 30000L), esperas.toList())
    }

    @Test fun `si lo han dado de baja no insiste`() {
        enCola(cerebro { it.close(4403, "revoked") }, respuesta(200, "N"), respuesta(200, "V"))
        val c = cliente(); c.arrancar()
        assertEquals(Suceso.Revocado, antesDe { c.sucesos.take(2).toList() }[1])
        assertTrue(esperas.isEmpty())
    }

    @Test fun `si el cerebro no acepta la clave tampoco insiste`() {
        enCola(respuesta(403))
        val c = cliente(); c.arrancar()
        assertEquals(Suceso.Revocado, antesDe { c.sucesos.first() })
        assertTrue(esperas.isEmpty())
    }

    private fun otroServidor(cert: HeldCertificate) = MockWebServer().apply { useHttps(HandshakeCertificates.Builder().heldCertificate(cert).build().sslSocketFactory()); start() }

    @Test fun `un certificado renovado con la misma clave sigue valiendo`() {
        val renovado = HeldCertificate.Builder().keyPair(certificado.keyPair).addSubjectAlternativeName("otro-nombre").build()
        otroServidor(renovado).use { s ->
            s.enqueue(cerebro()); s.enqueue(respuesta(200, "N")); s.enqueue(respuesta(200, "V"))
            val c = cliente(Identidad("https://127.0.0.1:${s.port}", "clave-secreta", "mesa", huella)); c.arrancar()
            assertIs<Suceso.Conectado>(antesDe { c.sucesos.first() })
        }
    }

    @Test fun `un certificado con otra clave sigue sin valer`() {
        otroServidor(HeldCertificate.Builder().addSubjectAlternativeName("otro-nombre").build()).use { s ->
            val c = cliente(Identidad("https://127.0.0.1:${s.port}", "clave-secreta", "mesa", huella)); c.arrancar()
            assertEquals(Suceso.HuellaCambiada, antesDe { c.sucesos.first() })
        }
    }

    @Test fun `una huella antigua del certificado se acepta y avisa de la de la clave para guardarla`() {
        enCola(cerebro(), respuesta(200, "N"), respuesta(200, "V"))
        val c = cliente(Identidad(url, "clave-secreta", "mesa", huellaVieja)); c.arrancar()
        assertIs<Suceso.Conectado>(antesDe { c.sucesos.first() })
        assertEquals(huella, c.claveVista)
    }

    @Test fun `la huella de la clave es la misma que calcula el PC`() {
        val cert = java.security.cert.CertificateFactory.getInstance("X.509").generateCertificate(Oro.bytes("hud.crt").inputStream()) as java.security.cert.X509Certificate
        assertEquals(Oro.bytes("hud.spki").decodeToString().trim(), Cliente.huellaClave(cert))
    }
}
