#!/system/bin/sh
# 주행 기록(기본 꺼짐: 설정의 "문제 기록", tbt_record=1. 시스템 로그 svc/syslog.sh도 함께 켜진다)과, 켜고 끄는 것과 상관없이 늘 하는 "지켜보기".
#  지켜보기(파일로 남기지 않는다): 길안내가 시작되고 끝나는 것을 앱들의 줄에서 보고
#   - 무선 받기 화면(svc/logs.sh)을 안내가 끝나면 7분 열고, 새 안내가 시작되면 닫는다. 시동 뒤 무선 카플레이가 처음 연결되면 1분 연다
#   - 안내 중인지(0/1)를 시동 번호와 함께 .guiding에 적는다. 무선 업데이트가 안내 중에는 차 화면에 묻지 않으려고 읽는다
#   - 차 지도를 읽는지(.map-state)를 적는다. 받기 화면의 한 줄이 읽는다
#  주행 기록을 켜면: 안내 줄을 차 안에 남기고, Korea-TBT 폴더(K7 TBT를 쓰던 USB의 K7-TBT 폴더도 받는다, 둘 다 있으면 Korea-TBT)가 있는 USB를 꽂으면 그리로 옮긴다.
#   폴더는 길안내(카플레이, 안드로이드 오토, 순정 내비)가 시작될 때만 만든다. 시작 직전의 줄은 PRE줄까지 함께 적는다. 한 폴더 15만 줄,
#   모두 합쳐 150 MB. 주행 폴더마다 summary.txt(판, 안내 수, 지도 조회 수·평균·최대 ms, 지도 예외 수, 나침반 총 초, 튐 표시 수, 좌우회전이 보여 준 화살표대로였는지).
#   남기는 것: 폰이 보낸 안내(CarPlay_), 바꾼 그림(EPP-TBT), 순정 내비 값과 이름 칸의 글자(EPP-STOCK), 지도에서 읽은 값(EPP-MAP), 받기
#    화면의 줄(EPP-LOGS, 숫자만), "내 폰만 카플레이"가 다른 폰을 끊은 일(EPP-ONE, 폰 이름과 주소 없이), 자동 전환이 화면을 연 일과 열지 않은 까닭(EPP-AUTO, 1.0.1), 목적지까지 남은 거리, 차 위치(소수 6자리, 안내 중 1초마다와 안내가 바뀔 때).
#    log.txt에는 설치된 패키지와 그때의 설정값.
#   남기지 않는 것: 목적지 이름, 지금 달리는 도로 이름, 도착 예정 시각, 남은 시간, 폰의 이름과 주소.
#   안내 문구·다음 도로 이름·차 위치에는 지나간 길이 남으니 공개된 곳에 올리지 마세요. 차 안에도 그대로 남습니다.
#  차 안: /data/nemesis/tbt-record (최근 KEEP개, 모두 합쳐 MAXKB 이하). 시동 때 200 MB가 비어 있어야 남긴다(0.4.1, 승인 257). 남기다가 저장 공간이 꽉 차면 그 시동에서는 멈춘다(0.4.2, 승인 263). 넘으면 가장 오래 전에 쓴 것부터 지운다. 패키지를 지우면 함께 지운다.
#  USB: 꽂고 10초쯤 뒤 <USB>/Korea-TBT/<날짜-시각>/에 USB에 아직 다 없는 기록을 복사하고, 크기를 확인한 뒤 차 안에서 지운다
#   (가장 최근 것은 기록 중일 수 있어 차 안에 남기고, 다음에 꽂을 때 늘어난 만큼 다시 복사한다). 문제 기록을 꺼도 남은 것은 옮긴다.
#   시스템 로그 파일(가린 것)도 그 폴더의 syslog/로 같은 방법으로 옮긴다(0.4.0, 승인 246). 쓰고 있는 파일은 차 안에 남는다.
#   record.sh clear  deletes the drives in the car, but the one being written (scripts/logs-clear.sh, K7Logs has its own)
#   record.sh        the service
#   record.sh stop   ends what a stopped service left behind (the service manager ends only the shell)
export PATH=/data/nemesis/bin:/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin:$PATH
export LD_LIBRARY_PATH=/vendor/lib:/system/lib
umask 077
D=${K7_D:-/data/nemesis/tbt-record}
SET=${K7_SET:-/data/nemesis/epp/settings}
SD=${K7_SD:-/data/nemesis/tbt-syslog} # svc/syslog.sh's files
UV=${K7_U:-/storage/usb0 /storage/usb1 /storage/usb2}
KEEP=16        # drives kept in the car
MAXKB=153600   # all of them together at most, in KB (150 MB; until 1.7.1.1 100 MB): the oldest go first
MAXLINES=150000 # of one file, about 17 MB, 1.5 h (until 1.7.1.1 60000)
PRE=40         # lines from before the guidance started that go into its folder
DIAG=16        # and the map helper's lines of its start and end and EPP-ONE's from before, kept apart (1.7.2.1, approval 74; 0.1.1, 192)
LOGS=${K7_LOGS:-${0%/*}/logs.sh} # the wireless fetch (approval 66)
LT=${K7_LT:-/dev/k7logs}
JAR=${K7_JAR:-${0%/*}/../files/k7logs.jar}
CONF=${K7_CONF:-${0%/*}/../scripts/settings.sh} # prints the settings in force (approval 189)
AFTER=420      # s the wireless fetch stays open after a guidance ended
FIRST=70       # and after the first wireless CarPlay link of this start of the car: 1 minute, and 10 s for the page to come up
NOW=${K7_NOW:-/data/data/com.daudio.app.dipo/files/tbt-now} # the phone that has the link, boot id first (epp/KorOneStore.now)
ENGINE=${K7_ENGINE:-/data/data/com.mnsoft.navi/files/epp_engine.txt} # another map engine than the K7's: how it differs (epp/EngineDiff, 0.4.2, approval 269)
nl='
'
GAP=30         # minutes without a line: the next drive

toast() {
    am broadcast -a com.hkmc.intent.action.TOAST -e com.hkmc.intent.extra.TOAST_MESSAGE "$1" \
        --ez com.hkmc.intent.extra.TOAST_POPUPSHOWING true >/dev/null 2>&1
}

# the reader has K7TBTREC in its arguments
# 1.0.99 (approval 294): one grep finds them all (until 1.0.3 one for each process, about 270 a script at every start of the car).
# [R]: the grep itself does not match. A car whose grep has no -l: one by one as before; the grep looking for it ends itself at worst
sweep() {
    local c p
    if [ "$(grep -l grep /proc/self/cmdline 2>/dev/null)" = /proc/self/cmdline ]; then
        for c in $(grep -l 'K7TBT[R]EC' /proc/[0-9]*/cmdline 2>/dev/null); do
            p=${c#/proc/}; p=${p%/cmdline}
            [ "$p" = "$$" ] || kill "$p" 2>/dev/null
        done
        return
    fi
    for c in /proc/[0-9]*/cmdline; do
        grep -q K7TBTREC "$c" 2>/dev/null || continue
        p=${c#/proc/}; p=${p%/cmdline}
        [ "$p" = "$$" ] || kill "$p" 2>/dev/null
    done
}

size() { # of a file, 0 when there is none
    [ -f "$1" ] || { print -r -- 0; return; }
    set -- $(ls -ln "$1" 2>/dev/null)
    # toolbox has the size fourth, others fifth
    case "$5" in ''|*[!0-9]*) print -r -- "$4" ;; *) print -r -- "$5" ;; esac
}

