package es.sofia.robot.app

import androidx.activity.ComponentActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors

/** Lee un QR con la cámara trasera (la de delante si no hay), sin servicios de Google. Llama a [alLeer] una sola vez. */
class EscanerQr(private val actividad: ComponentActivity, private val alLeer: (String) -> Unit) {
    val vista = PreviewView(actividad)
    private val lector = MultiFormatReader().apply { setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE), DecodeHintType.TRY_HARDER to true)) }
    private val hilo = Executors.newSingleThreadExecutor()
    private var proveedor: ProcessCameraProvider? = null
    private var usos: Array<androidx.camera.core.UseCase> = emptyArray()
    @Volatile private var hecho = false
    @Volatile private var parado = false

    fun empezar(alFallar: () -> Unit) {
        val futuro = ProcessCameraProvider.getInstance(actividad)
        futuro.addListener({
            if (parado) return@addListener
            try {
                val p = futuro.get()
                val previa = Preview.Builder().build().also { it.surfaceProvider = vista.surfaceProvider }
                val analisis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build().also { it.setAnalyzer(hilo, ::leer) }
                val camara = if (p.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                usos = arrayOf(previa, analisis)
                p.bindToLifecycle(actividad, camara, *usos)
                proveedor = p
            } catch (_: Exception) {
                alFallar()
            }
        }, ContextCompat.getMainExecutor(actividad))
    }

    private fun leer(imagen: ImageProxy) {
        try {
            if (hecho) return
            val y = imagen.planes[0]
            val datos = ByteArray(y.buffer.remaining()).also { y.buffer.get(it) }
            val fuente = PlanarYUVLuminanceSource(datos, y.rowStride, imagen.height, 0, 0, imagen.width, imagen.height, false)
            val texto = runCatching { lector.decodeWithState(BinaryBitmap(HybridBinarizer(fuente))).text }.getOrNull()
            lector.reset()
            if (texto != null) { hecho = true; ContextCompat.getMainExecutor(actividad).execute { alLeer(texto) } }
        } finally {
            imagen.close()
        }
    }

    fun parar() {
        parado = true
        proveedor?.unbind(*usos)
        proveedor = null
        hilo.shutdown()
    }
}
