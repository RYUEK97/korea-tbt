package epp;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

/**
 * 1.1.1. 330: LoadedEngineRanges takes only the engine's own lines apart: the same places, and the same refusals, as taking every line apart. 329:
 * MapJunctionDisplay gives a plain junction's shape out with the first lookup, once for a turn, and everything else as before. 328: MapRead.Guard, the
 * app's end in a roundabout read turns those reads off alone; a state file of an older version goes on. Made-up lines and places.
 */
public class M111 {
    private static int bad;

    private static void ck(String what, boolean ok, String got) {
        System.out.println((ok ? "  ok    " : "  WRONG ") + what + "  [" + got + "]");
        if (!ok) bad++;
    }

    /** as until 1.1.0 */
    private static long[] every(BufferedReader in, String path) throws IOException {
        ArrayList<Long> values = new ArrayList<Long>();
        for (String line; (line = in.readLine()) != null;) {
            String[] f = line.trim().split("\\s+", 6);
            if (f.length != 6 || !f[5].equals(path) || f[1].length() != 4 || f[1].charAt(2) != 'x') continue;
            String[] range = f[0].split("-");
            try {
                if (range.length != 2) throw new NumberFormatException();
                long a = Long.parseLong(range[0], 16), b = Long.parseLong(range[1], 16);
                if (a <= 0 || b <= a || b > 0x100000000L || values.size() >= 32) throw new NumberFormatException();
                values.add(a);
                values.add(b);
            } catch (NumberFormatException e) {
                throw new IOException("invalid engine mapping", e);
            }
        }
        long[] r = new long[values.size()];
        for (int i = 0; i < r.length; i++) r[i] = values.get(i);
        return r;
    }

    private static String say(boolean now, String text, String path) {
        BufferedReader in = new BufferedReader(new StringReader(text));
        try {
            return Arrays.toString(now ? LoadedEngineRanges.parse(in, path) : every(in, path));
        } catch (IOException e) {
            return e.getMessage();
        }
    }

    private static String shape(float[] f) {
        return f == null ? "none" : (int) f[1] + "/" + (int) f[2];
    }

