#!/bin/bash
# 1.6.6 recorder test (container only, as root): bash tests/rec/t.sh [record.sh]. Needs mksh (apt install mksh).
# record.sh puts /data/nemesis/bin first in PATH: the copy of it tested here takes a folder of this test in its place, for the stubs of
# logcat, am, nemesis, getprop and date (approval 178). Z: the stub logcat's wait, a length no other program has, so that only it is stopped.
B=/tmp/rt/bin; Z=1000.$$; export Z
mkdir -p $B
# 0.3.0 (approval 214): as the car's, it gives only the lines of the tags it is asked for (-s TAG:LEVEL ...)
cat > /tmp/rt/filter <<'X'
#!/bin/sh
exec awk -v want="$*" 'BEGIN { n = split(want, a, " "); for (i = 1; i <= n; i++) if (split(a[i], b, ":") == 2) lv[b[1]] = index("VDIWEFS", b[2]) }
    { t = substr($0, 20); l = substr(t, 1, 1); sub(/^.\//, "", t); sub(/ *\(.*/, "", t); if (t in lv && index("VDIWEF", l) >= lv[t]) { print; fflush() } }'
X
chmod 755 /tmp/rt/filter
printf '%s\n' '#!/bin/sh' '/tmp/rt/filter "$@" < "${RT_FEED:-/dev/null}"; sleep $Z >/dev/null 2>&1 </dev/null' > $B/logcat
printf '%s\n' '#!/bin/sh' 'for a; do case "$p" in TOAST_MESSAGE) echo "$a" >> /tmp/rt/toasts;; esac; p=${a##*.}; done' > $B/am
printf '%s\n' '#!/bin/sh' 'echo "nemesis $*" >> /tmp/rt/nemesis.log; [ "$1" = pkg-list ] && { echo "usb-handler|USB Handler|1|service|1.17.4|Runs NEMESIS packages and scripts from a USB stick.|"; echo "korea.tbt|Korea TBT|0|application,service|1.7.2|CarPlay directions on the cluster and HUD.|/data/nemesis/apps/korea.tbt/files/icon.png"; }; exit 0' > $B/nemesis
# 1.7.2: the wireless fetch's script as the recorder calls it (approval 66): its calls noted, "open" leaves the window's file as the real one does
printf '%s\n' '#!/bin/sh' 'echo "$*" >> /tmp/rt/logs.calls' 'case "$1" in open) mkdir -p /tmp/rt/lt; echo 1 > /tmp/rt/lt/$3;; close) rm -f /tmp/rt/lt/auto;; esac' > /tmp/rt/logs-stub
printf '%s\n' '#!/bin/sh' 'echo stub' > $B/getprop
printf '%s\n' '#!/bin/sh' 'if [ -n "$RT_DATE" ]; then echo "$RT_DATE"; else exec /usr/bin/date "$@"; fi' > $B/date
chmod 755 $B/logcat $B/am $B/nemesis $B/getprop $B/date
sed "s#/data/nemesis/bin#$B#g" "${1:-$(dirname "$0")/../../dev/package/svc/record.sh}" > /tmp/rt/record.sh; R=/tmp/rt/record.sh; grep -q "$B" $R || { echo "record.sh: no $B in its PATH"; exit 1; }
W=/tmp/rt/w; fails=0
SH=$(cd "$(dirname "$0")/../../dev/package/scripts" && pwd)/settings.sh # as the package has it; it runs by sh, which must be mksh here as well
printf '%s\n' '#!/bin/sh' 'exec mksh "$@"' > $B/sh; chmod 755 $B/sh
ok(){ if eval "$2"; then echo "  ok    $1"; else echo "  WRONG $1"; fails=$((fails+1)); fi; }
fresh(){ pkill -f "^sleep $Z\$" 2>/dev/null; rm -rf $W /tmp/rt/toasts /tmp/rt/nemesis.log /tmp/rt/logs.calls /tmp/rt/lt; : > /tmp/rt/logs.calls; mkdir -p $W/car $W/usb0 $W/usb1; echo tbt_record=1 > $W/settings; : > /tmp/rt/toasts; }
run(){ K7_CONF=${CONF:-$SH} K7_EPP=$W K7_SD=$W/syslog K7_LOGS=/tmp/rt/logs-stub K7_LT=/tmp/rt/lt K7_ANY=${ANY-1} K7_D=$W/car K7_SET=$W/settings K7_U="$W/usb0 $W/usb1" K7_STEP=${STEP:-1} K7_LOOPS=${LOOPS:-3} RT_FEED=$W/feed timeout 60 mksh $R; pkill -f "^sleep $Z\$" 2>/dev/null; }
line(){ echo "12-20 $1 I/$2(  100): $3"; }
# 1.7.2 (approval 68): a folder only once a guidance runs: the phone's state 1 first
nav(){ line $1 CarPlay_ "[ u ] onRouteGuidanceUpdate => mRouteGuidanceState $2"; }
own(){ line $1 EPP-TBT "guidance $2"; } # 0.3.0 (approval 195): our own line, the only one of the phone's guidance with the recorder off
mkdrive(){ # name, KB of turns.txt, age in minutes
  mkdir -p $W/car/$1; echo log > $W/car/$1/log.txt; head -c $(($2*1024)) /dev/zero | tr '\0' 'x' > $W/car/$1/turns.txt
  touch -d "-$3 minutes" $W/car/$1/log.txt $W/car/$1/turns.txt; }
ndirs(){ ls -d $W/car/*/ 2>/dev/null | wc -l; }

echo "-- 1. lines into the car, by drive; what is left out"
fresh
{ nav 10:00:00.500 1; line 10:00:01.000 EPP-TBT "turn 13 350"; line 10:00:02.000 CarPlay_ "[ u ] onRouteGuidanceUpdate => mDestinationName X"; line 10:00:02.500 CarPlay_ "[ u ] onRouteGuidanceUpdate => mCurrentRoadName Y";
  line 10:00:03.000 CarPlay_ "[ u ] onRouteGuidanceUpdate => mDistanceRemaing 1234"; line 10:00:04.000 CarPlay_ "[ u ] onRouteGuidanceUpdate => mEstimatedTime 1"; line 10:00:05.000 CarPlay_ "RouteGuidanceManeuverUpdate => a";
  line 10:00:06.000 CarPlay_ "something else"; line 10:45:00.000 EPP-MAP "answer 1"; line 10:45:01.000 EPP-STOCK "frame 2"; } > $W/feed
run
ok "two drives (45 min gap)" '[ $(ndirs) = 2 ]'
all=$(cat $W/car/*/turns.txt); echo "$all" | sed "s/^/     /"
ok "kept: the state, EPP-TBT, mDistanceRemaing, maneuver, EPP-MAP, EPP-STOCK" '[ $(echo "$all" | wc -l) = 6 ]'
ok "left out: destination, road name, time, other" '! echo "$all" | grep -q "mDestinationName\|mCurrentRoadName\|mEstimatedTime\|something"'
ok "log.txt has the package list" 'grep -q "^korea.tbt|" $W/car/*/log.txt'
ok ".current names the folder being written" '[ -d "$(cat $W/car/.current)" ]'
ok "no USB: no toast" '[ ! -s /tmp/rt/toasts ]'

echo "-- 2. at most 16 drives: the oldest written go"
fresh; for i in $(seq 1 20); do mkdrive 20261201-0000$(printf %02d $i) 1 $((1000-i)); done
{ nav 10:00:00.500 1; line 10:00:01.000 EPP-TBT "turn"; } > $W/feed; run
ok "16 left" '[ $(ndirs) = 16 ]'
ok "the 5 oldest gone (01..05), 06 stays" '[ ! -e $W/car/20261201-000001 ] && [ ! -e $W/car/20261201-000005 ] && [ -e $W/car/20261201-000006 ]'

echo "-- 3. 150 MB at most (1.7.2, approval 70; 100 MB until 1.7.1.1)"
fresh; for i in $(seq 1 8); do mkdrive 20261201-0000$(printf %02d $i) 20000 $((1000-i)); done   # 8 x 20 MB = 160 MB
{ nav 10:00:00.500 1; line 10:00:01.000 EPP-TBT "turn"; } > $W/feed; run
tot=$(du -sk --apparent-size $W/car | cut -f1)
ok "under 150 MB after the new drive ($tot KB)" '[ $tot -le 153700 ]'
ok "the oldest gone (one is enough: 7 x 20,000 KB fit), the rest stay" '[ ! -e $W/car/20261201-000001 ] && [ -e $W/car/20261201-000002 ] && [ $(ndirs) = 8 ]'

echo "-- 4. the car's clock at 2015: names say old, the times written say new"
fresh; for i in $(seq 1 16); do mkdrive 20261210-0000$(printf %02d $i) 1 $((2000-i)); done
mkdrive 20150101-000010 1 5      # written 5 minutes ago with the clock at 2015
{ nav 10:00:00.500 1; line 10:00:01.000 EPP-TBT "turn"; } > $W/feed; RT_DATE=20150101-000020 run
ok "16 left" '[ $(ndirs) = 16 ]'
ok "the 2015-named drive written 5 min ago stays" '[ -e $W/car/20150101-000010 ]'
ok "the new 2015-named drive stays" '[ -e $W/car/20150101-000020 ]'
ok "the oldest written (2026-12-10 ..01, ..02) go" '[ ! -e $W/car/20261210-000001 ] && [ ! -e $W/car/20261210-000002 ] && [ -e $W/car/20261210-000003 ]'

echo "-- 5. USB: copy, check the size, then out of the car but the newest"
fresh; mkdrive 20261218-100000 5 3000; mkdrive 20261219-100000 7 2000; mkdrive 20261219-200000 3 1000
mkdir $W/usb1/Korea-TBT; : > $W/feed; LOOPS=2 run
ok "USB has all three" '[ -s $W/usb1/Korea-TBT/20261218-100000/turns.txt ] && [ -s $W/usb1/Korea-TBT/20261219-100000/turns.txt ] && [ -s $W/usb1/Korea-TBT/20261219-200000/turns.txt ]'
ok "same bytes" 'cmp -s $W/car/20261219-200000/turns.txt $W/usb1/Korea-TBT/20261219-200000/turns.txt'
ok "car keeps only the newest" '[ $(ndirs) = 1 ] && [ -e $W/car/20261219-200000 ]'
ok "no .part left" '! ls $W/usb1/Korea-TBT/*/*.part 2>/dev/null'
ok "toast: 3 moved" 'grep -q "주행 기록 3개를 USB로 옮겼습니다" /tmp/rt/toasts'
echo "   toasts: $(tr '\n' '|' < /tmp/rt/toasts)"
echo "-- 5b. plugged again after a new drive: the old newest goes too, the new one copied and kept"
: > /tmp/rt/toasts; head -c 2048 /dev/zero >> $W/car/20261219-200000/turns.txt; touch -d '-500 minutes' $W/car/20261219-200000/*; rm -f $W/car/.current
mkdrive 20261220-090000 4 1; LOOPS=2 run
ok "the grown one copied whole" 'cmp -s $W/car/20261219-200000/turns.txt $W/usb1/Korea-TBT/20261219-200000/turns.txt 2>/dev/null || [ ! -e $W/car/20261219-200000 ]'
ok "car keeps only the new newest" '[ $(ndirs) = 1 ] && [ -e $W/car/20261220-090000 ] && [ -s $W/usb1/Korea-TBT/20261220-090000/turns.txt ]'
echo "   toasts: $(tr '\n' '|' < /tmp/rt/toasts)"

echo "-- 5c. 0.0.2 (approval 157): the folder of the K7 edition is taken too; with both, Korea-TBT"
fresh; mkdrive 20261218-100000 5 3000; mkdrive 20261219-200000 3 1000; mkdir $W/usb0/K7-TBT $W/usb1/K7-TBT $W/usb1/Korea-TBT; : > $W/feed; LOOPS=2 run
ok "K7-TBT alone" '[ -s $W/usb0/K7-TBT/20261218-100000/turns.txt ] && [ ! -e $W/usb0/Korea-TBT ]'
ok "both: into Korea-TBT" '[ -s $W/usb1/Korea-TBT/20261219-200000/turns.txt ] && [ -z "$(ls $W/usb1/K7-TBT)" ]'
fresh; mkdrive 20261218-100000 5 3000; mkdir $W/usb0/Other; LOOPS=2 run
ok "neither: nothing copied, no toast" '[ -z "$(ls $W/usb0/Other)" ] && [ ! -s /tmp/rt/toasts ] && [ $(ndirs) = 1 ]'

echo "-- 6. USB that does not take it: nothing leaves the car"
fresh; mkdrive 20261218-100000 5 3000; mkdrive 20261219-100000 7 2000; mkdrive 20261219-200000 3 1000
mkdir $W/usb0/Korea-TBT; echo x > $W/usb0/Korea-TBT/20261219-100000   # a file where the folder should be
: > $W/feed; LOOPS=2 run
ok "all three still in the car" '[ $(ndirs) = 3 ]'
ok "toast: could not move" 'grep -q "다 옮기지 못했습니다" /tmp/rt/toasts'

echo "-- 7. a drive that will not go: the clean-up ends, the record goes on"
fresh; for i in $(seq 1 17); do mkdrive 20261201-0000$(printf %02d $i) 1 $((1000-i)); done
cat > /tmp/rt/rmstub <<'X'
#!/bin/sh
for a; do case "$a" in *20261201-000001*) exit 1;; esac; done
exec /bin/rm "$@"
X
chmod 755 /tmp/rt/rmstub; cp /tmp/rt/rmstub $B/rm
{ nav 10:00:00.500 1; line 10:00:01.000 EPP-TBT "turn"; } > $W/feed; run; rm -f $B/rm
ok "ends (no endless loop), the new drive recorded" '[ -s "$(cat $W/car/.current)/turns.txt" ]'
ok "the stuck one stays" '[ -e $W/car/20261201-000001 ]'

echo "-- 8. Korea TBT 0.0.1 (approvals 133, 135): the recorder off, also without a line: it only watches"
for x in tbt_record=0 other=1; do
fresh; echo $x > $W/settings; echo boot-abc > /tmp/rt/boot
{ line 09:59:59.000 EPP-MAP "ready"; own 10:00:00.500 1; nav 10:00:00.510 1; line 10:00:01.000 EPP-TBT "turn"; line 10:00:02.000 EPP-MAP "track 1.234567 2.345678 h 90 kmh 42"; } > $W/feed; K7_BOOT=/tmp/rt/boot run
ok "$x: no drive, nothing of the lines in any file" '[ $(ndirs) = 0 ] && ! grep -rqs "turn\|track\|1.234567" $W/car'
ok "$x: whether a guidance runs and the map is read is known" '[ "$(sed -n 2p $W/car/.guiding)" = 1 ] && [ "$(sed -n 2p $W/car/.map-state)" = ready ]'
nav 10:04:00.000 0 >> $W/feed; : > /tmp/rt/logs.calls; K7_BOOT=/tmp/rt/boot run
ok "$x: the phone app's own lines are not asked for (approval 195)" '[ ! -s /tmp/rt/logs.calls ] && [ "$(sed -n 2p $W/car/.guiding)" = 1 ]'
own 10:05:00.000 0 >> $W/feed; K7_BOOT=/tmp/rt/boot run
ok "$x: the page opens when it ends" '[ "$(cat /tmp/rt/logs.calls)" = "open 420 auto" ]'
ok "$x: the service goes on" '! grep -q "service stop" /tmp/rt/nemesis.log'
done
fresh; echo tbt_record=0 > $W/settings; mkdrive 20261201-000001 2 600; mkdrive 20261202-000001 2 500; echo $W/car/20261202-000001 > $W/car/.current; mkdir $W/usb1/Korea-TBT; : > $W/feed; LOOPS=2 run
ok "what an earlier time left goes to the USB, the newest too" '[ $(ndirs) = 0 ] && [ -s $W/usb1/Korea-TBT/20261201-000001/turns.txt ] && [ -s $W/usb1/Korea-TBT/20261202-000001/turns.txt ]'

fresh; echo tbt_record=0 > $W/settings; { line 10:00:00.000 EPP-TBT "aa guidance 1"; own 10:00:05.000 1; own 10:09:00.000 0; } > $W/feed; K7_BOOT=/tmp/rt/boot run
ok "the recorder off, CarPlay after an Android Auto that went without a word: its end is the end" '[ "$(sed -n 2p $W/car/.guiding)" = 0 ] && [ "$(cat /tmp/rt/logs.calls)" = "open 420 auto" ]'
fresh; { nav 10:00:00.000 1; own 10:00:00.010 1; line 10:00:01.000 EPP-TBT "turn 3"; own 10:04:00.000 0; line 10:04:01.000 EPP-TBT "turn 4"; } > $W/feed; K7_BOOT=/tmp/rt/boot run
ok "the recorder on: the phone app's lines count as before, ours are only kept" '[ "$(sed -n 2p $W/car/.guiding)" = 1 ] && [ $(cat $W/car/*/turns.txt | wc -l) = 5 ]'

