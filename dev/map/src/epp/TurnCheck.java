package epp;

import android.util.Log;

import java.util.ArrayList;
import java.util.Iterator;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package, 2026-12-27 (0.3.0, approval 216).
 */

/**
 * For the record only, and only while the drive recorder is on (MapRead.places): how a left or right turn really went, against the arrow shown for
 * it. The map gave the junction, the engine's place of the car on its roads (MapRead.sample) the way driven: its direction before and after the
 * junction, cut by the distance to it and not by time. One line for each turn:
 *
 *   check turn N arrow A car C right|different        degrees, right positive
 *   check turn N arrow A car C left the route
 *   check turn N arrow A ... not known: WHY
 *
 * "different" only when the phone then goes on to a later turn of the same route: else the car may have taken another road than the route's.
 * Android Auto tells no place of a turn in its route, so there such a turn is "not known: route". svc/record.sh counts the four.
 * 0.3.4 (approval 231): "left the route" when the phone found another way since the arrow was shown (KorTbt.reroutes): the driver went another
 * way than the phone's, which says nothing about the arrow. Until 0.3.3 that was "different", as the phone's list just goes on then.
 * 0.4.0 (approval 236): "not known: the road bends" also where the way turns on just after the junction or before it: the direction right at it is not
 * the one of the 10 to 60 m, but about the arrow's. (approval 238): "different" waits LATE_MS, as the phone tells of another way up to 3 s after its first new turn.
 */
final class TurnCheck {
    private TurnCheck() {}

    /** the way before and after is read from FROM_M to TO_M off the junction (off the ring's edge of one with more nodes than one) */
    private static final double FROM_M = 10, TO_M = 60, PIECE_M = 15;
    /** the car came this near: it drove through; this much farther again without that: it did not */
    private static final double THROUGH_M = 30, GONE_M = 150;
    /** two places in a row farther apart: some are missing */
    private static final double GAP_M = 60;
    /** the arrow has steps of 22.5 degrees: one of them off is still right (as in the comparison of 12-26 on the PC). bent: the way itself turns */
    private static final int RIGHT = 28, BENT = 30, NEAR_ARROW = 45;
    /** the way right at the junction: from the place nearest to it as far as this */
    private static final double AT_M = 20;
    private static final long LATE_MS = 4000L, QUIET_MS = 10000L;
    private static final long ROUTE_MS = 180000L, OLD_MS = 600000L, AGAIN_MS = 120000L;

    private static final class Turn {
        int id, route, place, reroutes, arrow;
        String at;
        double lat, lon, radius, least = Double.MAX_VALUE;
        /** other: when the phone first asked about a later turn of the same route */
        long since, judged = -1, other = -1;
        String line;
    }

    private static final int PLACES = 400;
    private static final ArrayList<double[]> way = new ArrayList<double[]>();
    private static final ArrayList<Turn> turns = new ArrayList<Turn>();

    /**
     * the arrow (in 7.5-degree steps) that goes out for the turn at this node (MapJunctionDisplay's key "parcel:x:y" or with ":radius"). route,
     * place: which of the phone's routes, and where in its list of turns; 0 not known. reroutes: how often it has found another way
     */
    static void shown(int id, int route, int place, int reroutes, String node, int dir, long now) {
        String[] k = node.split(":");
        if (k.length < 3) return;
        String at = k[1] + ":" + k[2];
        int arrow = (int) Math.round(StockMapJunction.angle(dir * 7.5));
        for (Iterator<Turn> i = turns.iterator(); i.hasNext();) {
            Turn t = i.next();
            if (t.at.equals(at)) {
                // the same turn, also under a new number; judged already and still shown: over
                if (t.judged < 0 && t.line == null && t.least > THROUGH_M) {
                    t.id = id;
                    t.route = route;
                    t.place = place;
                    t.reroutes = reroutes;
                    t.arrow = arrow;
                }
                return;
            }
            // the map found the same turn at another node
            if (t.id == id && t.judged < 0 && t.line == null) i.remove();
        }
        Turn t = new Turn();
        t.id = id;
        t.route = route;
        t.place = place;
        t.reroutes = reroutes;
        t.at = at;
        t.arrow = arrow;
        t.lon = Long.parseLong(k[1]) / 360000.0;
        t.lat = Long.parseLong(k[2]) / 360000.0;
        t.radius = k.length > 3 ? Long.parseLong(k[3]) : 0;
        t.since = now;
        turns.add(t);
    }

    /** a question of the phone's: the turn it is about tells whether the car is still on the route */
    static void asked(int id, int route, int place, int reroutes, long now) {
        for (Turn t : turns) {
            if (t.line == null || t.judged >= 0 || id == t.id) continue;
            boolean on = t.route != 0 && route == t.route && place > t.place;
            if (on && reroutes == t.reroutes) {
                if (t.other < 0) t.other = now;
                if (now - t.other < LATE_MS) continue;
            }
            end(t, t.line + (!on ? " not known: route" : reroutes != t.reroutes ? " left the route" : " different"), now);
        }
    }

