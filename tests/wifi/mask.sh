#!/bin/bash
# The system log's masking on 1,000,000 made-up lines (MaskT.java), in four parts at once. Ends with 1 when something came through.  usage: bash tests/wifi/mask.sh [lines] [first seed]
set -o pipefail; T=$(cd "$(dirname "$0")" && pwd); O=$(mktemp -d); trap 'rm -rf "$O"' EXIT; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
javac -encoding UTF-8 --release 8 -nowarn -Xlint:-options -d "$O" "$T/../../dev/wifi/KorMask.java" "$T/MaskT.java" || exit 1
n=$((${1:-1000000} / 4)); s=${2:-1}; export O n
seq $s $((s + 3)) | xargs -P4 -I{} java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$O" MaskT $n {}
