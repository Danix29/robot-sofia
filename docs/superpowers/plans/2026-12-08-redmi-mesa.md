# Redmi de mesa: plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** una app para el Redmi A5 con la que, apoyado en la mesa, oiga «Sofía», conteste en voz alta, muestre los ojos y te mire, y que aguante 8 h seguidas.

**Architecture:** el móvil es un satélite más de Sofía. Habla con el `LanServer` que ya existe por su protocolo `/satellite`, **sin cambiar el servidor**. Todo lo que decide va en un módulo Kotlin puro (`nucleo`), que se prueba en el portátil sin móvil; el módulo `app` solo conecta micrófono, altavoz, cámara y pantalla.

**Tech Stack:** Kotlin 2.5.0, Android Gradle Plugin 9.5.3, Gradle 9.9.3, JDK 21, OkHttp 5.5.1, ONNX Runtime 1.32.0, CameraX 1.7.0, Python 3.11 del entorno de Sofía para los datos de referencia.

**Spec:** [REDMI.md](../../../REDMI.md), apartados 5, 8, 9 y 13 (fase 1); [DISENO.md](../../../DISENO.md), apartados 5 y 10. Contrato del servidor: `C:\Claude\voice_assistant\pipeline\satellite_protocol.py`.

## Qué entra y qué no

| Entra | No entra; tendrá su propio plan |
|---|---|
| Ojos, oír el nombre, grabar, hablar, interrumpir, mirar a la cara | Claude y Gemini: en esta prueba contesta la IA local que ya usa Sofía |
| Emparejar con el código de 6 cifras | Entender y hablar dentro del móvil, sin el portátil |
| Medir calor, memoria y cortes | Bluetooth, ruedas, mapa, modo exclusivo y Guardián |

## Global Constraints

- **No se modifica ningún archivo de `C:\Claude\voice_assistant`.** Solo se lee y se ejecuta.
- Proyecto en `C:\Claude\robot-sofia\android`. Paquete `es.sofia.robot`.
- `minSdk 30`, `targetSdk 36`, `compileSdk 36`. Solo `arm64-v8a`.
- Herramientas portátiles en `C:\Claude\.tools` (`jdk21`, `android-sdk`). Nada se añade al PATH del sistema.
- Audio: 16.000 Hz, mono, int16, tramas de 1.280 muestras (80 ms).
- Ningún audio ni imagen se guarda en el móvil. Nada sale hacia otro sitio que el portátil emparejado.
- Corrutinas para esperar; prohibido `Thread.sleep` fuera de las pruebas.
- Textos de la app en español. Nombres de código en español, como en el resto del proyecto.
- Commits sin coautoría de Claude ni «Generated with Claude Code».

## Review Focus

1. **Tocas los ojos y no dices nada.** El servidor rechaza capturas de menos de 8.000 muestras sin contestar, y la app quedaría sorda 90 s. Debe volver a escuchar al momento. → Tarea 7.
2. **El portátil se apaga a media respuesta.** La app calla, pone los ojos grises y se reconecta sola sin quedarse hablando. → Tareas 6 y 8.
3. **Otro equipo se hace pasar por el portátil** en la misma wifi. La huella del certificado no coincide y no se envía la clave. → Tarea 6.
4. **Android quita el micrófono** (llamada, otra app, permiso retirado). La app lo muestra con la barra roja y lo reintenta; no finge que escucha. → Tareas 7 y 11.
5. **Sofía dice su propio nombre** por el altavoz. No debe interrumpirse a sí misma. → Tarea 7.

---

## Estructura

