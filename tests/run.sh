#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
BUILD=$(mktemp -d)
trap 'rm -rf "$BUILD"' EXIT
javac -encoding UTF-8 -d "$BUILD" app/src/main/java/br/com/uaiprompt/ia/core/*.java tests/CoreTest.java
java -cp "$BUILD" CoreTest
