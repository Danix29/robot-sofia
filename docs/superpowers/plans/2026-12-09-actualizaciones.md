# Actualizaciones desde GitHub: plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Que la app del Redmi, al abrirse, avise de una versión nueva publicada en GitHub y la instale con la ventana de Android, y que el PC publique versiones con una orden.

**Architecture:** La lógica pura vive en `nucleo/Actualizacion.kt`: leer el JSON de la versión, comparar versiones, leer la huella y decidir cuándo mirar o avisar. Se prueba con JSON de ejemplo. `app/Actualizador.kt` descarga con OkHttp, comprueba la huella e instala con `PackageInstaller`. `PantallaPrincipal` mira al volver a primer plano. `herramientas/publicar.ps1` sube la versión, compila firmado y crea la versión en GitHub con `gh`.

**Tech Stack:** Kotlin 2.5, kotlinx-serialization-json 1.13, OkHttp 5.5 (ya los tiene `nucleo`), Android PackageInstaller, PowerShell + `gh`.

**Spec:** `docs/superpowers/specs/2026-12-09-actualizaciones-design.md`

## Global Constraints

- Repositorio `Danix29/robot-sofia`, público. Dirección de consulta: `https://api.github.com/repos/Danix29/robot-sofia/releases/latest`.
- La app no lleva tokens ni contraseñas.
- Se mira solo al abrir o volver a la app, como mucho una vez cada 10 minutos, con 10 s de espera máxima. Sin red o con errores, no se enseña nada.
- Etiqueta `v<versionCode>`; `versionName` = `0.<versionCode>`; adjuntos `sofia-robot-<versionCode>.apk` y `sofia-robot-<versionCode>.apk.sha256`.
- Clave de firma en `C:\Claude\.claves\sofia-robot.jks`, nunca en git. Contraseña y alias en `~/.gradle/gradle.properties` (`sofiaClave`, `sofiaClaveAlias`, `sofiaClaveContrasena`).
- Sin dependencias nuevas. Kotlin con `-Werror`. Commits sin coautoría de Claude.
- Publicar en GitHub (crear el repositorio, `push`, versiones) solo con el OK del usuario en ese momento.

## Review Focus

1. Un JSON de GitHub raro: sin adjuntos, etiqueta `beta`, `v0`, `v-3`, números enormes o campos que faltan. No debe haber aviso ni cierre de la app. → `un json raro no da version` (Tarea 1).
2. Un `.sha256` con mayúsculas, con el nombre del archivo detrás o con un salto de línea final: debe aceptarse. Un texto que no tiene 64 cifras hexadecimales debe rechazarse. → `la huella se lee con o sin nombre de archivo` (Tarea 1).
3. Abrir y cerrar la app muchas veces seguidas: se mira como mucho una vez cada 10 minutos. Si el reloj va hacia atrás, se vuelve a mirar. → `no mira mas de una vez cada 10 minutos` (Tarea 1).
4. «Ahora no» y volver a abrir enseguida: no se vuelve a preguntar por esa versión en los siguientes 10 minutos. Si sale una versión más nueva, sí se pregunta. → `ahora no calla esa version pero no la siguiente` (Tarea 1).
5. Descarga cortada o APK que no coincide con la huella: no se instala, se borra el archivo y se dice «La descarga ha fallado». → paso de prueba manual de la Tarea 2.

---

### Task 1: Lógica de versiones en `nucleo`

**Files:**
- Create: `android/nucleo/src/main/kotlin/es/sofia/robot/Actualizacion.kt`
- Test: `android/nucleo/src/test/kotlin/es/sofia/robot/ActualizacionTest.kt`

**Interfaces:**
- Produces:
  - `data class Version(val codigo: Int, val nombre: String, val apk: String, val huella: String)`. `apk` y `huella` son las direcciones `browser_download_url` de los dos adjuntos.
  - `fun leerVersion(json: String): Version?`: `codigo` sale de `tag_name` `v<n>` con n entre 1 y 1 000 000; `nombre` de `name`, o de la etiqueta si `name` está vacío. Devuelve `null` si falta algún adjunto, si la etiqueta no vale o si el JSON está roto. Nunca lanza excepciones.
  - `fun leerHuella(texto: String): String?`: las primeras 64 cifras hexadecimales, en minúsculas, o `null`.
  - `class Avisos(private val reloj: () -> Long)` con `fun toca(): Boolean` (mirar ahora; marca la hora) y `fun avisar(v: Version, instalada: Int): Boolean` (`v.codigo > instalada` y no está callada). Además `fun ahoraNo(v: Version)`, que calla esa versión 10 minutos.
  - `const val ULTIMA = "https://api.github.com/repos/Danix29/robot-sofia/releases/latest"`.

