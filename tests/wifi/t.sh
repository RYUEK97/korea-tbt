#!/bin/bash
# 1.7.2 (approval 66) record fetch, host test: dev/package/svc/logs.sh and dev/wifi/K7Logs.java with stand-ins for iptables, getprop, log, ip and
# app_process (java). bash tests/wifi/t.sh. Needs mksh, java, python3, curl, unzip.
# FAKE = xwtk/wireless.projection native/tests/fake_iptables.py
FAKE=${FAKE:?the path of fake_iptables.py}
PORT=${PORT:-8099} # another one when something here has it already (approval 178)
S=$(cd "$(dirname "$0")/../../dev/package/svc" && pwd); HERE=$(cd "$(dirname "$0")" && pwd); W=$(mktemp -d); mkdir -p $W/bin $W/c $W/ipt $W/car $W/svc $W/files
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
trap 'pkill -f "$W/svc/syslog.sh"; for c in $(pgrep -f K7TBTSYS); do kill $c; done; pkill -f "$W/c K7Logs" 2>/dev/null; pkill -f "$W/svc/logs.sh" 2>/dev/null; rm -rf "$W"' EXIT
javac -encoding UTF-8 --release 8 -nowarn -Xlint:-options -d $W/c $S/../../wifi/*.java $HERE/NearT.java || exit 1
b() { cat > $W/bin/$1; chmod +x $W/bin/$1; }
ln -s "$(command -v mksh)" $W/bin/sh # the car's sh is mksh
printf '#!/bin/sh\nexec python3 -I %s 4 "$@"\n' "$FAKE" | b iptables
printf '#!/bin/sh\n[ "$1" = sys.boot_completed ] && echo 1\nexit 0\n' | b getprop
printf '#!/bin/sh\nshift 4\necho "$*" >> %s/notes\n' $W | b log
printf '#!/bin/sh\necho "1: lo: <LOOPBACK,UP>"; echo "    inet 127.0.0.1/8 scope host lo"\n' | b ip
# 1.7.3 (approval 80): the Manager's package list, for the version on the page
printf '#!/bin/sh\n[ "$1" = pkg-list ] && { echo "usb-handler|USB Handler|1|service|1.17.4|x|"; echo "projection.turn-by-turn|of the store|0|service|9.9|x|"; echo "korea.tbt|Korea TBT|0|application,service|1.7.3|CarPlay directions.|/data/x/icon.png"; }\nexit 0\n' | b nemesis
# without exec: the car's app_process can be a wrapper script too
printf '#!/bin/sh\necho x >> %s/starts\nshift\njava $K7_JOPTS -cp %s/c "$@"\n' $W $W | b app_process
sed "s#^export PATH=.*#export PATH=$W/bin:/usr/bin:/bin#; s#^export LD_LIB.*##; s#^PORT=8099#PORT=$PORT#" $S/logs.sh > $W/svc/logs.sh
export K7_ALL=$W/all K7_OWN=$W/own FAKE_IPT=$W/ipt K7_D=$W/car K7_LT=$W/run K7_DEV=lo K7_LSTEP=1 K7_LWAIT=1 K7_JAR=$W/none.jar
ok=0; bad=0; ck() { if eval "$2"; then ok=$((ok+1)); echo "ok   $1"; else bad=$((bad+1)); echo "FAIL $1"; fi; }
L() { mksh $W/svc/logs.sh "$@"; }
up() { for i in $(seq 60); do curl -s --noproxy '*' -o /dev/null http://127.0.0.1:$PORT/up && return; sleep .25; done; return 1; }
gone() { for i in $(seq 80); do [ -d $W/run ] || return 0; sleep .25; done; return 1; }
fw() { $W/bin/iptables -S INPUT; }
C="curl -s --noproxy 127.0.0.1 http://127.0.0.1:$PORT"
drive() { # name, lines of turns.txt, minutes ago
  mkdir -p $W/car/$1; echo "K7-TBT record package" > $W/car/$1/log.txt; printf 'version 1.7.2\nturns %s\n' $(($2 / 100)) > $W/car/$1/summary.txt
  python3 -I -c "
import sys,random
r=random.Random(7)
with open(sys.argv[1],'w') as f:
    for i in range(int(sys.argv[2])): f.write('01-22 10:25:%02d.%03d I/EPP-MAP ( 1284): track 37.%06d 127.%06d h %d kmh %d\n'%(i%60,i%1000,r.randrange(10**6),r.randrange(10**6),r.randrange(360),r.randrange(90)))" $W/car/$1/turns.txt $2
  touch -d "-$3 minutes" $W/car/$1/turns.txt; }
$W/bin/iptables -N NEM_WPP; $W/bin/iptables -I INPUT 1 -j NEM_WPP; $W/bin/iptables -A INPUT -j DROP; fw > $W/before

echo "-- 0. the address check"
ck "near(): the hotspot's own network only; names; dates shown" 'java -cp $W/c NearT | grep -q "near ok"'

echo "-- 1. a launch from the Manager: 5 minutes, the address told; the page"
drive 20260120-100000 2000 3000; drive 20260121-173000 5000 1500; drive 20260122-102507 3000 5; echo $W/car/20260122-102507 > $W/car/.current
out=$(L); echo "   $out"
ck "says 5 minutes and the address" 'echo "$out" | grep -q "5분" && echo "$out" | grep -q "http://127.0.0.1:$PORT"'
ck "window file: about 300 s from now" 'd=$(( $(cat $W/run/launch) - $(cut -d. -f1 /proc/uptime) )); [ $d -ge 295 ] && [ $d -le 300 ]'
ck "server up" 'up'
$C/ > $W/page
ck "page: three drives, newest first, the open one marked" '[ $(grep -o "href=./d/[^.]*" $W/page | tr "\n" " " | sed "s#href=./d/##g" | tr -d " ") = 20260122-10250720260121-17300020260120-100000 ] && grep -q "01-22 10:25<span class=t>기록 중" $W/page'
ck "page: all three new, the button for all" 'grep -q "안 받은 기록 모두 받기 (3개" $W/page && [ $(grep -o "새 기록" $W/page | wc -l) = 3 ]'
ck "page: closes in 5 minutes" 'grep -q "약 5분 뒤" $W/page'
sleep 1.5
ck "rule after NEM_WPP, once" '[ "$(fw | sed -n 2p)" = "-A INPUT -j NEM_WPP" ] && fw | sed -n 3p | grep -q "dport $PORT" && [ $(fw | grep -c $PORT) = 1 ]'

echo "-- 2. one drive"
$C/d/20260121-173000.zip -o $W/one.zip; mkdir $W/x1; unzip -q $W/one.zip -d $W/x1
ck "zip: the folder with its three files, the same bytes" 'cmp -s $W/x1/20260121-173000/turns.txt $W/car/20260121-173000/turns.txt && cmp -s $W/x1/20260121-173000/log.txt $W/car/20260121-173000/log.txt && cmp -s $W/x1/20260121-173000/summary.txt $W/car/20260121-173000/summary.txt && [ $(find $W/x1 -type f | wc -l) = 3 ]'
ck "noted as fetched; still in the car" 'grep -q "^20260121-173000 $(stat -c %s $W/car/20260121-173000/turns.txt)$" $W/car/.got && [ -s $W/car/20260121-173000/turns.txt ]'
$C/ > $W/page
ck "page: that one marked, two new" 'grep -q "01-21 17:30<span class=t>받음" $W/page && grep -q "모두 받기 (2개" $W/page'

echo "-- 2b. 1.7.2.1 (approval 73): the drive being written, fetched, stays fetched when it grows a little"
$C/d/20260122-102507.zip -o $W/cur.zip
for i in 1 2 3; do echo "01-22 10:30:0$i.000 I/EPP-LOGS( 1): sent 1 drives 1 bytes in 1 ms" >> $W/car/20260122-102507/turns.txt; done
$C/ > $W/page
ck "page: still marked after three more lines; one new left" 'grep -q "01-22 10:25<span class=t>기록 중</span><span class=t>받음" $W/page && grep -q "모두 받기 (1개" $W/page'
head -c 70000 /dev/zero | tr '\0' 'x' >> $W/car/20260122-102507/turns.txt; echo >> $W/car/20260122-102507/turns.txt
$C/ > $W/page
ck "page: more than 64 KB more: new again" 'grep -q "01-22 10:25<span class=t>기록 중</span><span class=.t f.>새 기록" $W/page && grep -q "모두 받기 (2개" $W/page'

echo "-- 3. all that were not fetched"
ck "one drive alone: no wifi-log.txt (1.7.2.2)" '! unzip -l $W/cur.zip | grep -q wifi-log'
printf '12-22 21:13:12 listening on 192.168.0.1:8099\n12-22 21:20:05 end\n' > $W/car/.wifi-log.txt; cp $W/car/.wifi-log.txt $W/wifilog
$C/new.zip -o $W/new.zip -D $W/hdr; mkdir $W/x2; unzip -q $W/new.zip -d $W/x2
ck "zip: the two others only, and the log of the windows before (1.7.2.2, approval 76)" '[ "$(ls $W/x2 | tr "\n" " ")" = "20260120-100000 20260122-102507 wifi-log.txt " ] && cmp -s $W/x2/20260122-102507/turns.txt $W/car/20260122-102507/turns.txt'
ck "wifi-log.txt whole, still in the car" 'cmp -s $W/x2/wifi-log.txt $W/wifilog && cmp -s $W/car/.wifi-log.txt $W/wifilog'
ck "its name tells how many and the newest" 'grep -q "filename=\"Korea-TBT-new-2-20260122-102507.zip\"" $W/hdr'
$C/ > $W/page
ck "page: nothing left to fetch" 'grep -q "안 받은 기록이 없습니다" $W/page && ! grep -q "새 기록" $W/page'
ck "nothing more: 404" '[ "$($C/new.zip -w "%{http_code}" -o /dev/null)" = 404 ]'
echo "01-22 10:30:00.000 I/EPP-TBT( 1): more" >> $W/car/20260122-102507/turns.txt
ck "the open drive grew by a line: still fetched (1.7.2.1)" '$C/ | grep -q "안 받은 기록이 없습니다"'
head -c 70000 /dev/zero | tr '\0' 'y' >> $W/car/20260122-102507/turns.txt; echo >> $W/car/20260122-102507/turns.txt
ck "the open drive grew by more than 64 KB: new again" '$C/ | grep -q "모두 받기 (1개"'

echo "-- 4. nothing else is given out"
ck "other paths 404" 'for p in /../../etc/passwd /d/../../etc/passwd.zip /d/.got.zip /.got /.wifi-log.txt /wifi-log.txt /d/20260122-102507/turns.txt /data/nemesis/tbt-record /d/nosuch.zip; do [ "$($C$p --path-as-is -w "%{http_code}" -o /dev/null)" = 404 ] || { echo "   $p"; exit 1; }; done'
ck "POST refused" '[ "$($C/ -d x -w "%{http_code}" -o /dev/null)" = 405 ]'
ck "two idle connections do not hold it" 'exec 5<>/dev/tcp/127.0.0.1/$PORT 6<>/dev/tcp/127.0.0.1/$PORT; $C/ -m 3 | grep -q html; r=$?; exec 5>&- 6>&-; [ $r = 0 ]'
$W/bin/iptables -D INPUT -i lo -p tcp --dport $PORT -j ACCEPT; sleep 2.5
ck "a lost rule is put back" '[ $(fw | grep -c $PORT) = 1 ]'

echo "-- 5. stop (uninstall, update): all gone"
L stop
ck "no server, no loop, no folder, the firewall as before" '! pgrep -f "$W/c K7Logs" >/dev/null && ! pgrep -f "$W/svc/logs.sh k7logs-loop" >/dev/null && [ ! -d $W/run ] && fw | cmp -s - $W/before'

echo "-- 6. the guidance ended: open; a new one starts: closed again"
: > $W/notes; : > $W/starts
L open 420 auto; ck "server up" 'up'
ck "page: closes in 7 minutes" '$C/ | grep -q "약 7분 뒤"'
L close; gone
ck "closed within seconds, nothing left" '[ ! -d $W/run ] && ! pgrep -f "$W/c K7Logs" >/dev/null && fw | cmp -s - $W/before'
# 1.1.0 (approval 314): the page's program found by one grep, not by one for each process; a car's grep without -l: one by one as before
G=$(command -v grep); mkdir $W/g; printf '#!/bin/sh\necho x >> %s/greps\n[ -e %s/nol ] && [ "$1" = -l ] && exit 2\nexec %s "$@"\n' $W $W $G > $W/g/grep; chmod +x $W/g/grep
sed -n '/^stop_j() {/,/^}/p' $S/logs.sh > $W/stop_j.sh; echo stop_j >> $W/stop_j.sh
for x in one nol; do rm -f $W/nol; [ $x = nol ] && : > $W/nol; : > $W/greps; python3 -c 'import time; time.sleep(60)' K7Logs & J=$!; python3 -c 'import time; time.sleep(60)' other & O=$!; sleep .3
    P=$(ls -d /proc/[0-9]* | wc -l); PATH=$W/g:$PATH mksh $W/stop_j.sh; sleep .3; N=$(wc -l < $W/greps)
    if [ $x = one ]; then ck "closing starts grep twice, whatever runs ($P processes): the page's program is ended, another one is not" '[ $N = 2 ] && ! kill -0 $J 2>/dev/null && kill -0 $O 2>/dev/null'
    else ck "a grep without -l: as before, one by one" '[ $N -ge 5 ] && ! kill -0 $J 2>/dev/null && kill -0 $O 2>/dev/null'; fi
    kill $O 2>/dev/null; done; rm -f $W/nol
ck "notes for the record: open, listening, close, closed" '[ "$(sort $W/notes | tr "\n" "|")" = "server listening|window close auto|window closed|window open auto 420 s|" ] && [ "$(tail -1 $W/notes)" = "window closed" ]'
ck "its own log kept beside the drives" 'grep -q "listening on 127.0.0.1:$PORT" $W/car/.wifi-log.txt && grep -q "port $PORT closed" $W/car/.wifi-log.txt'
: > $W/starts; K7_LWAIT=3 L open 420 auto; sleep .5; L close; gone
ck "a guidance that only blinked off (0 then 1 at once): the program is not even started" '[ ! -s $W/starts ] && [ ! -d $W/run ]'
L open 420 auto; up; L open 300 launch; L close; sleep 3
ck "a launched window stays when a guidance starts" '$C/ | grep -q "약 5분 뒤"'
L stop

echo "-- 7. the window ends by itself; a zip being sent is finished first (a 17 MB drive, approval 69)"
drive 20260122-120000 200000 1
ck "the big drive is about 17 MB" '[ $(stat -c %s $W/car/20260122-120000/turns.txt) -gt 15000000 ]'
L open 5 auto; up
curl -s --noproxy 127.0.0.1 --limit-rate 200k http://127.0.0.1:$PORT/d/20260122-120000.zip -o $W/big.zip & CP=$!
sleep 8
ck "window over, still sending: no new connections" '! curl -s --noproxy 127.0.0.1 -m 2 -o /dev/null http://127.0.0.1:$PORT/ && kill -0 $CP 2>/dev/null && [ "$(cat $W/run/state)" = finishing ]'
wait $CP; mkdir $W/x3; unzip -q $W/big.zip -d $W/x3
ck "the 17 MB drive whole" 'cmp -s $W/x3/20260122-120000/turns.txt $W/car/20260122-120000/turns.txt'
echo "   zip $(stat -c %s $W/big.zip) bytes of $(stat -c %s $W/car/20260122-120000/turns.txt)"
gone
ck "then it ends: nothing left" '[ ! -d $W/run ] && ! pgrep -f "$W/c K7Logs" >/dev/null && fw | cmp -s - $W/before'

echo "-- 8. the car as a client of another Wi-Fi network: closed"
printf 'Iface\tDestination\tGateway\tFlags\nlo\t00000000\t0100A8C0\t0003\n' > $W/route
K7_JOPTS="-Dk7.route=$W/route" L open 10 auto; sleep 3.5
ck "no page, state client" '! curl -s --noproxy 127.0.0.1 -m 2 -o /dev/null http://127.0.0.1:$PORT/ && [ "$(cat $W/run/state)" = client ]'
printf 'Iface\tDestination\tGateway\tFlags\nlo\t0000A8C0\t00000000\t0001\n' > $W/route; sleep 2
ck "back on its own hotspot within the window: the page again" '$C/ -m 3 | grep -q "<h1>Korea TBT"'
gone
ck "nothing left" '[ ! -d $W/run ] && fw | cmp -s - $W/before'

echo "-- 9. no hotspot at all"
K7_DEV=nosuch0 L open 4 auto; sleep 3
ck "state none, no page" '[ "$(cat $W/run/state)" = none ] && ! curl -s --noproxy 127.0.0.1 -m 2 -o /dev/null http://127.0.0.1:$PORT/'
gone; ck "nothing left" '[ ! -d $W/run ] && fw | cmp -s - $W/before'
ck "bad arguments refused" '! L open x auto 2>/dev/null && ! L open 10 other 2>/dev/null && ! L nosuch 2>/dev/null && [ ! -d $W/run ]'
echo "-- 10. 1.7.3 (approval 80): the page's line with the package's version and whether the map is read"
echo boot-1 > $W/boot; : > $W/set
P() { $C/ | grep -o "<p class=s>패키지[^<]*" | sed "s/<p class=s>//"; }
export K7_JOPTS="-Dk7.boot=$W/boot -Dk7.set=$W/set"
rm -f $W/car/.map-state; L open 60 launch; up
ck "version from the Manager's list; no line of the helper yet: not started" 'P | grep -q "^패키지 1.7.3 · 지도 읽기 아직 시작 전"'
echo "   $(P)"
st() { printf '%s\n%s\n' "$1" "$2" > $W/car/.map-state; }
st boot-1 "ready"; ck "ready: on" '[ "$(P)" = "패키지 1.7.3 · 지도 읽기 켜짐" ]'
st boot-1 "ready, enlarged pictures off: the app died with them before, lane reads off: the app died in one before"; ck "ready with parts off: on, and which" 'P | grep -q "지도 읽기 켜짐 (확대 그림, 차로 읽기는 꺼짐"'
st boot-1 "stopped: the app died in a lookup before"; ck "stopped by the guard: off, why, how to retry" 'P | grep -q "지도 읽기 꺼짐 (순정 내비 앱이 지도 조회 중에 종료되어 꺼 둠. 이 화면에서 차 지도 스위치를 끄고 시동을 다시 건 뒤, 켜고 한 번 더 걸면 다시 시도합니다)"'
echo "   $(P)"
st boot-1 "stopped: the app died twice after a lookup"; ck "stopped by the guard (twice after)" '[ "$(P)" = "패키지 1.7.3 · 지도 읽기 꺼짐 (순정 내비 앱이 지도 조회 뒤 두 번 종료되어 다음 시동까지 꺼 둠)" ]'
st boot-1 "stopped: error IllegalStateException 3 in a row"; ck "three errors in a row (approval 48): off until the next start" 'P | grep -q "꺼짐 (조회 오류가 3번 이어져 다음 시동까지 꺼 둠)"'
st boot-1 "off by switch"; ck "off by switch" 'P | grep -q "꺼짐 (스위치로 끔)"'
st boot-1 "stopped: other map engine $(printf "0123456789abcdef%.0s" 1 2 3 4)"; ck "another map engine" 'P | grep -q "꺼짐 (차의 지도 엔진이 다른 버전)"'
st boot-1 "stopped: <b>x</b> & y"; ck "any other reason as it is, escaped" 'P | grep -q "꺼짐 (&lt;b&gt;x&lt;/b&gt; &amp; y)" || $C/ | grep -q "꺼짐 (&lt;b&gt;x&lt;/b&gt; &amp; y)"'
# 1.1.0 (approval 321): every reason epp/MapRead can give is told in Korean, none of its English left
while IFS='|' read -r x y; do st boot-1 "stopped: $x"; ck "321 $x" '[ "$(P)" = "패키지 1.7.3 · 지도 읽기 꺼짐 ($y, 다음 시동까지)" ]'; done <<X
map engine not read, FileNotFoundException at IoBridge.java:452 < MapRead.java:547|차의 지도 엔진 파일을 읽지 못함
map engine's place not read, IllegalArgumentException at LoadedEngineRanges.java:40|차의 지도 엔진 자리를 알아내지 못함
map engine not loaded|차의 지도 엔진이 올라오지 않음
helper damaged|지도 도우미 파일이 손상됨
helper not written|지도 도우미 파일을 저장하지 못함
helper not written, IOException at MapRead.java:470|지도 도우미 파일을 저장하지 못함
helper not loaded, UnsatisfiedLinkError at Runtime.java:372|지도 도우미를 불러오지 못함
no state file|지도 상태 파일을 열지 못함
error OutOfMemoryError|지도 읽기에서 오류가 남
X
printf '%s\n%s\n%s\n' boot-1 "stopped: no state file" "osm alone" > $W/car/.map-state; ck "321 and the package's map goes on" '[ "$(P)" = "패키지 1.7.3 · 지도 읽기 꺼짐 (지도 상태 파일을 열지 못함, 다음 시동까지) · 고가와 지하차도 보충 지도는 사용 중" ]'
# 1.0.99 (approval 302): the side street reads' switch-off is told too, and the package's map going on where the car's own is not read
st boot-1 "ready, side street reads off: the app died in one before"; ck "302 ready with the side street reads off: said" '[ "$(P)" = "패키지 1.7.3 · 지도 읽기 켜짐 (옆길 읽기는 꺼짐: 전에 그 읽기 중 내비 앱이 종료됨)" ]'
st boot-1 "ready, road kinds off: the app died in one before, side street reads off: the app died in one before"; ck "302 with another part: both" 'P | grep -q "지도 읽기 켜짐 (도로 종류, 옆길 읽기는 꺼짐"'
printf '%s\n%s\n%s\n' boot-1 "stopped: other map engine $(printf "0123456789abcdef%.0s" 1 2 3 4)" "osm alone" > $W/car/.map-state
ck "302 another map engine, the package's map goes on: said" '[ "$(P)" = "패키지 1.7.3 · 지도 읽기 꺼짐 (차의 지도 엔진이 다른 버전) · 고가와 지하차도 보충 지도는 사용 중" ]'
printf '%s\n%s\n%s\n' boot-1 "stopped: the app died in a lookup before" "osm alone" > $W/car/.map-state; ck "302 stopped by the guard, the package's map goes on" 'P | grep -q "다시 시도합니다) · 고가와 지하차도 보충 지도는 사용 중$"'
printf '%s\n%s\n%s\n' boot-1 "ready" "osm alone" > $W/car/.map-state; ck "302 the car's map is read: nothing about the other" '[ "$(P)" = "패키지 1.7.3 · 지도 읽기 켜짐" ]'
printf '%s\n%s\n%s\n' boot-1 "stopped: map engine not loaded" "something else" > $W/car/.map-state; ck "302 any other third line: nothing added" '[ "$(P)" = "패키지 1.7.3 · 지도 읽기 꺼짐 (차의 지도 엔진이 올라오지 않음, 다음 시동까지)" ]'
st boot-0 "stopped: the app died in a lookup before"; ck "a line from another start of the car does not count" 'P | grep -q "아직 시작 전"'
echo "tbt_map=0" > $W/set; ck "no line, the switch off in the settings: off by switch" 'P | grep -q "꺼짐 (스위치로 끔)"'
echo "tbt_record=0" > $W/set; ck "no line, the drive records off: as with them on (approval 135)" 'P | grep -q "아직 시작 전"'
ck "the state file is not given out" '[ "$($C/.map-state -w "%{http_code}" -o /dev/null)" = 404 ] && [ "$($C/d/.map-state.zip -w "%{http_code}" -o /dev/null)" = 404 ]'
: > $W/set; L stop
printf '#!/bin/sh\nexit 0\n' | b nemesis; rm -f $W/car/.map-state; L open 60 launch; up
ck "no version in the list: said so, the page still comes" 'P | grep -q "^패키지 알 수 없음 · 지도 읽기"'
L stop; unset K7_JOPTS

echo "-- 11. 1.7.4 (approval 84): deleting drives"
rm -rf $W/car; mkdir $W/car; for i in 1 2 3 4 5; do drive 2026012$i-080000 300 $(((6 - i) * 1000)); done; echo $W/car/20260125-080000 > $W/car/.current
export K7_JOPTS="-Dk7.sys=$W/sys11"; L open 200 launch; up; X="-H x-k7:1"; code() { "$@" -o $W/body -w "%{http_code}"; }
$C/d/20260121-080000.zip -o /dev/null; $C/d/20260122-080000.zip -o /dev/null; $C/d/20260125-080000.zip -o /dev/null; $C/ > $W/page
ck "page: a delete button on all but the one being written; the one for all counts those and says how many were not fetched (0.4.0, approval 246)" '[ $(grep -o "onclick=.del(" $W/page | wc -l) = 4 ] && ! grep -q "del(.20260125" $W/page && grep -q "delAll(2).*기록 모두 지우기 (주행 4개, 시스템 로그 0.0 MB)" $W/page'
ck "page: fetched or not goes to the question" "grep -q \"del('20260121-080000','01-21 08:00',true)\" $W/page && grep -q \"del('20260123-080000','01-23 08:00',false)\" $W/page"
ck "without the page's header: 403, nothing gone" '[ "$(code $C/delete/20260123-080000 -d x)" = 403 ] && [ "$(code $C/delete-all -d x)" = 403 ] && [ $(ls -d $W/car/2* | wc -l) = 5 ]'
ck "from another site's page: 403" '[ "$(code $C/delete-all -d x $X -H "Origin: http://evil.example")" = 403 ] && [ $(ls -d $W/car/2* | wc -l) = 5 ]'
ck "a name made to lead here (Host): 403" '[ "$(code $C/delete-all -d x $X -H "Host: evil.example:$PORT")" = 403 ] && [ $(ls -d $W/car/2* | wc -l) = 5 ]'
ck "a browser's question first (OPTIONS): refused" '[ "$(code $C/delete-all -X OPTIONS)" = 405 ]'
ck "by a plain address (GET): 404, nothing gone" '[ "$(code $C/delete-all)" = 404 ] && [ "$(code $C/delete/20260123-080000)" = 404 ] && [ $(ls -d $W/car/2* | wc -l) = 5 ]'
ck "the one being written: 409, stays" '[ "$(code $C/delete/20260125-080000 -d x $X)" = 409 ] && [ -s $W/car/20260125-080000/turns.txt ]'
mkdir -p $W/other/keep; echo x > $W/other/keep/turns.txt
ck "names that are no drive: 409, nothing gone" 'for n in ../other/keep .got .. nosuch %2e%2e/other/keep; do [ "$(code $C/delete/$n --path-as-is -d x $X)" = 409 ] || { echo "   $n"; exit 1; }; done; [ -f $W/other/keep/turns.txt ] && [ $(ls -d $W/car/2* | wc -l) = 5 ]'
ck "one not fetched: gone, the others stay" '[ "$(code $C/delete/20260123-080000 -d x $X -H "Origin: http://127.0.0.1:$PORT")" = 200 ] && [ ! -e $W/car/20260123-080000 ] && [ $(ls -d $W/car/2* | wc -l) = 4 ] && grep -q "1개" $W/body'
ck "again: 409" '[ "$(code $C/delete/20260123-080000 -d x $X)" = 409 ]'
mkdir -p $W/sys11; echo x > $W/sys11/kor-100001.log; echo x > $W/sys11/kor-100002.log.gz; echo x > $W/sys11/other
: > $W/sys11/kor-100003.log; echo x > $W/sys11/kor-100001.log.gz # 0.4.1 (approval 261): one just begun, one being packed: not counted, but deleted too
ck "the question tells of what was not fetched; the system log is counted" '$C/ | grep -q "delAll(1).*기록 모두 지우기 (주행 3개, 시스템 로그 0.0 MB)"'
ck "all: gone, the system log too; the one being written stays, and other files" '[ "$(code $C/delete-all -d x $X)" = 200 ] && grep -q "주행 기록 3개와 시스템 로그 파일 2개" $W/body && [ "$(cd $W/car; echo 2*)" = "20260125-080000" ] && [ "$(ls $W/sys11)" = other ]'
ck "the list of what was fetched has the rest only; nothing half gone" '[ "$(cut -d" " -f1 $W/car/.got)" = 20260125-080000 ] && ! ls -d $W/car/.del-* 2>/dev/null'
rm $W/car/.current; ck "no note of the one being written: the newest is kept" '[ "$(code $C/delete/20260125-080000 -d x $X)" = 409 ] && [ "$(code $C/delete-all -d x $X)" = 200 ] && [ -d $W/car/20260125-080000 ]'
echo $W/car/20260125-080000 > $W/car/.current; drive 20260120-080000 200000 9000
curl -s --noproxy 127.0.0.1 --limit-rate 1500k http://127.0.0.1:$PORT/d/20260120-080000.zip -o $W/slow.zip & CP=$!; sleep 1
ck "one being sent: 409, and it arrives whole" '[ "$(code $C/delete/20260120-080000 -d x $X)" = 409 ] && wait $CP && unzip -tq $W/slow.zip >/dev/null'
ck "after that: gone" 'sleep .5; [ "$(code $C/delete/20260120-080000 -d x $X)" = 200 ] && [ ! -e $W/car/20260120-080000 ]'
mkdir $W/car/.del-20261201-000000 $W/car/.update; echo x > $W/car/.del-20261201-000000/turns.txt; echo x > $W/car/.update/upload.zip; L stop
L open 200 launch; up; ck "what a cut-off delete or upload left goes with the next window" '[ ! -e $W/car/.del-20261201-000000 ] && [ ! -e $W/car/.update ]'; unset K7_JOPTS

echo "-- 12. 1.7.4 (approval 83): the update"
# the Manager's question and NEMESIS's queue: am writes the answer of $W/answer (none: silence), nemesis notes its calls and takes the zip away
cat > $W/bin/am <<E
#!/bin/sh
echo "\$*" >> $W/am.log
case "\$*" in *confirm_reinstall*) [ -f $W/answer ] && { sleep 1; cat $W/answer > $W/ses/tbt-update/reply; } ;; esac
exit 0
E
cat > $W/bin/nemesis <<E
#!/bin/sh
case "\$1" in
pkg-list) echo "korea.tbt|T|0|application,service|1.7.4|x|" ;;
pkg-info) echo "id=x"; cat $W/info 2>/dev/null ;;
queue) echo "\$*" >> $W/queue.log; echo "cp=\$CLASSPATH" >> $W/queue.log; [ -f $W/full ] && { echo "not enough free space" >&2; exit 6; }; mv "\$4" $W/queued.zip; echo "queued 1 korea.tbt" ;;
esac
exit 0
E
chmod 755 $W/bin/am $W/bin/nemesis; mkdir -p $W/ses; export K7_SESSION=$W/ses K7_ASK=4; L stop; L open 300 launch; up
# the package just built, as version 1.7.3, in a bundle as for a USB stick; the same one under another id is refused below
U=$W/usb.zip
python3 -I - $S/../../pkg $U $W/inner.zip $W/otherid.zip <<'E'
import io,os,re,sys,zipfile
def make(pid):
    f=io.BytesIO(); n=zipfile.ZipFile(f,'w',zipfile.ZIP_DEFLATED)
    for r,_,fs in os.walk(sys.argv[1]):
        for x in fs:
            d=open(os.path.join(r,x),'rb').read()
            if x=='NEMESIS.data':
                d,k=re.subn(rb'(?m)^package-version=.*$',b'package-version=1.7.3',d); assert k==1
                d,k=re.subn(rb'(?m)^id=korea\.tbt$',b'id='+pid,d); assert k==1
            n.writestr(os.path.relpath(os.path.join(r,x),sys.argv[1]),d)
    n.close(); return f.getvalue()
def bundle(name,data):
    u=zipfile.ZipFile(name,'w',zipfile.ZIP_DEFLATED); u.writestr('NEMESIS.data','[nemesis]\nversion=1.0\ntype=install\npath=packages/korea.tbt.zip\n'); u.writestr('packages/korea.tbt.zip',data); u.close()
d=make(b'korea.tbt'); open(sys.argv[3],'wb').write(d); bundle(sys.argv[2],d); bundle(sys.argv[4],make(b'projection.turn-by-turn'))
E
g() { { cat /proc/sys/kernel/random/boot_id; echo $1; } > $W/car/.guiding; }
send() { : > $W/am.log; : > $W/queue.log; rm -f $W/queued.zip; code $C/update $X -H "Expect:" --data-binary @$1; }
said() { for i in $(seq 40); do $C/update > $W/news; grep -q "^0 " $W/news && break; sleep .25; done; cut -c3- $W/news; }
rm -f $W/car/.guiding; $C/ > $W/page
ck "no word of the recorder in this start: not known, nothing taken" '[ "$(send $U)" = 409 ] && grep -q "확인할 수 없어" $W/body && grep -q "확인할 수 없어" $W/page && ! grep -q "type=file" $W/page && [ ! -s $W/am.log ]'
{ echo other-boot; echo 0; } > $W/car/.guiding; ck "a word from another start: the same" '[ "$(send $U)" = 409 ] && [ ! -s $W/am.log ]'
g 1; $C/ > $W/page; ck "while a guidance runs: refused, the page says so" '[ "$(send $U)" = 409 ] && grep -q "길안내 중에는" $W/body && grep -q "길안내 중에는" $W/page && ! grep -q "type=file" $W/page && [ ! -s $W/am.log ]'
g 0; $C/ > $W/page; ck "no guidance: the page takes a file" 'grep -q "type=file" $W/page'
echo yes > $W/answer
ck "without the page's header, or from another site: 403" '[ "$(code $C/update --data-binary @$U -H "Expect:")" = 403 ] && [ "$(code $C/update --data-binary @$U -H "Expect:" $X -H "Origin: http://evil.example")" = 403 ] && [ ! -s $W/am.log ]'
ck "the USB bundle: taken" '[ "$(send $U)" = 200 ] && grep -q "1.7.3" $W/body'
ck "a second one meanwhile: 409" '[ "$(code $C/update $X -H "Expect:" --data-binary @$U)" = 409 ]'
ck "Yes on the car's screen: handed to the queue" 'said | grep -q "1.7.3 설치를 시작했습니다" && grep -q "^queue add --move " $W/queue.log && grep -q "^cp=$" $W/queue.log'
ck "what NEMESIS got is the package inside, whole" 'cmp -s $W/queued.zip $W/inner.zip'
ck "the question: NEMESIS's own, both versions; then its package manager" 'grep -q "DialogActivity.*nemesis_mode confirm_reinstall.*Korea TBT 1.7.3 (지금 1.7.4).*session_dir $W/ses/tbt-update" $W/am.log && grep -q "PackageManagerActivity.*focus_id korea.tbt" $W/am.log'
ck "nothing left of it in the car" '[ ! -e $W/car/.update ]'
ck "the package itself (not the bundle): taken too" '[ "$(send $W/inner.zip)" = 200 ] && said | grep -q "시작했습니다" && cmp -s $W/queued.zip $W/inner.zip'
echo no > $W/answer; ck "No: not installed" '[ "$(send $U)" = 200 ] && said | grep -q "No를 눌러" && [ ! -s $W/queue.log ] && [ ! -e $W/car/.update ]'
rm $W/answer; ck "no answer: not installed, the file gone" '[ "$(send $U)" = 200 ] && said | grep -q "답이 없어" && [ ! -s $W/queue.log ] && [ ! -e $W/car/.update ]'
echo yes > $W/ses/tbt-update/reply; ck "an answer left from before does not count" '[ "$(send $U)" = 200 ] && said | grep -q "답이 없어" && [ ! -s $W/queue.log ]'
ck "a guidance starts during the question: given up, told on the car's screen" '[ "$(send $U)" = 200 ] && sleep .7 && g 1 && said | grep -q "길안내가 시작되어" && [ ! -s $W/queue.log ] && grep -q "TOAST_MESSAGE 길안내가 시작되어" $W/am.log'; g 0
echo yes > $W/answer; touch $W/full; ck "NEMESIS does not take it: said so, USB named" '[ "$(send $U)" = 200 ] && said | grep -q "USB로 설치" && [ ! -e $W/car/.update ]'; rm $W/full
echo syswrite=1 > $W/info; ck "a package that writes /system: not asked, not installed" '[ "$(send $U)" = 200 ] && said | grep -q "시스템을 직접" && [ ! -s $W/am.log ] && [ ! -s $W/queue.log ]'; rm $W/info
python3 -I - $U $W <<'E'
import sys,zipfile,io
u,w=sys.argv[1:]; b=open(u,'rb').read(); inner=open(w+'/inner.zip','rb').read()
open(w+'/cut.zip','wb').write(b[:len(b)//2]); open(w+'/text.zip','wb').write(b'hello '*999)
z=zipfile.ZipFile(io.BytesIO(inner)); i=z.getinfo('LICENSE'); hdr=i.header_offset
def wrap(data,name,path='packages/korea.tbt.zip',extra=()):
    o=zipfile.ZipFile(w+'/'+name,'w',zipfile.ZIP_DEFLATED); o.writestr('NEMESIS.data','[nemesis]\nversion=1.0\ntype=install\npath=%s\n'%path); o.writestr('packages/korea.tbt.zip',data)
    for n in extra: o.writestr(n,'x')
    o.close()
def pack(meta,name=None,stored=False,extra=()):
    f=io.BytesIO(); o=zipfile.ZipFile(f,'w',zipfile.ZIP_STORED if stored else zipfile.ZIP_DEFLATED); o.writestr('NEMESIS.data',meta); o.writestr('svc/x.sh','echo 12345678\n')
    for n in extra: o.writestr(n,'x')
    o.close(); return f.getvalue()
M='[nemesis]\nid=%s\npackage-version=%s\n'
# one letter changed inside a stored member: unpacks fine, only the CRC tells
s=pack(M%('korea.tbt','1.7.9.1'),stored=True); assert s.count(b'12345678')==1; wrap(s.replace(b'12345678',b'12345679'),'crc.zip')
wrap(pack(M%('projection.carplay-aa','1.0.16')),'foreign.zip'); wrap(pack(M%('korea.tbt','1;reboot')),'version.zip')
wrap(pack(M%('korea.tbt','1.7.9.1'),extra=['../../evil.sh']),'path.zip'); wrap(inner,'nopath.zip',path='packages/none.zip')
E
for k in "cut 손상" "text 손상" "crc 손상" "path 손상" "foreign 아닙니다" "otherid 아닙니다" "nopath 아닙니다" "version 버전을"; do BF=${k% *} BW=${k#* }
  ck "a bad file ($BF): refused, nothing asked, nothing left" '[ "$(send $W/$BF.zip)" = 400 ] && grep -q "$BW" $W/body && [ ! -s $W/am.log ] && [ ! -s $W/queue.log ] && [ ! -e $W/car/.update ]'; done
ck "too big by its length: 413 before it is read" '[ "$(code $C/update $X -H "Content-Length: 99999999" -H "Expect:" -m 5 -d x)" = 413 ]'
printf 'POST /update HTTP/1.1\r\nHost: 127.0.0.1:%s\r\nx-k7: 1\r\nContent-Length: 1000000\r\n\r\nabc' $PORT > $W/half
( exec 5<>/dev/tcp/127.0.0.1/$PORT; cat $W/half >&5; sleep .3 ); sleep .7
ck "the phone went away while sending: nothing left, the next one is taken" '[ ! -e $W/car/.update ] && $C/update | grep -q "끝까지 받지 못했습니다" && [ "$(send $U)" = 200 ] && said | grep -q "시작했습니다"'
rm $W/answer; L stop; K7_ASK=12 L open 6 launch; up
ck "the window ends during the question: the phone still gets the answer" '[ "$(send $U)" = 200 ] && sleep 7 && echo yes > $W/ses/tbt-update/reply && said | grep -q "시작했습니다"'
gone; ck "then it ends: nothing left" '[ ! -d $W/run ] && [ ! -e $W/car/.update ] && fw | cmp -s - $W/before'
K7_ASK=12 L open 60 launch; up; send $U >/dev/null; sleep 1; L stop; echo yes > $W/ses/tbt-update/reply; sleep 2.5
ck "the package removed during the question: a later Yes installs nothing" '[ ! -s $W/queue.log ] && ! pgrep -f "$W/svc/logs.sh ask" >/dev/null'

echo "-- 13. 1.7.5.1 (approval 90): the page is told how far a zip is, and when the car sent it whole or it broke off"
L stop; unset K7_SESSION K7_ASK; rm -rf $W/car; mkdir $W/car; drive 20261223-090000 200000 30; drive 20261223-100000 300 5; echo $W/car/20261223-100000 > $W/car/.current
L open 200 launch; up; $C/ > $W/page
S() { $C"/sent?t=$1"; }
is() { want=$2; for i in $(seq 60); do set -- $(S $1); [ "$1" = "$want" ] && return 0; sleep .25; done; return 1; }
ck "page: every link to a zip tells the page; the banner and the part read anew are there" "grep -q \"href='/new.zip' onclick='dl(this)'\" $W/page && [ \$(grep -o \"zip' onclick='dl(this)'>받기\" $W/page | wc -l) = 2 ] && grep -q '<div id=k></div>' $W/page && grep -q '<div id=l>' $W/page && grep -q 'function watch' $W/page"
ck "a number not known, none, a bad one: 0" '[ "$(S abc)" = 0 ] && [ "$($C/sent)" = 0 ] && [ "$($C"/sent?t=A.B")" = 0 ] && [ "$($C"/sent?t=0123456789abcdefg")" = 0 ] && [ "$($C"/sent?x=1")" = 0 ]'
BIG=$(( $(stat -c %s $W/car/20261223-090000/turns.txt) + $(stat -c %s $W/car/20261223-090000/log.txt) + $(stat -c %s $W/car/20261223-090000/summary.txt) ))
curl -s --noproxy 127.0.0.1 --limit-rate 300k -m 2 "http://127.0.0.1:$PORT/d/20261223-090000.zip?t=cut1" -o $W/cut90.zip
ck "the phone goes away in the middle: broken off (3), not marked as fetched" 'is cut1 3 && $C/ | grep -q "12-23 09:00<span class=.t f.>새 기록"'
curl -s --noproxy 127.0.0.1 --limit-rate 500k "http://127.0.0.1:$PORT/d/20261223-090000.zip?t=cut1" -o $W/p90.zip & CP=$!; sleep 1.5
read s1 s2 s3 s4 <<< "$(S cut1)"; echo "   while sending: $s1 $s2 $s3 $s4"
ck "asked again by the same number: being sent (1), part of all its bytes, 1 drive" '[ "$s1" = 1 ] && [ "$s2" -gt 0 ] && [ "$s2" -lt "$s3" ] && [ "$s3" = $BIG ] && [ "$s4" = 1 ]'
wait $CP
ck "sent whole: 2 with all bytes; the zip whole; marked as fetched by then" 'is cut1 2 && [ "$(S cut1)" = "2 $BIG $BIG 1" ] && unzip -tq $W/p90.zip >/dev/null && $C/ | grep -q "12-23 09:00<span class=t>받음"'
printf '12-23 09:13:12 listening on 192.168.0.1:8099\n12-23 09:20:05 end\n' > $W/car/.wifi-log.txt
ALL=$(( BIG + $(cat $W/car/20261223-100000/*.txt $W/car/.wifi-log.txt | wc -c) ))
: > $W/car/.got; $C"/new.zip?t=all1" -o $W/n90.zip
echo "   all not fetched: $(S all1)"
ck "all not fetched: 2 drives, whole, with the log of the windows in the count" 'is all1 2 && [ "$(S all1)" = "2 $ALL $ALL 2" ] && unzip -l $W/n90.zip | grep -q wifi-log.txt && $C/ | grep -q "안 받은 기록이 없습니다"'
$C/d/20261223-100000.zip -o $W/q90.zip
ck "a link without a number (as until 1.7.5): the zip as before, nothing noted" 'unzip -tq $W/q90.zip >/dev/null && [ "$(S "")" = 0 ]'
ck "asking how far is not written into the log; POST there refused" '! grep -q "sent?" $W/run/log.txt && ! grep -q "/sent" $W/run/log.txt && [ "$($C/sent -d x -w "%{http_code}" -o /dev/null)" = 405 ]'
for i in $(seq 20); do $C"/d/20261223-100000.zip?t=n$i" -o /dev/null; done
ck "only the last 16 numbers are kept" '[ "$(S n1)" = 0 ] && [ "$(S n4)" = 0 ] && [ "$(S n5 | cut -c1)" = 2 ] && [ "$(S n20 | cut -c1)" = 2 ] && [ "$(S all1)" = 0 ]'
L stop
echo "-- 14. 1.7.6 (approval 91): the page registers the phone that has the wireless CarPlay link, and unregisters it"
MINE=AA:00:00:00:00:01; OTH=BB:00:00:00:00:02; echo boot-14 > $W/boot14; rm -f $W/own $W/now $W/set14
export K7_JOPTS="-Dk7.boot=$W/boot14 -Dk7.set=$W/set14 -Dk7.own=$W/own -Dk7.now=$W/now"
now() { printf '%s\n%s\n%s\n%s\n' "$1" "$2" "$3" "$4" > $W/now; } # boot id, the app's pid, address, name
P() { curl -s --noproxy 127.0.0.1 -o $W/ans -w '%{http_code}' -X POST -H 'x-k7: 1' "http://127.0.0.1:$PORT$1"; }
mark() { grep -o "one('on/[0-9a-f]*')" $W/page | grep -o '[0-9a-f]\{16\}'; }
L open 200 launch; up; $C/ > $W/page
ck "nobody registered, no phone on CarPlay: said so, no button" 'grep -q "등록된 폰이 없습니다" $W/page && grep -q "지금 무선 카플레이에 연결된 폰이 없습니다" $W/page && ! grep -q "one(.on/" $W/page && ! grep -q "one(.off.)" $W/page'
ck "nothing to register: refused, no file" '[ "$(P /one/on/0000000000000000)" = 409 ] && [ ! -e $W/own ]'
now boot-14 $$ $MINE 'RYUEK의 iPhone <b>'; $C/ > $W/page; M1=$(mark)
ck "a phone has the link: its name (escaped), the button with a mark; the address is not in the page" 'grep -q "지금 연결된 폰: RYUEK의 iPhone &lt;b&gt;" $W/page && [ ${#M1} = 16 ] && ! grep -qi "AA:00" $W/page && ! grep -q "one(.off.)" $W/page'
ck "another site's page, no header, a GET: refused, nothing written" '[ "$(curl -s --noproxy 127.0.0.1 -o /dev/null -w "%{http_code}" -X POST -H "x-k7: 1" -H "Origin: http://evil.example" http://127.0.0.1:$PORT/one/on/$M1)" != 200 ] && [ "$(curl -s --noproxy 127.0.0.1 -o /dev/null -w "%{http_code}" -X POST http://127.0.0.1:$PORT/one/on/$M1)" != 200 ] && [ "$($C/one/on/$M1 -o /dev/null -w "%{http_code}")" != 200 ] && [ ! -e $W/own ]'
ck "registered: 200, the file has the address and the name, and the CarPlay app can read it (the script runs with umask 077)" '[ "$(P /one/on/$M1)" = 200 ] && [ "$(sed -n 1p $W/own)" = $MINE ] && [ "$(sed -n 2p $W/own)" = "RYUEK의 iPhone <b>" ] && [ "$(stat -c %A $W/own | cut -c8)" = r ] && grep -q "만 카플레이에 붙게 했습니다" $W/ans'
ck "278 (1.0.1) registering turns the switch on, readable for the CarPlay app" '[ "$(cat $W/set14)" = tbt_one=1 ] && [ "$(stat -c %a $W/set14)" = 644 ]'
$C/ > $W/page
ck "page: the registered phone, only the button to unregister while it is the one connected" 'grep -q "등록된 폰: RYUEK의 iPhone &lt;b&gt;" $W/page && grep -q "one(.off.)" $W/page && ! grep -q "one(.on/" $W/page && ! grep -q "아래 스위치가 꺼져" $W/page'
now boot-14 $$ $OTH 'iPhone'; $C/ > $W/page; M2=$(mark)
ck "another phone has the link: it can be registered instead; the old mark no longer counts" '[ ${#M2} = 16 ] && [ "$M2" != "$M1" ] && grep -q "지금 연결된 폰: iPhone" $W/page && [ "$(P /one/on/$M1)" = 409 ] && [ "$(sed -n 1p $W/own)" = $MINE ]'
rm -f $W/set14; mkdir $W/set14; ck "278 the switch cannot be saved: nothing registered, nothing left over" '[ "$(P /one/on/$M2)" = 500 ] && [ "$(sed -n 1p $W/own)" = $MINE ] && [ ! -e $W/own.new ]'; rmdir $W/set14
printf 'tbt=1\ntbt_one=0\ntbt_map=0\n' > $W/set14; ck "278 turned off before, then another phone registered: on, the other lines stay" '[ "$(P /one/on/$M2)" = 200 ] && [ "$(sed -n 1p $W/own)" = $OTH ] && [ "$(sort $W/set14 | tr "\n" " ")" = "tbt=1 tbt_map=0 tbt_one=1 " ]'
printf '%s\n%s\n' $MINE 'RYUEK의 iPhone <b>' > $W/own
now boot-14 999999 $OTH 'iPhone'; $C/ > $W/page
ck "the app that wrote it is gone: no phone offered, a press refused" '! grep -q "one(.on/" $W/page && [ "$(P /one/on/$M2)" = 409 ]'
now boot-13 $$ $OTH 'iPhone'; $C/ > $W/page
ck "written before this ignition: no phone offered" '! grep -q "one(.on/" $W/page && grep -q "지금 무선 카플레이에 연결된 폰이 없습니다" $W/page'
printf 'tbt=1\ntbt_one=0\n' > $W/set14; $C/ > $W/page
ck "the switch tbt_one off: the page says so beside the registered phone" 'grep -q "아래 스위치가 꺼져" $W/page'
rm -f $W/set14; $C/ > $W/page; ck "278 no line: off, said so" 'grep -q "아래 스위치가 꺼져" $W/page'; printf 'garbage\n' > $W/own; $C/ > $W/page
ck "a file that is no registration: shown as none" 'grep -q "등록된 폰이 없습니다" $W/page'
printf '%s\n%s\n' $MINE 'RYUEK의 iPhone <b>' > $W/own
ck "unregistered: 200, the file is gone; again: still 200" '[ "$(P /one/off)" = 200 ] && [ ! -e $W/own ] && [ "$(P /one/off)" = 200 ]'
ck "the log: the presses as numbers, no address, no name and no mark" 'grep -q "POST /one: 200" $W/run/log.txt && grep -q "POST /one: 409" $W/run/log.txt && ! grep -qi "AA:00\|BB:00\|iPhone\|$M1\|$M2" $W/run/log.txt $W/car/.wifi-log.txt && grep -q "POST /one not from this page" $W/run/log.txt'
echo "-- 15. 1.7.8 (approval 101): 70 s at the first CarPlay link; a window already open longer is not made shorter"
left() { echo $(( $(cat $W/run/$1) - $(cut -d. -f1 /proc/uptime) )); }
L stop; L open 70 auto; up; ck "70 s, the page there" 'd=$(left auto); [ $d -ge 60 ] && [ $d -le 70 ] && $C/ | grep -q "<h1>Korea TBT"'
L open 420 auto; ck "a guidance ends in it: 7 minutes from then" '[ $(left auto) -ge 415 ]'
L open 70 auto; ck "70 s after that does not shorten it" '[ $(left auto) -ge 410 ]'
L close; ck "a guidance that starts closes it" 'gone && fw | cmp -s - $W/before'
L stop; unset K7_JOPTS
echo "-- 16. 1.8.2 (approval 124): the switches on the page (nine since 1.0.1); 5 minutes for every phone after a launch from the Manager"
SETF=$W/set16; BOOT=$(cat /proc/sys/kernel/random/boot_id); rm -f $SETF $W/own $W/now $W/all
export K7_JOPTS="-Dk7.set=$SETF -Dk7.own=$W/own -Dk7.now=$W/now -Dk7.all=$W/all"
six="tbt tbt_lane_words tbt_auto tbt_one tbt_offer tbt_map tbt_osm tbt_angle tbt_record"
L open 200 auto; up; $C/ > $W/page
ck "no file: five on, the drive record, tbt_offer, tbt_one and tbt_auto off, a button each; opened by itself: not every phone may" '[ "$(grep -o "sw(.tbt[a-z_]*/0" $W/page | cut -c5- | tr "\n" " ")" = "tbt/0 tbt_lane_words/0 tbt_map/0 tbt_osm/0 tbt_angle/0 " ] && [ $(grep -o "켜짐</span>" $W/page | wc -l) = 5 ] && grep -q "sw(.tbt_one/1" $W/page && grep -q "sw(.tbt_record/1" $W/page && grep -q "sw(.tbt_offer/1" $W/page && grep -q "sw(.tbt_auto/1" $W/page && [ ! -e $W/all ]'
ck "the first change makes the file, readable for the apps" '[ "$(P /set/tbt_angle/0)" = 200 ] && [ "$(cat $SETF)" = "tbt_angle=0" ] && [ "$(stat -c %a $SETF)" = 644 ]'
printf 'logging=0\ntbt=1\r\n\ntbt_units=2\ntbt_angle=0\ncarplay_scale=3\nodd line \xff\xb0\ntbt_angle=1\ntbt_mapx=0' > $SETF; $C/ > $W/page
ck "the page shows what is saved (the first line of a key, as the apps read it)" '[ "$(grep -o "sw(.tbt[a-z_]*/1" $W/page | cut -c5- | tr "\n" " ")" = "tbt_auto/1 tbt_one/1 tbt_offer/1 tbt_angle/1 tbt_record/1 " ]'
printf 'logging=0\ntbt=1\r\n\ntbt_units=2\ntbt_angle=0\ncarplay_scale=3\nodd line \xff\xb0\ntbt_mapx=0\n' > $SETF; sed '/^tbt_angle=/d' $SETF > $W/want16; echo tbt_angle=1 >> $W/want16; cat $W/want16 | tr -d '\r' > $W/want16b
ck "turned on: that line alone changes, the others as they were" '[ "$(P /set/tbt_angle/1)" = 200 ] && cmp -s $SETF $W/want16b && grep -q "회전 각도 보내기 (AR HUD용): 켰습니다. 차 시동을 다시 건 뒤부터" $W/ans && [ "$(stat -c %a $SETF)" = 644 ]'
ck "each of the nine off and on again; tbt_one from the next link on" 'for k in $six; do [ "$(P /set/$k/0)" = 200 ] && [ "$(grep -c "^$k=" $SETF)" = 1 ] && grep -q "^$k=0$" $SETF && $C/ | grep -q "sw(.$k/1" && [ "$(P /set/$k/1)" = 200 ] && grep -q "^$k=1$" $SETF || { echo "   $k"; exit 1; }; done; P /set/tbt_one/0 >/dev/null; grep -q "다음 연결부터" $W/ans && [ "$(grep -c . $SETF)" = 14 ]'
printf '#!/bin/sh\necho "$*" >> %s/auto.calls; exit $(cat %s/auto.rc)\n' $W $W > $W/svc/auto.sh; echo 0 > $W/auto.rc
ck "1.0.1 (approval 279): tbt_auto starts and ends its service at once" 'P /set/tbt_auto/1 >/dev/null; grep -q "바로 적용됩니다" $W/ans && P /set/tbt_auto/0 >/dev/null && grep -q "껐습니다. 바로" $W/ans && [ "$(tr "\n" " " < $W/auto.calls)" = "on off " ]'
echo 1 > $W/auto.rc; ck "  it cannot: from the next start on" 'P /set/tbt_auto/1 >/dev/null; grep -q "켰습니다. 차 시동을 다시 건 뒤부터" $W/ans'; rm $W/svc/auto.sh
cp $SETF $W/before16
ck "no other name or value: 404, the file as it was" 'for x in tbt/2 tbt_offset/5 tbt_units/1 tbt_side/1 tbt_lane_ahead/0 carplay_scale/1 aa_scale/0 tbt_map/2 tbt_map/ tbt_map tbt_map/0/1 logging/1 ..%2fx/0 "tbt_map%0a/0" ""; do [ "$(P "/set/$x")" = 404 ] || { echo "   $x"; exit 1; }; done; cmp -s $SETF $W/before16'
ck "another site's page, no header, a GET: refused, the file as it was" '[ "$(curl -s --noproxy 127.0.0.1 -o /dev/null -w "%{http_code}" -X POST -H "x-k7: 1" -H "Origin: http://evil.example" http://127.0.0.1:$PORT/set/tbt_map/0)" = 403 ] && [ "$(curl -s --noproxy 127.0.0.1 -o /dev/null -w "%{http_code}" -X POST http://127.0.0.1:$PORT/set/tbt_map/0)" = 403 ] && [ "$($C/set/tbt_map/0 -o /dev/null -w "%{http_code}")" = 404 ] && cmp -s $SETF $W/before16'
mv $SETF $W/keep16; mkdir $SETF; ck "it cannot be saved: 500, said so, nothing left over" '[ "$(P /set/tbt_map/0)" = 500 ] && grep -q "저장하지 못했습니다" $W/ans && [ ! -e $SETF.k7logs ]'; rmdir $SETF; mv $W/keep16 $SETF
ck "nothing left beside the file; the log names the switch" '[ ! -e $SETF.k7logs ] && grep -q "POST /set/tbt_angle/1: 200" $W/run/log.txt && grep -q "POST /set: 404" $W/run/log.txt'
printf 'AA:00:00:00:00:01\nmy phone\n' > $W/own; $C/ > $W/page; ck "a phone registered, no launch: nothing of the 5 minutes on the page" '! grep -q "등록하지 않은 폰도" $W/page'
out=$(L); echo "   $out"
ck "launched: this start of the car, 300 s from now, readable for the CarPlay app; said on the car's screen" '[ "$(sed -n 1p $W/all)" = "$BOOT" ] && d=$(( $(sed -n 2p $W/all) - $(cut -d. -f1 /proc/uptime) )) && [ $d -ge 295 ] && [ $d -le 300 ] && [ "$(stat -c %a $W/all)" = 644 ] && echo "$out" | grep -q "등록하지 않은 폰도 5분"'
ck "the page tells it; the registration and the switches are as they were" '$C/ | grep -q "등록하지 않은 폰도 붙을 수 있습니다(약 5분" && [ "$(sed -n 1p $W/own)" = AA:00:00:00:00:01 ] && cmp -s $SETF $W/before16'
printf 'other-boot\n%s\n' $(( $(cut -d. -f1 /proc/uptime) + 200 )) > $W/all; ck "written before this start of the car: not told" '! $C/ | grep -q "등록하지 않은 폰도"'
L >/dev/null; L stop; ck "stop (update, uninstall): gone" '[ ! -e $W/all ] && [ -e $W/own ] && [ -e $SETF ]'
unset K7_JOPTS
echo "-- 17. 1.8.3 (approval 127): the two sizes"
SETF=$W/set17; mkdir $W/lists; export K7_JOPTS="-Dk7.set=$SETF -Dk7.lists=$W/lists -Dk7.sys=$W/sys"; printf 'logging=0\ntbt_offset=2\ncarplay_scale=9\n' > $SETF
L open 300 auto; up; $C/ > $W/page
now() { grep -o "<select data-v=[0-9]* onchange=.ch(this,'$1'" $W/page | grep -o 'v=[0-9]*' | cut -c3-; }
ck "without the lists of projection.carplay-aa: the shift alone (0.4.0, approval 247: no unit), as saved" '[ -z "$(now tbt_units)" ] && [ $(grep -o "<select" $W/page | wc -l) = 1 ] && [ "$(now tbt_offset)" = 2 ] && grep -q "value=2 selected>-10 m<" $W/page'
for k in carplay_scale aa_scale; do printf 'name=x\ndefault=3\nchoices=70%%|80%%|90%%|100%%|110%%|120%%|130%%\nui=scale\n' > $W/lists/$k; done; $C/ > $W/page
ck "with them: both sizes; a number that is not in the list, or no line: the default" '[ "$(now carplay_scale) $(now aa_scale)" = "3 3" ] && [ $(grep -o "<option" $W/page | wc -l) = 19 ]'
ck "each choice is saved by its number, that line alone" '[ "$(P /set/carplay_scale/6)" = 200 ] && grep -q "카플레이 화면 크기: 130%. 차 시동을 다시 건 뒤부터" $W/ans && [ "$(P /set/aa_scale/0)" = 200 ] && [ "$(P /set/tbt_offset/0)" = 200 ] && [ "$(tr "\n" " " < $SETF)" = "logging=0 carplay_scale=6 aa_scale=0 tbt_offset=0 " ]'
cp $SETF $W/before17; printf 'default=1\nchoices=<b>|100%%\n' > $W/lists/aa_scale
ck "no other number; the names are escaped" 'for x in carplay_scale/7 carplay_scale/-1 carplay_scale/06 aa_scale/2 tbt_units/1 projection_net/0; do [ "$(P /set/$x)" = 404 ] || { echo "   $x"; exit 1; }; done; cmp -s $SETF $W/before17 && $C/ | grep -q "&lt;b&gt;</option>"'
echo 'choices=' > $W/lists/aa_scale; ck "a list without choices: not shown" '! $C/ | grep -q "안드로이드 오토 화면 크기"'

