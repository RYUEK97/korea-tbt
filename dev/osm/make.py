#!/usr/bin/env python3
"""0.4.0 (approvals 242, 245): the map epp/OsmFork reads, from an OpenStreetMap extract of South Korea (map data (c) OpenStreetMap contributors, ODbL).

python3 make.py <south-korea.osm.pbf> <osm.map> [<ways.pkl>]    needs pyosmium; <ways.pkl>, when named, gets the roads as read, for the tests

Tertiary roads and up with their slip roads; nothing else of the extract. The file, numbers big-endian:
  "KTBTOSM1", int map date (yyyymmdd), int tiles, then for each tile: short row, short column (TILE units of 0.00001 degrees), int offset from the
  file's start, int length; int CRC32 of all before it; then the tiles, each zlib-packed.
  A tile has every road with a point in it, whole: byte flags (0 to 3 the class, 16 bridge, 32 tunnel, 64 one way, 128 motor vehicles only), two
  bytes of the name's CRC32 (0 no name), varint points, then the points as signed varint differences, latitude first, from the tile's corner.
Two different points never have the same place: one is moved by a step (about 1 m), or a bridge would meet the road under it."""
import collections
import os
import pickle
import struct
import sys
import zlib

import osmium

TILE = 5000
CLASSES = ["motorway", "trunk", "primary", "secondary", "tertiary"]
CLASSES += [c + "_link" for c in CLASSES]


def official():
    """{way number: whether it is for motor vehicles only}, motorroad.txt: goes before the way's own tag"""
    d, now = {}, None
    for line in open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "motorroad.txt"), encoding="utf-8"):
        line = line.split("#")[0].strip()
        if line in ("[on]", "[off]"):
            now = line == "[on]"
        else:
            for n in line.split():
                assert int(n) not in d, n
                d[int(n)] = now
    return d


def flags(t, only=None):
    """the way's flags, and whether it is one way against its points; only: motorroad.txt's word on it"""
    h, one = t["highway"], t.get("oneway", "no")
    f = CLASSES.index(h)
    if t.get("bridge", "no") != "no":
        f |= 16
    if t.get("tunnel", "no") != "no":
        f |= 32
    if one in ("yes", "1", "true", "-1") or t.get("junction") == "roundabout" or h in ("motorway", "motorway_link") and one != "no":
        f |= 64
    if t.get("motorroad") == "yes" if only is None else only:
        f |= 128
    return f, one == "-1"


def varint(b, x):
    x = x << 1 ^ x >> 63
    while x > 127:
        b.append(x & 127 | 128)
        x >>= 7
    b.append(x)


def roads(pbf):
    """[(flags, name's number, [(row, column)])], and the newest change in the extract"""
    ways, newest, only = [], None, official()
    for w in osmium.FileProcessor(pbf).with_locations("flex_mem").with_filter(osmium.filter.EntityFilter(osmium.osm.WAY)).with_filter(osmium.filter.KeyFilter("highway")):
        t = {k.k: k.v for k in w.tags}
        if t["highway"] not in CLASSES:
            continue
        newest = w.timestamp if newest is None else max(newest, w.timestamp)
        p = [(n.ref, round(n.lat * 1e5), round(n.lon * 1e5)) for n in w.nodes if n.location.valid()]
        p = [a for i, a in enumerate(p) if i == 0 or a[0] != p[i - 1][0]]
        if len(p) > 1:
            f, back = flags(t, only.pop(w.id, None))
            ways.append((f, zlib.crc32(t["name"].encode()) % 65535 + 1 if t.get("name") else 0, p[::-1] if back else p))
    assert not only, "motorroad.txt: not in the extract: %s" % sorted(only)
    taken, place = {}, {}
    for _, _, p in ways:
        for r, a, o in p:
            if r in place:
                continue
            q = next(q for d in range(9) for q in ((a + i, o + j) for i in range(-d, d + 1) for j in range(-d, d + 1)) if q not in taken)
            taken[q] = r
            place[r] = q
    return [(f, n, [place[r] for r, _, _ in p]) for f, n, p in ways], newest


def main():
    ways, newest = roads(sys.argv[1])
    if len(sys.argv) > 3:
        pickle.dump(ways, open(sys.argv[3], "wb"), -1)
    tiles = collections.defaultdict(bytearray)
    for f, name, p in ways:
        for k in sorted({(a // TILE, o // TILE) for a, o in p}):
            b = tiles[k]
            b.append(f)
            b += struct.pack(">H", name)
            varint(b, len(p))
            la, lo = k[0] * TILE, k[1] * TILE
            for a, o in p:
                varint(b, a - la)
                varint(b, o - lo)
                la, lo = a, o
    packed = [(k, zlib.compress(bytes(tiles[k]), 9)) for k in sorted(tiles)]
    at = 16 + 12 * len(packed) + 4
    head = b"KTBTOSM1" + struct.pack(">ii", int(newest.strftime("%Y%m%d")), len(packed))
    for (a, o), z in packed:
        head += struct.pack(">hhii", a, o, at, len(z))
        at += len(z)
    with open(sys.argv[2], "wb") as out:
        out.write(head + struct.pack(">I", zlib.crc32(head)))
        for _, z in packed:
            out.write(z)
    print("roads %d, tiles %d, %d bytes, newest change %s, biggest tile %d" % (len(ways), len(packed), at, newest, max(len(z) for _, z in packed)))


if __name__ == "__main__":
    main()
