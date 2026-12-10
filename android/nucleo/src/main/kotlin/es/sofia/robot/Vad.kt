package es.sofia.robot

/** Probabilidad de que alguien esté hablando. */
interface PuntuaVoz {
    fun reiniciar()
    fun probabilidad(x: FloatArray): Float
}

/** Silero VAD por bloques de 32 ms, con memoria entre ellos. Igual que `pipeline/vad.py`. */
class Vad(private val red: Red) : PuntuaVoz, AutoCloseable {
    private var h = FloatArray(ESTADO)
    private var c = FloatArray(ESTADO)
    private var contexto = FloatArray(CONTEXTO)
    private var pendiente = FloatArray(0)
    private var ultima = 0f

    override fun reiniciar() {
        h = FloatArray(ESTADO); c = FloatArray(ESTADO); contexto = FloatArray(CONTEXTO); pendiente = FloatArray(0); ultima = 0f
    }

    override fun probabilidad(x: FloatArray): Float {
        val datos = pendiente + x
        val bloques = datos.size / BLOQUE
        pendiente = datos.copyOfRange(bloques * BLOQUE, datos.size)
        if (bloques > 0) ultima = (0 until bloques).maxOf { bloque(datos.copyOfRange(it * BLOQUE, (it + 1) * BLOQUE)) }
        return ultima
    }

    private fun bloque(b: FloatArray): Float {
        val forma = longArrayOf(1, 1, ESTADO.toLong())
        val (p, hn, cn) = red.ejecutar(mapOf("input" to Tensor(contexto + b, longArrayOf(1, (CONTEXTO + BLOQUE).toLong())), "h" to Tensor(h, forma), "c" to Tensor(c, forma)))
        h = hn.datos
        c = cn.datos
        contexto = b.copyOfRange(BLOQUE - CONTEXTO, BLOQUE)
        return p.datos[0]
    }

    /** Suelta la sesión ONNX: cada conexión nueva trae su propio VAD. */
    override fun close() = red.close()

    private companion object {
        const val BLOQUE = 512
        const val CONTEXTO = 64
        const val ESTADO = 128
    }
}
