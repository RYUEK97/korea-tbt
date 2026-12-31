package epp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

/**
 * 1.1.1 (approval 328), for the drive record only, nothing shown changes: which way out of a roundabout the phone means when it does not say
 * (Kakao Navi on CarPlay: "enter the roundabout", no angle). From the car's map: the ring ahead and its ways out (find), then each way out is
 * weighed (choose) by the phone's next two turns, their kind and metres, and by the way round the ring: the phones count their metres to the
 * way out, not to where the ring begins. sure: the share of the way out chosen; SURE is what a picture would ask for. epp/MapRead.ring writes it
 * down, with the angle Naver Map gives beside it.
 */
final class RingExit {
    interface Reader {
        /** MapLib.outs: {0, own id, type, under, nation, n}, then rows of {parcel, link, id, begins here, may be entered, type, complex, x, y, next x, next y}; or null */
        long[] outs(long parcel, long link, int direction);

        /** metres, or -1 */
        double length(long parcel, long link, int direction);
    }

    static final int HEAD = 6, ROW = 11;
    private static final double SCALE = 360000.0;
    static final double SURE = 0.95;
    /** a ring's metres round */
    private static final double RING_MIN = 25, RING_MAX = 300;
    /** the phone's metres against the map's: along the roads after the ring, round the ring; a turn the map does not have, spread over so many metres */
    private static final double NEXT_M = 8, ROUND_M = 13, LOST = 0.12, LOST_M = 300;

    static final class Way {
        long parcel, link, id, x, y, nx, ny;
        int dir;

        double out() {
            return bearing(x, y, nx, ny);
        }
    }

    static final class Exit {
        Way way;
        /** metres round the ring to it, degrees from straight on (right positive), the phone's metres less the map's, its share */
        double arc, angle, off, share;
        /** the way back where the car came from: phones call that a U-turn */
        boolean back;
    }

    private final Reader r;
    final ArrayList<Exit> exits = new ArrayList<Exit>();
    String why = "";
    double entry, round, sure;
    private double cx, cy;
    private final HashMap<String, long[]> seen = new HashMap<String, long[]>();
    private int budget;

    RingExit(Reader r) {
        this.r = r;
    }

    static double bearing(long x, long y, long xx, long yy) {
        double lat = Math.toRadians((y + yy) / 2.0 / SCALE);
        return Math.toDegrees(Math.atan2((xx - x) * Math.cos(lat), yy - y));
    }

    /** -180 to 180 */
    static double turn(double a) {
        a %= 360;
        return a > 180 ? a - 360 : a <= -180 ? a + 360 : a;
    }

    private long[] outs(long p, long l, int d) {
        String k = p + ":" + l + ":" + d;
        if (seen.containsKey(k)) return seen.get(k);
        long[] a = r.outs(p, l, d);
        if (a != null && (a.length < HEAD || a[0] != 0 || a[5] < 0 || a[5] > 16 || a.length != HEAD + ROW * a[5])) a = null;
        seen.put(k, a);
        return a;
    }

    /** the ways at the end of a road that may be entered, without the road itself; null: not read. in[0]: the direction one arrives in, in[1]: how many roads meet */
    private ArrayList<Way> ways(Way w, double[] in) {
        long[] a = outs(w.parcel, w.link, w.dir);
        if (a == null) return null;
        ArrayList<Way> o = new ArrayList<Way>();
        boolean self = false;
        for (int i = HEAD; i < a.length; i += ROW) {
            Way v = new Way();
            v.parcel = a[i];
            v.link = a[i + 1];
            v.id = a[i + 2];
            v.dir = a[i + 3] != 0 ? 1 : 0;
            v.x = a[i + 7];
            v.y = a[i + 8];
            v.nx = a[i + 9];
            v.ny = a[i + 10];
            if (v.id == a[1]) {
                self = true;
                in[0] = bearing(v.nx, v.ny, v.x, v.y);
            } else if (a[i + 4] != 0) o.add(v);
        }
        in[1] = a[5];
        return self ? o : null;
    }

