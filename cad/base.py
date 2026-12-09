"""Base rodante, igual para las dos versiones. Cada función devuelve la pieza en su sitio."""
from comun import *

# Pestañas que unen el faldón con el suelo y con la tapa (ángulos libres de ruedas)
ANG_PEST = (12, 39, 126, 160, 200, 234, 321, 348)
R_PEST = R_SUELO - 7.0
PATA_BAT = [(24.0, 12.0), (24.0, -12.0)]
TOR_TORRETA = [(-64 + 38.5 * math.cos(math.radians(a)), 38.5 * math.sin(math.radians(a))) for a in (35, 325, 148, 212)]
TOR_BAT = [(-46.0, 17.0), (-46.0, -17.0)]
CONTACTOS = [(64.0, 16.0), (64.0, -16.0)]
PARADA = (-87.0, 0.0)


def _rejilla():
    """Agujeros de 3,4 cada 10 mm en la zona delantera para atornillar placas donde convenga."""
    r = []
    for x in range(28, 79, 10):
        for y in range(-50, 51, 10):
            if math.hypot(x, y) > 88 or min(math.hypot(x - a, y - b) for a, b in CONTACTOS) < 9:
                continue
            if min(math.hypot(x - a, y - b) for a, b in SENS_PATIN + PATA_BAT) < 18 and x > 60:
                continue
            if min(math.hypot(x - a, y - b) for a, b in PATA_BAT) < 8 or abs(abs(y) - x) < 9 * 1.414:
                continue
            r.append((float(x), float(y)))
    return r


def suelo():
    p = cil(2 * R_SUELO, T_SUELO, z=Z_SUELO)
    q = []
    for s in (1, -1):
        q.append(caja(-44, 44, min(s * 66, s * 130), max(s * 66, s * 130), 0, 60))        # rueda
        for x in (-19, 19):
            q.append(ranura(12, M3, 20, x, s * 53, 10, 90))                               # soporte de motor
    q.append(cil(2 * R_HUECO_GIR, 20, X_GIR, 0, 10))
    for x, y in SENS_PATIN:
        q.append(caja(x - 4.5, x + 4.5, y - 5, y + 5, 10, 30))
        q += [cil(2.6, 20, x, y + dy, 10) for dy in (10.2, -10.2)]
    for x, y in SENS_LADO:
        s = 1 if y > 0 else -1
        y0, y1 = sorted((y + s * 1.0, y + s * 16.0))
        q.append(caja(x - 5, x + 5, y0, y1, 10, 30))
        q += [cil(M3, 20, x + dx, y - s * 5.0, 10) for dx in (-7.5, 7.5)]
    for x, y in SENS_PATIN:
        q += [cil(M3, 20, x + dx, y, 10) for dx in (9.5, -9.5)]
    q += [cil(M3, 20, x, y, 10) for x, y in TOR_TORRETA + PATA_BAT + _rejilla()]
    q += [cil(5.3, 20, x, y, 10) for x, y in CONTACTOS]
    q += [cil(M3, 20, *polar(R_PEST, a), 10) for a in ANG_PEST]
    return quitar(p, q)


def soporte_motor(lado=1):
    """Ángulo que sujeta el motor por su cara con dos M3 a 17 mm."""
    z0 = Z_SUELO + T_SUELO
    p = caja(-25, 25, Y_CARA_MOTOR, Y_CARA_MOTOR + 4, z0, 55)
    p = p.edges('|Y and >Z').fillet(10)
    for s in (1, -1):
        x0, x1 = sorted((s * 13.6, s * 25))
        p = p.union(caja(x0, x1, Y_CARA_MOTOR - 22, Y_CARA_MOTOR, z0, z0 + 4))
        x0, x1 = sorted((s * 22, s * 25))
        nervio = cq.Workplane('YZ').polyline([(Y_CARA_MOTOR, z0 + 4), (Y_CARA_MOTOR - 18, z0 + 4), (Y_CARA_MOTOR, z0 + 24)]).close().extrude(3)
        p = p.union(nervio.translate((min(x0, x1), 0, 0)))
    q = [cil_y(7.6, 10, 0, Y_CARA_MOTOR - 2, Z_EJE)]
    for s in (8.5, -8.5):
        q += [cil_y(M3, 10, s, Y_CARA_MOTOR - 2, Z_EJE), cil_y(M3_CAB, 4, s, Y_CARA_MOTOR + 2.4, Z_EJE)]
    q += [cil(INS, 10, x, 53, z0 - 1) for x in (-19, 19)]
    p = quitar(p, q)
    return p if lado > 0 else p.mirror('XZ')


