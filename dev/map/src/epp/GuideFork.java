package epp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 * Underpass or overpass at the turn ahead, from the stock navigation's own guidance codes.
 *
 * The stock draws these pictures from a code its map keeps for each way out of a junction, not from the roads' underpass and
 * overpass attributes: CHafkParcel::ConvertingRGCode -> CGuidanceUtility::GetTurnIconIdByCode -> the cluster's SetCaseUnderPass
 * and SetCaseOverPass. Naver Map sends CarPlay neither the word nor a type of its own for them, only "keep left / right" and the
 * places ahead. So: walk the road on to the phone's distance, find a fork there with such a code, take the branch on the phone's side.
 */
final class GuideFork {
    /** what the last lookup saw: numbers only, no road ids and no places */
    static String why = "";
    static String node;
    /** 1.7.7 (approval 100): the map's own distance from the car along the roads to the fork found (node), -1 none; for the record only */
    static double nodeAt = -1;
    /** 1.1.2 (approval 350): the fork taken is one with the stock's own code, on the straightest way (no bend) */
    static boolean plainCode;
    static int reads;
    /**
     * the fork found: {parcel, link, direction} of the road to it and {parcel, link} of the one to take, or null. One found by the roads' own
     * marks has the forks just before it too: the mark can begin some way after the fork that the stock's picture belongs to
     */
    static long[][] pairs;
    private static Exit chosen;
    /** the road the fork found is left by and the direction along it, or null: the turn after this one is looked up from there */
    static Road out;
    /**
     * 1.6.9 (approval 40): when no fork with a picture was found, the way on the phone's side at the one plain fork about its distance, a fork
     * of two ways only (within 80 degrees, 5 degrees apart at least): MapRead looks for the next turn from it (K7:
     * the keep left before was a plain fork, the next one was not looked for ahead and the phone's 71 stood 2.9 s). plainNode: that fork
     */
    /** 1.7.0 (approval 42): set by epp/MapRead around its lookup of the turn ahead's way onto a motorway (not the next turn's) */
    static boolean farEnter;
    static Road plainOut;
    /**
     * 1.2.1 (approval 372): several forks about the phone's distance: the way on its side at the one nearest to it, at most NEAR_M from it, the
     * next one CLEAR_M farther from it at least. For an exit's combined picture alone (epp/MapRead.both)
     */
    static Road nearOut;
    static final int NEAR_M = 25, CLEAR_M = 25;
    /**
     * 1.2.2 (approvals 376, 377, 378 and 380): at a keep, slight turn or straight on without a picture of its own, the plain fork nearest to the phone's distance (SIDE_M at most):
     * {side streets, direction in 7.5 degrees} as the engine's maths draws it, 0 when it is the fixed picture or none was found
     */
    static int sideRoads, sideDir;
    static final int SIDE_M = 45;
    /** 1.7.0 (approval 49): what walk() saw of plain forks beside the coded underpass or overpass fork it took, "" none */
    static String plainNote = "";
    static int plainNear;
    /**
     * 0.0.2 (approval 165): how far before and beyond the phone's distance a fork with an underpass or overpass code may lie on the map to be
     * the phone's: until 0.0.1 100 m either way. Of 59 such forks on the K7's drives all lie from 74 m before to 51 m beyond (the phone's
     * distance is a little behind), so a coded fork some 70 m beyond a plain one that the phone means is no longer taken for it
     */
    static final int CODED_BEFORE = 90, CODED_BEYOND = 60;
    /** the forks about the phone's distance when there is more than one, or one with a code that was left out by that: numbers only, "" none */
    static String forksNote = "";
    static int forksNear;
    static int plainOutDir;
    static String plainNode;
    static int outDir;
    /**
     * 1.5.9.11: the road that leads INTO the phone's point, by the last walk: the stock takes the distance of its near picture from that
     * road's kind (CRGILSList::MakeRGTarget: the route item the guidance belongs to), not from the road the car is on. intoHow: 2 the
     * road to the fork that was found, 1 the road that ends nearest to the phone's distance along the straightest way (or holds it), 0 none.
     */
    static long intoParcel, intoLink;
    static int intoHow;
    /** 1.6.3 test: the way the last walk took to the road into the phone's point, that road first (intoChain) */
    private static Way intoNear;

    /** {parcel, link, direction, metres from the car to its end} of each road of that way, the road into the point first; null for none */
    static long[][] intoChain() {
        int n = 0;
        for (Way w = intoNear; w != null && n < 64; w = w.from) n++;
        if (n == 0) return null;
        long[][] c = new long[n][];
        int i = 0;
        for (Way w = intoNear; w != null && i < n; w = w.from) c[i++] = new long[] {w.r.parcel, w.r.link, w.dir, Math.round(w.at)};
        return c;
    }

    /** the stock's guidance code at the end of the road for going on to the road given: {code, clock, raw}, or null */
    static int[] codeTo(long parcel, long link, int dir, long toLink, Reader in, long now) {
        Road r = road(in, parcel, link, dir, now);
        if (r == null) return null;
        for (Record c : r.codes)
            if (c.first == toLink) return new int[] {c.code, c.clock, c.raw};
        return null;
    }

    /** how many roads the map lists at the end of the road (MapLib.road), -1 when not known */
    static int roadsAt(long parcel, long link, int dir, Reader in, long now) {
        Road r = road(in, parcel, link, dir, now);
        return r == null ? -1 : r.outs.length;
    }

    private static final double SCALE = 360000.0, R = 6371000.0;
    private static final int READS = 70, KEEP = 400;
    /**
     * 1.6.9 (approval 36): beyond FAR_CODE (up to FAR_CODE_MAX) only the way into an underpass or overpass (91, 90, 88, 87) by the stock's
     * own code, and only when the walk meets one such coded fork about the phone's distance. The roads beside them (85, 84, 82, 81) not:
     * no stock record shows one. The forks by the roads' marks only (approval 28) stay within FAR_CODE. 1.7.1 (approval 56): FAR_CODE_MAX
     * 5000 m (until 1.7.0 3000 m), the same conditions
     */
    static final int FAR_CODE = 1200, FAR_CODE_MAX = 5000;
    /** the far pictures of a motorway exit; its slip road may begin well before or after the phone's point */
    static final int EXIT_LEFT = 165, EXIT_RIGHT = 164;
    private static final int EXIT_OFF = 150;
    private static final long TTL = 60000L, BUDGET_MS = 1200L;

    private GuideFork() {}

    interface Reader {
        long[] read(long parcel, long link, int direction);
    }

    private static final class Old {
        long at;
        Road road;
    }

    private static final LinkedHashMap<String, Old> CACHE = new LinkedHashMap<String, Old>();

    /** which turns may be one: straight on, keep, slight turns, change of motorway to a side */
    static boolean asks(int type, int junction) {
        return junction == 0 && (grade(type) || type == 8 || type == 22 || type == 23 || type == 51);
    }

    /** those that can be an underpass or overpass; the other ones only a motorway exit */
    static boolean grade(int type) {
        return type == 3 || type == 13 || type == 14 || type == 49 || type == 50 || type == 52 || type == 53;
    }

    /** the side the phone says: -1 left, 1 right, 0 straight on, 2 an exit without a side */
    static int side(int type, int exit) {
        switch (type) {
            case 1: case 13: case 22: case 49: case 52: return -1;
            case 2: case 14: case 23: case 50: case 53: return 1;
            case 8: case 51: return exit == NO_EXIT || exit == 0 ? 2 : exit < 0 ? -1 : 1;
            default: return 0;
        }
    }

    static final class Record {
        int code, clock, raw;
        /** a motorway exit to the left (-1) or right (1), else 0 */
        int exit;
        /** the way onto a motorway or urban expressway: the stock's far picture of it (160 straight on, 161 to the right, 162 to the left), else 0 */
        int enter;
        long first, second;
    }

