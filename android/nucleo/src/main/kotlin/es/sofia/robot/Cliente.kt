package es.sofia.robot

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.io.IOException
import java.net.InetSocketAddress
import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.X509TrustManager

class ErrorEmparejar(mensaje: String) : Exception(mensaje)

@Serializable
data class Identidad(val url: String, val clave: String, val habitacion: String, val huella: String)

/** Lo que pasa con el cerebro, en el orden en que pasa. */
sealed interface Suceso {
    class Conectado(val modeloNombre: ByteArray, val modeloVoz: ByteArray) : Suceso
    data object SinCerebro : Suceso
    data object Revocado : Suceso
    data object HuellaCambiada : Suceso                       // el PC presenta otro certificado
    class Frase(val id: Int, val hz: Int, val pcm: ShortArray) : Suceso
    data object Callar : Suceso
    data class Hablando(val si: Boolean) : Suceso
    data object Escucha : Suceso
    data object Sigue : Suceso
    data class Ajustes(val ajustes: es.sofia.robot.Ajustes) : Suceso    // el móvil cambia algo a través del PC
}

/** Mantiene la conexión con el cerebro y la recupera si se cae. [sucesos] admite un solo oyente y no pierde ninguno. */
class Cliente(private val id: Identidad, private val alcance: CoroutineScope, private val esperar: suspend (Long) -> Unit = { delay(it) }) : Cerebro {
    private val canal = Channel<Suceso>(Channel.UNLIMITED)
    val sucesos: Flow<Suceso> = canal.receiveAsFlow()

    /** La huella de la clave del PC en la última conexión aceptada: si se emparejó con la del certificado (antes de la 0.7), se guarda esta. */
    @Volatile var claveVista: String? = null
        private set
    private val http = clienteHttp(id.huella) { claveVista = it }
    private val modelos = mutableMapOf<String, Pair<Long, ByteArray>>()
    @Volatile private var conexion: WebSocket? = null
    private var tarea: Job? = null

    fun arrancar() {
        if (tarea?.isActive != true) tarea = alcance.launch(Dispatchers.IO) { mantener() }
    }

    fun parar() {
        tarea?.cancel()
        conexion?.close(NORMAL, null)
        conexion = null
        http.dispatcher.executorService.shutdown()               // sus hilos y conexiones no se quedan vivos tras cambiar de PC
        http.connectionPool.evictAll()
    }

    override fun enviarCaptura(pcm: ShortArray, puntos: Float, finNombre: Int, verificar: Boolean): Boolean {
        val meta = buildJsonObject { put("score", puntos); put("trigger_end", finNombre); put("verify", verificar) }
        return conexion?.send(Protocolo.empaquetar(TipoAudio.CAPTURA, meta, pcm).toByteString()) ?: false
    }

    override fun avisar(tipo: String, vararg campos: Pair<String, JsonElement>) {
        conexion?.send(Protocolo.control(tipo, *campos))
    }

    private suspend fun mantener() {
        var intento = 0
        while (true) {
            val fin = try {
                sesion { intento = 0 }
            } catch (_: IOException) {
                Fin.CAIDA
            }
            conexion = null
            if (fin == Fin.REVOCADO) { canal.send(Suceso.Revocado); return }
            if (fin == Fin.HUELLA) { canal.send(Suceso.HuellaCambiada); return }
            canal.send(Suceso.SinCerebro)
            esperar(PAUSAS_MS[intento.coerceAtMost(PAUSAS_MS.lastIndex)])
            intento++
        }
    }

    private enum class Fin { CAIDA, REVOCADO, HUELLA }

    private sealed interface Llega {
        class Texto(val t: String) : Llega
        class Datos(val b: ByteString) : Llega
        class Cierre(val codigo: Int) : Llega
    }

