package es.sofia.robot.app

import android.Manifest
import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Binder
import android.os.Debug
import android.os.IBinder
import android.os.SystemClock
import android.view.Surface
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import es.sofia.robot.Caras
import es.sofia.robot.Cliente
import es.sofia.robot.Corte
import es.sofia.robot.Cuidado
import es.sofia.robot.Director
import es.sofia.robot.Gesto
import es.sofia.robot.Identidad
import es.sofia.robot.Mirada
import es.sofia.robot.Modo
import es.sofia.robot.Muestra
import es.sofia.robot.Nombre
import es.sofia.robot.Npz
import es.sofia.robot.Oidos
import es.sofia.robot.RedOnnx
import es.sofia.robot.Salud
import es.sofia.robot.Suceso
import es.sofia.robot.Vad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.io.IOException
import kotlin.math.log10
import kotlin.math.max

/** El robot en marcha. Vive mientras la app está abierta, aunque se gire la pantalla o se pase a otra app un momento. */
class RobotServicio : LifecycleService(), FuenteOjos {
    inner class Enlace : Binder() { val servicio get() = this@RobotServicio }

    lateinit var guardado: Guardado
        private set
    private lateinit var salida: SalidaAudio
    private lateinit var registro: File
    private val melPerezoso = lazy { RedOnnx(modelo("melspectrogram.onnx")) }
    private val incrustacionesPerezosas = lazy { RedOnnx(modelo("embedding_model.onnx")) }
    private val mel by melPerezoso
    private val incrustaciones by incrustacionesPerezosas
    private var camara: Camara? = null
    private var cliente: Cliente? = null
    @Volatile private var director: Director? = null
    private var tareas = listOf<Job>()
    private var escucha: Job? = null
    private var giro = Surface.ROTATION_90
    private var enlace: Job? = null
    @Volatile private var oye = false
    @Volatile private var ultimaCarga = 0
    @Volatile private var camaraEnPausa = false               // mientras se escanea un QR
    /** Sube cuando el móvil cambia algo, para que la pantalla lo aplique (el brillo es de la ventana). */
    val cambios = kotlinx.coroutines.flow.MutableStateFlow(0)
    /** El móvil pide buscar una versión nueva. */
    val buscarActualizacion = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    @Volatile private var ultimosGrados = 0f
    @Volatile private var quienMira = Mirada(-1)               // la que toca con ROTATION_90
    @Volatile private var porSegundo = 0f
    private var arranque = 0
    private val salud = Salud()

    private val cuidadoActual = MutableStateFlow(Cuidado.NORMAL)
    val cuidado: StateFlow<Cuidado> = cuidadoActual
    private val hayQueEmparejar = MutableStateFlow(false)
    val emparejar: StateFlow<Boolean> = hayQueEmparejar

    /** Por qué hay que emparejar otra vez (un texto de R.string), y la dirección que tenía. */
    var avisoEmparejar: Int? = null
        private set
    var direccionAnterior = ""
        private set

    override val gesto get() = director?.gesto?.value ?: Gesto.SIN_CEREBRO
    override val nivel get() = director?.nivel() ?: 0f
    @Volatile override var mirada: Pair<Float, Float>? = null
        private set
    @Volatile override var camaraEncendida = false
        private set
    override fun imagenes(porSegundo: Float) { this.porSegundo = porSegundo }

    override fun onBind(intent: Intent): IBinder { super.onBind(intent); return Enlace() }

    override fun onCreate() {
        super.onCreate()
        guardado = Guardado(this)
        salida = SalidaAudio(this)
        arranque = guardado.nuevoArranque()
        registro = File(filesDir, "registro/registro.csv").apply { parentFile?.mkdirs(); if (!exists()) writeText(Muestra.CABECERA + "\n") }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (!tiene(Manifest.permission.RECORD_AUDIO)) { stopSelf(); return START_NOT_STICKY }
        val tipos = ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or if (tiene(Manifest.permission.CAMERA)) ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA else 0
        ServiceCompat.startForeground(this, 1, aviso(), tipos)
        if (tareas.isEmpty()) arrancar()
        ajustarCamara()
        return START_NOT_STICKY                               // Android no deja reabrir el micrófono sin la pantalla delante
    }

    private fun arrancar() {
        salida.preparar()
        conectar(guardado.identidad)
        tareas = listOf(lifecycleScope.launch { vigilar() }, lifecycleScope.launch(Dispatchers.Default) { informar() })
        ajustarMicrofono()
    }