    static final class Road {
        long parcel, link, product;
        double length;
        long[][] p;
        long[][] outs;
        ArrayList<Record> codes = new ArrayList<Record>();
        int over, under;
    }

    static Road decode(long parcel, long link, long[] a) {
        if (a == null || a.length < 11 || a[0] != 1 || a[1] != 0 || a[4] < 2 || a[8] < 0 || a[9] < 0
                || a.length != 11 + a[4] + 2 * a[8] + 6 * a[9] || a[2] <= 0) return null;
        Road r = new Road();
        r.parcel = parcel;
        r.link = link;
        r.length = a[2];
        r.over = (int) a[5];
        r.under = (int) a[6];
        r.product = a[10];
        int n = 11;
        r.p = new long[(int) a[4]][];
        for (int i = 0; i < r.p.length; i++, n++) {
            r.p[i] = new long[] {(int) (a[n] >> 32), (int) a[n]};
            if (Math.abs(r.p[i][0]) > 180 * SCALE || Math.abs(r.p[i][1]) > 90 * SCALE) return null;
        }
        r.outs = new long[(int) a[8]][];
        for (int i = 0; i < r.outs.length; i++, n += 2) r.outs[i] = new long[] {a[n], a[n + 1]};
        for (int i = 0; i < a[9]; i++, n += 6) {
            Record c = code(a[n], a[n + 1], a[10]);
            c.first = a[n + 2];
            c.second = a[n + 4];
            r.codes.add(c);
        }
        return r;
    }

    /** code: 1 into an underpass, 2 onto an overpass, 3 beside an underpass, 4 beside an overpass, else 0; clock: the engine's direction */
    static Record code(long a, long b, long product) {
        Record c = new Record();
        c.raw = (int) (b >> 16 & 0xffff);
        int done = (int) (a >>> 56), f, k;
        if (done != 0xff) {
            f = done;
            k = (int) (a >> 40 & 0xff);
        } else {
            // the kinds (low bits) that the engine passes over or gives a meaning of their own
            int kind = c.raw & 31;
            if (c.raw == 0 || c.raw >= 0xfffd || product == 1 || kind >= 3 && kind <= 8 || kind == 14) return c;
            f = (c.raw >> 5 & 31) - 3;
            k = c.raw >> 10 & 31;
            k = k == 19 ? 8 : k == 20 ? 6 : k == 21 ? 10 : k == 22 ? 12 : k > 22 ? 0xff : k;
        }
        c.clock = k;
        c.code = f >= 1 && f <= 4 ? f : 0;
        // kind 2 of a motorway or urban expressway (2, 3): icons 27 and 28, the cluster's IsLeftExpressExit and IsRightExpressExit
        int road = c.raw >> 5 & 31;
        if (done == 0xff && (c.raw & 31) == 2 && (road == 2 || road == 3)) c.exit = way(k);
        // kind 1 of the same roads: icons 23 to 25 (GetTurnIconIdByCode: b0 1, b2 0x11 or 0x21, by RGUGetDirByRgCode), the cluster's 160 to 162
        // (checked against the engine's two functions run in an emulator, all kinds, roads and directions: the same 64 codes, the same icons)
        if (done == 0xff && (c.raw & 31) == 1 && (road == 2 || road == 3)) c.enter = way(k) < 0 ? 162 : way(k) > 0 ? 161 : 160;
        return c;
    }

    /** RGUGetDirByRgCode */
    private static int way(int clock) {
        switch (clock) {
            case 1: case 4: case 6: case 7: case 8: case 9: case 14: case 15: case 17: return -1;
            case 3: case 5: case 10: case 11: case 12: case 13: case 16: return 1;
            default: return 0;
        }
    }

    /** the far picture as GetTurnIconIdByCode and the cluster's table give it */
    static int picture(int code, int clock) {
        boolean right = clock == 3 || clock == 5 || clock >= 10 && clock <= 13 || clock >= 24 && clock <= 27 || clock == 32 || clock == 33;
        boolean left = clock == 1 || clock == 4 || clock >= 6 && clock <= 9 || clock >= 20 && clock <= 23 || clock == 34 || clock == 35;
        switch (code) {
            case 1: return right ? 90 : 91;
            case 2: return right ? 87 : 88;
            case 3: return left ? 85 : 84;
            case 4: return left ? 82 : 81;
            default: return 0;
        }
    }

    /** near display and direction in degrees of a far picture */
    static float[] frame(int far, float meters) {
        if (far == EXIT_LEFT || far == EXIT_RIGHT) return new float[] {far == EXIT_LEFT ? 18 : 17, 0, far == EXIT_LEFT ? 270 : 90, meters, 0, 0, 0, 0, 0};
        int near = far == 91 || far == 84 ? 46 : far == 90 || far == 85 ? 45 : far == 88 || far == 81 ? 44 : 43;
        boolean left = far == 91 || far == 85 || far == 88 || far == 82;
        return new float[] {near, 0, left ? 270 : 90, meters, 0, 0, 0, 0, 0};
    }

    private static Road road(Reader in, long parcel, long link, int dir, long now) {
        String k = parcel + ":" + link + ":" + dir;
        Old o = CACHE.get(k);
        if (o != null && now >= o.at && now - o.at <= TTL) return o.road;
        if (reads >= READS) return null;
        reads++;
        Road r = decode(parcel, link, in.read(parcel, link, dir));
        if (r == null) return null;
        CACHE.remove(k);
        while (CACHE.size() >= KEEP) CACHE.remove(CACHE.keySet().iterator().next());
        o = new Old();
        o.at = now;
        o.road = r;
        CACHE.put(k, o);
        return r;
    }

    private static double x(long a, long b, double lat) {
        return (b - a) / SCALE * Math.PI / 180 * R * Math.cos(Math.toRadians(lat));
    }

    private static double y(long a, long b) {
        return (b - a) / SCALE * Math.PI / 180 * R;
    }

    static double remaining(Road r, int dir, double lon, double lat) {
        double total = 0, best = 1e9, along = 0;
        for (int i = 1; i < r.p.length; i++) {
            double vx = x(r.p[i - 1][0], r.p[i][0], lat), vy = y(r.p[i - 1][1], r.p[i][1]), l = Math.hypot(vx, vy);
            if (l == 0) continue;
            double wx = (lon * SCALE - r.p[i - 1][0]) / SCALE * Math.PI / 180 * R * Math.cos(Math.toRadians(lat));
            double wy = (lat * SCALE - r.p[i - 1][1]) / SCALE * Math.PI / 180 * R;
            double f = Math.max(0, Math.min(1, (wx * vx + wy * vy) / (l * l))), off = Math.hypot(wx - f * vx, wy - f * vy);
            if (off < best) {
                best = off;
                along = total + f * l;
            }
            total += l;
        }
        if (best > 40 || total < 1) return -1;
        return r.length * (dir == 1 ? 1 - along / total : along / total);
    }

    /** the bearing of a road over its first (or last) metres */
    private static double bearing(Road r, boolean fromStart, double meters, boolean away) {
        int n = r.p.length, s = fromStart ? 0 : n - 1, step = fromStart ? 1 : -1;
        double lat = r.p[s][1] / SCALE, left = meters, px = 0, py = 0;
        for (int i = s; i + step >= 0 && i + step < n && left > 0; i += step) {
            double vx = x(r.p[i][0], r.p[i + step][0], lat), vy = y(r.p[i][1], r.p[i + step][1]), l = Math.hypot(vx, vy);
            if (l == 0) continue;
            double f = Math.min(1, left / l);
            px += vx * f;
            py += vy * f;
            left -= l;
        }
        if (px == 0 && py == 0) return Double.NaN;
        return Math.toDegrees(away ? Math.atan2(px, py) : Math.atan2(-px, -py));
    }

    static double turn(double a) {
        a %= 360;
        return a > 180 ? a - 360 : a <= -180 ? a + 360 : a;
    }