def torreta():
    """Puente sobre la rueda giratoria; también sostiene la parte trasera de la batería."""
    z0 = Z_SUELO + T_SUELO
    p = anillo(43.5, R_HUECO_GIR, 4, z0).translate((X_GIR, 0, 0))
    p = p.union(anillo(37.5, R_HUECO_GIR, 53.2 - z0, z0).translate((X_GIR, 0, 0)))
    p = p.union(cil(75, 5.0, X_GIR, 0, 48.2))
    cono = cq.Workplane('XY').circle(43.5).workplane(offset=6.5).circle(37.3).loft().cut(cil(2 * R_HUECO_GIR, 20, z=-1))
    p = p.union(cono.translate((X_GIR, 0, z0 + 4)))
    for x, y in TOR_BAT:
        p = p.union(cil(9, 6.0, x, y, 47.2))
    q = [cil(5.3, 20, X_GIR, 0, 40), caja(-120, X_GIR - 34, -60, 60, 0, 60)]
    # recortes del anillo para ver y limpiar la rueda, y para aligerar
    for a in (60, 180, 300):
        q.append(caja(20, 60, -13, 13, z0 + 6, 45).rotate((0, 0, 0), (0, 0, 1), a).translate((X_GIR, 0, 0)))
    q += [cil(M3, 20, x, y, 10) for x, y in TOR_TORRETA]
    q += [cil(M3_CAB + 0.6, 40, x, y, z0 + 4) for x, y in TOR_TORRETA]
    q += [cil(INS, 10, x, y, 46.5) for x, y in TOR_BAT]
    p = quitar(p, q)
    p = p.intersect(caja(-200, 0, -36.8, 36.8, 0, 100))
    for a in (160, 200):                                       # sitio para los anclajes del faldón
        p = p.cut(cil(19, 30, *polar(R_PEST - 3, a), z0 - 1))
    return p.intersect(cil(2 * (R_SUELO - 0.6), 100))


def horquilla_giratoria():
    """Brazo de la rueda giratoria. Gira con un M5 que atraviesa la torreta."""
    x0 = X_GIR - AVANCE_GIR
    p = cil(26, 5.5, X_GIR, 0, 41.5).union(caja(x0 - 8, X_GIR, -13, 13, 41.5, 47))
    for s in (1, -1):
        y0, y1 = sorted((s * 8.2, s * 12.2))
        brazo = caja(x0 - 8, x0 + 8, y0, y1, 20, 47).union(cil_y(16, 4, x0, y0, 20))
        p = p.union(brazo)
    q = [cil(5.2, 20, X_GIR, 0, 35), cq.Workplane('XY').polygon(6, 9.4).extrude(3.6).translate((X_GIR, 0, 41.4)),
         cil_y(M3, 40, x0, -20, 20)]
    return quitar(p, q)


def rueda_giratoria():
    p = cil_y(D_GIR, ANCHO_GIR, X_GIR - AVANCE_GIR, -ANCHO_GIR / 2, D_GIR / 2)
    p = p.edges().fillet(2.0)
    return p.cut(cil_y(3.6, 40, X_GIR - AVANCE_GIR, -20, D_GIR / 2))


