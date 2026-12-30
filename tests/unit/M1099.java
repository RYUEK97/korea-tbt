package epp;
/**
 * 1.0.99, approvals 293 and 299, on made-up roads (a road north from 37 N 127 E, metres).
 * 293: the junction found counts also when the walk ends in a ring of roads or runs out of time just beyond it (as approval 285 for a road that cannot
 * be read). 299: a junction confirmed by such walks alone is provisional: two junctions some metres apart, the road between them not readable at
 * first, and the phone means the second: when later walks read on and find the second twice, it takes the first one's place.
 */
public class M1099 {
    private static int bad;

    private static void ck(String what, boolean ok, String got) {
        System.out.println((ok ? "  ok    " : "  WRONG ") + what + "  [" + got + "]");
        if (!ok) bad++;
    }

    private static long[] pt(double e, double n) {
        double la = 37;
        return new long[] {Math.round((127 + e / (111320 * Math.cos(Math.toRadians(la)))) * 360000), Math.round((la + n / 111320) * 360000)};
    }

    private static void row(long[] a, int at, long link, double len, double e1, double n1, double e2, double n2) {
        long[] x = pt(e1, n1), y = pt(e2, n2), v = {1, link, 0, Math.round(len), 2, x[0], x[1], y[0], y[1], x[0], x[1], y[0], y[1]};
        System.arraycopy(v, 0, a, at, v.length);
    }

    private static long[] node(int n) {
        long[] a = new long[5 + 17 * n];
        a[0] = 7;
        a[2] = a[3] = n;
        a[4] = 1;
        return a;
    }

    /** a junction of four at "at" metres north: the road in from "car", the road on ("beyond" metres), a street to each side */
    private static long[] cross(double car, double at, double beyond, long in, long out, long side) {
        long[] g = node(4);
        row(g, 5, in, at - car, 0, car, 0, at);
        row(g, 22, out, beyond, 0, at, 0, at + beyond);
        row(g, 39, side, 50, 0, at, 50, at);
        row(g, 56, side + 1, 50, 0, at, -50, at);
        return g;
    }

    /** the walk from the car's place for a turn m metres ahead; what: how the road beyond the first junction answers */
    private static long[] walk(final String what, final double beyond, float m) {
        final long[] first = cross(0, 300, beyond, 10, 11, 20);
        long[] p = pt(0, 0);
        return StockMapLookahead.find(first, 1, p[0] / 360000.0, p[1] / 360000.0, m, 1, 0, new StockMapLookahead.Reader() {
            @Override
            public long[] read(long q, long l, int d) {
                if (what.equals("ring")) return first; // the road on leads back into the junction it left
                if (what.equals("slow")) {
                    try {
                        Thread.sleep(820);
                    } catch (InterruptedException e) {
                        // the walk goes on
                    }
                    long[] n = node(2);
                    row(n, 5, 11, beyond, 0, 300, 0, 300 + beyond);
                    row(n, 22, 14, 60, 0, 300 + beyond, 0, 360 + beyond);
                    return n;
                }
                return null;
            }
        });
    }