    /** a road by its numbers, for MapRead (approval 341) */
    static Road roadOf(Reader in, long parcel, long link, int dir, long now) {
        reads = 0;
        return road(in, parcel, link, dir, now);
    }

    /** the point a road is left at when read this way */
    static long[] endOf(Road r, int dir) {
        return r.p[dir == 1 ? r.p.length - 1 : 0];
    }

    /** which end of a road meets a point: 1 its first point, 0 its last, -1 neither */
    private static int end(Road r, long[] at) {
        double lat = at[1] / SCALE;
        long[] a = r.p[0], b = r.p[r.p.length - 1];
        double s = Math.hypot(x(at[0], a[0], lat), y(at[1], a[1])), e = Math.hypot(x(at[0], b[0], lat), y(at[1], b[1]));
        return Math.min(s, e) > 3 ? -1 : s <= e ? 1 : 0;
    }

    private static final class Way {
        Road r;
        int dir, bends;
        double at;
        Way from;
    }

    private static long[] pair(Way w, Road to) {
        return new long[] {w.r.parcel, w.r.link, w.dir, to.parcel, to.link};
    }

    /** the way to the mark and those before it, the nearest first: each road with the one that follows it */
    private static final int BEFORE_M = 150, BEFORE = 4;

    private static long[][] before(Way w, Road to) {
        ArrayList<long[]> a = new ArrayList<long[]>();
        double at = w.at;
        for (Way n = w; n != null && a.size() < BEFORE && at - n.at <= BEFORE_M; n = n.from) {
            a.add(pair(n, to));
            to = n.r;
        }
        return a.toArray(new long[0][]);
    }

    private static final class Exit {
        /** approval 408: may not be entered from here */
        boolean shut;
        double angle;
        Road r;
        int dir, pic;
        Record c;
        boolean mixed;
    }

    /**
     * {near display, 0, direction, ...} or null. meters: the phone's distance; left / right from its type, else straight on.
     * A fork off the straightest way only counts when the straightest has none.
     */
    /** which place was used: the engine's, the one worked out from the position broadcast, and how far apart they were (m) */
    static int byEngine, byGps, apartMost;
    private static final int APART = 60;

    /**
     * Metres to the end of the road the car is on. along and length are the engine's own (CVehiclePosition::GetLinkPos counts the way
     * the car goes: a drive of Open-HMG's, 298 of 303 roads); gps is remaining(), -1 when the car is off the road by it.
     * The engine's counts unless it does not add up: another length than the road's, or more than APART from a gps that does.
     */
    static double place(double along, double length, double road, double gps) {
        boolean ok = length > 0 && along >= 0 && along <= length && Math.abs(length - road) <= Math.max(5, road * 0.05);
        double e = ok ? length - along : -1;
        if (e >= 0 && gps >= 0) {
            int d = (int) Math.round(Math.abs(e - gps));
            if (d > apartMost) apartMost = d;
            // too far apart, or the engine would fit better counting from the other end: not what it is taken for
            if (d > APART || Math.abs(along - gps) + 15 < d) e = -1;
        }
        if (e >= 0) {
            byEngine++;
            return e;
        }
        if (gps >= 0) byGps++;
        return gps;
    }

    static float[] look(long parcel, long link, int dir, double along, double length, double lon, double lat, int type, int exit,
            float meters, long now, Reader in) {
        return look(parcel, link, dir, along, length, lon, lat, type, exit, meters, now, in, 0);
    }

    /**
     * The way onto a motorway at a plain turn: the stock's far picture of it (160 to 162) or 0. side: -1 a turn to the left, 1 to the right.
     * The same walk; the fork is the one at the phone's distance where just one way on that side has such a code.
     */
    static int enter(long parcel, long link, int dir, double along, double length, double lon, double lat, int side, float meters, long now, Reader in) {
        return look(parcel, link, dir, along, length, lon, lat, side < 0 ? 1 : 2, NO_EXIT, meters, now, in, side < 0 ? -1 : 1) == null ? 0 : entered;
    }

    /** as look(), but from the beginning of a road the car is not on yet (the way a turn takes): meters from there */
    static float[] from(Road start, int dir, int type, int exit, float meters, long now, Reader in) {
        return walk(start, dir, start.length, type, exit, meters, now, in, 0, false);
    }

    /** as enter(), from the beginning of such a road */
    static int enterFrom(Road start, int dir, int side, float meters, long now, Reader in) {
        return walk(start, dir, start.length, side < 0 ? 1 : 2, NO_EXIT, meters, now, in, side < 0 ? -1 : 1, false) == null ? 0 : entered;
    }

    /**
     * Only the road into the phone's point (intoParcel, intoLink, intoHow), for turns that the map is asked nothing else about: the
     * straightest way on from the car, no fork looked for. False when the car's place on its road is not known.
     */
    static boolean into(long parcel, long link, int dir, double along, double length, double lon, double lat, float meters, long now, Reader in) {
        node = null;
        nodeAt = -1;
        pairs = null;
        out = null;
        reads = 0;
        why = "";
        intoHow = 0;
        intoNear = null;
        Road first = road(in, parcel, link, dir, now);
        if (first == null) return false;
        double left = place(along, length, first.length, remaining(first, dir, lon, lat));
        if (left < 0) return false;
        walk(first, dir, left, 0, NO_EXIT, meters, now, in, 0, true);
        return true;
    }

    /** a road and (atDir) the direction that leaves the point x, y it begins or ends at; null when it does not meet the point */
    static int atDir;

    static Road at(Reader in, long parcel, long link, long x, long y, long now) {
        reads = 0;
        long[] p = {x, y};
        for (int t = 1; t >= 0; t--) {
            Road r = road(in, parcel, link, t, now);
            if (r == null) return null;
            int e = end(r, p);
            if (e < 0) return null;
            if (e == t) {
                atDir = t;
                return r;
            }
        }
        return null;
    }

    /** the far picture enter() found */
    private static int entered;

    private static float[] look(long parcel, long link, int dir, double along, double length, double lon, double lat, int type, int exit,
            float meters, long now, Reader in, int entry) {
        node = null;
        nodeAt = -1;
        pairs = null;
        out = null;
        reads = 0;
        why = "";
        intoHow = 0;
        intoNear = null;
        Road first = road(in, parcel, link, dir, now);
        if (first == null) return no("no road");
        double left = place(along, length, first.length, remaining(first, dir, lon, lat));
        if (left < 0) return no("off the road");
        return walk(first, dir, left, type, exit, meters, now, in, entry, false);
    }

    /** 1.8.2 (approval 123): the fork that was found, put down for epp/MapRead: the road into it, its node, and the way the turn takes */
    private static void take(Way w, String key, long[][] p, Exit e) {
        intoParcel = w.r.parcel;
        intoLink = w.r.link;
        intoHow = 2;
        node = key;
        nodeAt = w.at;
        pairs = p;
        out = e.r;
        outDir = e.dir;
    }