echo "-- 17b. 0.4.1 (approval 254): the names of roads are gone"
L stop; export K7_JOPTS="-Dk7.set=$SETF -Dk7.sys=$W/sys"; L open 300 auto; up
ck "nothing of them on the page, nothing taken" '! $C/ | grep -q "자동차전용" && [ "$(curl -s --noproxy 127.0.0.1 -o /dev/null -w "%{http_code}" -X POST -H "x-k7: 1" --data-binary x http://127.0.0.1:$PORT/road/add)" != 200 ]'

echo "-- 18. 1.8.3 (approval 129): the state"
cat > $W/bin/nemesis <<E
#!/bin/sh
echo "\$*" >> $W/nem.log; [ -n "\$CLASSPATH" ] && echo "classpath \$CLASSPATH" >> $W/nem.log
case "\$1 \$2" in
"pkg-list ") echo "usb-handler|USB|1|service|1.18.0|x|"; echo "korea.tbt|Korea TBT|0|application,service|1.8.3|x|"; echo "projection.carplay-aa|W|0|service|1.0.27|x|"; echo "other.one|O|0|service|3|x|" ;;
"health ") echo "safe=\$(cat $W/safe)"; echo "service=x/y" ;;
"livepatch status") echo "wrapper=1 safe=0"; echo "/system/app/HKMC_DiPO.odex mounted"; echo "/system/app/HKMC_Navi_ExSL.odex farmed"; echo "/system/app/Iap2ServerApp.odex unmounted" ;;
"service start") [ -e $W/nostart ] && exit 1; K7_SD=$W/sys setsid $W/bin/sh $W/svc/syslog.sh </dev/null >/dev/null 2>&1 & ;;
"service stop") pkill -f "^$W/bin/sh $W/svc/syslog.sh\$" ;;
esac
exit 0
E
echo 0 > $W/safe; L stop; L open 300 auto; up; $C/state > $W/st; sed 's/^/   /' $W/st
ck "versions, what is not there, the patches, safe mode; nothing of other packages" 'grep -q "^Korea TBT: 1.8.3$" $W/st && grep -q "^무선 카플레이·안드로이드 오토: 1.0.27$" $W/st && grep -q "^무선 기능: 설치 안 됨$" $W/st && grep -q "^카플레이 앱 수정: 적용됨$" $W/st && grep -q "^순정 내비 앱 수정: 적용됨$" $W/st && grep -q "^아이폰 연결 앱 수정: 적용 안 됨$" $W/st && grep -q "^카플레이 차로 정보 수정: 없음$" $W/st && grep -q "^안드로이드 오토 앱 수정: 없음$" $W/st && grep -q "안전 모드: 아님" $W/st && ! grep -q other $W/st'
n=$(wc -l < $W/nem.log); echo 2 > $W/safe; $C/state > $W/st2; ck "asked again at once: the car is not asked again" 'cmp -s $W/st $W/st2 && [ $(wc -l < $W/nem.log) = $n ]'
sleep 5.2; ck "later: anew; safe mode told" '$C/state | grep -q "안전 모드: 부팅이 되풀이되어"'
ck "only reads were asked of NEMESIS, without the class path of our program" '! grep -v "^pkg-list$\|^health$\|^livepatch status$" $W/nem.log | grep .'

