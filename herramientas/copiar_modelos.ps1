# Copia a la app los modelos que no descarga del cerebro. Uso: .\herramientas\copiar_modelos.ps1
$ErrorActionPreference = 'Stop'
$d = Join-Path $PSScriptRoot '..\android\app\src\main\assets\modelos'
New-Item -ItemType Directory -Force $d | Out-Null
$oww = 'C:\Claude\voice_assistant\.venv\Lib\site-packages\openwakeword\resources\models'
Copy-Item "$oww\melspectrogram.onnx", "$oww\embedding_model.onnx" $d
$c = Join-Path $d 'caras.onnx'
if (-not (Test-Path $c)) { Invoke-WebRequest 'https://github.com/onnx/models/raw/main/validated/vision/body_analysis/ultraface/models/version-RFB-320.onnx' -OutFile $c -UseBasicParsing }
if ((Get-Item $c).Length -ne 1270727) { Remove-Item $c; throw 'El modelo de caras no tiene el tamaño esperado' }
Get-ChildItem $d | Select-Object Name, Length