    /**
     * entry: 0 an underpass, overpass or motorway exit by the phone's turn; -1 or 1 the way onto a motorway at a turn to that side.
     * only: just the straightest way, for the road into the phone's point (into()).
     */
    private static float[] walk(Road first, int dir, double left, int type, int exit, float meters, long now, Reader in, int entry, boolean only) {
        node = null;
        plainCode = false;
        nodeAt = -1;
        pairs = null;
        out = null;
        entered = 0;
        plainOut = nearOut = null;
        sideRoads = sideDir = 0;
        double sideBest = 1e9;
        double nearBest = 1e9, nearSecond = 1e9;
        Exit nearPick = null;
        plainNode = null;
        plainNote = "";
        double plainBest = 1e9;
        int plainCount = 0;
        Exit plainPick = null;
        String plainAt = null;
        reads = 0;
        why = "";
        intoHow = 0;
        intoNear = null;
        // the straightest way: the road whose end is nearest to the phone's distance, and the one that holds that distance
        Way endWay = null, holdWay = null;
        double endOff = 1e9;
        long until = System.nanoTime() / 1000000L + BUDGET_MS;
        double tolerance = Math.max(45, Math.min(100, meters * 0.15));
        ArrayList<Way> open = new ArrayList<Way>();
        HashMap<String, Boolean> seen = new HashMap<String, Boolean>();
        Way w = new Way();
        w.r = first;
        w.dir = dir;
        w.at = left;
        open.add(w);
        int side = entry != 0 ? entry : side(type, exit);
        boolean grade = entry == 0 && grade(type);
        double reach = entry != 0 ? tolerance : Math.max(tolerance, EXIT_OFF);
        double best = 1e9, second = 1e9;
        int pic = 0, bends = 99, marked = 0;
        double bestMark = 1e9, secondMark = 1e9;
        String foundMark = null;
        long[][] foundPair = null, markPairs = null;
        Exit foundExit = null, markExit = null;
        double close = Math.max(15, Math.min(40, meters * 0.1));
        String how = "", plain = "", found = null;
        Way foundWay = null, markWay = null;
        // 1.6.8 (approval 28): the forks with an underpass or overpass mark about the turn's place by the phone's last step (early())
        boolean soon = earlyChain != 0 && grade && exit == NO_EXIT && meters > NEAR && meters <= FAR_CODE_MAX;
        // 1.7.0 (approval 42): a way onto a motorway beyond NEAR (epp/KorTbt asks so far only when the turn after it is a motorway's):
        // only by the phone's last step as soon() does it, the one fork with such a code within EARLY_M, the same in two steps in a row
        boolean farIn = farEnter && entry != 0 && meters > NEAR && meters <= FAR_CODE_MAX;
        int coded = 0;
        // 1.7.0 (approval 49): the plain forks within the tolerance, for the log when a coded underpass or overpass fork is taken
        plainNear = 0;
        StringBuilder plainOff = new StringBuilder(), forks = new StringBuilder();
        forksNote = "";
        forksNear = 0;
        boolean leftOut = false;
        // 1.3.1 beta (approval 392): the one coded fork CODED_BEFORE to CODED_BEYOND about the phone's point, when it lies outside the tolerance and no other fork is there
        int wideForks = 0, widePic = 0;
        double wideOff = 0;
        Way wideWay = null;
        Exit wideExit = null;
        String wideHow = "";
        earlyNext = 1e9;
        ArrayList<Soon> soonList = new ArrayList<Soon>();
        earlyNote = "";
        while (!open.isEmpty() && System.nanoTime() / 1000000L < until) {
            int b = 0;
            for (int i = 1; i < open.size(); i++)
                if (open.get(i).bends < open.get(b).bends || open.get(i).bends == open.get(b).bends && open.get(i).at < open.get(b).at) b = i;
            w = open.remove(b);
            if (w.bends == 0) {
                if (Math.abs(w.at - meters) < endOff) {
                    endOff = Math.abs(w.at - meters);
                    endWay = w;
                }
                if (holdWay == null && w.at >= meters) holdWay = w;
            } else if (only)
                continue;
            if (pic != 0 && w.bends > bends || w.bends > 2 || w.at > meters + (side == 0 ? tolerance : reach)) continue;
            if (seen.put(w.r.parcel + ":" + w.r.link + ":" + w.dir, Boolean.TRUE) != null) continue;
            long[] at = w.r.p[w.dir == 1 ? w.r.p.length - 1 : 0];
            double in_ = bearing(w.r, w.dir != 1, 30, false);
            if (Double.isNaN(in_)) continue;
            ArrayList<Exit> exits = new ArrayList<Exit>();
            for (long[] o : w.r.outs) {
                if (o[1] == w.r.link && o[0] == w.r.parcel) continue;
                Road r = null;
                int d = -1;
                for (int t = 1; t >= 0 && d < 0; t--) {
                    r = road(in, o[0], o[1], t, now);
                    if (r == null) break;
                    int e = end(r, at);
                    if (e < 0) break;
                    if (e == t) d = e;
                }
                if (d < 0) continue;
                Exit e = new Exit();
                e.r = r;
                e.dir = d;
                double g = bearing(r, d == 1, 50, true);
                if (Double.isNaN(g)) continue;
                e.angle = turn(g - in_);
                for (Record c : w.r.codes) {
                    if (c.first != r.link) continue;
                    int p = picture(c.code, c.clock);
                    if (e.c != null && p != e.pic) e.mixed = true;
                    if (e.c == null || p != 0) {
                        e.c = c;
                        e.pic = p;
                    }
                }
                exits.add(e);
            }
            ArrayList<Exit> all = exits;
            exits = open(w, all);
            double off = Math.abs(w.at - meters);
            if (off <= (side == 0 ? tolerance : reach) && exits.size() > 1) {
                StringBuilder s = new StringBuilder();
                s.append("at ").append(Math.round(w.at)).append(" bends ").append(w.bends);
                for (Exit e : all)
                    s.append(' ').append(Math.round(e.angle)).append(e.shut ? "x:" : ":").append(e.c == null ? "-" : e.c.code + "/" + e.c.clock + "/" + Integer.toHexString(e.c.raw))
                            .append(e.mixed ? "*" : "").append(e.r.under != 0 ? "u" : "").append(e.r.over != 0 ? "o" : "");
                if (type == 13 || type == 14 || type == 52 || type == 53) s.append(segments(w.r, w.dir, exits, type == 13 || type == 52));
                int p = entry != 0 ? (farIn ? 0 : way(exits, entry)) : grade && off <= tolerance ? choose(exits, side) : 0;
                if (grade && w.bends == 0 && meters <= NEAR && w.at - meters <= CODED_BEYOND && meters - w.at <= CODED_BEFORE) {
                    // a fork a keep could mean: two ways ahead, as choose() counts them; a cross street is none
                    int ahead = 0;
                    for (Exit x : exits) if (Math.abs(x.angle) <= 80) ahead++;
                    if (ahead > 1) wideForks++;
                    int q = off > tolerance ? choose(exits, side) : 0;
                    if (q != 0) {
                        widePic = q;
                        wideOff = off;
                        wideWay = w;
                        wideExit = chosen;
                        wideHow = s.toString();
                    }
                }
                // 0.0.2 (approval 165): one outside its own range still counts as a second one (far, below), but is not taken
                boolean aside = entry == 0 && p != 0 && (w.at - meters > CODED_BEYOND || meters - w.at > CODED_BEFORE);
                if (grade && off <= tolerance) {
                    forksNear++;
                    if (forks.length() < 120) forks.append(' ').append(Math.round(w.at - meters)).append(p == 0 ? "" : aside ? "x" : "c");
                    leftOut |= aside;
                }
                if (aside) {
                    coded++;
                    p = 0;
                }
                if (p == 0 && side != 0 && entry == 0) p = leave(exits, side);
                if (p != 0) coded++;
                // 1.6.9 (approval 40): a plain fork on the straight way; one of more than two ways makes the phone's side unclear
                if (p == 0 && !aside && entry == 0 && grade && w.bends == 0 && off <= SIDE_M && (type == 3 || off < sideBest)) {
                    int[] k = plainShape(type, w.r, w.dir, all);
                    // straight on goes through every junction there: two that look different (a wide road's two halves), no one picture
                    if (type == 3 && k != null && sideBest < 1e9 && k[0] != sideRoads) {
                        sideRoads = 0;
                        sideBest = -1;
                    } else if (k != null && sideBest >= 0) {
                        sideBest = off;
                        sideRoads = k[0];
                        sideDir = k[1];
                    }
                }
                if (p == 0 && !aside && entry == 0 && (side == -1 || side == 1) && w.bends == 0) {
                    int ways = 0;
                    for (Exit x : exits) if (Math.abs(x.angle) <= 80) ways++;
                    Exit e = ways == 2 ? sidePick(exits, side) : null;
                    if (off < nearBest) {
                        nearSecond = nearBest;
                        nearBest = off;
                        nearPick = e;
                    } else nearSecond = Math.min(nearSecond, off);
                    if (ways != 2) plainCount += 2;
                    if (e != null) {
                        plainCount++;
                        if (off < plainBest) {
                            plainBest = off;
                            plainPick = e;
                            plainAt = w.r.parcel + ":" + at[0] + ":" + at[1];
                        }
                    }
                }
                if (p == 0 && !aside && grade && off <= tolerance) {
                    plainNear++;
                    if (plainOff.length() < 80) plainOff.append(' ').append(Math.round(off));
                }
                if (p == 0) {
                    if (plain.length() < 160) plain += (plain.length() > 0 ? "; " : "") + s;
                } else if (pic == 0 || off < best) {
                    // a way onto a motorway: any other such fork near by makes it uncertain, also one with the same picture
                    if (pic != 0 && (p != pic || entry != 0)) second = best;
                    best = off;
                    pic = p;
                    bends = w.bends;
                    how = s.toString();
                    found = w.r.parcel + ":" + at[0] + ":" + at[1] + (p == EXIT_LEFT || p == EXIT_RIGHT ? ":160" : ":60");
                    foundPair = new long[][] {pair(w, chosen.r)};
                    foundExit = chosen;
                    foundWay = w;
                } else if (p != pic || entry != 0)
                    second = Math.min(second, off);
            }
            // 1.3.1 beta (approval 393): a keep means a fork: two ways ahead at least. A bridge or underpass that begins at a cross street or where a road joins is none
            // (not for straight on, which the phone also says where only one way goes ahead)
            boolean parts = side == 0 || ahead(exits) > 1;
            if (grade && pic == 0 && meters <= NEAR && off <= close && w.bends == 0 && parts) {
                int m = marks(exits, w.r, side, exit != NO_EXIT ? exit : side * (type == 52 || type == 53 ? 45 : 30), exit != NO_EXIT, type == 13);
                if (m != 0 && off < bestMark) {
                    if (marked != 0 && marked != m) secondMark = bestMark;
                    bestMark = off;
                    marked = m;
                    foundMark = w.r.parcel + ":" + at[0] + ":" + at[1] + ":60";
                    markPairs = before(w, chosen.r);
                    markExit = chosen;
                    markWay = w;
                } else if (m != 0 && m != marked)
                    secondMark = Math.min(secondMark, off);
            }
            // 1.8.2 (approval 123): the way onto a motorway (farIn) and the marked fork (soon, never both) are gathered alike
            if ((farIn && earlyChain != 0 || soon) && w.bends == 0 && exits.size() > 1) {
                String key = w.r.parcel + ":" + at[0] + ":" + at[1] + ":60";
                if (soon && side != 0 && earlyM >= 0 && ahead(exits) > 1) earlyNext = Math.min(earlyNext, Math.abs(w.at - earlyM));
                if ((farIn || parts) && (earlyM >= 0 && Math.abs(w.at - earlyM) <= EARLY_M || key.equals(eSure))) {
                    Soon c = new Soon();
                    c.key = key;
                    c.pic = farIn ? way(exits, entry) : marks(exits, w.r, side, side * (type == 52 || type == 53 ? 45 : 30), false, type == 13);
                    c.w = w;
                    c.exit = chosen; // set by way() and marks()
                    if (c.pic != 0) soonList.add(c);
                }
            }
            Exit straight = null;
            for (Exit e : exits)
                if (straight == null || Math.abs(e.angle) < Math.abs(straight.angle)) straight = e;
            for (Exit e : exits) {
                if (Math.abs(e.angle) > 60) continue;
                Way n = new Way();
                n.r = e.r;
                n.dir = e.dir;
                n.at = w.at + e.r.length;
                n.bends = w.bends + (e == straight ? 0 : 1);
                n.from = w;
                open.add(n);
            }
        }
        if (forksNear > 1 || leftOut) forksNote = "forks " + forksNear + " at" + forks + " m " + Math.round(meters);
        // the road into the point: its end within the tolerance of the phone's distance, else the road that distance lies on
        Way near = endWay != null && endOff <= tolerance ? endWay : holdWay;
        intoNear = near;
        if (near != null) {
            intoParcel = near.r.parcel;
            intoLink = near.r.link;
            intoHow = 1;
        }
        if (pic == 0 && marked == 0 && widePic != 0 && wideForks == 1) {
            pic = widePic;
            best = wideOff;
            how = "wide " + wideHow;
            foundWay = wideWay;
            foundExit = wideExit;
            long[] at = wideWay.r.p[wideWay.dir == 1 ? wideWay.r.p.length - 1 : 0];
            found = wideWay.r.parcel + ":" + at[0] + ":" + at[1] + ":60";
            foundPair = new long[][] {pair(wideWay, wideExit.r)};
        }
        if (pic == 0 && marked != 0 && secondMark - bestMark >= 8) {
            take(markWay, foundMark, markPairs, markExit);
            why = "road marks " + marked + " reads " + reads;
            return frame(marked, meters);
        }
        if (soon && pic == 0) {
            Soon c = soon(soonList);
            if (c != null) {
                take(c.w, c.key, before(c.w, c.exit.r), c.exit);
                why = "road marks " + c.pic + " early at " + Math.round(c.w.at) + " reads " + reads;
                return frame(c.pic, meters);
            }
        }
        if (farIn) {
            Soon c = soon(soonList);
            if (c == null) return no("far way in, " + (earlyChain == 0 ? "no step" : earlyNote));
            take(c.w, c.key, before(c.w, c.exit.r), c.exit);
            why = "way in " + c.pic + " early at " + Math.round(c.w.at) + " reads " + reads;
            entered = c.pic;
            return new float[] {c.pic, 0, 0, meters, 0, 0, 0, 0, 0};
        }
        if (pic == 0) {
            if (plainCount == 1 && plainPick != null) {
                plainOut = plainPick.r;
                plainOutDir = plainPick.dir;
                plainNode = plainAt;
            }
            if (nearPick != null && nearBest <= NEAR_M && nearSecond - nearBest >= CLEAR_M) nearOut = nearPick.r;
            return no((plain.length() > 0 ? "fork without a code: " + plain : "no fork") + (plainOut != null ? " / plain out" : ""));
        }
        if (meters > FAR_CODE) {
            // 1.7.0 (approval 41): also a motorway exit (164, 165) at the phone's keep or fork (13, 14, 52, 53): the stock showed 164 from
            // 1.4 km where the phone said keep right (K7)
            boolean exitFar = (pic == EXIT_LEFT || pic == EXIT_RIGHT) && (type == 13 || type == 14 || type == 52 || type == 53);
            // 1.1.2 (approval 336): the ways beside an overpass or underpass too, not only the ways onto one
            if (!(pic >= 81 && pic <= 91) && !exitFar) return no("far, not a way in: " + pic + " " + how);
            if (coded > 1) return no("far, " + coded + " forks: " + how);
        }
        if (second - best < 20) return no("two forks: " + how);
        take(foundWay, found, foundPair, foundExit);
        why = "picture " + pic + " " + how + " reads " + reads;
        plainCode = foundWay.bends == 0;
        // 1.7.0 (approval 49): the plain forks about the phone's point beside the coded one taken (their distance off it, the coded
        // one's own), numbers only: whether a plain fork nearer the phone's point should hold the picture back is judged on these later
        plainNote = entry == 0 && grade && pic >= 81 && pic <= 91 ? "plain forks " + plainNear + (plainNear > 0 ? " off" + plainOff : "")
                + " coded off " + Math.round(best) + " m " + Math.round(meters) : "";
        if (entry != 0) {
            entered = pic;
            return new float[] {pic, 0, 0, meters, 0, 0, 0, 0, 0};
        }
        return frame(pic, meters);
    }

