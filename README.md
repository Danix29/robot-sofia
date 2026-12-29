<div align="center">

[![Español](https://img.shields.io/badge/Idioma-Espa%C3%B1ol-4FB8FF?style=flat-square&labelColor=161616)](README.md) [![English](https://img.shields.io/badge/Language-English-161616?style=flat-square)](README.en.md)

</div>

<div align="center">

# 🤖 Robot Sofía

### Un robot doméstico expresivo, privado y 100 % local-first con arquitectura de IA en 3 niveles

[![Última versión](https://img.shields.io/github/v/release/Danix29/robot-sofia?label=Release&color=4FB8FF&style=for-the-badge)](https://github.com/Danix29/robot-sofia/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-Android%20%2B%20JVM-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](#arquitectura-en-3-niveles)
[![ONNX Runtime](https://img.shields.io/badge/ONNX-WakeWord%20%2B%20VAD%20%2B%20Caras-005CED?style=for-the-badge)](#qué-hace-la-cabeza-redmi-a5)
[![Impresión 3D](https://img.shields.io/badge/Hardware-Impresi%C3%B3n%203D-35E0A1?style=for-the-badge)](#hardware-y-despiece-3d)
[![Privacidad](https://img.shields.io/badge/APIs%20de%20pago-0%20%E2%82%AC-FFB347?style=for-the-badge)](#por-qué-este-proyecto)
[![Licencia MIT](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)](LICENSE)

<br/>

[✨ Motivos](#-por-qué-este-proyecto) ·
[📸 Demo y Planos](#-demo-visual-y-despiece-3d) ·
[🧠 Arquitectura](#-arquitectura-en-3-niveles) ·
[📲 Instalación y Uso](#-cómo-usarlo-e-instalarlo) ·
[🛠️ Compilar](#️-compilar-y-probar) ·
[🗺️ Roadmap](#️-estado-y-hoja-de-ruta)

<br/>

<img src="planos/robot-redmi.png" alt="Robot Sofía con cabeza Redmi A5" width="680"/>

*Prototipo de Robot Sofía: carcasa impresa en 3D con un Redmi A5 reciclado como rostro expresivo a 30 FPS.*

</div>

---

## ✨ Por qué este proyecto

Los asistentes comerciales dependen de servidores externos, escuchan en la nube, limitan lo que puedes automatizar y no tienen presencia física real. **Robot Sofía** nace con cuatro objetivos claros:

1. **Privacidad y control total en casa:** la detección de palabra de activación (*«Sofía»*), el VAD, el seguimiento de caras y la IA cotidiana corren en hardware local propio, sin enviar tu voz ni tu casa a terceros.
2. **0 € en APIs de pago:** arquitectura híbrida en **3 niveles** que resuelve lo instantáneo sin IA, lo cotidiano con IA local en GPU doméstica (GTX 1650) y reserva las tareas complejas para suscripciones ya existentes.
3. **Hardware accesible y reciclado:** en lugar de pantallas OLED caras, micrófonos dedicados y placas difíciles de cablear, la cabeza aprovecha un **móvil Android económico (Redmi A5, 3 GB RAM)** que ya integra pantalla, altavoz, micrófono con cancelación de eco, cámara frontal y Wi-Fi dentro de una carcasa impresa en 3D.
4. **Ingeniería rigurosa y verificable:** la lógica pura vive separada de Android en `:nucleo` (probada con >160 tests JVM), el transporte usa **TLS con pinning SPKI** y cada cambio pasa por auditoría técnica antes de publicarse.

---

## 📸 Demo visual y despiece 3D

<table>
  <tr>
    <td align="center" width="33%">
      <img src="planos/robot-redmi.png" alt="Vista frontal Robot Sofía (Redmi)" width="100%"/><br/>
      <strong>Cabeza Redmi A5</strong><br/>
      <sub>Ojos animados a 30 FPS con gestos y mirada</sub>
    </td>
    <td align="center" width="33%">
      <img src="planos/despiece-redmi.png" alt="Despiece cabeza Redmi" width="100%"/><br/>
      <strong>Despiece imprimible en 3D</strong><br/>
      <sub>Carcasa modular en piezas para cama ≥ 200 mm</sub>
    </td>
    <td align="center" width="33%">
      <img src="planos/base-por-dentro.png" alt="Base mecánica por dentro" width="100%"/><br/>
      <strong>Base móvil interior</strong><br/>
      <sub>Batería 2S, motores, LiDAR y electrónica</sub>
    </td>
  </tr>
</table>

> 🎮 **Demo interactiva de los ojos:** abre [`maquetas/ojos.html`](maquetas/ojos.html) en cualquier navegador para probar en vivo los gestos de Sofía (*Tranquila, Escucha, Piensa, Habla, Contenta, No entiende, Fallo, Dormida*), la mirada interactiva con el ratón y el parpadeo natural.

<details>
<summary>📷 Ver también la variante de diseño con Raspberry Pi (alternativa histórica)</summary>
<br/>
<table>
  <tr>
    <td align="center" width="33%">
      <img src="planos/robot-raspberry.png" alt="Variante Raspberry frontal" width="100%"/><br/>
      <sub>Frontal Raspberry</sub>
    </td>
    <td align="center" width="33%">
      <img src="planos/despiece-raspberry.png" alt="Despiece Raspberry" width="100%"/><br/>
      <sub>Despiece Raspberry</sub>
    </td>
    <td align="center" width="33%">
      <img src="planos/robot-raspberry-detras.png" alt="Vista trasera Raspberry" width="100%"/><br/>
      <sub>Trasera Raspberry</sub>
    </td>
  </tr>
</table>
</details>

---

## 🧠 Arquitectura en 3 niveles

El robot funciona como el **cuerpo y rostro** conectado por red local (o Tailscale) al cerebro **Sofía** en el PC/torre de casa:

```mermaid
flowchart LR
    subgraph Cabeza["📱 Cabeza · Redmi A5 (este repositorio)"]
        MIC["🎙️ Micrófono + openWakeWord + Silero VAD"]
        CAM["📷 Cámara + UltraFace ONNX (0 Bitmaps)"]
        OJOS["👀 Ojos 30 FPS + Altavoz"]
    end

    subgraph Red["🔐 Enlace Seguro"]
        TLS["HTTPS / WSS · TLS + Pinning SPKI + QR"]
    end

    subgraph Cerebro["🖥️ Cerebro · Sofía (PC / Torre Ubuntu)"]
        N1["⚡ Nivel 1 · Sin IA (0 ms)<br/>Hora, fecha, volumen, luces, TV, proyectos"]
        N2["🏠 Nivel 2 · IA Local (Ollama)<br/>Tiempo, cálculos, listas, conocimiento general"]
        N3["🚀 Nivel 3 · Suscripciones (0 € API)<br/>Programación, universidad, investigación y revisión dual"]
    end

    MIC --> TLS
    CAM --> OJOS
    TLS <--> N1
    N1 --> N2
    N2 -.->|"Bajo petición / confirmación"| N3
    TLS --> OJOS
```

### Qué hace la cabeza (Redmi A5)
- **Detección local 100 % en el dispositivo:** `openWakeWord` + `Silero VAD` (ONNX) escuchan «Sofía» sin enviar audio continuo a la red.
- **Seguimiento de mirada sin fugas de memoria:** `UltraFace` (ONNX) procesa planos YUV directamente (**0 `Bitmap` por fotograma**) para mirar a quien habla sin disparar la RAM en 3 GB.
- **Ojos expresivos con física de muelle:** parpadeo natural, micro-movimientos, onda de voz al hablar/escuchar, puntos al pensar y vaivén anti-quemado.
- **Actualizador integrado seguro:** comprueba la última release de GitHub, filtra únicamente `sofia-robot-*.apk` y valida su huella `.sha256` antes de instalar.

---

## 📲 Cómo usarlo e instalarlo

<details open>
<summary><strong>1. Instalar en el móvil Android (Redmi A5 o similar)</strong></summary>

1. Descarga el último `sofia-robot-*.apk` desde [**Releases**](https://github.com/Danix29/robot-sofia/releases/latest) (y comprueba su `.sha256` si quieres).
2. Instálalo en el móvil y concede los permisos de **Micrófono** (obligatorio) y **Cámara** (opcional, para seguir tu cara y leer el QR).
3. En el PC donde corre Sofía, abre el panel **MÓVIL** (o di *«empareja mi móvil»*) para mostrar el código QR.
4. En el robot pulsa **Escanear el QR del PC**: la app verifica automáticamente que la **huella SPKI** del servidor coincide con la del QR y enlaza de forma cifrada.

</details>

<details>
<summary><strong>2. Controles táctiles en la cara del robot</strong></summary>

| Gesto | Acción |
|---|---|
| **Toque corto** sobre los ojos | Activar escucha manual o interrumpir si Sofía está hablando |
| **Mantener pulsado 3 segundos** | Abrir la pantalla de **Ajustes** (micrófono, cámara, brillo, estado, actualizaciones, registro) |
| **Giro de pantalla** | Los ojos se mantienen en apaisado; Ajustes y Emparejamiento giran libremente |

</details>

<details>
<summary><strong>3. Seguridad y privacidad integradas</strong></summary>

- **Pinning SPKI (SHA-256 de la clave pública):** aunque el PC renueve su certificado TLS, el robot valida criptográficamente que sigue siendo el mismo servidor (y avisa ante cualquier cambio sospechoso).
- **Credenciales cifradas en Android Keystore (AES-GCM):** el token de enlace nunca se guarda en texto plano ni entra en copias de Android (`allowBackup=false`).
- **Actualizaciones firmadas y filtradas:** el actualizador solo acepta paquetes `sofia-robot-*.apk` firmados con la misma clave privada y con suma `.sha256` verificada.

</details>

---

## 🗂️ Estructura del repositorio

| Carpeta / Archivo | Contenido |
|---|---|
| [`android/nucleo/`](android/nucleo) | Lógica pura en Kotlin sin dependencias de Android (ojos, audio, VAD, wake word, caras, protocolo, cliente TLS/SPKI, actualizador) + pruebas JVM. |
| [`android/app/`](android/app) | App Android del robot: `VistaOjos`, `Microfono`, `Camara`, `EscanerQr`, `SalidaAudio`, `RobotServicio` y `Actualizador`. |
| [`impresion/`](impresion) | Piezas `.stl` listas para laminar y tabla [`impresion/lista.csv`](impresion/lista.csv). |
| [`cad/`](cad) · [`planos/`](planos) | Modelos CAD paramétricos y renders/despieces. |
| [`maquetas/`](maquetas) | Maquetas web interactivas (como [`maquetas/ojos.html`](maquetas/ojos.html)). |
| [`herramientas/`](herramientas) | Scripts PowerShell para preparar JDK/SDK, copiar modelos ONNX, probar con cerebro simulado y publicar releases. |
| [`docs/DISENO.md`](docs/DISENO.md) · [`docs/PIEZAS.md`](docs/PIEZAS.md) · [`docs/BATERIA.md`](docs/BATERIA.md) · [`docs/REDMI.md`](docs/REDMI.md) | Documentación técnica completa: arquitectura, lista de materiales, batería 2S (~34 €) y guía del Redmi. |

---

## 🛠️ Compilar y probar

<details>
<summary><strong>Requisitos y comandos de compilación (Windows / PowerShell)</strong></summary>

1. Prepara JDK 21 y Android SDK con `herramientas\entorno.ps1` (por defecto en `C:\Claude\.tools`).
2. Copia los modelos ONNX de voz/VAD/caras con `herramientas\copiar_modelos.ps1` *(los modelos pesados no se suben a este repositorio)*.
3. Ejecuta las pruebas JVM del núcleo y compila la app:

```powershell
cd android
.\gradlew.bat :nucleo:test :app:assembleDebug
```

Para comprobar estilo y generar release firmada (requiere clave privada local fuera del repositorio):

```powershell
cd android
.\gradlew.bat :nucleo:test :app:lint :app:assembleRelease
```

</details>

---

## 🗺️ Estado y hoja de ruta

- [x] **Núcleo expresivo y voz en Redmi A5:** ojos 30 FPS, micrófono + `openWakeWord` + `Silero VAD`, altavoz y seguimiento facial sin Bitmaps.
- [x] **Seguridad LAN/TLS:** emparejamiento QR, pinning SPKI con migración automática y actualizador filtrado (`sofia-robot-*.apk`).
- [x] **Cerebro IA en 3 niveles (Sofía PC):** Nivel 1 determinista, Nivel 2 Ollama local y Nivel 3 multi-modelo (Claude + Gemini + Codex) con proyectos aislados.
- [ ] **Rediseño visual de la app del Redmi (`0.9`):** 5 temas, 5 fuentes tipográficas, 3 estilos de ojos (*Clásico / Futurista / Kawaii*), color libre y reloj discreto en modo dormida.
- [ ] **Torre dedicada 24/7 (Ubuntu Server + GTX 1650):** despliegue desatendido con Docker, Tailscale y Ollama local.
- [ ] **Cuerpo físico y desplazamiento (Robot 1):** impresión 3D, batería 2S con protección high-side, motores y control ESP32/BLE.

---

## 📄 Licencias y agradecimientos

El código y la documentación propia de este repositorio se distribuyen bajo la licencia **[MIT](LICENSE)**.

Las pruebas en [`android/nucleo/src/test/resources/oro/`](android/nucleo/src/test/resources/oro) utilizan modelos y muestras de terceros bajo sus respectivas licencias:

- `melspectrogram.onnx` y `embedding_model.onnx` — [openWakeWord](https://github.com/dscripka/openWakeWord) (Apache 2.0)
- `silero_vad.onnx` — [Silero VAD](https://github.com/snakers4/silero-vad) (MIT)
- `caras.onnx` — UltraFace, [ONNX Model Zoo](https://github.com/onnx/models) (MIT)
- `cara.png` — Fotografía de la NASA (Dominio público)
