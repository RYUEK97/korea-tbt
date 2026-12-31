#!/system/bin/sh
# 폰 프로젝션 자동 전환(1.0.1, 승인 279; 1.1.0~1.1.3에는 없었고 1.2.0에 다시 넣음, 승인 365): 폰이 연결되면 카플레이나 안드로이드 오토 화면을 연다. 순정 내비나 홈 화면이 앞에 있을 때만, 연결마다 한 번.
#  하는 일은 files/k7logs.jar의 KorAuto에 있다. 앱은 고치지 않는다. 기본 꺼짐: tbt_auto=1일 때만 돈다. 파일로 남기는 것은 없다(로그 EPP-AUTO, 숫자와 앱 이름만).
#   auto.sh         서비스
#   auto.sh on|off  설정을 바꾼 뒤 바로 시작/끝내기 (scripts/settings.sh)
#   auto.sh stop    남은 프로그램을 끝낸다(서비스 관리자는 껍데기만 끝낸다): 패키지 제거·업데이트
export PATH=/data/nemesis/bin:/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin:$PATH
export LD_LIBRARY_PATH=/vendor/lib:/system/lib
unset CLASSPATH NO_ADDR_COMPAT_LAYOUT_FIXUP
umask 077
SVC=korea.tbt/auto
H=${0%/*}; case "$H" in "$0") H=. ;; esac
JAR=${K7_JAR:-$H/../files/k7logs.jar}
SET=${K7_SET:-${K7_EPP:-/data/nemesis/epp}/settings}

wanted() { # 앱들처럼 그 이름의 첫 줄을 본다. 값이 없으면 꺼짐
    local k v
    while IFS='=' read -r k v || [ -n "$k" ]; do
        [ "$k" = tbt_auto ] || continue
        [ "${v%%[!0-9]*}" = 1 ]; return $?
    done 2>/dev/null < "$SET"
    return 1
}
sweep() { # KorAuto는 인자에 K7TBTAUTO가 있다
    # 1.0.99 (승인 294): grep 한 번으로 모두 찾는다(1.0.3까지는 프로세스마다 한 번, 시동 때 스크립트마다 270번쯤). [A]: 찾는 grep 자신은 걸리지 않는다
    local c p
    if [ "$(grep -l grep /proc/self/cmdline 2>/dev/null)" = /proc/self/cmdline ]; then
        for c in $(grep -l 'K7TBT[A]UTO' /proc/[0-9]*/cmdline 2>/dev/null); do
            p=${c#/proc/}; p=${p%/cmdline}
            [ "$p" = "$$" ] || kill "$p" 2>/dev/null
        done
        return
    fi
    # 이 차의 grep에 -l이 없다: 전처럼 하나씩. 찾는 grep은 스스로 끝난다
    for c in /proc/[0-9]*/cmdline; do
        grep -q K7TBTAUTO "$c" 2>/dev/null || continue
        p=${c#/proc/}; p=${p%/cmdline}
        [ "$p" = "$$" ] || kill "$p" 2>/dev/null
    done
}
case "$1" in
stop) sweep; exit 0 ;;
on)
    wanted || exit 1
    nemesis service start $SVC >/dev/null 2>&1 </dev/null || exit 1
    exit 0 ;;
off)
    nemesis service stop $SVC >/dev/null 2>&1 </dev/null; r=$?
    sweep
    exit $r ;;
'') ;;
*) exit 1 ;;
esac

sweep
over() { # 꺼 두었거나 이 차에서 되지 않음: 다음 시동까지 서비스를 멈춘다
    [ -n "$P" ] && sweep # 1.0.99 (승인 294): 켠 것이 없으면 위에서 이미 한 번 치웠다
    nemesis service stop $SVC >/dev/null 2>&1 </dev/null
    exit 0
}
run() { CLASSPATH=$JAR app_process /system/bin KorAuto K7TBTAUTO >/dev/null 2>&1 </dev/null & P=$!; }
wanted || over
run
bad=0
while :; do
    sleep "${K7_ASTEP:-10}"
    wanted || over
    if kill -0 "$P" 2>/dev/null; then bad=0; continue; fi
    # 3: 이 차에 없는 것이 있다. 세 번 이어서 바로 끝나도 그만둔다
    wait "$P"; r=$?; bad=$((bad + 1))
    if [ "$r" = 3 ] || [ "$bad" -ge 3 ]; then over; fi
    run
done
