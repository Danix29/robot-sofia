package es.sofia.robot

import kotlin.test.Test
import kotlin.test.assertEquals

class SaludTest {
    private fun tras(vararg grados: Double) = Salud().let { s -> grados.map { s.decidir(it.toFloat()) }.last() }

    @Test fun `se cuida desde 42 grados y para desde 45`() {
        assertEquals(Cuidado.NORMAL, tras(41.9)); assertEquals(Cuidado.SUAVE, tras(42.0)); assertEquals(Cuidado.SUAVE, tras(44.9)); assertEquals(Cuidado.PARAR, tras(45.0))
    }

    @Test fun `no va y viene entre 40 y 42`() {
        assertEquals(Cuidado.SUAVE, tras(42.0, 41.0)); assertEquals(Cuidado.SUAVE, tras(42.0, 40.0)); assertEquals(Cuidado.NORMAL, tras(42.0, 39.9)); assertEquals(Cuidado.NORMAL, tras(42.0, 39.9, 41.9))
    }

    @Test fun `tras parar vuelve por pasos`() { assertEquals(Cuidado.PARAR, tras(45.0, 42.0)); assertEquals(Cuidado.SUAVE, tras(45.0, 41.9)); assertEquals(Cuidado.NORMAL, tras(45.0, 39.9)) }

    @Test fun `la muestra se guarda sin nada privado`() {
        assertEquals("hora;bateria;grados;memoria_app_mb;memoria_libre_mb;imagenes_s;reconexiones;nombres;arranque;cuidado;modo", Muestra.CABECERA)
        assertEquals("2026-12-08T10:00:00Z;80;35.5;210;900;29.8;2;14;1;NORMAL;ESPERA", Muestra(1_796_724_000_000, 80, 35.5f, 210, 900, 29.8f, 2, 14, 1, Cuidado.NORMAL, Modo.ESPERA).csv())
    }
}