    /**
     * Farther than this a road's own underpass or overpass mark does not count, but by early() (1.6.8). Until 1.6.7 always: at one fork
     * (K7) the phone's keep left stood as 71 for some 55 s from 1.5 km to 650 m, where the map had read the underpass at 1.2 km.
     */
    static final int NEAR = 650;

    /**
     * 1.6.8 (approval 28, method 1 B): beyond NEAR, for a keep or slight turn without an exit
     * angle (grade()), the far picture of an underpass or overpass fork (marks(): 91, 90, 85, 84, 88, 87, 82, 81) from the roads' own marks
     * when the phone's distance is known closely enough. epp/MapRead.early gives each lookup the chain (one turn, also under a new number),
     * the number of the phone's last 100 m step and the turn's place by it in the map's metres (earlyM, -1 none: no estimate, or the lookup
     * came more than 3 s after the step). Once a step: the forks straight on (no bend) within EARLY_M of that place with such a mark; just
     * one, or none counts. Two steps in a row with the same fork: it is taken (eSure) and stays for the chain, as long as the walk meets it
     * again with the same picture; MapJunctionDisplay holds it then as any other. Otherwise as until 1.6.7: from NEAR on. The near pictures
     * and the distances they start at are not touched.
     * Simulated on the K7's drives: the phone's side 8 m off at the median (90 %: 21 m); the map's own place of the car is the
     * larger error (10 of 53 forks more than 40 m off). Where a plain fork lies less than 70 m before the marked one and the route takes the
     * plain one, a wrong picture is still possible (estimated 2 to 15 % of such places; only one had a marked fork beyond 650 m, 4 of 146).
     */
    static final int EARLY_M = 40;
    private static int earlyChain, earlyStep, earlyM = -1;
    /** this chain, the last step judged and the fork it found ("" none), the fork taken and its picture */
    private static int eChain, eStep, eNodePic, eSurePic;
    private static String eNode, eSure;
    /** what the last early judgement saw, for the log: numbers only */
    static String earlyNote = "";

