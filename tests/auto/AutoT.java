/** The decisions of KorAuto.Link, stepped as its main loop does. The CarPlay numbers with their times are those of links in a K7's system log (approval 279). */
public final class AutoT {
    static int bad, ok;
    static void ck(String what, boolean is) { if (is) ok++; else bad++; System.out.println((is ? "ok   " : "FAIL ") + what); }

    /** t0, value, t1, value ... in ms */
    static int at(long[] w, long t) { int v = (int) w[1]; for (int i = 0; i < w.length; i += 2) if (w[i] <= t) v = (int) w[i + 1]; return v; }

    /** runs it: when the word was sent; the screen opens OPEN ms after a word that comes while the status is right */
    static java.util.List<Long> run(boolean cp, long end, long[] st, long[] busy, long[] front, long open, StringBuilder notes) {
        KorAuto.Link l = new KorAuto.Link(cp);
        java.util.List<Long> sent = new java.util.ArrayList<Long>();
        long up = -1, arrives = -1, step;
        for (long t = 0; t < end; t += step) {
            boolean sending = arrives >= 0 && t < arrives;
            if (arrives >= 0 && t >= arrives) { l.sent(t); arrives = -1; if (open >= 0 && at(st, t) == (cp ? 4 : 6)) up = t + open; }
            boolean todo = l.read(at(st, t), t);
            if (l.note != null) notes.append(t).append(' ').append(l.note).append('\n');
            if (todo) {
                int f = at(front, t);
                if (up >= 0 && t >= up && t < up + 3000) f = KorAuto.PHONE; // then the user goes back
                if (l.act(at(busy, t) == 1, f, sending, t)) { sent.add(t); arrives = t + 1200; }
                if (l.note != null) notes.append(t).append(' ').append(l.note).append('\n');
            }
            step = l.near() ? 100 : 500;
        }
        return sent;
    }
    static final long[] FREE = {0, 0}, HOME = {0, KorAuto.HOME};
    static String go(boolean cp, long end, long[] st, long[] busy, long[] front, long open) { StringBuilder b = new StringBuilder(); String s = run(cp, end, st, busy, front, open, b).toString(); last = b.toString(); return s; }
    static String last;
    static boolean once(String s, long from, long to) { if (!s.matches("\\[\\d+\\]")) { System.out.println("   " + s + "\n" + last); return false; } long t = Long.parseLong(s.substring(1, s.length() - 1)); return t >= from && t <= to; }

