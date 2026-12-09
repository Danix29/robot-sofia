package es.sofia.robot.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import es.sofia.robot.Salida
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.math.max
import kotlin.math.sqrt

/** El altavoz del móvil, en modo conversación para que Android pueda quitar el eco del micrófono. */
class SalidaAudio(contexto: Context) : Salida {
    private val audio = contexto.getSystemService(AudioManager::class.java)
    @Volatile private var pista: AudioTrack? = null

    fun preparar() {
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        if (Build.VERSION.SDK_INT >= 31) {
            audio.availableCommunicationDevices.find { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }?.let(audio::setCommunicationDevice)
        } else {
            @Suppress("DEPRECATION")
            audio.isSpeakerphoneOn = true
        }
    }

    fun soltar() {
        if (Build.VERSION.SDK_INT >= 31) audio.clearCommunicationDevice()
        audio.mode = AudioManager.MODE_NORMAL
    }

    override suspend fun sonar(pcm: ShortArray, hz: Int, trozo: (Float) -> Boolean): Unit = withContext(Dispatchers.IO) {
        val minimo = AudioTrack.getMinBufferSize(hz, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minimo <= 0) throw IOException("el altavoz no admite $hz Hz")
        val paso = hz / 50                                    // 20 ms: lo que tarda como mucho en callarse
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(hz).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setBufferSizeInBytes(max(minimo, paso * 4)).setTransferMode(AudioTrack.MODE_STREAM).build()
        pista = t
        try {
            t.play()
            var i = 0
            while (i < pcm.size) {
                val n = minOf(paso, pcm.size - i)
                if (!trozo(volumen(pcm, i, n))) return@withContext
                val escrito = t.write(pcm, i, n)
                if (escrito < 0) throw IOException("el altavoz ha fallado ($escrito)")
                if (escrito == 0) return@withContext          // la han cortado desde otro hilo
                i += escrito
            }
            t.stop()                                          // deja sonar lo que queda
            var limite = 100
            while (t.playbackHeadPosition < pcm.size && limite-- > 0 && trozo(0f)) delay(10)
        } finally {
            pista = null
            t.release()
        }
    }

    override fun cortar() {
        try { pista?.run { pause(); flush() } } catch (_: IllegalStateException) { }  // ya había terminado
    }

    private fun volumen(x: ShortArray, desde: Int, n: Int): Float {
        var s = 0.0
        for (i in desde until desde + n) s += x[i].toDouble() * x[i]
        return (sqrt(s / max(1, n)) / 32768).toFloat()
    }
}
