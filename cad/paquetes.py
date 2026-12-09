"""Crea los dos ZIP para el amigo de la impresora, con instrucciones dentro. Uso: python paquetes.py"""
import csv
import os
import zipfile

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
IMP = os.path.join(R, 'impresion')

TXT = '''ROBOT {v} - INSTRUCCIONES DE IMPRESION
=====================================

Los archivos ya estan girados como deben ir en la cama. No los gires.
El numero final del nombre son las copias: patin_x4.stl = imprimir 4.

1. EMPIEZA POR LA CARPETA 1-PRUEBAS Y PARA AHI.
   Con eso comprobamos las medidas antes de gastar plastico. Espera a que te confirme.

2. Dentro de 2-BASE hay dos carpetas. Usa SOLO UNA:
   - cama-de-220-o-mas: si tu impresora llega a 220 x 220 mm reales.
   - cama-menor-de-220: si es mas pequena. Son las mismas piezas partidas en cuatro.

AJUSTES
   Material     PETG. Colores orientativos: usa los que tengas.
   Boquilla     0,4 mm
   Capa         0,2 mm
   Paredes, relleno y soportes: segun la tabla.
   Soportes     de arbol (organicos), a 35 grados.
   faldon_*     soportes solo desde la cama.
   tapa_puertos_base y cargador_pared: ponles borde (brim), que son altas y estrechas.
   No escales nada. Si cambias algun ajuste, apuntalo.

PIEZAS
{t}

TOTAL con la carpeta de cama grande: {n} piezas, unos {g} g con soportes y unas {h} h.
Calculado con PrusaSlicer a velocidad moderada (50-120 mm/s). Una impresora rapida tardara bastante menos.

Dime los gramos y las horas reales para pagarte lo justo. Gracias!
'''


def tabla(filas):
    o = [f"   {'pieza':<32}{'uds':>4}  {'paredes':>7} {'relleno':>8} {'soportes':>9}  {'color':<12} {'g/ud':>6} {'h/ud':>6}"]
    carp = None
    for f in filas:
        if f['carpeta'] != carp:
            carp = f['carpeta']
            o.append(f'\n   [{carp}]')
        col = f['material'].replace('PETG', '').strip() or 'cualquiera'
        o.append(f"   {f['pieza']:<32}{f['unidades']:>4}  {f['paredes']:>7} {f['relleno'] + '%':>8} {f['soportes']:>9}  {col:<12} {float(f['gramos_unidad']):>6.0f} {float(f['horas_unidad']):>6.1f}")
    return '\n'.join(o)


if __name__ == '__main__':
    todas = list(csv.DictReader(open(os.path.join(IMP, 'lista.csv'), encoding='utf-8-sig'), delimiter=';'))
    for v, cab, quita, fotos in (('RASPBERRY', '3-CABEZA-RASPBERRY', '4-CABEZA-REDMI-A5', 'raspberry'), ('REDMI', '4-CABEZA-REDMI-A5', '3-CABEZA-RASPBERRY', 'redmi')):
        fs = [f for f in todas if f['carpeta'] != quita and not (v == 'RASPBERRY' and 'redmi' in f['pieza'])]
        cuenta = [f for f in fs if 'menor' not in f['carpeta']]
        n = sum(int(f['unidades']) for f in cuenta)
        g = sum(int(f['unidades']) * float(f['gramos_unidad']) for f in cuenta)
        h = sum(int(f['unidades']) * float(f['horas_unidad']) for f in cuenta)
        z = os.path.join(IMP, f'robot-{fotos}.zip')
        with zipfile.ZipFile(z, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as k:
            k.writestr('LEEME.txt', TXT.format(v=v, t=tabla(fs), n=n, g=round(g, -1).__int__(), h=round(h)).replace('\n', '\r\n').encode('utf-8-sig'))
            for a in (f'robot-{fotos}.png', f'despiece-{fotos}.png'):
                k.write(os.path.join(R, 'planos', a), a)
            for f in fs:
                a = f"{f['carpeta']}/{f['pieza']}_x{f['unidades']}.stl"
                k.write(os.path.join(IMP, a), a)
        print(f'{os.path.basename(z)}: {len(fs)} archivos, {os.path.getsize(z) / 1e6:.1f} MB | {n} piezas, {g:.0f} g, {h:.0f} h')