settings_now() { # 0.1.1 (approval 189): our settings in one line, "name=value" as NEMESIS Manager shows them (a choice by its number, a size in percent)
    local l s=
    for l in $(sh "$CONF" 2>/dev/null </dev/null); do
        case "$l" in tbt=*|tbt_*=*|carplay_scale=*|aa_scale=*) s="$s $l" ;; esac
    done
    print -r -- "${s:- not known}"
}
open_one() { # a folder for this drive; the oldest go
    local s n o # d: keep()'s
    s=$(date +%Y%m%d-%H%M%S 2>/dev/null </dev/null)
    d=$D/${s:-run}; n=0
    while [ -e "$d" ]; do n=$((n + 1)); d=$D/${s:-run}-$n; done
    mkdir -p "$d" 2>/dev/null || { d=; return 1; }
    OUT=$d; lines=0
    print -r -- "$d" 2>/dev/null > "$D/.current" || return 1 # the folder being written: the clean-up leaves it, whatever the car's clock says
    print -r -- "Korea TBT record package $(getprop ro.build.product 2>/dev/null) / $(getprop ro.build.display.id 2>/dev/null)" 2>/dev/null > "$d/log.txt" || return 1
    nemesis pkg-list >> "$d/log.txt" 2>/dev/null </dev/null # not from the pipe of lines
    # the apps read theirs once after the car starts: a change since then does not count yet, so the ones from then are told as well
    s=$(settings_now)
    print -r -- "settings$s" >> "$d/log.txt"
    [ "$s" = "$SETS" ] || print -r -- "settings when the recorder started$SETS" >> "$d/log.txt"
    [ ! -f "$ENGINE" ] || { print -r -- "map engine, against the K7's"; cat "$ENGINE"; } >> "$d/log.txt" 2>/dev/null
    sum_reset
    # the oldest go, by when they were written (the car's clock can start at 2015 after a boot): never the folder just made
    # at most once for each folder there was; a folder that will not go ends it (the record goes on)
    set -- "$D"/*/
    n=$#
    while [ "$n" -gt 0 ]; do
        n=$((n - 1))
        set -- "$D"/*/
        if [ $# -le "$KEEP" ]; then
            [ $# -gt 1 ] && [ "$(total)" -gt "$MAXKB" ] || break
        fi
        o=$(oldest "$d")
        [ -n "$o" ] || break
        rm -r "$o" 2>/dev/null
        [ -e "$o" ] && break
    done
    return 0
}
stamp() { # the file of a drive that was written last
    if [ -f "$1/turns.txt" ]; then print -r -- "$1/turns.txt"; else print -r -- "$1/log.txt"; fi
}
oldest() { # the drive written longest ago, but $1
    local d o=
    for d in "$D"/*/; do
        d=${d%/}
        [ -d "$d" ] && [ "$d" != "$1" ] || continue
        if [ -z "$o" ] || [ "$(stamp "$o")" -nt "$(stamp "$d")" ]; then o=$d; fi
    done
    print -r -- "$o"
}
newest() { # the drive being written (open_one's note), else the one written last
    local d n=
    n=$(cat "$D/.current" 2>/dev/null)
    if [ -n "$n" ] && [ -d "$n" ]; then print -r -- "$n"; return; fi
    n=
    for d in "$D"/*/; do
        d=${d%/}
        [ -d "$d" ] || continue
        if [ -z "$n" ] || [ "$(stamp "$d")" -nt "$(stamp "$n")" ]; then n=$d; fi
    done
    print -r -- "$n"
}
total() { # KB of all the drives in the car
    local d f s=0
    for d in "$D"/*/; do
        for f in "$d"log.txt "$d"turns.txt; do s=$((s + $(size "$f"))); done
    done
    print -r -- $(((s + 1023) / 1024))
}

# 1.7.1 (approval 58): the drive's numbers in summary.txt beside its lines, counted as they come (no reading of the file again):
# the package's version, the turns (the phone's turn number changed), the map's lookups (its "lookups" lines: how many, the mean and the
# most ms), its exceptions ("lookup error", "stopped:"), the compass in all (s) and the jump marks (approval 57). Numbers only
sum_reset() {
    local l
    s_ver=; s_turn=; s_turns=0; s_looks=0; s_ms=0; s_most=0; s_err=0; s_cms=0; s_jumps=0; s_ok=0; s_bad=0; s_left=0; s_open=0
    # 1.7.2 (approval 71): the version field of the package's line, "id|name|n|type|version|..." (until 1.7.1.1 what came after the
    # last "turn-by-turn" of the line: the icon's path)
    while IFS= read -r l; do
        case "$l" in korea.tbt\|*) l=${l#*\|}; l=${l#*\|}; l=${l#*\|}; l=${l#*\|}; s_ver=${l%%\|*} ;; esac
    done < "$OUT/log.txt"
    sum_write
}
sum_write() {
    {
        print -r -- "version $s_ver"
        print -r -- "turns $s_turns"
        print -r -- "lookups $s_looks mean $((s_looks > 0 ? s_ms / s_looks : 0)) ms most $s_most ms"
        print -r -- "map errors $s_err"
        print -r -- "compass $(((s_cms + 500) / 1000)) s"
        print -r -- "jumps $s_jumps"
        print -r -- "turns driven as shown $s_ok different $s_bad left the route $s_left not known $s_open"
    } > "$OUT/summary.txt" 2>/dev/null
}
sum_line() {
    local l=$1 n a m
    case "$l" in
        *EPP-TBT*"): turn "[0-9]*" type "*)
            n=${l#*): turn }; n=${n%% *}
            [ "$n" = "$s_turn" ] && return 0
            s_turn=$n; s_turns=$((s_turns + 1)) ;;
        *EPP-TBT*"): kor turn "[0-9]*" type "*) # 0.1.1 (approval 193): Android Auto's (epp/KorTurn)
            n=${l#*): kor turn }; n=a${n%% *}
            [ "$n" = "$s_turn" ] && return 0
            s_turn=$n; s_turns=$((s_turns + 1)) ;;
        *EPP-TBT*"): aa guidance "*) s_turn=; return 0 ;; # its numbers begin anew
        *EPP-TBT*"): jump "*) s_jumps=$((s_jumps + 1)) ;;
        *EPP-TBT*"): compass "[0-9]*" ms"*)
            n=${l#*): compass }; n=${n%% *}
            case "$n" in ''|*[!0-9]*) return 0 ;; esac
            s_cms=$((s_cms + n)) ;;
        *EPP-MAP*"): lookups "[0-9]*" took "*)
            n=${l#*): lookups }; n=${n%% *}; a=${l#* took }; a=${a%% *}; m=${l#*, most }; m=${m%% *}
            case "$n" in ''|*[!0-9]*) return 0 ;; esac
            case "$a" in ''|*[!0-9]*) return 0 ;; esac
            case "$m" in ''|*[!0-9]*) return 0 ;; esac
            s_looks=$((s_looks + n)); s_ms=$((s_ms + n * a)); [ "$m" -gt "$s_most" ] && s_most=$m ;;
        *EPP-MAP*"): lookup error "*|*EPP-MAP*"): stopped: "*) s_err=$((s_err + 1)) ;;
        # 0.3.0 (approval 216): how the left and right turns really went against the arrow shown (epp/TurnCheck); 0.3.4 (approval 231): left the route
        *EPP-MAP*"): check turn "*)
            case "$l" in *" right") s_ok=$((s_ok + 1)) ;; *" different") s_bad=$((s_bad + 1)) ;; *" left the route") s_left=$((s_left + 1)) ;; *) s_open=$((s_open + 1)) ;; esac ;;
        *) return 0 ;;
    esac
    sum_write
}

# 1.7.2 (approvals 66, 68): whether a guidance runs, from the lines: the phone's (mRouteGuidanceState not 0) or the car's own (its turn
# picture neither 0 nor the compass 8; the search picture 9 alone, as for 2 s after the car starts, changes nothing), or Android Auto's
# (0.0.1, epp/KorNavi: "aa guidance 0/1"). nav, stk, aa: 0 or 1. 0.3.0 (approval 195): with the recorder off the phone's comes from our own
# line of a start or an end alone (epp/KorTbt: "guidance 0/1"), and the phone app's many lines are not asked for at all. 0.3.1 (approval
# 223): that line comes with the guidance switched off (tbt=0) as well.
# When the last of them ends the wireless fetch opens for AFTER s, when one starts it closes (svc/logs.sh; the car's own navigation has
# no end signal: its picture goes to 8). Not for lines from before the recorder started (logcat gives its buffer first).
ofnow() { # <a line's minute of the day>: within a minute of the clock (K7_ANY: any, for the tests)
    local c t
    [ -n "$K7_ANY" ] && return 0
    c=$(date +%H%M 2>/dev/null </dev/null)
    case "$c" in [0-9][0-9][0-9][0-9]) ;; *) return 0 ;; esac
    t=$(((1${c%??} - 100) * 60 + 1${c#??} - 100 - $1)); [ "$t" -lt 0 ] && t=$((t + 1440))
    [ "$t" -le 1 ]
}
# 1.7.4 (approval 83): 0 or 1 with this start's boot id in .guiding, for the wireless update (svc/logs.sh ask, K7Logs.guiding): without
# a line of this start it counts as not known there, and nothing is installed
guiding() {
    local b=
    read -r b < "${K7_BOOT:-/proc/sys/kernel/random/boot_id}" 2>/dev/null
    { print -r -- "$b"; print -r -- "$1"; } > "$D/.guiding.new" 2>/dev/null && mv "$D/.guiding.new" "$D/.guiding" 2>/dev/null \
        || rm -f "$D/.guiding" 2>/dev/null # not written (0.4.2: a full disk): not known, never the old word
}
guiding_start() { # not guiding until a line says so; what this start of the car already has stays (the service started again)
    local b= x=
    read -r b < "${K7_BOOT:-/proc/sys/kernel/random/boot_id}" 2>/dev/null
    [ -f "$D/.guiding" ] && read -r x < "$D/.guiding"
    [ -n "$b" ] && [ "$b" = "$x" ] || guiding 0
}
# 1.7.8 (approval 101): the first wireless CarPlay link of this start of the car opens the wireless fetch, for
# fetching and above all updating before setting off. Once for each start (its boot id in .first-link, so also when this service starts
# again). Not while a guidance runs: it would close at the next one anyway, an update is refused then, and its end opens the page.
first_link() {
    local b= x= s=
    read -r b < "${K7_BOOT:-/proc/sys/kernel/random/boot_id}" 2>/dev/null
    [ -n "$b" ] || return 0
    [ -f "$D/.first-link" ] && read -r x < "$D/.first-link"
    [ "$x" = "$b" ] && { linked=1; return 0; }
    x=
    [ -f "$NOW" ] && read -r x < "$NOW" 2>/dev/null
    [ "$x" = "$b" ] || return 0
    linked=1
    print -r -- "$b" > "$D/.first-link" 2>/dev/null
    [ -f "$D/.guiding" ] && { read -r x; read -r s; } < "$D/.guiding"
    [ "$x" = "$b" ] && [ "$s" = 1 ] && return 0
    sh "$LOGS" open "$FIRST" auto </dev/null >/dev/null 2>&1
}
guide() {
    local n g=$((nav + stk + aa))
    case "${REC:-0}$1" in
        0*EPP-TBT*"): guidance 0"*) nav=0 ;;
        0*EPP-TBT*"): guidance 1"*) nav=1; aa=0 ;;
        *"mRouteGuidanceState 0"|*"mRouteGuidanceState = 0,"*) nav=0 ;;
        *"mRouteGuidanceState "[1-9]*|*"mRouteGuidanceState = "[1-9]*) nav=1; aa=0 ;; # one phone at a time: the other may have gone without a word
        *EPP-TBT*"): aa guidance 0"*) aa=0 ;;
        *EPP-TBT*"): aa guidance 1"*) aa=1; nav=0 ;;
        *EPP-STOCK*"): turn display "[0-9]*)
            n=${1#*"): turn display "}; n=${n%% *}
            case "$n" in 0|8) stk=0 ;; 9) ;; *) stk=1 ;; esac ;;
        *EPP-TBT*"): no guidance came"*)
            # 1.0.0 (approval 272): the phone said for 10 s or more that it guides, sent nothing and has stopped (epp/KorTbt.guiding): as an end
            [ "$g" = 0 ] && ofnow "$2" && sh "$LOGS" open "$AFTER" auto </dev/null >/dev/null 2>&1
            return 0 ;;
        *) return 0 ;;
    esac
    n=$((nav + stk + aa))
    if [ "$gd" != $((n > 0)) ]; then gd=$((n > 0)); guiding "$gd"; fi
    if [ "$g" -gt 0 ] && [ "$n" = 0 ]; then
        # only a line of now ($2: its minute of the day), not one of logcat's buffer from before
        ofnow "$2" || return 0
        sh "$LOGS" open "$AFTER" auto </dev/null >/dev/null 2>&1
    elif [ "$g" = 0 ] && [ "$n" -gt 0 ]; then
        # 1.7.2.1 (approval 75): as the opening, only by a line of now: until 1.7.2 an old start of logcat's buffer (the reader started
        # again) closed a window that was open
        [ -e "$LT/auto" ] && ofnow "$2" && sh "$LOGS" close </dev/null >/dev/null 2>&1
    fi
    return 0
}

# 1.7.3 (approval 80): the map helper's last line about itself ("ready ...", "stopped: <why>", "off by switch") with this start's
# boot id, for the wireless fetch's page (svc/logs.sh, K7Logs.map): a line from another start of the car does not count there
# 1.0.99 (approval 302): a third line "osm alone" while the car's own map is not read and the package's goes on ("osm: goes on alone", which
# comes right after the "stopped: ..." line; "osm: off, ..." ends it, and so does every new line of the map's state). $1 "": the state as it was
map_state() {
    local b= w= s=
    read -r b < "${K7_BOOT:-/proc/sys/kernel/random/boot_id}" 2>/dev/null
    if [ -n "$1" ]; then s=$1
    else
        # the state this start of the car has on file; without one there is nothing to add to
        [ -f "$D/.map-state" ] || return 0
        { read -r w; read -r s; } 2>/dev/null < "$D/.map-state"
        [ -n "$s" ] && [ "$w" = "$b" ] || return 0
    fi
    { print -r -- "$b"; print -r -- "$s"; if [ -n "$MOSM" ]; then print -r -- "$MOSM"; fi; } > "$D/.map-state.new" 2>/dev/null && mv "$D/.map-state.new" "$D/.map-state" 2>/dev/null
}
MOSM=

# 0.4.2 (approval 263): a line that could not be written: the disk is full. Until 0.4.1 every line then made a new folder and the oldest drives went
# for it. Nothing more is recorded in this start of the car (.why, which tells the page; empty when not even that could be written), nothing is
# deleted but the new drive's own folder while it has no line yet. The guidance is watched on
put() { # a line into the drive
    print -r -- "$1" 2>/dev/null >> "$OUT/turns.txt" && { lines=$((lines + 1)); return 0; }
    d=$OUT; full; return 1
}
full() {
    REC=
    print -r -- 5 2>/dev/null > "$D/.why"
    : 2>/dev/null > "$D/.current" # nothing is being written
    [ -z "$d" ] || [ -s "$d/turns.txt" ] || { rm -f "$d/log.txt" "$d/summary.txt" "$d/turns.txt"; rmdir "$d"; } 2>/dev/null
    OUT=; pre=; pren=0; diag=; diagn=0
}
keep() { # the lines of the guidance; the first guidance opens the file
    local l t h m now was d x
    OUT=; lines=0; was=-1; nav=0; stk=0; aa=0; gd=; pre=; pren=0; diag=; diagn=0
    while IFS= read -r l; do
        case "$l" in
            *EPP-TBT*|*EPP-MAP*|*EPP-STOCK*|*EPP-LOGS*|*EPP-ONE*|*EPP-AUTO*|*onLaneGuidanceInformation*) ;;
            *mDestinationName*|*mCurrentRoadName*|*mEstimatedTime*|*mTimeRemaing*|*itemCnt*|*componentId*) continue ;;
            *RouteGuidanceManeuverUpdate\ =\>*|*mLinkedLaneGuidance*|*onRouteGuidanceUpdate\ =\>*|*updateTBTInfo\ m*|*updateTPCrossroadName*|*LaneInformation*|*LaneGuidance*|*InstructionText*|*mRouteGuidanceIndex*) ;;
            *) continue ;;
        esac
        # "01-02 03:04:05.070 ...": minutes of the day, without octal
        t=${l#* }; h=${t%%:*}; t=${t#*:}; m=${t%%:*}
        case "$h$m" in [0-9][0-9][0-9][0-9]) now=$(((1$h - 100) * 60 + 1$m - 100)) ;; *) now=$was ;; esac
        if [ "$was" -ge 0 ]; then
            d=$((now - was))
            [ "$d" -lt -720 ] && d=$((d + 1440)) # past midnight
            # lines of two programs can come in the wrong order by a moment; a clock that was set goes back farther
            if [ "$d" -gt "$GAP" ] || [ "$d" -lt -5 ]; then OUT=; pre=; pren=0; fi
        fi
        was=$now
        case "$l" in
        *EPP-MAP*"): ready"*|*EPP-MAP*"): stopped: "*|*EPP-MAP*"): off by switch"*) MOSM=; map_state "${l#*"): "}" ;;
        *EPP-MAP*"): osm: goes on alone"*) MOSM="osm alone"; map_state "" ;;
        *EPP-MAP*"): osm: off, "*) [ -n "$MOSM" ] && { MOSM=; map_state ""; } ;;
        esac
        guide "$l" "$now"
        # 0.0.1 (approval 135): the recorder is off: only watched
        [ -n "$REC" ] || continue
        [ "$lines" -lt "$MAXLINES" ] || OUT=
        if [ -z "$OUT" ]; then
            # 1.7.2 (approval 68): no folder until a guidance runs; the last PRE lines wait for it
            if [ "$nav" = 0 ] && [ "$stk" = 0 ] && [ "$aa" = 0 ]; then
                # 1.7.2.1 (approval 74): the map helper's lines of its start ("ready ...", with why a read is off) and of its end
                # ("stopped: ...") come once, long before a guidance: kept apart (the last DIAG of them), they head the folder
                # 0.1.1 (approval 192): so does another phone's link being closed (epp/KorOne)
                case "$l" in *EPP-MAP*"): ready"*|*EPP-MAP*"): stopped: "*|*EPP-ONE*|*EPP-AUTO*)
                    diag=$diag$l$nl; diagn=$((diagn + 1))
                    [ "$diagn" -gt "$DIAG" ] && { diag=${diag#*"$nl"}; diagn=$DIAG; }
                    continue ;;
                esac
                pre=$pre$l$nl; pren=$((pren + 1))
                [ "$pren" -gt "$PRE" ] && { pre=${pre#*"$nl"}; pren=$PRE; }
                continue
            fi
            d=
            open_one || { full; continue; }
            pre=$diag$pre; diag=; diagn=0
            while [ -n "$pre" ]; do
                x=${pre%%"$nl"*}; pre=${pre#*"$nl"}
                put "$x" || break
                sum_line "$x"
            done
            [ -n "$OUT" ] || continue
            pren=0
        fi
        put "$l" && sum_line "$l"
    done
}

wanted() { # the switch as it is now; the first line counts, none: off
    local k v
    while IFS='=' read -r k v || [ -n "$k" ]; do
        [ "$k" = tbt_record ] || continue
        [ "${v%%[!0-9]*}" = 1 ]; return $?
    done 2>/dev/null < "$SET"
    return 1
}
syslog_to() { # <its folder>: 0.4.0 (approval 246): the system log's files, masked as they are; moved, but the one being written. logs, bad: as copy_to
    local to=$1/syslog f n a last= seq=
    logs=0
    for f in "$SD"/kor-*.log "$SD"/kor-*.log.gz; do [ -f "$f" ] && { last=1; break; }; done
    [ -n "$last" ] || return 0
    last=
    # syslog.sh writes the file with its last number, while it is on (at once, not from the next start as REC)
    wanted && [ -f "$SD/.seq" ] && read -r seq < "$SD/.seq" && last=$SD/kor-$seq.log
    mkdir "$to" 2>/dev/null
    for f in "$SD"/kor-*.log "$SD"/kor-*.log.gz; do
        # one that syslog.sh packs or drops meanwhile is gone here: its packed one is copied the next time
        [ -f "$f" ] || continue
        # still being packed
        case "$f" in *.gz) [ -f "${f%.gz}" ] && continue ;; esac
        n=${f##*/}; a=$(size "$f")
        [ "$a" -gt 0 ] || continue
        if [ "$(size "$to/$n")" -lt "$a" ]; then
            cat "$f" 2>/dev/null > "$to/$n.part" && [ "$(size "$to/$n.part")" -ge "$a" ] && mv "$to/$n.part" "$to/$n" 2>/dev/null && logs=$((logs + 1)) \
                || { rm -f "$to/$n.part" 2>/dev/null; [ -f "$f" ] && bad=1; continue; }
        fi
        # a part of it from when it was still being written
        case "$n" in *.gz) rm -f "$to/${n%.gz}" ;; esac
        moved="$moved $n"
    done
    log_last=${last##*/}
}
copy_to() { # <its folder>: all the drives that this USB has not got whole; those it has whole go from the car, but the newest (moved)
    local to=$1 d n f a b got=0 bad=0 last logs=0 moved= log_last=
    last=$(newest)/
    [ -n "$REC" ] || last= # nothing is being written: all may go
    for d in "$D"/*/; do
        [ -f "$d/turns.txt" ] || continue
        n=${d%/}; n=${n##*/}
        a=$(size "$d/turns.txt"); b=$(size "$to/$n/turns.txt")
        [ "$b" -ge "$a" ] && continue
        mkdir "$to/$n" 2>/dev/null
        for f in log.txt turns.txt; do
            # 2> first: the shell itself says so when the file cannot be made
            cat "$d/$f" 2>/dev/null > "$to/$n/$f.part" && mv "$to/$n/$f.part" "$to/$n/$f" 2>/dev/null || bad=1
        done
        # 1.7.1 (approval 58): a drive recorded before has none
        if [ -f "$d/summary.txt" ]; then cat "$d/summary.txt" 2>/dev/null > "$to/$n/summary.txt" || bad=1; fi
        # it may have grown meanwhile, but not be shorter
        [ "$(size "$to/$n/turns.txt")" -ge "$a" ] && got=$((got + 1)) || bad=1
    done
    # 1.7.2 (approval 66): the wireless fetch's own notes of its last windows, for when it does not work
    [ -f "$D/.wifi-log.txt" ] && [ "$got" -gt 0 ] && cat "$D/.wifi-log.txt" 2>/dev/null > "$to/wifi-log.txt"
    syslog_to "$to"
    sync
    # in the car only what the USB has not got whole (and the newest: it may still be written)
    if [ "$bad" = 0 ]; then
        for d in "$D"/*/; do
            [ "$d" = "$last" ] && continue
            [ -f "$d/turns.txt" ] || continue
            n=${d%/}; n=${n##*/}
            a=$(size "$d/turns.txt"); b=$(size "$to/$n/turns.txt")
            [ "$a" -gt 0 ] && [ "$b" -ge "$a" ] && [ "$(size "$to/$n/log.txt")" -ge "$(size "$d/log.txt")" ] && rm -r "$d"
        done
        for n in $moved; do
            [ "$n" = "$log_last" ] && continue
            a=$(size "$SD/$n")
            [ "$a" -gt 0 ] && [ "$(size "$to/syslog/$n")" -ge "$a" ] && rm -f "$SD/$n"
        done
    fi
    if [ "$bad" = 1 ]; then toast "기록을 다 옮기지 못했습니다. 차 안에 그대로 둡니다. USB 공간을 확인해 주세요"
    elif [ "$got" -gt 0 ]; then toast "주행 기록 ${got}개를 USB로 옮겼습니다. USB를 빼도 됩니다"
    elif [ "$logs" -gt 0 ]; then toast "새 주행 기록이 없어 시스템 로그만 USB로 옮겼습니다. USB를 빼도 됩니다"
    else toast "새 주행 기록이 없습니다. USB를 빼도 됩니다"; fi
}

