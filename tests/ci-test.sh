#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
for script in ci/*.sh; do bash -n "$script"; done
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
mkdir -p "$T/sdk/platforms/android-36" "$T/sdk/build-tools/35.0.0" "$T/bin"
printf 'test' > "$T/sdk/platforms/android-36/android.jar"
for tool in aapt aapt2 d8 apksigner; do touch "$T/sdk/build-tools/35.0.0/$tool"; chmod +x "$T/sdk/build-tools/35.0.0/$tool"; done
ANDROID_HOME="$T/sdk" ANDROID_SDK_ROOT='' GITHUB_ENV="$T/env" GITHUB_OUTPUT="$T/output" bash ci/check-sdk.sh
grep -Fx 'ready=true' "$T/output"
grep -Fx "ANDROID_HOME=$T/sdk" "$T/env"
# No sdkmanager is present in the fake SDK.
cp ci/build-apk.sh "$T/"
cat > "$T/bin/gradle" <<'MOCK'
#!/usr/bin/env bash
set -eu
printf '%s\n' "$UAI_MAVEN_SOURCE" >> calls
case "$MODE" in
  transient) if [[ $(wc -l < calls) -lt 3 ]]; then echo 'Received status code 429'; exit 1; fi ;;
  permanent) echo 'Java compilation error'; exit 1 ;;
esac
mkdir -p app/build/outputs/apk/debug
printf 'mock apk' > app/build/outputs/apk/debug/app-debug.apk
MOCK
printf '#!/bin/sh\nexit 0\n' > "$T/bin/sleep"
chmod +x "$T/bin/"*
(
 cd "$T"; export PATH="$T/bin:$PATH"
 MODE=transient bash build-apk.sh
 printf 'mirror\nmirror\ncentral\n' > expected
 cmp calls expected
 rm calls
 if MODE=permanent bash build-apk.sh; then echo 'Falha deveria interromper'; exit 1; fi
 [[ $(wc -l < calls) == 1 ]]
)
if grep -Fq 'android.permission.INTERNET' app/src/main/AndroidManifest.xml; then exit 1; fi
echo 'PASS: SDK sem sdkmanager, retry HTTP 429, interrupção de falha permanente e manifesto offline.'
