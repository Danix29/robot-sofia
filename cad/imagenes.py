"""Dibuja el robot montado y despiezado. Uso: python imagenes.py"""
import os
import sys

import vtk
from vtk.util import numpy_support as ns

from comprobar import *

SAL = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'planos')
BLANCO, GRIS, OSC, MET, VERDE, ROJO = (.95, .95, .93), (.62, .66, .70), (.16, .17, .19), (.75, .62, .35), (.35, .70, .50), (.85, .2, .2)


def actor(p, color, alfa=1.0):
    import numpy as np
    pts, tri = [], []
    for s in p.vals() if p.solids().size() == 0 else p.solids().vals():
        v, t = s.tessellate(0.15, 0.25)
        n = len(pts)
        pts += [(a.x, a.y, a.z) for a in v]
        tri += [(3, a + n, b + n, c + n) for a, b, c in t]
    pd, vp, ca = vtk.vtkPolyData(), vtk.vtkPoints(), vtk.vtkCellArray()
    vp.SetData(ns.numpy_to_vtk(np.array(pts, dtype=float), deep=True))
    ca.ImportLegacyFormat(ns.numpy_to_vtkIdTypeArray(np.array(tri, dtype=np.int64).ravel(), deep=True))
    pd.SetPoints(vp)
    pd.SetPolys(ca)
    nor = vtk.vtkPolyDataNormals()
    nor.SetInputData(pd)
    nor.SetFeatureAngle(35)
    nor.SplittingOn()
    m = vtk.vtkPolyDataMapper()
    m.SetInputConnection(nor.GetOutputPort())
    a = vtk.vtkActor()
    a.SetMapper(m)
    pr = a.GetProperty()
    pr.SetColor(*color)
    pr.SetOpacity(alfa)
    pr.SetAmbient(.28)
    pr.SetDiffuse(.72)
    pr.SetSpecular(.12)
    return a


def foto(actores, fichero, pos, foco, zoom=1.0, tam=(1100, 1100)):
    r = vtk.vtkRenderer()
    r.SetBackground(1, 1, 1)
    for a in actores:
        r.AddActor(a)
    for p, i in (((400, 300, 700), .7), ((500, -500, 300), .45), ((-500, 200, 400), .35)):
        l = vtk.vtkLight()
        l.SetPosition(*p)
        l.SetFocalPoint(*foco)
        l.SetIntensity(i)
        r.AddLight(l)
    w = vtk.vtkRenderWindow()
    w.SetOffScreenRendering(1)
    w.SetMultiSamples(8)
    w.SetSize(*tam)
    w.AddRenderer(r)
    c = r.GetActiveCamera()
    c.SetPosition(*pos)
    c.SetFocalPoint(*foco)
    c.SetViewUp(0, 0, 1)
    r.ResetCamera()
    c.Zoom(zoom)
    r.ResetCameraClippingRange()
    w.Render()
    f = vtk.vtkWindowToImageFilter()
    f.SetInput(w)
    f.ReadFrontBufferOff()
    e = vtk.vtkPNGWriter()
    e.SetFileName(os.path.join(SAL, fichero))
    e.SetInputConnection(f.GetOutputPort())
    e.Write()
    print(fichero, flush=True)


def color(n):
    if any(k in n for k in ('rueda', 'marco', 'parachoques', 'patín')):
        return OSC
    if any(k in n for k in ('faldón', 'tapa', 'puente', 'pedestal', 'RP ', 'carcasa')) and 'cabeza' not in n or n == 'tapa puertos cabeza':
        return BLANCO
    if 'motor ' in n and 'soporte' not in n or 'eje' in n:
        return MET
    return {'celdas': VERDE, 'láser': (.25, .27, .32), 'Redmi A5': (.03, .04, .06), 'Raspberry': (.1, .5, .25)}.get(n, GRIS)


if __name__ == '__main__':
    base, comp, cuello = piezas_base(), componentes(), atras({'horquilla cuello': horquilla_cuello()})
    rp = {**cabeza_rp(), **componentes_rp()}
    rm = {**cabeza_rm(), **componentes_redmi()}
    ojos = {}
    for s in (1, -1):
        ojos[f'pupila {s}'] = cil_x(58, 0.6, X_MV + 9.35 + X_SUP, s * 41, ZC)
    parada = {'parada': cil(22, 12, *PARADA, Z_TAPA + T_TAPA)}
    V = (520, 420, 330)
    F = (0, 0, 130)

    def ac(d, **k):
        return [actor(v, (.37, .82, 1) if n.startswith(('pupila', 'ojo')) else ROJO if n == 'parada' else color(n), **k) for n, v in d.items()]
    comun = ac({**base, **comp, **cuello, **parada})
    foto(comun + ac(rp), 'robot-raspberry.png', V, F, 1.45)
    foto(comun + ac({**rm, **ojos}), 'robot-redmi.png', V, F, 1.45)
    tras = (-560, -380, 300)
    foto(comun + ac(rp), 'robot-raspberry-detras.png', tras, F, 1.45)
    dentro = {k: v for k, v in base.items() if not k.startswith(('faldón', 'tapa', 'puente', 'pedestal'))}
    foto(ac({**dentro, **{k: v for k, v in comp.items() if not k.startswith('servo')}}), 'base-por-dentro.png', (300, 260, 420), (0, 0, 50), 1.4)

    def mover(d, dz, dx=0):
        return {k: v.translate((dx, 0, dz)) for k, v in d.items()}
    sep = {}
    sep.update(mover({k: v for k, v in base.items() if k == 'suelo' or k.startswith(('patín', 'soporte', 'torreta', 'horquilla', 'rueda', 'pata'))}, 0))
    sep.update(mover({k: v for k, v in comp.items() if k.startswith(('rueda', 'motor', 'eje'))}, 0))
    sep.update(mover({'bandeja': base['bandeja'], 'celdas': comp['celdas']}, 45))
    sep.update(mover({k: v for k, v in base.items() if k.startswith(('faldón', 'parach')) or k == 'tapa puertos'}, 110))
    sep.update(mover({'tapa': base['tapa'], 'láser': comp['láser']}, 160))
    sep.update(mover({'puente': base['puente']}, 215))
    sep.update(mover({'pedestal': base['pedestal'], 'servo giro': comp['servo giro']}, 250))
    sep.update(mover({**cuello, 'servo inclinación': comp['servo inclinación']}, 290))
    for nom, cab in (('raspberry', rp), ('redmi', {**rm, **ojos})):
        d = dict(sep)
        delante = ('RP frente', 'ojo', 'barra', 'brida', 'cámara', 'marco', 'Redmi', 'pupila')
        d.update(mover({k: v for k, v in cab.items() if k.startswith(delante)}, 350, 70))
        d.update(mover({k: v for k, v in cab.items() if not k.startswith(delante)}, 350, -50))
        foto(ac(d), f'despiece-{nom}.png', (900, 800, 620), (0, 0, 330), 1.35, (1100, 1600))
    sys.exit(0)
