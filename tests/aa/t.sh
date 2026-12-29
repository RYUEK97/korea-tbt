#!/bin/bash
# The Android Auto side (dev/aa) without a car: made-up turns, lanes and map answers. After dev/build.sh.  usage: bash tests/aa/t.sh [work dir]
set -eo pipefail; T=$(cd "$(dirname "$0")" && pwd); D=$T/../../dev; O=${1:-$(mktemp -d)}; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
rm -rf "$O"; mkdir -p "$O"
javac -encoding UTF-8 --release 8 -nowarn -Xlint:-options -d "$O" -cp "$D/aa/cls" "$T"/epp/*.java "$T/../sim/src/Odd.java"
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$O:$D/aa/cls" epp.KorTest | grep -v '^ *EPP-'
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$O:$D/aa/cls" epp.GoldAa "$O" "$T/gold.txt" # 0.3.0 (approval 208)
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$O:$D/aa/cls" epp.Odd "$D/pkg/files/porter/delta/HKMC_GPM.delta" # approval 258
