"""python -X utf8 -m unittest prueba_informe   (desde herramientas/)"""
import unittest

from informe import resumir

CAB = 'hora;bateria;grados;memoria_app_mb;memoria_libre_mb;imagenes_s;reconexiones;nombres;arranque;cuidado;modo'


def linea(minuto, bateria=80, grados=35.0, memoria=200, reconexiones=0, nombres=0, arranque=1, cuidado='NORMAL'):
    return f'2026-12-08T{10 + minuto // 60:02d}:{minuto % 60:02d}:00.123Z;{bateria};{grados};{memoria};900;30.0;{reconexiones};{nombres};{arranque};{cuidado};ESPERA'


class Informe(unittest.TestCase):
    def test_prueba_limpia(self):
        r = resumir('\n'.join([CAB, *(linea(m, nombres=m // 20) for m in range(481))]))
        self.assertEqual((r['horas'], r['cierres'], r['huecos'], r['nombres'], r['apto']), (8.0, 0, 0, 24, True))

    def test_calor_no_apto(self):
        r = resumir('\n'.join([CAB, *(linea(m, grados=42.5 if m == 100 else 35) for m in range(481))]))
        self.assertEqual((r['grados_max'], r['apto']), (42.5, False))

    def test_cierre_y_hueco(self):
        r = resumir('\n'.join([CAB, linea(0, nombres=3, reconexiones=2), linea(1, nombres=3, reconexiones=2), linea(30, arranque=2, nombres=1, reconexiones=0)]))
        self.assertEqual((r['cierres'], r['huecos'], r['nombres'], r['reconexiones'], r['apto']), (1, 1, 4, 2, False))

    def test_contadores_a_cero_sin_cierre(self):           # al emparejar de nuevo la app empieza a contar otra vez
        self.assertEqual(resumir('\n'.join([CAB, linea(0, nombres=5), linea(1, nombres=2)]))['nombres'], 7)

    def test_corta_no_apta_y_linea_a_medias(self):
        r = resumir('\n'.join([CAB, linea(0), linea(1), '2026-12-08T10:02']))
        self.assertEqual((r['muestras'], r['apto']), (2, False))

    def test_apagado_brusco_deja_ceros_y_una_linea_cortada(self):   # visto en el móvil simulado al cortarle la corriente
        r = resumir('\n'.join([CAB, linea(0), linea(1)[:20], '\0' * 60 + linea(2, arranque=2), linea(3, arranque=2)]))
        self.assertEqual((r['muestras'], r['cierres']), (3, 1))

    def test_vacio(self):
        with self.assertRaises(ValueError):
            resumir(CAB)


if __name__ == '__main__':
    unittest.main()
