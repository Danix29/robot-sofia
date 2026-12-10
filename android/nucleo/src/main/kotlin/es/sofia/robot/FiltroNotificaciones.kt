package es.sofia.robot

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.Normalizer

/*
 * Lote 4B: qué notificaciones del S23 pueden salir hacia Sofía. Kotlin puro (sin Android), para probarlo todo en la JVM.
 *
 * La lista negra de fábrica (bancos, pagos, SMS, autenticadores, gestores de contraseñas, salud) gana SIEMPRE, también sobre
 * una app que alguien haya metido en la lista blanca. Los códigos (OTP) se descartan aquí, en el móvil: nunca salen.
 */

/** Lo que el puente lee de una notificación de Android (lo rellena la app; aquí no hay tipos de Android). */
data class AvisoAndroid(
    val paquete: String,
    val clave: String,                 // StatusBarNotification.key
    val titulo: String,                // remitente (o EXTRA_TITLE)
    val conversacion: String,          // EXTRA_CONVERSATION_TITLE (grupos)
    val texto: String,
    val momentoMs: Long,
    val enCurso: Boolean,
    val categoria: String?,
    val puedeResponder: Boolean,
)

/** Lo que viaja a POST /api/movil/notificaciones (los nombres son los del servidor, lote 4A). */
@Serializable
data class Notificacion(
    val source: String,
    @SerialName("external_key") val externalKey: String,
    val sender: String,
    val conversation: String,
    val body: String,
    val ts: Double,                    // segundos
    @SerialName("can_reply") val canReply: Boolean,
)

/** Una app de la lista blanca: su fuente para el servidor, su nombre para los ajustes y si viene activada. */
data class AppAdmitida(val paquete: String, val fuente: String, val nombre: String, val porDefecto: Boolean)

val CATALOGO: List<AppAdmitida> = listOf(
    AppAdmitida("com.whatsapp", "whatsapp", "WhatsApp", true),
    AppAdmitida("com.discord", "discord", "Discord", true),
    AppAdmitida("com.google.android.gm", "mail", "Gmail", true),
    AppAdmitida("com.microsoft.office.outlook", "mail", "Outlook", true),
    AppAdmitida("org.telegram.messenger", "other", "Telegram", false),
    AppAdmitida("com.instagram.android", "other", "Instagram", false),
    AppAdmitida("com.twitter.android", "other", "X", false),
)

val PAQUETES_POR_DEFECTO: Set<String> = CATALOGO.filter { it.porDefecto }.map { it.paquete }.toSet()

/** Paquetes exactos o prefijos (`x.*`) que nunca salen del móvil. No se pueden quitar desde los ajustes ni desde el PC. */
private val LISTA_NEGRA = listOf(
    // banca y pagos
    "com.bbva.*", "es.bancosantander.*", "es.lacaixa.*", "com.ing.*", "es.openbank.*", "net.inverline.bancosabadell.*",
    "com.revolut.*", "es.imaginbank.*", "com.google.android.apps.walletnfcrel", "com.paypal.*", "com.bizum.*",
    // SMS
    "com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms",
    // autenticadores y gestores de contraseñas
    "com.google.android.apps.authenticator2", "com.authy.authy", "com.azure.authenticator", "com.okta.*", "com.duosecurity.*",
    "com.x8bit.bitwarden", "com.onepassword.*", "keepass2android.*", "com.samsung.android.samsungpass", "com.dashlane",
    // salud
    "com.sec.android.app.shealth", "com.google.android.apps.fitness", "com.google.android.apps.healthdata",
)
private val SUBCADENAS_NEGRAS = listOf("bank", "banco", "wallet", "authenticator", "keepass", "bitwarden", "1password", "samsungpass")

fun bloqueadaDeFabrica(paquete: String): Boolean {
    val p = paquete.lowercase()
    return LISTA_NEGRA.any { regla -> if (regla.endsWith(".*")) p == regla.dropLast(2) || p.startsWith(regla.dropLast(1)) else p == regla } ||
        SUBCADENAS_NEGRAS.any { it in p }
}

private fun plano(texto: String): String =
    Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

private val PALABRAS_CODIGO = Regex("""\b(?:codigo|otp|verificacion|verification code|security code|clave temporal|pin|one[- ]time|passcode)\b""")
private val NUMERO_CODIGO = Regex("""(?<![\d.,])\d{4,8}(?![\d.,])""")
private val NO_ES_CODIGO = Regex("""\bcodigo postal\b""")

/** Un código de verificación: una palabra que lo dice Y un número de 4 a 8 cifras (la misma regla que el servidor, lote 4A). */
fun pareceCodigo(texto: String): Boolean {
    val t = plano(texto)
    return PALABRAS_CODIGO.containsMatchIn(t) && NUMERO_CODIGO.containsMatchIn(t) && !NO_ES_CODIGO.containsMatchIn(t)
}

/** Categorías de Android que no son mensajes de una persona. */
private val CATEGORIAS_FUERA = setOf("call", "alarm", "progress", "service", "transport", "sys", "navigation", "stopwatch",
    "missed_call", "location_sharing", "status", "err")

const val MAX_CUERPO = 4000
const val VENTANA_RAFAGA_MS = 3000L

class FiltroNotificaciones(private val activas: Set<String> = PAQUETES_POR_DEFECTO, private val reloj: () -> Long = System::currentTimeMillis) {
    private val vistos = LinkedHashMap<String, Long>()

    /** La notificación lista para enviar, o null si no debe salir del móvil. */
    @Synchronized
    fun admitir(a: AvisoAndroid): Notificacion? {
        if (bloqueadaDeFabrica(a.paquete) || a.paquete !in activas) return null
        if (a.enCurso || (a.categoria != null && a.categoria in CATEGORIAS_FUERA)) return null
        val cuerpo = a.texto.trim().take(MAX_CUERPO)
        if (cuerpo.isEmpty() || pareceCodigo(cuerpo)) return null
        val app = CATALOGO.firstOrNull { it.paquete == a.paquete }
        val n = Notificacion(app?.fuente ?: "other", a.clave.take(200), a.titulo.trim().ifEmpty { app?.nombre ?: a.paquete }.take(120),
            a.conversacion.trim().take(120), cuerpo, a.momentoMs / 1000.0, a.puedeResponder)
        val ahora = reloj()
        vistos.entries.removeIf { ahora - it.value > VENTANA_RAFAGA_MS }
        val firma = listOf(n.source, n.externalKey, n.sender, n.conversation, n.body).joinToString("\u0000")
        if (firma in vistos) return null                           // la misma, otra vez al momento (Android la repite al agrupar)
        vistos[firma] = ahora
        return n
    }
}
