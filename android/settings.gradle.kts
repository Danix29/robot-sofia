pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "robot-sofia"
include(":nucleo")
// La app necesita el SDK de Android (herramientas/entorno.ps1); el núcleo se prueba sin él.
val sdk = System.getenv("ANDROID_HOME")
if (sdk != null && file("$sdk/platforms/android-37.0").isDirectory) include(":app")
