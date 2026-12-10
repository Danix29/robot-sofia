package es.sofia.robot

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DirectorTest {
    private class CerebroFalso : Cerebro {
        val capturas = mutableListOf<Boolean>(); val avisos = mutableListOf<String>(); var conectado = true
        override fun enviarCaptura(pcm: ShortArray, puntos: Float, finNombre: Int, verificar: Boolean): Boolean { capturas += verificar; return conectado }
        override fun avisar(tipo: String, vararg campos: Pair<String, JsonElement>) { avisos += Protocolo.control(tipo, *campos) }
    }
    private class SalidaManual : Salida {
        var fin: CompletableDeferred<Unit>? = null
        override suspend fun sonar(pcm: ShortArray, hz: Int, trozo: (Float) -> Boolean) { fin = CompletableDeferred(); if (trozo(0.4f)) fin!!.await() }
        override fun cortar() { fin?.complete(Unit) }
    }

    private val cerebro = CerebroFalso()
    private val salida = SalidaManual()
    private var olvidos = 0
    private var motivo: Suceso? = null
    private val voz = object : PuntuaVoz { override fun reiniciar() = Unit; override fun probabilidad(x: FloatArray) = x[1] * 32768f / 100f }
    private val conectado = Suceso.Conectado(ByteArray(0), ByteArray(0))
    private val frase = Suceso.Frase(7, 16000, ShortArray(1600))

    private fun TestScope.director(crear: (Suceso.Conectado) -> Oidos = { Oidos(NombreFalso(), NombreFalso()) { Corte(voz, esperaInicio = it) } }) =
        Director(cerebro, salida, backgroundScope, crear, { currentTime }) { olvidos++; motivo = it }

    private fun Director.oir(n: Int, nombre: Int = 0, voz: Int = 0) = repeat(n) { trama(ShortArray(Audio.TRAMA).also { it[0] = nombre.toShort(); it[1] = voz.toShort() }) }
    private fun Director.preguntar() { oir(25); oir(1, nombre = 95); oir(10, voz = 90); oir(8) }

    @Test fun `un turno completo con sus gestos`() = runTest {
        val d = director(); assertEquals(Gesto.SIN_CEREBRO, d.gesto.value)
        d.suceso(conectado); runCurrent(); assertEquals(Gesto.TRANQUILO, d.gesto.value)
        d.oir(25); d.oir(1, nombre = 95); runCurrent(); assertEquals(Gesto.ESCUCHA, d.gesto.value)
        d.oir(10, voz = 90); d.oir(8); runCurrent(); assertEquals(Gesto.PIENSA, d.gesto.value); assertEquals(listOf(true), cerebro.capturas)
        d.suceso(Suceso.Hablando(true)); d.suceso(frase); runCurrent(); assertEquals(Gesto.HABLA, d.gesto.value)
        salida.fin!!.complete(Unit); runCurrent(); d.suceso(Suceso.Hablando(false)); d.suceso(Suceso.Sigue); runCurrent()
        assertEquals(Gesto.TRANQUILO, d.gesto.value); assertEquals(listOf("""{"t":"wake"}""", """{"t":"played","id":7}"""), cerebro.avisos)
    }

    @Test fun `al cambiar de modelo suelta los oidos anteriores y al cerrar los actuales`() = runTest {
        var cerrados = 0
        val d = director(crear = { Oidos(NombreFalso(), NombreFalso(), { cerrados++ }) { Corte(voz, esperaInicio = it) } })
        d.suceso(conectado); runCurrent(); assertEquals(0, cerrados)
        d.suceso(Suceso.Conectado(ByteArray(1), ByteArray(0))); runCurrent(); assertEquals(1, cerrados)
        d.cerrar(); assertEquals(2, cerrados)
    }

    @Test fun `los ajustes del movil llegan a quien los aplica`() = runTest {
        val d = director(); val llegan = mutableListOf<Ajustes>(); d.alAjustes = { llegan += it }
        d.suceso(conectado); d.suceso(Suceso.Ajustes(Ajustes(microfono = false))); runCurrent()
        assertEquals(listOf(Ajustes(microfono = false)), llegan)
    }

    @Test fun `antes de conectar, oir o tocar no rompe nada`() = runTest { val d = director(); d.oir(3); d.tocar(); d.microfono(false); runCurrent(); assertEquals(Gesto.SIN_CEREBRO, d.gesto.value) }

    @Test fun `la silencian desde el cerebro`() = runTest {
        val d = director(); d.suceso(conectado); d.preguntar(); d.suceso(frase); d.suceso(Suceso.Frase(8, 16000, ShortArray(10))); runCurrent()
        d.suceso(Suceso.Callar); runCurrent()
        assertEquals(2, cerebro.avisos.count { "played" in it }); assertTrue(d.gesto.value != Gesto.HABLA)
    }

    @Test fun `al interrumpirla calla y avisa al cerebro`() = runTest {
        val d = director(); d.suceso(conectado); d.preguntar(); d.suceso(frase); runCurrent()
        d.tocar(); runCurrent()
        assertTrue("""{"t":"barge_in"}""" in cerebro.avisos); assertTrue(d.gesto.value != Gesto.HABLA)
    }

    @Test fun `si se apaga el PC a media frase calla, se pone gris y luego se recupera`() = runTest {
        val d = director(); d.suceso(conectado); d.preguntar(); d.suceso(Suceso.Hablando(true)); d.suceso(frase); runCurrent()
        d.suceso(Suceso.SinCerebro); runCurrent(); assertEquals(Gesto.SIN_CEREBRO, d.gesto.value); assertTrue(salida.fin!!.isCompleted)
        d.suceso(conectado); runCurrent(); assertEquals(Gesto.TRANQUILO, d.gesto.value); d.preguntar(); runCurrent(); assertEquals(Gesto.PIENSA, d.gesto.value)
        assertEquals(1, d.reconexiones)
    }

    @Test fun `entre dos frases seguidas no deja de hablar`() = runTest {
        val d = director(); d.suceso(conectado); d.preguntar(); d.suceso(Suceso.Hablando(true)); d.suceso(frase); runCurrent()
        salida.fin!!.complete(Unit); runCurrent(); assertEquals(Gesto.HABLA, d.gesto.value)
    }

    @Test fun `si el PC cambia de certificado pide emparejar otra vez y dice por que`() = runTest {
        val d = director(); d.suceso(conectado); d.suceso(Suceso.HuellaCambiada); runCurrent()
        assertEquals(1, olvidos); assertEquals(Suceso.HuellaCambiada, motivo); assertEquals(Gesto.SIN_CEREBRO, d.gesto.value)
    }

    @Test fun `si la dan de baja pide emparejar otra vez`() = runTest { val d = director(); d.suceso(conectado); d.suceso(Suceso.Revocado); runCurrent(); assertEquals(1, olvidos); assertEquals(Gesto.SIN_CEREBRO, d.gesto.value) }

    @Test fun `sin microfono lo muestra y al volver lo quita`() = runTest {
        val d = director(); d.microfono(false); d.suceso(conectado); runCurrent(); assertEquals(Gesto.SIN_MICROFONO, d.gesto.value)
        d.microfono(true); runCurrent(); assertEquals(Gesto.TRANQUILO, d.gesto.value)
    }

    @Test fun `un modelo estropeado se ve en la cara y no tumba la app`() = runTest { val d = director { throw ErrorProtocolo("roto") }; d.suceso(conectado); runCurrent(); assertEquals(Gesto.FALLO, d.gesto.value); d.oir(2); d.tocar() }

    @Test fun `si no contesta a lo que le dicen con el boton pone cara de no entender`() = runTest {
        val d = director(); d.suceso(conectado); d.tocar(); d.oir(10, voz = 90); d.oir(8); runCurrent()
        d.suceso(Suceso.Sigue); runCurrent(); assertEquals(Gesto.NO_ENTIENDE, d.gesto.value)
        advanceTimeBy(1600); runCurrent(); assertEquals(Gesto.TRANQUILO, d.gesto.value)
    }

    @Test fun `una falsa alarma del nombre no pone cara rara`() = runTest { val d = director(); d.suceso(conectado); d.preguntar(); d.suceso(Suceso.Sigue); runCurrent(); assertEquals(Gesto.TRANQUILO, d.gesto.value) }

    @Test fun `cuando el cerebro pregunta se pone a escuchar`() = runTest { val d = director(); d.suceso(conectado); d.preguntar(); d.suceso(Suceso.Escucha); d.suceso(Suceso.Sigue); runCurrent(); assertEquals(Gesto.ESCUCHA, d.gesto.value) }

    @Test fun `con demasiado calor se duerme pero sigue oyendo`() = runTest {
        val d = director(); d.suceso(conectado); d.dormir(true); runCurrent(); assertEquals(Gesto.DORMIDO, d.gesto.value)
        d.oir(25); d.oir(1, nombre = 95); runCurrent(); assertEquals(Gesto.ESCUCHA, d.gesto.value); assertEquals(1, d.nombres)
    }

    @Test fun `el nivel es el de quien habla`() = runTest {
        val d = director(); d.suceso(conectado); d.trama(ShortArray(Audio.TRAMA) { 3277 }); runCurrent(); assertEquals(0.1f, d.nivel(), 0.01f)
        d.suceso(frase); runCurrent(); assertEquals(0.4f, d.nivel(), 0.01f)
    }
}
