package es.sofia.robot

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.roundToInt
import kotlin.random.Random

enum class Gesto { DORMIDO, TRANQUILO, ATENTO, ESCUCHA, PIENSA, HABLA, NO_ENTIENDE, CONTENTO, FALLO, SIN_CEREBRO, SIN_MICROFONO }

/** Lo que se dibuja debajo de los ojos: tres puntos al pensar, una onda al ritmo de la voz. */
enum class Adorno { NADA, PUNTOS, ONDA }

/**
 * Un ojo de dibujo animado, en píxeles. [parpado] y [sonrisa] son la parte tapada por arriba y por abajo, de 0 a 1.
 * [iris] y [pupila] son radios; [cejaY] es el centro de la ceja.
 */
class Ojo(
    val x: Float, val y: Float, val ancho: Float, val alto: Float, val parpado: Float, val sonrisa: Float, val inclinacion: Float, val color: Int,
    val irisX: Float, val irisY: Float, val iris: Float, val pupila: Float, val cejaX: Float, val cejaY: Float, val cejaGrados: Float, val cejaAncho: Float,
) {
    /** Alto que se ve entre los dos párpados. */
    val visible: Float get() = alto * (1f - parpado - sonrisa).coerceIn(0f, 1f)
}

/** Donde se dibuja: la pantalla del móvil o una imagen de prueba. Las posiciones son del centro. */
interface Lienzo {
    fun elipse(x: Float, y: Float, ancho: Float, alto: Float, color: Int)
    fun aro(x: Float, y: Float, ancho: Float, alto: Float, grosor: Float, color: Int)
    fun rectangulo(x: Float, y: Float, ancho: Float, alto: Float, grados: Float, color: Int)
    /** A partir de aquí solo se pinta dentro de este óvalo, hasta [soltar]. */
    fun recortar(x: Float, y: Float, ancho: Float, alto: Float)
    fun soltar()
    /** Círculo con degradado radial: [centro] en el centro, [medio] al 55 % del radio y [borde] en el borde. */
    fun degradado(x: Float, y: Float, radio: Float, centro: Int, medio: Int, borde: Int)
    /** Polilínea con los [n] primeros puntos de [xy] (x0, y0, x1, y1…) y puntas redondas. */
    fun linea(xy: FloatArray, n: Int, grosor: Float, color: Int)
}