echo "-- 8b. Android Auto's guidance (approval 147)"
fresh; { line 10:00:00.000 EPP-TBT "aa guidance 1"; line 10:00:01.000 EPP-TBT "turn 5"; line 10:09:00.000 EPP-TBT "aa guidance 0"; } > $W/feed; K7_BOOT=/tmp/rt/boot run
ok "a folder, and the page when it ends" '[ $(ndirs) = 1 ] && [ $(cat $W/car/*/turns.txt | wc -l) = 3 ] && [ "$(cat /tmp/rt/logs.calls)" = "open 420 auto" ]'
fresh; { line 10:00:00.000 EPP-TBT "aa guidance 1"; line 10:00:01.000 EPP-STOCK "turn display 8 dir 0"; } > $W/feed; K7_BOOT=/tmp/rt/boot run
ok "the car's own compass meanwhile does not end it" '[ "$(sed -n 2p $W/car/.guiding)" = 1 ] && [ ! -s /tmp/rt/logs.calls ]'

echo "-- 9. an older version's leftovers: plain drives, moved like the rest"
fresh; mkdrive 20261217-080000 2 5000; mkdir $W/car/20261217-090000; echo log > $W/car/20261217-090000/log.txt   # no turns.txt
mkdrive 20261220-100000 1 1; echo $W/car/20261220-100000 > $W/car/.current
mkdir $W/usb0/Korea-TBT; : > $W/feed; LOOPS=2 run
ok "the old drive moved and gone from the car" '[ -s $W/usb0/Korea-TBT/20261217-080000/turns.txt ] && [ ! -e $W/car/20261217-080000 ]'
echo "   left in car: $(ls $W/car | tr '\n' ' ')"
echo "-- 10. 1.7.1 (approval 58): summary.txt of the drive, counted as the lines come; copied to the USB"
fresh
{ nav 10:00:00.500 1
  line 10:00:01.000 EPP-TBT "turn 3 type 2 side 0 junction 0 exit 0 state 1 -> 70 / 70 streets 0 dir 0 bar 0 remain 800"
  line 10:00:02.000 EPP-TBT "turn 3 type 2 side 0 junction 0 exit 0 state 1 -> 70 / 13 streets 0 dir 24 bar 90 remain 300 at 1.234567 2.345678"
  line 10:00:03.000 EPP-MAP "lookups 20 took 300 ms, most 700 ms, far 2 took 500 ms, most 650 ms"
  line 10:00:04.000 EPP-MAP "lookups 10 took 600 ms, most 900 ms"
  line 10:00:05.000 EPP-TBT "turn 4 type 13 side 0 junction 0 exit 0 state 1 -> 71 / 71 streets 0 dir 0 bar 0 remain 900"
  line 10:00:06.000 EPP-TBT "jump short 71 9 71 900 ms turn 4 at 1.2 2.3"
  line 10:00:07.000 EPP-TBT "compass 12400 ms"
  line 10:00:08.000 EPP-TBT "compass 1100 ms"
  line 10:00:09.000 EPP-MAP "lookup error IllegalStateException 1"
  line 10:00:10.000 EPP-TBT "turn 4 type 13 side 0 junction 0 exit 0 state 1 -> 71 / 71 streets 0 dir 0 bar 0 remain 800"
  line 10:00:11.000 EPP-TBT "turn 5 type 2 side 0 junction 0 exit 0 state 1 -> 70 / 70 streets 0 dir 0 bar 0 remain 700"
  line 10:00:11.100 EPP-MAP "check turn 3 arrow 90 car 95 right"; line 10:00:11.200 EPP-MAP "check turn 4 arrow -90 car -80 right"
  line 10:00:11.300 EPP-MAP "check turn 5 arrow 90 car 10 different"; line 10:00:11.400 EPP-MAP "check turn 6 arrow 90 car 135 not known: the road bends"; line 10:00:11.500 EPP-MAP "check turn 7 arrow -90 car 88 left the route"
  line 10:00:12.000 EPP-MAP "track 1.234567 2.345678 h 90 kmh 42 engine 41.8"; } > $W/feed
