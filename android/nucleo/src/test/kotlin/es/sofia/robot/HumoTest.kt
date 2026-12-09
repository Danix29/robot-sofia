package es.sofia.robot

import kotlin.test.Test
import kotlin.test.assertEquals

class HumoTest {
    @Test fun `el audio es el que espera el cerebro`() {
        assertEquals(16000, Audio.HZ)
        assertEquals(1280, Audio.TRAMA)
    }
}
