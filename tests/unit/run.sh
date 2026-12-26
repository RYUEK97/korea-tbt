#!/bin/bash
# The unit tests, after dev/build.sh: bash tests/unit/run.sh <out dir>. Ends with 1 when one fails, and with a line that counts them.
# CodeT compares the table of forks with the stock engine's own answers: CODES=<its file, which is not in this repository>, else it is left out.
W=$(cd "$(dirname "$0")/../../dev" && pwd); O=$(mkdir -p "$1" && cd "$1" && pwd) || exit 1; cd "$W/../tests/unit"; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
export LC_ALL=C.UTF-8 # a path with Korean letters in it
t() { c=$1; a=; cp=$W/kor/cls; case $c in M*|CodeT) cp=$W/stk/cls ;; esac; [ $c = CodeT ] && a=$CODES; mkdir -p "$O/$c.d"
    javac -encoding UTF-8 --release 8 -nowarn -Xlint:-options -d "$O/$c.d" -cp "$cp" "$c.java" > "$O/$c.out" 2>&1 \
        && java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Deppdir="$O/$c.d/dir" -XX:+UnlockDiagnosticVMOptions -XX:-BytecodeVerificationRemote -cp "$O/$c.d:$cp" "epp.$c" $a >> "$O/$c.out" 2>&1
    r=$?; if [ $r != 0 ] || grep -q "^ *WRONG\|PROBLEMS* [1-9]\| WRONG$" "$O/$c.out"; then s=FAIL; else s="ok  "; fi
    echo "$s $c rc $r : $(tail -n 1 "$O/$c.out" | cut -c1-120)"; }
export -f t; export W O CODES; ls *.java | sed 's/.java//' | { [ -n "$CODES" ] && cat || grep -v CodeT; } | xargs -P4 -I{} bash -c 't {}' | sort -k2 | tee "$O/sum.txt"
n=$(grep -c "^FAIL" "$O/sum.txt"); echo "UNIT $(wc -l < "$O/sum.txt"), failed $n"; [ "$n" = 0 ]
