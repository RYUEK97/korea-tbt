#!/bin/bash
# 1.8.3 (approvals 125, 127, 130): the page in NEMESIS Manager, host test: the built package's NEMESIS.data, scripts/post.sh and scripts/settings.sh
# with NEMESIS 1.18.0's own setting.c. PKG=<built package folder> NEM="<hmg_nemesis v1.18.0>/NEMESIS Source" bash tests/settings/t.sh. Needs gcc, mksh.
PKG=${PKG:-$(cd "$(dirname "$0")/../../dev" && pwd)/pkg}; HERE=$(cd "$(dirname "$0")" && pwd); W=$(mktemp -d); trap 'free; rm -rf "$W"' EXIT
free() { chattr -i $W/settings/* 2>/dev/null; } # NEMESIS keeps the values file from being written past it
mkdir -p $W/bin $W/apps/korea.tbt $W/settings $W/epp/switches; cp -r $PKG/NEMESIS.data $PKG/scripts $PKG/svc $W/apps/korea.tbt/; mkdir -p $W/apps/korea.tbt/files; echo map-1 > $W/apps/korea.tbt/files/osm.map; echo boot-1 > $W/boot
(cd "$NEM" && gcc -w -Itests/stub -I. -DR="\"$W\"" -o $W/bin/nemesis $HERE/nem.c native/util.c native/db.c native/ini.c native/meta.c) || exit 1
mv $W/bin/nemesis $W/bin/nemset
printf '#!/bin/sh\n[ "$1" = service ] && { echo "$*" >> %s/service; exit 0; }\nexec %s/bin/nemset "$@"\n' $W $W > $W/bin/nemesis; chmod +x $W/bin/nemesis
# the masking program (tests/wifi/t.sh has the real one): how it ends is in the file mask
printf '#!/bin/sh\nexit $(cat %s/mask)\n' $W > $W/bin/app_process; chmod +x $W/bin/app_process; echo 0 > $W/mask
sed -i "s#^export PATH=.*#export PATH=$W/bin:/usr/bin:/bin#; s#^export LD_LIB.*##" $W/apps/korea.tbt/svc/syslog.sh $W/apps/korea.tbt/svc/auto.sh; export K7_SD=$W/sys
ln -s "$(command -v mksh)" $W/bin/sh; export PATH=$W/bin:$PATH K7_EPP=$W/epp; unset NEMESIS_PACKAGE NEMESIS_SETTING NEMESIS_JOB
# post.sh names the car's folder itself
sed -i "s#^D=/data/nemesis/epp#D=$W/epp#; s#chmod 755 /data/nemesis #chmod 755 #" $W/apps/korea.tbt/scripts/post.sh
ok=0; bad=0; ck() { if eval "$2"; then ok=$((ok+1)); echo "ok   $1"; else bad=$((bad+1)); echo "FAIL $1"; fi; }
N() { nemesis setting "$@"; }; S=$W/epp/settings; V() { N get korea.tbt $1; }
install() { nemesis sync && (cd $W/apps/korea.tbt; touch $W/busy; NEMESIS_JOB=1 NEMESIS_PACKAGE=korea.tbt sh scripts/post.sh); r=$?; rm -f $W/busy; nemesis begin; return $r; }
fresh() { free; rm -rf $W/epp/* $W/settings; mkdir -p $W/epp/switches $W/settings; }
sizes() { for k in carplay_scale aa_scale; do printf 'name=x\ndefault=%s\nchoices=%s\npackage=projection.carplay-aa\n' "$1" "$2" > $W/epp/switches/$k; done; }
SEV="70%|80%|90%|100%|110%|120%|130%"

echo "-- 1. what goes beside it"
for x in "projection.turn-by-turn 1.8.2 conflict" "projection.turn-by-turn 1.4.6 conflict" "enhanced.projection 3.1.2 conflict" "projection.carplay-aa 1.0.27 ok" "wireless.projection 2.0.10 ok" "k7.tbt 1.8.3 conflict"; do set -- $x
  ck "$1 $2: $3" "[ \$(nemesis goes $1 $2) = $3 ]"; done

echo "-- 2. a first install in a car without any settings"
fresh; ck "installs" install
ck "no settings file is made up" '[ ! -e $S ]'
ck "the Manager's page: five switches on, the records, one phone alone, the opener of the phone's screen (1.0.1, approvals 278, 279) and the help with the link off, no sizes" 'N list --read korea.tbt > $W/l; [ $(grep -c "^type=checkbox" $W/l) = 9 ] && [ $(grep -c "^value=1" $W/l) = 5 ] && [ "$(V tbt_record) $(V tbt_offer) $(V tbt_offset) $(V tbt_one) $(V tbt_auto)" = "0 0 0 0 0" ] && ! grep -q "scale\|화면 크기" $W/l'
ck "nothing changed, nothing waits for a restart" '! grep -q "^changed=\|^pending=" $W/l'
ck "ten switch files, all naming this package" '[ $(ls $W/epp/switches | wc -l) = 10 ] && [ $(grep -l "^package=korea.tbt$" $W/epp/switches/* | wc -l) = 10 ]'
# 0.0.2 (approval 163): the same names, texts, defaults, choices and "applies" in post.sh's files and on the Manager's page
said() { sed -n "/^key=$1\$/,/^\$/p" $W/apps/korea.tbt/NEMESIS.data | grep -E "^(title|summary|default|choices|applies)=" | sed "s/^title=/name=/; /^choices=/{s/[0-9]:\([^|]*\)/\1/g; s/^/default=0\n/}" | sort; }
ck "the switch files say what the page says" 'for k in $(ls $W/epp/switches); do said $k > $W/a; grep -v "^package=" $W/epp/switches/$k | sort > $W/b; [ $(wc -l < $W/b) -ge 4 ] && cmp -s $W/a $W/b || { echo "   $k"; diff $W/a $W/b; exit 1; }; done'

# 0.4.0 (approvals 247, 248): eight rows on the first screen (1.0.1: tbt_auto), tbt_offer also without tbt_one; the others on their pages; without sizes that page is not there
rows() { awk -v p="$1" '/^\[/{if(k!=""&&g==p&&t!="hidden")print k; k=substr($0,2,length($0)-2); g=t=""} /^page=/{g=substr($0,6)} /^type=/{t=substr($0,6)} END{if(k!=""&&g==p&&t!="hidden")print k}' $W/l | tr "\n" " "; }
ck "the first screen without sizes" '[ "$(rows "")" = "tbt tbt_offset tbt_lane_words tbt_auto tbt_one tbt_offer p_turn p_logs " ]'
ck "the pages" '[ "$(rows p_turn)" = "tbt_map tbt_osm tbt_angle " ] && [ "$(rows p_logs)" = "tbt_record logs_clear " ]'

echo "-- 3. a first install where EPP and 1.8.2 had been: the values in use come over, the lines of the three settings that are gone go (0.4.0, approval 247), the others stay as they were"
fresh; sizes 3 "$SEV"; printf 'logging=0\ntbt=1\ntbt_units=2\ntbt_map=0\ntbt_lane_ahead=0\nprojection_net=1\ntbt_side=0\ncarplay_scale=5\naa_scale=0\ntbt_one=0\ntbt_record=1\r\n' > $S; grep -v 'tbt_units\|tbt_side\|tbt_lane_ahead' $S > $W/was; touch $W/epp/switches/tbt_units $W/epp/switches/tbt_side
ck "installs" install; ck "the file as it was but for those three; their switch files gone" 'cmp -s $S $W/was && [ "$(stat -c %a $S)" = 644 ] && ! ls $W/epp/switches/tbt_units $W/epp/switches/tbt_side 2>/dev/null'
ck "the page has them at once, also before it is opened" '[ "$(V tbt) $(V tbt_map) $(V tbt_one) $(V tbt_record) $(V tbt_osm) $(V carplay_scale) $(V aa_scale)" = "1 0 0 1 1 120 70" ]'
N list --read korea.tbt > $W/l; ck "the sizes show; nothing waits for a restart" '[ $(grep -c "^type=slider" $W/l) = 2 ] && grep -q "화면 크기" $W/l && ! grep -q "^pending=" $W/l'

ck "the first screen's rows (tbt_one is off: tbt_offer shows all the same, approval 248), the sizes on their page; no OSM without tbt_map" '[ "$(rows "")" = "tbt tbt_offset tbt_lane_words tbt_auto tbt_one tbt_offer p_turn p_size p_logs " ] && [ "$(rows p_turn)" = "tbt_map tbt_angle " ] && [ "$(rows p_size)" = "carplay_scale aa_scale " ]'

echo "-- 4. a change in the Manager goes into the file, the other lines as they were"
ck "tbt_map on" 'N set korea.tbt tbt_map 1 | grep -q ok && [ "$(tail -1 $S)" = "tbt_map=1" ] && [ $(grep -c "^tbt_map=" $S) = 1 ] && [ $(wc -l < $S) = 8 ] && grep -q "^projection_net=1$" $S && [ $(stat -c %a $S) = 644 ]'
ck "each switch off and on" 'for k in tbt tbt_map tbt_osm tbt_lane_words tbt_angle tbt_auto tbt_one tbt_offer tbt_record; do N set korea.tbt $k 0 >/dev/null; N set korea.tbt $k 1 > /dev/null; N set korea.tbt $k 0 >/dev/null || { echo "  $k"; exit 1; }; grep -q "^$k=0$" $S && N set korea.tbt $k 1 >/dev/null && grep -q "^$k=1$" $S || { echo "  $k"; exit 1; }; done'
ck "the distance's shift by its number, no other" 'for i in 4 1 2 3; do N set korea.tbt tbt_offset $i >/dev/null; grep -q "^tbt_offset=$i$" $S || exit 1; done; ! N set korea.tbt tbt_offset 5 2>/dev/null && N set korea.tbt tbt_offset 0 >/dev/null && grep -q "^tbt_offset=0$" $S'
ck "each size by its place in the list" 'i=0; for p in 70 80 90 100 110 120 130; do N set korea.tbt carplay_scale $p >/dev/null; grep -q "^carplay_scale=$i$" $S || { echo "  $p"; exit 1; }; i=$((i+1)); done; N set korea.tbt aa_scale 100 >/dev/null; grep -q "^aa_scale=3$" $S'
ck "changed here: waits for a restart; tbt_one does not" 'N list --read korea.tbt > $W/l; sed -n "/^\[carplay_scale\]/,/^\[/p" $W/l | grep -q "^pending=1" && ! sed -n "/^\[tbt_one\]/,/^\[/p" $W/l | grep -q "^pending=1"'
ck "a value that is none: refused, the file as it was" 'cp $S $W/was; ! N set korea.tbt tbt_units 1 2>/dev/null && ! sh $W/apps/korea.tbt/scripts/settings.sh tbt_units 1 >/dev/null && ! sh $W/apps/korea.tbt/scripts/settings.sh tbt_side 0 >/dev/null && ! N set korea.tbt carplay_scale 75 2>/dev/null && ! N set korea.tbt tbt 2 2>/dev/null && cmp -s $S $W/was'

echo "-- 5. a change on the fetch page shows in the Manager"
sed -i '/^tbt_angle=/d; /^carplay_scale=/d' $S; printf 'tbt_angle=0\ncarplay_scale=1\n' >> $S; N list --read korea.tbt > $W/l
ck "when it is opened" '[ "$(V tbt_angle) $(V carplay_scale)" = "0 80" ] && sed -n "/^\[tbt_angle\]/,/^\[/p" $W/l | grep -q "^value=0"'
printf 'tbt_offset=7\ntbt_map=x\ncarplay_scale=99\n' > $S; N list --read korea.tbt > /dev/null
ck "numbers there is no choice for: the default, as the apps take them" '[ "$(V tbt_offset) $(V tbt_map) $(V carplay_scale)" = "0 1 100" ]'
printf 'tbt=0' > $S; N set korea.tbt tbt_angle 0 >/dev/null; ck "a last line without its end is kept" '[ "$(cat $S)" = "tbt=0
tbt_angle=0" ]'

echo "-- 6. the sizes of another version of projection.carplay-aa"
sizes 1 "80%|100%|120%"; : > $S; N list --read korea.tbt >/dev/null; ck "its default" '[ "$(V carplay_scale)" = 100 ]'
ck "a size it has: its own number" 'N set korea.tbt carplay_scale 120 >/dev/null && grep -q "^carplay_scale=2$" $S'
N set korea.tbt carplay_scale 90 > $W/o 2>&1; ck "one it does not have: told, not written" 'grep -q "이 크기는 쓸 수 없습니다" $W/o && grep -q "^carplay_scale=2$" $S'
N list --read korea.tbt >/dev/null; ck "and the page goes back to what is in use" '[ "$(V carplay_scale)" = 120 ]'
rm $W/epp/switches/aa_scale $W/epp/switches/carplay_scale; ck "projection.carplay-aa gone: no sizes on the page" 'N list --read korea.tbt > $W/l; ! grep -q "scale\|화면 크기" $W/l'

echo "-- 7. EPP until 4.1.3 with one size for both"
fresh; sizes 3 "$SEV"; printf 'scale_mode=0\nscale_global=4\ncarplay_scale=1\ntbt=1\n' > $S; install
ck "each gets that size, the old lines go" '[ "$(sort $S | tr "\n" " ")" = "aa_scale=4 carplay_scale=4 tbt=1 " ] && [ "$(V carplay_scale) $(V aa_scale)" = "110 110" ] && [ $(stat -c %a $S) = 644 ]'
fresh; sizes 3 "$SEV"; printf 'scale_mode=1\nscale_global=4\ncarplay_scale=1\ntbt=1\n' > $S; install
ck "separate sizes before: they stay" '[ "$(sort $S | tr "\n" " ")" = "carplay_scale=1 tbt=1 " ] && [ "$(V carplay_scale) $(V aa_scale)" = "80 100" ]'

echo "-- 8. an update keeps what is in the file; it cannot be saved: said so"
printf 'tbt=1\ntbt_angle=0\n' > $S; install; ck "after an update" '[ "$(V tbt_angle)" = 0 ] && [ "$(cat $S)" = "tbt=1
tbt_angle=0" ]'
mkdir $S.k7set; N set korea.tbt tbt_angle 1 > $W/o 2>&1; ck "not saved" 'grep -q "저장하지 못했습니다" $W/o && grep -q "^tbt_angle=0$" $S'

echo "-- 8b. 1.0.1 (approval 278): one phone alone is off without a line; a car with a registered phone keeps it on"
reg() { printf 'AA:00:00:00:00:01\nmy phone\n' > $W/epp/tbt-one; }
fresh; reg; printf 'tbt=1\ntbt_angle=0' > $S; install; ck "registered, no line (and no newline at the end): on, the others as they were" '[ "$(cat $S)" = "tbt=1
tbt_angle=0
tbt_one=1" ] && [ "$(V tbt_one)" = 1 ] && [ $(stat -c %a $S) = 644 ] && [ ! -e $S.new ]'
install; ck "the next update: no second line" '[ $(grep -c "^tbt_one=" $S) = 1 ]'
fresh; reg; install; ck "registered, no settings file" '[ "$(cat $S)" = tbt_one=1 ] && [ "$(V tbt_one)" = 1 ]'
fresh; reg; printf 'tbt_one=0\ntbt=1\n' > $S; install; ck "registered, turned off by the user: stays off" '[ "$(cat $S)" = "tbt_one=0
tbt=1" ] && [ "$(V tbt_one)" = 0 ]'
fresh; printf 'tbt=1\n' > $S; install; ck "nobody registered: off, no line" '[ "$(cat $S)" = tbt=1 ] && [ "$(V tbt_one)" = 0 ]'
for x in garbage ""; do fresh; printf "$x" > $W/epp/tbt-one; printf 'tbt=1\n' > $S; install; ck "a file that is no registration [$x]: off" '[ "$(cat $S)" = tbt=1 ] && [ "$(V tbt_one)" = 0 ]'; done

echo "-- 9. K7 TBT 1.8.3 was there before: its values stay, what it remembered is no switch any more"
fresh; printf 'tbt=1\ntbt_memory=1\ntbt_record=0\ntbt_offset=1\n' > $S; install; ck "the values" '[ "$(V tbt_offset) $(V tbt_record)" = "1 0" ] && ! N list --read korea.tbt | grep -q memory && [ ! -e $W/epp/switches/tbt_memory ]'

echo "-- 10. the records: one switch for the drive record and the system log, one button for both (0.4.0, approval 246)"
printf 'tbt=1\n' > $S; : > $W/service
ck "turned on: saved, the system log's service started at once" 'N set korea.tbt tbt_record 1 | grep -q ok && grep -q "^tbt_record=1$" $S && grep -q "service start korea.tbt/syslog" $W/service && [ ! -e $W/sys/.why ]'
ck "turned off: saved, the service stopped at once" ': > $W/service; N set korea.tbt tbt_record 0 | grep -q ok && grep -q "^tbt_record=0$" $S && grep -q "service stop korea.tbt/syslog" $W/service'
: > $W/service; echo 3 > $W/mask; N set korea.tbt tbt_record 1 > $W/o 2>&1; ck "the masking does not work in this car: on for the drive record, told why without the log" 'grep -q "개인정보 가리기가 이 차에서 되지 않음" $W/o && grep -q "주행 기록은 재시동한 뒤부터" $W/o && grep -q "^tbt_record=1$" $S && ! grep -q start $W/service && N list --read korea.tbt >/dev/null && [ "$(V tbt_record)" = 1 ]'
echo 4 > $W/mask; N set korea.tbt tbt_record 0 >/dev/null; N set korea.tbt tbt_record 1 > $W/o 2>&1; ck "no room: neither, told (approval 257)" 'grep -q "저장 공간이 모자라 주행 기록과 시스템 로그를" $W/o && grep -q "^tbt_record=1$" $S && ! grep -q start $W/service'; echo 0 > $W/mask
export K7_D=$W/rec; many() { mkdir -p $W/rec/20260101-000000 $W/rec/20260102-000000 $W/rec/20260103-000000; touch $W/rec/2*/turns.txt $W/sys/kor-100001.log $W/sys/kor-100002.log.gz $W/sys/sys-100001.log.gz; }
many; echo $W/rec/20260102-000000 > $W/rec/.current; ck "the button deletes the drives but the one being written, and the log's files, the older version's too" 'N run korea.tbt logs_clear >/dev/null && ! ls $W/sys/*-1* 2>/dev/null && [ "$(ls $W/rec)" = 20260102-000000 ]'
many; : > $W/rec/.current; ck "the recorder off: all the drives" 'N run korea.tbt logs_clear >/dev/null && [ -z "$(ls $W/rec)" ]'
ck "nothing there: fine" 'rm -rf $W/rec $W/sys; N run korea.tbt logs_clear >/dev/null'; unset K7_D