```
android/
  settings.gradle.kts  build.gradle.kts  gradle.properties  gradlew(.bat)
  nucleo/src/main/kotlin/es/sofia/robot/
    Protocolo.kt      tramas y mensajes del satélite
    Npz.kt            leer wake_sofia.npz
    Modelos.kt        interfaz Red y su versión con ONNX Runtime
    Vad.kt  Corte.kt  hay voz / ha terminado la frase
    Nombre.kt         detector de «Sofía»
    Cliente.kt        emparejar, conectar, reconectar
    Oyente.kt         decide cuándo grabar y cuándo interrumpir
    Altavoz.kt        cola de frases
    Ojos.kt           estado y geometría de los ojos
    Caras.kt          convertir la salida del detector en una mirada
    Salud.kt          calor, memoria y resumen de la prueba
  nucleo/src/test/kotlin/es/sofia/robot/   una prueba por archivo
  nucleo/src/test/resources/oro/           datos de referencia generados con Python
  app/src/main/kotlin/es/sofia/robot/app/
    RobotServicio.kt  PantallaPrincipal.kt  VistaOjos.kt
    Microfono.kt  SalidaAudio.kt  Camara.kt  Guardado.kt
herramientas/
  entorno.ps1  copiar_modelos.ps1  vectores.py  cerebro_prueba.py  informe.py
```

---

### Task 1: Proyecto que compila

**Files:**
- Create: `C:\Claude\robot-sofia\.gitignore`, `herramientas/entorno.ps1`, `herramientas/copiar_modelos.ps1`, todos los de Gradle, `app/src/main/AndroidManifest.xml`
- Test: `nucleo/src/test/kotlin/es/sofia/robot/HumoTest.kt`

**Interfaces:**
- Produces: `. herramientas/entorno.ps1` deja `JAVA_HOME` y `ANDROID_HOME` en la sesión. Orden de pruebas: `./gradlew :nucleo:test`. Orden de APK: `./gradlew :app:assembleDebug`.

- [ ] **Step 1:** `git init` en `C:\Claude\robot-sofia`. `.gitignore`: `**/build/`, `.gradle/`, `local.properties`, `*.apk`, `*.jks`, `__pycache__/`, `android/app/src/main/assets/modelos/`, `impresion/*.zip`. Commit inicial con los documentos y `cad`.
- [ ] **Step 2:** `entorno.ps1` descarga, si faltan, el JDK 21 de Eclipse Temurin (ZIP) y las *command line tools* de Android de `dl.google.com`, comprueba el SHA-256 publicado y los deja en `C:\Claude\.tools`. Instala `platforms;android-36`, `build-tools;36.0.0` y `platform-tools`. **No acepta la licencia del SDK por su cuenta:** si falta, para y muestra la orden `sdkmanager --licenses` para que la acepte el usuario.
- [ ] **Step 3:** `copiar_modelos.ps1` copia a `android/app/src/main/assets/modelos/` `melspectrogram.onnx` y `embedding_model.onnx` desde `C:\Claude\voice_assistant\.venv\Lib\site-packages\openwakeword\resources\models`, y descarga `version-RFB-320.onnx` (1.270.727 bytes) del repositorio `onnx/models`, carpeta `validated/vision/body_analysis/ultraface/models`.
- [ ] **Step 4:** `nucleo` es un módulo `org.jetbrains.kotlin.jvm` con `com.microsoft.onnxruntime:onnxruntime` como `compileOnly` y `testImplementation`; `app` añade `onnxruntime-android`. Dependencias de `nucleo`: OkHttp, `kotlinx-serialization-json` 1.13.0, `kotlinx-coroutines-core` 1.11.0; en pruebas, `kotlin-test-junit5`, `kotlinx-coroutines-test` y `mockwebserver3`.
- [ ] **Step 5:** prueba de humo: `assertEquals(1280, Audio.TRAMA)` y `assertEquals(16000, Audio.HZ)`, con `object Audio { const val HZ = 16000; const val TRAMA = 1280 }` en `Protocolo.kt`.
- [ ] **Step 6:** Run: `./gradlew :nucleo:test :app:assembleDebug`. Expected: `BUILD SUCCESSFUL` y `app/build/outputs/apk/debug/app-debug.apk`.
- [ ] **Step 7:** Commit `feat: proyecto Android con modulo de nucleo`.

### Task 2: Protocolo del satélite

