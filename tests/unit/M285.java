package epp;
/**
 * 1.0.3, approval 285: the junction is found, and the road beyond it cannot be read (its far end lies at the edge of a map tile): the junction counts.
 * A made-up road north, a junction of four at 300 m, a road of some metres beyond it, whose far end cannot be read.
 */
public class M285 {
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

    /** the roads at the junction J metres on; ways 2: only the road that goes on, no junction */
    private static long[] junction(double j, double beyond, int ways) {
        long[] g = node(ways);
        row(g, 5, 10, j, 0, 0, 0, j);
        row(g, 22, 11, beyond, 0, j, 0, j + beyond);
        if (ways > 2) {
            row(g, 39, 12, 50, 0, j, 50, j);
            row(g, 56, 13, 50, 0, j, -50, j);
        }
        return g;
    }

    private static String find(long[] g, float target, final long[] next, boolean from) {
        StockMapLookahead.Reader r = new StockMapLookahead.Reader() {
            @Override public long[] read(long p, long l, int d) {
                return next;
            }
        };
        long[] p = pt(0, 0), f = from ? StockMapLookahead.findFrom(g, 1, target, 1, 0, r) : StockMapLookahead.find(g, 1, p[0] / 360000.0, p[1] / 360000.0, target, 1, 0, r);
        return (f == null ? "none" : "at " + f[5]) + " " + StockMapLookahead.lastReason + StockMapLookahead.unread;
    }

    public static void main(String[] a) {
        long[] edge = {7, -36, 0, 0, 0};
        for (int beyond : new int[] {12, 60}) for (int off : new int[] {-19, -8, 0, 8, 15, 19}) for (int from = 0; from < 2; from++) {
            String g = find(junction(300, beyond, 4), 300 + off, edge, from == 1);
            // exactly there, or the road beyond it leads past the place asked for: no need to read on
            ck((from == 1 ? "the turn after it" : "the turn ahead") + ", the road beyond " + beyond + " m, the phone " + off + " m off",
                    g.equals(off == 0 ? "at 300 matched-hop-0" : "at 300 matched-nearest-node unread -36"), g);
        }
        String g = find(junction(300, 60, 4), 380, edge, false);
        ck("the phone 80 m farther: not that junction, and the reason", g.equals("none incomplete-forward-node unread -36"), g);
        g = find(junction(300, 60, 2), 310, edge, false);
        ck("no junction there: none", g.equals("none incomplete-forward-node unread -36"), g);
        g = find(junction(300, 12, 4), 310, null, false);
        ck("nothing read at all", g.equals("at 300 matched-nearest-node unread none"), g);
        // the road beyond can be read, and there is a second junction as near to the phone's place: two that fit, as before
        long[] second = node(4);
        row(second, 5, 11, 12, 0, 300, 0, 312);
        row(second, 22, 14, 90, 0, 312, 0, 402);
        row(second, 39, 15, 50, 0, 312, 50, 312);
        row(second, 56, 16, 50, 0, 312, -50, 312);
        g = find(junction(300, 12, 4), 306, second, false);
        // 1.0.99 (approval 293): this made-up map ends in a ring, which the record now names; two that fit is still the reason, and none the answer
        ck("a second junction 12 m on: none is chosen, as before", g.startsWith("none multiple-nearby-target-nodes"), g);
        g = find(junction(300, 60, 4), 300, edge, false);
        ck("nothing left of the walk before", g.equals("at 300 matched-hop-0"), g);
        System.out.println(bad == 0 ? "M285 ok" : "M285 PROBLEMS " + bad);
        System.exit(bad == 0 ? 0 : 1);
    }
}