mkdir $W/usb1/Korea-TBT; STEP=2 LOOPS=2 run
S=$(ls -d $W/car/*/ | head -1)summary.txt; cat $S 2>/dev/null | sed "s/^/     /"
ok "version from the package list's version field (1.7.2, approval 71)" 'grep -qx "version 1.7.2" $S'
ok "turns 3 (3, 4, 5)" 'grep -qx "turns 3" $S'
ok "lookups 30, mean (20x300+10x600)/30 = 400, most 900" 'grep -qx "lookups 30 mean 400 ms most 900 ms" $S'
ok "map errors 1" 'grep -qx "map errors 1" $S'
ok "compass 13.5 s -> 14 s" 'grep -qx "compass 14 s" $S'
ok "jumps 1" 'grep -qx "jumps 1" $S'
ok "0.3.0 (approval 216) the turns driven, by how they went" 'grep -qx "turns driven as shown 2 different 1 left the route 1 not known 1" $S'
ok "the track line kept" 'grep -q "track 1.234567 2.345678" $W/car/*/turns.txt'
ok "summary.txt on the USB" 'cmp -s $S $W/usb1/Korea-TBT/$(basename $(dirname $S))/summary.txt'

echo "-- 11. 1.7.2 (approval 68): no folder without a guidance; the lines just before it go into its folder"
fresh
{ line 09:00:01.000 EPP-STOCK "bar receiver on"; line 09:00:01.100 EPP-STOCK "turn display 8 streets 0 dir 6 combi 0 unit 0 bar 15 dist 0.0"
  line 09:00:02.000 EPP-STOCK "turn display 9 streets 65535 dir 0 combi 15 unit 15 bar 15 dist 65535.15"
  line 09:00:04.000 EPP-STOCK "turn display 8 streets 0 dir 6 combi 0 unit 0 bar 15 dist 0.0"
  for i in $(seq 1 60); do line 09:01:$(printf %02d $((i % 60))).$(printf %03d $i) EPP-STOCK "camera all car $i"; done; } > $W/feed
run
ok "ignition, the search picture 9 for 2 s, driving without a guidance: no folder" '[ $(ndirs) = 0 ]'
{ nav 09:03:00.000 0; nav 09:03:00.010 1; line 09:03:01.000 EPP-TBT "turn 3 type 2 remain 800"; } >> $W/feed
run
T=$(ls -d $W/car/*/ 2>/dev/null | head -1)turns.txt
ok "the phone's guidance starts: one folder" '[ $(ndirs) = 1 ]'
ok "the last 40 lines from before it, then its own 2" '[ $(wc -l < $T) = 42 ] && head -1 $T | grep -q "camera all car 22$" && tail -2 $T | head -1 | grep -q "State 1"'
echo "   first: $(head -1 $T)"; echo "   last:  $(tail -1 $T)"
fresh
{ line 09:00:01.000 EPP-STOCK "turn display 8 streets 0 dir 6 combi 0 unit 0 bar 15 dist 0.0"; line 09:00:03.000 EPP-STOCK "turn display 2 streets 0 dir 3 combi 0 unit 0 bar 15 dist 0.0"
  line 09:00:20.000 EPP-STOCK "turn display 13 streets 2056 dir 9 combi 0 unit 0 bar 1 dist 40.0"; } > $W/feed
run
ok "the car's own guidance (picture 2, then 13): a folder with all 3 lines" '[ $(ndirs) = 1 ] && [ $(cat $W/car/*/turns.txt | wc -l) = 3 ]'
ok "no wireless window yet (nothing ended)" '[ ! -s /tmp/rt/logs.calls ]'

