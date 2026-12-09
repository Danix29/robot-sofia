package es.sofia.robot

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import java.net.URLDecoder
import kotlin.math.abs

/** Lo que el móvil cambia en el robot a través del PC. Null: no se toca. */
data class Ajustes(val microfono: Boolean? = null, val camara: Boolean? = null, val brillo: String? = null, val actualizar: Boolean = false)

private val BRILLOS = linkedMapOf("bajo" to 0.15f, "medio" to 0.4f, "alto" to 0.7f, "max" to 1f)

/** Valor de brillo de la pantalla para un nombre del móvil (-1 es automático), o null si no existe. */
fun brilloDe(nombre: String): Float? = if (nombre == "auto") -1f else BRILLOS[nombre]

/** El nombre más parecido a un brillo guardado, para enseñarlo en el móvil. */
fun nombreBrillo(valor: Float): String = if (valor < 0) "auto" else BRILLOS.minBy { abs(it.value - valor) }.key

/** Un mensaje `settings` del PC; lo que no es del tipo esperado se ignora. */
fun leerAjustes(m: JsonObject): Ajustes {
    fun si(clave: String) = (m[clave] as? JsonPrimitive)?.takeUnless { it.isString }?.booleanOrNull
    val brillo = (m["brightness"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { brilloDe(it) != null }
    return Ajustes(si("mic"), si("camera"), brillo, si("update") == true)
}

/** Lo que trae el QR de emparejar del PC: dirección, huella del certificado y código de un solo uso. */
data class DatosQr(val url: String, val huella: String, val codigo: String)

private val HUELLA = Regex("""[0-9A-Fa-f]{2}(:[0-9A-Fa-f]{2}){31}""")

private fun valeComoDireccion(url: String) = runCatching { java.net.URI(url).let { !it.host.isNullOrBlank() && it.port in -1..65535 } }.getOrDefault(false)

/** El QR `sofia://emparejar?u=…&h=…&c=…`, o null si no es un QR de Sofía bien formado. */
fun leerQr(texto: String): DatosQr? {
    val prefijo = "sofia://emparejar?"
    if (!texto.startsWith(prefijo)) return null
    val campos = texto.removePrefix(prefijo).split("&").mapNotNull { par ->
        val i = par.indexOf('='); if (i <= 0) null else par.substring(0, i) to runCatching { URLDecoder.decode(par.substring(i + 1), Charsets.UTF_8) }.getOrNull()
    }.toMap()
    val url = campos["u"]?.takeIf { it.startsWith("https://") && valeComoDireccion(it) } ?: return null
    val huella = campos["h"]?.takeIf { HUELLA.matches(it) } ?: return null
    val codigo = campos["c"]?.takeIf { it.length == 6 && it.all(Char::isDigit) } ?: return null
    return DatosQr(url, huella.uppercase(), codigo)
}
