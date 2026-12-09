"""Medidas y ayudas comunes. Milímetros; x hacia delante, y a la izquierda, z=0 en el suelo."""
import math

import cadquery as cq

# --- Holguras y tornillería ---------------------------------------------------
HOLG = 0.3          # entre piezas que encajan
INS = 4.0           # agujero para inserto roscado M3
INS_H = 6.0
M3 = 3.4            # paso de tornillo M3
M3_CAB = 6.4
M25 = 2.9
PARED = 2.4

# --- Alturas ------------------------------------------------------------------
Z_SUELO, T_SUELO = 20.0, 4.0
Z_TAPA, T_TAPA = 77.0, 4.0
Z_PTE, T_PTE = 125.0, 4.0
Z_TOPE_PEDESTAL = 157.8
Z_DISCO, T_DISCO = 158.0, 4.0
Z_EJE_CABEZA = 214.5

# --- Radios -------------------------------------------------------------------
R_FALDON = 108.0
R_SUELO = R_FALDON - PARED - 0.4
R_PARACHOQUES = 111.2

# Láser, puente, cuello y cabeza van 12 mm detrás del eje de las ruedas para que no cabecee al frenar.
# Esas piezas se dibujan centradas en x=0 y se desplazan al montar.
X_SUP = -12.0

# --- Ruedas y motores (JGA25-370, reductora de 21 mm) -------------------------
D_RUEDA, ANCHO_RUEDA, Y_RUEDA = 80.0, 27.0, 83.5
Z_EJE = 40.0
Y_CARA_MOTOR = 64.0
D_MOTOR, L_REDUCTORA, L_MOTOR, L_COD = 25.0, 21.0, 30.8, 10.0

# --- Rueda giratoria impresa --------------------------------------------------
X_GIR, D_GIR, ANCHO_GIR, AVANCE_GIR = -64.0, 40.0, 14.0, 10.0
R_HUECO_GIR = 33.5

# --- Láser LDS02RR, medido en su modelo STEP y girado 180 grados --------------
Z_LASER = Z_TAPA + T_TAPA + 8.0 + 13.6     # plano z=0 del modelo
POSTES_LASER = [(47.0, -27.2), (44.0, 28.5), (-20.5, 38.6), (-24.5, -33.6)]
X_MOTOR_LASER = 52.9

# --- Puente que sujeta el cuello ----------------------------------------------
R_PATA = 78.0
ANG_PATAS = (50, 130, 230, 310)

# --- Sensores de desnivel -----------------------------------------------------
SENS_PATIN = [(82.0, 40.0), (82.0, -40.0), (-75.0, 52.0), (-75.0, -52.0)]
SENS_LADO = [(56.0, 72.0), (56.0, -72.0)]   # miran 30 grados hacia fuera: ven el suelo en y = +-93
INCL_LADO = 30.0

# --- Batería 2S3P: seis 18650 tumbadas ----------------------------------------
BAT_X, BAT_LX, BAT_LY, BAT_LZ = -37.0, 67.0, 116.0, 19.2   # centro y tamaño
Z_BAT = 54.0


def caja(x0, x1, y0, y1, z0, z1):
    return cq.Workplane('XY').box(x1 - x0, y1 - y0, z1 - z0, centered=False).translate((x0, y0, z0))


def cil(d, h, x=0.0, y=0.0, z=0.0):
    return cq.Workplane('XY').circle(d / 2).extrude(h).translate((x, y, z))


def cil_x(d, h, x, y, z):
    return cq.Workplane('YZ').circle(d / 2).extrude(h).translate((x, y, z))


def cil_y(d, h, x, y, z):
    """Cilindro que avanza hacia +y desde y."""
    return cq.Workplane('XZ').circle(d / 2).extrude(-h).translate((x, y, z))


def anillo(re, ri, h, z=0.0):
    return cq.Workplane('XY').circle(re).circle(ri).extrude(h).translate((0, 0, z))


def ranura(lx, ly, h, x, y, z, ang=0.0):
    """Ranura redondeada; lx es el largo total."""
    r = cq.Workplane('XY').slot2D(max(lx, ly + 0.01), ly).extrude(h)
    return r.rotate((0, 0, 0), (0, 0, 1), ang).translate((x, y, z))


def polar(r, grados):
    a = math.radians(grados)
    return r * math.cos(a), r * math.sin(a)


def sector(a0, a1, r=200.0, z0=-10.0, z1=400.0):
    """Cuña entre dos ángulos, para partir piezas redondas."""
    n = 12
    pts = [(0.0, 0.0)] + [polar(r, a0 + (a1 - a0) * i / n) for i in range(n + 1)]
    return cq.Workplane('XY').polyline(pts).close().extrude(z1 - z0).translate((0, 0, z0))


def unir(lista):
    r = lista[0]
    for p in lista[1:]:
        r = r.union(p)
    return r


def quitar(pieza, lista):
    for p in lista:
        pieza = pieza.cut(p)
    return pieza