**Files:** Create `nucleo/.../Protocolo.kt`, `herramientas/vectores.py` (parte `protocolo`); Test `ProtocoloTest.kt`

**Interfaces:**
- Produces:
```kotlin
enum class TipoAudio(val codigo: Int) { CAPTURA(1), REPRODUCIR(2) }
class ErrorProtocolo(m: String) : Exception(m)
class TramaAudio(val tipo: TipoAudio, val meta: JsonObject, val pcm: ShortArray)
object Protocolo {
    const val MAX_AUDIO = 3 * 1024 * 1024
    fun empaquetar(tipo: TipoAudio, meta: JsonObject, pcm: ShortArray): ByteArray
    fun desempaquetar(b: ByteArray): TramaAudio
    fun control(tipo: String, vararg campos: Pair<String, JsonElement>): String
    fun leerControl(t: String): JsonObject
}
```

- [ ] **Step 1:** `vectores.py` se ejecuta con `C:\Claude\voice_assistant\.venv\Scripts\python.exe`, importa `pipeline.satellite_protocol` y escribe en `oro/protocolo.json`: una trama CAPTURE con `{"score":0.75,"trigger_end":25600,"verify":true}` y PCM `[0,1,-1,32767,-32768]`, en base64.
- [ ] **Step 2:** pruebas que fallan:
```kotlin
@Test fun `la trama es identica byte a byte a la de Python`()      // assertContentEquals(oro, empaquetar(...))
@Test fun `una trama de Python se lee igual`()
@Test fun `las tramas rotas se rechazan`() {                       // las mismas de test_satellite.py
    for (b in listOf("", "01", "0900027b7d", "0100ff7b7d", "010003616263", "0100027b7d01"))
        assertFailsWith<ErrorProtocolo> { Protocolo.desempaquetar(b.hexToByteArray()) }
}
@Test fun `un control desconocido se rechaza`()                    // {"t":"borra_todo"}
```
- [ ] **Step 3:** implementar. Cabecera: tipo en 1 byte, longitud del JSON en 2 bytes *big endian*, JSON sin espacios, PCM *little endian*. Tipos de control admitidos: los 11 de `CONTROL_TYPES`.
- [ ] **Step 4:** Run `./gradlew :nucleo:test --tests "*ProtocoloTest"`. Expected: PASS.
- [ ] **Step 5:** Commit `feat: protocolo del satelite`.

### Task 3: Detectar si hay voz y cuándo termina la frase

**Files:** Create `Modelos.kt`, `Vad.kt`, `Corte.kt`; Modify `vectores.py` (partes `audio` y `vad`); Test `VadTest.kt`, `CorteTest.kt`

**Interfaces:**
- Produces:
```kotlin
class Tensor(val datos: FloatArray, val forma: LongArray)
interface Red : AutoCloseable { fun ejecutar(entradas: Map<String, Tensor>): List<Tensor> }
class RedOnnx(modelo: ByteArray, hilos: Int = 1) : Red
interface PuntuaVoz { fun reiniciar(); fun probabilidad(x: FloatArray): Float }
class Vad(red: Red) : PuntuaVoz
class Corte(vad: PuntuaVoz, esperaInicio: Double = 5.0, silencioFinal: Double = 0.6, maximo: Double = 12.0) {
    fun alimentar(trama: FloatArray): Boolean   // true: ha terminado
    val empezado: Boolean
    fun audio(): FloatArray
}
```