echo "-- 10a. 1.0.1 (approval 279): the opener of the phone's screen: by its service at once"
ck "turned on: saved, started; nothing of the system log" ': > $W/service; N set korea.tbt tbt_auto 1 | grep -q ok && grep -q "^tbt_auto=1$" $S && [ "$(cat $W/service)" = "service start korea.tbt/auto" ]'
ck "turned off: saved, stopped" ': > $W/service; N set korea.tbt tbt_auto 0 | grep -q ok && grep -q "^tbt_auto=0$" $S && [ "$(cat $W/service)" = "service stop korea.tbt/auto" ]'
A=$W/apps/korea.tbt/svc/auto.sh; mv $A $A.x; N set korea.tbt tbt_auto 1 > $W/o 2>&1; ck "it cannot be started: saved, told" 'grep -q "재시동하면 적용됩니다" $W/o && grep -q "^tbt_auto=1$" $S'; mv $A.x $A

echo "-- 10b. the map of the forks (0.4.0, approvals 242, 245)"
M=$W/epp/osm.map; ck "installed where the navigation app can read it" '[ "$(cat $M)" = map-1 ] && [ $(stat -c %a $M) = 644 ] && [ ! -e $M.new ]'
echo map-2 > $W/apps/korea.tbt/files/osm.map; ck "an update brings the new one" 'install && [ "$(cat $M)" = map-2 ]'
rm $W/apps/korea.tbt/files/osm.map; ck "none in the package or no room: the install goes on without the map, not with the old one" 'install && [ ! -e $M ] && [ ! -e $M.new ]'