- [ ] **Step 1: Escribir `ActualizacionTest`**

```kotlin
@Test fun `lee la version de github`()          // JSON con tag_name "v3", name "0.3", dos assets → Version(3, "0.3", url apk, url sha256)
@Test fun `sin nombre usa la etiqueta`()         // name "" → nombre "v3"
@Test fun `un json raro no da version`()         // sin assets; "beta"; "v0"; "v-3"; "v99999999999"; sin tag_name; "{"; "" → null todas
@Test fun `la huella se lee con o sin nombre de archivo`() // "ABC…(64) *sofia-robot-3.apk\n" → minúsculas; 63 cifras → null; "hola" → null
@Test fun `solo avisa si es mas nueva`()         // avisar(v3, 3) false; avisar(v3, 2) true
@Test fun `no mira mas de una vez cada 10 minutos`() // toca() true, a los 9:59 false, a los 10:00 true; reloj hacia atrás → true
@Test fun `ahora no calla esa version pero no la siguiente`() // ahoraNo(v3): avisar(v3,2) false durante 10 min, true después; avisar(v4,2) true siempre
```

- [ ] **Step 2:** Run `./gradlew :nucleo:test --tests "*ActualizacionTest"`. Expected: FAIL (no compila).
- [ ] **Step 3:** Implementar `Actualizacion.kt` con `Json { ignoreUnknownKeys = true }` y `JsonObject`, sin clases `@Serializable`, para tolerar campos que falten.
- [ ] **Step 4:** Run `./gradlew :nucleo:test`. Expected: PASS.
- [ ] **Step 5:** Commit `feat: leer versiones de GitHub para actualizar la app`.

### Task 2: Firma, versión y actualizador en la app

**Files:**
- Modify: `android/app/build.gradle.kts`, `android/app/src/main/AndroidManifest.xml`, `android/app/src/main/res/values/textos.xml`, `android/app/src/main/kotlin/es/sofia/robot/app/PantallaPrincipal.kt`
- Create: `android/app/src/main/kotlin/es/sofia/robot/app/Actualizador.kt`, `herramientas/crear_clave.ps1`

**Interfaces:**
- Consumes: `Version`, `leerVersion`, `leerHuella`, `Avisos` y `ULTIMA` de la Tarea 1.
- Produces: `class Actualizador(contexto: Context)` con:
  - `suspend fun ultima(): Version?`: GET a `ULTIMA` con `Accept: application/vnd.github+json`, 10 s de espera; `null` ante cualquier error.
  - `suspend fun descargar(v: Version, progreso: (Int) -> Unit): File?`: a `cacheDir/actualizacion.apk`; comprueba la huella y, si no coincide o falla, borra el archivo y devuelve `null`.
  - `fun instalar(apk: File)`: sesión de `PackageInstaller` que confirma con un `PendingIntent` hacia `PantallaPrincipal`.
  - `val instalada: Int`: `longVersionCode` del paquete.

- [ ] **Step 1:** `build.gradle.kts`:
  - `versionCode = 2`, `versionName = "0.2"`.
  - `signingConfigs { create("sofia") }`, que lee `sofiaClave`, `sofiaClaveAlias` y `sofiaClaveContrasena` de las propiedades de Gradle.
  - `buildTypes.release`: `signingConfig = signingConfigs["sofia"]`, `isMinifyEnabled = false`.
  - Si faltan las propiedades, la tarea `assembleRelease` falla con «Falta la clave: ejecuta herramientas/crear_clave.ps1». `assembleDebug` sigue funcionando sin la clave.
