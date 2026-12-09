package es.sofia.robot

/** Decide cuándo empieza y cuándo termina una frase. Igual que `pipeline/endpoint.py`. */
class Corte(private val vad: PuntuaVoz, private val esperaInicio: Double = 5.0, private val silencioFinal: Double = 0.6, private val maximo: Double = 12.0) {
    private val previas = ArrayDeque<FloatArray>()
    private val tramas = mutableListOf<FloatArray>()
    private var transcurrido = 0.0
    private var silencio = 0.0
    var empezado = false
        private set

    init { vad.reiniciar() }

    /** Devuelve true cuando la frase ha terminado, o cuando nadie ha dicho nada. */
    fun alimentar(trama: FloatArray): Boolean {
        transcurrido += SEGUNDOS_TRAMA
        val voz = vad.probabilidad(trama) >= if (empezado) SIGUE else EMPIEZA
        when {
            voz -> {
                if (!empezado) { empezado = true; tramas += previas; previas.clear() }
                silencio = 0.0
                tramas += trama
            }
            empezado -> { silencio += SEGUNDOS_TRAMA; tramas += trama }
            else -> { previas += trama; if (previas.size > PREVIAS) previas.removeFirst() }
        }
        return (!empezado && transcurrido > esperaInicio) || (empezado && silencio > silencioFinal) || transcurrido > maximo
    }

    fun audio(): FloatArray {
        val r = FloatArray(tramas.sumOf { it.size })
        var i = 0
        for (t in tramas) { t.copyInto(r, i); i += t.size }
        return r
    }

    private companion object {
        const val SEGUNDOS_TRAMA = Audio.TRAMA.toDouble() / Audio.HZ
        const val EMPIEZA = 0.5f
        const val SIGUE = 0.35f
        const val PREVIAS = 3
    }
}