echo "-- 12. 1.7.2 (approval 69): a full folder goes on in the next one at once while the guidance runs; the limit is 150,000"
fresh; sed 's/^MAXLINES=150000 /MAXLINES=50 /' $R > /tmp/rt/rec50.sh; grep -q '^MAXLINES=50 ' /tmp/rt/rec50.sh || echo "  WRONG no MAXLINES line"
{ nav 10:00:00.000 1; for i in $(seq 1 120); do line 10:00:01.$(printf %03d $i) EPP-TBT "line $i"; done; } > $W/feed
R0=$R; R=/tmp/rt/rec50.sh; run; R=$R0
ok "121 lines with 50 a folder: 3 folders, none lost" '[ $(ndirs) = 3 ] && [ $(cat $W/car/*/turns.txt | wc -l) = 121 ]'
ok "MAXLINES=150000 and MAXKB=153600 in the script" 'grep -q "^MAXLINES=150000 " $R && grep -q "^MAXKB=153600 " $R'

echo "-- 13. 1.7.2 (approval 66): the wireless fetch opens 420 s when the guidance ends, closes when one starts"
fresh
{ nav 10:00:00.000 0; nav 10:00:00.010 1; line 10:00:01.000 EPP-TBT "turn 3"; nav 10:05:00.000 0; } > $W/feed; run
ok "the start's 0 before 1 opens nothing; the end opens: one call" '[ "$(cat /tmp/rt/logs.calls)" = "open 420 auto" ]'
{ nav 10:05:30.000 1; } >> $W/feed; : > /tmp/rt/logs.calls; rm -rf /tmp/rt/lt; run
ok "the whole feed again (0, 1, 0, 1): opened, then closed by the new guidance" '[ "$(tr "\n" "|" < /tmp/rt/logs.calls)" = "open 420 auto|close|" ]'
fresh
{ line 11:00:00.000 EPP-STOCK "turn display 2 streets 0 dir 3 combi 0 unit 0 bar 15 dist 0.0"; line 11:00:20.000 EPP-STOCK "turn display 13 streets 2056 dir 9 combi 0 unit 0 bar 1 dist 40.0"
  line 11:01:00.000 EPP-STOCK "turn display 9 streets 65535 dir 0 combi 15 unit 15 bar 15 dist 65535.15"; line 11:01:03.000 EPP-STOCK "turn display 13 streets 2056 dir 9 combi 0 unit 0 bar 1 dist 40.0"; } > $W/feed; run