    private static final class Soon {
        String key;
        int pic;
        Way w;
        Exit exit;
    }

    static void early(int chain, int step, int m) {
        earlyChain = chain;
        earlyStep = step;
        earlyM = m;
    }

    /** 1.3.1 beta (approval 393): the nearest fork of any kind to the turn's place by the phone, metres off it */
    private static double earlyNext;

    private static int ahead(ArrayList<Exit> exits) {
        int n = 0;
        for (Exit e : exits) if (Math.abs(e.angle) <= 80) n++;
        return n;
    }

    private static Soon soon(ArrayList<Soon> list) {
        if (earlyChain != eChain) {
            eChain = earlyChain;
            eStep = eNodePic = eSurePic = 0;
            eNode = eSure = null;
        }
        if (eSure != null) {
            for (Soon c : list)
                if (c.key.equals(eSure) && c.pic == eSurePic) return c;
            return null;
        }
        if (earlyStep <= eStep) return null;
        Soon one = null;
        int n = 0;
        StringBuilder s = new StringBuilder();
        for (Soon c : list) {
            if (earlyM < 0 || Math.abs(c.w.at - earlyM) > EARLY_M) continue;
            n++;
            one = c;
            s.append(' ').append(Math.round(c.w.at)).append(':').append(c.pic);
        }
        // 1.3.1 beta (approval 393): another fork, without a mark, lies nearer to the turn's place by the phone
        if (n == 1 && Math.abs(one.w.at - earlyM) > earlyNext) n = 0;
        String got = n == 1 ? one.key : "";
        int gotPic = n == 1 ? one.pic : 0;
        boolean sure = n == 1 && got.equals(eNode) && gotPic == eNodePic && earlyStep == eStep + 1;
        earlyNote = "early step " + earlyStep + " at " + earlyM + " marked " + n + s + (sure ? " taken" : "");
        eStep = earlyStep;
        eNode = got;
        eNodePic = gotPic;
        if (!sure) return null;
        eSure = got;
        eSurePic = gotPic;
        return one;
    }
    /** a way this close to straight on is "almost straight on" for a keep left (marks) */
    static final int STRAIGHT = 12;
    /** the phone gave no exit angle */
    static final int NO_EXIT = 999;

    /**
     * Without codes: the far picture from the roads' underpass and overpass attributes, or 0. The rule is gradeFrame of
     * HMG_Phone_Projection_TBT's StockMapJunction (ch0iiih, 1.0.12, AGPL-3.0), here on the roads that are read anyway.
     */
    static int marks(ArrayList<Exit> exits, Road in, int side, double want, boolean exact, boolean keepLeft) {
        if (in.over != 0 || in.under != 0) return 0;
        if (exact && (side < 0 && want >= 0 || side > 0 && want <= 0 || side == 0 && Math.abs(want) > 22)) return 0;
        // 1.6.0001: Naver Map's keep left (13) without an exit angle, and exactly one way with an underpass or overpass mark almost straight
        // on (STRAIGHT): that way, into the underpass or onto the overpass (91, 88). K7: ways -15 (no mark), +1 (underpass), +17;
        // by the side alone this took -15 and showed "beside the underpass, left" (85/45), where the car went into it. The stock K7 on the
        // left: into it (91/46) 12 times of 12, 85 never. Keep right stays as it was (the stock: beside it, 84, 5 times of 5)
        if (keepLeft && !exact) {
            Exit only = null;
            int n = 0;
            for (Exit e : exits)
                if (e.r.over + e.r.under == 1 && Math.abs(e.angle) <= STRAIGHT) {
                    n++;
                    only = e;
                }
            if (n == 1) {
                chosen = only;
                return only.r.under == 1 ? 91 : 88;
            }
        }
        Exit pick = null, mark = null;
        double best = 999, second = 999;
        int marks = 0, choices = 0;
        for (Exit e : exits) {
            if (side < 0 && e.angle < -12 && e.angle >= -157.5 || side > 0 && e.angle > 12 && e.angle <= 157.5) choices++;
            double error = Math.abs(turn(e.angle - want));
            if (error < best) {
                second = best;
                best = error;
                pick = e;
            } else if (error < second) second = error;
            if (e.r.over + e.r.under == 1 && Math.abs(e.angle) <= 45) {
                marks++;
                mark = e;
            }
        }
        if (pick == null || best > (exact ? 30 : 60) || second - best < 15 || !exact && side != 0 && choices != 1) return 0;
        chosen = pick;
        if (pick.r.over + pick.r.under == 1) {
            if (Math.abs(pick.angle) > 45) return 0;
            return pick.r.under == 1 ? (pick.angle > 12 ? 90 : 91) : pick.angle > 12 ? 87 : 88;
        }
        if (pick.r.over != 0 || pick.r.under != 0 || marks != 1 || Math.abs(pick.angle) < 12 || Math.abs(pick.angle) > 60) return 0;
        return mark.r.under == 1 ? (pick.angle < 0 ? 85 : 84) : pick.angle < 0 ? 82 : 81;
    }

    /**
     * 1.6.5 (A6 record, approval 17): for the log only, nothing is decided by it. The angles as the engine measures them at a fork (its
     * MakeNormalSideStreet: each road out by its first shape segment, the road in by its last; ours above go 50 m and 30 m), and the side
     * streets and direction its CorrectMainAngle and SetSideStreetBit make of them for a keep left (direction code 42) or right (6), the
     * way out taken being the leftmost (rightmost) one within 60 degrees by the 50 m angles. Not as the engine: it leaves out roads of some
     * kinds (underpass, type 11) and gives no side streets at a junction with a complex road; this takes every road. " seg" with the
     * way taken marked "*", then " eng" side streets/direction; " seg ?" when a segment has no length, no way is within 60 degrees or
     * there are more than 14 roads (the engine keeps 16 places).
     */
    static String segments(Road in, int dir, ArrayList<Exit> exits, boolean left) {
        double back = bearing(in, dir != 1, 0.01, false);
        Exit main = null;
        for (Exit e : exits)
            if (Math.abs(e.angle) <= 60 && (main == null || (left ? e.angle < main.angle : e.angle > main.angle))) main = e;
        if (Double.isNaN(back) || main == null || exits.size() > 14) return " seg ?";
        int[] a = new int[exits.size() + 1];
        a[0] = 180;
        int n = 2;
        StringBuilder s = new StringBuilder(" seg");
        for (Exit e : exits) {
            double g = bearing(e.r, e.dir == 1, 0.01, true);
            if (Double.isNaN(g)) return " seg ?";
            int v = (int) Math.round(turn(g - back));
            s.append(' ').append(e == main ? "*" : "").append(v);
            a[e == main ? 1 : n++] = (v + 360) % 360;
        }
        int[] r = engine(a, left ? 42 : 6, 0);
        return s.append(" eng ").append(r[0]).append('/').append(r[1]).toString();
    }

