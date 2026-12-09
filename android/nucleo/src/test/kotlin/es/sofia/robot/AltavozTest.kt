package es.sofia.robot

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AltavozTest {
    private class SalidaFalsa : Salida {
        val sonado = mutableListOf<Int>()
        var fin = CompletableDeferred<Unit>()
        var cortes = 0
        var falla = false
        var alEmpezar = {}
        var seguia = true
        override suspend fun sonar(pcm: ShortArray, hz: Int, trozo: (Float) -> Boolean) {
            sonado += pcm.size; alEmpezar(); seguia = trozo(0.7f)
            if (falla) throw IOException("sin altavoz")
            fin.await()
        }
        override fun cortar() { cortes++; fin.complete(Unit) }
        fun terminar() { val f = fin; fin = CompletableDeferred(); f.complete(Unit) }
    }

    private val salida = SalidaFalsa()
    private val terminadas = mutableListOf<Int>()
    private val cambios = mutableListOf<Boolean>()
    private fun TestScope.altavoz() = Altavoz(salida, backgroundScope, { terminadas += it }, { cambios += it })

    @Test fun `suenan en orden y avisa de cada una`() = runTest {
        val a = altavoz(); a.encolar(1, ShortArray(10), 16000); a.encolar(2, ShortArray(20), 16000); runCurrent()
        assertEquals(listOf(10), salida.sonado); assertEquals(0.7f, a.nivel.value)
        salida.terminar(); runCurrent(); assertEquals(listOf(10, 20), salida.sonado); assertEquals(listOf(1), terminadas)
        salida.terminar(); runCurrent(); assertEquals(listOf(1, 2), terminadas)
        assertEquals(listOf(true, false), cambios); assertEquals(0f, a.nivel.value)
    }

    @Test fun `callar corta la actual y olvida las demas`() = runTest {
        val a = altavoz(); for (i in 1..3) a.encolar(i, ShortArray(i), 16000); runCurrent()
        a.callar(); runCurrent()
        assertEquals(1, salida.cortes); assertEquals(listOf(1), salida.sonado); assertEquals(setOf(1, 2, 3), terminadas.toSet())
        assertEquals(listOf(true, false), cambios)
    }

    @Test fun `despues de callar vuelve a hablar`() = runTest {
        val a = altavoz(); a.encolar(1, ShortArray(1), 16000); runCurrent(); a.callar(); runCurrent(); salida.fin = CompletableDeferred()
        a.encolar(2, ShortArray(2), 16000); runCurrent(); assertEquals(listOf(1, 2), salida.sonado)
    }

    @Test fun `si el altavoz falla sigue con la siguiente`() = runTest {
        salida.falla = true
        val a = altavoz(); a.encolar(1, ShortArray(1), 16000); a.encolar(2, ShortArray(2), 16000); runCurrent()
        assertEquals(listOf(1, 2), terminadas); assertEquals(0f, a.nivel.value); assertEquals(false, cambios.last())
    }

    @Test fun `si la callan justo al empezar la salida se entera`() = runTest {
        val a = altavoz(); salida.alEmpezar = { a.callar() }
        a.encolar(1, ShortArray(1), 16000); runCurrent()
        assertEquals(false, salida.seguia); assertEquals(listOf(1), terminadas)
    }

    @Test fun `callar sin nada sonando no hace nada`() = runTest { altavoz().callar(); runCurrent(); assertTrue(terminadas.isEmpty() && cambios.isEmpty()) }
}
