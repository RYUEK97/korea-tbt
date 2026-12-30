package epp;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/**
 * 1.1.0. 319: MapRead.Guard, the power that goes during a read of one of the map's parts turns nothing off, the app's end in it does as before.
 * 317: OsmFork.near reads the roads on a thread of its own: the caller does not wait, the lookups after it are the same. Made-up roads.
 */
public final class M110 {
    private static final String[] PARTS = {"pictures", "kinds", "lanes", "place", "streets", "names"};
    private static int bad, pid = 100;

    private static void ck(String what, boolean ok, Object got) {
        System.out.println((ok ? "  ok    " : "  WRONG ") + what + "  [" + got + "]");
        if (!ok) bad++;
    }

    private static void in(MapRead.Guard g, int part) {
        switch (part) {
            case 0: g.picture(true); break;
            case 1: g.kind(true); break;
            case 2: g.lane(true); break;
            case 3: g.where(true); break;
            case 4: g.streets(true); break;
            default: g.name(true);
        }
    }

    private static String off(MapRead.Guard g) {
        boolean[] b = {g.picturesOff(), g.kindsOff(), g.lanesOff(), g.whereOff(), g.streetsOff(), g.namesOff()};
        String s = "";
        for (int i = 0; i < b.length; i++) if (b[i]) s += (s.isEmpty() ? "" : " ") + PARTS[i];
        return s.isEmpty() ? "none" : s;
    }

    /** one start of the app in start "boot" of the car: what is off then */
    private static String start(File f, long boot, int part) throws Exception {
        MapRead.Guard g = MapRead.Guard.open(f, boot, ++pid);
        String why = g.begin();
        g.active();
        if (part >= 0) in(g, part);
        return (why == null ? "" : "map off, ") + off(g);
    }

    private static void guard() throws Exception {
        System.out.println("-- 319: the end inside a read of a part");
        for (int p = 0; p < PARTS.length; p++) {
            File f = File.createTempFile("guard", ".state");
            f.deleteOnExit();
            start(f, 1, p);
            String second = start(f, 2, -1), third = start(f, 3, -1);
            ck(PARTS[p] + ": the power went: nothing off at the next start, nor at the one after it", second.equals("none") && third.equals("none"), second + ", " + third);
            start(f, 3, p);
            String same = start(f, 3, -1), later = start(f, 4, -1);
            ck("  the app died in it, the car still on: that part alone off, for good", same.equals(PARTS[p]) && later.equals(PARTS[p]), same + ", " + later);
        }
        File f = File.createTempFile("guard", ".state");
        f.deleteOnExit();
        start(f, 1, 0);
        start(f, 2, 0);
        String s = start(f, 2, -1);
        ck("the power went in it, and in the next start the app dies in it: off then", s.equals("pictures"), s);
    }

    private static final int LA = 20 * 5000, LO = 30 * 5000, STEPS = 40;
    private static final double M = 1 / 1.1132;

    private static void varint(ByteArrayOutputStream b, int v) {
        int x = v << 1 ^ v >> 31;
        while ((x & ~127) != 0) {
            b.write(x & 127 | 128);
            x >>>= 7;
        }
        b.write(x);
    }

    /** a road north through many tiles; every 1,000 m it parts: the left way goes into an underpass; and much else beside it, so that the reading takes time */
    private static byte[] file(int more) throws Exception {
        TreeMap<Integer, ByteArrayOutputStream> tiles = new TreeMap<Integer, ByteArrayOutputStream>();
        for (int k = 0; k < STEPS; k++) {
            int n = k * 1000;
            road(tiles, 1 | 64, 0, n, 0, n + 500);
            road(tiles, 1 | 64, 0, n + 500, 0, n + 1000);
            road(tiles, 1 | 64 | 32, 0, n + 500, -60, n + 700, -70, n + 900);
        }
        for (int i = 0; i < more; i++) {
            int e = 300 + i % 100 * 30, n = i / 100 * 40;
            road(tiles, 3, e, n, e + 11, n + 13, e + 25, n + 31);
        }
        int n = tiles.size(), at = 16 + 12 * n + 4;
        ByteBuffer h = ByteBuffer.allocate(at);
        h.put("KTBTOSM1".getBytes("US-ASCII")).putInt(20260101).putInt(n);
        ByteArrayOutputStream all = new ByteArrayOutputStream();
        for (Map.Entry<Integer, ByteArrayOutputStream> t : tiles.entrySet()) {
            Deflater d = new Deflater(9);
            d.setInput(t.getValue().toByteArray());
            d.finish();
            byte[] z = new byte[1 << 22];
            int l = d.deflate(z);
            h.putShort((short) (t.getKey() / 10000)).putShort((short) (t.getKey() % 10000)).putInt(at + all.size()).putInt(l);
            all.write(z, 0, l);
        }
        CRC32 c = new CRC32();
        c.update(h.array(), 0, 16 + 12 * n);
        h.putInt((int) c.getValue());
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        o.write(h.array());
        o.write(all.toByteArray());
        return o.toByteArray();
    }

