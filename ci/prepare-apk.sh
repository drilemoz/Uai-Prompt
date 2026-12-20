#!/usr/bin/env bash
set -euo pipefail
mkdir -p dist
variant=${UAI_BUILD_VARIANT:-debug}
case "$variant" in debug|release) ;; *) exit 1;; esac
cp "app/build/outputs/apk/$variant/app-$variant.apk" dist/UaiPromptIA.apk
test -s dist/UaiPromptIA.apk
(cd dist && sha256sum UaiPromptIA.apk > UaiPromptIA.apk.sha256)
