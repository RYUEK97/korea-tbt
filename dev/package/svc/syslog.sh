#!/system/bin/sh
# 시스템 로그: 폰 연결과 길안내에 쓰이는 프로그램의 줄만, 개인정보를 가린 뒤 차 안에 남긴다(files/k7logs.jar의 KorMask). 다른 앱은 종료
#  오류만. 기본 꺼짐: 설정의 "문제 기록"(tbt_record=1)이 주행 기록과 함께 켜고 끈다(0.4.0, 승인 246). 켜면 바로, 끌 때까지 남긴다.
#  주행 기록(svc/record.sh)과 다른 폴더 /data/nemesis/tbt-syslog에 둔다. 받기와 USB로 옮기기, 지우기는 주행 기록과 함께 한다. 패키지를 지우면 함께 지운다.
#  가리기를 스스로 시험해 보고, 되지 않는 차에서는 아무것도 남기지 않고 까닭을 .why에 적는다(3 가리기, 4 공간): 주행 기록만 남는다. 가리지 않고 쓰는 것은
#  제품 이름, 펌웨어 버전, 다른 지도 엔진 파일의 SHA-256뿐이다(승인 183).
#  용량: 모두 합쳐 MAXKB(50 MB)까지, 넘으면 오래된 것부터 지운다. 한 파일 SEGKB(4 MB)씩, 다 찬 것은 gzip으로 줄인다. 200 MB가 비어 있어야 켜진다.
#  가려도 빠진 것이 있을 수 있다. 공개된 곳에 올리지 마세요.
#   syslog.sh         서비스
#   syslog.sh on|off  설정을 바꾼 뒤 바로 시작/끝내기 (scripts/settings.sh, K7Logs). 시작의 끝 번호: 0 켬, 1 못 켬, 3 가리기가 되지 않음, 4 공간 부족
#   syslog.sh clear   남긴 파일을 지운다
#   syslog.sh stop    남은 프로그램을 끝낸다(서비스 관리자는 껍데기만 끝낸다): 패키지 제거·업데이트
export PATH=/data/nemesis/bin:/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin:$PATH
export LD_LIBRARY_PATH=/vendor/lib:/system/lib
unset CLASSPATH NO_ADDR_COMPAT_LAYOUT_FIXUP
umask 077
D=${K7_SD:-/data/nemesis/tbt-syslog}
SVC=korea.tbt/syslog
H=${0%/*}; case "$H" in "$0") H=. ;; esac
JAR=${K7_JAR:-$H/../files/k7logs.jar}
MAXKB=${K7_SMAX:-51200}
SEGKB=${K7_SSEG:-4096}
SET=${K7_SET:-${K7_EPP:-/data/nemesis/epp}/settings}

wanted() { # 앱들처럼 그 이름의 첫 줄을 본다. 값이 없으면 꺼짐
    local k v
    while IFS='=' read -r k v || [ -n "$k" ]; do
        [ "$k" = tbt_record ] || continue
        [ "${v%%[!0-9]*}" = 1 ]; return $?
    done 2>/dev/null < "$SET"
    return 1
}
check() { # 끝 번호: 0 됨, 3 가리기가 되지 않음, 4 공간 부족
    local r
    jmask check "$D" >/dev/null 2>&1 </dev/null; r=$?
    case "$r" in 0) rm -f "$D/.why"; return 0 ;; 4) ;; *) r=3 ;; esac
    print -r -- "$r" > "$D/.why"
    return $r
}
jmask() { CLASSPATH=$JAR app_process /system/bin KorMask "$@"; }
sweep() { # [<번호>]: KorMask와 그것이 켠 logcat은 인자에 K7TBTSYS<번호>가 있다. 없으면 모두
    # 1.0.99 (승인 294): grep 한 번으로 모두 찾는다(1.0.3까지는 프로세스마다 한 번). [S]: 찾는 grep 자신은 걸리지 않는다
    local c p
    if [ "$(grep -l grep /proc/self/cmdline 2>/dev/null)" = /proc/self/cmdline ]; then
        for c in $(grep -l "K7TBT[S]YS$1" /proc/[0-9]*/cmdline 2>/dev/null); do
            p=${c#/proc/}; p=${p%/cmdline}
            [ "$p" = "$$" ] || kill "$p" 2>/dev/null
        done
        return
    fi
    # 이 차의 grep에 -l이 없다: 전처럼 하나씩. 찾는 grep은 스스로 끝난다
    for c in /proc/[0-9]*/cmdline; do
        grep -q "K7TBTSYS$1" "$c" 2>/dev/null || continue
        p=${c#/proc/}; p=${p%/cmdline}
        [ "$p" = "$$" ] || kill "$p" 2>/dev/null
    done
}
size() { # 바이트
    [ -f "$1" ] || { print -r -- 0; return; }
    set -- $(ls -ln "$1" 2>/dev/null)
    # toolbox는 넷째, 다른 ls는 다섯째
    case "$5" in ''|*[!0-9]*) set -- "$4" ;; *) set -- "$5" ;; esac
    case "$1" in ''|*[!0-9]*) print -r -- 0 ;; *) print -r -- "$1" ;; esac
}
next() { # SEG = 새 파일, 이름의 번호는 계속 는다
    local n=
    [ -f "$D/.seq" ] && read -r n < "$D/.seq"
    case "$n" in ''|*[!0-9]*) n=100000 ;; esac
    n=$((n + 1))
    print -r -- "$n" > "$D/.seq"
    SEG=$D/kor-$n.log
    : > "$SEG" # 프로그램이 뜨는 데 걸리는 동안 지워진 것으로 보지 않게
}
lc() { # 새 logcat은 버퍼에 있던 줄부터 다시 적는다: 파일이 바뀌는 곳에서 줄이 겹칠 수는 있어도 빠지지 않는다
    MARK=${SEG##*-}; MARK=${MARK%.log}
    # 새 파일의 첫 줄(KorMask가 적는다): 제품 이름과 펌웨어 버전, 주행 기록의 log.txt와 같다(0.1.0, 승인 183)
    export K7_HEAD="Korea TBT system log package $(getprop ro.build.product 2>/dev/null </dev/null) / $(getprop ro.build.display.id 2>/dev/null </dev/null)"
    jmask run "$SEG" "K7TBTSYS$MARK" >/dev/null 2>&1 </dev/null &
    LC=$!
}
begin() { next; lc; }
pack() { # 1.2.0 (승인 359): 줄인 것이 저장 장치에 적히고 풀어서 원본과 같을 때만 원본을 지운다. 1.1.3까지는 줄이자마자 지워서, 그 뒤 몇 초 안에
    # 전원이 꺼지면 줄인 것의 뒷부분이 비고 원본도 없었다. 언제 꺼져도 원본이나 온전한 .gz가 남는다. 원본이 있으면 그 .gz는 믿지 않고 새로 만든다
    # 1.2.1 (승인 369): 견주는 일은 KorMask가 한다. 차의 cmp와 gzip -t로는 되지 않아 1.2.0은 한 번도 묶지 못했다
    local n="$1.gz.new"
    if gzip < "$1" > "$n" 2>/dev/null && sync && jmask same "$n" "$1" >/dev/null 2>&1 </dev/null &&
        mv "$n" "$1.gz" 2>/dev/null </dev/null; then
        sync; rm -f "$1"
    else
        rm -f "$n"; NOPACK=1 # 다음 시동에 다시(1.2.1, 승인 369): 그동안은 파일이 바뀔 때마다 모두 다시 해 보지 않는다
    fi
}
tidy() { # 다 찬 것은 줄이고, 합이 한도를 넘으면 오래된 것부터 지운다
    local f s=0
    for f in "$D"/kor-*.log; do
        [ -z "$NOPACK" ] || break
        [ -f "$f" ] && [ "$f" != "$SEG" ] || continue
        pack "$f"
    done
    for f in "$D"/kor-*; do [ -f "$f" ] && s=$((s + ($(size "$f") + 1023) / 1024)); done
    for f in "$D"/kor-*; do
        [ "$s" -gt "$MAXKB" ] || break
        [ -f "$f" ] && [ "$f" != "$SEG" ] || continue
        s=$((s - ($(size "$f") + 1023) / 1024))
        rm -f "$f"
    done
}

case "$1" in
stop) sweep; exit 0 ;;
on)
    mkdir -p "$D" || exit 1
    wanted || exit 1
    check || exit $?
    nemesis service start $SVC >/dev/null 2>&1 </dev/null || exit 1
    exit 0 ;;
