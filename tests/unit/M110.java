package epp;

import java.io.File;

/**
 * 1.1.0. 319: MapRead.Guard, the power that goes during a read of one of the map's parts turns nothing off, the app's end in it does as before.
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

    public static void main(String[] a) throws Exception {
        guard();
        System.out.println(bad == 0 ? "M110 ok" : "M110 WRONG " + bad);
        System.exit(bad == 0 ? 0 : 1);
    }
}