class Cuadro(
    val izquierdo: Ojo, val derecho: Ojo, val barraRoja: Boolean, val camaraEncendida: Boolean, val adorno: Adorno, val nivel: Float, val ahoraMs: Long,
    private val ancho: Float, private val alto: Float, private val mm: Float,
) {
    private val ceja = FloatArray(2 * CEJA_PUNTOS)
    private val onda = FloatArray(2 * ONDA_PUNTOS)

    fun pintar(l: Lienzo) {
        pintar(l, izquierdo, -1f)
        pintar(l, derecho, 1f)
        val c = derecho.color
        when (adorno) {
            Adorno.PUNTOS -> for (i in 0..2) {
                val a = max(0f, sin(ahoraMs / 250f - 0.9f * i))
                l.elipse(ancho / 2 + (i - 1) * 3.9f * mm, alto - 3.5f * mm - a * 0.8f * mm, 2.2f * mm, 2.2f * mm, alfa(c, 0.25f + 0.75f * a))
            }
            Adorno.ONDA -> {
                for (i in 0 until ONDA_PUNTOS) {
                    val xmm = -ONDA_MM + i * 2 * ONDA_MM / (ONDA_PUNTOS - 1)
                    onda[2 * i] = ancho / 2 + xmm * mm
                    onda[2 * i + 1] = alto - 3.5f * mm + sin(xmm * 0.57f + ahoraMs / 90f) * 2.5f * mm * nivel * cos(xmm / ONDA_MM * PI.toFloat() / 2)
                }
                l.linea(onda, ONDA_PUNTOS, 0.5f * mm, alfa(c, 0.8f))
            }
            Adorno.NADA -> Unit
        }
        if (barraRoja) l.rectangulo(ancho / 2, alto - 4 * mm, 44 * mm, 4 * mm, 0f, ROJO)
        if (camaraEncendida) l.elipse(ancho / 2, 4 * mm, 3 * mm, 3 * mm, BLANCO)
    }

    private fun pintar(l: Lienzo, o: Ojo, lado: Float) {
        val r = o.iris; val c = o.color
        l.recortar(o.x, o.y, o.ancho, o.alto)
        l.elipse(o.x, o.y, o.ancho, o.alto, escala(c, 0.16f))
        l.degradado(o.irisX, o.irisY, 1.05f * r, aclarar(c, 0.55f), c, escala(c, 0.55f))
        l.elipse(o.irisX, o.irisY, 2 * o.pupila, 2 * o.pupila, PUPILA)
        l.elipse(o.irisX - 0.38f * r, o.irisY - 0.42f * r, 0.44f * r, 0.34f * r, BRILLO)
        l.elipse(o.irisX + 0.35f * r, o.irisY + 0.32f * r, 0.16f * r, 0.16f * r, BRILLO_SUAVE)
        l.aro(o.x, o.y, o.ancho, o.alto, 0.8f * mm, alfa(c, 0.35f))
        if (o.parpado > 0.01f) l.rectangulo(o.x, o.y - o.alto / 2 + o.alto * o.parpado - o.alto, o.ancho * 2, o.alto * 2, o.inclinacion * lado, NEGRO)
        if (o.sonrisa > 0.01f) l.elipse(o.x, o.y + o.alto / 2 + o.alto * (0.9f - o.sonrisa), o.ancho * 2.2f, o.alto * 1.9f, NEGRO)
        l.soltar()
        val giro = Math.toRadians((o.cejaGrados * -lado).toDouble()); val cs = cos(giro).toFloat(); val sn = sin(giro).toFloat()
        val media = o.cejaAncho / 2
        for (i in 0 until CEJA_PUNTOS) {
            val t = i / (CEJA_PUNTOS - 1f); val u = 1 - t
            val px = u * u * -media + t * t * media                                  // control en (0, −1,2 mm)
            val py = (u * u + t * t) * 0.8f * mm + 2 * u * t * -1.2f * mm
            ceja[2 * i] = o.cejaX + px * cs - py * sn
            ceja[2 * i + 1] = o.cejaY + px * sn + py * cs
        }
        l.linea(ceja, CEJA_PUNTOS, 1.6f * mm, alfa(c, 0.8f))
    }

    private companion object {
        const val NEGRO = 0xFF000000.toInt()
        const val BLANCO = 0xFFFFFFFF.toInt()
        const val ROJO = 0xFFFF3B30.toInt()
        const val PUPILA = 0xFF05070A.toInt()
        const val BRILLO = 0xF2FFFFFF.toInt()
        const val BRILLO_SUAVE = 0x99FFFFFF.toInt()
        const val CEJA_PUNTOS = 9
        const val ONDA_PUNTOS = 41
        const val ONDA_MM = 15.6f

        fun alfa(c: Int, a: Float) = (c and 0xFFFFFF) or ((a.coerceIn(0f, 1f) * 255).roundToInt() shl 24)
        private fun mezcla(c: Int, f: (Int) -> Int) = (c and 0xFF000000.toInt()) or (f(c shr 16 and 0xFF) shl 16) or (f(c shr 8 and 0xFF) shl 8) or f(c and 0xFF)
        fun escala(c: Int, f: Float) = mezcla(c) { (it * f).roundToInt().coerceIn(0, 255) }
        fun aclarar(c: Int, f: Float) = mezcla(c) { (it + (255 - it) * f).roundToInt().coerceIn(0, 255) }
    }
}

/** Qué cara pone el robot y cómo pasa de una a otra. Sin Android: se prueba con un reloj inventado. */
class Ojos(private val pantallaAncho: Float, private val pantallaAlto: Float, private val mm: Float, private val azar: Random) {
    /** Una cara, con las medidas de la maqueta; `mirada` fija sustituye a la de la cámara. */
    private class Cara(
        val color: Long, val iris: Float = 1f, val pupila: Float = 0.42f, val parpado: Float = 0.08f, val inclinacion: Float = 0f, val sonrisa: Float = 0f,
        val ceja: Float = 0f, val cejaY: Float = 0f, val alto: Float = 1f, val ancho: Float = 1f, val mirada: Pair<Float, Float>? = null,
        val ladeo: Float = 0f, val desnivel: Float = 0f,
    )

    private var gesto = Gesto.TRANQUILO
    private var objetivoX = 0f
    private var objetivoY = 0f
    private var cara = false                                  // sin cara: pequeños saltos alrededor
    private var microX = 0f
    private var microY = 0f
    private var proximoMicro = 0L
    private var volumen = 0f
    private var usaCamara = false
    private var antes = 0L
    private var parpadeo = -1L                                // cuándo empieza el próximo; -1: sin decidir
    private var segundo = false                               // el próximo es la segunda mitad de un parpadeo doble
    private val valor = FloatArray(PARTES)
    private val ritmo = FloatArray(PARTES)

    init { objetivos().copyInto(valor) }

