#!/bin/bash
# epp/MapRead's own thread with a made-up engine, after dev/build.sh: bash tests/work/t.sh <out dir>. About 30 s, real time; ends with 1 when something is wrong.
# The program's sources as they are, but for the loading of the native helper; the engine is the simulated drives' (tests/sim/src/MapLib.java)
R=$(cd "$(dirname "$0")/../.." && pwd); W=$R/dev; S=$R/tests/sim; mkdir -p "$1" && O=$(cd "$1" && pwd) || exit 1; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
rm -rf "$O/o" "$O/src" "$O/dir"; mkdir -p "$O/o" "$O/src" "$O/dir"
cp $R/tests/work/WorkT.java $S/src/Sim.java $W/kor/src/epp/Kor*.java $(ls $W/map/src/epp/*.java | grep -v "/MapLib.java\|LoadedEngine") $W/stk/src/epp/Stock.java $S/src/LoadedEngineRanges.java "$O/src/"
sed -i 's/System\.load(/MapLib.load(/; s#"/data/nemesis/epp/settings"#(System.getProperty("eppdir") + "/settings")#' "$O/src/MapRead.java"; grep -q 'MapLib\.load(' "$O/src/MapRead.java" || { echo "WRONG no System.load in MapRead"; exit 1; }
# the V040's check (357): its engine is the made-up one here
sed -i 's/System\.load(/MapLib.load(/;s/static final String ENGINE = /static String ENGINE = /' "$O/src/EngineCheck.java"
# the engine notes each read with its time
sed 's/static long\[\] query(long\[\] r){/static int loads;static boolean refuse;static void load(String p){if(refuse)throw new UnsatisfiedLinkError("no");loads++;WorkT.E.add(new Object[]{"load",WorkT.now()});}\n &WorkT.E.add(new Object[]{"query",WorkT.now()});/; s/static long\[\] where(){/&WorkT.E.add(new Object[]{"where",WorkT.now()});/; s/static long\[\] kind(long p,long l){/&WorkT.E.add(new Object[]{"kind",WorkT.now()});/' $S/src/MapLib.java > "$O/src/MapLib.java"
sed 's/static long\[\] read(String p){/static boolean odd;static long[] read(String p)throws java.io.IOException{if(odd)throw new java.io.IOException("invalid engine mapping");/' $S/src/LoadedEngineRanges.java > "$O/src/LoadedEngineRanges.java"
javac -encoding UTF-8 --release 8 -nowarn -Xlint:-options -d "$O/o" "$O"/src/*.java $S/SimClock.java $(find $S/st -name "*.java") \
    $(cd $W/kor/stub && find . -name "*.java" | while read f; do [ -e $S/st/$f ] || echo $W/kor/stub/$f; done) $W/stk/stub/com/mnsoft/navi/NativeCall.java || exit 1
# 1.3.0 beta (approval 390): the package has no map of the forks, its code is still there and tried with 1.2.2's: OSM=<osm.map>, or from the repository
[ -n "$OSM" ] || { OSM=$O/osm.map; git -C "$R" show 1a35114:dev/package/files/osm.map > "$OSM" || { echo "WRONG no osm.map: OSM=<the file of 1.2.2>"; exit 1; }; }
A="on off other ready fail-gone fail-state fail-write fail-load fail-maps check check-alone check-stop check-none check-again osm-0 osm-1 osm-2"
for x in $A; do ( cd "$O"; java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Deppdir="$O/dir/$x" -Dosm="$OSM" -cp o epp.WorkT $x > $x.out 2>&1; echo $? > $x.rc ) & done; wait
for x in $A; do cat "$O/$x.out"; done; [ "$(for x in $A; do cat "$O/$x.rc"; done | tr -d '\n')" = 00000000000000000 ] && ! grep -q "^ *WRONG" "$O"/*.out
