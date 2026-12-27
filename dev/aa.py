#!/usr/bin/env python3
"""Android Auto's half, run in pkg/: files/porter/delta/HKMC_GPM.delta from aa/HKMC_GPM.base.delta and the classes just built (aa/smali).

aa/HKMC_GPM.base.delta is what projection.turn-by-turn 1.4.6 (xwtk, AGPL-3.0) changes in the app's own classes, with the calls into epp/KorAa,
epp/KorTurn and epp/KorFork, changed for Korea TBT on 2026-12-26 (GpmNaviTBTManager: updateTBTInfo, onNextTurn, setDistanceValue, onStatus, onAhead,
onAheadEnd, onUnitTick, scheduleUnitTick, releaseGuidance, sendLanes, clearHudExtras) and 2026-12-27 (onStatus: the arrival flag again; GalConnectionSession$4 onStatus and stop: epp/KorAa.heard; resendDest,
which nothing called, left out: put it back when a package of xwtk's calls it). The added classes, epp/Gate, epp/Nav and epp/ArHud too, are all
built here from source, and the list of members the smali uses ("R" lines) is made here.
"""
import glob
import os
import re

D = os.path.dirname(os.path.abspath(__file__))
text = open(D + "/aa/HKMC_GPM.base.delta", encoding="utf-8", newline="").read()
assert "\nN " not in text and "\nR " not in text
blocks = ""
for f in sorted(glob.glob(D + "/aa/smali/epp/*.smali")):
    n, c = os.path.basename(f), open(f, encoding="utf-8").read().rstrip("\n")
    blocks += "N Lepp/%s; epp/%s %d\n%s\n" % (n[:-6], n, c.count("\n") + 1, c)
i = text.index("\nD ") + 1
body, tail = text[:i] + blocks, text[i:].split("\n")
refs = {"R %s %s" % m for m in re.findall(r"(\[*L[^;\s]+;)->([^\s,}]+)", body)}
text = body + "\n".join([l for l in tail if l.startswith("D ")] + sorted(refs) + [l for l in tail if l and l[:2] != "D "]) + "\n"
open("files/porter/delta/HKMC_GPM.delta", "w", encoding="utf-8", newline="").write(text)
