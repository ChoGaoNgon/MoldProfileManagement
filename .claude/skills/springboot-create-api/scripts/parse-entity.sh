#!/usr/bin/env bash
# parse-entity.sh — pre-flight check + extract entity fields for LLM substitution.
# Run from project root.
#
# Output stdout (text format, LLM parses):
#   groupId=<id>
#   groupPath=<path>
#   entityFile=<relpath>
#   field:<name>:<javaType>
#   ...

set -euo pipefail

ENTITY=""
usage() { echo "Usage: $0 --entity <PascalCaseEntity>" >&2; exit 2; }

while [[ $# -gt 0 ]]; do
  case "$1" in
    --entity) ENTITY="$2"; shift 2;;
    -h|--help) usage;;
    *) echo "Unknown: $1" >&2; usage;;
  esac
done
[[ -z "$ENTITY" ]] && usage
[[ -f pom.xml ]] || { echo "Not at project root: no ./pom.xml" >&2; exit 1; }

# Required module markers.
for m in framework entity dto persistence business application/api; do
  [[ -d "$m" ]] || { echo "Missing module: $m (this doesn't look like a springboot-multi-module project)" >&2; exit 1; }
done

# Extract groupId from project pom (first <groupId> outside <parent> block).
# Strip the <parent>...</parent> block first, then grep the first <groupId>.
GROUP_ID="$(awk '
  /<parent>/ { in_parent=1; next }
  /<\/parent>/ { in_parent=0; next }
  !in_parent { print }
' pom.xml | grep -m1 -E '<groupId>[^<]+</groupId>' | sed -E 's|.*<groupId>([^<]+)</groupId>.*|\1|')"
[[ -n "$GROUP_ID" ]] || { echo "Could not extract <groupId> from pom.xml" >&2; exit 1; }

GROUP_PATH="$(echo "$GROUP_ID" | tr . /)"

# Locate entity file.
CANDIDATES=(
  "entity/src/main/java/${GROUP_PATH}/entity/generator/${ENTITY}.java"
  "entity/src/main/java/${GROUP_PATH}/entity/${ENTITY}.java"
)
ENTITY_FILE=""
for c in "${CANDIDATES[@]}"; do
  if [[ -f "$c" ]]; then ENTITY_FILE="$c"; break; fi
done

if [[ -z "$ENTITY_FILE" ]]; then
  {
    echo "Entity '$ENTITY' not found. Looked in:"
    for c in "${CANDIDATES[@]}"; do echo "  - $c"; done
    echo "Hint: run \`cd mybatis-generator && mvn mybatis-generator:generate\` first (needs live DB)."
  } >&2
  exit 1
fi

echo "groupId=${GROUP_ID}"
echo "groupPath=${GROUP_PATH}"
echo "entityFile=${ENTITY_FILE}"

# Extract `private <Type> <name>;` lines (skip serialVersionUID, static, Column enum members).
# Skip enums and inner classes. Keep instance fields only.
awk '
  /^[[:space:]]*public[[:space:]]+enum[[:space:]]+Column/ { in_column=1 }
  in_column && /^[[:space:]]*}/ { in_column=0; next }
  in_column { next }
  /^[[:space:]]*private[[:space:]]+static/ { next }
  /^[[:space:]]*private[[:space:]]+[A-Za-z<>.,_ ]+[[:space:]]+[a-zA-Z_][a-zA-Z0-9_]*[[:space:]]*;/ {
    line=$0
    # Strip leading spaces + "private" + "final" keyword if present.
    sub(/^[[:space:]]*private[[:space:]]+/, "", line)
    sub(/^final[[:space:]]+/, "", line)
    # The remaining: "<Type> <name>;" — extract last bareword before ;.
    # Use match to grab name.
    n_idx = match(line, /[a-zA-Z_][a-zA-Z0-9_]*[[:space:]]*;[[:space:]]*$/)
    if (n_idx == 0) next
    name = substr(line, n_idx)
    sub(/[[:space:]]*;[[:space:]]*$/, "", name)
    type = substr(line, 1, n_idx - 1)
    sub(/[[:space:]]+$/, "", type)
    print "field:" name ":" type
  }
' "$ENTITY_FILE"
