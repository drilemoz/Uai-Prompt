#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
BUILD=$(mktemp -d)
trap 'rm -rf "$BUILD"' EXIT
if command -v javac >/dev/null 2>&1; then
  compiler=(javac --release 17)
else
  compiler=(java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17)
fi
"${compiler[@]}" -encoding UTF-8 -d "$BUILD" app/src/main/java/br/com/uaiprompt/ia/core/*.java tests/*Test.java
java -cp "$BUILD" CoreTest
java -cp "$BUILD" SubtitleTest
java -cp "$BUILD" PromptV2Test
java -cp "$BUILD" TakePlannerTest
java -cp "$BUILD" SpeakerReviewTest
java -cp "$BUILD" VideoProfileTest
java -cp "$BUILD" StudioLayoutTest
