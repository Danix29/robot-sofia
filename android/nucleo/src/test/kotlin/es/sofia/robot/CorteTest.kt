package es.sofia.robot

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Puntuador de mentira: la primera muestra de cada trama es su probabilidad. */
class VozFalsa : PuntuaVoz {
    var reinicios = 0
    override fun reiniciar() { reinicios++ }
    override fun probabilidad(x: FloatArray) = x[0]
}

fun tramaVoz(p: Float) = FloatArray(Audio.TRAMA) { if (it == 0) p else 0f }

class CorteTest {
    private fun tramasHasta(c: Corte, p: Float): Int { var n = 1; while (!c.alimentar(tramaVoz(p))) n++; return n }

    @Test fun `si nadie habla termina a los 5 segundos sin audio`() {
        val c = Corte(VozFalsa())
        assertEquals(63, tramasHasta(c, 0f))                 // 63 x 80 ms = 5,04 s
        assertFalse(c.empezado)
        assertTrue(c.audio().isEmpty())
    }

    @Test fun `la espera inicial se puede acortar`() = assertEquals(16, tramasHasta(Corte(VozFalsa(), esperaInicio = 1.2), 0f))

    @Test fun `la voz sin pausas se corta a los 12 segundos, en la trama del PC`() = assertEquals(150, tramasHasta(Corte(VozFalsa()), 1f))

    @Test fun `empieza con medio punto y sigue con algo menos`() {
        val c = Corte(VozFalsa())
        c.alimentar(tramaVoz(0.49f)); assertFalse(c.empezado)
        c.alimentar(tramaVoz(0.5f)); assertTrue(c.empezado)
        repeat(20) { assertFalse(c.alimentar(tramaVoz(0.36f)), "0,36 es voz cuando ya ha empezado") }
        assertEquals(8, tramasHasta(c, 0.34f))               // 8 x 80 ms = 0,64 s de silencio
    }

    @Test fun `conserva las tres tramas anteriores a la voz`() {
        val c = Corte(VozFalsa())
        for (p in listOf(0.1f, 0.2f, 0.3f, 0.4f, 0.9f)) c.alimentar(tramaVoz(p))
        assertContentEquals(floatArrayOf(0.2f, 0.3f, 0.4f, 0.9f), FloatArray(4) { c.audio()[it * Audio.TRAMA] })
    }

    @Test fun `cada frase empieza con el detector limpio`() = assertEquals(1, VozFalsa().also { Corte(it) }.reinicios)
}
