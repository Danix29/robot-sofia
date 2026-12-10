package es.sofia.robot

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActualizacionTest {
    private val apk = "https://github.com/Danix29/robot-sofia/releases/download/v3/sofia-robot-3.apk"
    private val sha = "https://github.com/Danix29/robot-sofia/releases/download/v3/sofia-robot-3.apk.sha256"

    private fun json(tag: String = "\"v3\"", nombre: String = "\"0.3\"", adjuntos: String = """[
        {"name": "sofia-robot-3.apk", "size": 55478058, "browser_download_url": "$apk"},
        {"name": "sofia-robot-3.apk.sha256", "size": 87, "browser_download_url": "$sha"}]""") =
        """{"url": "x", "tag_name": $tag, "name": $nombre, "draft": false, "assets": $adjuntos, "body": "notas"}"""

    @Test fun `lee la version de github`() = assertEquals(Version(3, "0.3", apk, sha, 55478058), leerVersion(json()))

    @Test fun `una huella de otro APK no vale`() {
        val otra = sha.replace("sofia-robot-3", "sofia-robot-2")
        assertNull(leerVersion(json(adjuntos = """[{"name": "sofia-robot-3.apk", "size": 1, "browser_download_url": "$apk"},
            {"name": "sofia-robot-2.apk.sha256", "size": 87, "browser_download_url": "$otra"}]""")))
    }

    @Test fun `adjuntos que no vienen del repositorio no valen`() {
        for ((a, h) in listOf("https://ejemplo.com/sofia-robot-3.apk" to sha, apk to "https://ejemplo.com/sofia-robot-3.apk.sha256",
            apk.replace("Danix29", "Otro") to sha, "http://github.com/Danix29/robot-sofia/releases/download/v3/sofia-robot-3.apk" to sha))
            assertNull(leerVersion(json(adjuntos = """[{"name": "sofia-robot-3.apk", "size": 1, "browser_download_url": "$a"},
                {"name": "sofia-robot-3.apk.sha256", "size": 87, "browser_download_url": "$h"}]""")), a + " " + h)
    }

    @Test fun `un APK de mas de 150 MB no vale`() =
        assertNull(leerVersion(json(adjuntos = """[{"name": "sofia-robot-3.apk", "size": 160000000, "browser_download_url": "$apk"},
            {"name": "sofia-robot-3.apk.sha256", "size": 87, "browser_download_url": "$sha"}]""")))

    @Test fun `sin nombre usa la etiqueta`() = assertEquals("v3", leerVersion(json(nombre = "\"\""))?.nombre)

    @Test fun `un json raro no da version`() {
        for (raro in listOf(json(adjuntos = "[]"), json(tag = "\"beta\""), json(tag = "\"v0\""), json(tag = "\"v-3\""), json(tag = "\"v99999999999\""),
            json(tag = "null"), json(adjuntos = "\"nada\""), """{"assets": []}""", "{", "", "[]"))
            assertNull(leerVersion(raro), raro.take(60))
    }

    @Test fun `la huella se lee con o sin nombre de archivo`() {
        val h = "ABCDEF0123456789".repeat(4)
        assertEquals(h.lowercase(), leerHuella("$h *sofia-robot-3.apk\n"))
        assertEquals(h.lowercase(), leerHuella("$h\r\n"))
        assertNull(leerHuella(h.dropLast(1)))
        assertNull(leerHuella("hola"))
        assertNull(leerHuella(""))
    }

    @Test fun `solo avisa si es mas nueva`() {
        val a = Avisos { 0L }; val v = leerVersion(json())!!
        assertFalse(a.avisar(v, 3)); assertFalse(a.avisar(v, 4)); assertTrue(a.avisar(v, 2))
    }

    @Test fun `no mira mas de una vez cada 10 minutos`() {
        var t = 1_000_000L; val a = Avisos { t }
        assertTrue(a.toca())
        t += 599_999; assertFalse(a.toca())
        t += 1; assertTrue(a.toca())
        t -= 3_600_000; assertTrue(a.toca(), "el reloj ha ido hacia atrás")
    }

    @Test fun `ahora no calla esa version pero no la siguiente`() {
        var t = 0L; val a = Avisos { t }
        val v3 = leerVersion(json())!!; val v4 = v3.copy(codigo = 4, nombre = "0.4")
        a.ahoraNo(v3)
        t = 599_999; assertFalse(a.avisar(v3, 2)); assertTrue(a.avisar(v4, 2))
        t = 600_000; assertTrue(a.avisar(v3, 2))
    }

    @Test fun `una descarga comprobada se instala al volver aunque la app se haya cerrado`() {
        assertEquals("actualizacion-3.apk", nombreApk(3))
        assertEquals("actualizacion-4.apk", apkListo(listOf("actualizacion-3.apk", "actualizacion-4.apk", "actualizacion.parcial", "otra.apk"), 2))
        assertNull(apkListo(listOf("actualizacion-3.apk"), 3), "ya instalada")
        assertNull(apkListo(listOf("actualizacion.parcial", "actualizacion-x.apk", "actualizacion--1.apk"), 0), "a medias o raras no valen")
    }

    @Test fun `una huella de 65 cifras no vale`() = assertNull(leerHuella("a".repeat(65)))

    // Lote 4B: solo APKs del robot. La app del S23 nunca se publica aquí, pero si alguien la subiera por error no se instala.
    private val movil = "https://github.com/Danix29/robot-sofia/releases/download/v8/sofia-movil-1.apk"
    private val movilSha = "https://github.com/Danix29/robot-sofia/releases/download/v8/sofia-movil-1.apk.sha256"
    private val robot8 = "https://github.com/Danix29/robot-sofia/releases/download/v8/sofia-robot-8.apk"
    private val robot8Sha = "https://github.com/Danix29/robot-sofia/releases/download/v8/sofia-robot-8.apk.sha256"

    @Test fun `con otro APK delante elige siempre el del robot`() {
        val v = leerVersion(json(tag = "\"v8\"", nombre = "\"0.8\"", adjuntos = """[{"name": "sofia-movil-1.apk", "size": 1, "browser_download_url": "$movil"},
            {"name": "sofia-movil-1.apk.sha256", "size": 87, "browser_download_url": "$movilSha"},
            {"name": "sofia-robot-8.apk", "size": 2, "browser_download_url": "$robot8"},
            {"name": "sofia-robot-8.apk.sha256", "size": 87, "browser_download_url": "$robot8Sha"}]"""))
        assertEquals(Version(8, "0.8", robot8, robot8Sha, 2), v)
    }

    @Test fun `sin APK del robot no hay actualizacion`() {
        assertNull(leerVersion(json(tag = "\"v8\"", adjuntos = """[{"name": "sofia-movil-1.apk", "size": 1, "browser_download_url": "$movil"},
            {"name": "sofia-movil-1.apk.sha256", "size": 87, "browser_download_url": "$movilSha"}]""")))
        for (raro in listOf("Sofia-robot-8.apk", "sofia-robot-.apk", "x-sofia-robot-8.apk", "sofia-robot-8.apk.exe", "sofia-robot-8/../x.apk"))
            assertNull(leerVersion(json(tag = "\"v8\"", adjuntos = """[{"name": "$raro", "size": 1, "browser_download_url": "$robot8"},
                {"name": "$raro.sha256", "size": 87, "browser_download_url": "$robot8Sha"}]""")), raro)
    }
}
