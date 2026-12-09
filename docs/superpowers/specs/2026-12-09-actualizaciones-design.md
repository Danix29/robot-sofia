# La app del robot se actualiza desde GitHub

## Para qué

El usuario quiere que, al abrir la app del Redmi, aparezca un aviso si hay una versión nueva y se pueda actualizar desde ahí, sin copiar APKs por cable. Si no abre la app, no debe aparecer nada. Eligió GitHub, para que funcione también fuera de casa, y publicar el proyecto entero.

## Objetivos

- Al abrir la app, o al volver a ella, se mira en GitHub la última versión publicada. Si es más nueva que la instalada, sale un aviso: «Hay una versión nueva (0.3). ¿Actualizar ahora?», con los botones Actualizar y Ahora no.
- Actualizar descarga el APK, comprueba su huella SHA-256 y abre la ventana de Android para instalarlo. La primera vez, Android pide permitir «instalar apps desconocidas» para Sofía, y la app lleva al usuario a ese ajuste.
- Sin conexión, si GitHub falla o si no hay nada nuevo, no sale nada y la app sigue como siempre.
- Hay una orden en el PC que publica una versión nueva de una vez: sube el número, compila firmado, crea la versión en GitHub con el APK y su huella.

## Lo que no se hace

- No se instala en silencio: Android no lo permite a una app que no viene de la tienda.
- No se mira en segundo plano ni con notificaciones; solo al abrir la app.
- La app no lleva tokens ni contraseñas de GitHub.

## Lo que sería un fracaso

- Que alguien con acceso al repositorio pueda colar una app falsa.
- Que el aviso salga mientras el robot está funcionando solo, sin que nadie haya abierto la app.
- Que perder la conexión deje la app colgada o con errores a la vista.

## Formas de hacerlo

1. **Versiones de GitHub (Releases) y el instalador de Android.** Se elige esta. La API pública `releases/latest` se lee sin token; el APK y su `.sha256` van como adjuntos de la versión.
2. Un archivo `version.json` dentro del repositorio. Haría falta subir los APK de 53 MB al historial de git, que crecería sin parar.
3. Descargar con el gestor de descargas de Android. Da menos control para comprobar la huella antes de instalar.

## Cómo, a grandes rasgos (decisiones mías)

- **Repositorio:** `Danix29/robot-sofia`, público, con todo el proyecto. Las carpetas que ya ignora git no se suben: `copias-sofia/`, `voces-candidatas/`, `muestras-voz/` y lo que haya en `.gitignore`. Antes de publicar, repaso el contenido en busca de datos personales o secretos.
- **Firma:** la app se firma con una clave propia de release, guardada en `C:\Claude\.claves\` y nunca en git; su contraseña va en `~/.gradle/gradle.properties`. Android solo acepta actualizaciones con la misma firma, así que nadie puede colar otra app aunque entre en GitHub. El paso de la firma de depuración a esta obliga a reinstalar la app a mano una vez y a volver a emparejar. **Si se pierde la clave, no habrá más actualizaciones:** hay que guardarla en otro sitio.
- **Versión:** `versionCode` entero, que sube en 1 en cada publicación. La etiqueta en GitHub es `v<versionCode>` y el nombre visible es `versionName`.
- **Comprobación:** al entrar en `PantallaPrincipal` (`onResume`), como mucho una vez cada 10 minutos, en segundo plano y con 10 s de espera máxima. Si el usuario dice «Ahora no», no se vuelve a preguntar por esa versión hasta la próxima vez que abra la app.
- **Lógica sin Android en `nucleo`:** leer el JSON de la versión, comparar versiones y elegir los adjuntos `.apk` y `.sha256`. Se prueba con JSON de ejemplo. La parte de Android (descarga, huella, `PackageInstaller`, aviso) va en `app`.
- **Licencia:** ninguna por ahora, que significa todos los derechos reservados. Se puede ver, pero no reutilizar. Se puede cambiar cuando quiera el usuario.

## Lo que queda para quien lo programe

- Los textos exactos del aviso y de los errores, cortos y en español.
- Si la descarga tarda, enseñar el progreso en el mismo aviso.
