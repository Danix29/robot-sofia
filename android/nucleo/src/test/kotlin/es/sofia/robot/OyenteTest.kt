package es.sofia.robot

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** La primera muestra de la trama, en centésimas, es la puntuación del nombre; la segunda, la de voz. */
class NombreFalso(override val umbral: Float = 0.5f) : PuntuaNombre {
    var tramas = 0
    override fun puntuar(trama: ShortArray): Float { tramas++; return trama[0] / 100f }
}

class OyenteTest {
    private var ahora = 0L
    private val nombre = NombreFalso()
    private val propio = NombreFalso()
    private val capturas = mutableListOf<Captura>()
    private var despertares = 0
    private var interrupciones = 0
    private var hayCerebro = true
    private val voz = object : PuntuaVoz { override fun reiniciar() = Unit; override fun probabilidad(x: FloatArray) = x[1] * 32768f / 100f }
    private val o = Oyente(nombre, propio, { Corte(voz, esperaInicio = it) }, { ahora }, { capturas += it; hayCerebro }, { despertares++ }, { interrupciones++ })

    private fun trama(nombre: Int = 0, voz: Int = 0) = ShortArray(Audio.TRAMA).also { it[0] = nombre.toShort(); it[1] = voz.toShort() }
    private fun oir(n: Int, nombre: Int = 0, voz: Int = 0) = repeat(n) { ahora += 80; o.trama(trama(nombre, voz)) }
    private fun preguntar() { oir(25); oir(1, nombre = 95, voz = 90); oir(10, voz = 90); oir(8) }

    @Test fun `al oir el nombre la captura incluye los 1,6 s anteriores`() {
        preguntar()
        val c = capturas.single()
        assertEquals(25600, c.finNombre); assertTrue(c.verificar); assertEquals(0.95f, c.puntos)
        assertEquals(25600 + 18 * Audio.TRAMA, c.pcm.size)                 // 10 tramas de voz y 8 de silencio final
        assertEquals(95, c.pcm[25600 - Audio.TRAMA].toInt(), "la trama del nombre es la última de las anteriores")
        assertEquals(1, despertares); assertEquals(Modo.PENSANDO, o.modo.value)
    }

    @Test fun `por debajo del umbral no despierta`() { oir(30, nombre = 49); assertEquals(0, despertares); assertEquals(Modo.ESPERA, o.modo.value) }

    /** El detector entrenado llega a dar 0,82 con silencio casi digital, como el que deja un filtro de ruido. */
    @Test fun `en un silencio artificial no ha podido oir su nombre`() {
        val siempre = object : PuntuaNombre { override val umbral = 0.5f; override fun puntuar(trama: ShortArray) = 0.95f }
        val s = Oyente(siempre, propio, { Corte(voz, esperaInicio = it) }, { ahora }, { capturas += it; true }, { despertares++ }, { interrupciones++ })
        repeat(30) { s.trama(ShortArray(Audio.TRAMA) { 8 }) }; assertEquals(0, despertares)
        s.hablando(true); repeat(30) { s.trama(ShortArray(Audio.TRAMA) { 8 }) }; assertEquals(0, interrupciones)
        s.hablando(false)
        s.trama(ShortArray(Audio.TRAMA) { 300 }); assertEquals(1, despertares, "una voz floja sí vale")
    }

    @Test fun `solo el nombre, sin orden, tambien se envia`() {
        oir(25); oir(1, nombre = 95); oir(16)                              // 1,28 s sin decir nada más
        assertEquals(25600, capturas.single().pcm.size)
    }

    @Test fun `al tocar no incluye nada anterior ni pide verificar`() {
        oir(25, voz = 90); o.tocar(); assertEquals(Modo.GRABANDO, o.modo.value)
        oir(10, voz = 90); oir(8)
        val c = capturas.single()
        assertEquals(0, c.finNombre); assertFalse(c.verificar); assertEquals(18 * Audio.TRAMA, c.pcm.size)
    }

    @Test fun `tocar y no hablar vuelve a escuchar sin enviar nada`() {
        o.tocar(); oir(63)
        assertTrue(capturas.isEmpty()); assertEquals(Modo.ESPERA, o.modo.value)
        preguntar(); assertEquals(1, capturas.size)
    }

    @Test fun `una captura que el cerebro rechazaria no se envia`() {
        val corto = Oyente(nombre, propio, { Corte(voz, esperaInicio = it, silencioFinal = 0.1) }, { ahora }, { capturas += it; true }, {}, {})
        corto.tocar(); corto.trama(trama(voz = 90)); repeat(2) { corto.trama(trama()) }
        assertTrue(capturas.isEmpty()); assertEquals(Modo.ESPERA, corto.modo.value)   // 3.840 muestras; hacen falta 8.000
    }

    @Test fun `tocar otra vez mientras graba la termina`() { o.tocar(); oir(10, voz = 90); o.tocar(); assertEquals(10 * Audio.TRAMA, capturas.single().pcm.size) }