    @Synchronized fun gesto(g: Gesto, ahoraMs: Long) { if (g != gesto) { gesto = g; parpadeo = ahoraMs + azar.nextLong(2500, 6500); segundo = false } }
    @Synchronized fun mirar(x: Float, y: Float) { objetivoX = x.coerceIn(-1f, 1f); objetivoY = y.coerceIn(-1f, 1f); cara = true }
    @Synchronized fun sinCara() { cara = false }
    @Synchronized fun nivel(v: Float) { volumen = min(1f, v * 4) }
    @Synchronized fun camara(si: Boolean) { usaCamara = si }

    @Synchronized fun cuadro(ahoraMs: Long): Cuadro {
        val dt = ((ahoraMs - antes).coerceAtLeast(0)) / 1000f
        antes = ahoraMs
        if (ahoraMs >= proximoMicro || proximoMicro - ahoraMs > 3100) {
            microX = (azar.nextFloat() - 0.5f) * 0.5f
            microY = (azar.nextFloat() - 0.5f) * 0.35f
            proximoMicro = ahoraMs + azar.nextLong(900, 3100)
        }
        val meta = objetivos()
        for (i in 0 until PARTES) muelle(i, meta[i], dt)
        val abierto = if (gesto == Gesto.DORMIDO) 1f else parpadear(ahoraMs)
        val adorno = when (gesto) { Gesto.PIENSA -> Adorno.PUNTOS; Gesto.HABLA, Gesto.ESCUCHA -> Adorno.ONDA; else -> Adorno.NADA }
        return Cuadro(ojo(-1, abierto, ahoraMs), ojo(1, abierto, ahoraMs), gesto == Gesto.SIN_MICROFONO, usaCamara, adorno, volumen, ahoraMs, pantallaAncho, pantallaAlto, mm)
    }

    private fun objetivos(): FloatArray {
        val c = CARAS.getValue(gesto)
        val (mx, my) = c.mirada ?: if (cara) objetivoX to objetivoY else microX to microY
        val escucha = gesto == Gesto.ESCUCHA
        val crece = if (escucha) 1f + 0.06f * volumen else 1f       // con la voz crece el ojo, no sube la ceja
        val iris = IRIS * c.iris * (if (escucha) 1f + 0.08f * volumen else 1f)
        val pupila = c.pupila + if (gesto == Gesto.HABLA) 0.06f * volumen else 0f
        return floatArrayOf(mx, my, c.ancho * ANCHO, c.alto * ALTO, c.parpado, c.sonrisa, c.inclinacion, c.desnivel, iris, pupila, c.ceja, c.cejaY, c.ladeo,
            (c.color shr 16 and 0xFF).toFloat(), (c.color shr 8 and 0xFF).toFloat(), (c.color and 0xFF).toFloat(), crece)
    }

    /** Llega al sitio deprisa y sin pasarse: el 95 % en un cuarto de segundo. */
    private fun muelle(i: Int, meta: Float, dt: Float) {
        val d = valor[i] - meta
        val e = exp(-FUERZA * dt)
        val k = (ritmo[i] + FUERZA * d) * dt
        ritmo[i] = (ritmo[i] - FUERZA * k) * e
        valor[i] = meta + (d + k) * e
    }

    /** 1 abierto, casi 0 cerrado. Cada 2,5 a 6,5 s; uno de cada cinco, doble. */
    private fun parpadear(ahora: Long): Float {
        if (parpadeo < 0 || ahora > parpadeo + 10_000) { parpadeo = ahora + azar.nextLong(2500, 6500); segundo = false }
        val t = ahora - parpadeo
        if (t < 0) return 1f
        if (t >= PARPADEO_MS) {
            val doble = !segundo && azar.nextInt(5) == 0
            parpadeo += PARPADEO_MS + if (doble) DOBLE_MS else azar.nextLong(2500, 6500)
            segundo = doble
            return 1f
        }
        return abs(1f - 2f * t / PARPADEO_MS).coerceAtLeast(0.04f)
    }

    /** Vaivén de 2 píxeles por minuto, hasta 8 a cada lado, para no marcar la pantalla. */
    private fun vaiven(ahora: Long, cada: Int): Float { val n = (ahora / 60_000 / cada % 16).toInt(); return (if (n <= 8) n else 16 - n) * 2f - 8f }

    private fun canal(i: Int) = valor[i].roundToInt().coerceIn(0, 255)

