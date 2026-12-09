package es.sofia.robot

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Un altavoz de verdad. Llama a `trozo` con el volumen de cada pedacito y para si devuelve false. */
interface Salida {
    suspend fun sonar(pcm: ShortArray, hz: Int, trozo: (Float) -> Boolean)
    fun cortar()
}

/** Dice las frases una detrás de otra y se calla al momento. */
class Altavoz(private val salida: Salida, alcance: CoroutineScope, private val alTerminar: (Int) -> Unit, private val alCambiar: (Boolean) -> Unit) {
    private class Frase(val vez: Int, val id: Int, val pcm: ShortArray, val hz: Int)

    private val cola = Channel<Frase>(Channel.UNLIMITED)
    private val cerrojo = Any()
    private var vez = 0                                      // cambia al callar: lo encolado antes ya no vale
    private var pendientes = 0
    private val nivelActual = MutableStateFlow(0f)
    val nivel: StateFlow<Float> = nivelActual

    init { alcance.launch { for (f in cola) decir(f) } }

    fun encolar(id: Int, pcm: ShortArray, hz: Int) {
        val (f, primera) = synchronized(cerrojo) { Frase(vez, id, pcm, hz) to (pendientes++ == 0) }
        if (primera) alCambiar(true)
        cola.trySend(f)
    }

    fun callar() {
        if (synchronized(cerrojo) { vez++; pendientes > 0 }) salida.cortar()
    }

    private fun vigente(f: Frase) = synchronized(cerrojo) { f.vez == vez }

    private suspend fun decir(f: Frase) {
        try {
            if (vigente(f)) salida.sonar(f.pcm, f.hz) { nivelActual.value = it; vigente(f) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {                             // un fallo del altavoz no puede dejar mudo al robot
        }
        nivelActual.value = 0f
        val ultima = synchronized(cerrojo) { --pendientes == 0 }
        alTerminar(f.id)
        if (ultima) alCambiar(false)
    }
}