def patin_sensor():
    """Trineo bajo el suelo: impide el vuelco y rodea la ventana del sensor. Queda a 8 mm del suelo."""
    p = cq.Workplane('XZ').moveTo(-15, 12).lineTo(15, 12).lineTo(15, 9).threePointArc((0, -0.0), (-15, 9)).close().extrude(9, both=True)
    p = quitar(p, [caja(-5.5, 5.5, -6, 6, -5, 20)] + [cil(M3, 30, dx, 0, -5) for dx in (9.5, -9.5)] + [cil(M3_CAB, 10.0, dx, 0, -3.0) for dx in (9.5, -9.5)])
    return p.translate((0, 0, Z_SUELO - 12))


def soporte_sensor():
    """Separa el sensor de desnivel 10 mm del suelo de la base; con ranuras para varios modelos de placa."""
    p = caja(-6, 6, -13.5, 13.5, 0, 10)
    q = [caja(-4.6, 4.6, -5.2, 5.2, -1, 20)]
    q += [cil(2.2, 12, 0, s * 10.2, -1) for s in (1, -1)]
    return quitar(p, q).translate((0, 0, Z_SUELO + T_SUELO))


def soporte_sensor_lado(lado=1):
    """Cuña que inclina el sensor lateral hacia fuera para ver el borde antes que la rueda."""
    t = math.tan(math.radians(INCL_LADO))
    p = cq.Workplane('YZ').polyline([(-9, 0), (9, 0), (9, 6 + 0 * t), (-9, 6 + 18 * t)]).close().extrude(12.2, both=True)
    haz = caja(-4.8, 4.8, -4.6, 4.6, -30, 40).rotate((0, 0, 0), (1, 0, 0), INCL_LADO).translate((0, 0, 11.2))
    q = [haz]
    for dx in (-10.2, 10.2):
        q.append(cil(2.2, 30, dx, 0, -9).rotate((0, 0, 0), (1, 0, 0), INCL_LADO).translate((0, 0, 11.2)))
    for dx in (-7.5, 7.5):
        q.append(cil(INS, INS_H, dx, -5.0, -0.01))
    p = quitar(p, q)
    return p if lado > 0 else p.mirror('XZ')


def bandeja_bateria():
    """Cuna para seis 18650 en plano. Atrás se atornilla a la torreta y delante a dos patas."""
    x0, x1 = BAT_X - BAT_LX / 2, BAT_X + BAT_LX / 2
    y1 = BAT_LY / 2
    p = caja(x0 - 2, x1 + 2, -y1 - 2, y1 + 2, Z_BAT, Z_BAT + 14)
    p = p.edges('|Z').fillet(3)
    p = p.cut(caja(x0, x1, -y1, y1, Z_BAT + 2.2, 100))
    p = p.union(caja(x1, 30, -18, 18, Z_BAT, Z_BAT + 4))
    q = [cil(M3, 20, x, y, 50) for x, y in PATA_BAT + TOR_BAT]
    q += [cil(M3_CAB + 0.4, 2, x, y, Z_BAT + 1.1) for x, y in TOR_BAT]
    q.append(cil(13, 10, X_GIR, 0, 50))
    for y in (-38, 38):                                   # bridas
        for x in (x0 - 3, x1 - 1):
            q.append(caja(x, x + 4, y - 3, y + 3, Z_BAT + 2.2, Z_BAT + 4.4))
    for y in (-48, -28.5, -9.5, 9.5, 28.5, 48):           # ventilación
        q.append(ranura(34, 6, 10, BAT_X + 2, y, 50))
    q.append(caja(x1 - 3, x1 + 3, 40, 52, Z_BAT + 4, 100))  # salida de cables
    return quitar(p, q)


def pata_bateria():
    z0 = Z_SUELO + T_SUELO
    p = cil(9, Z_BAT - z0, 0, 0, z0)
    return quitar(p, [cil(INS, INS_H + 1, 0, 0, z0 - 1), cil(INS, INS_H + 1, 0, 0, Z_BAT - INS_H)])


