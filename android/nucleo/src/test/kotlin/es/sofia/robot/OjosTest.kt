package es.sofia.robot

import java.awt.BasicStroke
import java.awt.Color
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.AffineTransform
import java.awt.geom.Ellipse2D
import java.awt.geom.Rectangle2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OjosTest {
    private val an = 1640f
    private val al = 720f
    private val mm = 10.25f                                   // 6,88" y 1640 x 720
    private fun ojos(semilla: Int = 1) = Ojos(an, al, mm, Random(semilla))

    /** Avanza a 30 imágenes por segundo, como en el móvil. */
    private fun Ojos.hasta(desde: Long, fin: Long): Cuadro { var c = cuadro(desde); for (t in desde..fin step 33) c = cuadro(t); return c }
    /** Sin parpadeos de por medio: el más abierto de medio segundo. */
    private fun Ojos.estable(g: Gesto): Cuadro { gesto(g, 0); hasta(0, 1500); return (1500L..2100L step 33).map { cuadro(it) }.maxBy { it.izquierdo.visible } }

    private val colores = mapOf(
        Gesto.TRANQUILO to 0x4fb8ff, Gesto.ATENTO to 0x35e0a1, Gesto.ESCUCHA to 0x35e0a1, Gesto.PIENSA to 0xa77bff,
        Gesto.HABLA to 0xffb347, Gesto.CONTENTO to 0xff7eb6, Gesto.NO_ENTIENDE to 0xffd84a, Gesto.FALLO to 0xff5a4f,
        Gesto.SIN_CEREBRO to 0x8a929c, Gesto.DORMIDO to 0x2b5f7a, Gesto.SIN_MICROFONO to 0x4fb8ff,
    )
    private fun canal(c: Int, i: Int) = (c shr (16 - 8 * i)) and 0xFF

    @Test fun `tranquila tiene ojos de 36 por 45 milimetros`() {
        val o = ojos().estable(Gesto.TRANQUILO).izquierdo
        assertEquals(36f, o.ancho / mm, 1f); assertEquals(45f, o.alto / mm, 1f)
    }

    @Test fun `cada estado tiene su color`() {
        for (g in Gesto.entries) assertEquals(0xFF000000.toInt() or colores.getValue(g), ojos().estable(g).derecho.color, "$g")
    }

    @Test fun `el color cambia poco a poco y sin pasarse`() {
        val o = ojos(); o.gesto(Gesto.ESCUCHA, 0); o.hasta(0, 1500)
        o.gesto(Gesto.PIENSA, 1500); val pronto = o.cuadro(1533).derecho.color
        assertTrue(pronto != (0xFF000000.toInt() or colores.getValue(Gesto.PIENSA)), "a los 33 ms aún no ha llegado")
        val usados = listOf(Gesto.ESCUCHA, Gesto.PIENSA, Gesto.HABLA).map { colores.getValue(it) }
        o.gesto(Gesto.HABLA, 1600)
        for (t in 1533L..3200L step 33) {
            val c = o.cuadro(t).derecho.color
            for (i in 0..2) assertTrue(canal(c, i) in usados.minOf { canal(it, i) }..usados.maxOf { canal(it, i) }, "canal $i a los $t ms")
        }
        assertEquals(0xFF000000.toInt() or colores.getValue(Gesto.HABLA), o.cuadro(3233).derecho.color)
    }

    @Test fun `al escuchar el iris crece con la voz`() {
        val callada = ojos().estable(Gesto.ESCUCHA).izquierdo; val o = ojos(); o.nivel(0.6f); val voz = o.estable(Gesto.ESCUCHA).izquierdo
        assertTrue(voz.iris - callada.iris > 0.3f * mm, "${(voz.iris - callada.iris) / mm} mm")
    }

    @Test fun `al hablar la pupila late con la voz`() {
        val callada = ojos().estable(Gesto.HABLA).izquierdo; val o = ojos(); o.nivel(0.6f); val voz = o.estable(Gesto.HABLA).izquierdo
        assertTrue(voz.pupila - callada.pupila > 0.3f * mm, "${(voz.pupila - callada.pupila) / mm} mm")
    }

    @Test fun `contenta sube el parpado de abajo`() {
        assertTrue(ojos().estable(Gesto.CONTENTO).izquierdo.sonrisa >= 0.4f)
        assertTrue(ojos().estable(Gesto.TRANQUILO).izquierdo.sonrisa < 0.01f)
    }

    @Test fun `pensando mira arriba a un lado`() {
        val c = ojos().estable(Gesto.PIENSA)
        for (q in listOf(c.izquierdo, c.derecho)) assertTrue(q.irisX > q.x + mm && q.irisY < q.y - mm)
    }

    @Test fun `el iris nunca se sale de su ojo`() {
        for (g in Gesto.entries) for (x in listOf(-1f, 1f)) for (y in listOf(-1f, 1f)) {
            val o = ojos(); o.mirar(x, y); o.nivel(5f); o.gesto(g, 0)
            for (t in 0L..1500L step 33) for (q in o.cuadro(t).let { listOf(it.izquierdo, it.derecho) }) {
                assertTrue(abs(q.irisX - q.x) <= 0.2f * q.ancho && abs(q.irisY - q.y) <= 0.2f * q.alto + 0.01f, "$g $x $y centro")
                assertTrue(q.iris <= 0.5f * q.ancho && q.pupila < q.iris, "$g $x $y tamaño")
            }
        }
    }

    @Test fun `las cejas caben en una pantalla pequeña`() {
        for (g in Gesto.entries) { val o = Ojos(1280f, 600f, 8f, Random(1)); o.mirar(0f, -1f); o.gesto(g, 0)
            for (t in 0L..1500L step 33) for (q in o.cuadro(t).let { listOf(it.izquierdo, it.derecho) }) assertTrue(q.cejaY - 8f >= 0, "$g ${q.cejaY}") }
    }

    @Test fun `las cejas no se salen por arriba en el Redmi mirando hacia arriba con voz`() {
        for (g in Gesto.entries) { val o = ojos(); o.mirar(0f, -1f); o.nivel(1f); o.gesto(g, 0)
            for (t in 0L..1500L step 33) for (q in o.cuadro(t).let { listOf(it.izquierdo, it.derecho) }) {
                val arriba = q.cejaY - mm - kotlin.math.abs(kotlin.math.sin(Math.toRadians(q.cejaGrados.toDouble()))).toFloat() * q.cejaAncho / 2
                assertTrue(arriba >= 0, "$g: la ceja asoma ${-arriba} px por encima")
                assertTrue(q.y + q.alto / 2 <= al, "$g: el ojo se sale por abajo")
            }
        }
    }

    @Test fun `la ceja no baila con la voz`() {
        val callada = ojos().estable(Gesto.ESCUCHA).izquierdo; val o = ojos(); o.nivel(1f); val voz = o.estable(Gesto.ESCUCHA).izquierdo
        assertEquals(callada.cejaY - callada.y, voz.cejaY - voz.y, 0.2f * mm)
    }

    @Test fun `sin cara mira alrededor con pequeños saltos`() {
        val o = ojos(); o.sinCara(); o.gesto(Gesto.TRANQUILO, 0)
        val xs = (0L..20_000L step 33).map { o.cuadro(it).izquierdo.x }
        val centro = an / 2 - 39 * mm
        assertTrue(xs.all { abs(it - centro) <= 0.3f * 6.8f * mm + 9f }, "se aleja demasiado")
        val muestras = xs.filterIndexed { i, _ -> i % 15 == 0 }
        assertTrue(muestras.zipWithNext().count { (a, b) -> abs(a - b) > 0.3f * mm } >= 4, "no se mueve")
        val p = ojos(); p.mirar(1f, 0f); p.hasta(0, 1500); p.sinCara()
        val ys = (1500L..3000L step 33).map { p.cuadro(it).izquierdo.x }
        assertTrue(ys.zipWithNext().all { (a, b) -> abs(a - b) <= 2f * mm }, "pega un brinco")
    }

    @Test fun `piensa con puntos y habla con onda`() {
        for (g in Gesto.entries) {
            val esperado = when (g) { Gesto.PIENSA -> Adorno.PUNTOS; Gesto.HABLA, Gesto.ESCUCHA -> Adorno.ONDA; else -> Adorno.NADA }
            assertEquals(esperado, ojos().estable(g).adorno, "$g")
        }
    }

    @Test fun `la barra roja avisa de que no oye`() { for (g in Gesto.entries) assertEquals(g == Gesto.SIN_MICROFONO, ojos().estable(g).barraRoja) }

    @Test fun `con la camara en uso siempre se ve el punto`() {
        val o = ojos(); assertEquals(false, o.cuadro(0).camaraEncendida); o.camara(true)
        for (g in Gesto.entries) { o.gesto(g, 0); assertTrue(o.hasta(0, 300).camaraEncendida) }
    }

    @Test fun `los ojos nunca se salen de la pantalla ni se montan`() {
        for (g in Gesto.entries) for (x in listOf(-1f, 0f, 1f, 9f)) for (y in listOf(-1f, 1f, -9f)) {
            val o = ojos(); o.gesto(g, 0); o.mirar(x, y); o.nivel(1f)
            for (t in 0L..1500L step 33) {
                val c = o.cuadro(t)
                for (q in listOf(c.izquierdo, c.derecho)) {
                    assertTrue(q.x - q.ancho / 2 >= 0 && q.x + q.ancho / 2 <= an, "$g $x $y ancho"); assertTrue(q.y - q.alto / 2 >= 0 && q.y + q.alto / 2 <= al, "$g $x $y alto")
                }
                assertTrue(c.izquierdo.x + c.izquierdo.ancho / 2 < c.derecho.x - c.derecho.ancho / 2, "$g separados")
            }
        }
    }

    @Test fun `mira hacia donde se le dice`() {
        val p = ojos(); p.mirar(0f, 0f); val centro = p.estable(Gesto.TRANQUILO).izquierdo
        val o = ojos(); o.mirar(1f, -1f); val q = o.estable(Gesto.TRANQUILO).izquierdo
        assertTrue(q.x > centro.x + 3 * mm && q.y < centro.y - 2 * mm)
    }

    @Test fun `parpadea cada 2,5 a 6,5 segundos`() {
        val normal = ojos().estable(Gesto.TRANQUILO).izquierdo.visible
        val o = ojos(); val cierres = mutableListOf<Long>(); var cerrado = false
        for (t in 0L..120_000L step 33) { val c = o.cuadro(t).izquierdo.visible < 0.3f * normal; if (c && !cerrado) cierres += t; cerrado = c }
        assertTrue(cierres.size in 18..60, "${cierres.size} parpadeos en 2 minutos")
        val huecos = cierres.zipWithNext { a, b -> b - a }
        for (h in huecos) assertTrue(h in 150..500 || h in 2450..6800, "$h ms")
        assertTrue(huecos.any { it <= 500 }, "nunca parpadea dos veces seguidas")
    }

    @Test fun `dormida no parpadea`() { val o = ojos(); o.gesto(Gesto.DORMIDO, 0); o.hasta(0, 1000); for (t in 1000L..20_000L step 33) assertTrue(o.cuadro(t).izquierdo.visible < 6 * mm) }

    @Test fun `al oir su nombre se abren en menos de 0,3 segundos`() {
        for (g in listOf(Gesto.ATENTO, Gesto.ESCUCHA)) {
            val fin = ojos().estable(g).izquierdo.visible
            val o = ojos(); o.gesto(Gesto.DORMIDO, 0); o.hasta(0, 1000); o.gesto(g, 1000)
            assertTrue(o.hasta(1000, 1300).izquierdo.visible >= 0.95f * fin, "$g")
        }
    }

    @Test fun `la imagen se desplaza poco a poco para no marcar la pantalla`() {
        val o = ojos(); o.mirar(0f, 0f); val xs = (1L..240L).map { o.hasta(it * 60_000 - 1000, it * 60_000 - 500).izquierdo.x }
        for ((a, b) in xs.zipWithNext()) assertTrue(abs(a - b) <= 2.1f)
        assertTrue(xs.max() - xs.min() in 8f..16.2f, "recorre ${xs.max() - xs.min()} px")
    }

    @Test fun `un salto largo de tiempo no la descoloca`() { val o = ojos(); o.cuadro(0); val c = o.cuadro(3_600_000); assertTrue(c.izquierdo.alto.isFinite() && c.izquierdo.x in 0f..an) }

    /** Deja una rejilla con todos los gestos para mirarla: build/ojos.png */
    @Test fun `dibuja todos los gestos`() {
        val img = BufferedImage(1230, 900, BufferedImage.TYPE_INT_RGB); val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        Gesto.entries.forEachIndexed { i, gesto ->
            val o = ojos(); o.nivel(0.5f); o.camara(i % 2 == 0)
            val c = o.estable(gesto); val t = g.transform
            g.translate(i % 3 * 410, i / 3 * 225); g.scale(0.25, 0.25); g.color = Color.BLACK; g.fill(Rectangle2D.Float(0f, 0f, an, al)); g.clip(Rectangle2D.Float(0f, 0f, an, al))
            c.pintar(LienzoAwt(g)); g.transform = t; g.clip = null; g.color = Color.WHITE; g.drawString(gesto.name, i % 3 * 410 + 8, i / 3 * 225 + 200)
        }
        val f = File("build/ojos.png"); f.parentFile.mkdirs(); ImageIO.write(img, "png", f)
        val celda = Gesto.entries.indexOf(Gesto.TRANQUILO); val ox = celda % 3 * 410; val oy = celda / 3 * 225
        val azul = colores.getValue(Gesto.TRANQUILO)
        val cerca = (ox until ox + 410).sumOf { x -> (oy until oy + 180).count { y -> val p = img.getRGB(x, y); (0..2).all { abs(canal(p, it) - canal(azul, it)) < 40 } } }
        assertTrue(cerca > 1200, "$cerca píxeles azules")   // el iris es un degradado: el azul exacto es solo un anillo
    }

    @Test fun `al pintar recorta cada ojo y lo suelta`() {
        fun pinta(g: Gesto, nivel: Float = 0f): Anota { val o = ojos(); o.nivel(nivel); val a = Anota(); o.estable(g).pintar(a); return a }
        val a = pinta(Gesto.TRANQUILO).llamadas
        val r = a.indices.filter { a[it] == "recortar" }; val s = a.indices.filter { a[it] == "soltar" }
        assertEquals(2, r.size); assertEquals(2, s.size)
        assertTrue(r[0] < s[0] && s[0] < r[1] && r[1] < s[1], "un recorte por ojo, sin anidar")
        assertTrue("degradado" in a.subList(r[0], s[0]) && "degradado" in a.subList(r[1], s[1]), "iris dentro del ojo")
        assertEquals(1, a.subList(s[0], r[1]).count { it == "linea" }, "ceja izquierda")
        assertEquals(1, a.drop(s[1]).count { it == "linea" }, "ceja derecha")
        val p = pinta(Gesto.PIENSA).llamadas
        assertEquals(3, p.drop(p.lastIndexOf("soltar")).count { it == "elipse" }, "tres puntos")
        assertTrue(41 in pinta(Gesto.HABLA, 0.5f).lineas, "onda de 41 puntos")
    }

    /** Apunta qué se pinta y en qué orden. */
    private class Anota : Lienzo {
        val llamadas = mutableListOf<String>(); val lineas = mutableListOf<Int>()
        override fun elipse(x: Float, y: Float, ancho: Float, alto: Float, color: Int) { llamadas += "elipse" }
        override fun aro(x: Float, y: Float, ancho: Float, alto: Float, grosor: Float, color: Int) { llamadas += "aro" }
        override fun rectangulo(x: Float, y: Float, ancho: Float, alto: Float, grados: Float, color: Int) { llamadas += "rectangulo" }
        override fun recortar(x: Float, y: Float, ancho: Float, alto: Float) { llamadas += "recortar" }
        override fun soltar() { llamadas += "soltar" }
        override fun degradado(x: Float, y: Float, radio: Float, centro: Int, medio: Int, borde: Int) { llamadas += "degradado" }
        override fun linea(xy: FloatArray, n: Int, grosor: Float, color: Int) { llamadas += "linea"; lineas += n }
    }

    private class LienzoAwt(val g: Graphics2D) : Lienzo {
        private fun girado(x: Float, y: Float, grados: Float, f: () -> Unit) { val t = AffineTransform(g.transform); g.rotate(Math.toRadians(grados.toDouble()), x.toDouble(), y.toDouble()); f(); g.transform = t }
        override fun elipse(x: Float, y: Float, ancho: Float, alto: Float, color: Int) { g.color = Color(color, true); g.fill(Ellipse2D.Float(x - ancho / 2, y - alto / 2, ancho, alto)) }
        override fun aro(x: Float, y: Float, ancho: Float, alto: Float, grosor: Float, color: Int) { g.color = Color(color, true); g.stroke = BasicStroke(grosor); g.draw(Ellipse2D.Float(x - ancho / 2, y - alto / 2, ancho, alto)) }
        override fun rectangulo(x: Float, y: Float, ancho: Float, alto: Float, grados: Float, color: Int) = girado(x, y, grados) { g.color = Color(color, true); g.fill(Rectangle2D.Float(x - ancho / 2, y - alto / 2, ancho, alto)) }
        private val recortes = ArrayDeque<java.awt.Shape?>()
        override fun recortar(x: Float, y: Float, ancho: Float, alto: Float) { recortes.addLast(g.clip); g.clip(Ellipse2D.Float(x - ancho / 2, y - alto / 2, ancho, alto)) }
        override fun soltar() { g.clip = recortes.removeLast() }
        override fun degradado(x: Float, y: Float, radio: Float, centro: Int, medio: Int, borde: Int) {
            g.paint = java.awt.RadialGradientPaint(x, y, radio, floatArrayOf(0f, 0.55f, 1f), arrayOf(Color(centro, true), Color(medio, true), Color(borde, true)))
            g.fill(Ellipse2D.Float(x - radio, y - radio, 2 * radio, 2 * radio))
        }
        override fun linea(xy: FloatArray, n: Int, grosor: Float, color: Int) {
            val camino = java.awt.geom.Path2D.Float(); camino.moveTo(xy[0], xy[1]); for (i in 1 until n) camino.lineTo(xy[2 * i], xy[2 * i + 1])
            g.color = Color(color, true); g.stroke = BasicStroke(grosor, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(camino)
        }
    }
}
