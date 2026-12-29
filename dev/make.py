#!/usr/bin/env python3
"""Puts the package together, run in the empty folder pkg/ by build.sh: the patches of projection.turn-by-turn 1.3.3 ($XWTK) with this package's
changes (edit2.py, navi.py, aa.py), and the files in ../package as they are."""
import os
import re
import runpy
import shutil
import zipfile

D = os.path.dirname(os.path.abspath(__file__))
UP = os.environ["XWTK"]


def read(p):
    return open(p, encoding="utf-8", newline="").read()


def write(p, s):
    open(p, "w", encoding="utf-8", newline="").write(s)


def one(s, old, new):
    assert s.count(old) == 1, (s.count(old), old[:80])
    return s.replace(old, new)


for d in ("bin", "files/porter/delta", "files/porter/fp", "files/porter/ref"):
    os.makedirs(d)
for app in ("HKMC_DiPO", "HKMC_GPM", "HKMC_Navi_ExSL", "Iap2ServerApp"):
    for f in ("delta/%s.delta", "fp/%s.ids", "fp/%s.zip", "ref/%s.res"):
        if f % app != "delta/HKMC_GPM.delta":
            shutil.copyfile(UP + "/files/porter/" + f % app, "files/porter/" + f % app)
for f in ("livepatch", "lp-lib"):
    shutil.copy(UP + "/bin/" + f, "bin/" + f)
shutil.copy(D + "/lane/lp-lane", "bin/lp-lane")
for s in ("edit2", "navi", "aa"):
    runpy.run_path("%s/%s.py" % (D, s), run_name="__main__")


def gate(body):
    """epp/Gate without Android Auto's roundabouts, which CarPlay and the navigation have no use for"""
    a = body.index(".field private static final ROUND:Ljava/lang/String;\n")
    body = body[:a] + body[a:].split("\n\n", 1)[1]
    body = one(body, """    const-string v0, "tbt_roundabouts"

    .line 16
    invoke-static {v0}, Lepp/Gate;->read(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    sput-object v0, Lepp/Gate;->ROUND:Ljava/lang/String;

""", "")
    a = body.index(".method public static cw(ZIII)Z\n")
    b = body.index(".end method\n", a) + len(".end method\n")
    body = body[:a] + body[b:].lstrip("\n")
    assert "ROUND" not in body and "roundabout" not in body
    return body


for app in ("HKMC_DiPO", "HKMC_Navi_ExSL"):
    p = "files/porter/delta/%s.delta" % app
    t = read(p)
    i = t.index("N Lepp/Gate; epp/Gate.smali ")
    head, _, rest = t[i:].partition("\n")
    n = int(head.rsplit(" ", 1)[1])
    lines = rest.split("\n")
    body = gate("\n".join(lines[:n]))
    t = t[:i] + "N Lepp/Gate; epp/Gate.smali %d\n%s\n" % (body.count("\n") + 1, body) + "\n".join(lines[n:])
    for r in ("R Lepp/Gate; ROUND:Ljava/lang/String;\n", "R Lepp/Gate; cw(ZIII)Z\n"):
        t = t.replace(r, "")
    assert "Gate;->ROUND" not in t and "Gate;->cw" not in t and "tbt_roundabouts" not in t, app
    write(p, t)

# the source inside an install file leaves the map out: it is the same file as files/osm.map beside it (or made anew by osm/make.py)
assert os.path.exists(D + "/package/files/osm.map"), "copy files/osm.map of the install file to dev/package/files/"
shutil.copytree(D + "/package", ".", dirs_exist_ok=True)
# approval 132: no function of the maker's as an override; 0.4.0 (approval 244): only the list of the names one app has in V040
assert [os.path.join(p, f) for p, _, n in os.walk("files/porter/overrides") for f in n] == ["files/porter/overrides/Iap2ServerApp/hyundai_kor_v040.names"]
for d in ("scripts", "svc"):
    for f in os.listdir(d):
        os.chmod("%s/%s" % (d, f), 0o755)
z = zipfile.ZipFile("files/k7logs.jar", "w", zipfile.ZIP_DEFLATED)
i = zipfile.ZipInfo("classes.dex", (2026, 12, 26, 0, 0, 0))
i.compress_type = zipfile.ZIP_DEFLATED
i.external_attr = 0o644 << 16
z.writestr(i, open(D + "/wifi/k.dex", "rb").read())
z.close()
head = read("NEMESIS.data").encode("utf-8")[:16384].decode("utf-8", "ignore")
assert all(re.search(r"^\[%s\]" % re.escape(s), head, re.M) for s in ("service.0", "service.1", "service.2", "app.0")), "NEMESIS reads services and apps in the first 16 KB only"
for f in ("LICENSE", "NOTICE.md"):
    shutil.copy(D + "/../" + f, f)
shutil.copytree(D + "/../LICENSES", "LICENSES")
