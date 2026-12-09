package es.sofia.robot

import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream

class ModeloNombre(val umbral: Float, val w1: FloatArray, val b1: FloatArray, val w2: FloatArray, val b2: Float)

/** Lee el `.npz` que entrena `train_wake_word.py`: un zip con una matriz de numpy por archivo. */
object Npz {
    fun leerNombre(bytes: ByteArray): ModeloNombre {
        val m = matrices(bytes)
        fun f(n: String, tam: Int): FloatArray = m[n]?.takeIf { it.size == tam } ?: throw ErrorProtocolo("modelo del nombre incompleto: $n")
        return ModeloNombre(f("threshold", 1)[0], f("w1", Nombre.ENTRADAS * Nombre.OCULTAS), f("b1", Nombre.OCULTAS), f("w2", Nombre.OCULTAS), f("b2", 1)[0])
    }

    private fun matrices(bytes: ByteArray): Map<String, FloatArray> {
        val r = mutableMapOf<String, FloatArray>()
        try {
            ZipInputStream(bytes.inputStream()).use { z ->
                while (true) {
                    val e = z.nextEntry ?: break
                    flotantes(z.readBytes())?.let { r[e.name.removeSuffix(".npy")] = it }
                }
            }
        } catch (e: IOException) {
            throw ErrorProtocolo("modelo del nombre dañado: ${e.message}")
        }
        return r
    }

    /** Solo interesan las matrices float32; los textos se ignoran. */
    private fun flotantes(npy: ByteArray): FloatArray? {
        if (npy.size < 10 || npy[0] != 0x93.toByte()) throw ErrorProtocolo("matriz de numpy dañada")
        val b = ByteBuffer.wrap(npy).order(ByteOrder.LITTLE_ENDIAN)
        val (inicio, largo) = if (npy[6].toInt() == 1) 10 to (b.getShort(8).toInt() and 0xFFFF) else 12 to b.getInt(8)
        if (largo < 0 || inicio + largo > npy.size) throw ErrorProtocolo("matriz de numpy dañada")
        val cabecera = npy.decodeToString(inicio, inicio + largo)
        if ("'<f4'" !in cabecera) return null
        if ("'fortran_order': True" in cabecera) throw ErrorProtocolo("orden de matriz no admitido")
        b.position(inicio + largo)
        return b.slice().order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().let { f -> FloatArray(f.remaining()).also { f.get(it) } }
    }
}
