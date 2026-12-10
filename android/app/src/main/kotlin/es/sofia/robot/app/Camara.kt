package es.sofia.robot.app

import android.content.Context
import android.util.Size
import android.view.Surface
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import es.sofia.robot.Cara
import es.sofia.robot.Caras
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** La cámara frontal, unas pocas imágenes por segundo. Solo busca dónde hay caras; no guarda ni envía ninguna imagen. */
class Camara(private val contexto: Context, private val caras: Caras, private val alVer: (List<Cara>) -> Unit, private val alCambiar: (Boolean) -> Unit) {
    private val hilo = Executors.newSingleThreadExecutor()
    private var proveedor: ProcessCameraProvider? = null
    private var analisis: ImageAnalysis? = null
    private var pedida = false
    private var giro = Surface.ROTATION_90
    @Volatile var cadaMs = 200L
    private var ultima = 0L
    private val rgb = ByteArray(Caras.ANCHO * Caras.ALTO * 3)

    /** Desde el hilo principal. */
    fun encender(duenyo: LifecycleOwner) {
        pedida = true
        val f = ProcessCameraProvider.getInstance(contexto)
        f.addListener({
            if (!pedida) return@addListener
            try {
                val p = f.get()
                proveedor = p
                analisis?.let { p.unbind(it) }               // solo lo suyo: unbindAll tumbaría también el escáner del QR
                if (!p.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) return@addListener alCambiar(false)
                val a = ImageAnalysis.Builder().setTargetRotation(giro)
                    .setResolutionSelector(ResolutionSelector.Builder().setResolutionStrategy(ResolutionStrategy(Size(Caras.ANCHO, Caras.ALTO), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)).build())
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888).setOutputImageRotationEnabled(true)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                a.setAnalyzer(hilo, ::mirar)
                p.bindToLifecycle(duenyo, CameraSelector.DEFAULT_FRONT_CAMERA, a)
                analisis = a
                alCambiar(true)
            } catch (_: Exception) {                          // sin cámara el robot funciona igual
                alCambiar(false)
            }
        }, ContextCompat.getMainExecutor(contexto))
    }

    fun girar(g: Int) { giro = g; analisis?.targetRotation = g }

    fun apagar() {
        pedida = false
        analisis?.let { a -> proveedor?.unbind(a) }
        analisis = null
        alCambiar(false)
    }

    /** Al cerrar el servicio: para la cámara, espera al último análisis y suelta la red de caras (memoria nativa). */
    fun cerrar() {
        apagar()
        hilo.shutdown()
        runCatching { hilo.awaitTermination(1, TimeUnit.SECONDS) }
        caras.close()
    }

    private fun mirar(i: ImageProxy) = i.use {
        val ahora = System.nanoTime() / 1_000_000
        if (ahora - ultima < cadaMs) return@use
        ultima = ahora
        val plano = it.planes[0]                                  // RGBA_8888, ya girada: se lee directo, sin crear Bitmaps (antes ~7,5 MB/s de basura)
        if (Caras.desdeRgba(plano.buffer, it.width, it.height, plano.rowStride, plano.pixelStride, rgb)) alVer(caras.buscar(rgb))
    }
}
