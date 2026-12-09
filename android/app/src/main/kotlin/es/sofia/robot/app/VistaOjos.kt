package es.sofia.robot.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.TypedValue
import android.view.Choreographer
import android.view.View
import es.sofia.robot.Gesto
import es.sofia.robot.Lienzo
import es.sofia.robot.Ojos
import kotlin.random.Random

/** Lo que hay que mostrar ahora mismo. */
interface FuenteOjos {
    val gesto: Gesto
    val nivel: Float
    val mirada: Pair<Float, Float>?
    val camaraEncendida: Boolean
    fun imagenes(porSegundo: Float)
}

/** Dibuja los ojos a 30 imágenes por segundo mientras se ve. */
class VistaOjos(contexto: Context) : View(contexto), Choreographer.FrameCallback, Lienzo {
    var fuente: FuenteOjos? = null
    private var ojos: Ojos? = null
    private var lienzo: Canvas? = null
    private val relleno = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trazo = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val raya = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val pintura = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ovalo = RectF()
    private val recorte = Path()
    private val camino = Path()
    private var claveDegradado = 0L                           // colores y radio del degradado guardado
    private var ultima = 0L
    private var cuenta = 0
    private var desde = 0L

    init { setBackgroundColor(Color.BLACK) }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w > 0 && h > 0) ojos = Ojos(w.toFloat(), h.toFloat(), TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_MM, 1f, resources.displayMetrics), Random.Default)
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); Choreographer.getInstance().postFrameCallback(this) }
    override fun onDetachedFromWindow() { Choreographer.getInstance().removeFrameCallback(this); super.onDetachedFromWindow() }

    override fun doFrame(nanos: Long) {
        val ms = nanos / 1_000_000
        if (ms - ultima >= 30) { ultima = ms; if (isShown) invalidate() }
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        val o = ojos ?: return
        fuente?.let { f ->
            o.gesto(f.gesto, ultima)
            o.nivel(f.nivel)
            val m = f.mirada
            if (m == null) o.sinCara() else o.mirar(m.first, m.second)
            o.camara(f.camaraEncendida)
        }
        lienzo = canvas
        o.cuadro(ultima).pintar(this)
        lienzo = null
        cuenta++
        if (ultima - desde >= 5000) { if (desde > 0) fuente?.imagenes(cuenta * 1000f / (ultima - desde)); cuenta = 0; desde = ultima }
    }

    override fun elipse(x: Float, y: Float, ancho: Float, alto: Float, color: Int) {
        relleno.color = color
        lienzo?.drawOval(x - ancho / 2, y - alto / 2, x + ancho / 2, y + alto / 2, relleno)
    }

    override fun aro(x: Float, y: Float, ancho: Float, alto: Float, grosor: Float, color: Int) {
        trazo.color = color
        trazo.strokeWidth = grosor
        lienzo?.drawOval(x - ancho / 2, y - alto / 2, x + ancho / 2, y + alto / 2, trazo)
    }

    override fun rectangulo(x: Float, y: Float, ancho: Float, alto: Float, grados: Float, color: Int) {
        val c = lienzo ?: return
        relleno.color = color
        c.save()
        c.rotate(grados, x, y)
        c.drawRect(x - ancho / 2, y - alto / 2, x + ancho / 2, y + alto / 2, relleno)
        c.restore()
    }

    override fun recortar(x: Float, y: Float, ancho: Float, alto: Float) {
        val c = lienzo ?: return
        c.save()
        ovalo.set(x - ancho / 2, y - alto / 2, x + ancho / 2, y + alto / 2)
        recorte.reset()
        recorte.addOval(ovalo, Path.Direction.CW)
        c.clipPath(recorte)
    }

    override fun soltar() { lienzo?.restore() }

    /** El shader se rehace solo si cambian los colores o el radio; la posición va con translate. */
    override fun degradado(x: Float, y: Float, radio: Float, centro: Int, medio: Int, borde: Int) {
        val c = lienzo ?: return
        val r = maxOf(1, Math.round(radio))
        val clave = (centro.toLong() * 31 + medio) * 31 * 31 + borde.toLong() * 31 + r
        if (clave != claveDegradado || pintura.shader == null) {
            pintura.shader = RadialGradient(0f, 0f, r.toFloat(), intArrayOf(centro, medio, borde), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
            claveDegradado = clave
        }
        c.save()
        c.translate(x, y)
        c.drawCircle(0f, 0f, r.toFloat(), pintura)
        c.restore()
    }

    override fun linea(xy: FloatArray, n: Int, grosor: Float, color: Int) {
        val c = lienzo ?: return
        if (n < 2) return
        camino.reset()
        camino.moveTo(xy[0], xy[1])
        for (i in 1 until n) camino.lineTo(xy[2 * i], xy[2 * i + 1])
        raya.color = color
        raya.strokeWidth = grosor
        c.drawPath(camino, raya)
    }
}