- [ ] **Step 1:** `vectores.py` genera con Piper, tal como lo usa Sofía (`pipeline/tts.py`), «Sofía, ¿qué hora es?» y «Enciende la luz del salón, por favor», a 16 kHz, con 1 s de silencio delante y 1,5 s detrás. Escribe `oro/frase1.pcm`, `oro/frase2.pcm` y, con `pipeline.vad.SileroVAD` y `pipeline.endpoint.Endpointer`, la probabilidad de cada trama y en qué trama corta (`oro/vad.json`). Copia `silero_vad_v6.onnx` a `oro/`.
- [ ] **Step 2:** pruebas que fallan: cada probabilidad coincide con Python con error máximo de `0.01`; `Corte` termina en la misma trama que Python en las dos frases; con 70 tramas de ceros termina a los 5 s con `audio().isEmpty()`; con voz continua termina al pasar de 12 s.
- [ ] **Step 3:** `Vad`: bloques de 512 muestras precedidos por las 64 últimas del anterior; estados `h` y `c` de forma `[1,1,128]`; devuelve el máximo de los bloques completados. `Corte`: empieza con probabilidad ≥ 0,5, sigue con ≥ 0,35 y conserva 3 tramas previas.
- [ ] **Step 4:** Run `--tests "*VadTest" --tests "*CorteTest"`. Expected: PASS. Commit `feat: deteccion de voz y fin de frase`.

### Task 4: Oír «Sofía»

**Files:** Create `Npz.kt`, `Nombre.kt`; Modify `vectores.py` (parte `nombre`); Test `NpzTest.kt`, `NombreTest.kt`

**Interfaces:**
- Consumes: `Red`, `RedOnnx`.
- Produces:
```kotlin
class ModeloNombre(val umbral: Float, val w1: FloatArray, val b1: FloatArray, val w2: FloatArray, val b2: Float)
object Npz { fun leerNombre(b: ByteArray): ModeloNombre }
interface PuntuaNombre { val umbral: Float; fun puntuar(trama: ShortArray): Float }
class Nombre(mel: Red, incrustaciones: Red, modelo: ModeloNombre) : PuntuaNombre
```

- [ ] **Step 1:** `vectores.py` pasa las dos frases por `TrainedWakeModel` y guarda la puntuación de cada trama en `oro/nombre.json`. Copia `wake_sofia.npz`, `melspectrogram.onnx` y `embedding_model.onnx` a `oro/`.
- [ ] **Step 2:** pruebas que fallan: `umbral == 0.5f`, `w1.size == 1536 * 128`, `b2 ≈ -0.045672927`; desde la trama 21, cada puntuación coincide con Python con error máximo de `0.02`; las 20 primeras son `0f`; un `.npz` cortado por la mitad lanza `ErrorProtocolo`.
- [ ] **Step 3:** implementar el camino de `openwakeword.utils.AudioFeatures._streaming_features`:
  1. Espectrograma de las últimas `1280 + 480` muestras, como float **sin dividir por 32768**; resultado `x / 10 + 2`.
  2. Se acumula en un historial que empieza con 76 filas de 32 unos; se usan las 76 últimas, con forma `[1,76,32,1]`, para sacar una incrustación de 96 números.
  3. Las 16 últimas incrustaciones, aplanadas (1.536), pasan por `relu(x·w1 + b1)·w2 + b2` y sigmoide, recortando a ±30.
- [ ] **Step 4:** Run `--tests "*NpzTest" --tests "*NombreTest"`. Expected: PASS. Commit `feat: detector del nombre igual que en el PC`.

### Task 5: Un cerebro de mentira para probar

**Files:** Create `herramientas/cerebro_prueba.py`

**Interfaces:**
- Produces: `python cerebro_prueba.py --puerto 8799` arranca el `LanServer` **real** de Sofía con un asistente falso, imprime una línea JSON `{"url","huella","pin"}` y, a cada captura, contesta con 1 s de tono de 440 Hz a 22.050 Hz por `REPRODUCIR` y después `resume`. Se cierra al cerrarse la entrada estándar.

- [ ] **Step 1:** escribirlo siguiendo el montaje `rig` y `FakeAssistant` de `C:\Claude\voice_assistant\tests\test_satellite.py`, con TLS activado y `tls_dir` en una carpeta temporal. Todos los datos del servidor van a esa carpeta: no debe abrir `assistant.db` ni `hud_devices.json` reales.
- [ ] **Step 2:** comprobarlo con el cliente de Python: `python satellite.py --state %TEMP%\prueba.json pair <url> --room mesa --pin <pin> --yes`. Expected: `Emparejado como satélite del «mesa»`.
- [ ] **Step 3:** comprobar que no ha tocado Sofía: la fecha de `assistant.db` y `hud_devices.json` es la misma antes y después. Commit `test: cerebro de prueba con el servidor real`.

