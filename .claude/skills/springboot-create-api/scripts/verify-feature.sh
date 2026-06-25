#!/usr/bin/env bash
# verify-feature.sh — compile only application/api after scaffold.
set -euo pipefail

[[ -f pom.xml ]] || { echo "Not at project root" >&2; exit 1; }

JAVA21_PATH="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
if [[ -d "$JAVA21_PATH" ]]; then
  export JAVA_HOME="$JAVA21_PATH"
elif [[ -z "${JAVA_HOME:-}" ]]; then
  echo "JDK 21 keg path missing and JAVA_HOME unset" >&2; exit 1
fi

echo "[verify] mvn -q -pl application/api -am compile"
mvn -q -pl application/api -am compile
echo "✅ compile pass"
