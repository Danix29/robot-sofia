"""Peso, centro de gravedad, vuelco y detección de escaleras con las piezas reales del modelo."""
import csv
import os

from comprobar import *

CSV = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'impresion', 'lista.csv')
# pesos de componentes en gramos; (c) publicado por un vendedor o fabricante, (e) estimado
PESO = {'rueda izq': 60, 'rueda der': 60, 'motor izq': 100, 'motor der': 100, 'celdas': 6 * 48 + 22, 'láser': 206, 'servo giro': 13.5, 'servo inclinación': 13.5}
PESO_RP = {'Raspberry': 50, 'puertos Pi': 0, 'disipador': 12, 'ojo izq': 12, 'ojo der': 12, 'cámara': 4}
PESO_RM = {'Redmi A5': 193}
SUELTOS = [('placas de la base', 90, (52, 0, 38)), ('cables y tornillos', 120, (0, 0, 60)), ('parada e interruptor', 25, (-85, 10, 75))]
MOTRICES = [(0, 83.5), (0, -83.5)]


def gramos():
    d = {}
    for f in csv.DictReader(open(CSV, encoding='utf-8-sig'), delimiter=';'):
        d[f['pieza']] = float(f['cm3']) * 1.27 * (0.82 if float(f['relleno']) < 35 else 0.9)
    return d


def centro(items):
    m = sum(i[0] for i in items)
    return m, tuple(sum(i[0] * i[1][k] for i in items) / m for k in range(3))


def cm(p):
    ss = p.solids().vals()
    v = sum(s.Volume() for s in ss)
    c = [s.Center() for s in ss]
    return tuple(sum(s.Volume() * getattr(q, k) for s, q in zip(ss, c)) / v for k in 'xyz')


def borde(c, pts):
    n, r = len(pts), 1e9
    for i in range(n):
        (x1, y1), (x2, y2) = pts[i], pts[(i + 1) % n]
        r = min(r, abs((x2 - x1) * (c[1] - y1) - (y2 - y1) * (c[0] - x1)) / math.hypot(x2 - x1, y2 - y1))
    return r


def escaleras(v, a, sens, periodo=0.033):
    """Margen en mm entre ver el borde y perder apoyo, para el peor ángulo."""
    peor = (1e9, 0)
    for g in range(0, 90):
        n = (math.cos(math.radians(g)), math.sin(math.radians(g)))
        pr = lambda p: p[0] * n[0] + p[1] * n[1]
        frena = (v * periodo + v * v / (2 * a)) * 1000 * n[0]
        peor = min(peor, (max(map(pr, sens)) - max(map(pr, MOTRICES + [(-47, 0)])) - frena, g))
    return peor


if __name__ == '__main__':
    dens = lambda p: sum(s.Volume() for s in p.solids().vals()) / 1000 * 1.27 * 0.85
    base, comp = piezas_base(), componentes()
    fijo = [(dens(p), cm(p)) for p in base.values()] + [(dens(p), cm(p)) for p in atras({'h': horquilla_cuello()}).values()]
    fijo += [(PESO[k], cm(comp[k])) for k in PESO] + [(g, c) for _, g, c in SUELTOS]
    patines = [(82, 40), (0, 83.5), (-75, 52), (-75, -52), (0, -83.5), (82, -40)]
    for nom, cab, cmp_, pes, extra in (('Raspberry', cabeza_rp(), componentes_rp(), PESO_RP, [(35, (20 + X_SUP, -40, ZC))]), ('Redmi', cabeza_rm(), componentes_redmi(), PESO_RM, [(15, (X_SUP, 0, ZC))])):
        cabeza = [(dens(p), cm(p)) for p in cab.values()] + [(pes[k], cm(cmp_[k])) for k in pes if pes[k]] + extra
        mh, ch = centro(cabeza)
        print(f'\n{nom}: cabeza {mh:.0f} g, su centro a {ch[0] - X_SUP:+.1f} mm delante y {ch[2] - ZC:+.1f} mm sobre el eje; par máximo en el servo {mh / 1000 * (abs(ch[0] - X_SUP) + abs(ch[2] - ZC)) / 10:.2f} kg·cm (MG90S: 1,8)')
        for giro in (0, 70):
            a = math.radians(giro)
            cab2 = [(g, (X_SUP + (c[0] - X_SUP) * math.cos(a) - c[1] * math.sin(a), (c[0] - X_SUP) * math.sin(a) + c[1] * math.cos(a), c[2])) for g, c in cabeza]
            m, c = centro(fijo + cab2)
            b = borde(c, patines)
            print(f'  cuello a {giro}: {m / 1000:.2f} kg, centro x {c[0]:+.1f} y {c[1]:+.1f} z {c[2]:.0f} | vuelca a {math.degrees(math.atan(b / c[2])):.0f} grados, con {m * b / 250:.0f} g arriba | cabecea desde {-c[0] / c[2] * 9.81:.2f} m/s2 | peso en la giratoria {-c[0] / 64 * 100:.0f} %')
    print()
    ve = [(82, 40), (82, -40), (56, 93), (56, -93), (-75, 52), (-75, -52)]
    for v, a in ((.25, .5), (.25, .7), (.15, .5)):
        m, g = escaleras(v, a, ve)
        print(f'escalera a {v} m/s frenando a {a} m/s2: margen {m:.0f} mm en el peor ángulo ({g} grados)')