### Task 6: Emparejar y mantener la conexión

**Files:** Create `Cliente.kt`; Test `ClienteTest.kt`, `ClienteRealTest.kt`

**Interfaces:**
- Consumes: `Protocolo`, `cerebro_prueba.py`.
- Produces:
```kotlin
class ErrorEmparejar(m: String) : Exception(m)
@Serializable data class Identidad(val url: String, val clave: String, val habitacion: String, val huella: String)
sealed interface Suceso {
    data class Conectado(val modeloNombre: ByteArray, val modeloVoz: ByteArray) : Suceso
    data object SinCerebro : Suceso
    data object Revocado : Suceso
    data class Frase(val id: Int, val hz: Int, val pcm: ShortArray) : Suceso
    data object Callar : Suceso
    data class Hablando(val si: Boolean) : Suceso
    data object Escucha : Suceso
    data object Sigue : Suceso
}
class Cliente(private val id: Identidad, private val alcance: CoroutineScope) {
    val sucesos: SharedFlow<Suceso>
    fun arrancar(); fun parar()
    fun enviarCaptura(pcm: ShortArray, puntos: Float, finNombre: Int, verificar: Boolean): Boolean
    fun avisar(tipo: String, vararg campos: Pair<String, JsonElement>)
    companion object {
        suspend fun huella(url: String): String                       // "AB:CD:…"
        suspend fun emparejar(url: String, pin: String, habitacion: String, huella: String): Identidad
    }
}
```

- [ ] **Step 1:** pruebas con `MockWebServer` que fallan: `una huella distinta corta antes de enviar la clave` (el servidor recibe 0 peticiones); `un pin incorrecto lanza ErrorEmparejar con el texto «El código no es correcto»`; `tras caerse espera 1, 2, 5, 10 y 30 s` (con `runTest`); `el cierre 4403 emite Revocado y no reintenta`; `al caerse a media frase emite SinCerebro`.
- [ ] **Step 2:** prueba `ClienteRealTest` que lanza `cerebro_prueba.py`, empareja, conecta, envía `frase1.pcm` y recibe una `Frase` de 22.050 Hz y luego `Sigue`, en menos de 10 s. Se omite, con un aviso, si no existe `C:\Claude\voice_assistant\.venv`.
- [ ] **Step 3:** implementar. La confianza TLS se decide **solo** por el SHA-256 del certificado guardado. `POST /api/pair` con `{"pin","kind":"satellite","room","label"}` y tipo exacto `application/json`. WebSocket en `/satellite` con `Authorization: Bearer`, latido de 15 s, `hello` con `version: 1`, espera `welcome` 10 s y descarga `/satellite/model/wake` y `/satellite/model/vad` si cambia su sello.
- [ ] **Step 4:** Run `--tests "*Cliente*"`. Expected: PASS. Commit `feat: cliente del satelite con huella fijada`.

### Task 7: Escuchar, grabar e interrumpir

**Files:** Create `Oyente.kt`; Test `OyenteTest.kt`

**Interfaces:**
- Consumes: `PuntuaNombre`, `PuntuaVoz`, `Corte`.
- Produces:
```kotlin
enum class Modo { ESPERA, GRABANDO, PENSANDO, HABLANDO, SIN_MICROFONO }
class Captura(val pcm: ShortArray, val puntos: Float, val finNombre: Int, val verificar: Boolean)
class Oyente(nombre: PuntuaNombre, nombrePropio: PuntuaNombre, nuevoCorte: (esperaInicio: Double) -> Corte, reloj: () -> Long,
             alCapturar: (Captura) -> Boolean, alDespertar: () -> Unit, alInterrumpir: () -> Unit) {
    val modo: StateFlow<Modo>; val nivel: StateFlow<Float>
    fun trama(t: ShortArray); fun tocar(); fun hablando(si: Boolean); fun seguir(); fun microfono(ok: Boolean)
    fun vozPropia(pcm: ShortArray, hz: Int)          // se llama con cada frase antes de que suene
}
```

