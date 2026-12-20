#!/usr/bin/env bash
set -euo pipefail
mkdir -p build-logs
variant=${UAI_BUILD_VARIANT:-debug}
case "$variant" in debug|release) ;; *) exit 1;; esac
if [[ "$variant" == release ]]; then
  : "${UAI_KEYSTORE_PATH:?}" "${KEYSTORE_PASSWORD:?}" "${KEY_ALIAS:?}" "${KEY_PASSWORD:?}"
  test -s "$UAI_KEYSTORE_PATH"
fi
for attempt in 1 2 3; do
  if [[ "$attempt" == 3 ]]; then export UAI_MAVEN_SOURCE=central; else export UAI_MAVEN_SOURCE=mirror; fi
  log="build-logs/gradle-${attempt}.log"
  echo "Compilação ${attempt}/3; Maven: $UAI_MAVEN_SOURCE"
  if gradle --no-daemon --console=plain --stacktrace :app:assemble${variant^} 2>&1 | tee "$log"; then
    test -s app/build/outputs/apk/$variant/app-$variant.apk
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