    /** Una conexión, de principio a fin. */
    private suspend fun sesion(alConectar: () -> Unit): Fin {
        val llega = Channel<Llega>(Channel.UNLIMITED)
        val ws = http.newWebSocket(peticion("/satellite").build(), object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) { llega.trySend(Llega.Texto(text)) }
            override fun onMessage(webSocket: WebSocket, bytes: ByteString) { llega.trySend(Llega.Datos(bytes)) }
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(NORMAL, null); llega.trySend(Llega.Cierre(code)) }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) { llega.trySend(Llega.Cierre(if (t.esHuellaDistinta()) HUELLA else response?.code ?: 0)) }
        })
        try {
            ws.send(Protocolo.control("hello", "room" to JsonPrimitive(id.habitacion), "name" to JsonPrimitive(id.habitacion), "version" to JsonPrimitive(1)))
            val hola = withTimeoutOrNull(BIENVENIDA_MS) { bienvenida(llega) } ?: return Fin.CAIDA
            if (hola is Llega.Cierre) return finDe(hola.codigo)
            conexion = ws                                   // antes de avisar: quien reciba Conectado ya puede enviar
            traerModelos(Protocolo.leerControl((hola as Llega.Texto).t))
            alConectar()
            for (m in llega) when (m) {
                is Llega.Cierre -> return finDe(m.codigo)
                is Llega.Texto -> sinBasura { control(Protocolo.leerControl(m.t)) }
                is Llega.Datos -> sinBasura { audio(Protocolo.desempaquetar(m.b.toByteArray())) }
            }
            return Fin.CAIDA
        } catch (_: ErrorProtocolo) {
            return Fin.CAIDA
        } finally {
            ws.cancel()
        }
    }

    private suspend fun bienvenida(llega: Channel<Llega>): Llega {
        while (true) {
            val m = llega.receive()
            if (m is Llega.Cierre || m is Llega.Texto && runCatching { Protocolo.leerControl(m.t).texto("t") == "welcome" }.getOrDefault(false)) return m
        }
    }

    private fun finDe(codigo: Int) = when (codigo) {
        in NO_AUTORIZADO -> Fin.REVOCADO
        HUELLA -> Fin.HUELLA
        else -> Fin.CAIDA
    }

    private suspend fun traerModelos(hola: JsonObject) {
        val nombre = modelo("wake", hola.numero("wake_stamp"))
        canal.send(Suceso.Conectado(nombre, modelo("vad", hola.numero("vad_stamp"))))
    }

    private suspend fun modelo(cual: String, sello: Long): ByteArray {
        modelos[cual]?.let { (s, b) -> if (s == sello) return b }
        val datos = withContext(Dispatchers.IO) {
            http.newCall(peticion("/satellite/model/$cual").build()).execute().use { r ->
                if (!r.isSuccessful) throw IOException("modelo $cual: ${r.code}")
                r.body.bytes()
            }
        }
        modelos[cual] = sello to datos
        return datos
    }

    private suspend fun control(m: JsonObject) {
        when (m.texto("t")) {
            "speaking" -> canal.send(Suceso.Hablando((m["on"] as? JsonPrimitive)?.booleanOrNull ?: false))
            "stop" -> canal.send(Suceso.Callar)
            "listen" -> canal.send(Suceso.Escucha)
            "resume" -> canal.send(Suceso.Sigue)
            "settings" -> canal.send(Suceso.Ajustes(leerAjustes(m)))
            "model" -> canal.send(Suceso.Conectado(modelo("wake", m.numero("wake_stamp")), modelos.getValue("vad").second))
        }
    }

    private suspend fun audio(t: TramaAudio) {
        if (t.tipo == TipoAudio.REPRODUCIR) canal.send(Suceso.Frase(t.meta.numero("id").toInt(), (t.meta["rate"] as? JsonPrimitive)?.intOrNull ?: 22050, t.pcm))
    }

    /** Un mensaje que no se entiende se ignora: no merece cortar la conexión. */
    private suspend fun sinBasura(f: suspend () -> Unit) = try { f() } catch (_: ErrorProtocolo) { }

    private fun peticion(ruta: String) = Request.Builder().url(id.url + ruta).header("Authorization", "Bearer ${id.clave}")

    companion object {
        private const val NORMAL = 1000
        private const val LATIDO_S = 5L                         // un PC dormido no avisa: se nota en dos latidos
        private const val HUELLA = -1                          // no es un código del servidor: lo pone este cliente
        private const val BIENVENIDA_MS = 10_000L
        private val PAUSAS_MS = longArrayOf(1000, 2000, 5000, 10_000, 30_000)
        private val NO_AUTORIZADO = setOf(401, 403, 4403)
        private val JSON = "application/json".toMediaType()

        /** Huella SHA-256 de la clave pública (SPKI) que presenta esa dirección. No envía ningún dato. */
        suspend fun huella(url: String): String = withContext(Dispatchers.IO) {
            val u = direccion(url)
            try {
                val visto = arrayOfNulls<X509Certificate>(1)
                val fabrica = contexto(object : Confianza() { override fun comprobar(c: X509Certificate) { visto[0] = c } }).socketFactory
                (fabrica.createSocket() as SSLSocket).use { s ->
                    s.soTimeout = 8000
                    s.connect(InetSocketAddress(u.host, if (u.port > 0) u.port else 443), 8000)
                    s.startHandshake()
                }
                huellaClave(checkNotNull(visto[0]))
            } catch (_: IOException) {
                throw ErrorEmparejar("No encuentro el PC en esa dirección")
            }
        }

        /**
         * Empareja con el PC. Por defecto como lo hace el robot (`satellite` de una habitación). La app del S23 (lote 4B) usa
         * `kind = "phone"`, `client = "app"`: el PC le da su token en la respuesta, como a un satélite, en vez de una cookie.
         */
        suspend fun emparejar(url: String, pin: String, habitacion: String, huella: String, kind: String = "satellite",
                              client: String? = null, etiqueta: String = "robot $habitacion"): Identidad = withContext(Dispatchers.IO) {
            direccion(url)
            val base = url.trimEnd('/')
            val cuerpo = buildJsonObject {
                put("pin", pin); put("kind", kind); put("room", habitacion); put("label", etiqueta)
                if (client != null) put("client", client)
            }
            val (codigo, texto) = try {
                clienteHttp(huella).newCall(Request.Builder().url("$base/api/pair").post(cuerpo.toString().encodeToByteArray().toRequestBody(JSON)).build()).execute().use { it.code to it.body.string() }
            } catch (_: IOException) {
                throw ErrorEmparejar("No he podido conectar con el PC, o su huella no coincide")
            }
            val r = try { Json.parseToJsonElement(texto) as? JsonObject } catch (_: SerializationException) { null }
            val error = r?.texto("error")
            when {
                error == "pin" -> throw ErrorEmparejar("El código no es correcto")
                error == "closed" -> throw ErrorEmparejar("El emparejamiento está cerrado: ábrelo en el PC")
                codigo != 200 -> throw ErrorEmparejar("El PC ha rechazado el emparejamiento ($codigo)")
            }
            Identidad(base, r?.texto("token") ?: throw ErrorEmparejar("El PC ha contestado algo que no entiendo"), r.texto("room") ?: habitacion, huella)
        }

        private fun direccion(url: String): URI {
            val u = runCatching { URI(url.trim()) }.getOrNull()
            if (u?.scheme != "https" || u.host == null || u.port !in -1..65535) throw ErrorEmparejar("La dirección debe ser como https://192.168.1.10:8766")
            return u
        }

        private fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString(":") { "%02X".format(it) }

        /** Lo que se fija: la clave pública del PC (en Java, `publicKey.encoded` es exactamente el SubjectPublicKeyInfo en DER). */
        fun huellaClave(c: X509Certificate) = sha(c.publicKey.encoded)

        /** La huella del certificado entero: la que guardaban los robots emparejados antes de la 0.7. */
        private fun huellaCertificado(c: X509Certificate) = sha(c.encoded)

        private abstract class Confianza : X509TrustManager {
            abstract fun comprobar(c: X509Certificate)
            override fun checkServerTrusted(chain: Array<out X509Certificate>, authType: String) = comprobar(chain[0])
            override fun checkClientTrusted(chain: Array<out X509Certificate>, authType: String) = throw CertificateException("no se admiten clientes")
            override fun getAcceptedIssuers() = emptyArray<X509Certificate>()
        }

        private fun contexto(c: X509TrustManager) = SSLContext.getInstance("TLS").apply { init(null, arrayOf(c), SecureRandom()) }

        /**
         * El certificado del PC es suyo, sin autoridad: lo único que vale es que traiga la clave que se emparejó. Así un certificado
         * renovado (otra IP, Tailscale) sigue valiendo. Se acepta también la huella del certificado entero, la de antes de la 0.7.
         */
        /** Un cliente HTTP que solo habla con el PC de esa huella (lo usa el envío de notificaciones del S23, lote 4B). */
        internal fun clienteFijado(huella: String): OkHttpClient = clienteHttp(huella)

        private fun clienteHttp(huella: String, alAceptar: (String) -> Unit = {}): OkHttpClient {
            val confianza = object : Confianza() {
                override fun comprobar(c: X509Certificate) {
                    val clave = huellaClave(c)
                    if (huella.isEmpty() || !(clave.equals(huella, ignoreCase = true) || huellaCertificado(c).equals(huella, ignoreCase = true))) throw HuellaDistinta()
                    alAceptar(clave)
                }
            }
            return OkHttpClient.Builder().sslSocketFactory(contexto(confianza).socketFactory, confianza).hostnameVerifier { _, _ -> true }
                .followRedirects(false).connectTimeout(8, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).pingInterval(LATIDO_S, TimeUnit.SECONDS).build()
        }
    }
}

/** El PC contesta, pero con otro certificado: no se puede saber si es el mismo PC reinstalado o un impostor. */
private class HuellaDistinta : CertificateException("la huella del PC no coincide")

private fun Throwable.esHuellaDistinta(): Boolean = generateSequence(this) { it.cause }.take(10).any { it is HuellaDistinta }

private fun JsonObject.texto(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull
private fun JsonObject.numero(k: String) = (this[k] as? JsonPrimitive)?.longOrNull ?: 0L