- [ ] **Step 2:** `herramientas/crear_clave.ps1`:
  - Crea `C:\Claude\.claves\sofia-robot.jks` con `keytool -genkeypair`: RSA 4096, 10 000 días, alias `sofia`, `CN=Sofia robot`.
  - La contraseña son 24 caracteres aleatorios.
  - Añade las tres propiedades a `~/.gradle/gradle.properties`.
  - No hace nada si la clave ya existe.
  - Al terminar dice: «Guarda una copia de C:\Claude\.claves en otro sitio: sin ella no habrá más actualizaciones».
- [ ] **Step 3:** En el manifiesto, el permiso `android.permission.REQUEST_INSTALL_PACKAGES`.
- [ ] **Step 4:** `Actualizador.kt` según su interfaz. La huella se calcula con `MessageDigest` mientras se descarga. Si `packageManager.canRequestPackageInstalls()` es falso, `instalar` abre `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` para el paquete y vuelve sin instalar.
- [ ] **Step 5:** En `PantallaPrincipal`:
  - En `onStart`, si `avisos.toca()`, se lanza `ultima()` en `lifecycleScope`. Si `avisos.avisar(v, instalada)`, sale el aviso con el texto «Hay una versión nueva (%s). ¿Actualizar ahora?» y los botones «Actualizar» y «Ahora no».
  - Al descargar, el aviso pasa a «Descargando… %d %%».
  - Si falla, el texto es «La descarga ha fallado. Prueba más tarde».
  - El `PendingIntent` de estado llega en `onNewIntent`; si trae `STATUS_PENDING_USER_ACTION`, se lanza el `Intent.EXTRA_INTENT`.
  - `Avisos` vive en el `companion`, para que sobreviva a girar la pantalla.
- [ ] **Step 6:** Run `./gradlew :nucleo:test :app:lintDebug :app:assembleDebug`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 7:** Commit `feat: la app avisa e instala las versiones nuevas de GitHub`.

### Task 3: Publicar con una orden

**Files:**
- Create: `herramientas/publicar.ps1`, `README.md`
- Modify: `.gitignore` (añadir `*.jks`, `*.keystore`, `local.properties`)

**Interfaces:**
- Consumes: el `signingConfig` y la `versionCode` de la Tarea 2.

- [ ] **Step 1:** `publicar.ps1`:
  - Exige el árbol de git limpio y que exista `gh`.
  - Sube `versionCode` en 1 y pone `versionName = "0.<n>"` en `build.gradle.kts`.
  - Ejecuta `./gradlew :nucleo:test :app:assembleRelease`, copia el APK a `build/publicar/sofia-robot-<n>.apk` y escribe su `.sha256` como `<huella>  sofia-robot-<n>.apk`.
  - Hace commit «versión 0.<n>», etiqueta `v<n>`, `git push` con las etiquetas y `gh release create v<n> <apk> <sha256> --title "0.<n>" --notes "<texto del parámetro -Notas>"`.
  - Si algo falla antes del `push`, deshace el cambio de versión.
- [ ] **Step 2:** `README.md` corto, en español: qué es, carpetas, cómo compilar, cómo publicar y que las piezas están en `impresion/`.
- [ ] **Step 3:** Run `pwsh -NoProfile -File herramientas/publicar.ps1 -Prueba`: hace todo menos commit, `push` y release, y enseña lo que haría. Expected: APK firmado en `build/publicar/` y `apksigner verify --print-certs` con `CN=Sofia robot`.
- [ ] **Step 4:** Commit `feat: publicar versiones de la app en GitHub`.

### Task 4: Repaso y primera publicación (con OK del usuario)

- [ ] **Step 1:** Repasar `git ls-files` y el historial (`git log -p`), buscando:
  - correos, contraseñas, tokens o claves (`BEGIN`, `token`, `password`, `@gmail`);
  - las IPs de casa;
  - nombres de personas y datos privados.

  Enseñar la lista al usuario.
- [ ] **Step 2:** Con su OK: `gh repo create Danix29/robot-sofia --public --source . --push`, con la rama actual como `main`.
- [ ] **Step 3:** Run `herramientas/publicar.ps1 -Notas "Primera versión con actualizaciones"`. Expected: la versión `v3` en GitHub, con dos adjuntos.
- [ ] **Step 4:** Copiar el APK al Redmi por USB y explicar al usuario que la reinstalación a mano es una sola vez: desinstalar la versión de depuración, instalar esta y volver a emparejar.