    @Test fun `mientras piensa no hace caso del nombre pero sigue oyendo`() {
        preguntar(); val n = nombre.tramas
        oir(5, nombre = 95)
        assertEquals(1, capturas.size); assertEquals(n + 5, nombre.tramas, "el detector no puede perder tramas")
        o.seguir(); assertEquals(Modo.ESPERA, o.modo.value)
    }

    @Test fun `mientras habla hace falta nueve decimas para interrumpir`() {
        o.hablando(true); assertEquals(Modo.HABLANDO, o.modo.value)
        oir(3, nombre = 89); assertEquals(0, interrupciones)
        oir(1, nombre = 90); assertEquals(1, interrupciones)
    }

    @Test fun `un mismo nombre no interrumpe dos veces`() { o.hablando(true); oir(6, nombre = 95); assertEquals(1, interrupciones) }

    @Test fun `su propia voz diciendo el nombre no la interrumpe`() {
        o.vozPropia(trama(nombre = 60), Audio.HZ)(); o.hablando(true)
        oir(3, nombre = 99); assertEquals(0, interrupciones)
        o.tocar(); assertEquals(1, interrupciones, "el toque funciona siempre")
    }

    @Test fun `en la siguiente respuesta vuelve a dejarse interrumpir`() {
        o.vozPropia(trama(nombre = 60), Audio.HZ)(); o.hablando(true); oir(2, nombre = 99); o.hablando(false)
        o.vozPropia(trama(nombre = 10), Audio.HZ)(); o.hablando(true); oir(1); oir(1, nombre = 95)
        assertEquals(1, interrupciones)
    }

    @Test fun `hasta saber si la frase dice su nombre no se deja interrumpir por voz`() {
        val revisar = o.vozPropia(trama(nombre = 10), Audio.HZ); o.hablando(true)
        oir(2, nombre = 95); assertEquals(0, interrupciones)
        revisar(); oir(1); oir(1, nombre = 95); assertEquals(1, interrupciones)
    }

    @Test fun `si el cerebro pide escuchar espera a que termine de hablar`() {
        preguntar(); o.hablando(true); o.escuchar(); assertEquals(Modo.HABLANDO, o.modo.value); assertEquals(0, interrupciones)
        o.seguir(); o.hablando(false); assertEquals(Modo.GRABANDO, o.modo.value)
        oir(10, voz = 90); oir(8); assertFalse(capturas.last().verificar); assertEquals(2, capturas.size)
    }

    @Test fun `si empieza a hablar mientras graba deja de grabar`() { o.tocar(); oir(10, voz = 90); o.hablando(true); oir(8); assertTrue(capturas.isEmpty()) }

    @Test fun `lo que ha dicho ella no entra en la siguiente captura`() {
        oir(25, voz = 7); o.hablando(true); oir(25, voz = 7); o.hablando(false); oir(1, nombre = 95); oir(10, voz = 90); oir(8)
        assertEquals(Audio.TRAMA, capturas.single().finNombre)
    }

    @Test fun `la voz propia a 22050 Hz se convierte a tramas de 16 kHz`() { o.vozPropia(ShortArray(22050), 22050)(); assertEquals(13, propio.tramas) }

    @Test fun `al callar vuelve a escuchar solo si el cerebro ha terminado`() {
        preguntar(); o.hablando(true); o.hablando(false); assertEquals(Modo.PENSANDO, o.modo.value)
        o.seguir(); assertEquals(Modo.ESPERA, o.modo.value)
    }

    @Test fun `si el turno acaba mientras aun suena la voz sigue en hablando`() {
        preguntar(); o.hablando(true); o.seguir(); assertEquals(Modo.HABLANDO, o.modo.value)
        o.hablando(false); assertEquals(Modo.ESPERA, o.modo.value)
    }

    @Test fun `sin respuesta en 90 segundos vuelve a escuchar`() {
        preguntar(); ahora += 89_000; oir(1); assertEquals(Modo.PENSANDO, o.modo.value)
        ahora += 1_000; oir(1); assertEquals(Modo.ESPERA, o.modo.value)
    }

    @Test fun `si no hay cerebro vuelve a escuchar`() { hayCerebro = false; preguntar(); assertEquals(Modo.ESPERA, o.modo.value) }

    @Test fun `sin microfono se nota y se recupera`() {
        o.tocar(); o.microfono(false); assertEquals(Modo.SIN_MICROFONO, o.modo.value)
        o.tocar(); assertEquals(Modo.SIN_MICROFONO, o.modo.value)
        o.microfono(true); assertEquals(Modo.ESPERA, o.modo.value); preguntar(); assertEquals(1, capturas.size)
    }

    @Test fun `perder el microfono mientras habla no impide callarla`() { o.hablando(true); o.microfono(false); o.tocar(); assertEquals(1, interrupciones) }

    @Test fun `el nivel sigue al volumen`() {
        o.trama(ShortArray(Audio.TRAMA) { 16384 }); assertEquals(0.5f, o.nivel.value, 0.01f)
        o.trama(ShortArray(Audio.TRAMA)); assertEquals(0f, o.nivel.value)
    }
}
