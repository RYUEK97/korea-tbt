#!/system/bin/sh
# 주행 기록 무선 받기 (1.7.2, 승인 66): 차의 무선 CarPlay 와이파이로 아이폰 Safari가 http://<차 주소>:8099 를 열어 주행 기록을 zip으로 받는다.
#  늘 켜 두지 않는다. 열리는 때:
#   0.4.2(승인 262): P단에서만 연다(files/k7logs.jar의 K7Gear가 차에 묻는다). P단에서 빼면 닫고, 다시 넣으면 남은 시간만큼 다시 연다.
#   P단인지 알 수 없는 차에서는 괄호 안의 시간을 그때부터 센다.
#   - 길안내가 끝난 뒤 P단에 넣으면 3분 (7분. svc/record.sh가 안내 끝을 보고 "open 420 auto 180"을 부른다. 새 안내가 시작되면 "close"로 닫는다)
#   - 1.7.8(승인 101): 시동 뒤 무선 카플레이가 처음 연결될 때 P단이면 1분, 시동마다 한 번 (1분. svc/record.sh가 "open 70 auto 60 now"를
#     부른다: 10초는 준비 시간. 안내 중이거나 이미 출발했으면 열지 않고, 새 안내가 시작되면 위와 같이 닫는다)
#   - NEMESIS 관리자에서 이 패키지를 실행하면 P단에서 5분 (5분. 인자 없이 실행, 안내 중이어도 열린다)
#  받는 중인 파일은 창이 끝나도 끝까지 보낸다(최대 10분 더). 차가 다른 와이파이에 접속해 있으면 열지 않는다.
#  1.7.3(승인 80): 화면에 패키지 버전과 지도 읽기 상태(켜짐, 꺼짐과 그 이유) 한 줄. 상태는 기록기(record.sh)가 남긴 .map-state에서 읽는다.
#  1.7.4(승인 84): 화면에서 기록을 하나씩, 또는 받은 기록을 한 번에 지운다(아이폰에서 한 번 더 묻는다). 기록 중인 주행은 지우지 않는다.
#  1.7.4(승인 83): 화면에서 새 버전 파일을 올린다. 프로그램(K7Logs)이 검사하고, 여기 "ask"가 차 화면에 묻는다. "예"일 때만 NEMESIS의
#   설치 대기열에 넘긴다. 안내 중이거나 안내 중인지 모르면(record.sh가 멈춤) 묻지 않는다. 60초 답이 없거나 P단에서 빼면(0.4.2) 그만둔다.
#  내보내는 것: 주행 기록 폴더(/data/nemesis/tbt-record)의 log.txt, turns.txt, summary.txt와 (1.7.2.2, "모두 받기"에만) 지난 창들의 기록 wifi-log.txt만. 받아도 차 안에서 지우지 않는다.
#  비밀번호는 없다. 차 자신의 와이파이(무선 CarPlay용) 주소에서만, 그 와이파이에 붙은 기기에게만 답한다.
#  방화벽: 우리 규칙 하나(wlan0, tcp 8099)를 창이 열린 동안만 넣는다. 무선 기능 패키지(wireless.projection)의 NEM_WPP는 INPUT의
#   첫 줄이어야 하므로 그 뒤에 넣고, 닫을 때 뺀다.
#   logs.sh                  NEMESIS 관리자의 실행: 5분 열기, 주소를 알려 준다
#   logs.sh open <초> <auto|launch> [P단에서의 초] [now: 지금 P단일 때만]
#   logs.sh close            안내 끝으로 열린 창을 닫는다(실행으로 연 창은 그대로)
#   logs.sh ask <zip> <버전> <지금 버전>   차 화면에 묻고 설치 대기열에 넘긴다(K7Logs가 부른다). 끝 번호: 0 넘김, 2 아니요, 3 답 없음,
#                            4 안내 중이거나 모름, 5 NEMESIS가 받지 않음, 6 받기 화면이 끝남, 7 /system을 직접 고치는 패키지, 8 P단이 아님
#   logs.sh all <초>         모든 폰 허용: 그만큼 열거나(K7Logs가 부른다), 0이면 거둔다
#  1.8.2(승인 124): 화면에서 우리 스위치를 켜고 끈다. 관리자에서 실행하면 5분 동안은 "내 폰만
#   카플레이"가 켜져 있어도 모든 폰이 붙을 수 있다: 새 폰이 이 화면에 들어와 등록할 수 있게. 끝나는 때를 $ALL에 적고 CarPlay 앱
#   (epp/KorOneStore)이 읽는다. 등록과 스위치는 그대로이고, 그동안 붙은 폰은 5분이 지나도 끊지 않는다(다음 연결부터 다시 막는다).
#  1.8.3(승인 127, 129): 화면에서 길안내 스위치, 거리 단위, 화면 크기도 바꾸고, 상태를 보고, 시스템 로그(svc/syslog.sh)를 켜고 끄고 받고 지운다.
#   logs.sh status           화면의 상태 표시(K7Logs가 부른다). 읽기만: "pkg <id> <버전>", "safe <0-3>", "lp <대상> <상태>", 끝에 "end"
#   logs.sh stop             모두 끝낸다(패키지 제거·업데이트)
#  Korea TBT 0.0.1(승인 133, 135): 주행 기록은 꺼진 채로 시작하고, 이 화면은 주행 기록을 꺼도 그대로 열린다. 위의 버전과 승인 번호는
#   바탕이 된 K7용 판의 것이다(NOTICE.md).
export PATH=/data/nemesis/bin:/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin:$PATH
export LD_LIBRARY_PATH=/vendor/lib:/system/lib
umask 077
H=${0%/*}
case "$H" in "$0") H=. ;; esac
case "$H" in /*) ;; *) H=$PWD/$H ;; esac
D=${K7_D:-/data/nemesis/tbt-record}
T=${K7_LT:-/dev/k7logs}   # 메모리에 있는 곳: 차를 끄면 없어진다
JAR=${K7_JAR:-$H/../files/k7logs.jar}
PORT=8099
DEV=${K7_DEV:-wlan0}
STEP=${K7_LSTEP:-5}
WAIT=${K7_LWAIT:-3}       # 안내가 잠깐 끊겼다 이어지는 경우(네이버: 0초~42초 뒤 다시 1)에 헛되이 켜지 않게 조금 기다린다
KEEPLOG=65536
SESSION=${K7_SESSION:-/data/nemesis/usb-session} # NEMESIS가 확인 창의 답을 받는 폴더(앱이 쓸 수 있게 열려 있다)
ASK=${K7_ASK:-60}         # 답을 기다리는 초(USB 설치와 같다)
PKG=korea.tbt
ALL=${K7_ALL:-/data/nemesis/epp/tbt-one-all} # 모든 폰 허용: 시동 번호, 끝나는 때(켜진 뒤 초)
OWN=${K7_OWN:-/data/nemesis/epp/tbt-one}      # 등록한 폰(K7Logs가 쓴다)

up() { local u r; read -r u r < /proc/uptime; print -r -- "${u%%.*}"; }
note() { log -p i -t EPP-LOGS "$*" 2>/dev/null; } # 주행 기록에 남는 줄(숫자만)
say() { print -r -- "$(date '+%m-%d %H:%M:%S') $*" >> "$T/log.txt"; }
until_() { local v; v=$(cat "$T/$1" 2>/dev/null); case "$v" in ''|*[!0-9]*) v=0 ;; esac; print -r -- "$v"; }
live() { # 열려 있어야 할 창이 있는지
    local k e
    for k in auto launch; do
        e=$(until_ $k)
        [ "$e" = 0 ] || [ "$(until_ $k.done)" = "$e" ] && continue
        # P단을 아는 차: K7Logs가 P단에 있은 시간을 세고 다 쓰면 .done을 남긴다
        [ -e "$T/gear" ] || [ "$e" -gt "$(up)" ] && return 0
    done
    return 1
}
ours() { # <pid> <말>: 그 번호가 아직 우리 것인지
    case "$1" in ''|*[!0-9]*) return 1 ;; esac
    grep -q "$2" "/proc/$1/cmdline" 2>/dev/null
}
stop_j() { # app_process가 껍데기 스크립트인 차가 있어 번호가 아니라 이름으로 찾는다
    local c p
    for c in /proc/[0-9]*/cmdline; do
        grep -q K7Logs "$c" 2>/dev/null || continue
        p=${c#/proc/}; p=${p%/cmdline}
        [ "$p" = "$$" ] || kill "$p" 2>/dev/null
    done
}
rule() { iptables "$@" -i "$DEV" -p tcp --dport $PORT -j ACCEPT 2>>"$T/log.txt"; }
rules() { iptables -S INPUT 2>/dev/null | while IFS= read -r l; do case "$l" in *"-i $DEV "*"--dport $PORT "*) print -r -- x ;; esac; done; }
open_fw() {
    local l at=1
    # 순정 방화벽이 아직 올라오는 중이면 다음에
    [ "$(getprop sys.boot_completed)" = 1 ] || return
    case $(getprop init.svc.iptrules) in running|restarting) return ;; esac
    [ -n "$(rules)" ] && return
    l=$(iptables -S INPUT 2>/dev/null | while IFS= read -r l; do case "$l" in "-A "*) print -r -- "$l"; break ;; esac; done)
    case "$l" in "-A INPUT -j NEM_WPP") at=2 ;; esac
    rule -I INPUT $at && say "firewall: port $PORT open on $DEV (line $at)"
}
close_fw() {
    local n=0
    while [ -n "$(rules)" ] && [ "$n" -lt 8 ]; do rule -D INPUT; n=$((n + 1)); done
    [ -z "$(rules)" ] && say "firewall: port $PORT closed" || say "firewall: port $PORT NOT closed"
}
keep_log() { # 마지막 창들의 기록을 차 안에 조금 남긴다(USB로 옮길 때 함께 간다): 문제가 생기면 보려고
    local f=$D/.wifi-log.txt s
    [ -d "$D" ] || return
    s=$(ls -ln "$f" 2>/dev/null); set -- $s
    case "$5" in ''|*[!0-9]*) s=${4:-0} ;; *) s=$5 ;; esac
    case "$s" in ''|*[!0-9]*) s=0 ;; esac
    if [ "$s" -gt "$KEEPLOG" ]; then cat "$T/log.txt" > "$f" 2>/dev/null; else cat "$T/log.txt" >> "$f" 2>/dev/null; fi
}
parked() { # P단이거나, P단인지 알 수 없는 차(K7Logs가 $T/gear에 적는다)
    local g=
    read -r g 2>/dev/null < "$T/gear"
    [ "$g" != 0 ]
}
guiding() { # 안내 중이거나, 이번 시동에 기록기가 적은 것이 없어 모르면 참
    local b= s= x=
    [ -f "$D/.guiding" ] || return 0
    { read -r b; read -r s; } < "$D/.guiding"
    read -r x < "${K7_BOOT:-/proc/sys/kernel/random/boot_id}"
    [ -n "$x" ] && [ "$b" = "$x" ] && [ "$s" = 0 ] && return 1
    return 0
}
toast() {
    am broadcast -a com.hkmc.intent.action.TOAST -e com.hkmc.intent.extra.TOAST_MESSAGE "$1" \
        --ez com.hkmc.intent.extra.TOAST_POPUPSHOWING true >/dev/null 2>&1 </dev/null
}
all_phones() { # <초> 동안 모든 폰. CarPlay 앱이 읽어야 하므로 644(umask 077)
    local b=
    read -r b < "${K7_BOOT:-/proc/sys/kernel/random/boot_id}"
    [ -n "$b" ] || return 1
    { print -r -- "$b"; print -r -- "$(($(up) + $1))"; } > "$ALL.new" && chmod 644 "$ALL.new" && mv "$ALL.new" "$ALL" || { rm -f "$ALL.new"; return 1; }
    note "all phones $1 s"
}
running() { ours "$(cat "$T/run/pid" 2>/dev/null)" k7logs-loop; }
start_loop() {
    local S= b
    running && return 0
    rm -rf "$T/run"
    for b in /system/bin/busybox /system/xbin/busybox; do [ -x "$b" ] && "$b" setsid true >/dev/null 2>&1 && { S="$b setsid"; break; }; done
    ( cd /; $S sh "$H/${0##*/}" k7logs-loop </dev/null >/dev/null 2>&1 & )
}
open_() { # <초> <auto|launch> [P단에서의 초] [now]
    local n=$1 k=$2 p=${3:-$1} e
    case "$n" in ''|*[!0-9]*) return 1 ;; esac
    case "$p" in *[!0-9]*) return 1 ;; esac
    case "$k" in auto|launch) ;; *) return 1 ;; esac
    # 첫 연결의 1분은, P단을 기다리는 안내 끝의 3분을 대신하지 않는다
    [ "$4" = now ] && [ -e "$T/gear" ] && live && return 0
    mkdir -p "$T" && chmod 700 "$T" || return 1
    # 1.7.8: a window already open longer is not made shorter
    e=$(($(up) + n)); [ "$(until_ "$k")" -gt "$e" ] && return 0
    print -r -- "$p $4" > "$T/$k.p" || return 1
    rm -f "$T/$k.done"
    print -r -- "$e" > "$T/$k.new" && mv "$T/$k.new" "$T/$k" || return 1
    note "window open $k $n s"
    start_loop
}

