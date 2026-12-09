"""Resume el registro de la prueba larga del Redmi (menú de la app > Compartir el registro).

    python -X utf8 herramientas/informe.py registro.csv
"""
from __future__ import annotations

import csv
import sys
from datetime import datetime
from pathlib import Path

GRADOS_MAX = 42.0
HORAS = 8.0
HUECO_S = 150                                       # se apunta cada 60 s: más de 2 seguidas sin apuntar es un hueco


def _total(filas: list[dict], campo: str) -> int:
    """Suma de un contador que vuelve a cero cuando la app se abre o se empareja otra vez."""
    total = anterior = 0
    for f in filas:
        n = int(f[campo])
        total += n - anterior if n >= anterior else n
        anterior = n
    return total


def resumir(texto: str) -> dict:
    lineas = texto.replace('\0', '').splitlines()        # un apagado brusco deja ceros y una línea a medias
    filas = [f for f in csv.DictReader(lineas, delimiter=';') if f.get('modo')]
    if not filas:
        raise ValueError('el registro no tiene ninguna muestra')
    horas = [datetime.fromisoformat(f['hora'].replace('Z', '+00:00')) for f in filas]
    grados = [float(f['grados']) for f in filas]
    memoria = [int(f['memoria_app_mb']) for f in filas]
    r = {
        'muestras': len(filas),
        'horas': round((horas[-1] - horas[0]).total_seconds() / 3600, 1),
        'cierres': len({f['arranque'] for f in filas}) - 1,
        'huecos': sum((b - a).total_seconds() > HUECO_S for a, b in zip(horas, horas[1:])),
        'grados_max': max(grados), 'grados_media': round(sum(grados) / len(grados), 1),
        'memoria_inicio_mb': memoria[0], 'memoria_max_mb': max(memoria), 'memoria_final_mb': memoria[-1],
        'imagenes_s_min': min((float(f['imagenes_s']) for f in filas[1:]), default=0.0),
        'bateria_min': min(int(f['bateria']) for f in filas),
        'reconexiones': _total(filas, 'reconexiones'), 'nombres': _total(filas, 'nombres'),
        'minutos_suave': sum(f['cuidado'] == 'SUAVE' for f in filas), 'minutos_parada': sum(f['cuidado'] == 'PARAR' for f in filas),
    }
    r['apto'] = r['horas'] >= HORAS and r['cierres'] == 0 and r['huecos'] == 0 and r['grados_max'] <= GRADOS_MAX
    return r


if __name__ == '__main__':
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    try:
        for k, v in resumir(Path(sys.argv[1]).read_text(encoding='utf-8')).items():
            print(f'| {k.replace("_", " ")} | {("sí" if v else "no") if isinstance(v, bool) else v} |')
    except (OSError, ValueError) as e:
        sys.exit(f'No puedo leer el registro: {e}')
