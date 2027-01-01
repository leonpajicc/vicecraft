#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
INPUT="${1:-$ROOT/artifacts/vice-beta-0.7.2-auth-callback-fix.jar}"
OUTPUT="${2:-$ROOT/recovery/bytecode-inspection.txt}"

if [[ ! -f "$INPUT" ]]; then
  echo "Baseline JAR not found: $INPUT" >&2
  exit 2
fi
command -v jar >/dev/null 2>&1 || { echo "JDK tools are required." >&2; exit 1; }
command -v javap >/dev/null 2>&1 || { echo "javap is required." >&2; exit 1; }

mkdir -p "$(dirname "$OUTPUT")"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
jar tf "$INPUT" | awk '/\.class$/ && $0 !~ /module-info\.class$/ { sub(/\.class$/, ""); gsub(/\//, "."); print }' > "$TMP/classes.txt"
{
  echo "VICECRAFT 0.7.2-BETA BYTECODE INSPECTION"
  echo "Input: $INPUT"
  echo
  while IFS= read -r class_name; do
    echo "================================================================================"
    echo "CLASS: $class_name"
    echo "================================================================================"
    javap -classpath "$INPUT" -p -c -l "$class_name" 2>&1 || true
    echo
  done < "$TMP/classes.txt"
} > "$OUTPUT"
echo "Wrote $OUTPUT"
