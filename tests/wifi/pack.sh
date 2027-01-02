#!/bin/bash
# 1.2.0 (approval 359): svc/syslog.sh's pack(): the power goes after each of its steps. What was not told to be written (sync) loses all behind its first
# 4096 bytes, as in the car's record of 12-31; a rename or a delete is kept or lost. The full log or a whole .gz of it is there every time, and the next
# start makes the .gz. The way of 1.1.3 (gzip, which deletes at once) has to fail here. bash tests/wifi/pack.sh
R=$(cd "$(dirname "$0")/../.." && pwd); W=$(mktemp -d); trap 'rm -rf "$W"' EXIT; ok=0; bad=0
SH=$(command -v mksh || command -v sh); mkdir -p $W/bin; export W
ck() { if eval "$2"; then ok=$((ok + 1)); echo "  ok    $1"; else bad=$((bad + 1)); echo "  WRONG $1"; fi; }
# after each program: what a power cut would leave, in cut/N-new (names as now) and cut/N-old (names as at the last sync)
cat > $W/snap <<'X'
#!/bin/bash
PATH=/usr/bin:/bin; n=$(cat $W/n); echo $((n + 1)) > $W/n
for k in new old; do
    t=$W/cut/$n-$1-$k; mkdir -p $t
    [ $k = new ] && src=$W/d || src=$W/disk
    for f in $src/*; do [ -f "$f" ] || continue
        b=$(basename "$f"); i=$(stat -c %i "$f")
        [ $k = new ] || i=${b%%@*}; o=${b#*@}
        if [ $k = old ]; then cp "$f" "$t/$o"
        elif ls $W/disk/$i@* >/dev/null 2>&1 && cmp -s $W/disk/$i@* "$f"; then cp "$f" "$t/$b"
        else s=$(stat -c %s "$f"); { head -c 4096 "$f"; head -c $((s > 4096 ? s - 4096 : 0)) /dev/zero; } > "$t/$b"; fi
    done
done
X
chmod +x $W/snap
for c in gzip mv rm cmp; do printf '#!/bin/bash\n%s "$@"; r=$?; %s/snap %s; exit $r\n' "$(command -v $c)" $W $c > $W/bin/$c; done
printf '#!/bin/bash\nPATH=/usr/bin:/bin; rm -f %s/disk/*; for f in %s/d/*; do [ -f "$f" ] && cp "$f" "%s/disk/$(stat -c %%i "$f")@$(basename "$f")"; done; %s/snap sync\n' $W $W $W $W > $W/bin/sync; chmod +x $W/bin/*
mkdir -p $W/k; javac -encoding UTF-8 --release 8 -nowarn -Xlint:-options -d $W/k $R/dev/wifi/KorMask.java || exit 1
printf '#!/bin/bash\n%s -cp %s/k KorMask "$@"; r=$?; [ -n "$NOSNAP" ] || %s/snap same; exit $r\n' "$(command -v java)" $W $W > $W/jmask; chmod +x $W/jmask
{ echo "jmask() { $W/jmask \"\$@\"; }"; sed -n '/^pack() {/,/^}/p' $R/dev/package/svc/syslog.sh; } > $W/pack.sh; echo 'pack "$1"' >> $W/pack.sh
printf 'rm -f "$1.gz"; gzip "$1" 2>/dev/null\n' > $W/was.sh
seq 100000 | sed 's/$/ I EPP-MAP: a line of the log/' > $W/full
whole() { cmp -s $1/kor-1.log $W/full || gzip -dc $1/kor-1.log.gz 2>/dev/null | cmp -s - $W/full; }
run() { rm -rf $W/d $W/disk $W/cut; mkdir -p $W/d $W/disk $W/cut; echo 10 > $W/n; cp $W/full $W/d/kor-1.log; [ -z "$2" ] || echo "$2" > $W/d/kor-1.log.gz; $W/bin/sync; PATH=$W/bin:$PATH $SH $W/$1.sh $W/d/kor-1.log
    lost=; for c in $W/cut/*; do whole $c || lost="$lost $(basename $c)"; done; }
run pack; ck "packed: the .gz alone, the same content" '[ "$(ls $W/d)" = kor-1.log.gz ] && whole $W/d'
ck "the power goes after any step ($(ls $W/cut | wc -l) cuts): the log or a whole .gz is there" '[ -z "$lost" ] && [ $(ls $W/cut | wc -l) -ge 12 ]'; [ -z "$lost" ] || echo "   lost at:$lost"
left=; for c in $W/cut/*; do [ -f $c/kor-1.log ] || continue; NOSNAP=1 PATH=/usr/bin:/bin $SH $W/pack.sh $c/kor-1.log; [ "$(ls $c)" = kor-1.log.gz ] && whole $c || left="$left $(basename $c)"; done
ck "the next start: the .gz alone from each of them" '[ -z "$left" ]'; [ -z "$left" ] || echo "   left:$left"
run pack broken; ck "a broken .gz beside the log: made anew" '[ "$(ls $W/d)" = kor-1.log.gz ] && whole $W/d && [ -z "$lost" ]'
run was; ck "1.1.3's way loses it (this test can tell)" '[ -n "$lost" ]'; echo "   lost at:$lost"
printf '#!/bin/bash\n[ "$1" = -d ] || [ "$1" = -t ] || { head -c 3000; exit 1; }\n%s "$@"\n' "$(command -v gzip)" > $W/bin/gzip; run pack; ck "no room for the .gz: the log stays, nothing else" '[ "$(ls $W/d)" = kor-1.log ] && whole $W/d'
printf '#!/bin/bash\n[ "$1" = -d ] || [ "$1" = -t ] || { %s | head -c 3000; exit 0; }\n%s "$@"\n' "$(command -v gzip)" "$(command -v gzip)" > $W/bin/gzip; run pack; ck "cut short without a word: found out, the log stays" '[ "$(ls $W/d)" = kor-1.log ] && whole $W/d'
printf '#!/bin/bash\n[ "$1" = -t ] && exit 1\n%s "$@"\n' "$(command -v gzip)" > $W/bin/gzip; printf '#!/bin/bash\nexit 1\n' > $W/bin/cmp
printf '#!/bin/bash\ncase "$1" in -*) exit 1;; esac\n%s "$@"\n' "$(command -v mv)" > $W/bin/mv; run pack; ck "the car's tools (approvals 369 and 373: no gzip -t, a cmp that takes nothing, an mv without options): packed all the same" '[ "$(ls $W/d)" = kor-1.log.gz ]'
echo "$ok ok, $bad failed"; [ $bad = 0 ]
