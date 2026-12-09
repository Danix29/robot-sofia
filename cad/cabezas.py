"""Cuello común, cabeza con Raspberry y cabeza con Redmi A5. El eje de inclinación pasa por (0, y, Z_EJE_CABEZA)."""
from comun import *

ZC = Z_EJE_CABEZA
Y_BRAZO = 26.0          # cara interior de los brazos de la horquilla
T_BRAZO = 5.0
Y_OREJA = 37.0          # cara interior de las orejas de la cabeza
T_OREJA = 4.0
INCL_ARRIBA, INCL_ABAJO = 35.0, 10.0


def horquilla_cuello():
    """Disco que gira sobre el pedestal y dos brazos que sujetan la cabeza."""
    p = cil(70, T_DISCO, z=Z_DISCO)
    for s in (1, -1):
        y0, y1 = sorted((s * Y_BRAZO, s * (Y_BRAZO + T_BRAZO)))
        ancho = 9.5
        b = caja(-ancho, ancho, y0, y1, Z_DISCO + 1, ZC).union(cil_y(2 * ancho, T_BRAZO, 0, y0, ZC))
        n = cq.Workplane('YZ').polyline([(s * Y_BRAZO + s * 0.1, Z_DISCO + T_DISCO), (s * (Y_BRAZO - 9), Z_DISCO + T_DISCO), (s * Y_BRAZO + s * 0.1, Z_DISCO + T_DISCO + 12)]).close().extrude(3)
        p = p.union(b).union(n.translate((-ancho, 0, 0))).union(n.translate((ancho - 3, 0, 0)))
    # brazo izquierdo: servo de inclinación. El eje del servo coincide con el de la cabeza.
    q = [caja(-6.5, 6.5, Y_BRAZO - 1, Y_BRAZO + T_BRAZO + 1, ZC - 17.3, ZC + 6.3)]
    for dz in (-19.9, 8.9):
        q.append(cil_y(1.7, 20, 0, Y_BRAZO - 5, ZC + dz))
    p = p.union(cil_y(25, T_BRAZO, 0, Y_BRAZO, ZC))
    # brazo derecho: pivote con inserto M3
    p = p.union(cil_y(11, 11, 0, -(Y_OREJA - 0.4), ZC))
    q.append(cil_y(INS, 8, 0, -(Y_OREJA - 0.4) - 1, ZC))
    # unión con el brazo del servo de giro: hueco para una cruceta o disco y tornillo central
    q += [cil(21.5, 2.2, z=Z_DISCO - 0.01), cil(7.5, 20, z=Z_DISCO - 1)]
    q += [cil(1.8, 20, x, y, Z_DISCO - 1) for x, y in ((7.5, 0), (-7.5, 0), (0, 7.5), (0, -7.5))]
    q += [ranura(14, 8, 20, x, 0, Z_DISCO - 1, 90) for x in (-21, 21)]   # cables
    return quitar(p, q)


def puente_cabeza():
    """Pieza interior que cuelga del techo de la cabeza y abraza la horquilla. Igual en las dos versiones."""
    z1 = ZC + 31.0
    p = caja(-12, 28, -(Y_OREJA + T_OREJA), Y_OREJA + T_OREJA, z1, z1 + 4)
    q = []
    for s in (1, -1):
        y0, y1 = sorted((s * Y_OREJA, s * (Y_OREJA + T_OREJA)))
        p = p.union(caja(-10, 10, y0, y1, ZC, z1 + 1)).union(cil_y(20, T_OREJA, 0, y0, ZC))
        n = cq.Workplane('YZ').polyline([(s * (Y_OREJA + 0.1), z1), (s * (Y_OREJA - 7), z1), (s * (Y_OREJA + 0.1), z1 - 9)]).close().extrude(4)
        p = p.union(n.translate((-10, 0, 0))).union(n.translate((6, 0, 0)))
    # oreja izquierda: cruceta del servo; derecha: tornillo de pivote
    q += [cil_y(7.5, 20, 0, Y_OREJA - 5, ZC), cil_y(21.5, 2.0, 0, Y_OREJA - 0.01, ZC)]
    q += [cil_y(1.8, 20, dx, Y_OREJA - 5, ZC + dz) for dx, dz in ((7.5, 0), (-7.5, 0), (0, 7.5), (0, -7.5))]
    q.append(cil_y(M3, 20, 0, -(Y_OREJA + T_OREJA) - 5, ZC))
    q += [cil(M3, 20, x, y, z1 - 5) for x, y in TOR_PUENTE]
    q.append(ranura(50, 16, 20, 8, 0, z1 - 5, 90))
    return quitar(p, q)


