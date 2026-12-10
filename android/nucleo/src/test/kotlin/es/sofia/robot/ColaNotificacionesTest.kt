package es.sofia.robot

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Lote 4B: lo que espera en el S23 mientras no hay red. */
class ColaNotificacionesTest {
    private var ahora = 1_800_000_000_000L
    private fun n(i: Int, edadMs: Long = 0) = Notificacion("whatsapp", "k$i", "Ana", "", "mensaje $i", (ahora - edadMs) / 1000.0, false)

    @Test fun `no pasa de 100 y tira lo mas viejo`() {
        val c = ColaNotificaciones { ahora }
        repeat(130) { c.poner(n(it)) }
        assertEquals(100, c.tamano)
        assertEquals("mensaje 30", c.lote(1).single().body)
    }

    @Test fun `lotes de 50 como mucho y se quitan solo los enviados`() {
        val c = ColaNotificaciones { ahora }
        repeat(70) { c.poner(n(it)) }
        val primero = c.lote()
        assertEquals(50, primero.size)
        c.poner(n(999))
        c.quitar(primero)
        assertEquals(21, c.tamano)
        assertEquals(listOf("mensaje 50"), c.lote(1).map { it.body })
    }

    @Test fun `lo de mas de 24 h caduca`() {
        val c = ColaNotificaciones { ahora }
        c.poner(n(1, edadMs = 25 * 3_600_000L))
        c.poner(n(2))
        assertEquals(listOf("mensaje 2"), c.lote().map { it.body })
        ahora += 24 * 3_600_000L + 1
        assertTrue(c.lote().isEmpty())
    }

    @Test fun `se guarda y se recupera y la basura no la rompe`() {
        val c = ColaNotificaciones { ahora }
        repeat(3) { c.poner(n(it)) }
        val otra = ColaNotificaciones.deJson(c.aJson()) { ahora }
        assertEquals(c.lote(), otra.lote())
        for (basura in listOf("", "{", "[1,2]", "null", "\"x\"", """{"items": "no"}"""))
            assertEquals(0, ColaNotificaciones.deJson(basura) { ahora }.tamano, basura)
    }

    @Test fun `vaciar la deja a cero`() {
        val c = ColaNotificaciones { ahora }
        repeat(5) { c.poner(n(it)) }
        c.vaciar()
        assertEquals(0, c.tamano)
    }
}