def tapa():
    """Cierra la base y lleva los cuatro postes del láser."""
    p = cil(2 * R_FALDON, T_TAPA, z=Z_TAPA).edges('>Z').fillet(1.5)
    p = p.cut(anillo(R_FALDON - 1.0, R_FALDON - 2.65, 1.7, Z_TAPA - 0.01))  # ranura que centra el faldón
    for s in (1, -1):                                                    # arcos de rueda
        y0, y1 = sorted((s * 66.5, s * 100.5))
        arco = caja(-26, 26, y0, y1, Z_TAPA + 1, Z_TAPA + 8.0).edges('|Z').fillet(4).edges('>Z').fillet(2)
        p = p.union(arco.intersect(cil(2 * R_FALDON - 3, 200)))
    postes = [(x + X_SUP, y) for x, y in POSTES_LASER]
    for x, y in postes:
        p = p.union(cil(11, 1.5, x, y, Z_TAPA + T_TAPA)).union(cil(6.2, 8.0, x, y, Z_TAPA + T_TAPA))
    q = [cil(37, 20, X_MOTOR_LASER + X_SUP, 0, 70),
         caja(-12 + X_SUP, 39 + X_SUP, -30, 30, 60, 100).edges('|Z').fillet(6)]
    for s in (1, -1):
        y0, y1 = sorted((s * 68.5, s * 98.5))
        q.append(caja(-23, 23, y0, y1, 60, Z_TAPA + 6.0))
    q += [cil(2.6, 20, x, y, Z_TAPA - 1) for x, y in postes]
    for a in ANG_PATAS:
        q += [k.translate((X_SUP, 0, 0)) for k in _agujeros_pata(a, Z_TAPA - 1)]
    q += [cil(M3, 20, *polar(R_PEST, a), 70) for a in ANG_PEST]
    q += [cil(M3_CAB, 5, *polar(R_PEST, a), Z_TAPA + 2) for a in ANG_PEST]
    q.append(cil(16.4, 20, *PARADA, 70))                                                 # parada roja
    q.append(caja(-90, -76.6, 22, 41.4, 60, 100))                                        # interruptor general 19,4 x 13,4
    return quitar(p, q)


def _agujeros_pata(a, z):
    """Tornillo y paso de cables de cada pata, en la dirección tangente."""
    x, y = polar(R_PATA, a)
    tx, ty = -math.sin(math.radians(a)), math.cos(math.radians(a))
    return [cil(M3, 20, x + tx * 5.5, y + ty * 5.5, z), cil(M3_CAB, 3.2, x + tx * 5.5, y + ty * 5.5, z), cil(7, 20, x - tx * 4, y - ty * 4, z)]


def _pestanas(a0, a1):
    r = []
    for a in ANG_PEST:
        b = a if a0 <= a <= a1 else a - 360
        if not (a0 <= b <= a1):
            continue
        x, y = polar(R_PEST, a)
        for z in (Z_SUELO + T_SUELO, Z_TAPA - 7):
            t = caja(-6, 12, -6, 6, 0, 7).union(cil(12, 7, -6, 0, 0))
            if z > 50:                                                                     # cartela a 45 grados
                t = t.union(cq.Workplane('XZ').polyline([(-12, 0.01), (12, 0.01), (12, -24)]).close().extrude(6, both=True))
            t = t.translate((3, 0, 0))
            t = t.rotate((0, 0, 0), (0, 0, 1), a).translate((x, y, z))
            r.append((t.intersect(cil(2 * (R_FALDON - 1), 200)), cil(INS, 8.5, x, y, z - (1 if z < 50 else 0.3))))
    return r