    /** 1.2.2 (approvals 376 to 378): {side streets, direction in 7.5 degrees} of the engine for this fork, {0, 0} the fixed picture stands, null no such fork */
    static int[] plainShape(int type, Road in, int dir, ArrayList<Exit> exits) {
        if (type == 3) return straightOn(in, dir, exits);
        boolean left = side(type, NO_EXIT) < 0, keep = type != 49 && type != 50;
        if (keep && exits.size() != 2 || exits.size() > 14) return null;
        Exit main = null;
        int fit = 0;
        for (Exit e : exits) {
            if (e.shut) continue;
            if (keep) {
                if (main == null || (left ? e.angle < main.angle : e.angle > main.angle)) main = e;
            } else if (left ? e.angle <= -SLIGHT_MIN && e.angle >= -SLIGHT_MAX : e.angle >= SLIGHT_MIN && e.angle <= SLIGHT_MAX) {
                main = e;
                fit++;
            }
        }
        if (main == null || !keep && fit != 1) return null;
        double back = bearing(in, dir != 1, 0.01, false);
        if (Double.isNaN(back)) return null;
        int[] a = new int[exits.size() + 1];
        a[0] = 180;
        int n = 2, own = 0;
        for (Exit e : exits) {
            double g = bearing(e.r, e.dir == 1, 0.01, true);
            if (Double.isNaN(g)) return null;
            int v = (int) Math.round(turn(g - back));
            if (e == main) own = v;
            a[e == main ? 1 : n++] = (v + 360) % 360;
            if (keep && Math.abs(e.angle) > 60) return null;
        }
        if (keep) {
            // 1.2.2 (approval 384): a fork by its first 50 m (60 degrees at most); its first metres, which the engine draws, may turn more
            int o = turnOf(a[2]);
            if (Math.abs(own) > KEEP_MOST || Math.abs(o) > KEEP_MOST || (left ? o - own : own - o) < 5) return null;
        } else if (left ? own > -12 || own < -80 : own < 12 || own > 80) return null;
        int[] r = engine(a, keep ? left ? 42 : 6 : 1, 0);
        int d = r[1];
        if (Integer.bitCount(r[0]) < 2) return null;
        if (!keep) return left ? d > 24 && d < 48 ? new int[] {r[0], d} : null : d > 0 && d < 24 ? new int[] {r[0], d} : null;
        if (left ? d < 33 || d > 45 : d < 3 || d > 15) return null;
        return r[0] == (left ? 1 << 14 | 1 << 1 : 1 << 1 | 1) ? new int[] {0, 0} : new int[] {r[0], d};
    }

    /** 1.2.2 (approval 380): the same for straight on: the ways passed by at a junction whose way nearest to straight on is clear; {0, 0} none of them shows */
    private static int[] straightOn(Road in, int dir, ArrayList<Exit> exits) {
        if (exits.size() > 14) return null;
        Exit main = null;
        double least = 999, next = 999;
        for (Exit e : exits) {
            double v = Math.abs(e.angle);
            if (v < least) {
                next = least;
                least = v;
                main = e;
            } else if (v < next) next = v;
        }
        if (main == null || least > AHEAD_MAX || next - least < AHEAD_APART) return null;
        double back = bearing(in, dir != 1, 0.01, false);
        if (Double.isNaN(back)) return null;
        int[] a = new int[exits.size() + 1];
        a[0] = 180;
        int n = 2;
        for (Exit e : exits) {
            double g = bearing(e.r, e.dir == 1, 0.01, true);
            if (Double.isNaN(g)) return null;
            int v = (int) Math.round(turn(g - back));
            if (e == main && Math.abs(v) > 45) return null;
            a[e == main ? 1 : n++] = (v + 360) % 360;
        }
        int[] r = engine(a, 0, 0);
        if (r[1] != 0 || (r[0] & 1) == 0) return null;
        return Integer.bitCount(r[0]) < 2 ? new int[] {0, 0} : new int[] {r[0], 0};
    }

    private static int turnOf(int a) {
        return a > 180 ? a - 360 : a;
    }

    /** the most that the first metres of a fork's ways turn (approval 384); the way a slight turn (Naver Map's 49, 50) takes, by its first 50 m */
    private static final int KEEP_MOST = 100, SLIGHT_MIN = 15, SLIGHT_MAX = 75;

    /** the way straight on, by its first 50 m, and how much farther from straight on the next one lies */
    private static final int AHEAD_MAX = 30, AHEAD_APART = 10;

    /** the side streets of three sectors and more that one way can fill (the engine's 15 of 22.5 degrees, the back one left out) */
    private static final int SECTORS = 15, BACK = 7;

    /**
     * The engine's CorrectMainAngle and SetSideStreetBit (Turn::CInformation, engine2 libExSLNavi; read from its code and checked by
     * running that code on the same numbers): angles[0] the road in (180), angles[1] the way taken, the rest the other roads, each 0 to
     * 359 degrees to the right of straight on; code the turn's direction code (0 straight, 6 keep right, 42 keep left), icon the
     * engine's turn icon (this + 0x136). Returns {side streets, direction}; angles are moved as the engine moves them.
     */
    static int[] engine(int[] angles, int code, int icon) {
        int count = angles.length;
        int[] off = new int[16], owner = new int[16];
        java.util.Arrays.fill(owner, -1);
        int lean = 0;
        if (count > 1) {
            int a1 = angles[1];
            if (code == 0) {
                if (a1 >= 11 && a1 <= 349) {
                    angles[1] = 0;
                    lean = a1 > 179 ? a1 - 360 : a1;
                }
            } else if (code == 6) {
                if (!(a1 >= 23 && a1 < 339)) angles[1] = 22;
            } else if (code == 42) {
                if (!(a1 >= 23 && a1 < 339)) angles[1] = 338;
            }
        }
        for (int i = 1; i < count; i++) {
            int a = angles[i];
            if (a >= 12 && a <= 348) {
                int lo = 12, hi = 34, center = 22;
                for (int k = 0; k < SECTORS; k++) {
                    if (k != BACK && lo <= a && a < hi) {
                        int delta = a - center, own = owner[k + 1];
                        if (own == -1) {
                            owner[k + 1] = i;
                            off[i] = delta;
                        } else if (Math.abs(delta) < Math.abs(off[own]))
                            angles[own] += off[own] > 0 ? 22 : -22;
                        else
                            angles[i] = a + (delta > 0 ? 22 : -22);
                        break;
                    }
                    if (k % 2 == 0) {
                        center += 23;
                        lo += 22;
                        hi += 23;
                    } else {
                        center += 22;
                        lo += 23;
                        hi += 22;
                    }
                }
            } else {
                int o = owner[0], s = a > 348 ? a - 360 : a;
                if (o == -1) {
                    owner[0] = i;
                    off[i] = s;
                } else if (icon == 0x12)
                    angles[o] = 338;
                else if (icon == 7)
                    angles[o] = 22;
                else if (icon == 0) {
                    if (lean != 0)
                        angles[i] = lean > 0 ? a - 22 : a + 22;
                    else if (off[o] > s)
                        angles[i] = a - 22;
                    else if (off[o] < s)
                        angles[i] = a + 22;
                } else if (Math.abs(s) > Math.abs(off[o]))
                    angles[i] = s <= 0 ? a - 22 : a + 22;
                else
                    angles[o] += off[o] > 0 ? 22 : -22;
            }
        }
        for (int i = 0; i < count; i++)
            if (angles[i] < 0) angles[i] += 360;
            else if (angles[i] > 360) angles[i] -= 360;
        int bits = 0, dir = 0;
        for (int i = 1; i < count; i++) {
            int a = angles[i], a0 = angles[0];
            if (a < 12 || a > 348) {
                bits |= 1;
                if (i == 1) dir = 0;
            } else if (a <= a0 + 12 && a >= 348 - a0) {
                if (i == 1 && icon != 5) {
                    if (a <= 179) {
                        bits |= 0x80;
                        dir = 21;
                    } else {
                        bits |= 0x100;
                        dir = 27;
                    }
                }
            } else {
                int lo = 12, hi = 34, bit = 1;
                for (int k = 0; k < SECTORS; k++) {
                    if (k != BACK) {
                        bit <<= 1;
                        if (lo <= a && a < hi) {
                            bits |= bit;
                            if (i == 1) dir = (k + 1) * 3;
                            break;
                        }
                    }
                    if (k % 2 == 0) {
                        lo += 22;
                        hi += 23;
                    } else {
                        lo += 23;
                        hi += 22;
                    }
                }
            }
        }
        return new int[] {bits & 0xffff, dir};
    }