case "$1" in
k7logs-loop)
    mkdir "$T/run" 2>/dev/null || exit 0
    print -r -- $$ > "$T/run/pid"
    finish() { # <all>: 신호로 끝날 때는 모두 지운다. 스스로 끝날 때는 그 사이에 새로 열린 창이 있으면 다시 켠다
        trap '' 1 2 15
        stop_j
        close_fw
        say "end"
        note "window closed"
        keep_log
        rm -rf "$T/run"
        if [ -z "$1" ] && live; then start_loop; else rm -rf "$T"; fi
        exit 0
    }
    trap 'finish all' 1 2 15
    sleep "$WAIT"
    # 1.7.3 (승인 80): 받기 화면에 보일 패키지 버전. 관리자 목록의 버전 칸("id|이름|n|종류|버전|...", record.sh의 summary와 같은 곳)
    VER=$(nemesis pkg-list 2>/dev/null </dev/null | while IFS= read -r l; do
        case "$l" in "$PKG|"*) l=${l#*\|}; l=${l#*\|}; l=${l#*\|}; l=${l#*\|}; print -r -- "${l%%\|*}"; break ;; esac; done)
    case "$VER" in ''|*[!0-9A-Za-z._-]*) VER=- ;; esac
    while live; do
        CLASSPATH=$JAR app_process /system/bin K7Logs $PORT "$D" "$T" "$DEV" "$VER" "$H/${0##*/}" </dev/null >>"$T/log.txt" 2>&1 &
        JP=$!
        was=
        while kill -0 "$JP" 2>/dev/null; do
            at=$(cat "$T/state" 2>/dev/null)
            # the rule only while the program listens (or still sends): not without the hotspot, not on another network
            case "$at" in ''|none|client|wait) [ -n "$(rules)" ] && close_fw ;; *) open_fw ;; esac
            if [ -n "$at" ] && [ "$at" != "$was" ]; then
                was=$at
                case "$at" in none|client|wait|finishing) note "server $at" ;; *) note "server listening" ;; esac
            fi
            sleep "$STEP"
        done
        rm -f "$T/gear"
        # 끝나는 사이에 창이 다시 열렸으면 한 번 더
    done
    finish
    ;;