def faldon(a0, a1):
    """Un cuarto de la pared. El delantero lleva las ventanas de los ultrasonidos; el trasero, la de los puertos."""
    p = anillo(R_FALDON, R_FALDON - PARED, Z_TAPA - 22.0, 22.0)
    p = p.union(anillo(R_FALDON - 1.25, R_FALDON - PARED, Z_TAPA - 22.0 + 1.4, 22.0)).intersect(sector(a0 + 0.08, a1 - 0.08))
    huecos = []
    for t, h in _pestanas(a0, a1):
        p = p.union(t)
        huecos.append(h)
    # solape interior con el cuarto siguiente
    alto = Z_TAPA - 34.0
    p = p.union(anillo(R_FALDON - PARED + 0.2, R_FALDON - PARED - 1.8, alto, 28.0).intersect(sector(a1 - 3, a1 - 0.1)))
    p = p.union(anillo(R_FALDON - PARED - 0.2, R_FALDON - PARED - 1.8, alto, 28.0).intersect(sector(a1 - 1, a1 + 2.2)))
    for a in (27, -27):                                                                    # dos HC-SR04
        if a0 < a < a1:
            for d in (-13, 13):
                c = cil_x(16.6, 60, 70, d, 62).rotate((0, 0, 0), (0, 0, 1), a)
                huecos.append(c)
    for a in (-60, -20, 20, 60):                                                           # guías del parachoques
        if a0 < a < a1:
            huecos.append(cil_x(6.6, 60, 80, 0, 37).rotate((0, 0, 0), (0, 0, 1), a))
    if a0 < 180 < a1:
        huecos.append(caja(-130, -80, -20, 20, 34, 58))                                    # puertos USB
        huecos += [cil_x(INS - 1.2, 60, -130, d, 46) for d in (-25, 25)]
    for a in range(105, 256, 10):                                                          # rejillas de aire
        if a0 + 6 < a < a1 - 6 and min(abs(a - b) for b in ANG_PEST) > 6 and not 165 <= a <= 195:
            huecos.append(caja(90, 120, -1.5, 1.5, 58, 68).rotate((0, 0, 0), (0, 0, 1), a))
    return quitar(p, huecos)


def tapa_puertos():
    """Tapa curva con hueco para el USB-C de carga y el USB de la ESP32."""
    p = anillo(R_FALDON + 2.2, R_FALDON + 0.2, 30, 31).intersect(sector(180 - 16, 180 + 16))
    q = [cil_x(M3, 60, -130, d, 46) for d in (-25, 25)]
    q += [caja(-130, -80, d - 5.5, d + 5.5, 42, 50) for d in (-9, 9)]
    return quitar(p, q)


def parachoques(lado=1):
    """Medio arco delantero. Se desliza sobre dos tornillos M3 por lado."""
    a0, a1 = (0.3, 76) if lado > 0 else (-76, -0.3)
    p = anillo(R_PARACHOQUES + 0.0, R_PARACHOQUES - 2.2, 20, 27).intersect(sector(a0, a1))
    q = []
    for a in (20, 60):
        g = a * lado
        boss = cil_x(10, 6, R_PARACHOQUES - 8, 0, 37).rotate((0, 0, 0), (0, 0, 1), g).intersect(anillo(R_PARACHOQUES, R_FALDON + 0.6, 60, 10))
        p = p.union(boss)
        q.append(cil_x(M3, 30, 95, 0, 37).rotate((0, 0, 0), (0, 0, 1), g))
        q.append(cil_x(M3_CAB, 10, R_PARACHOQUES - 1.4, 0, 37).rotate((0, 0, 0), (0, 0, 1), g))
    # lengüeta que une las dos mitades por dentro
    if lado > 0:
        p = p.union(anillo(R_PARACHOQUES - 2.2 + 0.01, R_PARACHOQUES - 2.9, 12, 31).intersect(sector(-4, 4)))
    return quitar(p, q)


def soporte_final():
    """Escuadra con ranuras para un microinterruptor de 20 x 10 x 6 con agujeros a 9,5 mm."""
    p = caja(-12, 12, 0, 16, 0, 4).union(caja(-12, 12, 0, 3.5, 0, 22))
    q = [ranura(10, M3, 10, s * 6.5, 10, -1, 90) for s in (1, -1)]
    for s in (4.75, -4.75):
        q.append(cq.Workplane('XZ').slot2D(8, 2.5, 90).extrude(-10).translate((s, -2, 14)))
    return quitar(p, q)


def soporte_ultrasonidos():
    """Marco para pegar el HC-SR04 por dentro del faldón."""
    p = caja(-24, 24, -11.5, 11.5, 0, 5)
    q = [cil(16.6, 10, s * 13, 0, -1) for s in (1, -1)]
    q.append(caja(-22.8, 22.8, -10.2, 10.2, 3.2, 10))
    return quitar(p, q)


