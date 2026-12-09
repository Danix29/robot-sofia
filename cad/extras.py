"""Base de carga, piezas de prueba y copias simplificadas de los componentes comprados."""
import os

from base import *
from cabezas import *

REF = 'C:/Claude/.tools/cad-ref/lds02rr.step'


# ------------------------------------------------------------------ base de carga
def cargador_suelo():
    """Placa de 4 mm sobre la que entra la parte delantera del robot, con dos láminas elásticas."""
    p = caja(0, 112, -62, 62, 0, 4)
    cuña = cq.Workplane('XZ').polyline([(-16, 0), (0, 0), (0, 4)]).close().extrude(62, both=True)
    p = p.union(cuña)
    p = p.union(caja(40, 76, -27, 27, 3.9, 10))                                    # taco de contactos
    q = []
    for s in (1, -1):
        q += [caja(36, 80, s * 16 - 5.2, s * 16 + 5.2, 8.6, 12), cil(INS, 12, 70, s * 16, 2.5), cil(INS, 12, 46, s * 16, 2.5)]
    q.append(caja(60, 130, -3, 3, 4, 8))                                           # cable
    for y in (-50, 0.0, 50):
        q += [cil(M3, 20, 101, y, -5), cil(M3_CAB, 3, 101, y, -0.8)]
    return quitar(p, q)


def cargador_pared():
    """Pared en V: el láser la reconoce por su forma. Llega a 135 mm para cruzar el plano del láser (113 mm)."""
    h = 135.0
    w = cq.Workplane('XY').polyline([(92, -62), (108, -62), (108, -6), (124, 0), (108, 6), (108, 62), (92, 62), (92, 58), (103.5, 58), (103.5, 8), (119, 0), (103.5, -8), (103.5, -58), (92, -58)]).close().extrude(h)
    p = w.translate((0, 0, 4.0))
    for y in (-50, 50):
        p = p.union(caja(92, 108, y - 8, y + 8, 4, 12))
    p = p.union(caja(94, 116, -8, 8, 4, 12))
    q = [cil(INS, 8, 101, y, 3.5) for y in (-50, 0.0, 50)]
    q.append(caja(80, 140, -3, 3, 3, 8))
    return quitar(p, q)


# -------------------------------------------------------------- piezas de prueba
def prueba_encajes():
    """Se imprime primero: motor, inserto, servo, tornillo M3, ojo y ranura, para ajustar holguras."""
    p = caja(0, 96, 0, 46, 0, 4)
    p = p.union(cil(9, 10, 84, 10)).union(cil(9, 10, 84, 34))
    q = [cil(7.6, 10, 18, 23, -1), cil(M3, 10, 9.5, 23, -1), cil(M3, 10, 26.5, 23, -1)]
    q += [cil(4.0, 12, 84, 10, 1), cil(4.2, 12, 84, 34, 1)]
    q += [caja(38, 61.6, 8, 21, -1, 10), cil(1.7, 10, 35.4, 14.5, -1), cil(1.7, 10, 64.2, 14.5, -1)]
    q += [cil(16.6, 10, 46, 34, -1), cil(6.2, 10, 64, 34, -1), cil(2.6, 10, 72, 34, -1), cil(2.2, 10, 72, 26, -1)]
    return quitar(p, q)


def prueba_laser():
    """Placa de 2 mm con los cuatro postes: comprueba el láser antes de imprimir la tapa."""
    p = None
    pts = POSTES_LASER
    for i in range(4):
        (xa, ya), (xb, yb) = pts[i], pts[(i + 1) % 4]
        l = math.hypot(xb - xa, yb - ya)
        t = caja(0, l, -5, 5, 0, 2).rotate((0, 0, 0), (0, 0, 1), math.degrees(math.atan2(yb - ya, xb - xa))).translate((xa, ya, 0))
        p = t if p is None else p.union(t)
    for x, y in pts:
        p = p.union(cil(11, 3.5, x, y)).union(cil(6.2, 10, x, y))
    return quitar(p, [cil(2.6, 20, x, y, -1) for x, y in pts])


def prueba_marco_redmi():
    """Contorno del hueco del móvil, de 4 mm: se prueba el Redmi antes de gastar plástico en la cabeza."""
    e = caja(-MV_L / 2 - 3, MV_L / 2 + 3, -MV_H / 2 - 3, MV_H / 2 + 3, 0, 4).edges('|Z').fillet(8)
    p = e.cut(caja(-MV_L / 2, MV_L / 2, -MV_H / 2, MV_H / 2, -1, 10).edges('|Z').fillet(7))
    return p.intersect(caja(0, 200, -100, 100, -1, 10)), p.intersect(caja(-200, 0, -100, 100, -1, 10))