ok "the car's own guidance, a search (9) between: nothing opened" '[ ! -s /tmp/rt/logs.calls ]'
line 11:09:00.000 EPP-STOCK "turn display 8 streets 0 dir 6 combi 0 unit 0 bar 15 dist 0.0" >> $W/feed; run
ok "its picture goes to the compass 8: opened" '[ "$(cat /tmp/rt/logs.calls)" = "open 420 auto" ]'
fresh
{ nav 10:00:00.010 1; line 10:00:20.000 EPP-STOCK "turn display 8 streets 0 dir 6 combi 0 unit 0 bar 15 dist 0.0"; line 10:00:30.000 EPP-STOCK "turn display 8 streets 0 dir 9 combi 0 unit 0 bar 15 dist 0.0"; } > $W/feed; run
ok "the stock's compass while the phone guides: nothing opened" '[ ! -s /tmp/rt/logs.calls ]'
fresh; { nav 10:00:00.010 1; nav 10:05:00.000 0; } > $W/feed; ANY= run
ok "lines of logcat's buffer from before (not the clock's minute): nothing opened" '[ ! -s /tmp/rt/logs.calls ]'
fresh; h=$(/usr/bin/date +%H:%M); { nav $h:00.010 1; nav $h:01.000 0; } > $W/feed; ANY= run
ok "a line of this minute: opened" '[ "$(cat /tmp/rt/logs.calls)" = "open 420 auto" ]'
fresh; { nav 10:00:00.010 1; line 10:00:01.000 EPP-LOGS "window open auto 420 s"; line 10:00:02.000 EPP-STOCK "car lanes f10302 phone 1"; } > $W/feed; run
ok "the fetch's own lines (EPP-LOGS) and the car's lanes (approval 65) are kept" 'grep -q "EPP-LOGS" $W/car/*/turns.txt && grep -q "car lanes f10302" $W/car/*/turns.txt'
fresh; mkdrive 20261219-100000 7 2000; mkdrive 20261219-200000 3 1000; echo "12-22 window" > $W/car/.wifi-log.txt
mkdir $W/usb1/Korea-TBT; : > $W/feed; LOOPS=2 run
ok "the fetch's notes go to the USB with the drives" 'grep -q window $W/usb1/Korea-TBT/wifi-log.txt'
K7_LOGS=/tmp/rt/logs-stub K7_D=$W/car mksh $R stop
ok "record.sh stop ends the fetch too" 'grep -qx stop /tmp/rt/logs.calls'

echo "-- 14. 1.7.2.1 (approvals 74, 75): the map helper's start lines head the folder; an old start does not close the window"
fresh
{ line 09:00:01.000 EPP-MAP "ready, enlarged pictures off: the app died with them before"
  for i in $(seq 1 60); do line 09:01:$(printf %02d $((i % 60))).$(printf %03d $i) EPP-STOCK "camera all car $i"; done
  line 09:02:00.000 EPP-MAP "stopped: test"; for i in $(seq 61 110); do line 09:02:01.$(printf %03d $i) EPP-STOCK "camera all car $i"; done
  nav 09:03:00.010 1; line 09:03:01.000 EPP-TBT "turn 3 type 2 remain 800"; } > $W/feed
run
T=$(ls -d $W/car/*/ 2>/dev/null | head -1)turns.txt
ok "ready and stopped first, then the last 40 lines, then the guidance's 2: 44 lines" '[ $(wc -l < $T) = 44 ] && sed -n 1p $T | grep -q "): ready, enlarged" && sed -n 2p $T | grep -q "): stopped: test" && sed -n 3p $T | grep -q "camera all car 71$"'
ok "each once; the stopped line counted in the summary" '[ $(grep -c "): ready" $T) = 1 ] && [ $(grep -c "stopped: test" $T) = 1 ] && grep -qx "map errors 1" ${T%turns.txt}summary.txt'
fresh
{ nav 10:00:00.010 1; line 10:00:01.000 EPP-MAP "ready"; line 10:00:02.000 EPP-TBT "turn 3"; } > $W/feed; run
ok "with the folder open the line stays where it came" '[ "$(sed -n 2p $W/car/*/turns.txt | grep -c "): ready")" = 1 ] && [ $(cat $W/car/*/turns.txt | wc -l) = 3 ]'
fresh; mkdir -p /tmp/rt/lt; echo 1 > /tmp/rt/lt/auto; { nav 10:00:00.000 0; nav 10:00:00.010 1; } > $W/feed; ANY= run
ok "an old start from logcat's buffer: the open window is not closed" '[ ! -s /tmp/rt/logs.calls ] && [ -e /tmp/rt/lt/auto ]'
fresh; mkdir -p /tmp/rt/lt; echo 1 > /tmp/rt/lt/auto; h=$(/usr/bin/date +%H:%M); { nav $h:00.000 0; nav $h:00.010 1; } > $W/feed; ANY= run
ok "a start of this minute closes it" '[ "$(cat /tmp/rt/logs.calls)" = close ]'

echo "-- 15. 1.7.3 (approval 80): the map helper's last line about itself with the boot id, for the wireless fetch's page"
fresh; echo boot-abc > /tmp/rt/boot
{ line 09:00:01.000 EPP-MAP "ready, enlarged pictures off: the app died with them before"; line 09:00:02.000 EPP-MAP "road type 5 link 0"; } > $W/feed
K7_BOOT=/tmp/rt/boot run
ok "ready line kept, before any guidance; no drive folder" '[ "$(sed -n 1p $W/car/.map-state)" = boot-abc ] && [ "$(sed -n 2p $W/car/.map-state)" = "ready, enlarged pictures off: the app died with them before" ] && [ $(ndirs) = 0 ] && [ $(wc -l < $W/car/.map-state) = 2 ]'
fresh
{ line 09:00:01.000 EPP-MAP "ready"; nav 09:00:02.000 1; line 09:00:03.000 EPP-MAP "lookup error IllegalStateException 3"; echo "12-20 09:00:04.000 W/EPP-MAP (  100): stopped: error IllegalStateException 3 in a row"; line 09:00:05.000 EPP-TBT "turn 3"; } > $W/feed
K7_BOOT=/tmp/rt/boot run
ok "a later stopped line (during a guidance) takes its place; the lines themselves as before" '[ "$(sed -n 2p $W/car/.map-state)" = "stopped: error IllegalStateException 3 in a row" ] && [ $(cat $W/car/*/turns.txt | wc -l) = 5 ]'
# 1.0.99 (approval 302): the package's map going on alone is a third line; a new state line, or the package's map going off, takes it away
fresh; { echo "12-20 09:00:01.000 W/EPP-MAP (  100): stopped: other map engine 0123"; line 09:00:01.010 EPP-MAP "osm: goes on alone"; } > $W/feed; K7_BOOT=/tmp/rt/boot run
ok "302 stopped, and the package's map goes on alone: a third line says so" '[ "$(sed -n 2p $W/car/.map-state)" = "stopped: other map engine 0123" ] && [ "$(sed -n 3p $W/car/.map-state)" = "osm alone" ] && [ $(wc -l < $W/car/.map-state) = 3 ]'
fresh; { echo "12-20 09:00:01.000 W/EPP-MAP (  100): stopped: other map engine 0123"; line 09:00:01.010 EPP-MAP "osm: goes on alone"; echo "12-20 09:00:09.000 W/EPP-MAP (  100): osm: off, IOException at X.java:1"; } > $W/feed; K7_BOOT=/tmp/rt/boot run
ok "302 the package's map gives up later: the third line goes, the state stays" '[ "$(sed -n 2p $W/car/.map-state)" = "stopped: other map engine 0123" ] && [ $(wc -l < $W/car/.map-state) = 2 ]'
fresh; { echo "12-20 09:00:01.000 W/EPP-MAP (  100): stopped: other map engine 0123"; line 09:00:01.010 EPP-MAP "osm: goes on alone"; line 09:01:00.000 EPP-MAP "ready"; } > $W/feed; K7_BOOT=/tmp/rt/boot run
ok "302 a new line of the map's state (the app started again): without the third line" '[ "$(sed -n 2p $W/car/.map-state)" = ready ] && [ $(wc -l < $W/car/.map-state) = 2 ]'
fresh; { line 09:00:01.000 EPP-MAP "ready"; line 09:00:05.000 EPP-MAP "osm: ready, map of 20261201"; echo "12-20 09:00:09.000 W/EPP-MAP (  100): osm: off, IOException at X.java:1"; } > $W/feed; K7_BOOT=/tmp/rt/boot run
ok "302 the car's map is read, the package's only helps: two lines as before" '[ "$(sed -n 2p $W/car/.map-state)" = ready ] && [ $(wc -l < $W/car/.map-state) = 2 ]'
fresh; { line 09:00:01.010 EPP-MAP "osm: goes on alone"; } > $W/feed; K7_BOOT=/tmp/rt/boot run
ok "302 that line without a state on file: no file" '[ ! -e $W/car/.map-state ]'
fresh; { line 09:00:01.000 EPP-MAP "off by switch"; } > $W/feed; K7_BOOT=/tmp/rt/boot run
ok "off by switch" '[ "$(sed -n 2p $W/car/.map-state)" = "off by switch" ]'
fresh; { line 09:00:01.000 EPP-MAP "road type 5 link 0"; nav 09:00:02.000 1; line 09:00:03.000 EPP-TBT "turn 3"; } > $W/feed; K7_BOOT=/tmp/rt/boot run
ok "no such line: no file" '[ ! -e $W/car/.map-state ]'
fresh; mkdrive 20261201-000000 10 600; mkdrive 20261202-000000 10 500; printf 'boot-abc\nready\n' > $W/car/.map-state; mkdir -p $W/usb0/Korea-TBT; : > $W/feed; LOOPS=2 run
ok "the USB move leaves it alone (not a drive)" '[ -f $W/car/.map-state ] && [ ! -e $W/usb0/Korea-TBT/.map-state ] && [ -d $W/usb0/Korea-TBT/20261201-000000 ]'

