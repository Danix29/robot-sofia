# Robot Sofía

Un robot de mesa con ojos expresivos. Es el cuerpo de **Sofía**, un asistente de voz que funciona entero en un PC de casa, sin servicios de pago. La cabeza es un móvil Android viejo (Redmi A5) metido en una carcasa impresa en 3D. El móvil oye «Sofía, …», manda la voz al PC por la red de casa y reproduce la respuesta. Mientras tanto pone cara de escuchar, pensar o hablar.

## Qué hay aquí

| Carpeta | Qué es |
|---|---|
| `android/` | La app del móvil (Kotlin). `nucleo/` es la lógica sin Android, con sus pruebas; `app/` es la parte de Android. |
| `impresion/` | Las piezas para imprimir en 3D, listas para el laminador. |
| `cad/`, `planos/` | Los modelos de las piezas y los planos. |
| `herramientas/` | Guiones del PC: preparar el entorno, copiar modelos, publicar versiones y resumir registros. |
| `docs/` | Diseños, planes y guías de prueba. |
| `maquetas/` | Maquetas web para decidir el aspecto, como `ojos.html`. |
| `DISENO.md`, `PIEZAS.md`, `BATERIA.md`, `REDMI.md` | El diseño del robot, la lista de piezas, la batería y cómo usar el móvil. |

## Compilar la app

Hace falta Windows con el JDK 21 y el SDK de Android en `C:\Claude\.tools` (`herramientas\entorno.ps1` los prepara). También hacen falta los modelos de voz del asistente: `herramientas\copiar_modelos.ps1`. Los modelos no están en este repositorio.

```powershell
cd android
.\gradlew.bat :nucleo:test :app:assembleDebug
```

## Actualizaciones

Al abrirse, la app mira la última versión publicada en este repositorio. Si hay una más nueva, ofrece instalarla. Las versiones van firmadas con una clave que no está aquí, y Android solo acepta actualizaciones firmadas con la misma clave.

Para publicar una versión:

```powershell
powershell -File herramientas\publicar.ps1 -Notas "Qué cambia"
```

## De otros

Las pruebas (`android/nucleo/src/test/resources/oro/`) incluyen modelos y datos de otros proyectos, con sus licencias:

- `melspectrogram.onnx` y `embedding_model.onnx`: [openWakeWord](https://github.com/dscripka/openWakeWord) (Apache 2.0).
- `silero_vad.onnx`: [Silero VAD](https://github.com/snakers4/silero-vad) (MIT).
- `caras.onnx`: UltraFace, de [ONNX Model Zoo](https://github.com/onnx/models) (MIT).
- `cara.png`: foto de la NASA (dominio público).
