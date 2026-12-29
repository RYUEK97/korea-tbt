#!/bin/bash
# Builds the package folder pkg/ next to this script. Needs
#  - a JDK (11 or newer), dalvik-exchange (dx), baksmali 2.5.2's jars in $CP (class path), python3 with ziglang 0.17.1 (the map helper's compiler)
#  - $XWTK: xwtk/projection.turn-by-turn at 3ac605be282e84f62e78479180fdc38b03783630
#  - $HMGAPI: StopDragon/HMG-API, branch korea-build, at 85263cc4db685c7142b178c8a94ae8a4f9abdee1
# No file of the car is needed: the patches name the stock code's places by numbers and hashes.
set -e
D=$(cd "$(dirname "$0")" && pwd)
export XWTK=${XWTK:-$D/up/projection.turn-by-turn} HMGAPI=${HMGAPI:-$D/up/HMG-API}; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
J=/usr/share/java
export CP=${CP:-$J/antlr3-runtime.jar:$J/baksmali.jar:$J/dexlib2.jar:$J/guava.jar:$J/jcommander.jar:$J/smali-util.jar:$J/smali.jar}
for d in "$XWTK/files/porter" "$HMGAPI/mods"; do [ -d "$d" ] || { echo "build.sh: $d is missing" >&2; exit 1; }; done
# step LOG CMD...: runs CMD, its output in $LOGS/LOG; on failure prints that output and stops
LOGS=$(mktemp -d); trap 'rm -rf "$LOGS"' EXIT
step() { local f=$LOGS/$1; shift; if ! "$@" >"$f" 2>&1; then echo "build.sh: failed: $*" >&2; head -60 "$f" >&2; exit 1; fi; }
# same LOG FILE: the pictures, directions and bars just printed must be the ones written down in FILE (approval 176); a wanted change changes FILE too
same() { diff "$D/$2" "$LOGS/$1" >&2 || { echo "build.sh: $1: not as in dev/$2" >&2; exit 1; }; }
java_() { step "$1-javac" javac -encoding UTF-8 --release 8 -nowarn -Xlint:-options -d cls "${@:2}"; }
dex() { step "$1-dx" dalvik-exchange --dex --output=k.dex dexin; [ -s k.dex ] || { echo "build.sh: $1: no k.dex" >&2; exit 1; }
    step "$1-smali" java -cp "$CP" org.jf.baksmali.Main d -a 17 k.dex -o smali; }
fresh() { rm -rf cls dexin smali k.dex; mkdir -p cls dexin/epp; }

# CarPlay (DiPO): epp/Kor*
cd "$D/kor"; fresh; python3 gen.py
# cut TEXT: takes TEXT out of the lines gen.py took over (constants of the original that nothing here uses); not there: the source has changed
cut() { grep -qF -- "$1" src/epp/KorTbt.java || { echo "build.sh: not in KorTbt.java: $1" >&2; exit 1; }; sed -i "s/$1/$2/" src/epp/KorTbt.java; }
cut ', NEAR_OVERPASS_L = 44, NEAR_UNDERPASS = 46;' ';'; cut ', D_MIN = 30;' ';'; cut 'ARRIVED = 3, NO_ICON = 8, STRAIGHT = 65;' 'ARRIVED = 3, STRAIGHT = 65;'
java_ kor src/epp/*.java T.java $(find stub -name "*.java")
step kor-T java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp cls epp.T; same kor-T kor/T.txt; tail -1 "$LOGS/kor-T"
cp cls/epp/Kor*.class dexin/epp/; dex kor

# the car's own navigation: epp/Stock, epp/MapRead and what they use, with the map helper inside
step map-native sh "$D/map/native/build.sh"; (cd "$D/map"; python3 blob.py)
cd "$D/stk"; fresh
java_ stk src/epp/Stock.java ../map/src/epp/*.java ../kor/src/epp/KorErr.java S.java $(find stub -name "*.java")
step stk-S java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp cls S; same stk-S stk/S.txt; tail -1 "$LOGS/stk-S"
cp cls/epp/*.class dexin/epp/; dex stk

# Android Auto (GPM): epp/KorAa, epp/KorTurn and what they use; the fork's picture, the lane, the settings, an error's place and whether a keep is on a motorway are CarPlay's files
cd "$D/aa"; fresh
java_ aa epp/*.java gate/Gate.java nav/Nav.java ar/ArHud.java ../kor/src/epp/Kor{Err,Fork,Lane,Say,Set,Struct,Way}.java $(find stub -name "*.java")
cp cls/epp/*.class dexin/epp/; dex aa

# the page for the phone, and the system log's masking
cd "$D/wifi"; rm -rf cls k.dex; mkdir cls
java_ wifi *.java; step wifi-dx dalvik-exchange --dex --output=k.dex cls; [ -s k.dex ] || { echo "build.sh: no wifi k.dex" >&2; exit 1; }

cd "$D"; rm -rf pkg; mkdir pkg; cd pkg; python3 ../make.py
python3 ../access.py files/porter/delta/*.delta
