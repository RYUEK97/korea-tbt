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
addsw tbt_units "name=거리 단위
summary=계기판과 HUD에 나오는 거리의 단위입니다. 재시동하면 적용됩니다.
default=0
choices=차 설정 따름|킬로미터|마일
package=korea.tbt
applies=restart" || exit 1
addsw tbt_offset "name=거리 보정
summary=계기판과 HUD에 나오는 남은 거리와 막대에 더하거나 뺍니다. 표시된 거리가 다 줄기 전에 교차로에 닿으면 -, 지나치게 일찍 0이 되면 +를 고르세요. 그림이 바뀌는 때는 그대로입니다. 재시동하면 적용됩니다.
default=0
choices=끔|-20 m|-10 m|+10 m|+20 m
package=korea.tbt
applies=restart" || exit 1
addsw tbt_map "name=차 지도의 교차로 모양
summary=차 지도에서 읽은 옆길, 지하차도, 고가를 안내 그림에 보여 줍니다. 내비 앱이 갑자기 종료되면 저절로 꺼집니다. 다시 쓰려면 끄고 재시동한 뒤 켜고 한 번 더 재시동하세요.
default=1
package=korea.tbt
applies=restart" || exit 1
addsw tbt_side "name=묶은 교차로 곁길을 순정처럼
summary=여러 지점이 묶인 교차로의 곁길을 순정 내비와 같은 순서로 골라 그립니다. 끄면 둘레의 길을 모두 그립니다.
default=1
package=korea.tbt
applies=restart" || exit 1
addsw tbt_lane_words "name=차로를 글자로 보여 주기
summary=카플레이의 차로 안내를 좌회전 2,3차로 모양으로 도로 이름과 번갈아 보여 줍니다. 계기판이 차로 화살표를 그리는 차에서는 꺼도 됩니다. 끄면 도로 이름만 나옵니다.
default=1
package=korea.tbt
applies=restart" || exit 1
addsw tbt_lane_ahead "name=전방교차로 차로 표시
summary=회전 전에 직진으로 지나는 교차로의 차로도 전방교차로 2,3차로 모양으로 보여 줍니다. 차로를 글자로 보여 주기가 켜져 있을 때만 됩니다.
default=1
package=korea.tbt
applies=restart" || exit 1
addsw tbt_angle "name=회전 각도 보내기 (AR HUD용)
summary=회전 그림이 떠 있는 동안 도는 각도를 나침반 값으로 보냅니다. AR HUD가 있는 차를 위한 것이며 차에서 확인하지 않았습니다. 계기판 나침반이 이상하면 끄세요.
default=1
package=korea.tbt
applies=restart" || exit 1
addsw tbt_one "name=내 폰만 카플레이
summary=무선 받기 화면에서 등록한 폰만 무선 카플레이에 붙습니다. 다른 폰은 음악과 통화만 됩니다. 등록한 폰이 없으면 모든 폰이 붙습니다. 폰을 바꿨으면 끄고 연결한 뒤 새 폰을 등록하고 다시 켜세요.
default=1
package=korea.tbt
applies=connect" || exit 1
addsw tbt_offer "name=카플레이 다시 연결 요청
summary=무선으로 연결됐는데 45초가 지나도 카플레이 화면이 안 뜨면 한 번 더 연결을 요청합니다(최대 2번). 내 폰만 카플레이가 켜져 있고 폰을 등록했을 때만 됩니다. 차에서 확인하지 않은 기능입니다.
default=0
package=korea.tbt
applies=connect" || exit 1
addsw tbt_record "name=주행 기록
summary=문제를 찾을 때만 켜세요. 길안내, 지나간 도로 이름, 차 위치를 차 안에 최근 16개, 모두 150 MB까지 기록합니다. Korea-TBT 폴더가 있는 USB를 꽂으면 USB로 옮기고 차 안에서 지웁니다. 꺼 두어도 무선 받기 화면과 무선 업데이트는 됩니다.
default=0
package=korea.tbt
applies=restart" || exit 1
# EPP until 4.1.3 could give CarPlay and Android Auto one size (scale_mode=0: scale_global), and projection.carplay-aa still goes
# by that: then the two sizes of ours would do nothing. Each gets that size as its own, once, as EPP 4.1.4 does
S=$D/settings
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