    private static void road(TreeMap<Integer, ByteArrayOutputStream> tiles, int flags, int... m) {
        int[] p = new int[m.length];
        TreeMap<Integer, Boolean> in = new TreeMap<Integer, Boolean>();
        for (int i = 0; i < m.length; i += 2) {
            p[i] = LA + (int) Math.round(m[i + 1] * M);
            p[i + 1] = LO + 2500 + (int) Math.round(m[i] * M);
            in.put(p[i] / 5000 * 10000 + p[i + 1] / 5000, true);
        }
        for (int k : in.keySet()) {
            ByteArrayOutputStream b = tiles.get(k);
            if (b == null) tiles.put(k, b = new ByteArrayOutputStream());
            b.write(flags);
            b.write(0);
            b.write(7);
            varint(b, p.length / 2);
            int la = k / 10000 * 5000, lo = k % 10000 * 5000;
            for (int i = 0; i < p.length; i += 2) {
                varint(b, p[i] - la);
                varint(b, p[i + 1] - lo);
                la = p[i];
                lo = p[i + 1];
            }
        }
    }

    private static double la(double north) {
        return (LA + north * M) * 1e-5;
    }

    private static final double LON = (LO + 2500) * 1e-5;

    private static String s(OsmFork.Fork f) {
        return f == null ? "none" : f.picture + " " + f.degrees + " " + f.metres;
    }

    private static int tiles(OsmFork o) throws Exception {
        Field f = OsmFork.class.getDeclaredField("row");
        f.setAccessible(true);
        return f.getInt(o);
    }

    private static void osm() throws Exception {
        System.out.println("-- 317: the roads read beside the lookups");
        File f = File.createTempFile("m110", ".map");
        f.deleteOnExit();
        byte[] b = file(60000);
        FileOutputStream out = new FileOutputStream(f);
        out.write(b);
        out.close();
        OsmFork at = new OsmFork(f.getPath()), beside = new OsmFork(f.getPath());
        at.look(la(100), LON, 0, 400, 13);
        long whole = at.read, t = System.nanoTime();
        boolean here = beside.near(la(100), LON);
        long asked = (System.nanoTime() - t) / 1000000L;
        ck("the first question: not here, and nobody waits for it", !here && asked < Math.max(20, whole / 4), "asked " + asked + " ms, the reading " + whole + " ms");
        int no = 0;
        while (!beside.near(la(100), LON) && no++ < 2000) Thread.sleep(5);
        ck("then they are here, also for the next questions", beside.near(la(100), LON) && beside.near(la(200), LON), "after " + no);
        String a = s(at.look(la(100), LON, 0, 400, 13)), c = s(beside.look(la(100), LON, 0, 400, 13));
        ck("the same fork as read on the spot", a.equals(c) && a.startsWith("46 270 "), a + " / " + c);
        ck("the lookup tells the reading once", beside.read > 0, beside.read);
        beside.look(la(110), LON, 0, 390, 13);
        ck("  and not again", beside.read == 0, beside.read);
        // over the border of two tiles, 0.05 degrees or about 5.6 km each
        int was = tiles(beside);
        boolean over = beside.near(la(5600), LON);
        ck("another tile: not here yet, the roads before it stay as they are meanwhile", !over && tiles(beside) == was, over);
        over = beside.near(la(5500), LON);
        for (no = 0; !beside.near(la(5600), LON) && no < 2000; no++) Thread.sleep(5);
        a = s(at.look(la(5600), LON, 0, 900, 13));
        c = s(beside.look(la(5600), LON, 0, 900, 13));
        ck("then it is, with the same fork", tiles(beside) != was && a.equals(c) && a.startsWith("46 270 "), a + " / " + c);
        int same = 0, all = 0;
        for (int n = 100; n < 30000; n += 370) {
            while (!beside.near(la(n), LON)) Thread.sleep(2);
            int m = 500 - n % 1000 > 20 ? 500 - n % 1000 : 1500 - n % 1000;
            a = s(at.look(la(n), LON, 0, m, 13));
            if (a.equals(s(beside.look(la(n), LON, 0, m, 13)))) same++;
            if (a.startsWith("46")) all++;
        }
        ck("30 km north: every fork alike", same == 81 && all > 70, same + " alike, " + all + " underpasses");
        // a tile that is damaged
        b[b.length - 40] ^= 0x55;
        b[b.length / 2] ^= 0x55;
        out = new FileOutputStream(f);
        out.write(b);
        out.close();
        OsmFork broken = new OsmFork(f.getPath());
        String e = "read";
        try {
            for (int n = 100; n < 30000; n += 2000) while (!broken.near(la(n), LON)) Thread.sleep(2);
        } catch (java.io.IOException x) {
            e = x.getMessage();
        }
        ck("a damaged tile: told by the next question (MapRead then leaves the map alone, as before)", e.startsWith("roads not read, IOException"), e);
        System.out.println("-- 317: when the roads are read ahead (OsmUse.soon)");
        OsmUse u = new OsmUse();
        ck("a turn without an answer yet, asked for the first time: not asked, but soon", !u.asks(1, 13, 0, 900, true, false, 1000) && u.soon(13, 0, 900), "");
        ck("one the car's map has answered: no", !u.asks(2, 13, 0, 900, true, true, 1000) && !u.soon(13, 0, 900), "");
        ck("no fork, a roundabout, too far: no", !u.asks(3, 13, 0, 900, true, false, 1000) && !u.soon(1, 0, 900) && !u.soon(13, 1, 900) && !u.soon(13, 0, 3100), "");
    }

    public static void main(String[] a) throws Exception {
        guard();
        osm();
        System.out.println(bad == 0 ? "M110 ok" : "M110 WRONG " + bad);
        System.exit(bad == 0 ? 0 : 1);
    }
}
