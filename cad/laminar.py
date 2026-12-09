"""Pasa cada STL por PrusaSlicer para saber si se puede imprimir, cuánto pesa y cuánto tarda."""
import csv
import os
import re
import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor

PS = 'C:/Claude/.tools/prusaslicer/PrusaSlicer-2.9.7/prusa-slicer-console.exe'
SAL = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'impresion')


def horas(t):
    n = dict((u, int(v)) for v, u in re.findall(r'(\d+)([dhms])', t))
    return n.get('d', 0) * 24 + n.get('h', 0) + n.get('m', 0) / 60 + n.get('s', 0) / 3600


def lamina(f):
    stl = os.path.join(SAL, f['carpeta'], f"{f['pieza']}_x{f['unidades']}.stl")
    g = os.path.join(tempfile.gettempdir(), f"lam_{f['carpeta'].replace('/', '_')}_{f['pieza']}.gcode")
    cama = 180 if max(float(f['largo']), float(f['ancho'])) <= 178 else 220
    a = [PS, '--export-gcode', '--layer-height', '0.2', '--first-layer-height', '0.2', '--nozzle-diameter', '0.4', '--filament-diameter', '1.75',
         '--filament-density', '1.27', '--temperature', '240', '--bed-temperature', '80', '--filament-type', 'PETG',
         '--perimeters', f['paredes'], '--fill-density', f['relleno'] + '%', '--fill-pattern', 'gyroid' if float(f['relleno']) < 100 else 'rectilinear', '--top-solid-layers', '5', '--bottom-solid-layers', '4',
         '--bed-shape', f'0x0,{cama}x0,{cama}x{cama},0x{cama}', '--center', f'{cama / 2},{cama / 2}', '--skirts', '0',
         '--perimeter-speed', '80', '--external-perimeter-speed', '50', '--infill-speed', '120', '--solid-infill-speed', '100', '--travel-speed', '200', '--bridge-speed', '30', '--gap-fill-speed', '40']
    if f['soportes'] == 'si':
        a += ['--support-material', '--support-material-auto', '--support-material-style', 'organic', '--support-material-buildplate-only' if 'faldon' in f['pieza'] else '--support-material-threshold=35']
    r = subprocess.run(a + ['-o', g, stl], capture_output=True, text=True, encoding='utf8', errors='replace')
    if not os.path.exists(g):
        return f, None, None, (r.stdout + r.stderr)[-400:]
    t = open(g, encoding='utf8', errors='replace').read()
    os.remove(g)
    gr = float(re.search(r'filament used \[g\] = ([\d.]+)', t).group(1))
    h = horas(re.search(r'estimated printing time \(normal mode\) = (.*)', t).group(1))
    avisos = '; '.join(x.strip() for x in (r.stdout + r.stderr).splitlines() if re.search(r'warn|stab|loose|float|overhang|empty', x, re.I))
    return f, gr, h, avisos


if __name__ == '__main__':
    filas = list(csv.DictReader(open(os.path.join(SAL, 'lista.csv'), encoding='utf-8-sig'), delimiter=';'))
    with ThreadPoolExecutor(6) as ex:
        res = list(ex.map(lamina, filas))
    tot, mal = {}, 0
    for f, gr, h, av in res:
        u = int(f['unidades'])
        if gr is None:
            mal += 1
            print('FALLA', f['carpeta'], f['pieza'], av)
            continue
        f['gramos_unidad'], f['horas_unidad'] = round(gr, 1), round(h, 2)
        a = tot.setdefault(f['carpeta'], [0, 0, 0])
        a[0] += u
        a[1] += gr * u
        a[2] += h * u
        print(f"{f['carpeta']:28} {f['pieza']:32} x{u} {gr:6.1f} g {h:5.2f} h  {av[:170]}")
    for k, (u, g, h) in tot.items():
        print(f'== {k}: {u} piezas, {g:.0f} g, {h:.1f} h')
    with open(os.path.join(SAL, 'lista.csv'), 'w', newline='', encoding='utf-8-sig') as s:
        w = csv.DictWriter(s, fieldnames=list(filas[0]), delimiter=';', extrasaction='ignore')
        w.writeheader()
        w.writerows(filas)
    sys.exit(1 if mal else 0)
