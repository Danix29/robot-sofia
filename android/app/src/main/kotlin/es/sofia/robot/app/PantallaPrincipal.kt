package es.sofia.robot.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import es.sofia.robot.Avisos
import es.sofia.robot.Version
import android.content.pm.PackageInstaller
import android.os.SystemClock
import android.widget.Toast
import es.sofia.robot.Cliente
import es.sofia.robot.Cuidado
import es.sofia.robot.ErrorEmparejar
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** La cara. Un toque hace de botón; mantener 3 segundos abre el menú. */
class PantallaPrincipal : ComponentActivity(), ServiceConnection {
    private var robot: RobotServicio? = null
    private var enlazado = false
    private lateinit var ojos: VistaOjos
    private lateinit var marco: FrameLayout
    private var observar: Job? = null
    private val permisos = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { preparar(pedido = true) }

    override fun onCreate(estado: Bundle?) {
        super.onCreate(estado)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        volumeControlStream = AudioManager.STREAM_VOICE_CALL   // las teclas de volumen cambian el de su voz
        ojos = VistaOjos(this).also(::tacto)
        marco = FrameLayout(this)
        setContentView(marco)
    }

    /** Al pasar de un apaisado al contrario no cambia la configuración: solo avisa la pantalla. */
    private val giros = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(id: Int) = Unit
        override fun onDisplayRemoved(id: Int) = Unit
        override fun onDisplayChanged(id: Int) { robot?.girado(display.rotation) }
    }

    override fun onStart() {
        super.onStart()
        getSystemService(DisplayManager::class.java).registerDisplayListener(giros, null)
        preparar(pedido = false)
        mirarActualizacion()
    }

    /** Al abrir o volver a la app, y como mucho cada 10 minutos: si GitHub tiene una versión nueva, la ofrece. */
    private fun mirarActualizacion() {
        val a = Actualizador(this)
        pendiente?.let { apk -> if (packageManager.canRequestPackageInstalls()) { pendiente = null; a.instalar(apk) }; return }
        if (!avisos.toca()) return
        lifecycleScope.launch {
            val v = a.ultima() ?: return@launch
            if (!avisos.avisar(v, a.instalada) || isFinishing) return@launch
            AlertDialog.Builder(this@PantallaPrincipal).setTitle(R.string.actualizacion).setMessage(getString(R.string.actualizacion_hay, v.nombre))
                .setPositiveButton(R.string.actualizar) { _, _ -> actualizar(a, v) }
                .setNegativeButton(R.string.ahora_no) { _, _ -> avisos.ahoraNo(v) }
                .setOnCancelListener { avisos.ahoraNo(v) }.show()
        }
    }

    private fun actualizar(a: Actualizador, v: Version) {
        var trabajo: Job? = null
        val d = AlertDialog.Builder(this).setTitle(R.string.actualizacion).setMessage(getString(R.string.descargando, 0)).setCancelable(false)
            .setNegativeButton(R.string.cancelar) { _, _ -> trabajo?.cancel() }.show()
        trabajo = lifecycleScope.launch {
            val apk = a.descargar(v) { pct -> d.setMessage(getString(R.string.descargando, pct)) }
            d.dismiss()
            when {
                apk == null -> AlertDialog.Builder(this@PantallaPrincipal).setMessage(R.string.descarga_fallo).setPositiveButton(R.string.cerrar, null).show()
                !a.instalar(apk) -> { pendiente = apk; Toast.makeText(this@PantallaPrincipal, R.string.permitir_instalar, Toast.LENGTH_LONG).show() }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action != Actualizador.ACCION) return
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)?.let { startActivity(it) }
            PackageInstaller.STATUS_SUCCESS -> Unit
            else -> AlertDialog.Builder(this).setMessage(R.string.instalacion_fallo).setPositiveButton(R.string.cerrar, null).show()
        }
    }

    override fun onStop() {
        super.onStop()
        getSystemService(DisplayManager::class.java).unregisterDisplayListener(giros)
        observar?.cancel()
        if (enlazado) { unbindService(this); enlazado = false; robot = null; ojos.fuente = null }
    }

    private fun tiene(p: String) = ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

    private fun preparar(pedido: Boolean) {
        if (!tiene(Manifest.permission.RECORD_AUDIO)) return pedirPermisos(pedido && !shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO))
        val i = Intent(this, RobotServicio::class.java)
        ContextCompat.startForegroundService(this, i)
        if (!enlazado) enlazado = bindService(i, this, BIND_AUTO_CREATE)
    }

    override fun onServiceConnected(n: ComponentName, b: IBinder) {
        val r = (b as RobotServicio.Enlace).servicio
        robot = r
        ojos.fuente = r
        r.girado(display.rotation)
        observar?.cancel()
        observar = lifecycleScope.launch {
            launch { r.emparejar.collect { if (it) mostrarEmparejar(r) else mostrarOjos() } }
            launch { r.cuidado.collect { brillo(r) } }
        }
    }

    override fun onServiceDisconnected(n: ComponentName) { robot = null; ojos.fuente = null }
    override fun onWindowFocusChanged(si: Boolean) { super.onWindowFocusChanged(si); if (si && ojos.parent != null) pantallaCompleta(true) }

    private fun brillo(r: RobotServicio) {
        val v = r.guardado.brillo
        val b = if (r.cuidado.value == Cuidado.NORMAL) v else if (v < 0) BRILLO_SUAVE else minOf(v, BRILLO_SUAVE)
        window.attributes = window.attributes.apply { screenBrightness = b }
    }

    private fun pantallaCompleta(si: Boolean) = window.insetsController?.run {
        systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (si) hide(WindowInsets.Type.systemBars()) else show(WindowInsets.Type.systemBars())
    }

    // ------------------------------------------------------------------ ojos
    private fun mostrarOjos() {
        marco.removeAllViews()
        marco.addView(ojos, MATCH_PARENT, MATCH_PARENT)
        pantallaCompleta(true)
    }

    @SuppressLint("ClickableViewAccessibility")               // onClick y onLongClick hacen lo mismo para quien usa TalkBack
    private fun tacto(v: View) {
        var espera: Job? = null
        v.setOnClickListener { robot?.tocar() }
        v.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> espera = lifecycleScope.launch { delay(MANTENER_MS); menu() }
                MotionEvent.ACTION_UP -> if (espera?.isActive == true) { espera?.cancel(); v.performClick() }
                MotionEvent.ACTION_CANCEL -> espera?.cancel()
            }
            true
        }
    }

    private fun menu() {
        val r = robot ?: return
        val g = r.guardado
        val opciones = listOf<Pair<Int, () -> Unit>>(
            (if (g.microfono) R.string.menu_micro_no else R.string.menu_micro_si) to { r.usarMicrofono(!g.microfono) },
            (if (g.camara) R.string.menu_camara_no else R.string.menu_camara_si) to { cambiarCamara(r) },
            R.string.menu_brillo to { elegirBrillo(r) },
            R.string.menu_estado to { AlertDialog.Builder(this).setTitle(R.string.menu_estado).setMessage(r.estado()).setPositiveButton(R.string.cerrar, null).show() },
            R.string.menu_compartir to { compartir(r) },
            R.string.menu_olvidar to { preguntarOlvidar(r) },
            R.string.menu_salir to { stopService(Intent(this, RobotServicio::class.java)); finishAndRemoveTask() },
        )
        AlertDialog.Builder(this).setTitle(R.string.menu).setItems(opciones.map { getString(it.first) }.toTypedArray()) { _, i -> opciones[i].second() }.show()
    }

    private fun cambiarCamara(r: RobotServicio) {
        r.usarCamara(!r.guardado.camara)
        if (r.guardado.camara && !tiene(Manifest.permission.CAMERA)) permisos.launch(arrayOf(Manifest.permission.CAMERA))
    }

    private fun elegirBrillo(r: RobotServicio) {
        val valores = floatArrayOf(-1f, 0.15f, 0.4f, 0.7f, 1f)
        AlertDialog.Builder(this).setTitle(R.string.menu_brillo).setItems(R.array.brillos) { _, i -> r.guardado.brillo = valores[i]; brillo(r) }.show()
    }

    private fun compartir(r: RobotServicio) {
        val u = FileProvider.getUriForFile(this, "es.sofia.robot.archivos", r.archivoRegistro())
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null))
    }

    private fun preguntarOlvidar(r: RobotServicio) {
        AlertDialog.Builder(this).setTitle(R.string.menu_olvidar).setMessage(R.string.olvidar_seguro).setPositiveButton(R.string.olvidar) { _, _ -> r.olvidar() }.setNegativeButton(R.string.cancelar, null).show()
    }

    // ------------------------------------------------------------------ primera vez
    private fun columna(f: LinearLayout.() -> Unit) {
        val m = (24 * resources.displayMetrics.density).toInt()
        val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(m * 2, m, m * 2, m); f() }
        marco.removeAllViews()
        marco.addView(ScrollView(this).apply { isFillViewport = true; fitsSystemWindows = true; addView(c) }, MATCH_PARENT, MATCH_PARENT)
        pantallaCompleta(false)
    }

    private fun LinearLayout.texto(t: CharSequence, tam: Float = 18f) = TextView(context).apply { text = t; textSize = tam; setPadding(0, 12, 0, 12) }.also { addView(it, MATCH_PARENT, WRAP_CONTENT) }
    private fun LinearLayout.campo(pista: Int, tipo: Int) = EditText(context).apply { setHint(pista); inputType = tipo; textSize = 20f; isSingleLine = true; imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI }.also { addView(it, MATCH_PARENT, WRAP_CONTENT) }
    private fun EditText.alAcabar(b: Button) = setOnEditorActionListener { _, _, _ -> if (b.isEnabled) b.performClick(); false }
    private fun LinearLayout.boton(t: Int, f: () -> Unit) = Button(context).apply { setText(t); setOnClickListener { f() } }.also { addView(it, WRAP_CONTENT, WRAP_CONTENT) }

    private fun pedirPermisos(enAjustes: Boolean) = columna {
        texto(getString(R.string.faltan_permisos), 22f)
        if (enAjustes) boton(R.string.abrir_ajustes) { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri())) }
        else boton(R.string.dar_permisos) {
            permisos.launch(listOfNotNull(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA, if (Build.VERSION.SDK_INT >= 33) Manifest.permission.POST_NOTIFICATIONS else null).toTypedArray())
        }
    }

    private fun mostrarEmparejar(r: RobotServicio) = columna {
        texto(getString(R.string.emparejar), 26f)
        r.avisoEmparejar?.let { texto(getString(it)).setTextColor(AVISO) }
        texto(getString(R.string.ayuda_direccion))
        val direccion = campo(R.string.direccion, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI).apply { setText(r.direccionAnterior) }
        val zona = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val error = TextView(context).apply { textSize = 18f; setTextColor(AVISO); accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE }
        lateinit var buscar: Button
        buscar = boton(R.string.buscar) {
            zona.removeAllViews()
            intentar(buscar, error) {
                val url = direccion.text.toString().trim().trimEnd('/').let { if ("://" in it) it else "https://$it" }
                val huella = Cliente.huella(url)
                zona.pedirCodigo(r, url, huella, error)
            }
        }
        direccion.alAcabar(buscar)
        addView(error, MATCH_PARENT, WRAP_CONTENT)
        addView(zona, MATCH_PARENT, WRAP_CONTENT)
    }

    private fun LinearLayout.pedirCodigo(r: RobotServicio, url: String, huella: String, error: TextView) {
        texto(getString(R.string.compara))
        texto(huella.chunked(24).joinToString("\n")).apply { typeface = android.graphics.Typeface.MONOSPACE; setTextIsSelectable(true) }
        val codigo = campo(R.string.codigo, InputType.TYPE_CLASS_NUMBER)
        val sitio = campo(R.string.habitacion, InputType.TYPE_CLASS_TEXT).apply { setText(R.string.habitacion_inicial) }
        lateinit var b: Button
        b = boton(R.string.conectar) { intentar(b, error) { r.conectar(Cliente.emparejar(url, codigo.text.toString().trim(), sitio.text.toString().trim().ifEmpty { getString(R.string.habitacion_inicial) }, huella)) } }
        codigo.alAcabar(b)
    }

    private fun intentar(b: Button, error: TextView, f: suspend () -> Unit) {
        error.text = ""
        window.insetsController?.hide(WindowInsets.Type.ime())  // el teclado taparía la respuesta
        b.isEnabled = false
        lifecycleScope.launch {
            try { f() } catch (e: ErrorEmparejar) { error.text = e.message } finally { b.isEnabled = true }
        }
    }

    private companion object {
        const val MANTENER_MS = 3000L; const val BRILLO_SUAVE = 0.4f; const val AVISO = 0xFFFFB020.toInt()
        val avisos = Avisos { SystemClock.elapsedRealtime() }          // sobrevive a girar la pantalla
        var pendiente: java.io.File? = null                             // descargada, esperando el permiso para instalar
    }
}
