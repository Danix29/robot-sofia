package es.sofia.robot.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.ActivityInfo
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
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import es.sofia.robot.Avisos
import es.sofia.robot.Version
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
    private fun mirarActualizacion(forzar: Boolean = false) {
        val a = Actualizador.de(this)
        lifecycleScope.launch {
            val guardado = a.listo()                                   // descargado y comprobado antes, aunque Android cerrara la app
            if (guardado != null && a.puedeInstalar) { instalar(a, guardado); return@launch }
            if (!forzar && !avisos.toca()) return@launch
            val v = a.ultima()
            if (v == null || v.codigo <= a.instalada) { if (forzar) Toast.makeText(this@PantallaPrincipal, R.string.sin_actualizacion, Toast.LENGTH_SHORT).show(); return@launch }
            if (!forzar && !avisos.avisar(v, a.instalada) || isFinishing) return@launch
            AlertDialog.Builder(this@PantallaPrincipal).setTitle(R.string.actualizacion).setMessage(getString(R.string.actualizacion_hay, v.nombre))
                .setPositiveButton(R.string.actualizar) { _, _ -> actualizar(a, v) }
                .setNegativeButton(R.string.ahora_no) { _, _ -> avisos.ahoraNo(v) }
                .setOnCancelListener { avisos.ahoraNo(v) }.show()
        }
    }

    private fun actualizar(a: Actualizador, v: Version) {
        if (a.ocupado) return                                         // ya se está descargando
        var trabajo: Job? = null
        val d = AlertDialog.Builder(this).setTitle(R.string.actualizacion).setMessage(getString(R.string.descargando, 0)).setCancelable(false)
            .setNegativeButton(R.string.cancelar) { _, _ -> trabajo?.cancel() }.show()
        trabajo = lifecycleScope.launch {
            val apk = a.listo()?.takeIf { it.name == es.sofia.robot.nombreApk(v.codigo) } ?: a.descargar(v) { pct -> d.setMessage(getString(R.string.descargando, pct)) }
            d.dismiss()
            if (apk == null) AlertDialog.Builder(this@PantallaPrincipal).setMessage(R.string.descarga_fallo).setPositiveButton(R.string.cerrar, null).show()
            else instalar(a, apk)
        }
    }

    private suspend fun instalar(a: Actualizador, apk: java.io.File) {
        when (a.instalar(apk)) {
            Actualizador.Resultado.INSTALANDO -> Unit
            Actualizador.Resultado.SIN_PERMISO -> Toast.makeText(this, R.string.permitir_instalar, Toast.LENGTH_LONG).show()
            Actualizador.Resultado.FALLO -> AlertDialog.Builder(this).setMessage(R.string.instalacion_fallo).setPositiveButton(R.string.cerrar, null).show()
        }
    }

    override fun onStop() {
        super.onStop()
        getSystemService(DisplayManager::class.java).unregisterDisplayListener(giros)
        observar?.cancel()
        escaner?.let { it.parar(); escaner = null; robot?.pausarCamara(false) }   // al salir de la app, el escáner no sigue escondido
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
        if (escaner == null) r.pausarCamara(false)               // una pausa que quedó de un escáner cerrado de mala manera
        observar?.cancel()
        observar = lifecycleScope.launch {
            launch { r.emparejar.collect { if (it) mostrarEmparejar(r) else mostrarOjos() } }
            launch { r.cuidado.collect { brillo(r) } }
            launch { r.cambios.collect { brillo(r); if (enAjustes) mostrarAjustes(r) } }   // lo que cambie el móvil se ve al momento
            launch { r.buscarActualizacion.collect { mirarActualizacion(forzar = true) } }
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
        escaner?.let { it.parar(); escaner = null; robot?.pausarCamara(false) }
        enAjustes = false
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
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
                MotionEvent.ACTION_DOWN -> espera = lifecycleScope.launch { delay(MANTENER_MS); robot?.let(::mostrarAjustes) }
                MotionEvent.ACTION_UP -> if (espera?.isActive == true) { espera?.cancel(); v.performClick() }
                MotionEvent.ACTION_CANCEL -> espera?.cancel()
            }
            true
        }
    }

    // ------------------------------------------------------------------ ajustes
    /** Pantalla completa de ajustes, en vertical u horizontal; se abre manteniendo el dedo 3 s sobre los ojos. */
    private var enAjustes = false

    private fun mostrarAjustes(r: RobotServicio) {
        pintarAjustes(r)
        enAjustes = true
    }

    private fun pintarAjustes(r: RobotServicio) = columna(arriba = true) {
        texto(getString(R.string.ajustes), 26f)
        texto(r.estado(), 15f)
        interruptor(R.string.ajuste_micro, r.guardado.microfono) { r.usarMicrofono(it) }
        interruptor(R.string.ajuste_camara, r.guardado.camara) { si ->
            r.usarCamara(si)
            if (si && !tiene(Manifest.permission.CAMERA)) permisos.launch(arrayOf(Manifest.permission.CAMERA))
        }
        texto(getString(R.string.menu_brillo))
        val valores = floatArrayOf(-1f, 0.15f, 0.4f, 0.7f, 1f)
        val elegido = valores.indices.minBy { kotlin.math.abs(valores[it] - r.guardado.brillo) }
        addView(RadioGroup(context).apply {
            orientation = RadioGroup.HORIZONTAL
            resources.getStringArray(R.array.brillos).forEachIndexed { i, t -> addView(RadioButton(context).apply { id = 100 + i; text = t; textSize = 16f; isChecked = i == elegido }) }
            setOnCheckedChangeListener { _, id -> r.guardado.brillo = valores[id - 100]; brillo(r) }
        }, MATCH_PARENT, WRAP_CONTENT)
        botonAncho(R.string.buscar_actualizacion) { mirarActualizacion(forzar = true) }
        botonAncho(R.string.menu_compartir) { compartir(r) }
        botonAncho(R.string.menu_olvidar) { preguntarOlvidar(r) }
        botonAncho(R.string.menu_salir) { stopService(Intent(this@PantallaPrincipal, RobotServicio::class.java)); finishAndRemoveTask() }
        botonAncho(R.string.volver) { mostrarOjos() }
    }

    private fun compartir(r: RobotServicio) {
        val u = FileProvider.getUriForFile(this, "es.sofia.robot.archivos", r.archivoRegistro())
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null))
    }

    private fun preguntarOlvidar(r: RobotServicio) {
        AlertDialog.Builder(this).setTitle(R.string.menu_olvidar).setMessage(R.string.olvidar_seguro).setPositiveButton(R.string.olvidar) { _, _ -> r.olvidar() }.setNegativeButton(R.string.cancelar, null).show()
    }

    // ------------------------------------------------------------------ primera vez
    /** Las pantallas que no son los ojos se pueden usar en vertical: es más cómodo para escribir. */
    private fun columna(arriba: Boolean = false, f: LinearLayout.() -> Unit) {
        enAjustes = false
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        val m = (24 * resources.displayMetrics.density).toInt()
        val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = if (arriba) Gravity.TOP else Gravity.CENTER; setPadding(m, m, m, m); f() }
        marco.removeAllViews()
        marco.addView(ScrollView(this).apply { isFillViewport = true; fitsSystemWindows = true; addView(c) }, MATCH_PARENT, MATCH_PARENT)
        pantallaCompleta(false)
    }

    private fun LinearLayout.texto(t: CharSequence, tam: Float = 18f) = TextView(context).apply { text = t; textSize = tam; setPadding(0, 12, 0, 12) }.also { addView(it, MATCH_PARENT, WRAP_CONTENT) }
    private fun LinearLayout.campo(pista: Int, tipo: Int) = EditText(context).apply { setHint(pista); inputType = tipo; textSize = 20f; isSingleLine = true; imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI }.also { addView(it, MATCH_PARENT, WRAP_CONTENT) }
    private fun EditText.alAcabar(b: Button) = setOnEditorActionListener { _, _, _ -> if (b.isEnabled) b.performClick(); false }
    private fun LinearLayout.boton(t: Int, f: () -> Unit) = Button(context).apply { setText(t); setOnClickListener { f() } }.also { addView(it, WRAP_CONTENT, WRAP_CONTENT) }
    private fun LinearLayout.botonAncho(t: Int, f: () -> Unit) = Button(context).apply { setText(t); textSize = 17f; setOnClickListener { f() } }.also { addView(it, MATCH_PARENT, WRAP_CONTENT) }
    private fun LinearLayout.interruptor(t: Int, si: Boolean, f: (Boolean) -> Unit) =
        Switch(context).apply { setText(t); textSize = 18f; isChecked = si; setPadding(0, 24, 0, 24); setOnCheckedChangeListener { _, v -> f(v) } }.also { addView(it, MATCH_PARENT, WRAP_CONTENT) }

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
        botonAncho(R.string.escanear) { mostrarEscaner(r) }
        texto(getString(R.string.o_a_mano))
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

    // ------------------------------------------------------------------ QR
    private var escaner: EscanerQr? = null

    private fun mostrarEscaner(r: RobotServicio) {
        if (escaner != null) return
        if (!tiene(Manifest.permission.CAMERA)) { permisos.launch(arrayOf(Manifest.permission.CAMERA)); return }
        r.pausarCamara(true)                                         // la cámara de las caras deja sitio a la del QR
        val e = EscanerQr(this) { texto -> qrLeido(r, texto) }
        escaner = e
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        marco.removeAllViews()
        marco.addView(e.vista, MATCH_PARENT, MATCH_PARENT)
        marco.addView(TextView(this).apply {
            text = getString(R.string.escanear_ayuda); textSize = 18f; setBackgroundColor(0xAA000000.toInt()); setTextColor(0xFFFFFFFF.toInt()); setPadding(32, 32, 32, 32)
        }, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.TOP))
        marco.addView(Button(this).apply { setText(R.string.cancelar); setOnClickListener { cerrarEscaner(r); mostrarEmparejar(r) } },
            FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = 48 })
        e.empezar { cerrarEscaner(r); mostrarEmparejar(r); Toast.makeText(this, R.string.escanear_no, Toast.LENGTH_LONG).show() }
    }

    private fun cerrarEscaner(r: RobotServicio) { escaner?.parar(); escaner = null; r.pausarCamara(false) }

    /** Con el QR no hay que comparar la huella a ojo: la app la compara con la que trae el QR antes de mandar el código. */
    private fun qrLeido(r: RobotServicio, texto: String) {
        cerrarEscaner(r)
        val datos = es.sofia.robot.leerQr(texto)
        mostrarEmparejar(r)
        if (datos == null) { Toast.makeText(this, R.string.qr_raro, Toast.LENGTH_LONG).show(); return }
        Toast.makeText(this, R.string.qr_comprobando, Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            try {
                val huella = Cliente.huella(datos.url)
                if (!huella.equals(datos.huella, ignoreCase = true)) {
                    AlertDialog.Builder(this@PantallaPrincipal).setMessage(R.string.qr_huella).setPositiveButton(R.string.cerrar, null).show()
                    return@launch
                }
                r.conectar(Cliente.emparejar(datos.url, datos.codigo, getString(R.string.habitacion_inicial), huella))
            } catch (e: ErrorEmparejar) {
                AlertDialog.Builder(this@PantallaPrincipal).setMessage(e.message).setPositiveButton(R.string.cerrar, null).show()
            } catch (e: Exception) {
                AlertDialog.Builder(this@PantallaPrincipal).setMessage(e.message ?: e.toString()).setPositiveButton(R.string.cerrar, null).show()
            }
        }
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
    }
}
