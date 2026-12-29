#!/bin/bash
# The simulated drives, after dev/build.sh: bash tests/sim/run.sh <out dir>; ONLY="MapT Drive-p40 ..." for some; LATE=400 for the
# map's answers that much later (approval 215; its WRONGs are what a late answer does: compare them with the last version's). Ends with 1 when one has a
# WRONG or a PROBLEM, and with a line that names them. Sim and Sim-old print what is shown and check nothing: compare them with the last version's.
# The drives run on a clock of their own (SimClock.java): copies of the program's sources and of the drives with System.nanoTime() and
# Thread.sleep() replaced. st/ holds only the stand-ins that differ from the build's (dev/kor/stub: Handler, Log, Process) or that it lacks (Base64)
R=$(cd "$(dirname "$0")/../.." && pwd); W=$R/dev; S=$R/tests/sim; mkdir -p "$1" && O=$(cd "$1" && pwd) || exit 1; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
rm -rf "$O/o" "$O/src" "$O/dir"; mkdir -p "$O/o" "$O/src" "$O/dir"
for f in $S/src/*.java $W/kor/src/epp/Kor*.java $W/aa/epp/{KorNavi,KorRules,MapAsk,KorRaw}.java $(ls $W/map/src/epp/*.java | grep -v "/MapLib.java\|LoadedEngine") $W/stk/src/epp/Stock.java; do
    sed 's/System\.nanoTime()/SimClock.nano()/g; s/Thread\.sleep(/SimClock.sleep(/g; s#"/data/nemesis/epp/settings"#(System.getProperty("eppdir") + "/settings")#' "$f" > "$O/src/$(basename "$f")"; done
javac -encoding UTF-8 --release 8 -nowarn -Xlint:-options -d "$O/o" "$O"/src/*.java $S/SimClock.java \
    $(find $S/st -name "*.java") $(cd $W/kor/stub && find . -name "*.java" | while read f; do [ -e $S/st/$f ] || echo $W/kor/stub/$f; done) \
    $W/stk/stub/com/mnsoft/navi/NativeCall.java || exit 1
cd "$O"; export O GOLD=$S/gold.txt DELTA=$W/pkg/files/porter/delta
# name: class, java options, arguments
one() { n=$1; c=${n%%-*}; x=${LATE:+-Dlate=$LATE}; a=
    case $n in Sim-old) a=old ;; Drive*) x="$x -Dms=490" ;; esac
    case $n in Drive-nomap) a="nomap" ;; Drive-m40) a="map -40" ;; Drive-p40) a="map 40" ;; esac
    [ $n = Gold ] && x="-Dgold=$GOLD"
    [ $n = Odd ] && a="$DELTA/HKMC_DiPO.delta $DELTA/HKMC_Navi_ExSL.delta"
    timeout 600 java $x -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Deppdir="$O/dir/$n" -cp o epp.$c $a > "$n.out" 2>&1; r=$?
    if [ $r != 0 ] || grep -q "^ *WRONG\|PROBLEMS* [1-9]\|^ *PROBLEM " "$n.out"; then echo "FAIL $n (rc $r): $(tail -n 1 "$n.out")"; else echo "ok   $n: $(tail -n 1 "$n.out")"; fi; }
export -f one
L=${ONLY:-$(grep -l "void main(" $S/src/*.java | xargs -n1 basename | sed 's/\.java$//') Sim-old Drive-nomap Drive-m40 Drive-p40}
printf '%s\n' $L | sort | xargs -P "$(nproc)" -I{} bash -c 'one {}' | sort -k2 | tee sum.txt
n=$(grep -c "^FAIL" sum.txt); echo "SIMS $(wc -l < sum.txt), failed $n"; [ "$n" = 0 ]