    public static void main(String[] args) throws Exception {
        String p = "/data/app/BIN/libengine.so";
        String[] names = {p, p, p + " (deleted)", "/x" + p, "/system/lib/libc.so", "", "[heap]", "/data/my file.so", p + "x", "  " + p + " "};
        String[] modes = {"r-xp", "rw-p", "r--p", "r-x", "---p"};
        Random r = new Random(330);
        int same = 0, refused = 0, found = 0, all = 5000;
        for (int i = 0; i < all; i++) {
            StringBuilder s = new StringBuilder();
            for (int n = r.nextInt(40); n > 0; n--) {
                long x = r.nextInt(1 << 30) * (long) (1 + r.nextInt(4));
                String range = r.nextInt(90) == 0 ? "zz-1" : r.nextInt(90) == 0 ? "100" : Long.toHexString(x) + "-" + Long.toHexString(x + r.nextInt(9999));
                s.append(range).append(r.nextBoolean() ? " " : "  ").append(modes[r.nextInt(5)]).append(" 0000 b3:02 7      ").append(names[r.nextInt(names.length)]).append('\n');
            }
            String now = say(true, s.toString(), p), was = say(false, s.toString(), p);
            if (now.equals(was)) same++;
            if (was.startsWith("invalid")) refused++;
            else if (was.length() > 2) found++;
        }
        ck("330: the engine's places in " + all + " made-up lists as before", same == all && refused > 100 && found > 1000, same + " same, " + refused + " refused, " + found + " found");

        MapJunctionDisplay d = new MapJunctionDisplay();
        double lo = 127, la = 37;
        String a = "1:" + Math.round(lo * 360000) + ":" + Math.round((la + 0.001) * 360000), b = "1:" + Math.round(lo * 360000) + ":" + Math.round((la + 0.0011) * 360000);
        float[] left = {13, 2065, 270, 0}, right = {13, 16, 90, 0};
        String s = shape(d.apply("t", a, left, 1000, 120, 650, lo, la, false, true)) + " " + d.state;
        ck("329: the first lookup gives the shape, not yet certain", s.equals("2065/270 confirming-node"), s);
        s = shape(d.apply("t", a, left, 1200, 118, 650, lo, la, false, true)) + " " + d.state;
        ck("a second one within 350 ms: as before", s.equals("none confirming-node"), s);
        s = shape(d.apply("t", a, left, 1600, 110, 650, lo, la, false, true)) + " " + d.state;
        ck("the second lookup makes it certain", s.equals("2065/270 matched-stable"), s);
        d.clear();
        s = shape(d.apply("u", a, left, 1000, 120, 650, lo, la, false, true)) + " " + shape(d.apply("u", b, right, 1600, 115, 650, lo, la, false, true)) + " "
                + shape(d.apply("u", a, left, 2200, 110, 650, lo, la, false, true)) + " " + shape(d.apply("u", b, right, 2800, 105, 650, lo, la, false, true));
        ck("two junctions in turn: only the first is given out, no to and fro", s.equals("2065/270 none none none"), s);
        s = shape(d.apply("u", b, right, 3400, 100, 650, lo, la, false, true)) + " " + d.state;
        ck("and the one found twice puts it right", s.equals("16/90 matched-stable"), s);
        d.clear();
        s = shape(d.apply("v", a, left, 1000, 120, 650, lo, la, false, false)) + " " + shape(d.apply("v", a, left, 1600, 115, 650, lo, la, false, false));
        ck("not quick (a fork, distances apart): with the second lookup", s.equals("none 2065/270"), s);
        d.clear();
        s = shape(d.apply("w", a, left, 1000, 120, 650, lo, la, true, true)) + " " + d.state;
        ck("a walk that could not read on: not with the first", s.equals("none confirming-node"), s);
        d.clear();
        s = shape(d.apply("x", null, null, 1000, 120, 650, lo, la, false, true)) + " " + shape(d.apply("x", a, left, 1600, 115, 650, lo, la, false, true));
        ck("nothing at first: the first junction found counts", s.equals("none 2065/270"), s);

        File f = new File(System.getProperty("eppdir"), "m111.state");
        f.getParentFile().mkdirs();
        f.delete();
        MapRead.Guard g = MapRead.Guard.open(f, 5, 10);
        String w = g.begin();
        g.active();
        g.ring(true);
        g = MapRead.Guard.open(f, 5, 11);
        w += " " + g.begin();
        ck("328: the app's end in a roundabout read: those off, all else on", w.equals("null null") && g.ringsOff() && !g.streetsOff() && !g.namesOff() && !g.lanesOff() && !g.kindsOff()
                && !g.whereOff() && !g.picturesOff(), w + " " + g.ringsOff());
        g.active();
        g = MapRead.Guard.open(f, 6, 12);
        w = "" + g.begin();
        ck("for good", w.equals("null") && g.ringsOff(), w + " " + g.ringsOff());
        f.delete();
        g = MapRead.Guard.open(f, 5, 10);
        g.begin();
        g.active();
        g.ring(true);
        g = MapRead.Guard.open(f, 6, 10);
        w = "" + g.begin();
        ck("the power gone in one: nothing off", w.equals("null") && !g.ringsOff(), w + " " + g.ringsOff());
        // 1.1.0's file is 88 bytes long
        f.delete();
        g = MapRead.Guard.open(f, 5, 10);
        g.begin();
        g.active();
        g.name(true);
        java.io.RandomAccessFile x = new java.io.RandomAccessFile(f, "rw");
        x.setLength(88);
        x.close();
        g = MapRead.Guard.open(f, 5, 11);
        w = "" + g.begin();
        ck("1.1.0's state file goes on", w.equals("null") && g.namesOff() && !g.ringsOff(), w + " " + g.namesOff());
        System.out.println(bad == 0 ? "M111 ok" : "PROBLEMS " + bad);
        System.exit(bad == 0 ? 0 : 1);
    }
}
