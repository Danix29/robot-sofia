package es.sofia.robot

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Lote 4B: lo que espera en el S23 mientras no hay red. Como mucho 100 (si se llena, se tira lo más viejo), nada de más de 24 h,
 * y se envía en lotes de 50 como mucho (el tope de POST /api/movil/notificaciones). Se guarda como JSON en un archivo privado.
 */
class ColaNotificaciones(
    private val tope: Int = 100,
    private val caducidadMs: Long = 24 * 3_600_000L,
    private val reloj: () -> Long = System::currentTimeMillis,
) {
    private val elementos = ArrayDeque<Notificacion>()

    val tamano: Int @Synchronized get() { purgar(); return elementos.size }

    @Synchronized fun poner(n: Notificacion) {
        elementos.addLast(n)
        while (elementos.size > tope) elementos.removeFirst()
    }

    /** Los más antiguos primero, sin quitarlos: se quitan con [quitar] cuando el servidor ha dicho que sí. */
    @Synchronized fun lote(max: Int = 50): List<Notificacion> { purgar(); return elementos.take(max) }

    @Synchronized fun quitar(enviados: List<Notificacion>) {
        val pendientes = enviados.toMutableList()
        val it = elementos.iterator()
        while (it.hasNext() && pendientes.isNotEmpty()) if (pendientes.remove(it.next())) it.remove()
    }

    @Synchronized fun vaciar() = elementos.clear()

    private fun purgar() {
        val limite = (reloj() - caducidadMs) / 1000.0
        elementos.removeAll { it.ts < limite }
    }

    @Synchronized fun aJson(): String = json.encodeToString(Guardada.serializer(), Guardada(elementos.toList()))

    @Serializable private data class Guardada(val items: List<Notificacion>)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** La cola guardada, o una vacía si el archivo no se entiende (nunca rompe la app). */
        fun deJson(texto: String, reloj: () -> Long = System::currentTimeMillis): ColaNotificaciones {
            val cola = ColaNotificaciones(reloj = reloj)
            val leida = try { json.decodeFromString(Guardada.serializer(), texto) } catch (_: SerializationException) { null } catch (_: IllegalArgumentException) { null }
            leida?.items?.forEach(cola::poner)
            return cola
        }
    }
}
