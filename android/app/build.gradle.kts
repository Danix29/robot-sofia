plugins { id("com.android.application") }

// Clave de firma de las versiones publicadas: fuera de git (herramientas/crear_clave.ps1 la crea)
val clave = providers.gradleProperty("sofiaClave").orNull

android {
    namespace = "es.sofia.robot.app"
    compileSdk = 37
    buildToolsVersion = "36.0.0"
    defaultConfig {
        applicationId = "es.sofia.robot"
        minSdk = 30
        targetSdk = 36
        versionCode = 8
        versionName = "0.8"
        // -Pemulador: para probar en el móvil simulado del portátil
        ndk { abiFilters += if (project.hasProperty("emulador")) "x86_64" else "arm64-v8a" }
    }
    signingConfigs {
        create("sofia") {
            if (clave != null) {
                storeFile = file(clave)
                storePassword = providers.gradleProperty("sofiaClaveContrasena").get()
                keyAlias = providers.gradleProperty("sofiaClaveAlias").get()
                keyPassword = storePassword
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (clave != null) signingConfig = signingConfigs.getByName("sofia")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    androidResources { noCompress += "onnx" }
    lint { abortOnError = true; warningsAsErrors = false }
}

dependencies {
    implementation(project(":nucleo"))
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.32.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-ktx:1.13.0")
    implementation("androidx.lifecycle:lifecycle-service:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.camera:camera-camera2:1.7.0")
    implementation("androidx.camera:camera-lifecycle:1.7.0")
    implementation("androidx.camera:camera-view:1.7.0")
    implementation("com.google.zxing:core:3.5.3")            // leer el QR de emparejar, sin servicios de Google
}

val modelos = file("src/main/assets/modelos/melspectrogram.onnx")
tasks.matching { it.name == "preReleaseBuild" }.configureEach { doFirst { check(clave != null) { "Falta la clave: ejecuta herramientas/crear_clave.ps1" } } }
tasks.named("preBuild") { doFirst { check(modelos.exists()) { "Faltan los modelos: ejecuta herramientas/copiar_modelos.ps1" } } }
