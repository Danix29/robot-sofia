package es.sofia.robot

import java.time.Instant
import java.util.Locale

enum class Cuidado { NORMAL, SUAVE, PARAR }

/** Qué hacer según lo caliente que esté el móvil, sin ir y venir entre dos estados. */
class Salud {
    private var actual = Cuidado.NORMAL

    fun decidir(gradosC: Float): Cuidado {
        actual = when {
            gradosC >= 45 -> Cuidado.PARAR
            gradosC >= 42 -> if (actual == Cuidado.PARAR) Cuidado.PARAR else Cuidado.SUAVE
            gradosC >= 40 -> if (actual == Cuidado.NORMAL) Cuidado.NORMAL else Cuidado.SUAVE
            else -> Cuidado.NORMAL
        }
        return actual
    }
}

/** Una línea del registro de la prueba larga: cómo está el móvil, nunca qué se ha dicho. */
class Muestra(
    private val horaMs: Long, private val bateria: Int, private val grados: Float, private val memoriaAppMb: Int, private val memoriaLibreMb: Int,
    private val imagenes: Float, private val reconexiones: Int, private val nombres: Int, private val arranque: Int, private val cuidado: Cuidado, private val modo: Modo,
) {
    fun csv() = listOf(Instant.ofEpochMilli(horaMs), bateria, "%.1f".format(Locale.ROOT, grados), memoriaAppMb, memoriaLibreMb, "%.1f".format(Locale.ROOT, imagenes), reconexiones, nombres, arranque, cuidado, modo).joinToString(";")

    companion object {
        const val CABECERA = "hora;bateria;grados;memoria_app_mb;memoria_libre_mb;imagenes_s;reconexiones;nombres;arranque;cuidado;modo"
    }
}