TOR_PUENTE = [(-6.0, 30.0), (-6.0, -30.0), (22.0, 30.0), (22.0, -30.0)]


def _perfil(x0, x1, z0, z1, r_dt, r_db, r_tt, r_tb):
    """Contorno lateral con un radio distinto en cada esquina: delante/detrás y arriba/abajo."""
    w = cq.Workplane('XZ').moveTo(x0 + r_tb, z0).lineTo(x1 - r_db, z0)
    k = math.sqrt(0.5)
    w = w.threePointArc((x1 - r_db + r_db * k, z0 + r_db - r_db * k), (x1, z0 + r_db)).lineTo(x1, z1 - r_dt)
    w = w.threePointArc((x1 - r_dt + r_dt * k, z1 - r_dt + r_dt * k), (x1 - r_dt, z1)).lineTo(x0 + r_tt, z1)
    w = w.threePointArc((x0 + r_tt - r_tt * k, z1 - r_tt + r_tt * k), (x0, z1 - r_tt)).lineTo(x0, z0 + r_tb)
    return w.threePointArc((x0 + r_tb - r_tb * k, z0 + r_tb - r_tb * k), (x0 + r_tb, z0)).close()


def _solido(ancho, off, dims, radios, canto):
    x0, x1, z0, z1 = dims
    rr = [max(r - off, 1.0) for r in radios]
    s = _perfil(x0 + off, x1 - off, z0 + off, z1 - off, *rr).extrude(ancho / 2 - off, both=True)
    c = max(canto - off, 0.6)
    return s.faces('<Y or >Y').edges().fillet(c)


def _ranura_cuello():
    """Hueco inferior por donde entra la horquilla en todo el recorrido."""
    r = 52.0
    a, b = r * math.sin(math.radians(INCL_ARRIBA)) + 11, r * math.sin(math.radians(INCL_ABAJO)) + 11
    return caja(-a, b, -39, 39, ZC - 70, ZC - 24).edges('|Z').fillet(6)


# ------------------------------------------------------------------ Raspberry
RP_W = 140.0
RP_DIM = (-45.0, 45.0, ZC - 47.0, ZC + 47.0)
RP_RAD = (18.0, 34.0, 18.0, 36.0)
X_CORTE = -14.0
OJO_Y, OJO_Z = 26.0, ZC + 9.0
X_PI = -27.0                              # cara delantera de la placa de la Raspberry
PI_Y = 20.5                               # la placa va a un lado: los puertos quedan fuera del cuello
PI_AGUJ = [(PI_Y + dy, dz) for dy in (-39.0, 19.0) for dz in (-24.5, 24.5)]
PI_Z = ZC + 6.0
UNION_RP = [(y, z) for y in (-58.0, 58.0) for z in (ZC + 38.5, ZC - 28.0)]


def _rp_cascara():
    fuera = _solido(RP_W, 0, RP_DIM, RP_RAD, 12)
    dentro = _solido(RP_W, PARED, RP_DIM, RP_RAD, 12)
    return fuera, dentro


