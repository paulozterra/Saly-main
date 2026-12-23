#!/usr/bin/env bash
# Rutas reservadas de la ruta de programación: no van en este repo.
# Falla si algún archivo versionado está bajo pilot/, standards/, .lf/ o analysis/ en la raíz.
# Uso: tools/check_reserved_paths.sh            (revisa git ls-files)
#      tools/check_reserved_paths.sh --self-test (comprueba que el control detecta cada ruta)
set -euo pipefail

RESERVED='^(pilot|standards|\.lf|analysis)/'

find_reserved() { grep -E "$RESERVED" || true; }

if [ "${1:-}" = "--self-test" ]; then
  misses=0
  for path in pilot/x.py standards/catalog.json .lf/worker-context/a.json analysis/fixtures/f.json; do
    if [ -n "$(printf '%s\n' "$path" | find_reserved)" ]; then
      echo "RESERVED_SELF_TEST:$path:DETECTED"
    else
      echo "RESERVED_SELF_TEST:$path:MISSED"; misses=$((misses + 1))
    fi
  done
  for path in core/pom.xml deploy/packages/saly-main-dev-001.json core/src/main/java/pe/saly/core/analysis/A.java; do
    if [ -z "$(printf '%s\n' "$path" | find_reserved)" ]; then
      echo "RESERVED_SELF_TEST:$path:ALLOWED"
    else
      echo "RESERVED_SELF_TEST:$path:WRONGLY_DETECTED"; misses=$((misses + 1))
    fi
  done
  exit "$misses"
fi

found=$(git ls-files | find_reserved)
if [ -n "$found" ]; then
  echo "$found" | sed 's/^/RESERVED_PATH:/'
  echo "RESERVED_PATHS:FAIL:$(echo "$found" | wc -l)"
  exit 1
fi
echo "RESERVED_PATHS:PASS:0"
