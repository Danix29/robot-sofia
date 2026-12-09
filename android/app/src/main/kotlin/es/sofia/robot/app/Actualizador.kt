package es.sofia.robot.app

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.provider.Settings
import androidx.core.net.toUri
import es.sofia.robot.ULTIMA
import es.sofia.robot.Version
import es.sofia.robot.leerHuella
import es.sofia.robot.leerVersion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/** Busca en GitHub una versión nueva de la app, la descarga comprobando su huella y abre el instalador de Android. */
class Actualizador(private val contexto: Context) {
    private val red = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).callTimeout(10, TimeUnit.SECONDS).build()
    private val descargas = red.newBuilder().callTimeout(0, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()

    val instalada: Int get() = contexto.packageManager.getPackageInfo(contexto.packageName, 0).longVersionCode.toInt()

    /** La última versión publicada, o null sin red, con errores o si la respuesta no cuadra. */
    suspend fun ultima(): Version? = withContext(Dispatchers.IO) {
        runCatching {
            red.newCall(Request.Builder().url(ULTIMA).header("Accept", "application/vnd.github+json").build()).execute().use { r ->
                if (r.isSuccessful) leerVersion(r.body.string()) else null
            }
        }.getOrNull()
    }

    /** El APK en la caché si llega entero y con la huella publicada; si no, null y sin dejar nada. */
    suspend fun descargar(v: Version, progreso: (Int) -> Unit): File? = withContext(Dispatchers.IO) {
        val destino = File(contexto.cacheDir, "actualizacion.apk")
        val hecho = try {
            bajar(v, destino, progreso)
        } catch (e: CancellationException) {
            destino.delete(); throw e
        } catch (_: Exception) {
            null
        }
        hecho.also { if (it == null) destino.delete() }
    }

    private suspend fun bajar(v: Version, destino: File, progreso: (Int) -> Unit): File? {
        val esperada = red.newCall(Request.Builder().url(v.huella).build()).execute().use { r -> if (r.isSuccessful) leerHuella(r.body.string()) else null } ?: return null
        val suma = MessageDigest.getInstance("SHA-256")
        descargas.newCall(Request.Builder().url(v.apk).build()).execute().use { r ->
            if (!r.isSuccessful) return null
            val total = r.body.contentLength()
            var leido = 0L
            var ultimo = -1
            r.body.byteStream().use { entrada ->
                destino.outputStream().use { salida ->
                    val trozo = ByteArray(64 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = entrada.read(trozo)
                        if (n < 0) break
                        salida.write(trozo, 0, n); suma.update(trozo, 0, n); leido += n
                        val pct = if (total > 0) (leido * 100 / total).toInt() else 0
                        if (pct != ultimo) { ultimo = pct; withContext(Dispatchers.Main) { progreso(pct) } }
                    }
                }
            }
        }
        val hecha = suma.digest().joinToString("") { "%02x".format(it) }
        return if (hecha == esperada) destino else null
    }

    /** Abre el instalador de Android. Sin permiso para instalar apps, lleva al ajuste y devuelve false. */
    fun instalar(apk: File): Boolean {
        val pm = contexto.packageManager
        if (!pm.canRequestPackageInstalls()) {
            contexto.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${contexto.packageName}".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return false
        }
        val instalador = pm.packageInstaller
        val sesion = instalador.createSession(PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setAppPackageName(contexto.packageName) })
        instalador.openSession(sesion).use { s ->
            s.openWrite("sofia", 0, apk.length()).use { salida -> apk.inputStream().use { it.copyTo(salida) }; s.fsync(salida) }
            val aviso = Intent(contexto, PantallaPrincipal::class.java).setAction(ACCION).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            s.commit(PendingIntent.getActivity(contexto, sesion, aviso, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE).intentSender)
        }
        return true
    }

    companion object { const val ACCION = "es.sofia.robot.ACTUALIZAR" }
}