def cabeza_rp_frente():
    fuera, dentro = _rp_cascara()
    p = fuera.cut(dentro).intersect(caja(X_CORTE, 60, -90, 90, 100, 300))
    ext = []
    for y, z in UNION_RP:                                                         # uniones con la trasera
        ext.append(cil_x(9, 14, X_CORTE, y, z).union(caja(X_CORTE, X_CORTE + 14, min(y, 70 * (1 if y > 0 else -1)), max(y, 70 * (1 if y > 0 else -1)), z - 3, z + 3)))
    for x, y in TOR_PUENTE:                                                       # cuelga el puente
        ext.append(cil(9, 14, x, y, ZC + 35.0))
    for y in (-48.5, 0, 48.5):                                                    # barra que aprieta los ojos
        for z in ((OJO_Z + 27.5,) if y == 0 else (OJO_Z,)):
            ext.append(cil_x(8, 20, 33.5, y, z))
    for y in (-16.5, 16.5):                                                       # bloque de la cámara
        ext.append(cil_x(6.5, 25, 27.0, y, ZC - 24.0))
    for e in ext:
        p = p.union(e.intersect(fuera).intersect(caja(X_CORTE, 60, -90, 90, 100, 300)))
    q = []
    for s in (1, -1):
        q.append(cil_x(33.4, 30, 35, s * OJO_Y, OJO_Z))
        q.append(cil_x(37.6, 10, 45 - PARED - 10 + 1.2, s * OJO_Y, OJO_Z))       # asiento del cristal
    q.append(cil_x(9.0, 40, 20, 0, ZC - 24.0))
    q.append(cq.Workplane('YZ').circle(5).workplane(offset=14).circle(10.5).loft().translate((30, 0, ZC - 24.0)))
    q += [cil_x(2.6, 12, 20, y, ZC - 24.0) for y in (-16.5, 16.5)]
    q += [cil_x(INS, INS_H + 2, X_CORTE - 1, y, z) for y, z in UNION_RP]
    q += [cil(INS, INS_H + 1, x, y, ZC + 34.0) for x, y in TOR_PUENTE]
    q += [cil_x(2.6, 8, 32.5, y, z) for y, z in ((-48.5, OJO_Z), (48.5, OJO_Z), (0, OJO_Z + 27.5))]
    q.append(_ranura_cuello())
    for y in (-56, -50, 50, 56):                                                  # micrófonos, uno por lado
        q.append(cil_x(1.6, 40, 20, y, ZC - 22))
    for i in range(-2, 3):                                                        # altavoz, por el lado derecho
        for j in range(-2, 3):
            if abs(i) + abs(j) < 4:
                q.append(cil_y(3, 30, 14 + i * 6, -80, ZC + 2 + j * 6))
    return quitar(p, q)


def cabeza_rp_trasera():
    fuera, dentro = _rp_cascara()
    zona = caja(-60, X_CORTE - 0.15, -90, 90, 100, 300)
    p = fuera.cut(dentro).intersect(zona)
    ext = []
    for y, z in UNION_RP:
        ext.append(cil_x(9, 40, X_CORTE - 0.15 - 40, y, z))
    for dy, dz in PI_AGUJ:
        ext.append(cil_x(6.5, 40, X_PI - 1.5 - 40, dy, PI_Z + dz))
    for e in ext:
        p = p.union(e.intersect(fuera).intersect(zona))
    # labio interior que centra las dos mitades
    labio = dentro.cut(_solido(RP_W, PARED + 1.6, RP_DIM, RP_RAD, 12)).intersect(caja(X_CORTE - 6, X_CORTE + 3, -90, 90, ZC - 20, 300))
    labio = labio.cut(caja(-60, 0, -50, 50, ZC + 30, 300))
    for y, z in UNION_RP:
        labio = labio.cut(caja(-60, 0, y - 13, y + 13, z - 7, z + 7))
    p = p.union(labio)
    q = []
    for y, z in UNION_RP:
        q += [cil_x(M3, 60, -70, y, z), cil_x(M3_CAB, 60, X_CORTE - 4 - 60, y, z)]
    q += [cil_x(2.2, 10, X_PI - 1.5 - 9, dy, PI_Z + dz) for dy, dz in PI_AGUJ]
    q.append(_ranura_cuello())
    q.append(caja(-38, -17.5, 60, 80, PI_Z - 27, PI_Z + 27))                      # puertos de la Raspberry
    q += [cil_y(2.6, 20, -27.5, 60, PI_Z + dz) for dz in (31.5, -31.5)]
    for y in range(-48, 49, 12):                                                  # aire
        q.append(caja(-60, -30, y - 1.6, y + 1.6, ZC + 12, ZC + 27))
        q.append(caja(-38, -20, y - 1.6, y + 1.6, ZC + 40, ZC + 60))
    return quitar(p, q)