- [ ] **Step 1:** pruebas con puntuadores falsos que fallan:
```kotlin
@Test fun `al oir el nombre la captura incluye los 1,6 s anteriores`()      // finNombre == 25600, verificar == true
@Test fun `al tocar no incluye nada anterior ni pide verificar`()           // finNombre == 0, verificar == false
@Test fun `tocar y no hablar vuelve a escuchar sin enviar nada`()           // 0 capturas, modo ESPERA
@Test fun `una captura de menos de 8000 muestras no se envia`()
@Test fun `mientras habla hace falta 0,9 para interrumpir`()                // 0,89 no; 0,90 si
@Test fun `su propia voz diciendo el nombre no la interrumpe`()             // ver Step 2
@Test fun `tocar mientras habla la interrumpe siempre`()
@Test fun `sin respuesta en 90 s vuelve a escuchar`()
@Test fun `si alCapturar devuelve false vuelve a escuchar`()                // sin conexion
@Test fun `sin microfono se nota y se recupera`()
```
- [ ] **Step 2:** implementar. Tras el nombre espera 1,2 s a que empiece la orden; tras tocar, 5 s. El detector recibe **todas** las tramas, también en pausa. Contra su propia voz: `vozPropia` convierte cada frase a 16 kHz, la pasa por `nombrePropio` (otra instancia, con su propio historial) y, si llega a 0,5, ignora interrupciones por voz mientras dure esa frase; el toque sigue funcionando.
- [ ] **Step 3:** Run `--tests "*OyenteTest"`. Expected: PASS. Commit `feat: escucha, captura e interrupcion`.

### Task 8: Hablar

**Files:** Create `nucleo/.../Altavoz.kt`, `app/.../SalidaAudio.kt`; Test `AltavozTest.kt`

**Interfaces:**
- Produces:
```kotlin
interface Salida { suspend fun sonar(pcm: ShortArray, hz: Int, nivel: (Float) -> Unit); fun cortar() }
class Altavoz(salida: Salida, alcance: CoroutineScope, alTerminar: (Int) -> Unit, alCambiar: (Boolean) -> Unit) {
    val nivel: StateFlow<Float>
    fun encolar(id: Int, pcm: ShortArray, hz: Int); fun callar()
}
```

- [ ] **Step 1:** pruebas que fallan: suenan en orden; `callar` corta la actual y olvida las demás, avisando `alTerminar` de cada una; si la salida falla, se avisa igual y suena la siguiente; `nivel` vuelve a 0 al terminar; al recibir `SinCerebro` queda callado.
- [ ] **Step 2:** `SalidaAudio` usa `AudioTrack` en `USAGE_VOICE_COMMUNICATION` por el altavoz, con trozos de 20 ms para que cortar tarde menos de 100 ms. Run y Commit `feat: cola de voz`.

### Task 9: Ojos

**Files:** Create `nucleo/.../Ojos.kt`, `app/.../VistaOjos.kt`; Test `OjosTest.kt`

**Interfaces:**
- Produces:
```kotlin
enum class Gesto { DORMIDO, TRANQUILO, ATENTO, ESCUCHA, PIENSA, HABLA, NO_ENTIENDE, CONTENTO, FALLO, SIN_CEREBRO, SIN_MICROFONO }
class Ojo(val x: Float, val y: Float, val ancho: Float, val alto: Float, val parpado: Float, val inclinacion: Float, val color: Int)
class Cuadro(val izquierdo: Ojo, val derecho: Ojo, val barraRoja: Boolean, val camaraEncendida: Boolean)
class Ojos(pantallaAncho: Float, pantallaAlto: Float, pxPorMm: Float, azar: Random) {
    fun gesto(g: Gesto, ahoraMs: Long); fun mirar(x: Float, y: Float); fun nivel(v: Float); fun camara(si: Boolean)
    fun cuadro(ahoraMs: Long): Cuadro
}
```

