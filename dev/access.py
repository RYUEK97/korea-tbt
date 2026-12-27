#!/usr/bin/env python3
"""0.3.3 (approval 230): the stock apps' patched classes may use only public classes and members of epp, which is another package to them: Android
refuses the rest when the patched line runs (IllegalAccessError), and neither the compiler nor the smali tools say so.

access.py <delta file>...   ends with 1 and names each place that would be refused, each name that is not there, and a file that adds epp but uses none of it
"""
import re
import sys

bad = 0
for path in sys.argv[1:]:
    shown, uses, where = {}, set(), ""
    lines, i = open(path, encoding="utf-8").read().split("\n"), 0
    while i < len(lines):
        line = lines[i]
        i += 1
        if line.startswith("N "):  # an added class: its descriptor, its file, its number of lines
            name, count = line.split()[1], int(line.split()[-1])
            body, i = lines[i:i + count], i + count
            if name.startswith("Lepp/"):
                head = next(l for l in body if l.startswith(".class "))
                shown[name] = " public " in head
                for l in body:
                    m = re.match(r"\.(?:method|field) (.*?)(\S+?)(?: = .*)?$", l)
                    if m:
                        shown[name, m.group(2)] = "public" in m.group(1).split()
                continue
            lines[i:i], where = body, name  # another class added to the app: its lines are looked at as well
        elif line.startswith("C "):
            where = line.split()[1]
        elif not line.startswith("R "):
            uses |= {(where, c, m) for c, m in re.findall(r"(Lepp/[^;\s]+;)->([^\s,}]+)", line)}
    for where, c, m in sorted(uses):
        for key, what in ((c, "the class"), ((c, m), "the member")):
            if not shown.get(key):
                bad += 1
                print("%s: %s uses %s->%s: %s is %s" % (path, where, c, m, what, "not public" if key in shown else "not there"))
    if shown and not uses:
        bad += 1
        print("%s: no use of epp found" % path)
    print("%s: %d uses of epp" % (path, len(uses)))
sys.exit(bad > 0)