    public static void main(String[] args) {
        System.out.println("-- 293: the walk ends just beyond the junction it found");
        for (String what : new String[] {"ring", "slow"}) {
            String word = what.equals("ring") ? "cycle" : "budget";
            for (int off : new int[] {8, 19}) {
                long[] f = walk(what, 12, 300 + off);
                ck(what + ", the phone " + off + " m off: the junction at 300 m, marked as not read to the end",
                        f != null && f[5] == 300 && StockMapLookahead.unread.equals(" unread " + word), (f == null ? "none " : f[5] + " ") + StockMapLookahead.lastReason + StockMapLookahead.unread);
            }
            long[] f = walk(what, 12, 300);
            ck(what + ", the phone's distance exact: found at once, nothing unread", f != null && StockMapLookahead.unread.length() == 0, StockMapLookahead.lastReason + StockMapLookahead.unread);
            f = walk(what, 12, 380);
            ck(what + ", no junction about the phone's 380 m: none, as before",
                    f == null && StockMapLookahead.lastReason.equals(what.equals("ring") ? "cycle" : "search-budget-or-hop-limit") && StockMapLookahead.unread.length() == 0, StockMapLookahead.lastReason + StockMapLookahead.unread);
        }
        System.out.println("-- 299: two junctions, the road between them not readable at first; the phone means the second");
        for (int gap : new int[] {12, 18, 25, 35}) {
            MapJunctionDisplay d = new MapJunctionDisplay();
            long t = 1000000;
            StringBuilder o = new StringBuilder();
            String shown = "-";
            boolean wasProvisional = false, replaced = false, provisionalAtEnd = false;
            for (int car = 0; car <= 280; car += 20, t += 1500) {
                final boolean read = car >= 60;
                long[] first = cross(0, 300, gap, 10, 11, 20);
                final long[] second = cross(300, 300 + gap, 60, 11, 14, 30);
                long[] p = pt(0, car);
                int m = 300 + gap - car;
                long[] f = StockMapLookahead.find(first, 1, p[0] / 360000.0, p[1] / 360000.0, m, 1, 0, new StockMapLookahead.Reader() {
                    @Override
                    public long[] read(long x, long l, int di) {
                        return l == 11 && read ? second : null;
                    }
                });
                boolean cut = StockMapLookahead.unread.length() > 0;
                String n = null;
                if (f != null) {
                    boolean a = Math.abs(f[5] - (300 - car)) <= 3;
                    long[] q = pt(0, a ? 300 : 300 + gap);
                    n = (a ? "A" : "B") + ":" + q[0] + ":" + q[1];
                }
                float[] r = d.apply("t", n, f == null ? null : new float[] {13, 1, 90, 0}, t, m, 1300, p[0] / 360000.0, p[1] / 360000.0, cut);
                shown = r == null ? "-" : d.node().substring(0, 1);
                wasProvisional |= d.provisional();
                replaced |= d.replaced;
                provisionalAtEnd = d.provisional();
                o.append(' ').append(n == null ? "-" : n.substring(0, 1)).append(cut ? "?" : "").append('>').append(shown).append(d.provisional() ? "?" : "").append(d.replaced ? "!" : "");
            }
            if (gap <= 25) ck(gap + " m apart: the first is confirmed provisionally, then the second takes its place and is certain",
                    shown.equals("B") && wasProvisional && replaced && !provisionalAtEnd, o.toString());
            else ck(gap + " m apart: the first is out of reach of the phone's distance: only ever the second", shown.equals("B") && !wasProvisional && !replaced, o.toString());
        }
        System.out.println("-- 299: what is certain stays");
        MapJunctionDisplay d = new MapJunctionDisplay();
        long[] p = pt(0, 0), a = pt(0, 300), b = pt(0, 315);
        String na = "A:" + a[0] + ":" + a[1], nb = "B:" + b[0] + ":" + b[1];
        float[] pic = {13, 1, 90, 0};
        double lo = p[0] / 360000.0, la = p[1] / 360000.0;
        d.apply("t", na, pic, 1000, 300, 1300, lo, la, false);
        d.apply("t", na, pic, 1500, 300, 1300, lo, la, false);
        for (int k = 0; k < 4; k++) d.apply("t", nb, pic, 2000 + 500 * k, 300, 1300, lo, la, false);
        ck("a junction confirmed by walks that read to the end is held against another one, as before", d.node().equals(na) && !d.provisional() && d.state.equals("confirmed-target-hold"), d.node().substring(0, 1) + " " + d.state);
        d.clear();
        d.apply("t", na, pic, 1000, 300, 1300, lo, la, true);
        d.apply("t", na, pic, 1500, 300, 1300, lo, la, true);
        ck("confirmed by walks that could not read on: provisional", d.provisional() && d.state.equals("matched-stable"), d.state);
        d.apply("t", nb, pic, 2000, 300, 1300, lo, la, true);
        d.apply("t", nb, pic, 2500, 300, 1300, lo, la, true);
        ck("  another junction from walks that could not read on either: held", d.node().equals(na) && d.provisional(), d.node().substring(0, 1));
        d.apply("t", nb, pic, 3000, 300, 1300, lo, la, false);
        ck("  another junction once from a walk that read to the end: still held", d.node().equals(na) && d.state.equals("confirmed-target-hold"), d.node().substring(0, 1) + " " + d.state);
        d.apply("t", na, pic, 3500, 300, 1300, lo, la, false);
        ck("  the same junction from a walk that read to the end: certain now", d.node().equals(na) && !d.provisional(), d.state);
        for (int k = 0; k < 4; k++) d.apply("t", nb, pic, 4000 + 500 * k, 300, 1300, lo, la, false);
        ck("  and then held against the other one", d.node().equals(na) && d.state.equals("confirmed-target-hold"), d.node().substring(0, 1) + " " + d.state);
        d.clear();
        d.apply("t", na, pic, 1000, 300, 1300, lo, la, true);
        d.apply("t", na, pic, 1500, 300, 1300, lo, la, true);
        d.apply("t", nb, pic, 2000, 300, 1300, lo, la, false);
        d.apply("t", na, pic, 2500, 300, 1300, lo, la, true);
        d.apply("t", nb, pic, 3000, 300, 1300, lo, la, false);
        ck("the other junction twice from walks that read to the end, a walk that could not read on between them: it takes the place",
                d.node().equals(nb) && d.replaced && !d.provisional() && d.state.equals("matched-stable"), d.node().substring(0, 1) + " " + d.state);
        d.apply("t", nb, pic, 3500, 300, 1300, lo, la, false);
        ck("  replaced is said once", !d.replaced && d.node().equals(nb), "");
        System.out.println(bad == 0 ? "M1099 ok" : "M1099 WRONG " + bad);
        System.exit(bad == 0 ? 0 : 1);
    }
}