touch "$(dirname $M)/tbt-roads" "$(dirname $M)/tbt-roads.new"; ck "0.4.1 (approval 254): the roads registered by name go with the update" 'install && ! ls "$(dirname $M)"/tbt-roads* 2>/dev/null'

echo "-- 11. an update keeps the records and the log, a removal deletes them (approvals 138, 139)"
P=$W/apps/korea.tbt/scripts/postun.sh; sed -i "s#/data/#$W/data/#g" $P
data() { rm -rf $W/data; mkdir -p $W/data/nemesis/tbt-record/20260101-000000 $W/data/nemesis/tbt-syslog $W/data/nemesis/epp/switches $W/data/dalvik-cache $W/tmp; echo tbt=1 > $W/data/nemesis/epp/settings; for k in tbt tbt_offset tbt_map tbt_osm tbt_lane_words tbt_angle tbt_auto tbt_one tbt_offer tbt_record; do touch $W/data/nemesis/epp/switches/$k; done; touch $W/data/nemesis/epp/tbt-one $W/data/nemesis/epp/tbt-one-all $W/data/nemesis/epp/tbt-roads $W/data/nemesis/epp/osm.map $W/data/nemesis/epp/switches/logging; NOW=$W/data/data/com.daudio.app.dipo/files; mkdir -p $NOW; touch $NOW/tbt-now $NOW/tbt-now.new $NOW/other; NAV=$W/data/data/com.mnsoft.navi; mkdir -p $NAV/files $NAV/app_epp_map $NAV/app_other; touch $NAV/files/epp_engine.txt $NAV/files/epp_engine.sum $NAV/files/epp_map.state $NAV/files/other $NAV/app_epp_map/libeppmap.so; }
data; mkdir -p $W/data/nemesis/stage/korea.tbt; (cd $W/apps/korea.tbt; sh $P); ck "an update, from its own folder" '[ -e $W/data/nemesis/epp/tbt-one ] && [ -d $W/data/nemesis/tbt-record/20260101-000000 ] && [ -d $W/data/nemesis/tbt-syslog ] && [ -e $NOW/tbt-now ] && [ -e $W/data/nemesis/epp/osm.map ] && [ "$(ls $NAV $NAV/files | wc -w)" = 9 ]'
cp $P $W/tmp/postun-korea.tbt.sh; (cd $W/apps/korea.tbt; sh $W/tmp/postun-korea.tbt.sh); ck "a new version waits: nothing deleted either way" '[ -e $W/data/nemesis/epp/tbt-one ] && [ -d $W/data/nemesis/tbt-record ] && [ -e $NOW/tbt-now ] && [ -e $NAV/files/epp_map.state ] && [ -e $NAV/app_epp_map/libeppmap.so ]'
data; (cd $W/apps/korea.tbt; sh $W/tmp/postun-korea.tbt.sh); ck "a removal: both gone, the registered phone (approval 164), what an older version left of roads, the values and the others' switches stay" '! ls $W/data/nemesis/epp/tbt-one* $W/data/nemesis/epp/tbt-roads $W/data/nemesis/epp/osm.map 2>/dev/null && [ ! -e $W/data/nemesis/tbt-record ] && [ ! -e $W/data/nemesis/tbt-syslog ] && [ -s $W/data/nemesis/epp/settings ] && [ "$(ls $W/data/nemesis/epp/switches)" = logging ]'
ck "and the note of the phone that had the link (approval 206), nothing else of the CarPlay app" '[ "$(ls $NOW)" = other ]'
ck "and what the map reader kept in the navigation app (1.1.0, approval 307), nothing else of it" '[ "$(ls $NAV/files)" = other ] && [ "$(ls $NAV | tr "\n" " ")" = "app_other files " ]'
echo "$ok ok, $bad failed"; [ $bad = 0 ]
