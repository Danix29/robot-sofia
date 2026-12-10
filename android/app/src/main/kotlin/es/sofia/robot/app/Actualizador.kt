package es.sofia.robot.app

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.IntentCompat
import androidx.core.net.toUri
import es.sofia.robot.ULTIMA
import es.sofia.robot.Version
import es.sofia.robot.apkListo
import es.sofia.robot.MAX_APK
import es.sofia.robot.leerHuella
import es.sofia.robot.leerVersion
import es.sofia.robot.nombreApk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/** Busca en GitHub una versión nueva de la app, la descarga comprobando su huella y abre el instalador de Android. */
class Actualizador private constructor(private val contexto: Context) {
    enum class Resultado { INSTALANDO, SIN_PERMISO, FALLO }

    private val red = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).callTimeout(10, TimeUnit.SECONDS).build()
    private val descargas = red.newBuilder().callTimeout(0, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()
    private val cache get() = contexto.cacheDir
    private val bajando = Mutex()
    /** Hay una descarga en marcha: no se empieza otra (escribirían el mismo archivo). */
    val ocupado: Boolean get() = bajando.isLocked

    val instalada: Int get() = contexto.packageManager.getPackageInfo(contexto.packageName, 0).longVersionCode.toInt()
    val puedeInstalar: Boolean get() = contexto.packageManager.canRequestPackageInstalls()

    /** La última versión publicada, o null sin red, con errores o si la respuesta no cuadra. */
    suspend fun ultima(): Version? = withContext(Dispatchers.IO) {
        runCatching {
            red.newCall(Request.Builder().url(ULTIMA).header("Accept", "application/vnd.github+json").build()).execute().use { r ->
                if (r.isSuccessful) leerVersion(r.body.string()) else null
            }
        }.getOrNull()
    }

    /** Un APK ya descargado y comprobado, más nuevo que el instalado; borra los viejos. Sobrevive a que Android cierre la app. */
    suspend fun listo(): File? = withContext(Dispatchers.IO) {
        val nombres = cache.list()?.toList().orEmpty()
        val bueno = apkListo(nombres, instalada)
        nombres.filter { it.startsWith("actualizacion") && it != bueno }.forEach { File(cache, it).delete() }
        bueno?.let { File(cache, it) }
    }

    /** El APK en la caché si llega entero y con la huella publicada; si no, null y sin dejar nada. */
    suspend fun descargar(v: Version, progreso: (Int) -> Unit): File? = withContext(Dispatchers.IO) {
        if (!bajando.tryLock()) return@withContext null
        try { descargarSolo(v, progreso) } finally { bajando.unlock() }
    }

    private suspend fun descargarSolo(v: Version, progreso: (Int) -> Unit): File? {
        val parcial = File(cache, "actualizacion.parcial")
        val hecho = try {
            bajar(v, parcial, progreso)
        } catch (e: CancellationException) {
            parcial.delete(); throw e
        } catch (_: Exception) {
            false
        }
        if (!hecho) { parcial.delete(); return null }
        val final = File(cache, nombreApk(v.codigo))                // solo se llama así si la huella cuadra
        final.delete()
        return if (parcial.renameTo(final)) final else null.also { parcial.delete() }
    }

    private suspend fun bajar(v: Version, destino: File, progreso: (Int) -> Unit): Boolean {
        val esperada = red.newCall(Request.Builder().url(v.huella).build()).execute().use { r -> if (r.isSuccessful) leerHuella(r.body.string()) else null } ?: return false
        val suma = MessageDigest.getInstance("SHA-256")
        descargas.newCall(Request.Builder().url(v.apk).build()).execute().use { r ->
            if (!r.isSuccessful) return false
            val total = r.body.contentLength()
            if (total > MAX_APK) return false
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
                        if (leido > MAX_APK) return false            // el servidor miente sobre el tamaño: se corta
                        val pct = if (total > 0) (leido * 100 / total).toInt() else 0
                        if (pct != ultimo) { ultimo = pct; withContext(Dispatchers.Main) { progreso(pct) } }
                    }
                }
            }
        }
        return suma.digest().joinToString("") { "%02x".format(it) } == esperada
    }

    /** Abre el instalador de Android, copiando fuera del hilo de la pantalla. Sin permiso, lleva al ajuste. */
    suspend fun instalar(apk: File): Resultado {
        if (!puedeInstalar) {
            contexto.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${contexto.packageName}".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return Resultado.SIN_PERMISO
        }
        return withContext(Dispatchers.IO) {
            val instalador = contexto.packageManager.packageInstaller
            var sesion = -1
            try {
                sesion = instalador.createSession(PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setAppPackageName(contexto.packageName) })
                instalador.openSession(sesion).use { s ->
                    s.openWrite("sofia", 0, apk.length()).use { salida -> apk.inputStream().use { it.copyTo(salida) }; s.fsync(salida) }
                    // el resultado va a un receptor privado: ninguna otra app puede hacerse pasar por el instalador
                    val aviso = Intent(contexto, ResultadoInstalacion::class.java)
                    s.commit(PendingIntent.getBroadcast(contexto, sesion, aviso, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE).intentSender)
                }
                Resultado.INSTALANDO
            } catch (e: CancellationException) {
                if (sesion >= 0) runCatching { instalador.abandonSession(sesion) }
                throw e
            } catch (_: Exception) {
                if (sesion >= 0) runCatching { instalador.abandonSession(sesion) }
                Resultado.FALLO
            }
        }
    }

    companion object {
        @Volatile private var unico: Actualizador? = null

        /** Uno para toda la app: un solo cliente de red y una sola descarga a la vez. */
        fun de(contexto: Context): Actualizador = unico ?: synchronized(this) { unico ?: Actualizador(contexto.applicationContext).also { unico = it } }
    }
}

/** Lo que dice el instalador de Android. No está exportado: solo el sistema, con nuestro PendingIntent, llega aquí. */
class ResultadoInstalacion : BroadcastReceiver() {
    override fun onReceive(contexto: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION ->
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)?.let { contexto.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            PackageInstaller.STATUS_SUCCESS -> Unit
            else -> Toast.makeText(contexto, R.string.instalacion_fallo, Toast.LENGTH_LONG).show()
        }
    }
}
