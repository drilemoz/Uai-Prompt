#!/usr/bin/env bash
set -euo pipefail
# Check the actual files. Never require sdkmanager if the SDK is ready.
for sdk in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" /usr/local/lib/android/sdk; do
  [[ -n "$sdk" ]] || continue
  if [[ -x "$sdk/build-tools/35.0.0/aapt" && -s "$sdk/platforms/android-36/android.jar" && -x "$sdk/build-tools/35.0.0/aapt2" && -x "$sdk/build-tools/35.0.0/d8" && -x "$sdk/build-tools/35.0.0/apksigner" ]]; then
    echo "SDK pronto: $sdk" >&2
    if [[ -n "${GITHUB_ENV:-}" ]]; then
      printf 'ANDROID_HOME=%s\nANDROID_SDK_ROOT=%s\n' "$sdk" "$sdk" >> "$GITHUB_ENV"
    fi
    if [[ -n "${GITHUB_OUTPUT:-}" ]]; then echo 'ready=true' >> "$GITHUB_OUTPUT"; fi
    exit 0
  fi
done
if [[ -n "${GITHUB_OUTPUT:-}" ]]; then echo 'ready=false' >> "$GITHUB_OUTPUT"; fi
echo 'SDK incompleto: plataforma 36 ou Build Tools 35.0.0 ausentes.' >&2
exit 1