- [ ] **Step 1:** pruebas que fallan: a los 300 ms de pasar a `ATENTO` el ojo tiene al menos el 95 % de su alto final; diámetro tranquilo de 58 mm ± 1; `SIN_CEREBRO` es gris `#8A8F98`, `FALLO` ámbar `#FFB020` y el resto azul `#5FD0FF`; `SIN_MICROFONO` pone la barra roja; ningún ojo se sale de la pantalla con `mirar(±1, ±1)`; parpadea entre 3 y 7 s; la posición base se desplaza 2 px cada 60 s dentro de ±8 px; con la cámara en uso, siempre hay punto blanco.
- [ ] **Step 2:** aspecto de cada gesto según la tabla del apartado 5 de `docs/DISENO.md`. Cambios con amortiguación crítica de 120 ms. `VistaOjos` dibuja en `Canvas` a 30 imágenes por segundo con `Choreographer`, sin reservar memoria en cada imagen.
- [ ] **Step 3:** Run, revisar los 11 gestos en una rejilla que se guarda como PNG desde la prueba, y Commit `feat: ojos`.

### Task 10: Mirarte a la cara

**Files:** Create `nucleo/.../Caras.kt`, `app/.../Camara.kt`; Modify `vectores.py` (parte `caras`); Test `CarasTest.kt`

**Interfaces:**
- Consumes: `Red`, `Ojos.mirar`.
- Produces: `class Cara(val x: Float, val y: Float, val ancho: Float, val puntos: Float)`; `class Caras(red: Red) { fun buscar(rgb: ByteArray): List<Cara> }` con imagen de 320 × 240; `class Mirada { fun actualizar(caras: List<Cara>, ahoraMs: Long): Pair<Float, Float>? }`.

- [ ] **Step 1:** pruebas que fallan: con la imagen `oro/cara.png` encuentra una cara y su centro difiere menos de 5 px del resultado de Python; con una imagen gris, ninguna; elige la cara más ancha y no cambia a otra hasta que la supere un 30 % durante 1 s; sin caras durante 3 s devuelve `null`.
- [ ] **Step 2:** entrada `(rgb - 127) / 128` con forma `[1,3,240,320]`; salidas `scores [1,4420,2]` y `boxes [1,4420,4]` en tanto por uno; umbral 0,7 y solape máximo 0,5. `cara.png` es una cara sintética o de dominio público, **nunca una foto del usuario**.
- [ ] **Step 3:** `Camara` usa CameraX `ImageAnalysis` con la frontal, conserva solo la última imagen y procesa 5 por segundo. Solo **detecta** caras, no las identifica. Commit `feat: la mirada sigue a la persona`.

### Task 11: La app completa

**Files:** Create `RobotServicio.kt`, `PantallaPrincipal.kt`, `Microfono.kt`, `Guardado.kt`; Modify `AndroidManifest.xml`; Test `nucleo/.../DirectorTest.kt` y `Director.kt`

**Interfaces:**
- Consumes: todo lo anterior.
- Produces: `class Director(...)`, en `nucleo`, que traduce `Suceso` y `Modo` en `Gesto` y en llamadas a `Cliente`, `Oyente` y `Altavoz`.

