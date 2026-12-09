# Crea la clave con la que se firman las versiones publicadas de la app del robot.
# Va fuera de git (C:\Claude\.claves) y su contraseña en ~/.gradle/gradle.properties.
# Android solo acepta una actualización firmada con la misma clave: si se pierde, no habrá más actualizaciones.
$ErrorActionPreference = 'Stop'
$dir = 'C:\Claude\.claves'
$jks = Join-Path $dir 'sofia-robot.jks'
$props = Join-Path $HOME '.gradle\gradle.properties'
if (Test-Path $jks) { Write-Output "La clave ya existe: $jks (no se toca)"; exit 0 }

$keytool = Join-Path ((Get-ChildItem 'C:\Claude\.tools' -Directory -Filter 'jdk*' | Select-Object -First 1).FullName) 'bin\keytool.exe'
if (-not (Test-Path $keytool)) { throw "No encuentro keytool en C:\Claude\.tools\jdk*" }

$letras = [char[]]'abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789'
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$bytes = New-Object byte[] 24; $rng.GetBytes($bytes)
$clave = -join ($bytes | ForEach-Object { $letras[$_ % $letras.Length] })

New-Item -ItemType Directory -Force $dir | Out-Null
& $keytool -genkeypair -keystore $jks -storetype PKCS12 -alias sofia -keyalg RSA -keysize 4096 -validity 10000 `
    -dname 'CN=Sofia robot' -storepass $clave -keypass $clave | Out-Null
if ($LASTEXITCODE -ne 0) { throw "keytool ha fallado ($LASTEXITCODE)" }

New-Item -ItemType Directory -Force (Split-Path $props) | Out-Null
$lineas = @('', '# Firma de la app del robot (herramientas/crear_clave.ps1)', "sofiaClave=$($jks -replace '\\','/')", 'sofiaClaveAlias=sofia', "sofiaClaveContrasena=$clave")
Add-Content -Path $props -Value $lineas -Encoding utf8
Write-Output "Clave creada: $jks"
Write-Output "Guarda una copia de C:\Claude\.claves y de $props en otro sitio: sin ella no habrá más actualizaciones."