    static void place(double lat, double lon, long now) {
        if (way.size() == PLACES) way.remove(0);
        way.add(new double[] {lat, lon});
        for (Iterator<Turn> i = turns.iterator(); i.hasNext();) {
            Turn t = i.next();
            if (t.judged >= 0) {
                if (now - t.judged > AGAIN_MS) i.remove();
                continue;
            }
            if (t.line != null) {
                // asked once about a later turn and then no more: nothing tells of another way
                if (t.other >= 0 && now - t.other > QUIET_MS) end(t, t.line + " different", now);
                else if (now - t.since > ROUTE_MS) end(t, t.line + " not known: route", now);
                continue;
            }
            double d = StockMapJunction.distance(lon, lat, t.lon, t.lat) - t.radius;
            t.least = Math.min(t.least, d);
            if (t.least <= THROUGH_M && d >= TO_M) judge(t, now);
            else if (t.least > THROUGH_M && d > t.least + GONE_M) end(t, "arrow " + t.arrow + " not known: not driven through", now);
            else if (now - t.since > OLD_MS) end(t, "arrow " + t.arrow + " not known: too long", now);
        }
    }

    private static void judge(Turn t, long now) {
        String a = "arrow " + t.arrow;
        for (Turn o : turns)
            if (o != t && StockMapJunction.distance(o.lon, o.lat, t.lon, t.lat) < t.radius + o.radius + TO_M) {
                end(t, a + " not known: another turn beside it", now);
                return;
            }
        int n = way.size(), near = n - 1;
        double least = Double.MAX_VALUE;
        // the last time through: from the newest place back to where the car was nearest
        for (int i = n - 1; i >= 0; i--) {
            double d = off(t, i);
            if (d < least) {
                least = d;
                near = i;
            } else if (least <= THROUGH_M && d > TO_M) break;
        }
        double[] in = heading(t, near, -1), out = heading(t, near, 1);
        if (in == null || out == null) {
            end(t, a + " not known: places missing", now);
            return;
        }
        int car = (int) Math.round(StockMapJunction.angle(out[0] - in[0]));
        a += " car " + car;
        if (in[1] > BENT || out[1] > BENT) end(t, a + " not known: the road bends", now);
        else if (Math.abs(StockMapJunction.angle(car - t.arrow)) <= RIGHT) end(t, a + " right", now);
        else if (bends(t, near, car)) end(t, a + " not known: the road bends", now);
        else {
            t.line = a;
            t.since = now;
        }
    }

    /**
     * right at the junction the car went another way than over the whole stretch, and about as the arrow: a bend close to it, not the turn, made the
     * difference. A car that goes off to the other side stays "different"
     */
    private static boolean bends(Turn t, int near, int car) {
        if (t.radius > 0) return false;
        int in = at(t, near, -1), out = at(t, near, 1);
        if (in < 0 || out < 0) return false;
        double here = StockMapJunction.angle(bearing(near, out) - bearing(in, near));
        return Math.abs(StockMapJunction.angle(car - here)) > BENT && Math.abs(StockMapJunction.angle(here - t.arrow)) <= NEAR_ARROW;
    }

    /** the first place at least AT_M off the junction, -1 none; the places before it lie close together */
    private static int at(Turn t, int near, int step) {
        for (int i = near + step; i >= 0 && i < way.size() && apart(i, i - step) <= GAP_M; i += step)
            if (off(t, i) >= AT_M) return apart(near, i) < PIECE_M ? -1 : i;
        return -1;
    }

    private static double off(Turn t, int i) {
        double[] p = way.get(i);
        return StockMapJunction.distance(p[1], p[0], t.lon, t.lat) - t.radius;
    }

    /** {direction of travel, how far a piece of the way is off it}, before (-1) or after (1) the place nearest to the junction; null: too little */
    private static double[] heading(Turn t, int near, int step) {
        int from = -1, to = -1;
        for (int i = near + step; i >= 0 && i < way.size(); i += step) {
            if (apart(i, i - step) > GAP_M) break;
            double d = off(t, i);
            if (from < 0 && d >= FROM_M) from = i;
            if (from >= 0) to = i;
            if (d >= TO_M) break;
        }
        if (from < 0 || apart(from, to) < PIECE_M) return null;
        double whole = step > 0 ? bearing(from, to) : bearing(to, from), bent = 0;
        // no piece of it goes another way than the whole
        for (int i = from, j = from; j != to; ) {
            j += step;
            if (apart(i, j) < PIECE_M) continue;
            bent = Math.max(bent, Math.abs(StockMapJunction.angle((step > 0 ? bearing(i, j) : bearing(j, i)) - whole)));
            i = j;
        }
        return new double[] {whole, bent};
    }

    private static double apart(int i, int j) {
        double[] a = way.get(i), b = way.get(j);
        return StockMapJunction.distance(a[1], a[0], b[1], b[0]);
    }

    private static double bearing(int i, int j) {
        double[] a = way.get(i), b = way.get(j);
        return StockMapJunction.bearing(b[1] - a[1], b[0] - a[0], a[0]);
    }

    private static void end(Turn t, String what, long now) {
        t.judged = now;
        t.line = null;
        Log.i("EPP-MAP", "check turn " + t.id + " " + what);
    }
}
