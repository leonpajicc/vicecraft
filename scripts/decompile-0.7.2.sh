#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
INPUT="${1:-$ROOT/artifacts/vice-beta-0.7.2-auth-callback-fix.jar}"
OUTPUT="${2:-$ROOT/recovery/decompiled}"
VINEFLOWER_VERSION="1.12.0"
CACHE_DIR="${XDG_CACHE_HOME:-$HOME/.cache}/vicecraft"
VINEFLOWER_JAR="$CACHE_DIR/vineflower-$VINEFLOWER_VERSION.jar"
VINEFLOWER_URL="https://repo.maven.apache.org/maven2/org/vineflower/vineflower/$VINEFLOWER_VERSION/vineflower-$VINEFLOWER_VERSION.jar"

if ! command -v java >/dev/null 2>&1; then
  echo "Java is required. Install JDK 21 or newer." >&2
  exit 1
fi
if [[ ! -f "$INPUT" ]]; then
  echo "Baseline JAR not found: $INPUT" >&2
  echo "Place it at artifacts/vice-beta-0.7.2-auth-callback-fix.jar or pass its path." >&2
  exit 2
fi
mkdir -p "$CACHE_DIR" "$OUTPUT"

if [[ ! -f "$VINEFLOWER_JAR" ]]; then
  if ! command -v curl >/dev/null 2>&1; then
    echo "curl is required to download Vineflower." >&2
    exit 1
  fi
  echo "Downloading Vineflower $VINEFLOWER_VERSION..."
  curl -fL --retry 3 "$VINEFLOWER_URL" -o "$VINEFLOWER_JAR"
fi

echo "Decompiling $INPUT to $OUTPUT"
java -jar "$VINEFLOWER_JAR" --folder "$INPUT" "$OUTPUT"
echo "Decompilation pass complete. Review and remap the output before treating it as buildable source."