    private static float[] no(String s) {
        why = s + " reads " + reads;
        return null;
    }

    /**
     * The way onto a motorway at a turn to one side: the far picture of the only way out on that side whose code says so (by the code's
     * own direction, as the stock), or 0. A code that points to the other side is not this turn's.
     */
    private static int way(ArrayList<Exit> exits, int side) {
        Exit pick = null;
        for (Exit e : exits) {
            boolean there = side < 0 ? e.angle < -12 && e.angle >= -157.5 : e.angle > 12 && e.angle <= 157.5;
            if (!there || e.c == null || e.c.enter == 0) continue;
            if (pick != null) return 0;
            pick = e;
        }
        if (pick == null || pick.mixed || pick.c.enter == (side < 0 ? 161 : 162)) return 0;
        chosen = pick;
        return pick.c.enter;
    }

    /** 1.6.9 (approval 40): the way out farthest to the phone's side, 5 degrees clear of the next one, or null */
    private static Exit sidePick(ArrayList<Exit> exits, int side) {
        Exit pick = null;
        double next = 999;
        for (Exit e : exits) {
            if (Math.abs(e.angle) > 80) continue;
            double v = side < 0 ? e.angle : -e.angle, p = pick == null ? 999 : side < 0 ? pick.angle : -pick.angle;
            if (v < p) {
                next = p;
                pick = e;
            } else if (v < next) next = v;
        }
        if (pick == null || next == 999 || next - (side < 0 ? pick.angle : -pick.angle) < 5) return null;
        return pick;
    }

    /** a motorway exit by the stock's code on the phone's side, or 0 */
    private static int leave(ArrayList<Exit> exits, int side) {
        Exit pick = null;
        double next = 999;
        for (Exit e : exits) {
            if (Math.abs(e.angle) > 80) continue;
            if (side == 2) {
                if (e.c == null || e.c.exit == 0) continue;
                if (pick != null) return 0;
                pick = e;
                continue;
            }
            double v = side < 0 ? e.angle : -e.angle, p = pick == null ? 999 : side < 0 ? pick.angle : -pick.angle;
            if (v < p) {
                next = p;
                pick = e;
            } else if (v < next) next = v;
        }
        if (pick == null || pick.c == null || pick.c.exit == 0 || pick.mixed) return 0;
        if (side != 2 && (pick.c.exit != side || next - (side < 0 ? pick.angle : -pick.angle) < 2)) return 0;
        chosen = pick;
        return pick.c.exit < 0 ? EXIT_LEFT : EXIT_RIGHT;
    }

    /** 1.7.9 (approval 104): how far (degrees) the coded way may lie from the uncoded one on the phone's side.
     *  1.8.3 (approval 128): 17, until 1.8.2 15: at one fork the two lie about 16 apart, and the underpass came up only from 1.1 km on */
    private static final int NEXT_TO = 17;

    /** the picture of the way out on the phone's side; a way without a code beside one that has it is the other half of the pair */
    /**
     * approval 408: the ways out of a fork without those that may not be entered (the other side of a divided road), which are marked; one with a code of the stock's stays. All of them
     * when that is not known, when only one goes ahead anyway, or when none would be left ahead
     */
    private static ArrayList<Exit> open(Way w, ArrayList<Exit> exits) {
        if (ahead(exits) < 2) return exits;
        java.util.Set<String> shut = StockMapLookahead.shutAt(w.r.parcel, w.r.link, w.dir);
        if (shut.isEmpty()) return exits;
        ArrayList<Exit> o = new ArrayList<Exit>();
        for (Exit e : exits) if (e.pic != 0 || !shut.contains(e.r.parcel + ":" + e.r.link)) o.add(e);
        if (ahead(o) == 0) return exits;
        for (Exit e : exits) e.shut = !o.contains(e);
        return o;
    }

    private static int choose(ArrayList<Exit> exits, int side) {
        ArrayList<Exit> ways = new ArrayList<Exit>();
        boolean any = false;
        for (Exit e : exits)
            if (Math.abs(e.angle) <= 80) {
                ways.add(e);
                any |= e.pic != 0;
            }
        if (!any || ways.size() < 2) return 0;
        Exit pick = null;
        double next = 999;
        for (Exit e : ways) {
            double v = side < 0 ? e.angle : side > 0 ? -e.angle : Math.abs(e.angle);
            double p = pick == null ? 999 : side < 0 ? pick.angle : side > 0 ? -pick.angle : Math.abs(pick.angle);
            if (v < p) {
                next = p;
                pick = e;
            } else if (v < next) next = v;
        }
        double own = side < 0 ? pick.angle : side > 0 ? -pick.angle : Math.abs(pick.angle);
        if (next - own < 2 || pick.mixed) return 0;
        int p = pick.pic;
        // 1.7.9 (approval 104): three ways or more and the one farthest to the phone's side has no code at all: the one
        // way that the stock's code puts on that side, when it lies within NEXT_TO of it. K7 (a slight left): ways -9
        // (no code), +1 (onto the overpass, left: 88) and +11 (beside it, right: 81); the plain arrow stood where the stock's picture is 88/44
        if (p == 0 && pick.c == null && side != 0 && ways.size() > 2) {
            Exit one = null;
            for (Exit e : ways) {
                boolean ours = side < 0 ? e.pic == 91 || e.pic == 88 || e.pic == 85 || e.pic == 82 : e.pic == 90 || e.pic == 87 || e.pic == 84 || e.pic == 81;
                if (!ours) continue;
                if (one != null || e.mixed) return 0;
                one = e;
            }
            if (one == null || Math.abs(one.angle - pick.angle) > NEXT_TO) return 0;
            pick = one;
            p = one.pic;
        }
        if (p == 0) {
            if (side == 0 || ways.size() != 2) return 0;
            Exit o = ways.get(0) == pick ? ways.get(1) : ways.get(0);
            if (o.mixed) return 0;
            int c = o.c == null ? 0 : o.c.code;
            p = c == 1 ? (side < 0 ? 85 : 84) : c == 2 ? (side < 0 ? 82 : 81) : c == 3 ? (side < 0 ? 91 : 90) : c == 4 ? (side < 0 ? 88 : 87) : 0;
        }
        // the code says the other side: not the same junction
        if (side < 0 && (p == 84 || p == 81 || p == 90 || p == 87) || side > 0 && (p == 85 || p == 82)) return 0;
        if (side == 0 && p != 91 && p != 88) return 0;
        chosen = pick;
        return p;
    }
}
