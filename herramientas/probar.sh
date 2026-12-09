#!/usr/bin/env bash
# Pruebas del núcleo:  bash herramientas/probar.sh [filtro de clase]
cd "$(dirname "$0")/../android" || exit 1
export JAVA_HOME=/c/Claude/.tools/jdk21
[ -n "$1" ] && F=(--tests "$1")
./gradlew --console=plain -q :nucleo:test "${F[@]}" 2>&1 | grep -vE "^\s+at (java|jdk|org\.(junit|gradle))" | tail -${LINEAS:-60}
r=${PIPESTATUS[0]}
python - <<'P'
import glob, re
n = f = s = 0
for x in glob.glob('nucleo/build/test-results/test/*.xml'):
    m = re.search(r'tests="(\d+)" skipped="(\d+)" failures="(\d+)" errors="(\d+)"', open(x, encoding='utf8').read())
    n += int(m[1]); s += int(m[2]); f += int(m[3]) + int(m[4])
print(f'pruebas {n}, fallos {f}, omitidas {s}')
P
exit $r
