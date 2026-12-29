package epp;

import android.content.Context;
import android.content.Intent;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/**
 * 0.4.0, approvals 242 and 245: epp/OsmFork on a small made-up map (no real place), epp/OsmUse, a damaged or missing file, and epp/MapRead in a car
 * whose engine is another one. The map: roads near the corner of four tiles, one unit 0.00001 degrees; the main road runs north.
 */
public final class M242 {
    private static final int LA = 20 * 5000, LO = 30 * 5000, TRUNK = 1, MOTORWAY = 0, LINK = 5, ROAD = 3, BRIDGE = 16, TUNNEL = 32, ONE = 64, CARS = 128;
    private static final double M = 1 / 1.1132, E = M / Math.cos(Math.toRadians(.05 * 20.5));
    private static int bad;
    private static final List<int[]> ROADS = new ArrayList<int[]>();

    private static void ck(String what, boolean ok, Object got) {
        System.out.println((ok ? "  ok    " : "  WRONG ") + what + "  [" + got + "]");
        if (!ok) bad++;
    }

    /** a road by its points in metres, east and north of the corner */
    private static void road(int flags, int name, int... at) {
        int[] r = new int[at.length + 2];
        r[0] = flags;
        r[1] = name;
        for (int i = 0; i < at.length; i += 2) {
            r[i + 2] = LA + (int) Math.round(at[i + 1] * M);
            r[i + 3] = LO + (int) Math.round(at[i] * E);
        }
        ROADS.add(r);
    }

    private static void varint(ByteArrayOutputStream b, int v) {
        int x = v << 1 ^ v >> 31;
        while (x > 127) {
            b.write(x & 127 | 128);
            x >>>= 7;
        }
        b.write(x);
    }

