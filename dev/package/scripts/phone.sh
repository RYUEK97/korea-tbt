#!/system/bin/sh
# "내 폰만 카플레이"의 폰 등록 (승인 91, 366; korea.onephone 1.0.0의 scripts/phone.sh에서). 값은 NEMESIS Manager의 우리 설정 화면에 나온다.
#   phone.sh             scripts/settings.sh가 부른다(read=): 등록된 폰(one_reg)과 지금 연결된 폰(one_now), 단추를 보일지(one_has, one_can)를 찍는다
#   phone.sh one_allow   단추 "이 폰만 허용": 스위치(tbt_one)를 켜고 지금 연결된 폰을 등록한다
#   phone.sh one_clear   단추 "등록 해제". 스위치는 그대로 둔다
# OWN: 등록한 폰, 1줄 주소, 2줄 이름. 카플레이 앱(epp/KorOneStore)이 읽으므로 644여야 한다.
# NOW: 무선 카플레이에 연결된 폰. 카플레이 앱이 boot_id, pid, 주소, 이름을 적는다. 이번 시동에 적은 것이고 그 앱이 살아 있을 때만 믿는다.
# 폰의 이름과 주소는 로그와 주행 기록에 남기지 않는다. 화면에는 이름만 나온다.
ID=korea.tbt
R=${K1_ROOT:-}
OWN=${K7_EPP:-$R/data/nemesis/epp}/tbt-one
NOW=$R/data/data/com.daudio.app.dipo/files/tbt-now
H=${0%/*}; case "$H" in "$0") H=. ;; esac
umask 022
set -f

addr() { # <주소>: 맞는 꼴인가
    case $1 in [0-9A-Fa-f][0-9A-Fa-f]:[0-9A-Fa-f][0-9A-Fa-f]:[0-9A-Fa-f][0-9A-Fa-f]:[0-9A-Fa-f][0-9A-Fa-f]:[0-9A-Fa-f][0-9A-Fa-f]:[0-9A-Fa-f][0-9A-Fa-f]) return 0 ;; esac
    return 1
}
name() { # <이름>: V = 화면에 쓸 이름. NEMESIS가 받지 않는 값은 NEMESIS의 로그에 적히므로 그런 이름은 쓰지 않는다
    V=$1
    [ ${#V} -le 240 ] || V=
    case $V in *[$'\001'-$'\037'$'\177']*) V= ;; esac
    [ -n "$V" ] || V="이름 모름"
}
look() { # oa on: 등록된 폰, na nn: 지금 연결된 폰. 주소가 비어 있으면 없음
    local b p x
    oa= on= na= nn=
    [ ! -f $OWN ] || { IFS= read -r oa; IFS= read -r on; } < $OWN
    if addr "$oa"; then name "$on"; on=$V; else oa= on=; fi
    [ -f $NOW ] || return 0
    { IFS= read -r b; IFS= read -r p; IFS= read -r na; IFS= read -r nn; } < $NOW
    IFS= read -r x < $R/proc/sys/kernel/random/boot_id
    case $p in ''|*[!0-9]*) p=none ;; esac
    if [ -n "$b" ] && [ "$b" = "$x" ] && [ -d $R/proc/$p ] && addr "$na"; then name "$nn"; nn=$V; else na= nn=; fi
}
same() { # 두 주소가 같은가 (대소문자 무시)
    local a b
    typeset -u a="$1" b="$2"
    [ "$a" = "$b" ]
}
show() { # reg now has can: 화면에 나올 값
    reg="없음. 모든 폰이 카플레이에 붙을 수 있습니다." now="없음. 폰을 연결한 뒤 이 화면을 다시 여세요." has=0 can=0
    [ -z "$oa" ] || { reg=$on; has=1; }
    [ -z "$na" ] || { now=$nn; can=1; }
    if [ -n "$oa" ] && [ -n "$na" ] && same "$oa" "$na"; then now="$nn (등록된 폰)" can=0; fi
}
save() { nemesis setting set --quiet $ID "$@" one_reg "$reg" one_now "$now" one_has $has one_can $can >/dev/null 2>&1; }

look
show
case $1 in
    one_allow)
        # 화면에 보이던 폰과 지금 연결된 폰이 다르면 등록하지 않는다
        was=$(nemesis setting get $ID one_now 2>/dev/null)
        if [ $can = 0 ] || [ "$was" != "$now" ]; then
            save
            if [ -n "$na" ] && [ $can = 0 ]; then print -r -- "이미 등록된 폰입니다."; exit 0; fi
            [ -n "$na" ] || { print -r -- "지금 연결된 폰이 없습니다."; exit 1; }
            print -r -- "연결된 폰이 바뀌었습니다. 위의 이름을 보고 다시 눌러 주세요."
            exit 1
        fi
        # 스위치를 먼저 켠다. 켜지지 않으면 아무것도 등록하지 않는다
        sh "$H/settings.sh" tbt_one 1 >/dev/null 2>&1 || { print -r -- "등록하지 못했습니다."; exit 1; }
        [ -d ${OWN%/*} ] || mkdir -p ${OWN%/*} 2>/dev/null
        # ( ) 2>/dev/null: 쓰지 못할 때 셸이 찍는 말이 단추 아래에 나오지 않게
        if ( print -r -- "$na
$nn" > $OWN.new && [ -s $OWN.new ] && chmod 644 $OWN.new && mv $OWN.new $OWN ) 2>/dev/null; then
            look; show; save tbt_one 1
            print -r -- "등록했습니다. 이제 이 폰만 카플레이에 붙습니다."
            exit 0
        fi
        rm -f $OWN.new 2>/dev/null
        print -r -- "등록하지 못했습니다. 차의 저장 공간을 확인해 주세요."
        exit 1 ;;
    one_clear)
        rm -f $OWN $OWN.new
        [ ! -e $OWN ] || { print -r -- "해제하지 못했습니다."; exit 1; }
        look; show; save
        print -r -- "해제했습니다. 이제 모든 폰이 카플레이에 붙을 수 있습니다."
        exit 0 ;;
esac
print -r -- "one_reg=$reg
one_now=$now
one_has=$has
one_can=$can"
exit 0
