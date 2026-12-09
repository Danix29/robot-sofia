"""Datos de referencia: lo que calcula Sofía en el PC, para exigir a la app lo mismo.

    C:\\Claude\\voice_assistant\\.venv\\Scripts\\python.exe herramientas\\vectores.py

Solo lee de ``voice_assistant``; escribe en ``android/nucleo/src/test/resources/oro``.
"""
from __future__ import annotations

import base64
import json
import os
import shutil
import sys
import urllib.request
from pathlib import Path

import numpy as np

AQUI = Path(__file__).resolve().parent
ORO = AQUI.parent / 'android' / 'nucleo' / 'src' / 'test' / 'resources' / 'oro'
SOFIA = Path('C:/Claude/voice_assistant')
CARAS = Path('C:/Claude/.tools/modelos/version-RFB-320.onnx')
ASTRONAUTA = 'https://raw.githubusercontent.com/scikit-image/scikit-image/v0.25.2/skimage/data/astronaut.png'  # NASA, dominio público
FRASES = {'frase1': 'Sofía, ¿qué hora es?', 'frase2': 'Enciende la luz del salón, por favor.'}

sys.path.insert(0, str(SOFIA))
os.chdir(SOFIA)

import config  # noqa: E402
from pipeline import satellite_protocol as P  # noqa: E402

TRAMA = config.WAKE_FRAME_SAMPLES


def guardar(nombre: str, datos) -> None:
    (ORO / nombre).write_text(json.dumps(datos, ensure_ascii=False), encoding='utf-8')


def protocolo() -> None:
    meta = {'score': 0.75, 'trigger_end': 25600, 'verify': True}
    pcm = np.array([0, 1, -1, 32767, -32768], np.int16)
    trama = P.pack_audio(P.CAPTURE, meta, pcm.tobytes())
    voz = P.pack_audio(P.PLAY, {'id': 7, 'rate': 22050}, pcm.tobytes())
    guardar('protocolo.json', {'captura': base64.b64encode(trama).decode(), 'reproducir': base64.b64encode(voz).decode(),
                               'controles': sorted(P.CONTROL_TYPES)})


def audio() -> dict[str, np.ndarray]:
    from pipeline.tts import Piper
    tts, r = Piper(), {}
    hz = tts.sample_rates['es']
    for nombre, texto in FRASES.items():
        x = np.asarray(tts.synthesize(texto, 'es'))
        x = x.astype(np.float64) / (32768.0 if x.dtype == np.int16 else 1.0)
        t = np.arange(int(len(x) * 16000 / hz)) * hz / 16000
        y = np.interp(t, np.arange(len(x)), x) * 0.8
        z = np.concatenate([np.zeros(16000), y, np.zeros(24000)])
        z = np.concatenate([z, np.zeros(-len(z) % TRAMA)])
        r[nombre] = np.clip(np.rint(z * 32767), -32768, 32767).astype(np.int16)
        (ORO / f'{nombre}.pcm').write_bytes(r[nombre].tobytes())
    return r


def tramas(x: np.ndarray):
    return (x[i:i + TRAMA] for i in range(0, len(x), TRAMA))


def vad(frases: dict[str, np.ndarray]) -> None:
    from pipeline.endpoint import Endpointer
    from pipeline.vad import SileroVAD
    r = {}
    for nombre, x in frases.items():
        v = SileroVAD()
        probs = [v.probability(t.astype(np.float32) / 32768.0) for t in tramas(x)]
        corte, fin = Endpointer(SileroVAD()), -1
        for i, t in enumerate(tramas(x)):
            if corte.feed(t.astype(np.float32) / 32768.0):
                fin = i
                break
        r[nombre] = {'probabilidades': probs, 'fin': fin, 'muestras': int(len(corte.audio()))}
    guardar('vad.json', r)
    shutil.copyfile(config.VAD_MODEL_PATH, ORO / 'silero_vad.onnx')


def nombre(frases: dict[str, np.ndarray]) -> None:
    import openwakeword
    from pipeline.wake_model import TrainedWakeModel
    fichero = config.WAKE_MODEL_FILES['sofia']
    r = {}
    for n, x in frases.items():
        m = TrainedWakeModel(fichero)
        r[n] = [m.predict(t)['sofia'] for t in tramas(x)]
    guardar('nombre.json', r)
    shutil.copyfile(fichero, ORO / 'wake_sofia.npz')
    for f in ('melspectrogram.onnx', 'embedding_model.onnx'):
        shutil.copyfile(Path(openwakeword.__file__).parent / 'resources' / 'models' / f, ORO / f)


def caras() -> None:
    import onnxruntime
    from PIL import Image
    tmp = CARAS.with_name('astronaut.png')
    if not tmp.exists():
        urllib.request.urlretrieve(ASTRONAUTA, tmp)
    img = Image.open(tmp).convert('RGB').resize((240, 240))
    lienzo = Image.new('RGB', (320, 240), (90, 90, 90))
    lienzo.paste(img, (40, 0))
    lienzo.save(ORO / 'cara.png')
    x = np.asarray(lienzo, np.float32)
    s = onnxruntime.InferenceSession(str(CARAS), providers=['CPUExecutionProvider'])
    puntos, cajas = s.run(None, {'input': ((x - 127) / 128).transpose(2, 0, 1)[None]})
    i = int(puntos[0, :, 1].argmax())
    x0, y0, x1, y1 = (float(v) for v in cajas[0, i])
    guardar('cara.json', {'puntos': float(puntos[0, i, 1]), 'x': (x0 + x1) / 2 * 320, 'y': (y0 + y1) / 2 * 240, 'ancho': (x1 - x0) * 320})
    shutil.copyfile(CARAS, ORO / 'caras.onnx')


if __name__ == '__main__':
    ORO.mkdir(parents=True, exist_ok=True)
    protocolo()
    f = audio()
    vad(f)
    nombre(f)
    caras()
    d = json.loads((ORO / 'nombre.json').read_text(encoding='utf-8'))
    print({k: (len(v), round(max(v), 3)) for k, v in d.items()}, (ORO / 'cara.json').read_text(), {k: v['fin'] for k, v in json.loads((ORO / 'vad.json').read_text()).items()})
