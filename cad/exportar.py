"""Genera los STL, cada uno ya girado como debe ir en la cama. Uso: python exportar.py"""
import csv
import os
import shutil

import trimesh

from extras import *

SAL = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'impresion')
X, Y = (1, 0, 0), (0, 1, 0)


def girar(p, *giros):
    for eje, g in giros:
        p = p.rotate((0, 0, 0), eje, g)
    return p


def a_la_cama(p):
    b = p.val().BoundingBox()
    return p.translate((-(b.xmin + b.xmax) / 2, -(b.ymin + b.ymax) / 2, -b.zmin))


def con_pletinas(p, z):
    return quitar(p, agujeros_pletina(z))


def lista():
    """carpeta, nombre, pieza, unidades, material, paredes, relleno %, soportes"""
    N, S = 'no', 'si'
    L = []

    def a(c, n, p, u=1, m='PETG', w=3, r=15, s=N):
        L.append((c, n, a_la_cama(p), u, m, w, r, s))

    c = '1-PRUEBAS'
    a(c, 'prueba_encajes', prueba_encajes(), r=30, w=4)
    a(c, 'prueba_laser', prueba_laser(), r=30, w=4)
    i, d = prueba_marco_redmi()
    a(c, 'prueba_marco_redmi_izquierda', i, r=15, w=3)
    a(c, 'prueba_marco_redmi_derecha', d, r=15, w=3)

    c = '2-BASE'
    a(c, 'soporte_motor_izquierdo', girar(soporte_motor(1), (X, -90)), w=4, r=40)
    a(c, 'soporte_motor_derecho', girar(soporte_motor(-1), (X, 90)), w=4, r=40)
    a(c, 'torreta_rueda', girar(torreta(), (X, 180)), w=4, r=30, s=S)
    a(c, 'horquilla_rueda', girar(horquilla_giratoria(), (X, 180)), w=4, r=40)
    a(c, 'rueda_giratoria', girar(rueda_giratoria(), (X, 90)), w=4, r=30)
    a(c, 'patin', girar(patin_sensor(), (X, 180)), 4, w=4, r=40)
    a(c, 'soporte_sensor', soporte_sensor(), 4, w=3, r=30)
    a(c, 'soporte_sensor_lado_izquierdo', soporte_sensor_lado(1), w=3, r=30)
    a(c, 'soporte_sensor_lado_derecho', soporte_sensor_lado(-1), w=3, r=30)
    a(c, 'bandeja_bateria', bandeja_bateria(), w=3, r=25)
    a(c, 'pata_bateria', pata_bateria(), 2, w=4, r=40)
    for k, (n, g) in enumerate((('delantero', -45), ('izquierdo', 45), ('trasero', 135), ('derecho', 225))):
        a(c, f'faldon_{n}', faldon(g, g + 90), m='PETG blanco', w=3, r=15, s=S)
    a(c, 'tapa_puertos_base', tapa_puertos(), m='PETG blanco')
    a(c, 'parachoques_izquierdo', parachoques(1), m='PETG negro', w=3, r=20)
    a(c, 'parachoques_derecho', parachoques(-1), m='PETG negro', w=3, r=20)
    a(c, 'soporte_final_carrera', soporte_final(), 3, w=4, r=40)
    a(c, 'soporte_ultrasonidos', soporte_ultrasonidos(), 2)
    a(c, 'puente', girar(puente(), (X, 180)), m='PETG blanco', w=4, r=20)
    a(c, 'pedestal_cuello', pedestal(), m='PETG blanco', w=4, r=30)
    a(c, 'horquilla_cuello', horquilla_cuello(), w=4, r=40, s=S)

    c = '2-BASE/cama-de-220-o-mas'
    a(c, 'suelo_entero', suelo(), w=4, r=30)
    a(c, 'tapa_entera', tapa(), m='PETG blanco', w=4, r=20)
    c = '2-BASE/cama-menor-de-220'
    nombres = ('delante', 'izquierda', 'detras', 'derecha')
    for n, q in zip(nombres, cortes_en_cuartos(con_pletinas(suelo(), Z_SUELO - 2))):
        a(c, f'suelo_{n}', q, w=4, r=30)
    for n, q in zip(nombres, cortes_en_cuartos(con_pletinas(tapa(), Z_TAPA - 2))):
        a(c, f'tapa_{n}', q, m='PETG blanco', w=4, r=20)
    a(c, 'pletina_union', pletina(), 8, w=4, r=100)

    c = '3-CABEZA-RASPBERRY'
    a(c, 'cabeza_frente', girar(cabeza_rp_frente(), (Y, -90)), m='PETG blanco', s=S)
    a(c, 'cabeza_trasera', girar(cabeza_rp_trasera(), (Y, 90)), m='PETG blanco', s=S)
    a(c, 'puente_cabeza', girar(puente_cabeza(), (X, 180)), w=4, r=40)
    a(c, 'barra_ojos', girar(barra_ojos(), (Y, 90)), w=4, r=40)
    a(c, 'brida_camara', girar(brida_camara(), (Y, 90)), w=4, r=40)
    a(c, 'tapa_puertos_cabeza', girar(tapa_puertos_cabeza(), (X, 90)), m='PETG blanco', s=S)
    a(c, 'aro_altavoz', aro_altavoz())
    a(c, 'tapon_camara', tapon_camara(), w=3, r=30)

    c = '4-CABEZA-REDMI-A5'
    a(c, 'carcasa_izquierda', girar(carcasa_redmi(1), (X, 90)), m='PETG blanco', s=S)
    a(c, 'carcasa_derecha', girar(carcasa_redmi(-1), (X, -90)), m='PETG blanco', s=S)
    a(c, 'marco_izquierdo', girar(marco_redmi(1), (Y, -90)), m='PETG negro', w=4, r=40)
    a(c, 'marco_derecho', girar(marco_redmi(-1), (Y, -90)), m='PETG negro', w=4, r=40)
    a(c, 'puente_cabeza_redmi', girar(puente_cabeza_redmi(), (X, 180)), w=4, r=40)

    c = '5-BASE-DE-CARGA'
    a(c, 'cargador_suelo', cargador_suelo())
    a(c, 'cargador_pared', cargador_pared())
    return L


