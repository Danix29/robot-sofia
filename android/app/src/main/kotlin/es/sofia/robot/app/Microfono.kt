package es.sofia.robot.app

import android.Manifest
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import androidx.annotation.RequiresPermission
import es.sofia.robot.Audio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/** Lee el micrófono en tramas de 80 ms. Si Android lo quita, lo dice y lo reintenta. */
class Microfono(private val alOir: (ShortArray) -> Unit, private val alCambiar: (Boolean) -> Unit) {
    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    suspend fun escuchar(): Unit = withContext(Dispatchers.IO) {
        while (isActive) {
            try {
                leer()
            } catch (_: IllegalStateException) {
            } catch (_: IllegalArgumentException) {
            } catch (_: UnsupportedOperationException) {      // Android no ha podido abrirlo ahora
            } catch (_: SecurityException) {                  // han quitado el permiso con la app abierta
            }
            ensureActive()                                    // si lo han apagado, ya no tiene nada que decir
            alCambiar(false)
            delay(REINTENTO_MS)
        }
    }

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    private suspend fun leer() {
        val r = AudioRecord.Builder().setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
            .setAudioFormat(AudioFormat.Builder().setSampleRate(Audio.HZ).setChannelMask(AudioFormat.CHANNEL_IN_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setBufferSizeInBytes(Audio.HZ * 2).build()       // 1 s: aguanta un atasco sin perder tramas
        val eco = if (AcousticEchoCanceler.isAvailable()) AcousticEchoCanceler.create(r.audioSessionId)?.apply { enabled = true } else null
        try {
            r.startRecording()
            var oye: Boolean? = null
            while (currentCoroutineContext().isActive) {
                val t = ShortArray(Audio.TRAMA)
                if (r.read(t, 0, t.size, AudioRecord.READ_BLOCKING) != t.size) return
                val ahora = r.activeRecordingConfiguration?.isClientSilenced != true   // otra app se lo ha quedado: solo llegan ceros
                if (ahora != oye) { oye = ahora; alCambiar(ahora) }
                if (ahora) alOir(t)
            }
        } finally {
            eco?.release()
            r.release()
        }
    }

    private companion object { const val REINTENTO_MS = 2000L }
}
