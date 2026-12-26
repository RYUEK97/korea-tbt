#!/usr/bin/env python3
"""Builds group.c into group.h, then lane.c with it into lp-lane. NDK is the folder of Android NDK r21e.

    NDK=<android-ndk-r21e> python3 dev/lane/build.py [--check]
--check only compares with the files that are there.
"""
import os
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
TOOL = HERE / "lp-lane"
BIN = Path(os.environ.get("NDK", "")) / "toolchains/llvm/prebuilt/linux-x86_64/bin"
CC = BIN / "armv7a-linux-androideabi17-clang"


def run(*cmd):
    p = subprocess.run([str(c) for c in cmd], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, universal_newlines=True)
    if p.returncode:
        sys.exit("failed: %s\n%s" % (" ".join(map(str, cmd)), p.stdout))
    return p.stdout


def main():
    if not CC.is_file():
        sys.exit("set NDK to the folder of Android NDK r21e")
    with tempfile.TemporaryDirectory() as d:
        d = Path(d)
        run(CC, "-mthumb", "-Oz", "-Wall", "-Wextra", "-Werror", "-ffreestanding", "-fno-stack-protector", "-fno-unwind-tables",
            "-fno-asynchronous-unwind-tables", "-c", HERE / "group.c", "-o", d / "group.o")
        # the function alone: no calls, no data
        if ".rel.text.lane" in run(BIN / "llvm-readelf", "-S", d / "group.o"):
            sys.exit("group.c needs something outside itself")
        run(BIN / "llvm-objcopy", "-O", "binary", "--only-section=.text.lane", d / "group.o", d / "group.bin")
        code = (d / "group.bin").read_bytes()
        code += b"\0" * (-len(code) % 4)
        rows = [", ".join("0x%02x" % b for b in code[i:i + 16]) for i in range(0, len(code), 16)]
        head = "/* dev/lane/group.c, built by build.py. Not to be edited. */\nstatic const unsigned char GROUP[] = {\n    %s,\n};\n" % ",\n    ".join(rows)
        (d / "group.h").write_text(head)
        (d / "lane.c").write_bytes((HERE / "lane.c").read_bytes())
        run(CC, "-O2", "-Wall", "-Wextra", "-Werror", "-fPIE", "-pie", "-s", "-o", d / "lp-lane", d / "lane.c")
        made = {HERE / "group.h": head.encode(), TOOL: (d / "lp-lane").read_bytes()}
    bad = [p for p, b in made.items() if not p.is_file() or p.read_bytes() != b]
    if "--check" in sys.argv[1:]:
        if bad:
            sys.exit("not what dev/lane builds: " + ", ".join(p.name for p in bad))
        return
    for p in bad:
        p.write_bytes(made[p])
        print("written:", p)
    TOOL.chmod(0o755)
    print("group.c: %d bytes of code" % len(code))


if __name__ == "__main__":
    main()