echo "-- 1.7.4 (approval 83): .guiding, whether a guidance runs, for the wireless update"
B1() { K7_BOOT=/tmp/rt/boot run; }; G() { echo "$(sed -n 1p $W/car/.guiding) $(sed -n 2p $W/car/.guiding)"; }
fresh; : > $W/feed; B1; ok "no guidance in this start of the car: 0, before any line" '[ "$(G)" = "boot-abc 0" ] && [ $(ndirs) = 0 ]'
fresh; { nav 09:00:02.000 1; line 09:00:03.000 EPP-TBT "turn 3"; } > $W/feed; B1; ok "the phone's guidance runs: 1" '[ "$(G)" = "boot-abc 1" ]'
: > $W/feed; B1; ok "the recorder started again in the same start of the car: still 1" '[ "$(G)" = "boot-abc 1" ]'
{ nav 09:05:02.000 0; } > $W/feed; B1; ok "its end as the first line after that: 0" '[ "$(G)" = "boot-abc 0" ]'
fresh; { nav 09:00:02.000 1; nav 09:10:00.000 0; } > $W/feed; B1; ok "started and ended: 0" '[ "$(G)" = "boot-abc 0" ]'
fresh; { line 09:00:02.000 EPP-STOCK "turn display 13 dir 1"; } > $W/feed; B1; ok "the car's own guidance: 1" '[ "$(G)" = "boot-abc 1" ]'
{ line 09:20:02.000 EPP-STOCK "turn display 8 dir 0"; } > $W/feed; B1; ok "the car's own compass: 0" '[ "$(G)" = "boot-abc 0" ]'
fresh; mkdir -p $W/car; printf 'boot-old\n1\n' > $W/car/.guiding; : > $W/feed; B1; ok "a 1 from another start of the car (ignition off while guiding): 0" '[ "$(G)" = "boot-abc 0" ]'
fresh; echo "tbt_record=0" > $W/settings; : > $W/feed; B1; ok "the recorder off: known all the same" '[ "$(G)" = "boot-abc 0" ]'

echo "-- 1.7.8 (approval 101): the first wireless CarPlay link of this start of the car opens the wireless fetch for 1 minute, once"
N=/tmp/rt/tbt-now; B2() { K7_NOW=$N K7_BOOT=/tmp/rt/boot run; }; now() { printf '%s\n100\nAA:BB:CC:DD:EE:FF\nphone\n' $1 > $N; }; calls() { cat /tmp/rt/logs.calls | tr '\n' ' '; }
fresh; rm -f $N; : > $W/feed; B2; ok "no link: nothing opened, nothing noted" '[ -z "$(calls)" ] && [ ! -e $W/car/.first-link ]'
now boot-old; B2; ok "the note of a link of another start of the car: nothing" '[ -z "$(calls)" ] && [ ! -e $W/car/.first-link ]'
now boot-abc; LOOPS=5 B2; ok "the link: opened once, 70 s" '[ "$(calls)" = "open 70 auto " ] && [ "$(cat $W/car/.first-link)" = boot-abc ]'
: > /tmp/rt/logs.calls; rm -f $N; B2; now boot-abc; B2; ok "gone and there again, the service started again: not opened again" '[ -z "$(calls)" ]'
echo boot-next > /tmp/rt/boot; now boot-next; B2; ok "the next start of the car: opened again" '[ "$(calls)" = "open 70 auto " ]'; echo boot-abc > /tmp/rt/boot
fresh; now boot-abc; { nav 09:00:02.000 1; line 09:00:03.000 EPP-TBT "turn 3"; } > $W/feed; B2; ok "a guidance runs already: not opened, and not later" '[ -z "$(calls)" ] && [ "$(cat $W/car/.first-link)" = boot-abc ]'
fresh; rm -f $N; ( sleep 2.5; now boot-abc ) & : > $W/feed; LOOPS=6 B2; ok "the link comes while the service runs: opened" '[ "$(calls)" = "open 70 auto " ]'
fresh; now boot-abc; { nav 09:00:02.000 1; nav 09:10:00.000 0; } > $W/feed; B2; ok "a guidance that has ended: its own 7 minutes and this one" 'calls | grep -q "open 420 auto" && calls | grep -q "open 70 auto"'
fresh; now boot-abc; echo tbt_record=0 > $W/settings; : > $W/feed; B2; ok "the recorder off: opened all the same" '[ "$(calls)" = "open 70 auto " ]'
rm -f $N