def tapa_puertos_cabeza():
    p = caja(-37.6, -17.9, 0, PARED, PI_Z - 26.6, PI_Z + 26.6)
    p = p.union(caja(-34, -21, PARED - 0.01, PARED + 2, PI_Z - 36, PI_Z + 36).edges('|Y').fillet(3))
    return quitar(p, [cil_y(M3, 20, -27.5, -5, PI_Z + dz) for dz in (31.5, -31.5)])


def barra_ojos():
    """Aprieta por detrás las dos pantallas, sea cual sea el patrón de agujeros de su placa."""
    p = caja(0, 4, -54, 54, OJO_Z - 6, OJO_Z + 6).union(caja(0, 4, -6, 6, OJO_Z, OJO_Z + 33))
    p = p.edges('|X').fillet(2.5)
    q = [cil_x(M3, 10, -2, y, z) for y, z in ((-48.5, OJO_Z), (48.5, OJO_Z), (0, OJO_Z + 27.5))]
    q += [caja(-1, 6, s * OJO_Y - 11, s * OJO_Y + 11, OJO_Z - 2.5, OJO_Z + 2.5) for s in (1, -1)]
    return quitar(p, q)


def brida_camara():
    """Sujeta la cámara OV5647 (25 x 24) contra el frente."""
    z = ZC - 24.0
    p = caja(0, 3, -21, 21, z - 14, z + 14).edges('|X').fillet(3)
    q = [cil_x(M3, 10, -2, y, z) for y in (-16.5, 16.5)]
    q += [cil_x(2.2, 10, -2, dy, z + dz) for dy in (-10.5, 10.5) for dz in (-2.5, 10.0)]
    q.append(caja(-1, 4, -8.5, 8.5, z - 15, z - 6))
    return quitar(p, q)


def tapon_camara():
    """Tapa la cámara a mano: entra a presión en el cono del frente."""
    p = cq.Workplane('XY').circle(8.6).workplane(offset=8).circle(5.6).loft()
    return p.union(cil(25, 2.2, z=-2.2))


def aro_altavoz():
    """Aro para altavoz redondo de 40 mm; se pega por dentro del lateral."""
    return anillo(23, 18, 2, 0).union(anillo(23, 20.4, 7, 0))


# --------------------------------------------------------------------- Redmi A5
# Cabe en las dos medidas que publica Xiaomi: 171,7 x 77,8 y 173,3 x 79,4, con espuma de 1 mm.
MV_L, MV_H, MV_T = 175.0, 81.0, 10.4
RM_W = 204.0
RM_DIM = (-32.0, 29.0, ZC - 48.0, ZC + 48.0)
RM_RAD = (3.5, 3.5, 14.0, 24.0)
X_MV = 15.5                              # plano donde apoya la espalda del móvil
X_MARCO = X_MV + MV_T                    # separación entre carcasa y marco
UNION_RM = [(y, z) for y in (-95.5, 95.5) for z in (ZC + 34.0, ZC - 34.0)] + [(y, ZC + 44.3) for y in (-38.0, 38.0)] + [(y, ZC - 44.3) for y in (-50.0, 50.0)]