open)
    open_ "$2" "$3" "$4" "$5" || exit 1
    ;;
close)
    if [ -e "$T/auto" ]; then rm -f "$T/auto" "$T/auto.p" "$T/auto.done"; note "window close auto"; fi
    ;;
ask) # 승인 83
    z=$2 v=$3 was=$4 s=$SESSION/tbt-update
    # app_process(K7Logs)가 남긴 값을 NEMESIS의 설치 작업에 물려주지 않는다
    unset CLASSPATH NO_ADDR_COMPAT_LAYOUT_FIXUP
    [ -f "$z" ] || exit 5
    guiding && exit 4
    parked || exit 8
    case "$(nemesis pkg-info "$z" 2>/dev/null </dev/null)" in *syswrite=1*) exit 7 ;; esac
    mkdir -p "$s" && chmod 777 "$SESSION" "$s" || exit 5
    rm -f "$s/reply"
    # USB로 설치할 때와 같은 창(confirm_reinstall). am은 멈출 수 있어 기다리지 않는다
    am start -n com.nemesis.manager/.DialogActivity -f 0x10000000 --es nemesis_mode confirm_reinstall --es nemesis_id "$PKG" \
        --es nemesis_name "Korea TBT $v (지금 $was)" \
        --es nemesis_note "설치가 끝나고 다시 시작될 때까지 P단에 두세요" --es session_dir "$s" >/dev/null 2>&1 </dev/null &
    n=0 r=
    while [ "$n" -lt "$ASK" ]; do
        running || exit 6 # 패키지가 지워지거나 받기 화면이 끝났다
        if guiding; then toast "길안내가 시작되어 업데이트를 취소했습니다"; exit 4; fi
        if ! parked; then toast "P단에서 빼서 업데이트를 취소했습니다"; exit 8; fi
        r=$(cat "$s/reply" 2>/dev/null)
        case "$r" in yes*) break ;; ?*) exit 2 ;; esac
        sleep 1; n=$((n + 1))
    done
    case "$r" in yes*) ;; *) exit 3 ;; esac
    nemesis queue add --move "$z" </dev/null >>"$T/log.txt" 2>&1 || exit 5
    note "update queued"
    # 진행 상황은 NEMESIS의 패키지 관리자에
    am start -n com.nemesis.manager/.PackageManagerActivity -f 0x10000000 --es focus_id "$PKG" >/dev/null 2>&1 </dev/null
    ;;
