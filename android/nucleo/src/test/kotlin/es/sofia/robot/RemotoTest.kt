package es.sofia.robot

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RemotoTest {
    private fun json(t: String) = Json.parseToJsonElement(t) as JsonObject
    private val huella = (1..32).joinToString(":") { "%02X".format(it) }

    @Test fun `lee los ajustes que manda el movil por el PC`() {
        assertEquals(Ajustes(microfono = false, brillo = "medio", actualizar = true), leerAjustes(json("""{"t":"settings","mic":false,"brightness":"medio","update":true}""")))
        assertEquals(Ajustes(camara = true), leerAjustes(json("""{"t":"settings","camera":true,"mic":"si","brightness":"nuclear","update":1}""")))
    }

    @Test fun `el brillo con nombre pasa a un valor de pantalla`() {
        assertEquals(-1f, brilloDe("auto")); assertEquals(0.15f, brilloDe("bajo")); assertEquals(1f, brilloDe("max")); assertNull(brilloDe("otro"))
        assertEquals("medio", nombreBrillo(0.4f)); assertEquals("auto", nombreBrillo(-1f)); assertEquals("alto", nombreBrillo(0.66f))
    }

    @Test fun `lee el QR de emparejar del PC`() {
        val qr = "sofia://emparejar?u=https%3A%2F%2F192.168.1.10%3A8766&h=${huella.replace(":", "%3A")}&c=123456"
        assertEquals(DatosQr("https://192.168.1.10:8766", huella, "123456"), leerQr(qr))
    }

    @Test fun `un QR que no es de Sofia no vale`() {
        val bien = "u=https%3A%2F%2F192.168.1.10%3A8766&h=${huella.replace(":", "%3A")}&c=123456"
        for (malo in listOf("https://ejemplo.com/?$bien", "sofia://otra?$bien", "sofia://emparejar?${bien.replace("c=123456", "c=12345")}",
            "sofia://emparejar?${bien.replace("https%3A", "http%3A")}", "sofia://emparejar?${bien.replace("&c=123456", "")}",
            "sofia://emparejar?u=https%3A%2F%2Fx%3A1&h=ZZ&c=123456", "", "hola"))
            assertNull(leerQr(malo), malo)
    }
}