def _rm_cuerpo():
    fuera = _solido(RM_W, 0, RM_DIM, RM_RAD, 8)
    dentro = _solido(RM_W, PARED, RM_DIM, RM_RAD, 8)
    zona = caja(-60, X_MARCO - 0.1, -120, 120, 100, 300)
    p = fuera.cut(dentro).intersect(zona)
    # respaldo: marco de 3 mm donde descansa el móvil, abierto en el centro para que respire
    resp = caja(X_MV - 3, X_MV, -110, 110, ZC - 60, ZC + 60).cut(caja(0, 40, -72, 72, ZC - 29, ZC + 29).edges('|X').fillet(8))
    p = p.union(resp.intersect(dentro.union(fuera)).intersect(zona))
    # topes de los cuatro lados
    for s in (1, -1):
        y0, y1 = sorted((s * MV_L / 2, s * (MV_L / 2 + 2)))
        for z0, z1 in ((ZC + 18, ZC + 42), (ZC - 42, ZC - 18)):
            p = p.union(caja(X_MV - 1, X_MARCO - 0.1, y0, y1, z0, z1).intersect(fuera))
        z0, z1 = sorted((ZC + s * MV_H / 2, ZC + s * 47))
        for y in (-70, -25, 25, 70):
            p = p.union(caja(X_MV - 1, X_MARCO - 0.1, y - 6, y + 6, z0, z1).intersect(fuera))
    ext = []
    for y, z in UNION_RM:
        ext.append(cil_x(7.0, 24, X_MARCO - 0.1 - 24, y, z))
    for x, y in TOR_PUENTE:
        ext.append(cil(9, 14, x if x < 10 else 9.0, y, ZC + 35.0))
    for e in ext:
        p = p.union(e.intersect(fuera).intersect(zona))
    # refuerzo de la junta central
    p = p.union(caja(-16, 12, -3, 3, ZC + 35, ZC + 48).intersect(fuera))
    q = [cil_x(2.6, 12, X_MARCO - 10, y, z) for y, z in UNION_RM]
    q += [cil(INS, INS_H + 1, x if x < 10 else 9.0, y, ZC + 34.0) for x, y in TOR_PUENTE]
    q.append(_ranura_cuello())
    q.append(caja(-30, 12.4, -39, 39, ZC - 50, ZC + 30))                        # sitio para la horquilla
    for s in (1, -1):                                                           # cables y sonido por los dos lados
        q.append(caja(X_MV - 4, X_MARCO - 1.5, min(s * 86, s * 99), max(s * 86, s * 99), ZC - 17.5, ZC + 17.5))
        for j in range(-2, 3):
            q.append(caja(6, 20, min(s * 98, s * 110), max(s * 98, s * 110), ZC + j * 6 - 1.2, ZC + j * 6 + 1.2))
    for y in (-62, 0, 62):                                                      # acceso a botones, arriba y abajo
        if y != 0:
            q.append(caja(X_MV + 1.5, X_MV + 8.5, y - 13, y + 13, ZC + 39, ZC + 60))
    for y in range(-84, 85, 12):                                                # aire por detrás
        if abs(y) > 42:
            q.append(caja(-60, -20, y - 1.8, y + 1.8, ZC - 12, ZC + 22))
    for x in (-8, 4):                                                           # tornillos que unen las dos mitades
        q += [cil_y(M3, 20, x, -10, ZC + 40.0)]
    return quitar(p, q)


def carcasa_redmi(lado=1):
    z = caja(-60, 60, 0.08, 120, 100, 300) if lado > 0 else caja(-60, 60, -120, -0.08, 100, 300)
    return _rm_cuerpo().intersect(z)


def _rm_marco():
    fuera = _solido(RM_W, 0, RM_DIM, RM_RAD, 8)
    p = fuera.intersect(caja(X_MARCO, 60, -120, 120, 100, 300))
    ventana = caja(0, 60, -(MV_L / 2 - 4.5), MV_L / 2 - 4.5, ZC - (MV_H / 2 - 4.2), ZC + MV_H / 2 - 4.2).edges('|X').fillet(5)
    q = [ventana]
    for y, z in UNION_RM:
        q += [cil_x(M3, 40, 10, y, z), cil_x(5.9, 10, X_MARCO + 1.7, y, z)]
    return quitar(p, q)


def marco_redmi(lado=1):
    """Frente que sujeta el móvil; cada mitad se atornilla a su lado de la carcasa."""
    z = caja(-60, 60, 0.08, 120, 100, 300) if lado > 0 else caja(-60, 60, -120, -0.08, 100, 300)
    return _rm_marco().intersect(z)


def puente_cabeza_redmi():
    """El mismo puente, con los tornillos delanteros más atrás para dejar sitio al móvil."""
    z1 = ZC + 31.0
    p = puente_cabeza().intersect(caja(-60, 12.0, -60, 60, 100, 300))
    return quitar(p, [cil(M3, 20, 9.0, y, z1 - 5) for y in (30.0, -30.0)])