    fun conectar(id: Identidad?) {
        cliente?.parar()
        director?.suceso(Suceso.SinCerebro)                   // si estaba hablando, se calla
        enlace?.cancel()
        director?.cerrar()                                    // suelta sus oídos (VAD de esa conexión)
        cliente = null
        director = null
        hayQueEmparejar.value = id == null
        if (id == null) return
        guardado.identidad = id
        val c = Cliente(id, lifecycleScope)
        val d = Director(c, salida, lifecycleScope, ::oidos, SystemClock::elapsedRealtime, Dispatchers.Default.limitedParallelism(1)) { s -> lifecycleScope.launch { olvidar(s) } }
        d.alAjustes = { a -> lifecycleScope.launch { aplicar(a) } }
        d.microfono(oye)
        d.dormir(cuidadoActual.value == Cuidado.PARAR)
        cliente = c
        director = d
        enlace = lifecycleScope.launch(Dispatchers.Default) { c.sucesos.collect { s -> if (s is Suceso.Conectado) guardarClave(c); d.suceso(s) } }
        c.arrancar()
    }

    fun olvidar(motivo: Suceso? = null) {
        direccionAnterior = guardado.identidad?.url ?: direccionAnterior
        avisoEmparejar = when (motivo) {
            Suceso.HuellaCambiada -> R.string.aviso_huella
            Suceso.Revocado -> R.string.aviso_revocado
            else -> null
        }
        guardado.identidad = null
        conectar(null)
    }

    private fun oidos(s: Suceso.Conectado): Oidos {
        val m = Npz.leerNombre(s.modeloNombre)
        val vad = Vad(RedOnnx(s.modeloVoz))
        return Oidos(Nombre(mel, incrustaciones, m), Nombre(mel, incrustaciones, m).apply { calentar() }, { vad.close() }) { Corte(vad, esperaInicio = it) }
    }

    fun tocar() { director?.tocar() }

    // ------------------------------------------------------------------ micrófono y cámara
    fun usarMicrofono(si: Boolean) { guardado.microfono = si; ajustarMicrofono() }
    fun usarCamara(si: Boolean) { guardado.camara = si; ajustarCamara() }
    /** Un robot emparejado antes de la 0.7 guardó la huella del certificado: en cuanto conecta, se cambia por la de la clave, sin emparejar otra vez. */
    private fun guardarClave(c: Cliente) {
        val clave = c.claveVista ?: return
        val id = guardado.identidad ?: return
        if (!id.huella.equals(clave, ignoreCase = true)) guardado.identidad = id.copy(huella = clave)
    }

    fun pausarCamara(si: Boolean) {
        camaraEnPausa = si
        if (si) { camara?.apagar(); mirada = null } else ajustarCamara()
    }

    /** Lo que manda el móvil a través del PC: igual que tocarlo en la pantalla de ajustes. */
    private fun aplicar(a: es.sofia.robot.Ajustes) {
        a.microfono?.let { usarMicrofono(it) }
        a.camara?.let { usarCamara(it) }
        a.brillo?.let { n -> es.sofia.robot.brilloDe(n)?.let { guardado.brillo = it } }
        cambios.value++
        if (a.actualizar) buscarActualizacion.tryEmit(Unit)
        lifecycleScope.launch(Dispatchers.Default) { contar() }        // que el móvil lo vea ya
    }

    private fun ajustarMicrofono() {
        escucha?.cancel()
        escucha = null
        hayMicrofono(false)
        if (!guardado.microfono || !tiene(Manifest.permission.RECORD_AUDIO)) return
        val m = Microfono({ director?.trama(it) }, ::hayMicrofono)
        @Suppress("MissingPermission")
        escucha = lifecycleScope.launch { m.escuchar() }
    }

    private fun hayMicrofono(si: Boolean) { oye = si; director?.microfono(si) }

    private fun ajustarCamara() {
        if (camaraEnPausa) return                             // la usa el escáner del QR; la apagó pausarCamara
        val si = guardado.camara && tiene(Manifest.permission.CAMERA) && cuidadoActual.value != Cuidado.PARAR
        if (!si) { camara?.apagar(); mirada = null; return }
        val c = camara ?: Camara(this, Caras(RedOnnx(modelo("caras.onnx"), 2)), { mirada = quienMira.actualizar(it, SystemClock.elapsedRealtime()) }, { camaraEncendida = it }).also { camara = it; it.girar(giro) }
        c.cadaMs = if (cuidadoActual.value == Cuidado.NORMAL) 200 else 1000
        if (!camaraEncendida) c.encender(this)
    }

