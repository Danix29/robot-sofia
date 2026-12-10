package es.sofia.robot

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Lote 4B: qué notificaciones del S23 pueden salir hacia Sofía, y cuáles nunca. */
class FiltroNotificacionesTest {
    private var ahora = 1_800_000_000_000L
    private fun filtro(activas: Set<String> = PAQUETES_POR_DEFECTO) = FiltroNotificaciones(activas) { ahora }

    private fun aviso(paquete: String = "com.whatsapp", texto: String = "¿Cenamos el viernes?", titulo: String = "Ana",
                      conversacion: String = "", clave: String = "0|com.whatsapp|1|ana", enCurso: Boolean = false,
                      categoria: String? = "msg", responder: Boolean = true) =
        AvisoAndroid(paquete, clave, titulo, conversacion, texto, ahora, enCurso, categoria, responder)

    @Test fun `un mensaje de whatsapp sale con lo minimo`() {
        val n = assertNotNull(filtro().admitir(aviso(conversacion = "Grupo clase")))
        assertEquals(Notificacion("whatsapp", "0|com.whatsapp|1|ana", "Ana", "Grupo clase", "¿Cenamos el viernes?", ahora / 1000.0, true), n)
    }

    @Test fun `cada app de la lista lleva su fuente`() {
        assertEquals("discord", filtro().admitir(aviso(paquete = "com.discord"))?.source)
        assertEquals("mail", filtro().admitir(aviso(paquete = "com.google.android.gm"))?.source)
        assertEquals("mail", filtro().admitir(aviso(paquete = "com.microsoft.office.outlook"))?.source)
    }

    @Test fun `las opcionales vienen apagadas y una app desconocida no sale`() {
        for (p in listOf("org.telegram.messenger", "com.instagram.android", "com.twitter.android", "com.ejemplo.juego"))
            assertNull(filtro().admitir(aviso(paquete = p)), p)
        assertEquals("other", filtro(PAQUETES_POR_DEFECTO + "org.telegram.messenger").admitir(aviso(paquete = "org.telegram.messenger"))?.source)
    }

    @Test fun `la lista negra gana siempre aunque se meta en la blanca`() {
        val bancos = listOf("com.bbva.bbvacontigo", "es.bancosantander.apps", "es.lacaixa.mobile.android.newwapicon", "com.ing.mobile",
            "es.openbank.mobile", "net.inverline.bancosabadell.officelocator.android", "com.revolut.revolut", "es.imaginbank.app",
            "com.google.android.apps.walletnfcrel", "com.paypal.android.p2pmobile", "com.bizum.app",
            "com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms",
            "com.google.android.apps.authenticator2", "com.authy.authy", "com.azure.authenticator", "com.okta.android.auth",
            "com.duosecurity.duomobile", "com.x8bit.bitwarden", "com.onepassword.android", "keepass2android.keepass2android",
            "com.samsung.android.samsungpass", "com.dashlane", "com.sec.android.app.shealth", "com.google.android.apps.fitness",
            "com.google.android.apps.healthdata", "es.mibanco.app", "com.ejemplo.wallet", "com.otro.authenticator", "org.banco.movil")
        val todo = filtro(PAQUETES_POR_DEFECTO + bancos)
        for (p in bancos) {
            assertTrue(bloqueadaDeFabrica(p), p)
            assertNull(todo.admitir(aviso(paquete = p, texto = "Has recibido 20 €")), p)
        }
        assertFalse(bloqueadaDeFabrica("com.whatsapp"))
    }

    @Test fun `codigos fuera, frases con numeros dentro`() {
        for (t in listOf("Tu código de verificación es 482913", "PIN 0042 para entrar", "Your verification code is 55821",
                         "123456 es tu código de Google", "OTP 99887766 válido 5 minutos", "Tu clave temporal: 4821", "Security code: 7731"))
            assertTrue(pareceCodigo(t), t)
        for (t in listOf("quedo a las 2030", "mi código postal es 28805", "el aula 1402", "te debo 1500 euros", "nos vemos en 2026",
                         "¿has visto el código del proyecto?", "llámame al 600123456"))
            assertFalse(pareceCodigo(t), t)
        assertNull(filtro().admitir(aviso(texto = "Tu código de verificación es 482913")))
    }

    @Test fun `en curso, llamadas, alarmas, progreso y vacias no salen`() {
        assertNull(filtro().admitir(aviso(enCurso = true)))
        for (c in listOf("call", "alarm", "progress", "service", "transport", "sys", "navigation", "stopwatch", "missed_call"))
            assertNull(filtro().admitir(aviso(categoria = c)), c)
        assertNull(filtro().admitir(aviso(texto = "   ")))
        assertNotNull(filtro().admitir(aviso(categoria = null)))
    }

    @Test fun `las rafagas repetidas se juntan y lo largo se recorta`() {
        val f = filtro()
        assertNotNull(f.admitir(aviso()))
        ahora += 1500
        assertNull(f.admitir(aviso()), "la misma notificación otra vez al momento")
        ahora += 3000
        assertNotNull(f.admitir(aviso()), "pasada la ventana es otro mensaje")
        assertEquals(4000, f.admitir(aviso(texto = "x".repeat(5000), clave = "otra"))?.body?.length)
    }

    @Test fun `sin remitente usa la app`() {
        assertEquals("WhatsApp", filtro().admitir(aviso(titulo = ""))?.sender)
    }
}
