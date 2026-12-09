package es.sofia.robot

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.nio.FloatBuffer

class Tensor(val datos: FloatArray, val forma: LongArray)

/** Una red neuronal: entradas con nombre, salidas en orden. */
interface Red : AutoCloseable {
    fun ejecutar(entradas: Map<String, Tensor>): List<Tensor>
}

class RedOnnx(modelo: ByteArray, hilos: Int = 1) : Red {
    private val entorno = OrtEnvironment.getEnvironment()
    private val sesion = OrtSession.SessionOptions().use { o ->
        o.setIntraOpNumThreads(hilos)
        o.setInterOpNumThreads(1)
        entorno.createSession(modelo, o)
    }

    override fun ejecutar(entradas: Map<String, Tensor>): List<Tensor> {
        val tensores = entradas.mapValues { (_, t) -> OnnxTensor.createTensor(entorno, FloatBuffer.wrap(t.datos), t.forma) }
        try {
            return sesion.run(tensores).use { r ->
                r.map { (_, v) -> (v as OnnxTensor).let { t -> Tensor(t.floatBuffer.let { b -> FloatArray(b.remaining()).also(b::get) }, t.info.shape) } }
            }
        } finally {
            tensores.values.forEach { it.close() }
        }
    }

    override fun close() = sesion.close()
}

fun ShortArray.aFloat(): FloatArray = FloatArray(size) { this[it] / 32768f }

fun FloatArray.aPcm(): ShortArray = ShortArray(size) { Math.rint(this[it] * 32768.0).coerceIn(-32768.0, 32767.0).toInt().toShort() }
