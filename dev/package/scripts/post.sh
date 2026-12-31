#!/system/bin/sh
# The switches, in the way of enhanced.projection's ADDONS.md (from projection.turn-by-turn, xwtk, AGPL-3.0; changed for Korea TBT). The patched apps
# read their values from /data/nemesis/epp/settings once, when they start; without a line the default= here counts.
D=/data/nemesis/epp
umask 022
mkdir -p $D/switches || exit 1
chmod 755 /data/nemesis $D $D/switches
# addsw <key> <text>
addsw() {
    print -r -- "$2" > $D/switches/$1.new || return 1
    [ -s $D/switches/$1.new ] || { rm -f $D/switches/$1.new; return 1; }
    chmod 644 $D/switches/$1.new
    mv $D/switches/$1.new $D/switches/$1
}
# The names and texts are those of NEMESIS.data, word for word (tests/settings/t.sh compares them)
addsw tbt "name=길안내 표시
summary=카플레이와 안드로이드 오토의 길안내를 계기판과 HUD에 보여 줍니다. 끄면 순정 내비의 안내만 나옵니다.
default=1
package=korea.tbt
applies=restart" || exit 1
addsw tbt_offset "name=거리 보정
summary=계기판과 HUD에 나오는 남은 거리와 막대에 더하거나 뺍니다. 표시된 거리가 다 줄기 전에 교차로에 닿으면 -, 지나치게 일찍 0이 되면 +를 고르세요. 그림이 바뀌는 때는 그대로입니다. 재시동하면 적용됩니다.
default=0
choices=끔|-20 m|-10 m|+10 m|+20 m
package=korea.tbt
applies=restart" || exit 1
addsw tbt_lane_words "name=차로를 글자로 보여 주기
summary=카플레이의 차로 안내를 좌회전 2,3차로 모양으로 도로 이름과 번갈아 보여 줍니다. 회전 전에 직진으로 지나는 교차로는 전방교차로 2,3차로로 나옵니다. 계기판이 차로 화살표를 그리는 차에서는 꺼도 됩니다. 끄면 도로 이름만 나옵니다.
default=1
package=korea.tbt
applies=restart" || exit 1
addsw tbt_auto "name=폰 프로젝션 자동 전환
summary=폰이 연결되면 안드로이드 오토나 카플레이 화면을 자동으로 엽니다. 순정 내비나 홈 화면이 떠 있을 때만, 연결마다 한 번 바뀝니다. 켜면 바로 적용됩니다.
default=0
package=korea.tbt
applies=now" || exit 1
addsw tbt_one "name=내 폰만 카플레이
summary=아래에서 등록한 폰만 무선 카플레이에 붙습니다. 다른 폰은 음악과 통화만 됩니다. 등록한 폰이 없으면 모든 폰이 붙습니다. 폰을 바꿨으면 끄고 새 폰을 연결한 뒤 등록하세요.
default=0
package=korea.tbt
applies=connect" || exit 1
addsw tbt_map "name=차 지도의 교차로 모양
summary=차 지도에서 읽은 옆길, 지하차도, 고가를 안내 그림에 보여 줍니다. 지도를 읽다가 내비 앱이 종료되면 저절로 꺼집니다. 다시 쓰려면 끄고 재시동한 뒤 켜고 한 번 더 재시동하세요.
default=1
package=korea.tbt
applies=restart" || exit 1
addsw tbt_osm "name=고가와 지하차도 보충 지도
summary=차 지도를 읽을 수 없는 차에서 패키지에 든 OpenStreetMap 지도로 고가와 지하차도 그림을 고릅니다. 자동: 차 지도를 읽는 차는 차 지도만, 못 읽는 차는 이 지도를 씁니다. 이 지도만: 차 지도를 읽는 차도 차 지도 대신 이 지도를 씁니다(교차로의 옆길은 나오지 않습니다). 지도 자료 © OpenStreetMap 기여자(ODbL). 차 지도의 교차로 모양을 끄면 함께 꺼집니다.
default=1
choices=쓰지 않음|자동|이 지도만
package=korea.tbt
applies=restart" || exit 1
addsw tbt_angle "name=회전 각도 보내기 (AR HUD용)
summary=회전 그림이 떠 있는 동안 도는 각도를 나침반 값으로 보냅니다. AR HUD가 있는 차를 위한 것이며 차에서 확인하지 않았습니다. 계기판 나침반이 이상하면 끄세요.
default=1
package=korea.tbt
applies=restart" || exit 1
addsw tbt_record "name=문제 기록
summary=문제를 찾을 때만 켜세요. 끌 때까지 차 안에 두 가지를 남깁니다. 주행 기록: 길안내, 지나간 도로 이름, 차 위치(최근 16개, 150 MB까지, 재시동한 뒤부터). 시스템 로그: 폰 연결과 길안내 프로그램의 로그를 개인정보를 가리고(50 MB까지, 바로). Korea-TBT 폴더가 있는 USB를 꽂으면 USB로 옮기고 차 안에서 지웁니다. 꺼 두어도 무선 받기 화면과 무선 업데이트는 됩니다.
default=0
package=korea.tbt
applies=restart" || exit 1
S=$D/settings
# 0.4.0 (approval 247): three settings are gone. What was chosen for them goes too: the distances are always in the car's unit, the side streets of a
# merged junction in the stock's order, the crossroad ahead's lanes go with tbt_lane_words. tbt_syslog never stood in the file.
if grep -q '^tbt_units=' $S 2>/dev/null || grep -q '^tbt_side=' $S 2>/dev/null || grep -q '^tbt_lane_ahead=' $S 2>/dev/null; then
    while IFS= read -r l || [ -n "$l" ]; do
        case $l in tbt_units=*|tbt_side=*|tbt_lane_ahead=*) ;; *) print -r -- "$l" || exit 1 ;; esac
    done < $S > $S.new && chmod 644 $S.new && mv $S.new $S || exit 1