if [ "$1" = clear ]; then
    [ -d "$D" ] || exit 0
    last=$(cat "$D/.current" 2>/dev/null) # empty: nothing is being written. No note: the one written last stays
    [ -f "$D/.current" ] && [ -z "$last" ] || last=$(newest)
    for d in "$D"/*/; do
        d=${d%/}
        [ -d "$d" ] && [ "$d" != "$last" ] && rm -r "$d" 2>/dev/null
    done
    for d in "$D"/*/; do d=${d%/}; [ -d "$d" ] && [ "$d" != "$last" ] && exit 1; done
    exit 0
fi
[ "$1" = stop ] && { sweep; sh "$LOGS" stop >/dev/null 2>&1; exit 0; }
sweep
# 0.0.1 (approval 133): only with tbt_record=1; no value: off. As epp/KorTbt and epp/MapRead: the first line counts
REC=
wanted && REC=1
SETS=
[ -z "$REC" ] || SETS=$(settings_now)
mkdir -p "$D" || { sleep 60; exit 1; }
# 0.4.1 (approval 257): not with less than 200 MB free, as the system log (KorMask.ROOM); .why tells the page. Only that answer counts: a car in which
# the program does not run records as before. Looked at once in each start of this service
rm -f "$D/.why"
if [ -n "$REC" ]; then
    CLASSPATH=$JAR app_process /system/bin KorMask room "$D" >/dev/null 2>&1 </dev/null
    [ $? != 4 ] || { REC=; print -r -- 4 > "$D/.why"; }