echo "-- 19. 1.8.3 (approval 129): the system log"
# logcat as in the car: the lines from before, then on until it is ended
printf '#!/bin/sh\ni=0; while [ $i -lt 40 ]; do echo "12-26 10:00:00.000  1  1 I EPP-TBT: before $i"; i=$((i+1)); done; while :; do echo "12-26 10:00:01.000  1  1 I EPP-TBT: more"; echo "12-26 10:00:01.000  1  1 I TccCarPlay: from 0A:1B:2C:3D:4E:5F name=Somebody"; echo "12-26 10:00:01.000  1  1 I ContactsProvider: private"; sleep 0.1; done\n' | b logcat
printf '#!/bin/sh\n[ "$1" = sys.boot_completed ] && echo 1\n[ "$1" = ro.build.product ] && echo ABCDE12345678\n[ "$1" = ro.build.display.id ] && echo ABC.KOR.0123456789.V001\nexit 0\n' | b getprop
sed "s#^export PATH=.*#export PATH=$W/bin:/usr/bin:/bin#; s#^export LD_LIB.*##" $S/syslog.sh > $W/svc/syslog.sh; export K7_SD=$W/sys K7_SSTEP=1 K7_SSEG=2 K7_SMAX=12
export K7_SET=$SETF; : > $SETF; H() { $C/ | grep -q "문제 기록</b><span class=.\?$1.\?>$2"; }
rm -rf $W/car/2*; drive 20260301-080000 300 100; echo $W/car/20260301-080000 > $W/car/.current
L stop; L open 600 auto; up; $C/ > $W/page
ck "off at first: said so, no system log to fetch; what may be in it is told" '[ ! -e $W/sys ] && H t 꺼짐 && ! grep -q " + 시스템 로그" $W/page && grep -q "빠진 것이 있을 수 있으니" $W/page && [ "$($C/syslog.zip -o /dev/null -w "%{http_code}")" = 404 ]'
ck "the old addresses are gone; without the page's header: nothing" '[ "$(P /syslog/on)" = 405 ] && [ "$(P /delete-got)" = 405 ] && [ "$(curl -s --noproxy 127.0.0.1 -o /dev/null -w "%{http_code}" -X POST http://127.0.0.1:$PORT/set/tbt_record/1)" = 403 ] && [ ! -e $W/sys ] && [ ! -s $SETF ]'
SL="^$W/bin/sh $W/svc/syslog.sh$"
touch $W/nostart; ck "NEMESIS does not start it: saved, said so" '[ "$(P /set/tbt_record/1)" = 200 ] && grep -q "시스템 로그를 켜지 못했습니다" $W/ans && grep -q "주행 기록은 차 시동을 다시 건 뒤부터" $W/ans && [ "$(cat $SETF)" = tbt_record=1 ] && ! pgrep -f "$SL" >/dev/null'; rm $W/nostart
ck "turned on: the system log runs at once, the page says so" '[ "$(P /set/tbt_record/1)" = 200 ] && grep -q "시스템 로그를 남기기 시작했습니다. 주행 기록은 차 시동을 다시 건 뒤부터 남깁니다" $W/ans && sleep 1.5 && pgrep -f "$SL" >/dev/null && H "t f" 켜짐'
sleep 14; ls -l $W/sys | sed 's/^/   /' | tail -4
ck "full ones are packed, all together stay at the cap (and the one being written)" 'ls $W/sys/*.gz >/dev/null && [ $(ls $W/sys/*.log | wc -l) -le 2 ] && [ $(cat $W/sys/kor-* | wc -c) -le 18000 ]'
ck "nothing for others to read" '[ "$(find $W/sys -type f -perm /077 | wc -l)" = 0 ] && [ "$(stat -c %a $W/sys)" = 700 ]'
$C"/new.zip?t=sys1" -o $W/sys.zip -D $W/hdr; ck "one download has both: the drive and the system log, told as sent; the list of fetched drives has the drive alone" 'unzip -tq $W/sys.zip >/dev/null && unzip -l $W/sys.zip | grep -q "syslog/kor-1" && unzip -l $W/sys.zip | grep -q "20260301-080000/turns.txt" && grep -q "Korea-TBT-new-1-20260301" $W/hdr && is sys1 2 && [ "$(cut -d" " -f1 $W/car/.got)" = 20260301-080000 ]'
$C/ > $W/page; $C"/new.zip?t=sys2" -o $W/sys2.zip -D $W/hdr; ck "every drive fetched already: the system log alone, the page says so" 'grep -q "/new.zip.*>시스템 로그 [0-9.]* MB 받기<" $W/page && unzip -tq $W/sys2.zip >/dev/null && ! unzip -l $W/sys2.zip | grep -q turns.txt && unzip -l $W/sys2.zip | grep -q "syslog/kor-1" && grep -q "Korea-TBT-syslog-2" $W/hdr && $C"/sent?t=sys2" | grep -q "^2 .* 0$"'
newest() { ls $W/sys/kor-*.log | tail -1; }
soon() { for i in $(seq 20); do eval "$1" && return 0; sleep .2; done; return 1; } # 0.4.1 (approval 261): a file just begun is empty until the program runs; here one begins every 2 s
q=$(cat $W/sys/.seq); ck "deleted while it is on: it goes on in a new file" '[ "$(P /delete-all)" = 200 ] && sleep 2.5 && soon "[ -s \"\$(newest)\" ]" && [ $(cat $W/sys/.seq) -gt $q ]'
ck "the first line of a file: product and firmware, not masked (approval 183)" 'soon "[ \"\$(head -1 \"\$(newest)\")\" = \"Korea TBT system log package ABCDE12345678 / ABC.KOR.0123456789.V001\" ]"'
ck "one logcat runs" 'soon "[ \$(pgrep -f \"logcat -v threadtime .*K7TBTSYS\" | wc -l) = 1 ]"'
ck "masked, and only the chosen programs' lines" 'cat $W/sys/kor-*.log > $W/k; for g in $W/sys/kor-*.gz; do [ -f $g ] && zcat $g >> $W/k; done; grep -q "TccCarPlay: from \*\*\* name=\*\*\*" $W/k && grep -q "EPP-TBT: more" $W/k && ! grep -q "Somebody\|0A:1B\|private\|Contacts" $W/k'
ck "turned off: ends, no logcat left, the files stay" '[ "$(P /set/tbt_record/0)" = 200 ] && grep -q "주행 기록은 차 시동을 다시 건 뒤부터 남기지 않습니다" $W/ans && sleep 1.5 && ! pgrep -f "$SL" >/dev/null && ! pgrep -f K7TBTSYS >/dev/null && ls $W/sys/kor-* >/dev/null && H t 꺼짐'
ck "deleted: none left" '[ "$(P /delete-all)" = 200 ] && ! ls $W/sys/kor-* 2>/dev/null'
start() { K7_BOOT=$W/boot19 setsid $W/bin/sh $W/svc/syslog.sh </dev/null >/dev/null 2>&1 & sleep 1.8; }
halt() { pkill -f "$SL"; $W/bin/sh $W/svc/syslog.sh stop; sleep .2; }
: > $W/sys/.on; echo b0 > $W/sys/.starts; start; ck "a start of the car while it is off: nothing, also with the old switch of 0.3.4 left on" '! pgrep -f "$SL" >/dev/null && ! ls $W/sys/kor-* 2>/dev/null && [ ! -e $W/sys/.on ] && [ ! -e $W/sys/.starts ]'
printf 'x=1\ntbt_record=1\r\ntbt_record=0\n' > $SETF; miss=; for i in 1 2 3 4 5; do start; pgrep -f "$SL" >/dev/null || miss="$miss $i"; halt; done
ck "five starts with it on (the first line of the key counts): it ran in each, nothing turned it off" '[ -z "$miss" ] && ! pgrep -f K7TBTSYS >/dev/null && ls $W/sys/kor-* >/dev/null'
start; echo tbt_record=0 > $SETF; sleep 1.8; ck "the setting changed elsewhere: it ends by itself" '! pgrep -f "$SL" >/dev/null && ! pgrep -f K7TBTSYS >/dev/null'
mkdir -p $W/c2; cat > $W/c2/KorMask.java <<'X'
public class KorMask { public static void main(String[] a) { System.exit(3); } }
X
javac -d $W/c2 $W/c2/KorMask.java; cp $W/bin/app_process $W/ap; sed -i "s#-cp $W/c #-cp $W/c2:$W/c #" $W/bin/app_process
L stop; L open 60 auto; up; n=$(ls $W/sys | wc -l)
ck "the masking does not work: the drive record alone, told at once and on the page; no line kept" '[ "$(P /set/tbt_record/1)" = 200 ] && grep -q "가리기가 이 차에서 되지 않아 시스템 로그는 남기지 않습니다" $W/ans && grep -q tbt_record=1 $SETF && $C/ | grep -q "가리기가 이 차에서 되지 않아" && [ "$(cat $W/sys/.why)" = 3 ] && [ $(ls $W/sys | wc -l) = $n ]'
rm -f $W/sys/kor-*; K7_BOOT=$W/boot19 timeout 20 $W/bin/sh $W/svc/syslog.sh
ck "and at a start of the car: ends, nothing kept" '[ "$(cat $W/sys/.why)" = 3 ] && ! ls $W/sys/kor-* 2>/dev/null'
sed 's/System.exit(3)/System.exit(a[0].equals("check") ? 0 : 3)/' $W/c2/KorMask.java > $W/KorMask.java; javac -d $W/c2 $W/KorMask.java; K7_BOOT=$W/boot19 timeout 20 $W/bin/sh $W/svc/syslog.sh
ck "it stops working later: ends, the page has the reason, nothing kept" '[ "$(cat $W/sys/.why)" = 3 ] && [ "$(cat $W/sys/kor-* | wc -c)" = 0 ]'
cp $W/ap $W/bin/app_process
L stop; K7_JOPTS="$K7_JOPTS -Dk7.room=99999999999999"; L open 60 auto; up; ck "little room left in the car: neither, told at once and on the page (approval 257)" '[ "$(P /set/tbt_record/1)" = 200 ] && grep -q "저장 공간이 모자라 주행 기록과 시스템 로그를 남기지 않습니다" $W/ans && ! grep -q "뒤부터 남깁니다" $W/ans && [ $($C/ | grep -o "저장 공간이 모자라" | wc -l) = 1 ] && [ "$(cat $W/sys/.why)" = 4 ] && ! pgrep -f "$SL" >/dev/null'
echo 3 > $W/sys/.why; echo 4 > $W/car/.why; ck "the drive record's own word, when the system log has another reason" '$C/ | grep -q "저장 공간이 모자라 주행 기록을 남기지 않습니다" && $C/ | grep -q "가리기가 이 차에서"'; rm $W/car/.why
ck "turned off: the reason goes" '[ "$(P /set/tbt_record/0)" = 200 ] && [ ! -e $W/sys/.why ]'
unset K7_SET
L stop; unset K7_JOPTS