fi
rm -f $D/switches/tbt_units $D/switches/tbt_side $D/switches/tbt_lane_ahead
# tbt_one is off without a line (approval 278). A car with a registered phone and no line had it on (until 1.0.0): it stays on
if ! grep -q '^tbt_one=' $S 2>/dev/null; then
    a=; [ ! -f $D/tbt-one ] || IFS= read -r a < $D/tbt-one
    case $a in ??:??:??:??:??:??*)
        {
            [ ! -f $S ] || while IFS= read -r l || [ -n "$l" ]; do print -r -- "$l" || exit 1; done < $S
            print -r -- "tbt_one=1" || exit 1
        } > $S.new && chmod 644 $S.new && mv $S.new $S || exit 1 ;;
    esac
fi
# 1.1.0 (approvals 324, 326): nothing lets every phone in for 5 minutes or opens the page at the first link any more: what older versions left of that goes
rm -f $D/tbt-one-all $D/tbt-one-all.new
rm -f /data/nemesis/tbt-record/.first-link
# 0.4.1 (approval 254): the roads registered by name are not read any more
rm -f $D/tbt-roads $D/tbt-roads.new
# 0.4.0 (approvals 242, 245): the map of the forks (OpenStreetMap, NOTICE.md) goes where the navigation app can read it. Without room for it the app
# goes on without that map: the install does not stop for it
if cat files/osm.map > $D/osm.map.new 2>/dev/null && chmod 644 $D/osm.map.new; then mv $D/osm.map.new $D/osm.map; else rm -f $D/osm.map.new $D/osm.map; fi
# EPP until 4.1.3 could give CarPlay and Android Auto one size (scale_mode=0: scale_global), and projection.carplay-aa still goes
# by that: then the two sizes of ours would do nothing. Each gets that size as its own, once, as EPP 4.1.4 does
if grep -q '^scale_mode=' $S 2>/dev/null || grep -q '^scale_global=' $S 2>/dev/null; then
    mode= both=
    while IFS='=' read -r k v || [ -n "$k" ]; do case $k in scale_mode) mode=${mode:-$v} ;; scale_global) both=${both:-$v} ;; esac; done < $S
    [ "$mode" = 0 ] || both=
    {
        while IFS= read -r l || [ -n "$l" ]; do
            case $l in
                scale_mode=*|scale_global=*) continue ;;
                carplay_scale=*|aa_scale=*) [ -z "$both" ] || continue ;;
            esac
            print -r -- "$l"
        done < $S
        [ -z "$both" ] || print -r -- "carplay_scale=$both
aa_scale=$both"
    } > $S.new && chmod 644 $S.new && mv $S.new $S || exit 1
fi
# Our page in NEMESIS Manager starts with the values in use. One that does not fit is left at its default there, and the
# page reads them all again when it opens (read=)
sh ./scripts/settings.sh | while IFS= read -r l; do nemesis setting set korea.tbt "${l%%=*}" "${l#*=}" >/dev/null 2>&1 </dev/null; done
exit 0