    /** the file as dev/osm/make.py writes it */
    private static byte[] file() throws Exception {
        TreeMap<Integer, ByteArrayOutputStream> tiles = new TreeMap<Integer, ByteArrayOutputStream>();
        for (int[] r : ROADS) {
            TreeMap<Integer, Boolean> in = new TreeMap<Integer, Boolean>();
            for (int i = 2; i < r.length; i += 2) in.put(r[i] / 5000 * 10000 + r[i + 1] / 5000, true);
            for (int k : in.keySet()) {
                ByteArrayOutputStream b = tiles.get(k);
                if (b == null) tiles.put(k, b = new ByteArrayOutputStream());
                b.write(r[0]);
                b.write(r[1] >> 8);
                b.write(r[1]);
                varint(b, r.length / 2 - 1);
                int la = k / 10000 * 5000, lo = k % 10000 * 5000;
                for (int i = 2; i < r.length; i += 2) {
                    varint(b, r[i] - la);
                    varint(b, r[i + 1] - lo);
                    la = r[i];
                    lo = r[i + 1];
                }
            }
        }
        int n = tiles.size(), at = 16 + 12 * n + 4;
        ByteBuffer h = ByteBuffer.allocate(at);
        h.put("KTBTOSM1".getBytes("US-ASCII")).putInt(20260101).putInt(n);
        ByteArrayOutputStream all = new ByteArrayOutputStream();
        for (Map.Entry<Integer, ByteArrayOutputStream> t : tiles.entrySet()) {
            Deflater d = new Deflater(9);
            d.setInput(t.getValue().toByteArray());
            d.finish();
            byte[] z = new byte[65536];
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

    private static File put(File d, String name, byte[] b) throws Exception {
        File f = new File(d, name);
        FileOutputStream o = new FileOutputStream(f);
        o.write(b);
        o.close();
        return f;
    }

    private static double la(double north) {
        return (LA + north * M) * 1e-5;
    }

    private static double lo(double east) {
        return (LO + east * E) * 1e-5;
    }

    private static OsmFork.Fork look(OsmFork o, double east, double north, int heading, double metres, int type) throws Exception {
        return o.look(la(north), lo(east), heading, metres, type);
    }

    private static OsmFork.Fork look(OsmFork o, double east, double north, int heading, double metres, int type, long skip) throws Exception {
        return o.look(la(north), lo(east), heading, metres, type, skip);
    }

    /** a turn to the left into the underpass, driven to 5 m before its end */
    private static OsmUse passed(OsmFork o) throws Exception {
        OsmUse u = new OsmUse();
        for (int m = 60; m >= 5; m -= 5) if (u.asks(7, 13, 0, m, false, false, 100000 - m * 100)) u.take(look(o, 0, 500 - m, 0, m, 13, u.passed()));
        return u;
    }

    private static String s(OsmFork.Fork f) {
        return f == null ? "none" : f.picture + " " + f.degrees + " " + f.type + "/" + f.link;
    }

    private static void is(String what, OsmFork.Fork f, String want) {
        ck(what, s(f).equals(want), s(f));
    }

    private static String fails(File f) {
        try {
            OsmFork o = new OsmFork(f.getPath());
            try {
                look(o, 0, 0, 0, 500, 13);
                return "read";
            } finally {
                o.close();
            }
        } catch (Exception e) {
            return e.getClass().getSimpleName();
        }
    }

    private static void set(String field, Object v) throws Exception {
        Field f = MapRead.class.getDeclaredField(field);
        f.setAccessible(true);
        f.set(null, v);
    }

    /** a question to MapRead 3 times, as the phone's updates come; what it answered */
    private static List<Intent> ask(int id, int type, int metres) throws Exception {
        synchronized (Context.sent) {
            Context.sent.clear();
        }
        for (int i = 0; i < 3; i++) {
            Intent p = new Intent("gps");
            p.putExtra("com.hkmc.telematics.gis.extra.LAT", la(0));
            p.putExtra("com.hkmc.telematics.gis.extra.LON", lo(0));
            p.putExtra("com.hkmc.telematics.gis.extra.HEADING", 0);
            MapRead.position(p);
            Intent q = new Intent(MapRead.ASK);
            q.putExtra("id", id);
            q.putExtra("type", type);
            q.putExtra("m", metres);
            q.putExtra("limit", 350);
            MapRead.onAsk(q);
            Thread.sleep(700);
        }
        List<Intent> r = new ArrayList<Intent>();
        for (Intent i : new ArrayList<Intent>(Context.sent)) if (MapRead.ANSWER.equals(i.action)) r.add(i);
        return r;
    }

    public static void main(String[] a) throws Exception {
        // the main road north, a motor vehicles' one, parted by a slip road to the right at 500 m; 200 m on it goes under a road
        road(TRUNK | ONE | CARS, 7, 0, -300, 0, 500);
        road(TRUNK | ONE | CARS, 7, 0, 500, 0, 700);
        road(TRUNK | ONE | CARS | TUNNEL, 7, 0, 700, 0, 800);
        road(TRUNK | ONE | CARS, 7, 0, 800, 0, 2000);
        road(TRUNK + LINK | ONE, 0, 0, 500, 40, 600, 60, 800);
        // the slip road ends in a road that has a bridge soon after: not the fork's
        road(ROAD, 9, 60, 800, 60, 850);
        road(ROAD | BRIDGE, 9, 60, 850, 60, 880);
        road(ROAD, 9, 60, 880, 60, 1500);
        // 2000 m: a motorway's exit beside its bridge; 3000 m on another road: over a bridge or beside it, to the left
        road(MOTORWAY | ONE, 8, 3000, 0, 3000, 1000);
        road(MOTORWAY | ONE | BRIDGE, 8, 3000, 1000, 3000, 1200);
        road(MOTORWAY + LINK | ONE, 0, 3000, 1000, 3040, 1150);
        road(ROAD | ONE, 5, -3000, 0, -3000, 1000);
        road(ROAD | ONE | BRIDGE, 5, -3000, 1000, -3000, 1200);
        road(ROAD | ONE, 6, -3000, 1000, -3040, 1150);
        // a road across, above the main one without a crossing
        road(ROAD | BRIDGE, 4, -200, 760, 200, 760);
        File d = File.createTempFile("m242", "");
        d.delete();
        d.mkdirs();
        byte[] whole = file();
        File f = put(d, "osm.map", whole);
        OsmFork o = new OsmFork(f.getPath());
        ck("the map's date", o.date == 20260101, o.date);
        is("keep left into the underpass, on an urban expressway", look(o, 0, 0, 0, 500, 13), "46 270 1/2");
        is("straight on: the same", look(o, 0, 0, 0, 500, 3), "46 270 1/2");
        is("keep right, beside it; the bridge after the slip road's end does not count", look(o, 0, 0, 0, 500, 14), "46 90 1/2");
        is("the phone's point 190 m after the fork", look(o, 0, 0, 0, 690, 14), "46 90 1/2");
        is("260 m after it: another place", look(o, 0, 0, 0, 760, 14), "none");
        is("the phone's point 60 m before the fork", look(o, 0, 0, 0, 440, 13), "46 270 1/2");
        is("the way beside it is told within 1200 m only", look(o, 0, -290, 0, 1210, 14), "none");
        is("the car 25 m beside the road", look(o, 25, 0, 5, 500, 13), "46 270 1/2");
        is("40 m beside it: not on it", look(o, 40, 0, 0, 500, 13), "none");
        is("against the one-way road", look(o, 0, 300, 180, 200, 13), "none");
        is("past the fork: none ahead", look(o, 0, 520, 0, 100, 13), "none");
        is("beyond 3000 m", look(o, 0, 0, 0, 3001, 13), "none");
        is("a motorway's exit to the right is no such fork", look(o, 3000, 500, 0, 500, 14), "none");
        is("but on over its bridge", look(o, 3000, 500, 0, 500, 13), "44 270 0/2");
        is("over the bridge at the right", look(o, -3000, 500, 0, 500, 14), "44 90 5/4");
        is("to the left beside a bridge", look(o, -3000, 500, 0, 500, 13), "43 270 5/4");
        is("a place without a map", o.look(1, 1, 0, 500, 13), "none");
        is("and back again", look(o, 0, 20, 0, 480, 13), "46 270 1/2");
        ck("the tiles were read again for it", o.read > 0, o.read);
        look(o, 0, 30, 0, 470, 13);
        ck("not for the next lookup", o.read == 0, o.read);
        o.close();

        ck("no file", fails(new File(d, "none")).equals("FileNotFoundException"), "");
        ck("an empty one", fails(put(d, "e", new byte[0])).equals("EOFException"), "");
        ck("another one", !fails(put(d, "x", new byte[500])).equals("read"), fails(new File(d, "x")));
        int wrong = 0, throughs = 0;
        for (int i = 0; i < whole.length; i += 7) {
            byte[] w = whole.clone();
            w[i] ^= 0x10;
            String r = fails(put(d, "w", w));
            if (r.equals("read")) throughs++; // a tile the lookup did not need
            else if (!r.equals("IOException") && !r.equals("EOFException")) wrong++;
        }
        ck("a changed byte anywhere: refused, or in a tile not read", wrong == 0 && throughs < whole.length / 14, throughs + " of " + whole.length / 7 + " not read");
        for (int l = 1; l < whole.length; l += 97) if (!fails(put(d, "w", Arrays.copyOf(whole, l))).endsWith("Exception")) wrong++;
        ck("cut off anywhere: refused", wrong == 0, wrong);

        OsmUse u = new OsmUse();
        ck("a car with its own map: not asked at once", !u.asks(1, 13, 0, 900, true, false, 1000), "");
        ck("nor after 2.9 s", !u.asks(1, 13, 0, 900, true, false, 3900), "");
        ck("after 3 s it is", u.asks(1, 13, 0, 900, true, false, 4000), "");
        ck("the car's own map has answered: no more", !u.asks(1, 13, 0, 900, true, true, 5000) && !u.asks(1, 13, 0, 900, true, false, 9000), "");
        ck("another turn waits anew", !u.asks(2, 13, 0, 900, true, false, 9000) && u.asks(2, 13, 0, 900, true, false, 12000), "");
        ck("without the car's map at once", u.asks(3, 14, 0, 900, false, false, 12000), "");
        ck("no turns, no roundabouts, none beyond 3 km", !u.asks(4, 1, 0, 900, false, false, 1) && !u.asks(4, 13, 1, 900, false, false, 1) && !u.asks(4, 13, 0, 3100, false, false, 1), "");
        o = new OsmFork(f.getPath());
        OsmFork.Fork p = look(o, 0, 0, 0, 500, 13), q = look(o, 0, 0, 0, 500, 14);
        u.asks(5, 13, 0, 900, false, false, 1);
        ck("one lookup does not count, two do", u.take(p) == null && u.take(p) == p, "");
        ck("it stands with none and with one other", u.take(null) == p && u.take(q) == p && u.take(q) == q, "");
        u.asks(6, 13, 0, 900, false, false, 1);
        ck("not for the next turn", u.take(q) == null, "");
        // 253: two forks 20 m apart, the car's place not yet past the first as the phone goes on
        String two = "";
        u = new OsmUse();
        for (int m = 60; m >= 5; m -= 5) if (u.asks(7, 13, 0, m, false, false, 100000 - m * 100)) u.take(look(o, 0, 500 - m, 0, m, 13, u.passed()));
        ck("the first fork's picture to its end", u.take(null) != null, "");
        for (int[] x : new int[][] {{14, 20}, {13, 20}, {3, 25}}) {
            OsmUse v = passed(o);
            for (int i = 0; i < 4; i++) two += v.asks(8, x[0], 0, x[1], false, false, 200000 + i * 500) ? s(v.take(look(o, 0, 490, 0, x[1], x[0], v.passed()))) + ", " : "not asked, ";
        }
        ck("the second fork does not take the first one's", two.equals("none, none, none, none, none, none, none, none, none, none, none, none, "), two);
        // the same kind with the first one's last metres until its own distance comes
        OsmUse v = passed(o);
        two = "";
        for (int i = 0; i < 4; i++) two += v.asks(8, 13, 0, i < 2 ? 5 : 18, false, false, 200000 + i * 500) ? s(v.take(look(o, 0, 490, 0, 18, 13, v.passed()))) + ", " : "not asked, ";
        ck("nor before its own distance comes", two.equals("not asked, not asked, none, none, "), two);
        // the same turn under a new number near its end: its picture again
        v = passed(o);
        two = "";
        for (int i = 0; i < 6; i++) two += v.asks(8, 13, 0, 5, false, false, 200000 + i * 500) ? s(v.take(look(o, 0, 495, 0, 5, 13, v.passed()))) + ", " : "not asked, ";
        ck("the same turn under a new number has it still", two.equals("not asked, not asked, not asked, none, 46 270 1/2, 46 270 1/2, "), two);
        // it was a new one after all, its own distance came late: the first one's picture goes
        two = "";
        for (int i = 0; i < 3; i++) two += v.asks(8, 13, 0, 18, false, false, 203000 + i * 500) ? s(v.take(look(o, 0, 495, 0, 18, 13, v.passed()))) + ", " : "not asked, ";
        ck("and loses it when a farther distance comes", two.equals("none, none, none, "), two);
        // the same fork truly ahead again (round a block)
        v = passed(o);
        two = "";
        for (int i = 0; i < 2; i++) two += v.asks(8, 13, 0, 400, false, false, 200000 + i) ? s(v.take(look(o, 0, 100, 0, 400, 13, v.passed()))) + ", " : "not asked, ";
        ck("the same fork 400 m ahead again counts", two.equals("none, 46 270 1/2, "), two);
        // a new number far from it (another way): asked at once, nothing left out
        v = new OsmUse();
        for (int i = 0; i < 3; i++) if (v.asks(7, 13, 0, 400, false, false, 1000 + i)) v.take(look(o, 0, 100, 0, 400, 13, v.passed()));
        two = "";
        for (int i = 0; i < 2; i++) two += v.asks(8, 14, 0, 390, false, false, 2000 + i) ? s(v.take(look(o, 0, 110, 0, 390, 14, v.passed()))) + ", " : "not asked, ";
        ck("a turn given up 400 m before: its fork may be the next one's", two.equals("none, 46 90 1/2, "), two);
        // the fork stood 60 m behind the first turn's point, so it is the second's (80 m on): not left out
        v = new OsmUse();
        for (int m = 60; m >= 5; m -= 5) if (v.asks(7, 13, 0, m, false, false, 1000)) v.take(look(o, 0, 440 - m, 0, m, 13, v.passed()));
        two = "";
        for (int i = 0; i < 2; i++) two += v.asks(8, 14, 0, 80, false, false, 9000 + i) ? s(v.take(look(o, 0, 440, 0, 80, 14, v.passed()))) + ", " : "not asked, ";
        ck("a fork behind the first turn's point is the second's", two.equals("none, 46 90 1/2, "), two);
        o.close();

        // MapRead in a car with another engine
        MapRead.enginePath = put(d, "engine", new byte[] {1, 2, 3}).getPath();
        MapRead.osmPath = f.getPath();
        MapRead.listen(new Context());
        List<Intent> r = ask(77, 13, 500);
        ck("another engine: answered by the package's map", r.size() == 2, r.size());
        if (r.size() == 2) {
            Intent i = r.get(1);
            String g = i.getIntExtra("id", 0) + " " + i.getIntExtra("type", 0) + " dir " + i.getIntExtra("dir", 0) + " road " + i.getIntExtra("road", 9) + " " + i.getIntExtra("troad", 9)
                    + "/" + i.getIntExtra("tlink", 9) + " big " + i.getIntExtra("big", 9);
            ck("the picture, the road into the turn, no enlarged picture", g.equals("77 46 dir 36 road -1 1/2 big 0"), g);
        }
        r = ask(78, 1, 500);
        ck("a left turn: nothing", r.isEmpty(), r.size());
        // the file is gone bad under way: the map is left alone, nothing else happens
        set("osmPath", new File(d, "none").getPath());
        set("osmTried", false);
        set("osm", null);
        set("started", false);
        set("dead", false);
        r = ask(79, 13, 500);
        Field dead = MapRead.class.getDeclaredField("dead");
        dead.setAccessible(true);
        ck("no map in the package: as until now", r.isEmpty() && dead.getBoolean(null), r.size());
        System.out.println(bad == 0 ? "M242 ok" : "M242: " + bad + " WRONG");
        System.exit(bad == 0 ? 0 : 1);
    }
}