off)
    rm -f "$D/.why"
    nemesis service stop $SVC >/dev/null 2>&1 </dev/null; r=$?
    sweep
    exit $r ;;
clear)
    # 쓰던 파일을 지우면 서비스가 10초 안에 새로 시작한다. sys-*는 K7 TBT 1.8.3이 가리지 않고 남긴 것
    for f in "$D"/kor-* "$D"/sys-*; do [ -f "$f" ] && rm -f "$f"; done
    for f in "$D"/kor-* "$D"/sys-*; do [ ! -f "$f" ] || exit 1; done
    exit 0 ;;
'') ;;
*) exit 1 ;;
esac

sweep
over() { # 꺼 두었거나 되지 않음: 다음 시동까지 서비스를 멈춘다
    nemesis service stop $SVC >/dev/null 2>&1 </dev/null
    exit 0
}
rm -f "$D/.on" "$D/.starts" # 0.3.4까지 따로 있던 스위치와 시동 횟수
wanted || { rm -f "$D/.why"; over; }
mkdir -p "$D" || over
check || over
begin
tidy
bad=0
while :; do
    sleep "${K7_SSTEP:-10}"
    wanted || { sweep; over; }
    if [ ! -f "$SEG" ]; then # 화면에서 지웠다
        sweep "$MARK"; begin
    elif ! kill -0 "$LC" 2>/dev/null; then
        # 세 번 이어서 바로 끝나면(가리기가 되지 않음 등) 그만둔다
        wait "$LC"; r=$?; bad=$((bad + 1))
        if [ "$r" = 3 ] || [ "$bad" -ge 3 ]; then print -r -- 3 > "$D/.why"; over; fi
        lc
    elif [ "$(size "$SEG")" -gt $((SEGKB * 1024)) ]; then
        old=$MARK; begin; sweep "$old"; tidy
    else
        bad=0
    fi
done
