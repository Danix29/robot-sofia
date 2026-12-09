# Publica una versión nueva de la app del robot en GitHub: la app del Redmi la verá al abrirse.
#   powershell -File herramientas\publicar.ps1 -Notas "Ojos nuevos"     publica de verdad
#   powershell -File herramientas\publicar.ps1 -Prueba                  compila y enseña lo que haría, sin tocar git ni GitHub
param([string]$Notas = 'Versión nueva de la app del robot.', [switch]$Prueba)
$ErrorActionPreference = 'Stop'
$raiz = Split-Path $PSScriptRoot
$gradle = Join-Path $raiz 'android\app\build.gradle.kts'
$salida = Join-Path $raiz 'build\publicar'
$env:JAVA_HOME = 'C:\Claude\.tools\jdk21'
$env:ANDROID_HOME = 'C:\Claude\.tools\android-sdk'

function Invoke-Git { & git -C $raiz @args; if ($LASTEXITCODE -ne 0) { throw "git $args ha fallado" } }

if (-not $Prueba) {
    if (git -C $raiz status --porcelain) { throw 'Hay cambios sin guardar en git: haz commit antes de publicar.' }
    if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { throw 'Falta gh (GitHub CLI).' }
}

$original = [IO.File]::ReadAllText($gradle)
$m = [regex]::Match($original, 'versionCode = (\d+)')
if (-not $m.Success) { throw 'No encuentro versionCode en build.gradle.kts' }
$n = [int]$m.Groups[1].Value + 1
$nombre = "0.$n"
$nuevo = [regex]::Replace($original, 'versionCode = \d+', "versionCode = $n")
$nuevo = [regex]::Replace($nuevo, 'versionName = "[^"]*"', "versionName = `"$nombre`"")
[IO.File]::WriteAllText($gradle, $nuevo)

$comprometido = $false
try {
    Push-Location (Join-Path $raiz 'android')
    try { & .\gradlew.bat -q :nucleo:test :app:assembleRelease; if ($LASTEXITCODE -ne 0) { throw 'La compilación o las pruebas han fallado.' } }
    finally { Pop-Location }

    New-Item -ItemType Directory -Force $salida | Out-Null
    $apk = Join-Path $salida "sofia-robot-$n.apk"
    Copy-Item (Join-Path $raiz 'android\app\build\outputs\apk\release\app-release.apk') $apk -Force
    $huella = (Get-FileHash $apk -Algorithm SHA256).Hash.ToLower()
    $sha = "$apk.sha256"
    [IO.File]::WriteAllText($sha, "$huella  sofia-robot-$n.apk`n")
    Write-Output "Versión $nombre (v$n): $apk"
    Write-Output "Huella: $huella"

    if ($Prueba) {
        Write-Output "Prueba: no hago commit, ni push, ni versión en GitHub. Haría:"
        Write-Output "  git commit -m 'Version $nombre de la app'; git tag v$n; git push --follow-tags"
        Write-Output "  gh release create v$n $apk $sha --title $nombre --notes '$Notas'"
        [IO.File]::WriteAllText($gradle, $original)
        return
    }

    Invoke-Git add android/app/build.gradle.kts
    Invoke-Git commit -q -m "Version $nombre de la app"
    $comprometido = $true
    Invoke-Git tag "v$n"
    Invoke-Git push -q origin HEAD "refs/tags/v$n"   # solo esta etiqueta y esta rama
} catch {
    if ($comprometido) { git -C $raiz tag -d "v$n" 2>$null | Out-Null; git -C $raiz reset -q --soft HEAD~1 }
    [IO.File]::WriteAllText($gradle, $original)
    git -C $raiz reset -q -- android/app/build.gradle.kts 2>$null
    throw
}

& gh release create "v$n" $apk $sha --repo Danix29/robot-sofia --title $nombre --notes $Notas
if ($LASTEXITCODE -ne 0) { throw "El código ya está subido con la etiqueta v$n, pero no se ha creado la versión: repite con  gh release create v$n `"$apk`" `"$sha`" --title $nombre" }
Write-Output "Publicada la versión $nombre. La app del Redmi la ofrecerá al abrirse."
