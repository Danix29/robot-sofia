"""Nombre y motivo de cada prueba que ha fallado."""
import glob, html, os, re
os.chdir(os.path.join(os.path.dirname(__file__), '..', 'android', 'nucleo'))
for x in glob.glob('build/test-results/test/*.xml'):
    for m in re.finditer(r'<testcase name="([^"]+)" classname="([^"]+)"[^>]*>\s*<failure message="([^"]{0,300})[^>]*>(.*?)</failure>', open(x, encoding='utf8').read(), re.S):
        sitio = re.search(r'\((\w+Test\.kt:\d+)\)', m[4])
        print('-', m[2].split('.')[-1], '|', m[1], '|', html.unescape(m[3])[:220], '|', sitio and sitio[1])
