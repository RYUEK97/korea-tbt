#!/bin/bash
# 1.8.3 (approvals 125, 127, 130): the page in NEMESIS Manager, host test: the built package's NEMESIS.data, scripts/post.sh and scripts/settings.sh
# with NEMESIS 1.18.0's own setting.c. PKG=<built package folder> NEM="<hmg_nemesis v1.18.0>/NEMESIS Source" bash tests/settings/t.sh. Needs gcc, mksh.
PKG=${PKG:-$(cd "$(dirname "$0")/../../dev" && pwd)/pkg}; HERE=$(cd "$(dirname "$0")" && pwd); W=$(mktemp -d); trap 'free; rm -rf "$W"' EXIT
free() { chattr -i $W/settings/* 2>/dev/null; } # NEMESIS keeps the values file from being written past it
mkdir -p $W/bin $W/apps/korea.tbt $W/settings $W/epp/switches; cp -r $PKG/NEMESIS.data $PKG/scripts $PKG/svc $W/apps/korea.tbt/; echo boot-1 > $W/boot
(cd "$NEM" && gcc -w -Itests/stub -I. -DR="\"$W\"" -o $W/bin/nemesis $HERE/nem.c native/util.c native/db.c native/ini.c native/meta.c) || exit 1
mv $W/bin/nemesis $W/bin/nemset
printf '#!/bin/sh\n[ "$1" = service ] && { echo "$*" >> %s/service; exit 0; }\nexec %s/bin/nemset "$@"\n' $W $W > $W/bin/nemesis; chmod +x $W/bin/nemesis
# the masking program (tests/wifi/t.sh has the real one): how it ends is in the file mask
printf '#!/bin/sh\nexit $(cat %s/mask)\n' $W > $W/bin/app_process; chmod +x $W/bin/app_process; echo 0 > $W/mask
sed -i "s#^export PATH=.*#export PATH=$W/bin:/usr/bin:/bin#; s#^export LD_LIB.*##" $W/apps/korea.tbt/svc/syslog.sh; export K7_SD=$W/sys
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
ck "the Manager's page: seven switches on, the drive record, the system log and CarPlay offered again off, the unit the car's, no sizes" 'N list --read korea.tbt > $W/l; [ $(grep -c "^type=checkbox" $W/l) = 10 ] && [ $(grep -c "^value=1" $W/l) = 7 ] && [ "$(V tbt_record) $(V tbt_syslog) $(V tbt_offer)" = "0 0 0" ] && [ "$(V tbt_units) $(V tbt_offset)" = "0 0" ] && ! grep -q "scale\|화면 크기" $W/l'
ck "nothing changed, nothing waits for a restart" '! grep -q "^changed=\|^pending=" $W/l'
ck "eleven switch files, all naming this package" '[ $(ls $W/epp/switches | wc -l) = 11 ] && [ $(grep -l "^package=korea.tbt$" $W/epp/switches/* | wc -l) = 11 ]'
# 0.0.2 (approval 163): the same names, texts, defaults, choices and "applies" in post.sh's files and on the Manager's page
said() { sed -n "/^key=$1\$/,/^\$/p" $W/apps/korea.tbt/NEMESIS.data | grep -E "^(title|summary|default|choices|applies)=" | sed "s/^title=/name=/; /^choices=/{s/[0-9]:\([^|]*\)/\1/g; s/^/default=0\n/}" | sort; }
ck "the switch files say what the page says" 'for k in $(ls $W/epp/switches); do said $k > $W/a; grep -v "^package=" $W/epp/switches/$k | sort > $W/b; [ $(wc -l < $W/b) -ge 4 ] && cmp -s $W/a $W/b || { echo "   $k"; diff $W/a $W/b; exit 1; }; done'

# 0.1.0 (approval 186): eight rows on the first screen (0.3.2: tbt_offer too, while tbt_one is on), the others on their pages; without sizes that page is not there
rows() { awk -v p="$1" '/^\[/{if(k!=""&&g==p&&t!="hidden")print k; k=substr($0,2,length($0)-2); g=t=""} /^page=/{g=substr($0,6)} /^type=/{t=substr($0,6)} END{if(k!=""&&g==p&&t!="hidden")print k}' $W/l | tr "\n" " "; }
ck "the first screen without sizes" '[ "$(rows "")" = "tbt tbt_units tbt_offset tbt_one tbt_offer p_turn p_lane p_logs " ]'
ck "the pages" '[ "$(rows p_turn)" = "tbt_map tbt_side tbt_angle " ] && [ "$(rows p_lane)" = "tbt_lane_words tbt_lane_ahead " ] && [ "$(rows p_logs)" = "tbt_record tbt_syslog syslog_clear " ]'

echo "-- 3. a first install where EPP and 1.8.2 had been: the values in use come over, the file stays as it was"
fresh; sizes 3 "$SEV"; printf 'logging=0\ntbt=1\ntbt_units=2\ntbt_map=0\nprojection_net=1\ncarplay_scale=5\naa_scale=0\ntbt_one=0\ntbt_record=1\r\n' > $S; cp $S $W/was
ck "installs" install; ck "the file as it was" 'cmp -s $S $W/was'
ck "the page has them at once, also before it is opened" '[ "$(V tbt) $(V tbt_units) $(V tbt_map) $(V tbt_one) $(V tbt_record) $(V tbt_side) $(V carplay_scale) $(V aa_scale)" = "1 2 0 0 1 1 120 70" ]'
N list --read korea.tbt > $W/l; ck "the sizes show; nothing waits for a restart" '[ $(grep -c "^type=slider" $W/l) = 2 ] && grep -q "화면 크기" $W/l && ! grep -q "^pending=" $W/l'

ck "the first screen's eight rows (tbt_one is off: tbt_offer is not shown), the sizes on their page" '[ "$(rows "")" = "tbt tbt_units tbt_offset tbt_one p_turn p_lane p_size p_logs " ] && [ "$(rows p_size)" = "carplay_scale aa_scale " ]'

echo "-- 4. a change in the Manager goes into the file, the other lines as they were"
ck "tbt_map on" 'N set korea.tbt tbt_map 1 | grep -q ok && [ "$(tail -1 $S)" = "tbt_map=1" ] && [ $(grep -c "^tbt_map=" $S) = 1 ] && [ $(wc -l < $S) = 9 ] && grep -q "^projection_net=1$" $S && [ $(stat -c %a $S) = 644 ]'
ck "each switch off and on" 'for k in tbt tbt_map tbt_side tbt_lane_words tbt_lane_ahead tbt_angle tbt_one tbt_offer tbt_record; do N set korea.tbt $k 0 >/dev/null; N set korea.tbt $k 1 > /dev/null; N set korea.tbt $k 0 >/dev/null || { echo "  $k"; exit 1; }; grep -q "^$k=0$" $S && N set korea.tbt $k 1 >/dev/null && grep -q "^$k=1$" $S || { echo "  $k"; exit 1; }; done'
ck "the unit by its number" 'N set korea.tbt tbt_units 1 >/dev/null && grep -q "^tbt_units=1$" $S'
ck "the distance's shift by its number, no other" 'for i in 4 1 2 3; do N set korea.tbt tbt_offset $i >/dev/null; grep -q "^tbt_offset=$i$" $S || exit 1; done; ! N set korea.tbt tbt_offset 5 2>/dev/null && N set korea.tbt tbt_offset 0 >/dev/null && grep -q "^tbt_offset=0$" $S'
ck "lane words off: the crossroad ahead's switch is not shown" 'N set korea.tbt tbt_lane_words 0 >/dev/null; N list --read korea.tbt > $W/l; ! grep -q "^\[tbt_lane_ahead\]" $W/l && grep -q "^\[tbt_lane_words\]" $W/l; r=$?; N set korea.tbt tbt_lane_words 1 >/dev/null; [ $r = 0 ]'
ck "each size by its place in the list" 'i=0; for p in 70 80 90 100 110 120 130; do N set korea.tbt carplay_scale $p >/dev/null; grep -q "^carplay_scale=$i$" $S || { echo "  $p"; exit 1; }; i=$((i+1)); done; N set korea.tbt aa_scale 100 >/dev/null; grep -q "^aa_scale=3$" $S'
ck "changed here: waits for a restart; tbt_one does not" 'N list --read korea.tbt > $W/l; sed -n "/^\[carplay_scale\]/,/^\[/p" $W/l | grep -q "^pending=1" && ! sed -n "/^\[tbt_one\]/,/^\[/p" $W/l | grep -q "^pending=1"'
ck "a value that is none: refused, the file as it was" 'cp $S $W/was; ! N set korea.tbt tbt_units 3 2>/dev/null && ! N set korea.tbt carplay_scale 75 2>/dev/null && ! N set korea.tbt tbt 2 2>/dev/null && cmp -s $S $W/was'

echo "-- 5. a change on the fetch page shows in the Manager"
sed -i '/^tbt_side=/d; /^carplay_scale=/d' $S; printf 'tbt_side=0\ncarplay_scale=1\n' >> $S; N list --read korea.tbt > $W/l
ck "when it is opened" '[ "$(V tbt_side) $(V carplay_scale)" = "0 80" ] && sed -n "/^\[tbt_side\]/,/^\[/p" $W/l | grep -q "^value=0"'
printf 'tbt_units=9\ntbt_offset=7\ntbt_map=x\ncarplay_scale=99\n' > $S; N list --read korea.tbt > /dev/null
ck "numbers there is no choice for: the default, as the apps take them" '[ "$(V tbt_units) $(V tbt_offset) $(V tbt_map) $(V carplay_scale)" = "0 0 1 100" ]'
printf 'tbt=0' > $S; N set korea.tbt tbt_side 0 >/dev/null; ck "a last line without its end is kept" '[ "$(cat $S)" = "tbt=0
tbt_side=0" ]'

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
printf 'tbt=1\ntbt_side=0\n' > $S; install; ck "after an update" '[ "$(V tbt_side)" = 0 ] && [ "$(cat $S)" = "tbt=1
tbt_side=0" ]'
mkdir $S.k7set; N set korea.tbt tbt_side 1 > $W/o 2>&1; ck "not saved" 'grep -q "저장하지 못했습니다" $W/o && grep -q "^tbt_side=0$" $S'

echo "-- 9. K7 TBT 1.8.3 was there before: its values stay, what it remembered is no switch any more"
fresh; printf 'tbt=1\ntbt_memory=1\ntbt_record=0\ntbt_units=1\n' > $S; install; ck "the values" '[ "$(V tbt_units) $(V tbt_record)" = "1 0" ] && ! N list --read korea.tbt | grep -q memory && [ ! -e $W/epp/switches/tbt_memory ]'

echo "-- 10. the system log on the page (approvals 136, 138, 140)"
ck "turned on" 'N set korea.tbt tbt_syslog 1 | grep -q ok && [ -e $W/sys/.on ] && grep -q "service start korea.tbt/syslog" $W/service && ! grep -q syslog $S'
ck "it turned itself off meanwhile: the page shows it" 'rm $W/sys/.on; N list --read korea.tbt >/dev/null; [ "$(V tbt_syslog)" = 0 ]'
ck "off by hand" 'N set korea.tbt tbt_syslog 1 >/dev/null; N set korea.tbt tbt_syslog 0 | grep -q ok && [ ! -e $W/sys/.on ]'
echo 3 > $W/mask; N set korea.tbt tbt_syslog 1 > $W/o 2>&1; ck "the masking does not work in this car: stays off, the reason told" 'grep -q "개인정보 가리기가 이 차에서 되지 않아" $W/o && [ ! -e $W/sys/.on ] && N list --read korea.tbt >/dev/null && [ "$(V tbt_syslog)" = 0 ]'
echo 4 > $W/mask; N set korea.tbt tbt_syslog 1 > $W/o 2>&1; ck "no room: stays off, the reason told" 'grep -q "저장 공간이 모자라" $W/o && [ ! -e $W/sys/.on ]'; echo 0 > $W/mask
touch $W/sys/kor-100001.log $W/sys/kor-100002.log.gz $W/sys/sys-100001.log.gz; ck "the button deletes the files, the older version's too" 'N run korea.tbt syslog_clear >/dev/null && ! ls $W/sys/*-1* 2>/dev/null'

echo "-- 11. an update keeps the records and the log, a removal deletes them (approvals 138, 139)"
P=$W/apps/korea.tbt/scripts/postun.sh; sed -i "s#/data/#$W/data/#g" $P
data() { rm -rf $W/data; mkdir -p $W/data/nemesis/tbt-record/20260101-000000 $W/data/nemesis/tbt-syslog $W/data/nemesis/epp/switches $W/data/dalvik-cache $W/tmp; echo tbt=1 > $W/data/nemesis/epp/settings; for k in tbt tbt_units tbt_offset tbt_map tbt_side tbt_lane_words tbt_lane_ahead tbt_angle tbt_one tbt_offer tbt_record; do touch $W/data/nemesis/epp/switches/$k; done; touch $W/data/nemesis/epp/tbt-one $W/data/nemesis/epp/tbt-one-all $W/data/nemesis/epp/switches/logging; NOW=$W/data/data/com.daudio.app.dipo/files; mkdir -p $NOW; touch $NOW/tbt-now $NOW/tbt-now.new $NOW/other; }
data; mkdir -p $W/data/nemesis/stage/korea.tbt; (cd $W/apps/korea.tbt; sh $P); ck "an update, from its own folder" '[ -e $W/data/nemesis/epp/tbt-one ] && [ -d $W/data/nemesis/tbt-record/20260101-000000 ] && [ -d $W/data/nemesis/tbt-syslog ] && [ -e $NOW/tbt-now ]'
cp $P $W/tmp/postun-korea.tbt.sh; (cd $W/apps/korea.tbt; sh $W/tmp/postun-korea.tbt.sh); ck "a new version waits: nothing deleted either way" '[ -e $W/data/nemesis/epp/tbt-one ] && [ -d $W/data/nemesis/tbt-record ] && [ -e $NOW/tbt-now ]'
data; (cd $W/apps/korea.tbt; sh $W/tmp/postun-korea.tbt.sh); ck "a removal: both gone and the registered phone (approval 164), the values and the others' switches stay" '! ls $W/data/nemesis/epp/tbt-one* 2>/dev/null && [ ! -e $W/data/nemesis/tbt-record ] && [ ! -e $W/data/nemesis/tbt-syslog ] && [ -s $W/data/nemesis/epp/settings ] && [ "$(ls $W/data/nemesis/epp/switches)" = logging ]'
ck "and the note of the phone that had the link (approval 206), nothing else of the CarPlay app" '[ "$(ls $NOW)" = other ]'
echo "$ok ok, $bad failed"; [ $bad = 0 ]
