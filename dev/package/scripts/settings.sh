#!/system/bin/sh
# NEMESIS Manager에 있는 우리 설정 화면([setting.N])과 실제 값이 있는 곳(/data/nemesis/epp/settings)을 같게 한다.
#  값은 그 파일 한 곳에만 있다: 고친 앱들, svc/record.sh, 무선 받기 화면(K7Logs)이 모두 그 파일을 읽는다. 다른 줄은 건드리지 않는다.
#  tbt_record(문제 기록)는 주행 기록과 시스템 로그를 함께 켠다(0.4.0, 승인 246): 주행 기록은 재시동 뒤부터, 시스템 로그는 svc/syslog.sh로 바로.
#  tbt_auto(폰 프로젝션 자동 전환)는 svc/auto.sh를 바로 켜고 끈다(승인 279, 365). "내 폰만 카플레이"의 폰 등록은 scripts/phone.sh(승인 366).
#   settings.sh <이름> <값>   changed=: 화면에서 바꾼 뒤. 파일에 적는다
#   settings.sh               read=: 화면이 열릴 때(와 설치 때 scripts/post.sh). 지금 값을 이름=값으로 찍는다
#  파일에는 선택지가 번호로 있다. 화면 크기는 projection.carplay-aa가 등록한 switches/<이름>의 choices에서 몇 번째인지이고, 우리 화면에는
#  퍼센트로 보인다. 그 파일이 없으면 화면 크기는 보이지 않는다(has_...=0). 하는 방식은 EPP 4.1.4의 scripts/settings.sh를 참고했다(xwtk, AGPL-3.0).
D=${K7_EPP:-/data/nemesis/epp}
S=$D/settings
H=${0%/*}; case "$H" in "$0") H=. ;; esac
umask 022
set -f

field() { # <파일> <이름>: V = 그 이름의 첫 줄 값(앱도 첫 줄을 읽는다), 없으면 빈칸
    local k v
    V=
    [ -f "$1" ] || return 0
    while IFS='=' read -r k v || [ -n "$k" ]; do
        [ "$k" = "$2" ] && { V=$v; return 0; }
    done < "$1"
}
size_no() { # <이름> <퍼센트>: V = 번호, 그 크기가 없으면 빈칸
    local c i=0 n=
    field "$D/switches/$1" choices
    IFS='|'
    for c in $V; do [ "$c" = "$2%" ] && n=$i; i=$((i + 1)); done
    unset IFS
    V=$n
}
size_now() { # <이름>: V = 지금 퍼센트, 알 수 없으면 빈칸
    local v d c i=0 at= std=
    field "$S" "$1"; v=${V%%[!0-9]*}
    field "$D/switches/$1" default; d=${V%%[!0-9]*}
    field "$D/switches/$1" choices
    IFS='|'
    for c in $V; do [ "$i" = "$v" ] && at=$c; [ "$i" = "$d" ] && std=$c; i=$((i + 1)); done
    unset IFS
    V=${at:-$std}; V=${V%\%}
}
put() { # <이름> <번호>
    local l
    {
        [ ! -f "$S" ] || while IFS= read -r l || [ -n "$l" ]; do
            case $l in "$1="*) ;; *) print -r -- "$l" || exit 1 ;; esac
        done < "$S"
        print -r -- "$1=$2" || exit 1
    } > "$S.k7set" && chmod 644 "$S.k7set" && mv "$S.k7set" "$S" || { rm -f "$S.k7set"; return 1; }
}

if [ -n "$1" ]; then
    v=$2
    case "$1=$2" in
        tbt=[01]|tbt_map=[01]|tbt_osm=[0-2]|tbt_lane_words=[01]|tbt_angle=[01]|tbt_auto=[01]|tbt_one=[01]|tbt_record=[01]|tbt_offset=[0-4]) ;;
        carplay_scale=*|aa_scale=*)
            size_no "$1" "$2"; v=$V
            [ -n "$v" ] || { print -r -- "이 크기는 쓸 수 없습니다"; exit 1; } ;;
        *) print -r -- "없는 설정입니다"; exit 1 ;;
    esac
    # ( ): put의 exit는 여기서 끝난다
    ( put "$1" "$v" ) 2>/dev/null || { print -r -- "저장하지 못했습니다"; exit 1; }
    # 값은 저장됐다. 1로 끝나면 화면이 첫 줄을 "저장했지만 적용하지 못함"으로 보인다
    case "$1=$2" in
        tbt_record=1)
            sh "$H/../svc/syslog.sh" on >/dev/null 2>&1; r=$?
            case "$r" in
                0) exit 0 ;;
                3) print -r -- "시스템 로그는 남기지 않습니다(개인정보 가리기가 이 차에서 되지 않음). 주행 기록은 재시동한 뒤부터 남깁니다" ;;
                4) print -r -- "차의 저장 공간이 모자라 주행 기록과 시스템 로그를 남기지 않습니다. 200 MB가 비어 있을 때 재시동하면 남깁니다" ;;
                *) print -r -- "시스템 로그를 켜지 못했습니다. 재시동하면 다시 켭니다. 주행 기록도 재시동한 뒤부터 남깁니다" ;;
            esac
            exit 1 ;;
        tbt_record=0)
            sh "$H/../svc/syslog.sh" off >/dev/null 2>&1 && exit 0
            print -r -- "시스템 로그를 끄지 못했습니다. 재시동하면 꺼집니다"; exit 1 ;;
        tbt_auto=1)
            sh "$H/../svc/auto.sh" on >/dev/null 2>&1 && exit 0
            print -r -- "바로 시작하지 못했습니다. 재시동하면 적용됩니다"; exit 1 ;;
        tbt_auto=0)
            sh "$H/../svc/auto.sh" off >/dev/null 2>&1 && exit 0
            print -r -- "바로 끄지 못했습니다. 재시동하면 꺼집니다"; exit 1 ;;
    esac
    exit 0
fi
for k in tbt tbt_map tbt_lane_words tbt_angle; do
    field "$S" $k
    [ "${V%%[!0-9]*}" = 0 ] && print -r -- "$k=0" || print -r -- "$k=1"
done
field "$S" tbt_osm; V=${V%%[!0-9]*} # 1.2.0 (승인 364): 0 쓰지 않음, 1 자동(값이 없을 때도), 2 이 지도만
case $V in 0|2) ;; *) V=1 ;; esac
print -r -- "tbt_osm=$V"
for k in tbt_auto tbt_one tbt_record; do # 이 셋은 값이 없으면 꺼짐
    field "$S" $k
    [ "${V%%[!0-9]*}" = 1 ] && print -r -- "$k=1" || print -r -- "$k=0"
done
field "$S" tbt_offset; V=${V%%[!0-9]*}
case $V in [1-4]) ;; *) V=0 ;; esac
print -r -- "tbt_offset=$V"
any=0
for k in carplay_scale aa_scale; do
    size_now $k
    if [ -n "$V" ]; then print -r -- "$k=$V"; print -r -- "has_$k=1"; any=1; else print -r -- "has_$k=0"; fi
done
print -r -- "has_scale=$any"
[ "$K7_PHONE" = 0 ] || sh "$H/phone.sh" 2>/dev/null # 등록된 폰과 지금 연결된 폰(one_...). 주행 기록(svc/record.sh)은 받지 않는다
exit 0
