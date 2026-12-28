<p align="center"><a href="README.md">🇪🇸 Español</a> · 🇬🇧 <b>English</b></p>

<div align="center">

# 🤖 Robot Sofía

### An expressive, privacy-first, 100% local-first desk robot with a 3-tier AI architecture

[![Latest release](https://img.shields.io/github/v/release/Danix29/robot-sofia?label=Release&color=4FB8FF&style=for-the-badge)](https://github.com/Danix29/robot-sofia/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-Android%20%2B%20JVM-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](#3-tier-architecture)
[![ONNX Runtime](https://img.shields.io/badge/ONNX-WakeWord%20%2B%20VAD%20%2B%20Faces-005CED?style=for-the-badge)](#licenses-and-credits)
[![3D Printing](https://img.shields.io/badge/Hardware-3D_Printed_CAD-35E0A1?style=for-the-badge)](#visual-demo-and-3d-exploded-views)
[![Privacy](https://img.shields.io/badge/Paid_APIs-0_%E2%82%AC-FFB347?style=for-the-badge)](#why-this-project)
[![License: MIT](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)](LICENSE)

<br/>

<img src="planos/robot-redmi.png" alt="Robot Sofía with Redmi A5 head" width="680"/>

</div>

---

## Why this project?

Commercial smart speakers rely on always-on cloud microphones and subscriptions. **Robot Sofía** combines **custom 3D-printed hardware** (53 `.stl` CAD parts), an **Android app (Kotlin)** acting as an expressive face/voice head, and **on-device ONNX inference** so wake word, VAD, and face detection stay local at €0 in API fees.

---

## Visual demo and 3D exploded views

| Redmi A5 head build | Exploded view (Redmi) | Internal base |
|:---:|:---:|:---:|
| <img src="planos/robot-redmi.png" alt="Redmi build" width="260" /> | <img src="planos/despiece-redmi.png" alt="Redmi exploded view" width="260" /> | <img src="planos/base-por-dentro.png" alt="Internal base" width="260" /> |

| Raspberry Pi head build | Exploded view (Raspberry) | Rear view |
|:---:|:---:|:---:|
| <img src="planos/robot-raspberry.png" alt="Raspberry build" width="260" /> | <img src="planos/despiece-raspberry.png" alt="Raspberry exploded view" width="260" /> | <img src="planos/robot-raspberry-detras.png" alt="Raspberry rear view" width="260" /> |

---

## 3-tier architecture

```mermaid
flowchart TB
    T1["Tier 1 — Real-time Reflexes (On-device)<br/>ONNX WakeWord · Silero VAD · Face detection · Expressive eyes"]
    T2["Tier 2 — Local Reasoning<br/>On-LAN / local voice & intent processing"]
    T3["Tier 3 — Hardware & Actuation<br/>3D-printed enclosure (53 STL) · Planned ESP32/BLE servos"]
    T1 --> T2 --> T3
```

---

## Installation & usage

1. Download the latest `sofia-robot-*.apk` from **[GitHub Releases](https://github.com/Danix29/robot-sofia/releases/latest)** (verify its `.sha256` checksum; updates require matching signing keys).
2. Review the hardware, printing, and assembly docs (in Spanish) under [`docs/`](docs/):
   - [`docs/DISENO.md`](docs/DISENO.md) · [`docs/PIEZAS.md`](docs/PIEZAS.md) · [`docs/BATERIA.md`](docs/BATERIA.md) · [`docs/REDMI.md`](docs/REDMI.md) · [`docs/ENCARGO_IMPRESION.md`](docs/ENCARGO_IMPRESION.md) · [`docs/CAMBIOS.md`](docs/CAMBIOS.md)

---

## Repository structure

- `android/` — Kotlin/Android expressive face, voice pipeline, and ONNX runtime modules.
- `cad/` & `impresion/` — Parametric CAD sources and 53 printable `.stl` files.
- `planos/` — Rendered assemblies and exploded diagrams.
- `herramientas/` — Utility scripts and tooling.
- `docs/` — Design, battery, BOM, print orders, changelog, and test notes.

---

## Licenses and credits

Original source code and documentation in this repository are licensed under the **[MIT License](LICENSE)**.

Test fixtures under [`android/nucleo/src/test/resources/oro/`](android/nucleo/src/test/resources/oro) use third-party models and samples under their respective licenses:
- `melspectrogram.onnx` and `embedding_model.onnx` — [openWakeWord](https://github.com/dscripka/openWakeWord) (Apache 2.0)
- `silero_vad.onnx` — [Silero VAD](https://github.com/snakers4/silero-vad) (MIT)
- `caras.onnx` — UltraFace, [ONNX Model Zoo](https://github.com/onnx/models) (MIT)
- `cara.png` — NASA photograph (Public Domain)