    /** the ring whose first road is w: always the way most to the left, one way, back to where it began; null: none */
    private ArrayList<Way> ring(Way w) {
        ArrayList<Way> o = new ArrayList<Way>();
        double turned = 0, metres = 0;
        Way at = w;
        for (int n = 0; n < 24; n++) {
            double len = r.length(at.parcel, at.link, at.dir);
            if (len <= 0 || (metres += len) > RING_MAX) return null;
            o.add(at);
            double[] in = new double[2];
            ArrayList<Way> next = ways(at, in);
            if (next == null) return null;
            double own = turn(in[0] - at.out());
            // only its two ends are known: a long piece of a ring turns left by more than half a circle
            turned += own > 60 && len > 20 ? own - 360 : own;
            long[] a = outs(at.parcel, at.link, at.dir);
            for (int i = HEAD; i < a.length; i += ROW) if (a[i + 2] == a[1] && a[i + 4] != 0) return null; // both ways: no ring
            Way left = null;
            double most = 999;
            for (Way v : next) {
                double t = turn(v.out() - in[0]);
                if (t < most) {
                    most = t;
                    left = v;
                }
            }
            if (left == null) return null;
            turned += most;
            if (left.x == w.x && left.y == w.y) {
                if (left.id != w.id || metres < RING_MIN || Math.abs(turned + 360) > 40) return null;
                cx = cy = 0;
                for (Way v : o) {
                    cx += v.x;
                    cy += v.y;
                }
                cx /= o.size();
                cy /= o.size();
                round = metres;
                return o;
            }
            at = left;
        }
        return null;
    }

    /** the ring ahead and its ways out: the car's road and direction, the metres left on it, the phone's metres; false: none, and why */
    boolean find(long parcel, long link, int dir, double rest, double meters) {
        exits.clear();
        Way at = new Way();
        at.parcel = parcel;
        at.link = link;
        at.dir = dir;
        double d = rest;
        for (int hop = 0; hop < 40; hop++) {
            double[] in = new double[2];
            ArrayList<Way> next = ways(at, in);
            if (next == null) return no("road ahead not read");
            if (d > meters + 25) return no("no ring");
            if (d >= meters - RING_MAX) for (Way v : next) {
                if (Math.abs(turn(v.out() - in[0])) > 120) continue;
                ArrayList<Way> o = ring(v);
                if (o == null) continue;
                entry = d;
                return exits(at, o, meters) || no("no way out");
            }
            Way best = null;
            double least = 999;
            for (Way v : next) {
                double t = Math.abs(turn(v.out() - in[0]));
                if (t < least) {
                    least = t;
                    best = v;
                }
            }
            if (best == null) return no("road ahead ends");
            double len = r.length(best.parcel, best.link, best.dir);
            if (len <= 0) return no("length not read");
            d += len;
            at = best;
        }
        return no("too many roads");
    }

    private boolean no(String w) {
        why = w;
        return false;
    }

    private boolean exits(Way from, ArrayList<Way> ring, double meters) {
        long x = Math.round(cx), y = Math.round(cy);
        long[] g = before(from, ring.get(0));
        double arc = 0, came = bearing(g[0], g[1], x, y);
        for (Way q : ring) {
            arc += r.length(q.parcel, q.link, q.dir);
            for (Way e : ways(q, new double[2])) {
                boolean inner = false;
                for (Way z : ring) if (z.id == e.id) inner = true;
                if (inner) continue;
                long[] f = beyond(e);
                Exit t = new Exit();
                t.way = e;
                t.arc = arc;
                t.angle = turn(bearing(x, y, f[0], f[1]) - came);
                t.back = Math.abs(t.angle) > 150;
                t.off = Math.abs(entry + arc - meters);
                exits.add(t);
            }
        }
        return exits.size() > 0;
    }