def puente():
    """Disco sobre cuatro patas: deja girar el láser debajo y sostiene el cuello."""
    p = cil(172, T_PTE, z=Z_PTE)
    h = Z_PTE - (Z_TAPA + T_TAPA)
    q = []
    for a in ANG_PATAS:
        x, y = polar(R_PATA, a)
        pata = cq.Workplane('XY').slot2D(24, 13).extrude(h + 1).rotate((0, 0, 0), (0, 0, 1), a + 90).translate((x, y, Z_TAPA + T_TAPA))
        p = p.union(pata.intersect(cil(172, 300)))
        tx, ty = -math.sin(math.radians(a)), math.cos(math.radians(a))
        q.append(cil(INS, INS_H + 4, x + tx * 5.5, y + ty * 5.5, Z_TAPA + T_TAPA - 1))
        q.append(cil(7, h + 20, x - tx * 4, y - ty * 4, Z_TAPA + T_TAPA - 1))
    q.append(caja(-18.5, 7.5, -8, 8, Z_PTE - 2, 200))               # fondo del servo de giro
    q.append(caja(-120, -72 - X_SUP, -45, 45, Z_PTE - 5, 200))              # deja libre la parada roja
    q += [cil(M3, 20, *polar(R_PEDESTAL, a), Z_PTE - 5) for a in ANG_PEDESTAL]
    q += [cil(M3_CAB, 2.2, *polar(R_PEDESTAL, a), Z_PTE - 0.2) for a in ANG_PEDESTAL]
    for a in (0, 90, 270):                                          # aligerar y pasar cables
        q.append(ranura(40, 17, 20, *polar(60, a), Z_PTE - 2, a + 90))
    return quitar(p, q)


R_PEDESTAL, ANG_PEDESTAL = 36.5, (45, 135, 225, 315)


def pedestal():
    """Lleva el servo que gira la cabeza a los lados; el disco del cuello descansa en su borde."""
    z0 = Z_PTE + T_PTE
    p = cil(86, 5.5, z=z0).union(anillo(32, 28.5, Z_TOPE_PEDESTAL - z0, z0))
    q = [cil(INS, 20, *polar(R_PEDESTAL, a), z0 - 1) for a in ANG_PEDESTAL]
    ZE = 143.0                                                     # cara inferior de las orejas del servo
    for x0, x1 in ((-23.6, -17.3), (6.3, 12.6)):
        p = p.union(caja(x0, x1, -7.5, 7.5, z0, ZE))
    q.append(caja(-17.3, 6.3, -6.5, 6.5, z0 - 1, 200))             # cuerpo del servo
    for x in (-19.9, 8.9):                                         # tornillos del servo, a 28,8 mm
        q.append(cil(1.7, 14, x, 0, ZE - 12))
    q.append(caja(-40, -25, -6, 6, z0 + 5.5, z0 + 16))             # cables del cuello
    q.append(caja(25, 40, -6, 6, z0 + 5.5, z0 + 16))
    return quitar(p, q)


def cortes_en_cuartos(pieza):
    """Para impresoras de menos de 220 mm: delante, izquierda, detrás y derecha."""
    return [pieza.intersect(sector(a + 0.06, a + 89.94)) for a in (-45, 45, 135, 225)]


def pletina():
    """Une los cuartos: cuatro tornillos M3 pasantes."""
    p = caja(36, 74, -7, 7, 0, 4).edges('|Z').fillet(3)
    return quitar(p, [cil(M3, 10, x, s, -1) for x in (42, 68) for s in (3.6, -3.6)])


def agujeros_pletina(z):
    """En la tapa, las dos pletinas traseras van por encima; todas las demás, por debajo."""
    r = []
    for a in (45, 135, 225, 315):
        for x in (42, 68):
            for s in (3.6, -3.6):
                r.append(cil(M3, 12, x, s, z).rotate((0, 0, 0), (0, 0, 1), a))
    return r