if __name__ == '__main__':
    if os.path.isdir(SAL):
        for n in os.listdir(SAL):
            if n[0].isdigit() and os.path.isdir(os.path.join(SAL, n)):
                shutil.rmtree(os.path.join(SAL, n))
    filas, malas = [], 0
    for c, n, p, u, m, w, r, s in lista():
        d = os.path.join(SAL, c)
        os.makedirs(d, exist_ok=True)
        f = os.path.join(d, f'{n}_x{u}.stl')
        cq.exporters.export(p, f, tolerance=0.03, angularTolerance=0.12)
        t = trimesh.load(f)
        trozos = [k for k in t.split(only_watertight=False) if k.area > 1 and k.faces.shape[0] > 11]
        if len(trozos) == 1 and not t.is_watertight:                # quita triángulos sueltos sin volumen
            t = trozos[0]
            t.export(f)
        ok = t.is_watertight and t.is_winding_consistent and len(t.split()) == 1
        malas += not ok
        x, y, z = t.extents
        filas.append([c, n, u, m, w, r, s, round(x, 1), round(y, 1), round(z, 1), round(t.volume / 1000, 1), 'ok' if ok else 'REVISAR'])
        print(f'{"ok " if ok else "MAL"} {c}/{n} x{u}  {x:.0f}x{y:.0f}x{z:.0f}  {t.volume / 1000:.1f} cm3', flush=True)
    with open(os.path.join(SAL, 'lista.csv'), 'w', newline='', encoding='utf-8-sig') as h:
        k = csv.writer(h, delimiter=';')
        k.writerow('carpeta pieza unidades material paredes relleno soportes largo ancho alto cm3 malla'.split())
        k.writerows(filas)
    print('piezas distintas', len(filas), 'mallas con problemas', malas)