echo "-- 20. 1.0.0 (approval 274): by the clock again, whatever the gear; the note to stay in P while an update runs"
rm -f $W/all $W/car/.guiding; shut() { ! curl -s --noproxy '*' -m 2 -o /dev/null http://127.0.0.1:$PORT/; }
L open 420 auto; up; ck "after a guidance: 7 minutes, no word of P, nothing asked of the car" '$C/ | grep -q "약 7분 뒤 닫힙니다" && [ ! -e $W/car/.gear-p ] && [ ! -e $W/run/gear ]'
L close; gone; ck "a guidance starts: closed" 'shut && [ ! -d $W/run ] && fw | cmp -s - $W/before'
drive 20260122-120000 200000 1; L open 420 auto; up; curl -s --noproxy 127.0.0.1 --limit-rate 500k http://127.0.0.1:$PORT/d/20260122-120000.zip -o $W/big20.zip & CP=$!
sleep 3; L close; sleep 2.5; ck "a guidance starts while a drive is sent (this machine runs for $(cut -d. -f1 /proc/uptime) s, above 600 counts): no new visitors, the drive arrives whole" 'shut && [ "$(cat $W/run/state)" = finishing ] && wait $CP && unzip -tq $W/big20.zip >/dev/null'; gone
L open 70 auto; up; ck "the first link: its minute" '$C/ | grep -q "약 [12]분 뒤 닫힙니다"'; L stop
echo own > $W/own; out=$(L); up; ck "from the Manager: 5 minutes, every phone let in" 'echo "$out" | grep -q "5분 동안 엽니다" && ! echo "$out" | grep -q P단 && $C/ | grep -q "약 5분 뒤 닫힙니다" && d=$(( $(sed -n 2p $W/all) - $(cut -d. -f1 /proc/uptime) )) && [ $d -ge 290 ] && [ $d -le 300 ]'
L stop; export K7_SESSION=$W/ses K7_ASK=6; g 0; rm -f $W/answer; L open 420 auto; up
ck "the question has the note to stay in P, the phone's page too" '[ "$(send $U)" = 200 ] && grep -q "P단에 두세요" $W/body && sleep 1 && grep -q "nemesis_note 설치가 끝나고 다시 시작될 때까지 P단에 두세요" $W/am.log'
L stop; unset K7_SESSION K7_ASK; rm -f $W/own

echo "--"; cat $W/car/.wifi-log.txt | tail -25
echo "$ok ok, $bad failed"; [ $bad = 0 ]
