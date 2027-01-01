package epp;

import java.util.ArrayList;
import java.util.HashSet;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 * 1.8.0 (approval 112): the side streets of a junction merged from a small loop of roads (CompoundJunction), by the
 * stock engine's own order (Turn::CInformation: CheckComplexLink, MakeNormalSideStreet, MakePatternedSideStreet, FindMainLinks), read from
 * its code and written anew here. Until 1.7.9.1 every road out of the loop was drawn (K7: 8201, the stock 9 at the same place).
 *
 * At the end of the road into the junction the roads inside a junction are counted (link type 8; 11 and 14 too for the engine's nation 8).
 * None, or one with three roads in all: the roads at that one node, also those that may not be entered; without link type 11, and without
 * those that may not be entered when the road in is an underpass; any "complex" road among them: the engine gives none. Otherwise: the roads
 * that may be entered there, and along the inside roads, two in a row at most, the ordinary ones that may be entered at their far ends.
 *
 * What cannot be known here: the engine has the route, we have not. The way out is the road that fits the phone's turn, chosen as in
 * CompoundJunction; the engine's third condition of the first case (a route item's value, 1) is taken as met; its test of a turn within a
 * road is left out. No result or no such way out: the caller keeps today's value.
 */
final class StockStreets {
    interface Reader {
        /** MapLib.outs, or null */
        long[] read(long parcel, long link, int direction);
    }

    static final int HEAD = 6, ROW = 11, INSIDE = 8, NATION = 8, MOST = 29;

    static final class Arm {
        double angle;
        int type, depth, bit;
        boolean enter;
        long parcel, link;
        int way;
    }

    /** what a look found: the picture's values (roads 0: none, why), the engine's maths for the same roads, the way ("one node", "merged"), the arms */
    int roads, engineRoads, engineDir, nation = -1, inType = -1, inside, links;
    double direction, chosen;
    String why = "", path = "-";
    final ArrayList<Arm> arms = new ArrayList<Arm>();
    private final HashSet<Long> seen = new HashSet<Long>();

    private StockStreets no(String w) {
        why = w;
        roads = 0;
        return this;
    }

    private static boolean ok(long[] a) {
        return a != null && a.length >= HEAD && a[0] == 0 && a[5] >= 0 && a[5] <= 16 && a.length == HEAD + ROW * a[5];
    }

    private boolean inner(long type) {
        return type == INSIDE || nation == NATION && (type == 0xb || type == 0xe);
    }

    private boolean add(long[] a, int at, double approach, int depth) {
        if (a[at + 7] == a[at + 9] && a[at + 8] == a[at + 10]) return false;
        Arm m = new Arm();
        m.angle = StockMapJunction.angle(StockMapJunction.bearing(a[at + 9] - a[at + 7], a[at + 10] - a[at + 8], (a[at + 8] + a[at + 10]) / 720000.0) - approach);
        m.bit = PhoneJunction.roadBit((int) Math.round(m.angle));
        m.type = (int) a[at + 5];
        m.enter = a[at + 4] != 0;
        m.depth = depth;
        m.parcel = a[at];
        m.link = a[at + 1];
        m.way = a[at + 3] != 0 ? 1 : 0;
        arms.add(m);
        return arms.size() <= MOST;
    }

    /** 1.3.0 beta (trial 387): false = the answer without the way known from the map (383), for the record only */
    private boolean byWay = true;

    static StockStreets of(CompoundJunction.Plain p, Reader reader) {
        return of(p, reader, true);
    }

    static StockStreets of(CompoundJunction.Plain p, Reader reader, boolean byWay) {
        StockStreets s = new StockStreets();
        s.byWay = byWay;
        long[] a = reader.read(p.parcel, p.link, p.direction);
        if (!ok(a)) return s.no("not read " + (a == null || a.length == 0 ? -99 : a[0]));
        long self = a[1];
        s.inType = (int) a[2];
        s.nation = (int) a[4];
        s.links = (int) a[5];
        for (int at = HEAD; at < a.length; at += ROW) if (a[at + 2] != self && s.inner(a[at + 5])) s.inside++;
        s.seen.add(self);
        if (s.inside == 0 || s.inside == 1 && s.links == 3) {
            s.path = "one node";
            for (int at = HEAD; at < a.length; at += ROW) {
                if (a[at + 2] == self || a[3] != 0 && a[at + 4] == 0 || a[at + 5] == 0xb) continue;
                if (a[at + 6] != 0) return s.no("a complex road");
                if (!s.add(a, at, p.approach, 0)) return s.no("no direction");
            }
        } else {
            s.path = "merged";
            for (int at = HEAD; at < a.length; at += ROW) {
                if (a[at + 4] == 0 || a[at + 2] == self) continue;
                if (s.inner(a[at + 5])) {
                    if (!s.walk(a, at, p.approach, 1, reader)) return s.no(s.why.length() > 0 ? s.why : "no direction");
                } else if (s.seen.add(a[at + 2]) && !s.add(a, at, p.approach, 0)) return s.no("no direction");
            }
        }
        return s.choose(p, reader);
    }