fi
guiding_start
[ -n "$REC" ] || : > "$D/.current" # nothing is being written: every drive on the page may be deleted

done_=
linked=
n=0
pipe=
while :; do
    if [ -z "$pipe" ] || ! kill -0 "$pipe" 2>/dev/null; then
        # the reader began anew: what it had stopped for a full disk stays stopped
        [ -z "$REC" ] || [ ! -f "$D/.why" ] || REC=
        ( logcat -v time -s ${REC:+CarPlay_:V} EPP-TBT:I EPP-STOCK:I EPP-MAP:I EPP-LOGS:I EPP-ONE:I ${REC:+EPP-AUTO:I} K7TBTREC:S 2>/dev/null </dev/null | keep ) &
        pipe=$!
    fi
    sleep "${K7_STEP:-10}"
    [ -n "$linked" ] || first_link
    for u in $UV; do
        to=
        for t in Korea-TBT K7-TBT; do [ -d "$u/$t" ] && { to=$u/$t; break; }; done
        if [ -n "$to" ]; then
            case "$done_" in *" $u "*) ;; *) done_="$done_ $u "; copy_to "$to" ;; esac
        else
            case "$done_" in *" $u "*) done_="${done_%% "$u" *}${done_#* "$u" }" ;; esac
        fi
    done
    n=$((n + 1))
    [ -n "$K7_LOOPS" ] && [ "$n" -ge "$K7_LOOPS" ] && { sweep; exit 0; }
done
