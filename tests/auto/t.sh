#!/bin/bash
# 1.0.1 (approval 279): "폰 프로젝션 자동 전환", host test: the decisions (AutoT), the program in a made-up car (car/), svc/auto.sh. Needs a JDK, mksh. bash tests/auto/t.sh
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; HERE=$(cd "$(dirname "$0")" && pwd); R=$HERE/../../dev; W=$(mktemp -d); B=$W/bin; mkdir -p $B $W/c $W/n $W/car
all() { for c in /proc/[0-9]*/cmdline; do grep -q "$1" $c 2>/dev/null && { p=${c#/proc/}; echo ${p%/cmdline}; }; done; }
trap 'for p in $(all "$W/"); do [ $p = $$ ] || kill $p 2>/dev/null; done; rm -rf "$W"' EXIT
ok=0; bad=0; ck() { if eval "$2"; then ok=$((ok+1)); echo "ok   $1"; else bad=$((bad+1)); echo "FAIL $1"; fi; }
javac -encoding UTF-8 -nowarn -d $W/n $R/wifi/KorAuto.java $HERE/AutoT.java || exit 1
javac -encoding UTF-8 -nowarn -d $W/c $R/wifi/KorAuto.java $(find $HERE/car -name '*.java') || exit 1
java -cp $W/n AutoT || bad=1
java -cp $W/n KorAuto x > $W/o; r=$?; ck "without the car's classes: ends with 3, said why" '[ $r = 3 ] && grep -q "not in this car" $W/o'
ln -s "$(command -v mksh)" $B/sh
printf '#!/bin/sh\necho "$* cp=$CLASSPATH" >> %s/am\nsleep 0.5\necho com.google.android.projection.sink/x.Main > %s/new; mv %s/new %s/car/front\n' $W $W $W $W > $B/am
printf '#!/bin/sh\nshift\nexec java -Dk7.car=%s/car -cp %s/${CAR:-c} "$@" >> %s/log\n' $W $W $W > $B/app_process
printf '#!/bin/sh\necho "$*" >> %s/service\n' $W > $B/nemesis; chmod +x $B/*
export PATH=$B:$PATH K7_JAR=$W/x.jar K7_SET=$W/settings K7_ASTEP=1
sed "s#^export PATH=.*#export PATH=$B:/usr/bin:/bin:$(dirname $(readlink -f $(command -v java)))#; s#^export LD_LIB.*##" $R/package/svc/auto.sh > $W/auto.sh; S=$W/auto.sh
put() { echo $2 > $W/new; mv $W/new $W/car/$1; } # never half written
fresh() { rm -f $W/am $W/log $W/service $W/car/*; : > $W/log; }; runs() { [ -n "$(all K7TBTAUTO)" ]; }; words() { cat $W/am 2>/dev/null | wc -l; }
fresh; echo tbt=1 > $W/settings; timeout 5 $B/sh $S; ck "without a line in the settings: ends, the service is stopped until the next start" '[ $? = 0 ] && grep -qx "service stop korea.tbt/auto" $W/service && [ ! -s $W/log ]'
for v in tbt_auto=0 tbt_auto=x; do fresh; echo $v > $W/settings; timeout 5 $B/sh $S; ck "$v: the same" 'grep -q "service stop" $W/service && ! runs'; done
fresh; printf 'tbt_auto=1\r\n' > $W/settings; $B/sh $S & sleep 2; ck "on: it runs and says it is ready, nothing sent" 'runs && grep -qx "EPP-AUTO ready" $W/log && [ $(words) = 0 ]'
put gpm 6; sleep 5; ck "Android Auto connects at home: the word of its own button, once, without our class path" '[ "$(cat $W/am)" = "broadcast -a com.hkmc.intent.action.GPM_CUSTOM_SHORTCUT -f 0x10000000 cp=" ] && grep -q "android auto: opened" $W/log'
put front com.mnsoft.navi/x; sleep 3; ck "back to the navigation: not again" '[ $(words) = 1 ]'
put gpm gone; sleep 2; ck "its program is gone: goes on" 'runs && grep -q "android auto: link gone" $W/log'
for x in 4 2 3; do put dipo $x; sleep 1; done; put rear 1; put dipo 4; sleep 4; ck "CarPlay with the camera on: waits, said so" '[ $(words) = 1 ] && grep -q "carplay: waits: camera" $W/log'
put rear 0; put call 1; sleep 2; put call 0; put agree 0; sleep 2; put agree 1; put screen 0; sleep 2
ck "then a call, the start confirmation, a dark screen: waits" '[ $(words) = 1 ] && [ "$(grep -o "waits: .*" $W/log | tr "\n" ";")" = "waits: camera;waits: call;waits: start confirmation;waits: screen off;" ]'
put screen 1; sleep 4; ck "over: opened" '[ $(words) = 2 ] && tail -1 $W/am | grep -q DIPO_CUSTOM_SHORTCUT && grep -q "carplay: opened" $W/log'
echo tbt_auto=0 > $W/settings; sleep 2.5; ck "turned off elsewhere: ends within a round" '! runs && grep -q "service stop" $W/service'
fresh; echo tbt_auto=1 > $W/settings; CAR=n timeout 20 $B/sh $S; ck "not in this car: gives up at once" '[ $(grep -c "not in this car" $W/log) = 1 ] && grep -q "service stop" $W/service'
fresh; mv $B/app_process $B/a; printf '#!/bin/sh\necho x >> %s/log\nexit 1\n' $W > $B/app_process; chmod +x $B/app_process; timeout 20 $B/sh $S; ck "it cannot be started: three times, then no more" '[ $(grep -c x $W/log) = 3 ] && grep -q "service stop" $W/service'; mv $B/a $B/app_process
fresh; $B/sh $S on; ck "on: starts the service" '[ $? = 0 ] && grep -qx "service start korea.tbt/auto" $W/service'
fresh; $B/sh $S & P=$!; sleep 2; kill $P; ck "the service manager ends the shell alone" 'runs'; $B/sh $S off; sleep .5; ck "off: ends the rest" '! runs && grep -qx "service stop korea.tbt/auto" $W/service'
fresh; $B/sh $S & P=$!; sleep 2; kill $P; $B/sh $S stop; sleep .5; ck "stop (an update, a removal): the same" '! runs'
# 1.0.99 (approval 294): one grep finds what is to be ended, not one for each process; a grep without -l: one by one, as until 1.0.3
G=$(command -v grep); printf '#!/bin/sh\necho x >> %s/greps\ncase " $* " in *" -l "*) [ -e %s/nol ] && exit 2 ;; esac\nexec %s "$@"\n' $W $W $G > $B/grep; chmod +x $B/grep
fresh; $B/sh $S & P=$!; sleep 2; kill $P; $B/sh -c 'sleep 30' K7TBTREC & O=$!; : > $W/greps; $B/sh $S stop; n=$(wc -l < $W/greps); sleep .5
ck "stop with one grep for all (and one that asks whether grep can): ended, another program's mark is left alone" '[ "$n" = 2 ] && ! runs && kill -0 $O'
fresh; $B/sh $S & P=$!; sleep 2; kill $P; touch $W/nol; : > $W/greps; $B/sh $S stop; n=$(wc -l < $W/greps); sleep .5; rm -f $W/nol
ck "a grep without -l: one by one as before, ended all the same" '[ "$n" -gt 2 ] && ! runs && kill -0 $O'; kill $O 2>/dev/null
fresh; echo tbt_auto=0 > $W/settings; : > $W/greps; timeout 5 $B/sh $S; ck "off at the start of the car: swept once, not twice" '[ $(wc -l < $W/greps) = 2 ] && grep -q "service stop" $W/service'
rm -f $B/grep
echo "$ok ok, $bad failed (with AutoT's lines above)"; [ $bad = 0 ]