    /** along the inside road of row at (the depth-th in a row) to its far end */
    private boolean walk(long[] a, int at, double approach, int depth, Reader reader) {
        if (depth > 2 || !seen.add(a[at + 2])) return true;
        long self = a[at + 2];
        long[] b = reader.read(a[at], a[at + 1], a[at + 3] != 0 ? 1 : 0);
        if (!ok(b)) {
            why = "not read inside " + (b == null || b.length == 0 ? -99 : b[0]);
            return false;
        }
        for (int i = HEAD; i < b.length; i += ROW) {
            if (b[i + 2] == self) continue;
            if (inner(b[i + 5])) {
                if (!walk(b, i, approach, depth + 1, reader)) return false;
            } else if (b[i + 4] != 0 && seen.add(b[i + 2]) && !add(b, i, approach, depth)) return false;
        }
        return true;
    }

    /**
     * 1.2.2 (approval 383): the roads of the loop from m on until the one that our way out leaves it by, 1: m itself leads to it; 0: m does not lead to it
     * (at most the loop's own roads, each only where it may be entered)
     */
    private static int leads(Arm m, CompoundJunction.Plain p, Reader reader) {
        if (!m.enter || p.loop == null || p.outLink == 0) return 0;
        if (m.parcel == p.outParcel && m.link == p.outLink) return 1;
        long parcel = m.parcel, link = m.link;
        int way = m.way;
        HashSet<String> been = new HashSet<String>();
        for (int n = 1; n <= 3; n++) {
            if (!p.loop.contains(parcel + ":" + link) || !been.add(parcel + ":" + link)) return 0;
            long[] b = reader.read(parcel, link, way);
            if (!ok(b)) return 0;
            int next = -1;
            for (int i = HEAD; i < b.length; i += ROW) {
                if (b[i + 2] == b[1] || b[i + 4] == 0) continue;
                if (b[i] == p.outParcel && b[i + 1] == p.outLink) return n;
                if (p.loop.contains(b[i] + ":" + b[i + 1])) next = next < 0 ? i : -2;
                if (next == -2) return 0;
            }
            if (next < 0) return 0;
            parcel = b[next];
            link = b[next + 1];
            way = b[next + 3] != 0 ? 1 : 0;
        }
        return 0;
    }

    /** 1.2.2 (approval 383): the stock draws the turn by the first road of the way; that road is known when it leads round the loop to our way out, and no other by fewer roads */
    private boolean first(Arm out, CompoundJunction.Plain p, Reader reader) {
        if (!"one node".equals(path) || p.bend != 0 || out.angle * p.requested <= 0) return false;
        int n = leads(out, p, reader);
        if (n == 0) return false;
        for (Arm m : arms) {
            if (m == out) continue;
            int k = leads(m, p, reader);
            if (k != 0 && k <= n) return false;
        }
        return true;
    }

    /** 1.3.0 beta (trial 387): the arm our way goes along, -1 not known */
    private int way(CompoundJunction.Plain p, Reader reader) {
        if (p.outLink == 0) return -1;
        for (int i = 0; i < arms.size(); i++) if (arms.get(i).parcel == p.outParcel && arms.get(i).link == p.outLink) return i;
        if (!"one node".equals(path) || p.bend != 0) return -1;
        int at = -1, least = 9;
        boolean two = false;
        for (int i = 0; i < arms.size(); i++) {
            int n = leads(arms.get(i), p, reader);
            if (n == 0 || n > least) continue;
            two = n == least;
            least = n;
            at = i;
        }
        return at < 0 || two || arms.get(at).angle * p.requested <= 0 || Math.abs(arms.get(at).angle) <= 12 ? -1 : at;
    }

