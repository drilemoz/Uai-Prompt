#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
mkdir -p "$T/app/build/outputs/apk/debug" "$T/bin" "$T/ci"
cp app/build.gradle "$T/app/"
cp ci/{prepare-apk,publish-release}.sh "$T/ci/"
printf 'mock apk' > "$T/app/build/outputs/apk/debug/app-debug.apk"
cat > "$T/bin/gh" <<'MOCK'
#!/usr/bin/env bash
set -eu
printf '%s\n' "$*" >> gh.calls
if [[ "$2" == view ]]; then [[ "$MODE" == existing ]]; else [[ "$2" == create ]]; fi
MOCK
chmod +x "$T/bin/gh"
(
 cd "$T"; export PATH="$T/bin:$PATH" GITHUB_SHA=abc123 GITHUB_REF=refs/heads/main
 bash ci/prepare-apk.sh
 (cd dist && sha256sum -c UaiPromptIA.apk.sha256)
 MODE=new bash ci/publish-release.sh
 grep -F 'release create v0.1.0-alpha.13 dist/UaiPromptIA.apk dist/UaiPromptIA.apk.sha256 --target abc123' gh.calls
 : > gh.calls
 MODE=existing bash ci/publish-release.sh
 [[ $(wc -l < gh.calls) == 1 ]]
 : > gh.calls
 if MODE=new GITHUB_REF=refs/tags/v0.1.0-alpha.3 bash ci/publish-release.sh; then exit 1; fi
 [[ ! -s gh.calls ]]
 printf 'bad' >> dist/UaiPromptIA.apk
 if MODE=new bash ci/publish-release.sh; then exit 1; fi
 [[ ! -s gh.calls ]]
)
echo 'PASS: preparação APK individual, SHA-256, publicação simulada, proteção contra sobrescrita, tag divergente e APK corrompido.'
