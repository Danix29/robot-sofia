<div align="center">

[![Español](https://img.shields.io/badge/Idioma-Espa%C3%B1ol-161616?style=flat-square)](README.md) [![English](https://img.shields.io/badge/Language-English-4FB8FF?style=flat-square&labelColor=161616)](README.en.md)

</div>

<div align="center">

# 🤖 Robot Sofía

### An expressive, privacy-first, 100% local-first desk robot with a 3-tier AI architecture

[![Latest release](https://img.shields.io/github/v/release/Danix29/robot-sofia?label=Release&color=4FB8FF&style=for-the-badge)](https://github.com/Danix29/robot-sofia/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-Android%20%2B%20JVM-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](#3-tier-architecture)
[![ONNX Runtime](https://img.shields.io/badge/ONNX-WakeWord%20%2B%20VAD%20%2B%20Faces-005CED?style=for-the-badge)](#what-the-redmi-a5-head-does)
[![3D Printing](https://img.shields.io/badge/Hardware-3D_Printed_CAD-35E0A1?style=for-the-badge)](#visual-demo--3d-exploded-views)
[![Privacy](https://img.shields.io/badge/Paid_APIs-0_%E2%82%AC-FFB347?style=for-the-badge)](#why-this-project)
[![License: MIT](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)](LICENSE)

<br />

[✨ Why](#-why-this-project) ·
[📸 3D Renders](#-visual-demo--3d-exploded-views) ·
[🧠 Architecture](#-3-tier-architecture) ·
[📲 Install & Security](#-installation--usage) ·
[🗂️ Structure](#️-repository-structure) ·
[🛠️ Build](#️-build--test) ·
[🗺️ Roadmap](#️-status--roadmap)

<br />

<img src="planos/robot-redmi.png" alt="Robot Sofía with Redmi A5 head" width="680" />

*Robot Sofía prototype: 3D-printed enclosure housing a recycled Redmi A5 smartphone as an expressive 30 FPS face.*

</div>

---

## ✨ Why this project?

Commercial smart speakers depend on always-on cloud microphones, lock down automation, and lack physical presence. **Robot Sofía** focuses on four design principles:

1. **Privacy & total local control:** wake-word detection (*"Sofía"*), Silero VAD, face tracking, and daily AI run entirely on home hardware without sending voice or video streams to third parties.
2. **€0 in paid APIs:** a **3-tier hybrid architecture** answers instant commands with zero AI, routes everyday queries to local Ollama on a GTX 1650, and reserves complex tasks for existing subscriptions.
3. **Accessible, recycled hardware:** instead of expensive OLED panels and wired mic arrays, the head reuses a budget **Android phone (Redmi A5, 3 GB RAM)** combining screen, speaker, echo-canceling mic, camera, and Wi-Fi inside a 3D-printed shell.
4. **Verifiable engineering:** pure business logic lives outside Android in `:nucleo` (>160 JVM unit tests), transport uses **TLS with SPKI pinning**, and releases verify `.sha256` checksums before installing.

---

## 📸 Visual demo & 3D exploded views

<table>
  <tr>
    <td align="center" width="33%">
      <img src="planos/robot-redmi.png" alt="Robot Sofía Redmi A5 front view" width="100%" /><br />
      <strong>Redmi A5 Head</strong><br />
      <sub>30 FPS spring-physics eyes with gestures and gaze</sub>
    </td>
    <td align="center" width="33%">
      <img src="planos/despiece-redmi.png" alt="Exploded view of Redmi head" width="100%" /><br />
      <strong>3D Printable Exploded View</strong><br />
      <sub>53 modular STL parts sized for ≥ 200 mm beds</sub>
    </td>
    <td align="center" width="33%">
      <img src="planos/base-por-dentro.png" alt="Internal mechanical base" width="100%" /><br />
      <strong>Internal Mobile Base</strong><br />
      <sub>2S battery pack, motors, LiDAR &amp; electronics</sub>
    </td>
  </tr>
</table>

> [!TIP]
> **Interactive eye prototype:** open [`maquetas/ojos.html`](maquetas/ojos.html) in any browser to test Sofía's expressions (*Calm, Listening, Thinking, Speaking, Happy, Confused, Error, Asleep*), cursor-following gaze, and natural blinking.

<details>
<summary><b>📷 View the historical Raspberry Pi head variant</b></summary>
<br />
<table>
  <tr>
    <td align="center" width="33%">
      <img src="planos/robot-raspberry.png" alt="Raspberry Pi variant front view" width="100%" /><br />
      <sub>Raspberry Front</sub>
    </td>
    <td align="center" width="33%">
      <img src="planos/despiece-raspberry.png" alt="Raspberry Pi exploded view" width="100%" /><br />
      <sub>Raspberry Exploded</sub>
    </td>
    <td align="center" width="33%">
      <img src="planos/robot-raspberry-detras.png" alt="Raspberry Pi rear view" width="100%" /><br />
      <sub>Raspberry Rear</sub>
    </td>
  </tr>
</table>
</details>

---

## 🧠 3-tier architecture

The robot serves as the **body & face**, linked over LAN (or Tailscale) to the **Sofía** brain running on a home Ubuntu PC/tower:

```mermaid
flowchart LR
    subgraph Head["📱 Head · Redmi A5 (this repo)"]
        MIC["🎙️ Mic + openWakeWord + Silero VAD"]
        CAM["📷 Camera + UltraFace ONNX (0 Bitmaps)"]
        EYES["👀 30 FPS Eyes + Speaker"]
    end

    subgraph Link["🔐 Secure Link"]
        TLS["HTTPS / WSS · TLS + SPKI Pinning + QR"]
    end

    subgraph Brain["🖥️ Brain · Sofía (Home PC / Ubuntu Tower)"]
        T1["⚡ Tier 1 · No AI (0 ms)<br/>Time, date, volume, lights, TV, projects"]
        T2["🏠 Tier 2 · Local AI (Ollama / GTX 1650)<br/>Weather, math, lists, general knowledge"]
        T3["🚀 Tier 3 · Existing Subscriptions (€0 API)<br/>Coding, coursework, research & dual review"]
    end

    MIC --> TLS
    CAM --> EYES
    TLS <--> T1
    T1 --> T2
    T2 -.->|"On request / confirm"| T3
    TLS --> EYES
```

### What the Redmi A5 head does
- **100% on-device detection:** `openWakeWord` + `Silero VAD` (ONNX) listen for *"Sofía"* without streaming raw audio to the network.
- **Zero-leak face tracking:** `UltraFace` (ONNX) reads YUV planes directly (**0 `Bitmap` allocations per frame**) to stay within 3 GB RAM.
- **Spring-physics eyes:** natural blinking, saccades, voice waveform bars, thinking dots, and subtle anti-burn-in drift.
- **Safe built-in updater:** filters GitHub Releases strictly for `sofia-robot-*.apk` and verifies `.sha256` before updating.

---

## 📲 Installation & usage

<details open>
<summary><b>1. Install on Android &amp; pair via QR + SPKI pinning</b></summary>
<br />

1. Download the latest `sofia-robot-*.apk` from **[GitHub Releases](https://github.com/Danix29/robot-sofia/releases/latest)** (verify `.sha256` if desired).
2. Grant **Microphone** (required) and **Camera** (optional, for face tracking and QR scanning).
3. On the Sofía host PC, open the **MOBILE** panel (or say *"pair my phone"*) to display the QR code.
4. Tap **Scan PC QR** on the robot—it verifies the server's **SPKI public-key hash** and binds over TLS.
</details>

<details>
<summary><b>2. Touch controls on the robot's face</b></summary>
<br />

| Gesture | Action |
|---|---|
| **Short tap** on eyes | Trigger manual listening or interrupt speech |
| **Long press (3 s)** | Open **Settings** (mic, camera, brightness, status, updates, logs) |
| **Orientation** | Eyes stay locked in landscape; Settings & Pairing rotate freely |
</details>

<details>
<summary><b>3. Built-in security &amp; privacy</b></summary>
<br />

- **SPKI certificate pinning (SHA-256 of public key):** certificate renewals pass smoothly while MITM swaps trigger warnings.
- **Android Keystore AES-GCM credentials:** pairing tokens are never stored in plaintext and `allowBackup=false`.
- **Signed, filtered updates:** updater accepts only `sofia-robot-*.apk` matching the signing key and `.sha256` digest.
</details>

---

## 🗂️ Repository structure

| Path | Contents |
|---|---|
| [`android/nucleo/`](android/nucleo) | Pure Kotlin logic (eyes, audio, VAD, wake word, faces, protocol, TLS/SPKI, updater) + JVM unit tests. |
| [`android/app/`](android/app) | Android app: `VistaOjos`, `Microfono`, `Camara`, `EscanerQr`, `SalidaAudio`, `RobotServicio`, and `Actualizador`. |
| [`impresion/`](impresion) | 53 print-ready `.stl` parts and BOM table [`impresion/lista.csv`](impresion/lista.csv). |
| [`cad/`](cad) · [`planos/`](planos) | Parametric CAD sources, renders, and exploded diagrams. |
| [`maquetas/`](maquetas) | Interactive web prototypes such as [`maquetas/ojos.html`](maquetas/ojos.html). |
| [`herramientas/`](herramientas) | PowerShell tooling for JDK/SDK setup, ONNX model copying, mock brain testing, and releases. |
| [`docs/`](docs/DISENO.md) | Full Spanish technical docs: [`DISENO.md`](docs/DISENO.md) · [`PIEZAS.md`](docs/PIEZAS.md) · [`BATERIA.md`](docs/BATERIA.md) · [`REDMI.md`](docs/REDMI.md) · [`ENCARGO_IMPRESION.md`](docs/ENCARGO_IMPRESION.md) · [`CAMBIOS.md`](docs/CAMBIOS.md). |

---

## 🛠️ Build & test

<details>
<summary><b>Requirements &amp; Gradle commands (Windows / PowerShell)</b></summary>
<br />

1. Prepare JDK 21 and Android SDK via `herramientas\entorno.ps1`.
2. Copy external ONNX models via `herramientas\copiar_modelos.ps1` *(large binaries are excluded from git)*.
3. Run JVM tests and build:

```powershell
cd android
.\gradlew.bat :nucleo:test :app:assembleDebug
```

For lint and signed release builds (requires local signing key outside git):

```powershell
cd android
.\gradlew.bat :nucleo:test :app:lint :app:assembleRelease
```
</details>

---

## 🗺️ Status & roadmap

- [x] **Expressive core & on-device voice (Redmi A5):** 30 FPS eyes, `openWakeWord` + `Silero VAD`, speaker, and zero-Bitmap face tracking.
- [x] **LAN/TLS security:** QR pairing, SPKI pinning, and filtered `.sha256` updater (`sofia-robot-*.apk`).
- [x] **3-tier AI brain (Sofía PC):** deterministic Tier 1, local Ollama Tier 2, and multi-model Tier 3 with isolated projects.
- [ ] **Visual redesign (`0.9`):** 5 themes, 5 fonts, 3 eye styles (*Classic / Futuristic / Kawaii*), custom accent color, and night clock.
- [ ] **Dedicated 24/7 home server (Ubuntu + GTX 1650):** unattended Docker, Tailscale, and Ollama deployment.
- [ ] **Mobile body (Robot 1):** 3D-printed chassis, protected 2S battery, motors, and ESP32/BLE controller.

---

## 📄 Licenses & credits

Original source code and docs are licensed under the **[MIT License](LICENSE)**.

Test fixtures under [`android/nucleo/src/test/resources/oro/`](android/nucleo/src/test/resources/oro) use third-party assets under their respective licenses:
- `melspectrogram.onnx` and `embedding_model.onnx` — [openWakeWord](https://github.com/dscripka/openWakeWord) (Apache 2.0)
- `silero_vad.onnx` — [Silero VAD](https://github.com/snakers4/silero-vad) (MIT)
- `caras.onnx` — UltraFace, [ONNX Model Zoo](https://github.com/onnx/models) (MIT)
- `cara.png` — NASA photograph (Public Domain)