    /** 1.3.0 beta (trial 387): the picture with arm i as the way out, as the engine moves roads that share a sector */
    private StockStreets drawn(CompoundJunction.Plain p, ArrayList<Double> angles, int i, int bits) {
        int[] e = StockMapJunction.engine(angles, i, p.requested);
        engineRoads = e[0];
        engineDir = e[1];
        chosen = arms.get(i).angle;
        if (arms.get(i).bit == 0) return no("no sector for the way out");
        if (p.bend != 0) {
            roads = StockMapJunction.bent(angles, p.bend, true);
            if (roads == 0) return no("a road without a sector with the bend");
            direction = PhoneJunction.displayAngle(PhoneJunction.roadBit((int) Math.round(chosen + p.bend)));
            return this;
        }
        boolean side = p.left ? e[1] > 24 : !p.right || e[1] > 0 && e[1] < 24;
        roads = side ? e[0] : bits;
        direction = side ? e[1] * 7.5 : PhoneJunction.displayAngle(arms.get(i).bit);
        return this;
    }

    /** the way out as CompoundJunction chooses it, the picture's sectors as there, and the engine's maths beside them */
    private StockStreets choose(CompoundJunction.Plain p, Reader reader) {
        if (arms.size() < 2) return no("fewer than two roads");
        double best = 999, second = 999;
        int at = -1, bits = 0;
        HashSet<Integer> sides = new HashSet<Integer>();
        ArrayList<Double> angles = new ArrayList<Double>();
        for (int i = 0; i < arms.size(); i++) {
            Arm m = arms.get(i);
            angles.add(m.angle);
            if (m.bit == 0 && Math.abs(m.angle) < 157.5) return no("a road without a sector");
            bits |= m.bit;
            if (!p.hasExit && (p.left && m.angle < -12 && m.angle >= -157.5 || p.right && m.angle > 12 && m.angle <= 157.5)) sides.add(m.bit);
            double err = Math.abs(StockMapJunction.angle(m.angle - p.requested));
            if (err < best) {
                second = best;
                best = err;
                at = i;
            } else if (err < second) second = err;
        }
        // 1.3.0 beta (trial 387): the road of our way out itself, or the one that leads round the loop to it: the way is known, no need to guess it by the angle
        int known = byWay ? way(p, reader) : -1;
        if (known >= 0) return drawn(p, angles, known, bits);
        if (best > (p.hasExit ? 35 : 60) || !p.hasExit && (p.left || p.right) && sides.size() != 1) return no("no way out");
        Arm out = arms.get(at);
        if (second - best < 15)
            for (Arm m : arms)
                if (m != out && Math.abs(StockMapJunction.angle(m.angle - p.requested)) - best < 15 && m.bit != out.bit) return no("two ways out");
        if (out.bit == 0) return no("no sector for the way out");
        int[] e = StockMapJunction.engine(angles, at, p.requested);
        engineRoads = e[0];
        engineDir = e[1];
        chosen = out.angle;
        if (Math.abs(StockMapJunction.angle(chosen - p.chosen)) > 45 && !first(out, p, reader)) return no("another way out");
        roads = bits;
        direction = PhoneJunction.displayAngle(out.bit);
        if (p.bend != 0) {
            // 1.2.0 (approval 362): the way turns before the junction: added to all of them, after the choice; where one has no sector then, the caller's stand
            roads = StockMapJunction.bent(angles, p.bend, true);
            if (roads == 0) return no("a road without a sector with the bend");
            direction = PhoneJunction.displayAngle(PhoneJunction.roadBit((int) Math.round(chosen + p.bend)));
        }
        return this;
    }

    /** one line of numbers for the record: angle:link type:may be entered:inside roads passed */
    String note(int oldRoads, double oldDirection) {
        StringBuilder s = new StringBuilder("ours ").append(oldRoads).append('/').append(Math.round(oldDirection / 7.5)).append(" stock ");
        if (roads != 0) s.append(roads).append('/').append(Math.round(direction / 7.5));
        else s.append("none (").append(why).append(')');
        s.append(" engine ").append(engineRoads).append('/').append(engineDir).append(" path ").append(path).append(" used ").append(roads != 0 ? "stock" : "ours")
                .append(" in ").append(inType).append(" inside ").append(inside).append(" of ").append(links).append(" nation ").append(nation).append(" arms");
        for (Arm m : arms) s.append(' ').append(Math.round(m.angle)).append(':').append(m.type).append(':').append(m.enter ? 1 : 0).append(':').append(m.depth);
        return s.toString();
    }
}
