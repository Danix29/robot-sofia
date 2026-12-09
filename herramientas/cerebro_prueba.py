"""El servidor REAL de satélites de Sofía con un asistente de mentira, para probar la app contra él.

    C:\Claude\voice_assistant\.venv\Scripts\python.exe herramientas\cerebro_prueba.py [--puerto 8799]

Imprime una línea JSON con la dirección, la huella y el código. A cada captura contesta con 1 s de tono y ``resume``.
Órdenes por la entrada estándar: ``pin`` (otro código), ``revocar`` (echa a todos), ``listen``, ``ajustes {json}`` (como el móvil), ``salud`` (lo que cuenta el robot), ``fin``. Al cerrarse la entrada, termina.
Todo lo que escribe va a una carpeta temporal: no toca los datos de Sofía.
"""
from __future__ import annotations

import argparse
import asyncio
import json
import os
import sys
import tempfile
import threading
from pathlib import Path

import numpy as np

SOFIA = Path('C:/Claude/voice_assistant')
sys.path.insert(0, str(SOFIA))
os.chdir(SOFIA)

import config  # noqa: E402
from pipeline.satellite_client import certificate_fingerprint  # noqa: E402
from pipeline.satellite_hub import SatelliteHub  # noqa: E402
from ui.lan import LanServer  # noqa: E402
from ui.pairing import PairingManager  # noqa: E402
from ui.server import HudHub  # noqa: E402

TONO = (np.sin(2 * np.pi * 440 * np.arange(22050) / 22050) * 8000).astype(np.int16)


def decir(**datos) -> None:
    print(json.dumps(datos), flush=True)


class Asistente:
    def __init__(self) -> None:
        self.satellites = SatelliteHub()
        self._capture_queue = object()
        self.registry = None

    def submit_capture(self, c) -> bool:
        decir(captura=len(c.audio), verificar=c.from_wake_word, nombre=c.trigger_end, habitacion=c.room)
        threading.Thread(target=self._contestar, args=(c.source,), daemon=True).start()
        return True

    def _contestar(self, origen: str) -> None:
        s = self.satellites.sessions.get(origen)
        if s is None:
            return
        s.ears.set_speaking(True)
        s.sink.play(TONO, 22050)
        s.ears.set_speaking(False)
        s.ears.resume()
        decir(turno='terminado')

    def interrupt(self) -> None:
        decir(interrumpido=True)
        self.satellites.broadcast('stop')


async def main(puerto: int) -> None:
    config.HUD_LAN_ANNOUNCE = False
    with tempfile.TemporaryDirectory(prefix='cerebro_', ignore_cleanup_errors=True) as t:
        tmp = Path(t)
        bucle = asyncio.get_running_loop()
        pairing = PairingManager(tmp / 'devices.json')
        asistente = Asistente()
        lan = LanServer(asistente, HudHub(bucle), pairing, port=puerto, tls_dir=tmp, addresses=['127.0.0.1'])
        await lan.start()
        url = f'https://127.0.0.1:{puerto}'
        decir(url=url, huella=await asyncio.to_thread(certificate_fingerprint, url), pin=pairing.open().pin)
        while True:
            orden = (await asyncio.to_thread(sys.stdin.readline)).strip()
            if orden == 'pin':
                decir(pin=pairing.open().pin)
            elif orden == 'listen':
                asistente.satellites.broadcast('listen')
            elif orden.startswith('ajustes '):
                campos = json.loads(orden[len('ajustes '):])
                for s in list(asistente.satellites.sessions.values()):
                    s.send_control('settings', **campos)
            elif orden == 'salud':
                decir(salud={s.name: s.health.robot for s in asistente.satellites.sessions.values()})
            elif orden == 'revocar':
                for s in list(asistente.satellites.sessions.values()):
                    await s.ws.close(code=4403, message=b'revoked')
            else:
                break
        await lan.stop()


if __name__ == '__main__':
    p = argparse.ArgumentParser()
    p.add_argument('--puerto', type=int, default=8799)
    asyncio.run(main(p.parse_args().puerto))