status) # 승인 129
    unset CLASSPATH NO_ADDR_COMPAT_LAYOUT_FIXUP
    nemesis pkg-list 2>/dev/null </dev/null | while IFS= read -r l; do
        i=${l%%\|*}
        case "$i" in "$PKG"|projection.carplay-aa|wireless.projection|projection.wifi-recovery) ;; *) continue ;; esac
        l=${l#*\|}; l=${l#*\|}; l=${l#*\|}; l=${l#*\|}
        print -r -- "pkg $i ${l%%\|*}"
    done
    # health는 저절로 들어간 안전 모드(2 부팅 반복, 3 화면 재시작 반복)도 안다. livepatch status는 손으로 켠 것만
    nemesis health 2>/dev/null </dev/null | while IFS= read -r l; do case "$l" in safe=[0-3]) print -r -- "safe ${l#safe=}" ;; esac; done
    nemesis livepatch status 2>/dev/null </dev/null | while read -r a b; do case "$a" in /system/*) print -r -- "lp $a $b" ;; esac; done
    print -r -- end
    ;;
all)
    case "$2" in 0) rm -f "$ALL"; note "all phones off" ;; ''|*[!0-9]*) exit 1 ;; *) all_phones "$2" ;; esac
    ;;
stop)
    p=$(cat "$T/run/pid" 2>/dev/null)
    rm -f "$T/auto" "$T/launch" "$ALL"
    if ours "$p" k7logs-loop; then
        kill "$p" 2>/dev/null
        n=0; while ours "$p" k7logs-loop && [ "$n" -lt 15 ]; do sleep 1; n=$((n + 1)); done
    fi
    stop_j
    [ -d "$T" ] && { close_fw; rm -rf "$T"; }
    ;;
'')
    # NEMESIS 관리자의 실행: 여기서 찍는 글이 화면에 뜬다
    if ! open_ 300 launch; then print -r -- "무선 받기 화면을 열지 못했습니다"; exit 1; fi
    CLASSPATH=$JAR app_process /system/bin K7Logs gear "$D" >/dev/null 2>&1 </dev/null
    g=$? # 11 P단, 10 아님, 그 밖은 모름
    w="무선 받기 화면을 5분 동안 엽니다" t=
    [ "$g" = 10 ] && w="P단에 넣으면 무선 받기 화면이 5분 동안 열립니다" t="그때 "
    a=
    for l in $(ip -4 addr show "$DEV" 2>/dev/null); do
        case "$a" in inet) a=${l%%/*}; break ;; esac
        a=$l
    done
    case "$a" in [0-9]*.[0-9]*.[0-9]*.[0-9]*) print -r -- "$w. 폰의 인터넷 앱에서 열 주소: http://$a:$PORT" ;;
        *) print -r -- "$w. 무선 카플레이가 연결되어 있어야 합니다" ;; esac
    # P단이 아니면 K7Logs가 P단에 넣을 때 허용한다
    if { [ "$g" = 10 ] || all_phones 300 2>/dev/null; } && [ -f "$OWN" ]; then print -r -- "${t}등록하지 않은 폰도 5분 동안 카플레이에 붙을 수 있습니다"; fi
    ;;
*)
    exit 1
    ;;
esac
exit 0