    public static void main(String[] a) {
        // 12-29 10:59: 29340 found, 30960 session, 32500 there; 12-28 17:26: 16 s between; 12-29 15:20: 2 and 3 for 390 ms in all
        long[][] real = {{0, 0, 29340, 4, 29530, 1, 29580, 4, 30960, 2, 31250, 3, 32500, 4}, {0, 5, 5710, 4, 5720, 1, 5730, 4, 21740, 2, 21840, 3, 22270, 4},
            {0, 5, 8260, 4, 8300, 1, 8300, 4, 9510, 2, 9620, 3, 9900, 4}, {0, 0, 16440, 4, 16840, 1, 16850, 4, 17700, 2, 17880, 3, 18480, 4},
            {0, 5, 32890, 4, 32920, 1, 32930, 4, 37870, 2, 38370, 3, 38820, 4}};
        for (long[] w : real) { long there = w[w.length - 2]; ck("a session of the log, there at " + there + ": opened once, 1 to 2 s later", once(go(true, there + 120000, w, FREE, HOME, 700), there + 1000, there + 2100)); }
        ck("the car's own screen, opened too early, is still there for 0.6 s: opened after it", once(go(true, 120000, real[0], FREE, new long[] {0, 1, 31300, 2, 33100, 1}, 700), 33500, 34600));
        long[] none = {0, 0, 48330, 4, 48480, 1, 48490, 4, 89610, 5};
        ck("the phone found but no session for 41 s (12-29 15:36): nothing", go(true, 200000, none, FREE, HOME, 700).equals("[]"));
        long[] then = {0, 0, 48330, 4, 48480, 1, 48490, 4, 89610, 5, 92890, 4, 92930, 4, 97870, 2, 98370, 3, 98820, 4};
        ck("and the session right after it: opened", once(go(true, 200000, then, FREE, HOME, 700), 99820, 100900));
        ck("already connected when the program starts: after 45 s", once(go(true, 200000, new long[] {0, 4}, FREE, HOME, 700), 45000, 47000));
        long[] on = {0, 5, 1000, 4, 2300, 2, 2600, 3, 3000, 4}, aa = {0, 0, 5000, 6};
        ck("Android Auto: once, 1 to 2 s after the link", once(go(false, 300000, aa, FREE, HOME, 700), 6000, 7000));
        for (boolean cp : new boolean[] {true, false}) {
            long[] st = cp ? on : aa; long link = cp ? 3000 : 5000; String k = cp ? "CarPlay: " : "Android Auto: ";
            ck(k + "it is open already (the phone asked for it): nothing", go(cp, 60000, st, FREE, new long[] {0, 1, link + 300, 2, link + 9000, 1}, 700).equals("[]"));
            ck(k + "another screen in front (the radio): nothing, also when home comes 20 s later", go(cp, 90000, st, FREE, new long[] {0, 0, link + 20000, 1}, 700).equals("[]") && last.contains("left alone"));
            ck(k + "another screen for 5 s, then home: opened", once(go(cp, 90000, st, FREE, new long[] {0, 0, link + 5000, 1}, 700), link + 5000, link + 6000));
            ck(k + "the camera, a call, the confirmation or a dark screen for 40 s: opened 1 to 2 s after it", once(go(cp, 90000, st, new long[] {0, 1, link + 40000, 0}, HOME, 700), link + 41000, link + 42100));
            ck(k + "busy for 40 s with another screen in front, then home: opened", once(go(cp, 90000, st, new long[] {0, 1, link + 40000, 0}, new long[] {0, 0, link + 40000, 1}, 700), link + 41000, link + 42100));
            ck(k + "the camera again and again for less than a second between: waits", go(cp, link + 9000, st, new long[] {0, 1, link + 2000, 0, link + 2600, 1, link + 4000, 0, link + 4600, 1}, HOME, 700).equals("[]"));
            String s = go(cp, 120000, st, FREE, HOME, -1);
            ck(k + "it does not open: three tries, then no more", s.split(",").length == 3 && last.contains("did not open"));
            int v = cp ? 4 : 6;
            long[] w1 = cp ? new long[] {0, 5, 1000, 4, 2300, 2, 2600, 3, 3000, 4, 30000, 5, 45000, 4, 46300, 2, 46700, 3, 47000, 4} : new long[] {0, 0, 5000, 6, 30000, 1, 45000, 6};
            ck(k + "gone for 15 s and back: not again", once(go(cp, 200000, w1, FREE, HOME, 700), link + 1000, link + 2100) && last.contains("the same connection"));
            long[] w2 = cp ? new long[] {0, 5, 1000, 4, 2300, 2, 2600, 3, 3000, 4, 30000, 5, 95000, 4, 96300, 2, 96700, 3, 97000, 4} : new long[] {0, 0, 5000, 6, 30000, 1, 95000, 6};
            ck(k + "back after more than a minute: once more", go(cp, 200000, w2, FREE, HOME, 700).split(",").length == 2);
            long[] w3 = cp ? new long[] {0, 5, 1000, 4, 2300, 2, 2600, 3, 3000, 4, 10000, 5, 15000, 4, 16300, 2, 16700, 3, 17000, 4} : new long[] {0, 0, 5000, 6, 10000, 1, 17000, 6};
            ck(k + "gone in a call before it was opened, back soon: opened", once(go(cp, 200000, w3, new long[] {0, 1, 12000, 0}, HOME, 700), 18000, 19100));
        }
        ck("a status that cannot be read: nothing", go(true, 100000, new long[] {0, -1}, FREE, HOME, 700).equals("[]") && go(false, 100000, new long[] {0, -1}, FREE, HOME, 700).equals("[]"));
        String[][] fs = {{"com.mnsoft.navi", "com.mnsoft.navi.X", "1"}, {"kr.drive.home", "kr.drive.home.DriveHome", "1"}, {"kr.drive.home", "kr.drive.home.StartupNotice", "0"}, {"com.android.launcher3", "com.android.launcher3.view.Launcher", "1"},
            {"com.android.launcher2", "x", "1"}, {"com.mobis.splitscreen.right", "com.mobis.splitscreen.right.SplitScreenHome", "1"}, {"com.daudio.app.dipo", "com.daudio.app.dipo.ui.DipoActivity", "2"},
            {"com.google.android.projection.sink", "x", "2"}, {"com.nemesis.manager", "com.nemesis.manager.MainActivity", "0"}, {null, null, "0"}};
        for (String[] f : fs) ck("front: " + f[1] + " " + f[2], KorAuto.front(f[0], f[1]) == Integer.parseInt(f[2]));
        // odd values and times: never more than three words for a connection, none while busy, none but in front of home
        java.util.Random r = new java.util.Random(279);
        boolean fine = true;
        for (int n = 0; n < 20000 && fine; n++) {
            KorAuto.Link l = new KorAuto.Link(n % 2 == 0);
            int raw = 0, f = 1, words = 0; boolean busy = false; long t = 0;
            for (int i = 0; i < 400; i++) {
                if (r.nextInt(12) == 0) raw = r.nextInt(9) - 1;
                if (r.nextInt(20) == 0) f = r.nextInt(3);
                if (r.nextInt(20) == 0) busy = r.nextBoolean();
                t += r.nextInt(3000);
                boolean todo = l.read(raw, t);
                if ("link".equals(l.note)) words = 0;
                if (todo && l.act(busy, f, false, t)) { words++; if (busy || f != 1 || words > 3 || raw != (n % 2 == 0 ? 4 : 6)) fine = false; l.sent(t); }
            }
        }
        ck("8,000,000 odd steps: at most three words for a connection, none while busy, without a link or with another screen in front", fine);
        System.out.println(ok + " ok, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}
