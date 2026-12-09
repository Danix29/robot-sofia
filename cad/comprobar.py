"""Monta el robot en memoria y avisa de cada choque entre piezas. Uso: python comprobar.py"""
import itertools
import sys

from extras import *

UMBRAL = 4.0  # mm3: por debajo es roce numérico


def vol(a, b):
    try:
        r = a.intersect(b)
        return sum(s.Volume() for s in r.solids().vals()) if r.solids().size() else 0.0
    except Exception as e:  # noqa: BLE001
        return float('nan') if 'null' not in str(e).lower() else 0.0


def piezas_base():
    d = {'suelo': suelo(), 'soporte motor izq': soporte_motor(1), 'soporte motor der': soporte_motor(-1), 'torreta': torreta(),
         'horquilla giratoria': horquilla_giratoria(), 'rueda giratoria': rueda_giratoria(), 'bandeja': bandeja_bateria(), 'tapa': tapa(), **atras({'puente': puente(), 'pedestal': pedestal()}),
         'parachoques izq': parachoques(1), 'parachoques der': parachoques(-1), 'tapa puertos': tapa_puertos()}
    for i, a in enumerate((-45, 45, 135, 225)):
        d[f'faldón {i + 1}'] = faldon(a, a + 90)
    for i, (x, y) in enumerate(SENS_PATIN):
        d[f'patín {i + 1}'] = patin_sensor().translate((x, y, 0))
        d[f'soporte sensor {i + 1}'] = soporte_sensor().translate((x, y, 0))
    for i, (x, y) in enumerate(SENS_LADO):
        d[f'soporte sensor lado {i + 1}'] = soporte_sensor_lado(1 if y > 0 else -1).translate((x, y, Z_SUELO + T_SUELO))
    for i, (x, y) in enumerate(PATA_BAT):
        d[f'pata {i + 1}'] = pata_bateria().translate((x, y, 0))
    return d


def cabeza_rp():
    return atras({'RP frente': cabeza_rp_frente(), 'RP trasera': cabeza_rp_trasera(), 'puente cabeza': puente_cabeza(),
            'barra ojos': barra_ojos().translate((29.4, 0, 0)), 'brida cámara': brida_camara().translate((22.4, 0, 0)),
            'tapa puertos cabeza': tapa_puertos_cabeza().translate((0, 70 - PARED, 0))})


def cabeza_rm():
    return atras({'carcasa izq': carcasa_redmi(1), 'carcasa der': carcasa_redmi(-1), 'marco izq': marco_redmi(1), 'marco der': marco_redmi(-1), 'puente cabeza R': puente_cabeza_redmi()})


def choques(grupo_a, grupo_b, permitidos=()):
    n = 0
    for (na, a), (nb, b) in itertools.product(grupo_a.items(), grupo_b.items()):
        if na == nb or (na, nb) in permitidos or (nb, na) in permitidos:
            continue
        ba, bb = a.val().BoundingBox(), b.val().BoundingBox()
        if ba.xmin > bb.xmax or bb.xmin > ba.xmax or ba.ymin > bb.ymax or bb.ymin > ba.ymax or ba.zmin > bb.zmax or bb.zmin > ba.zmax:
            continue
        v = vol(a, b)
        if v > UMBRAL or v != v:
            n += 1
            try:
                c = a.intersect(b).val().BoundingBox()
                d = f'x {c.xmin:.0f}..{c.xmax:.0f}  y {c.ymin:.0f}..{c.ymax:.0f}  z {c.zmin:.0f}..{c.zmax:.0f}'
            except Exception:  # noqa: BLE001
                d = ''
            print(f'  CHOQUE {na} / {nb}: {v:.0f} mm3  {d}', flush=True)
    return n


def pares(g, permitidos=()):
    k = list(g)
    n = 0
    for i, a in enumerate(k):
        n += choques({a: g[a]}, {b: g[b] for b in k[i + 1:]}, permitidos)
    return n


if __name__ == '__main__':
    tot = 0
    base, comp, horq = piezas_base(), componentes(), atras({'horquilla cuello': horquilla_cuello()})
    print('Base: piezas entre sí', flush=True)
    tot += pares(base)
    print('Base: piezas con componentes', flush=True)
    tot += choques({**base, **horq}, comp)
    print('Componentes entre sí', flush=True)
    tot += pares(comp, {('motor izq', 'eje izq'), ('motor der', 'eje der')})
    for nombre, cab, cmp_ in (('Raspberry', cabeza_rp(), componentes_rp()), ('Redmi', cabeza_rm(), componentes_redmi())):
        print(f'Cabeza {nombre}: piezas entre sí y con sus componentes', flush=True)
        tot += pares(cab)
        tot += choques(cab, cmp_)
        tot += pares(cmp_, {('Raspberry', 'puertos Pi'), ('Raspberry', 'disipador')})
        for g in (0, 35, 20, -10):
            print(f'Cabeza {nombre} inclinada {g} grados frente al cuello', flush=True)
            m = {k: inclinar(v, g) for k, v in {**cab, **cmp_}.items()}
            fijo = {**horq, 'puente': base['puente'], 'pedestal': base['pedestal'], 'servo inclinación': comp['servo inclinación'], 'servo giro': comp['servo giro']}
            tot += choques(m, fijo)
    print('Parada roja accesible desde arriba', flush=True)
    tot += choques({'parada y mano': cil(24, 120, *PARADA, Z_TAPA + T_TAPA + 0.1)}, {'puente': base['puente'], 'pedestal': base['pedestal'], 'láser': comp['láser']})
    print('Rueda giratoria en todo su giro', flush=True)
    movil = {'horquilla giratoria': base['horquilla giratoria'], 'rueda giratoria': base['rueda giratoria']}
    for g in range(0, 360, 30):
        m = {f'{k} a {g}': v.rotate((X_GIR, 0, 0), (X_GIR, 0, 1), g) for k, v in movil.items()}
        tot += choques(m, {k: base[k] for k in ('suelo', 'torreta', 'bandeja', 'patín 3', 'patín 4', 'soporte sensor 3', 'soporte sensor 4', 'faldón 3')})
    print('TOTAL de choques:', tot)
    sys.exit(1 if tot else 0)