- [ ] **Step 1:** pruebas del `Director` que fallan: turno completo con sus gestos `TRANQUILO → ESCUCHA → PIENSA → HABLA → TRANQUILO`; `Callar` silencia; `SinCerebro` a media frase calla y pone `SIN_CEREBRO`; al reconectar vuelve a `TRANQUILO`; `Revocado` lleva a emparejar de nuevo; al interrumpir envía `barge_in`; cada frase terminada envía `played` con su `id`.
- [ ] **Step 2:** `Microfono` lee `AudioRecord` con `VOICE_COMMUNICATION` y activa `AcousticEchoCanceler` si existe. Si la lectura falla o `isClientSilenced` es cierto, avisa con `microfono(false)` y reintenta cada 2 s.
- [ ] **Step 3:** `RobotServicio` es un servicio en primer plano de tipo `microphone|camera` que se arranca desde la pantalla visible. `Guardado` cifra la `Identidad` con una clave del Android Keystore. `allowBackup="false"`.
- [ ] **Step 4:** `PantallaPrincipal`: horizontal, pantalla completa y siempre encendida. Primera vez: dirección del portátil, huella para comparar con la del panel MÓVIL de Sofía y código de 6 cifras. Después, solo los ojos. **Tocar** los ojos hace de botón para hablar o callarla; **mantener 3 s** abre un menú con micrófono, cámara, brillo, estado y olvidar el portátil.
- [ ] **Step 5:** Run `./gradlew :nucleo:test :app:lintDebug :app:assembleDebug`. Expected: todo pasa, y lint sin errores. Commit `feat: app de mesa`.

### Task 12: Prueba de 8 horas

**Files:** Create `nucleo/.../Salud.kt`, `herramientas/informe.py`; Test `SaludTest.kt`; Create al terminar: `docs/pruebas/redmi-mesa.md`

**Interfaces:**
- Produces: `enum class Cuidado { NORMAL, SUAVE, PARAR }` y `class Salud { fun decidir(gradosC: Float): Cuidado }`, que recuerda el último valor, con `NORMAL` por debajo de 42, `SUAVE` desde 42 (brillo al 40 %, cámara a 1 imagen por segundo) y `PARAR` desde 45 (cámara apagada, ojos dormidos, sigue oyendo). Vuelve a `NORMAL` por debajo de 40.

- [ ] **Step 1:** pruebas que fallan de los límites anteriores con 41,9, 42, 45 y 39,9 °C, y de que no oscila entre 40 y 42.
- [ ] **Step 2:** cada 60 s se añade a un CSV interno: hora, batería, temperatura, memoria de la app, memoria libre, imágenes por segundo, reconexiones, veces que oyó el nombre y reinicios. **Sin audio, texto ni imágenes.** El menú permite compartirlo.
- [ ] **Step 3:** instalar en el Redmi. Xiaomi puede exigir SIM y cuenta para «Instalar por USB»; si ocurre, se copia el APK al móvil y se abre desde Archivos.
- [ ] **Step 4:** con el usuario, en el portátil: `.\run.ps1 --gui`, abrir el acceso de móviles y emparejar. Anotar:

| Prueba | Pasa si |
|---|---|
| «Sofía, ¿qué hora es?» a 1 m, 10 veces | Contesta bien 9 |
| Igual a 2 m, en silencio | 9 de 10 |
| A 2 m con la tele | 6 de 10 |
| Ojos tras el nombre, grabado en vídeo a cámara lenta | Menos de 0,3 s |
| Interrumpirla hablando, 10 veces | 8 de 10 |
| Apagar el portátil a media frase | Calla y se pone gris; al volver, se reconecta sola |
| 8 h enchufado, con 5 preguntas por hora | Ningún cierre y nunca más de 42 °C |
| 8 h sin decir su nombre | Se activa 1 vez como máximo |

- [ ] **Step 5:** `informe.py` resume el CSV (máximos, medias y cortes) en `docs/pruebas/redmi-mesa.md`, junto con la tabla rellena. Si algo no pasa, se apunta el dato real. Commit `docs: resultado de la prueba de mesa`.

---

## Lo que decide el resultado

- **Todo pasa:** plan siguiente, Claude y Gemini en el servidor, y en paralelo la batería y las ruedas.
- **Oye mal a 2 m:** primero grabar tu voz y entrenar «Sofía», porque el modelo actual solo conoce voces artificiales; si sigue mal, micrófono externo.
- **Se calienta o se cierra:** menos cámara y menos brillo; si no basta, versión Raspberry. Se habrán gastado 0 €.
