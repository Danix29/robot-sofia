package es.sofia.robot

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Dónde mira la app si hay una versión nueva: la última publicada en GitHub, sin token. */
const val ULTIMA = "https://api.github.com/repos/Danix29/robot-sofia/releases/latest"

/** Una versión publicada: [apk] y [huella] son las direcciones de descarga de sus dos adjuntos. */
data class Version(val codigo: Int, val nombre: String, val apk: String, val huella: String, val tamano: Long = 0)

/** Solo se descarga de las versiones de este repositorio. */
const val DESCARGAS = "https://github.com/Danix29/robot-sofia/releases/download/"

/** Ningún APK de la app pesa tanto: lo que pase de aquí no se descarga. */
const val MAX_APK = 150_000_000L

private val json = Json { ignoreUnknownKeys = true }
private val etiqueta = Regex("""v(\d{1,7})""")
private val hex = Regex("""^\s*([0-9a-fA-F]{64})(\s|$)""")
/** El nombre que pone herramientas/publicar.ps1. Cualquier otro APK de la versión (p. ej. el de otra app) no se instala. */
private val APK_ROBOT = Regex("""^sofia-robot-[0-9A-Za-z._-]+\.apk$""")

/** La versión de la respuesta de GitHub, o null si algo no cuadra. Nunca lanza. */
fun leerVersion(texto: String): Version? = runCatching {
    val o = json.parseToJsonElement(texto) as? JsonObject ?: return null
    val tag = (o["tag_name"] as? JsonPrimitive)?.contentOrNull ?: return null
    val codigo = etiqueta.matchEntire(tag)?.groupValues?.get(1)?.toInt()?.takeIf { it in 1..1_000_000 } ?: return null
    val nombre = (o["name"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } ?: tag
    val adjuntos = (o["assets"] as? JsonArray)?.mapNotNull { a ->
        val obj = a as? JsonObject ?: return@mapNotNull null
        val n = (obj["name"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
        val url = (obj["browser_download_url"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
        val tamano = (obj["size"] as? JsonPrimitive)?.contentOrNull?.toLongOrNull() ?: 0L
        Triple(n, url, tamano)
    } ?: return null
    val apk = adjuntos.firstOrNull { APK_ROBOT.matches(it.first) } ?: return null      // solo el del robot, nunca otro APK (lote 4B)
    val huella = adjuntos.firstOrNull { it.first == apk.first + ".sha256" } ?: return null       // la huella de este APK, no de otro
    if (!apk.second.startsWith(DESCARGAS) || !huella.second.startsWith(DESCARGAS) || apk.third !in 0..MAX_APK) return null
    Version(codigo, nombre, apk.second, huella.second, apk.third)
}.getOrNull()

/** Las 64 cifras de un archivo .sha256 («huella  nombre»), en minúsculas, o null. */
fun leerHuella(texto: String): String? = hex.find(texto)?.groupValues?.get(1)?.lowercase()

/** Cuándo mirar en GitHub y cuándo avisar: como mucho cada 10 minutos, y «Ahora no» calla esa versión 10 minutos. */
class Avisos(private val reloj: () -> Long) {
    private var mirado = Long.MIN_VALUE
    private var callada = 0
    private var calladaHasta = Long.MIN_VALUE

    @Synchronized fun toca(): Boolean {
        val ahora = reloj()
        if (mirado != Long.MIN_VALUE && ahora >= mirado && ahora - mirado < ESPERA_MS) return false
        mirado = ahora
        return true
    }

    @Synchronized fun avisar(v: Version, instalada: Int): Boolean =
        v.codigo > instalada && !(v.codigo == callada && reloj() < calladaHasta)

    @Synchronized fun ahoraNo(v: Version) { callada = v.codigo; calladaHasta = reloj() + ESPERA_MS }

    private companion object { const val ESPERA_MS = 600_000L }
}

private val listo = Regex("""actualizacion-(\d{1,7})\.apk""")

/** Nombre del APK ya descargado y comprobado: solo se renombra así cuando la huella cuadra. */
fun nombreApk(codigo: Int) = "actualizacion-$codigo.apk"

/** De los archivos de la caché, el APK comprobado más nuevo que la versión instalada, o null. */
fun apkListo(nombres: Collection<String>, instalada: Int): String? =
    nombres.mapNotNull { n -> listo.matchEntire(n)?.groupValues?.get(1)?.toIntOrNull()?.let { it to n } }
        .filter { it.first > instalada }.maxByOrNull { it.first }?.second