# --------------------------------------------------------------- componentes
def componentes():
    c = {}
    for s, n in ((1, 'izq'), (-1, 'der')):
        y0 = s * (Y_RUEDA - ANCHO_RUEDA / 2)
        y1 = s * (Y_RUEDA + ANCHO_RUEDA / 2)
        c['rueda ' + n] = cil_y(D_RUEDA, ANCHO_RUEDA, 0, min(y0, y1), Z_EJE)
        l = L_REDUCTORA + L_MOTOR + L_COD
        c['motor ' + n] = cil_y(D_MOTOR, l, 0, Y_CARA_MOTOR - l if s > 0 else -Y_CARA_MOTOR, Z_EJE)
        c['eje ' + n] = cil_y(7.0, 2.5, 0, Y_CARA_MOTOR if s > 0 else -Y_CARA_MOTOR - 2.5, Z_EJE)
    c['celdas'] = caja(BAT_X - BAT_LX / 2 + 0.3, BAT_X + BAT_LX / 2 - 0.3, -BAT_LY / 2 + 0.3, BAT_LY / 2 - 0.3, Z_BAT + 2.25, Z_BAT + 2.25 + BAT_LZ)
    if os.path.exists(REF):
        c['láser'] = cq.importers.importStep(REF).rotate((0, 0, 0), (0, 0, 1), 180).translate((X_SUP, 0, Z_LASER))
    ZE = 143.0
    c['servo giro'] = caja(-17.0, 6.0, -6.2, 6.2, ZE - 16.2, ZE + 6.5).union(caja(-21.9, 10.9, -6.2, 6.2, ZE, ZE + 2.4)).union(cil(11.8, 4, 0, 0, ZE + 6.5)).union(cil(4.8, 4, 0, 0, ZE + 10.5))
    # servo de inclinación: orejas apoyadas en la cara interior del brazo izquierdo
    yb = Y_BRAZO
    c['servo inclinación'] = caja(-6.2, 6.2, yb - 18.6, yb + 4.1, ZC - 17.0, ZC + 6.0).union(caja(-6.2, 6.2, yb - 2.4, yb, ZC - 21.9, ZC + 10.9)).union(cil_y(4.8, 5.5, 0, yb + 4.1, ZC))
    for k in ('servo giro', 'servo inclinación'):
        c[k] = c[k].translate((X_SUP, 0, 0))
    return c


def atras(d):
    """Lleva a su sitio lo que se dibuja centrado en x=0."""
    return {k: v.translate((X_SUP, 0, 0)) for k, v in d.items()}


def componentes_rp():
    c = {}
    c['Raspberry'] = caja(X_PI - 1.5, X_PI, PI_Y - 42.5, PI_Y + 42.5, PI_Z - 28, PI_Z + 28)
    c['puertos Pi'] = caja(X_PI, X_PI + 17.5, PI_Y + 24.5, PI_Y + 45.5, PI_Z - 27, PI_Z + 27)
    c['disipador'] = caja(X_PI, X_PI + 9, PI_Y - 24, PI_Y + 4, PI_Z - 22, PI_Z + 20)
    xf = 45 - PARED + 1.2
    for s, n in ((1, 'izq'), (-1, 'der')):
        c['ojo ' + n] = cil_x(36.6, 2.4, xf - 2.4, s * OJO_Y, OJO_Z).union(caja(xf - 4.0, xf - 2.4, s * OJO_Y - 19, s * OJO_Y + 19, OJO_Z - 19, OJO_Z + 26))
    c['cámara'] = caja(25.5, 27.0, -12.5, 12.5, ZC - 37, ZC - 13).union(cil_x(8, 6, 27, 0, ZC - 24))
    return atras(c)


def componentes_redmi():
    return atras({'Redmi A5': caja(X_MV + 1.0, X_MV + 9.3, -86.65, 86.65, ZC - 39.7, ZC + 39.7).edges('|X').fillet(8)})


def inclinar(pieza, grados):
    """Positivo mira hacia arriba."""
    return pieza.rotate((X_SUP, 0, ZC), (X_SUP, 1, ZC), -grados)