    private fun ojo(lado: Int, abierto: Float, ahora: Long): Ojo {
        val mx = valor[0]; val my = valor[1]
        val an = min(valor[2] * mm, pantallaAncho * 0.45f)
        val base = min(valor[3] * mm, pantallaAlto - 2 * MARGEN)
        val lleno = min(base * valor[16], pantallaAlto - 2 * MARGEN)
        val al = lleno * abierto
        val cejaAncho = an * 0.72f
        // hueco por encima del centro para que quepa la ceja entera: su altura, el grosor y lo que sube al inclinarse
        val cejaArriba = base / 2 + (CEJA_ALTURA - valor[11] + 1f) * mm + abs(sin(Math.toRadians(valor[10].toDouble()))).toFloat() * cejaAncho / 2 + 1f
        val bajo = pantallaAlto - lleno / 2
        val x = (pantallaAncho / 2 + (lado * SEPARACION + mx * MIRADA_X) * mm + vaiven(ahora, 1)).coerceIn(an / 2, pantallaAncho - an / 2)
        val y = (pantallaAlto / 2 + (my * MIRADA_Y + lado * (valor[12] + valor[7])) * mm + vaiven(ahora, 3)).coerceIn(min(maxOf(lleno / 2, cejaArriba), bajo), bajo)
        val iris = min(valor[8] * mm, an * 0.5f)
        val pupila = iris * valor[9].coerceIn(0.1f, 0.9f)
        val cejaY = y - base / 2 - CEJA_ALTURA * mm + valor[11] * mm
        val color = (0xFF shl 24) or (canal(13) shl 16) or (canal(14) shl 8) or canal(15)
        return Ojo(x, y, an, al, valor[4].coerceIn(0f, 1f), valor[5].coerceIn(0f, 1f), valor[6], color,
            x + mx.coerceIn(-1f, 1f) * an * 0.16f, y + my.coerceIn(-1f, 1f) * al * 0.12f, iris, pupila, x, cejaY, valor[10], cejaAncho)
    }

    private companion object {
        const val PARTES = 17
        const val ANCHO = 36f
        const val ALTO = 45f
        const val IRIS = 12f
        const val SEPARACION = 39f
        const val MIRADA_X = 6.8f
        const val MIRADA_Y = 4.4f
        const val CEJA_ALTURA = 3.9f
        const val MARGEN = 8f
        const val FUERZA = 20f
        const val PARPADEO_MS = 170L
        const val DOBLE_MS = 220L
        val TRANQUILA = Cara(0xFF4FB8FFL)
        val CARAS = mapOf(
            Gesto.TRANQUILO to TRANQUILA,
            Gesto.SIN_MICROFONO to TRANQUILA,
            Gesto.ATENTO to Cara(0xFF35E0A1L, iris = 1.08f, pupila = 0.55f, parpado = 0f, ceja = -4f, cejaY = -1.4f, alto = 1.10f, ancho = 1.04f, ladeo = 0.6f),
            Gesto.ESCUCHA to Cara(0xFF35E0A1L, iris = 1.08f, pupila = 0.55f, parpado = 0f, ceja = -4f, cejaY = -1.4f, alto = 1.10f, ancho = 1.04f, ladeo = 0.6f),
            Gesto.PIENSA to Cara(0xFFA77BFFL, iris = 0.95f, pupila = 0.36f, parpado = 0.22f, inclinacion = 6f, sonrisa = 0.05f, ceja = 8f, cejaY = -0.6f, alto = 0.92f, mirada = 0.75f to -0.8f),
            Gesto.HABLA to Cara(0xFFFFB347L, pupila = 0.44f, parpado = 0.06f, sonrisa = 0.16f, ceja = -2f, cejaY = -0.4f, alto = 0.96f),
            Gesto.CONTENTO to Cara(0xFFFF7EB6L, iris = 1.04f, pupila = 0.48f, parpado = 0f, sonrisa = 0.46f, ceja = -6f, cejaY = -1.2f, ancho = 1.04f),
            Gesto.NO_ENTIENDE to Cara(0xFFFFD84AL, iris = 0.96f, pupila = 0.40f, parpado = 0.16f, inclinacion = -4f, ceja = 10f, cejaY = -0.8f, alto = 0.94f, mirada = -0.3f to 0.1f, desnivel = 2.5f),
            Gesto.FALLO to Cara(0xFFFF5A4FL, iris = 0.92f, pupila = 0.34f, parpado = 0.30f, inclinacion = -14f, ceja = -14f, cejaY = 0.6f, alto = 0.90f),
            Gesto.SIN_CEREBRO to Cara(0xFF8A929CL, iris = 0.90f, pupila = 0.30f, parpado = 0.34f, inclinacion = 8f, ceja = 10f, cejaY = 0.8f, alto = 0.85f, mirada = 0f to 0.5f),
            Gesto.DORMIDO to Cara(0xFF2B5F7AL, iris = 0.90f, pupila = 0.30f, parpado = 0.94f, sonrisa = 0.04f, cejaY = 1.0f, alto = 0.80f, ancho = 1.02f, mirada = 0f to 0.4f),
        )
    }
}
