# Prepara el JDK y el SDK de Android en C:\Claude\.tools, sin tocar el PATH del sistema.
# Uso, con el punto delante para que valga en esta consola:  . .\herramientas\entorno.ps1
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$base = 'C:\Claude\.tools'
$jdk = "$base\jdk21"
$sdk = "$base\android-sdk"

function Get-Verificado([string]$url, [string]$destino, [string]$algoritmo, [string]$suma) {
    Invoke-WebRequest $url -OutFile $destino -UseBasicParsing
    $real = (Get-FileHash $destino -Algorithm $algoritmo).Hash
    if ($real -ne $suma) { Remove-Item $destino; throw "La descarga de $url no coincide con su suma publicada" }
}

if (-not (Test-Path "$jdk\bin\java.exe")) {
    $zip = "$base\jdk21.zip"
    Get-Verificado 'https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jdk_x64_windows_hotspot_21.0.13.1_2.zip' $zip 'SHA256' 'bbebea1469996b276683c9299c227b294f85c847039c82633218186a4ad4fbf2'
    Expand-Archive $zip "$base\jdk21-tmp" -Force
    Move-Item (Get-ChildItem "$base\jdk21-tmp" -Directory | Select-Object -First 1).FullName $jdk
    Remove-Item $zip, "$base\jdk21-tmp" -Recurse
}
$env:JAVA_HOME = $jdk
$env:ANDROID_HOME = $sdk

if (-not (Test-Path "$sdk\cmdline-tools\latest\bin")) {
    New-Item -ItemType Directory -Force "$sdk\cmdline-tools" | Out-Null
    $zip = "$base\cmdline.zip"
    Get-Verificado 'https://dl.google.com/android/repository/commandlinetools-win-17093898_latest.zip' $zip 'SHA1' '967ec3b35648fec8bb5720e2745b04073767a1ce'
    Expand-Archive $zip "$sdk\cmdline-tools\tmp" -Force
    Move-Item "$sdk\cmdline-tools\tmp\cmdline-tools" "$sdk\cmdline-tools\latest"
    Remove-Item $zip, "$sdk\cmdline-tools\tmp" -Recurse
}
# Instalar implica aceptar las condiciones de https://developer.android.com/studio/terms
$faltan = @('platforms/android-37.0', 'build-tools/36.0.0', 'platform-tools' | Where-Object { -not (Test-Path "$sdk\$_") })
if ($faltan) { & "$sdk\cmdline-tools\latest\bin\android.exe" --no-metrics --sdk $sdk sdk install @faltan | Select-Object -Last 2 }
Write-Output "JAVA_HOME=$jdk  ANDROID_HOME=$sdk"