    /** La cámara está en un extremo del móvil: según cómo esté tumbado queda a un lado u otro de la cara. */
    fun girado(g: Int) {
        if (g == giro) return                                 // la pantalla avisa también de otros cambios
        giro = g
        quienMira = Mirada(if (g == Surface.ROTATION_270) 1 else -1)
        camara?.girar(g)
    }

    // ------------------------------------------------------------------ salud
    private suspend fun vigilar() {
        while (true) {
            val b = ContextCompat.registerReceiver(this, null, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
            val grados = (b?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
            val carga = b?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            ultimosGrados = grados
            ultimaCarga = carga
            val nuevo = salud.decidir(grados)
            if (nuevo != cuidadoActual.value) {
                cuidadoActual.value = nuevo
                director?.dormir(nuevo == Cuidado.PARAR)
                ajustarCamara()
            }
            val libre = ActivityManager.MemoryInfo().also { getSystemService(ActivityManager::class.java).getMemoryInfo(it) }.availMem / MB
            val d = director
            withContext(Dispatchers.IO) {
                val m = Muestra(System.currentTimeMillis(), carga, grados, (Debug.getPss() / 1024).toInt(), libre.toInt(),
                    porSegundo, max(0, d?.reconexiones ?: 0), d?.nombres ?: 0, arranque, nuevo, modoActual())
                try {
                    if (registro.length() > 5 * MB) registro.writeText(Muestra.CABECERA + "\n")
                    registro.appendText(m.csv() + "\n")
                } catch (_: IOException) { }                  // sin espacio: se queda sin apuntar, pero sigue hablando
            }
            delay(60_000)
        }
    }

    /** Cada 5 s, el nivel del micrófono para el panel del PC. */
    private suspend fun informar() {
        while (true) {
            delay(5_000)
            if (modoActual() == Modo.HABLANDO) continue       // ahora el nivel es el del altavoz
            contar()
        }
    }

    /** La salud que ve el PC y, a través de él, el móvil: nivel del micro, cara, temperatura, batería y ajustes. */
    private fun contar() {
        val db = 20 * log10(max(nivel, 1e-5f))
        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull().orEmpty()
        cliente?.avisar("health", "mic_db" to JsonPrimitive(db), "erle_db" to JsonPrimitive(0), "delay_ms" to JsonPrimitive(0), "own_voice_hits" to JsonPrimitive(0),
            "model" to JsonPrimitive("redmi"), "face" to JsonPrimitive(gesto.name), "temp_c" to JsonPrimitive(ultimosGrados), "fps" to JsonPrimitive(porSegundo),
            "version" to JsonPrimitive(version), "battery" to JsonPrimitive(ultimaCarga.coerceIn(0, 100)), "mic" to JsonPrimitive(guardado.microfono),
            "camera" to JsonPrimitive(guardado.camara), "brightness" to JsonPrimitive(es.sofia.robot.nombreBrillo(guardado.brillo)))
    }

    fun archivoRegistro() = registro
    private fun modoActual() = director?.modo ?: Modo.ESPERA

    /** Para el menú. */
    fun estado(): String {
        val conectada = getString(if (gesto == Gesto.SIN_CEREBRO) R.string.estado_sin_pc else R.string.estado_con_pc, guardado.identidad?.url.orEmpty())
        return getString(R.string.estado, conectada, ultimaCarga, ultimosGrados, porSegundo, director?.nombres ?: 0, max(0, director?.reconexiones ?: 0))
    }

    /** Si se quita la app de la lista de recientes, deja de escuchar. */
    override fun onTaskRemoved(intent: Intent?) { super.onTaskRemoved(intent); stopSelf() }

    override fun onDestroy() {
        cliente?.parar()
        enlace?.cancel()
        director?.cerrar()
        camara?.cerrar()
        salida.soltar()
        if (melPerezoso.isInitialized()) mel.close()             // memoria nativa de ONNX: el recolector de Java no la ve
        if (incrustacionesPerezosas.isInitialized()) incrustaciones.close()
        super.onDestroy()
    }

    private fun tiene(p: String) = ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED
    private fun modelo(n: String) = assets.open("modelos/$n").use { it.readBytes() }

    private fun aviso(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CANAL, getString(R.string.canal), NotificationManager.IMPORTANCE_LOW))
        return Notification.Builder(this, CANAL).setSmallIcon(R.drawable.icono).setContentTitle(getString(R.string.aviso)).setOngoing(true)
            .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, PantallaPrincipal::class.java), PendingIntent.FLAG_IMMUTABLE)).build()
    }

    private companion object { const val CANAL = "robot"; const val MB = 1024 * 1024L }
}