echo "-- 0.4.0 (approval 246): the system log goes to the USB with the drives"
sys(){ mkdir -p $W/syslog; for i in 1 2; do head -c 3000 /dev/urandom > $W/syslog/kor-10000$i.log.gz; done; echo "line $1" > $W/syslog/kor-100003.log; echo 100003 > $W/syslog/.seq; echo 3 > $W/syslog/.why; echo x > $W/syslog/sys-100001.log; }
U=$W/usb0/Korea-TBT
fresh; mkdrive 20261201-000000 10 600; mkdrive 20261202-000000 10 500; sys a; cp $W/syslog/kor-100001.log.gz /tmp/rt/k1; mkdir -p $U; : > $W/feed; LOOPS=2 run
ok "copied into syslog/, the same bytes; the masked files alone" 'cmp -s /tmp/rt/k1 $U/syslog/kor-100001.log.gz && [ "$(ls $U/syslog | tr "\n" " ")" = "kor-100001.log.gz kor-100002.log.gz kor-100003.log " ]'
ok "gone from the car but the one being written; one word on the screen" '[ "$(ls $W/syslog | tr "\n" " ")" = "kor-100003.log sys-100001.log " ] && [ $(wc -l < /tmp/rt/toasts) = 1 ] && grep -q "주행 기록 2개를 USB로" /tmp/rt/toasts'
echo more >> $W/syslog/kor-100003.log; : > /tmp/rt/toasts; LOOPS=2 run
ok "the one being written has grown: copied again; no new drive: said so" 'cmp -s $W/syslog/kor-100003.log $U/syslog/kor-100003.log && grep -q "새 주행 기록이 없어 시스템 로그만" /tmp/rt/toasts'
gzip $W/syslog/kor-100003.log; echo 100004 > $W/syslog/.seq; echo next > $W/syslog/kor-100004.log; LOOPS=2 run
ok "packed since: its packed one takes the place of the part" '[ ! -e $U/syslog/kor-100003.log ] && [ "$(zcat $U/syslog/kor-100003.log.gz | tail -1)" = more ] && [ ! -e $W/syslog/kor-100003.log.gz ] && [ -e $W/syslog/kor-100004.log ]'
echo half > $W/syslog/kor-100004.log.gz; LOOPS=2 run; ok "one still being packed is left alone" '[ ! -e $U/syslog/kor-100004.log.gz ] && [ -e $W/syslog/kor-100004.log.gz ]'; rm $W/syslog/kor-100004.log.gz
echo tbt_record=0 > $W/settings; LOOPS=2 run; ok "turned off: the last one goes too" '! ls $W/syslog/kor-* 2>/dev/null && [ -s $U/syslog/kor-100004.log ]'
: > /tmp/rt/toasts; LOOPS=2 run; ok "nothing at all: no new drives" 'grep -qx "새 주행 기록이 없습니다. USB를 빼도 됩니다" /tmp/rt/toasts'
fresh; mkdrive 20261201-000000 10 600; sys b; mkdir -p $U; echo x > $U/syslog; : > $W/feed; LOOPS=2 run
ok "it cannot be copied: said so, all stay in the car" 'grep -q "다 옮기지 못했습니다" /tmp/rt/toasts && [ $(ls $W/syslog/kor-* | wc -l) = 3 ] && [ $(ndirs) = 1 ]'
fresh; echo tbt_record=0 > $W/settings; sys c; mkdir -p $U; : > $W/feed; ( sleep 1.5; echo tbt_record=1 > $W/settings ) & STEP=3 LOOPS=1 run
ok "just turned on, before a restart: the one being written stays" '[ "$(ls $W/syslog/kor-*)" = $W/syslog/kor-100003.log ]'
fresh; mkdrive 20261201-000000 10 600; mkdrive 20261202-000000 10 500; mkdrive 20261203-000000 10 400; K7_D=$W/car K7_SET=$W/settings mksh $R clear; ok "clear without a note: all but the newest" '[ $? = 0 ] && [ "$(ls $W/car)" = 20261203-000000 ]'

echo "-- 0.4.1 (approval 257): no drive record with less than 200 MB free"
printf '%s\n' '#!/bin/sh' 'echo "$CLASSPATH $*" >> /tmp/rt/ap; exit ${RT_ROOM:-0}' > $B/app_process; chmod 755 $B/app_process
for x in 0 4 3 1; do fresh; rm -f /tmp/rt/ap; { nav 10:00:00.500 1; own 10:00:00.600 1; line 10:00:01.000 EPP-TBT "turn"; } > $W/feed; RT_ROOM=$x; export RT_ROOM; K7_BOOT=/tmp/rt/boot run
  if [ $x = 4 ]; then ok "no room: no folder, the reason kept, the guidance watched all the same" '[ $(ndirs) = 0 ] && [ "$(cat $W/car/.why)" = 4 ] && [ "$(tail -1 $W/car/.guiding)" = 1 ] && [ ! -s $W/car/.current ]'
  else ok "answer $x: recorded, no reason" '[ $(ndirs) = 1 ] && [ ! -e $W/car/.why ]'; fi
  ok "  asked once, for the records' folder" '[ $(wc -l < /tmp/rt/ap) = 1 ] && grep -q "k7logs.jar /system/bin KorMask room $W/car$" /tmp/rt/ap'; done
echo 4 > $W/car/.why; rm -f /tmp/rt/ap; echo tbt_record=0 > $W/settings; RT_ROOM=4 run; ok "the recorder off: not asked, no reason left" '[ ! -e /tmp/rt/ap ] && [ ! -e $W/car/.why ]'
unset RT_ROOM; rm $B/app_process

echo "-- 0.1.1 (approvals 189, 192, 193): the settings in log.txt, the one-phone lines, Android Auto's turns counted"
S1="settings tbt=1 tbt_map=1 tbt_osm=1 tbt_lane_words=1 tbt_angle=1 tbt_auto=0 tbt_one=0 tbt_offer=0 tbt_record=1 tbt_offset=0"
fresh; { nav 10:00:00.000 1; } > $W/feed; run
ok "189 no line in the file but the recorder's: the defaults, once" '[ "$(grep "^settings" $W/car/*/log.txt)" = "$S1" ]'
fresh; printf 'tbt_record=1\ntbt_offset=2\ntbt_units=1\ntbt_osm=0\nother_secret=x\ncarplay_scale=1\n' > $W/settings; mkdir -p $W/switches; echo 'choices=80%|90%|100%' > $W/switches/carplay_scale; { nav 10:00:00.000 1; } > $W/feed; run
ok "189 the ones that are set, a size in percent, nothing of other packages" 'grep -qx "settings tbt=1 .*tbt_osm=0 .*tbt_offset=2 carplay_scale=90" $W/car/*/log.txt && ! grep -q "tbt_units\|secret\|has_" $W/car/*/log.txt'
fresh; : > $W/feed; { sleep 1; echo tbt_offset=3 >> $W/settings; nav 10:00:00.000 1; } > $W/late &
printf '%s\n' '#!/bin/sh' "tail -f $W/late --pid=\$\$ 2>/dev/null & sleep 4; kill \$!" > /tmp/rt/lc; chmod 755 /tmp/rt/lc; cp $B/logcat /tmp/rt/lc0; cp /tmp/rt/lc $B/logcat; LOOPS=5 run; cp /tmp/rt/lc0 $B/logcat; wait
ok "189 changed since the recorder started: both" 'grep -q "^settings tbt=1.*tbt_offset=3$" $W/car/*/log.txt && grep -q "^settings when the recorder started tbt=1.*tbt_offset=0$" $W/car/*/log.txt'
fresh; { nav 10:00:00.000 1; } > $W/feed; CONF=/nowhere run
ok "189 without the script: said so, the record goes on" 'grep -qx "settings not known" $W/car/*/log.txt && [ $(cat $W/car/*/turns.txt | wc -l) = 1 ]'
fresh; { line 09:00:00.000 EPP-MAP "ready"; line 09:00:01.000 EPP-ONE "another phone's wireless CarPlay closed, 1 of 3"; line 09:00:02.000 EPP-ONE "own phone's asked for"
  for i in $(seq 1 60); do line 09:01:$(printf %02d $((i % 60))).$(printf %03d $i) EPP-STOCK "camera all car $i"; done; nav 09:02:00.000 1; line 09:03:00.000 EPP-ONE "gave up waiting"; } > $W/feed; run
