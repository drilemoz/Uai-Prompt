#!/usr/bin/env bash
set -euo pipefail
mkdir -p dist
cp app/build/outputs/apk/debug/app-debug.apk dist/UaiPromptIA.apk
test -s dist/UaiPromptIA.apk
(cd dist && sha256sum UaiPromptIA.apk > UaiPromptIA.apk.sha256)
