#!/usr/bin/env bash
set -euo pipefail
mkdir -p build-logs
for attempt in 1 2 3; do
  if [[ "$attempt" == 3 ]]; then export UAI_MAVEN_SOURCE=central; else export UAI_MAVEN_SOURCE=mirror; fi
  log="build-logs/gradle-${attempt}.log"
  echo "Compilação ${attempt}/3; Maven: $UAI_MAVEN_SOURCE"
  if gradle --no-daemon --console=plain --stacktrace :app:assembleDebug 2>&1 | tee "$log"; then
    test -s app/build/outputs/apk/debug/app-debug.apk
    exit 0
  fi
  if ! grep -Eiq 'status code (429|500|502|503|504)|Too Many Requests|Read timed out|Connect timed out|Connection reset|Temporary failure in name resolution' "$log"; then
    echo 'Erro não transitório: interrompendo sem repetir.' >&2
    exit 1
  fi
  if [[ "$attempt" != 3 ]]; then sleep "$((attempt * 30))"; fi
done
echo 'Dependências remotas indisponíveis após três tentativas.' >&2
exit 1