ok "192 long before the guidance: at the head of its folder; during it: where it came" '[ "$(sed -n 2p $W/car/*/turns.txt | grep -c "closed, 1 of 3")" = 1 ] && [ "$(tail -1 $W/car/*/turns.txt | grep -c "gave up waiting")" = 1 ] && [ $(cat $W/car/*/turns.txt | wc -l) = 45 ]'
fresh; { line 09:00:01.000 EPP-AUTO "carplay: opened, 2100 ms after the link"; nav 09:02:00.000 1; line 09:03:00.000 EPP-AUTO "carplay: link gone"; } > $W/feed; run
ok "279 the opener's lines, from before a guidance too" '[ $(ndirs) = 1 ] && [ $(grep -c "EPP-AUTO" $W/car/*/turns.txt) = 2 ]'
fresh; { line 09:00:01.000 EPP-ONE "another phone's wireless CarPlay closed, 1 of 3"; } > $W/feed; run
ok "192 alone it opens no folder" '[ $(ndirs) = 0 ]'
fresh; { line 10:00:00.000 EPP-TBT "aa guidance 1"; line 10:00:00.100 EPP-TBT 'aa turn event 4 side 1 angle -1 number -1 road name "turn 9 type 1"'
  for x in "1 type 1 a" "1 type 1 b" "2 type 2 a"; do line 10:00:01.000 EPP-TBT "kor turn $x"; done; line 10:00:02.000 EPP-TBT "kor no turn state 1"
  line 10:05:00.000 EPP-TBT "aa guidance 0"; line 10:06:00.000 EPP-TBT "aa guidance 1"; line 10:06:01.000 EPP-TBT "kor turn 1 type 1 a"; line 10:06:02.000 EPP-TBT "error in turn 5 type 1: x"; } > $W/feed; run
ok "193 Android Auto's turns: 1, 2 and the next guidance's 1" 'grep -qx "turns 3" $W/car/*/summary.txt'

echo "-- 1.0.0 (approval 272): the phone guides without sending anything and stops: the page opens as after a guidance"
for x in 0 1; do fresh; echo tbt_record=$x > $W/settings
none() { line $1 EPP-TBT "no guidance came"; }
none 10:05:00.000 > $W/feed; K7_BOOT=/tmp/rt/boot run
ok "272 record $x: opened, no folder" '[ "$(cat /tmp/rt/logs.calls)" = "open 420 auto" ] && [ $(ndirs) = 0 ] && [ "$(sed -n 2p $W/car/.guiding)" = 0 ]'
: > /tmp/rt/logs.calls; { line 10:04:00.000 EPP-STOCK "turn display 13 streets 1 dir 9 combi 0 unit 0 bar 1 dist 40.0"; none 10:05:00.000; } > $W/feed; K7_BOOT=/tmp/rt/boot run
ok "272 record $x: not while the car's own navigation guides" '! grep -q open /tmp/rt/logs.calls'
: > /tmp/rt/logs.calls; none 10:05:00.000 > $W/feed; ANY= K7_BOOT=/tmp/rt/boot run
ok "272 record $x: not by a line of before" '[ ! -s /tmp/rt/logs.calls ]'
done
: > /tmp/rt/logs.calls; { own 10:00:00.000 1; own 10:05:00.000 0; } > $W/feed; echo tbt_record=0 > $W/settings; K7_BOOT=/tmp/rt/boot run
ok "272 a guidance with data: one opening" '[ "$(cat /tmp/rt/logs.calls)" = "open 420 auto" ]'

echo "-- 0.4.2 (approval 269): how another map engine differs goes into log.txt"
fresh; printf 'sum 1\nof 62 functions same 61\n_ZN1A1aEv not there\nend\n' > $W/engine; { nav 10:00:00.000 1; } > $W/feed; K7_ENGINE=$W/engine run
ok "269 its lines, whole" 'grep -A4 "^map engine, against" $W/car/*/log.txt | tail -n +2 | cmp -s - $W/engine'

echo "-- 0.4.2 (approval 263): the disk fills up while a drive is recorded: recording stops, the drives before stay, the guidance is watched on"
if mkdir -p /tmp/rt/full && mount -t tmpfs -o size=${FULLKB:-1500}k tmpfs /tmp/rt/full 2>/dev/null; then
  W0=$W; W=/tmp/rt/full/w
  long(){ nav 10:00:00.500 1; for i in $(seq 1 $1); do line 10:00:01.000 EPP-TBT "turn 13 350 $(printf 'a%.0s' $(seq 1 100))"; done; nav 10:20:00.000 0; }
  old(){ rm -rf $W; fresh; for i in 1 2 3 4 5 6; do mkdrive 20261201-00000$i 100 $((1000-i)); done; ln -s /tmp/rt/feed.full $W/feed; }
  old; long 9000 > /tmp/rt/feed.full; LOOPS=6 run 2>/tmp/rt/full.err
  ok "it filled up: the six drives before stay, one new one, with what fitted" '[ $(ls -d $W/car/20261201-* | wc -l) = 6 ] && [ $(ndirs) = 7 ] && [ "$(cat $(ls $W/car/*/turns.txt | tail -1) | wc -l)" -gt 1000 ]'
  ok "the page is told, and that nothing is being written" '[ -f $W/car/.why ] && [ "$(cat $W/car/.why)" != 4 ] && [ -f $W/car/.current ] && [ ! -s $W/car/.current ]'
  ok "the guidance's end is still seen: the page opens" 'grep -qx "open 420 auto" /tmp/rt/logs.calls'
  ok "its end is written down, or nothing (not known), never the old word" '[ ! -e $W/car/.guiding ] || [ "$(sed -n 2p $W/car/.guiding)" = 0 ]'
  old; long 50 > /tmp/rt/feed.full; dd if=/dev/zero of=/tmp/rt/full/other bs=1k 2>/dev/null; LOOPS=4 run 2>/tmp/rt/full.err
  ok "full before the drive begins (another program's file): the six stay, no new folder, the page told" '[ $(ndirs) = 6 ] && [ -f $W/car/.why ] && grep -qx "open 420 auto" /tmp/rt/logs.calls'
  rm -f /tmp/rt/full/other; echo tbt_record=1 > $W/settings; LOOPS=4 run
  ok "room again, the next start: recorded, no reason left" '[ $(ndirs) = 7 ] && [ ! -e $W/car/.why ]'
  umount /tmp/rt/full; W=$W0
else echo "  (no tmpfs here: not run)"; fi

echo; [ $fails = 0 ] && echo "record tests ok" || { echo "record tests WRONG $fails"; exit 1; }
