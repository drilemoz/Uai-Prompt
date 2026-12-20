#!/usr/bin/env bash
set -euo pipefail
version=$(sed -n "s/^[[:space:]]*versionName '\([^']*\)'.*/\1/p" app/build.gradle)
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+(-[A-Za-z0-9.]+)?$ ]]
tag="v$version"
if [[ ${GITHUB_REF:-} == refs/tags/* && "$GITHUB_REF" != "refs/tags/$tag" ]]; then
  echo "Tag divergente da versão do aplicativo: $GITHUB_REF / $tag" >&2; exit 1
fi
(cd dist && sha256sum -c UaiPromptIA.apk.sha256)
# Uma versão publicada é imutável por convenção; não substituir APK de outro commit.
if gh release view "$tag" --json tagName >/dev/null 2>&1; then
  echo "Release $tag já existe; mantida sem sobrescrever. Incremente versionName para publicar outra versão."
  exit 0
fi
args=()
if [[ "$version" == *-* ]]; then args+=(--prerelease); fi
gh release create "$tag" dist/UaiPromptIA.apk dist/UaiPromptIA.apk.sha256 \
  --target "$GITHUB_SHA" --title "Uai Prompt IA $version" \
  --notes 'APK experimental assinado com chave permanente de release. IA local, sem permissão INTERNET. Confira o SHA-256 antes de instalar.' "${args[@]}"