    /** the node a road goes to, {x, y}, or null */
    private long[] end(Way w, int dir, int col) {
        long[] a = outs(w.parcel, w.link, dir);
        if (a != null) for (int i = HEAD; i < a.length; i += ROW) if (a[i + 2] == a[1]) return new long[] {a[i + col], a[i + col + 1]};
        return null;
    }

    /** where a way out leads: the far end of a short one (a slip beside an island), else its next point */
    private long[] beyond(Way w) {
        long[] f = r.length(w.parcel, w.link, w.dir) >= 60 ? null : end(w, w.dir, 7);
        return f != null ? f : new long[] {w.nx, w.ny};
    }

    /** where the car comes from, in the same way */
    private long[] before(Way in, Way ring) {
        long[] f = r.length(in.parcel, in.link, in.dir) >= 60 ? null : end(in, 1 - in.dir, 7);
        if (f == null) f = end(in, in.dir, 9);
        return f != null ? f : new long[] {ring.x, ring.y};
    }

    private static boolean side(int type, double t) {
        switch (type) {
            case 1: case 20: case 47: return t <= -25 && t >= -155;
            case 2: case 21: case 48: return t >= 25 && t <= 155;
            case 13: case 49: case 22: case 52: return t <= -5 && t >= -75;
            case 14: case 50: case 23: case 53: return t >= 5 && t <= 75;
            default: return false;
        }
    }

    /** whether the phone's turn is one to a side: any other tells nothing */
    static boolean tells(int type) {
        return side(type, -45) || side(type, 45);
    }

    private static double normal(double x, double s) {
        return Math.exp(-x * x / 2 / s / s) / s / 2.5066;
    }

    /** the best product of the turns' chances along any natural way from here on; a turn not found counts as LOST */
    private double walk(Way w, double d, int[] type, double[] m, int k, int end, HashSet<String> path) {
        if (k == end) return 1;
        double none = 1;
        for (int i = k; i < end; i++) none *= LOST / LOST_M;
        if (--budget < 0) return none;
        double len = r.length(w.parcel, w.link, w.dir);
        if (len <= 0) return none;
        d += len;
        if (d > m[k] + 40 || !path.add(k + ":" + w.link + ":" + w.parcel + ":" + w.dir)) return none;
        double[] in = new double[2];
        ArrayList<Way> next = ways(w, in);
        if (next == null) return none * 3;
        double best = none, least = 999;
        boolean here = Math.abs(d - m[k]) <= 35 && in[1] >= 3;
        for (Way v : next) {
            double a = turn(v.out() - in[0]);
            least = Math.min(least, Math.abs(a));
            if (here && side(type[k], a))
                best = Math.max(best, (1 - LOST) * normal(d - m[k], NEXT_M) * walk(v, 0, type, m, k + 1, end, new HashSet<String>()));
        }
        for (Way v : next) {
            double a = Math.abs(turn(v.out() - in[0]));
            if (a > least + 25 || a > 75 && next.size() > 1) continue;
            best = Math.max(best, walk(v, d, type, m, k, end, path));
        }
        return best;
    }

    /** the way out with the greatest share (ways out within 22 degrees count together), after find(); type, m: the phone's next turns and their metres */
    Exit choose(int[] type, double[] m) {
        int end = 0;
        while (end < type.length && tells(type[end]) && m[end] > 0) end++;
        double sum = 0;
        for (Exit e : exits) {
            budget = 300;
            e.share = (e.back ? .05 : 1) * (.85 * normal(e.off, ROUND_M) + .15 * normal(e.off, 35));
            if (end > 0) e.share *= walk(e.way, 0, type, m, 0, end, new HashSet<String>());
            sum += e.share;
        }
        sure = 0;
        if (!(sum > 0)) return null;
        for (Exit e : exits) e.share /= sum;
        Exit best = null;
        for (Exit e : exits) {
            double g = 0;
            for (Exit o : exits) if (Math.abs(turn(e.angle - o.angle)) <= 22) g += o.share;
            if (g > sure || g == sure && best != null && e.share > best.share) {
                sure = g;
                best = e;
            }
        }
        return best;
    }
}
