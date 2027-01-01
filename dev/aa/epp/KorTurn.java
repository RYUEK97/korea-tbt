package epp;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.hkmc.cluster.NavigationCluster;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md.
 *
 * Written for the K7 edition of this package in 2026-12 from drives with the stock navigation and with Naver Map, taken over on
 * 2026-12-26 without what only that car's map gives. The rules in KorRules and KorNear are Korea Projection's. Counting the
 * distance that stands in down by the way left to the destination follows Danpung (WSLE816), without its code. The HUD list and the
 * distances go out as projection.turn-by-turn 1.4.6 (xwtk, AGPL-3.0) sent them from DiPO e/u.sendHud and sendHudDist.
 * 2026-12-26: what the car's own map says of the turn (KorMap). The enlarged picture's frames are the ones the stock navigation sent on
 * drives with it.
 * Changed 2026-12-26: the near picture's distance by the kind of the road into the turn (base, slip: K7 edition, 2026-12, AGPL-3.0, from
 * reading how the stock navigation engine decides, no engine code in it), the way onto a motorway, and the next turn read ahead.
 * Changed 2026-12-26: a motorway fork's enlarged picture by the phone's lanes where the map has nothing (KorFork).
 * Changed 2026-12-26: the arrival flag, written for Korea TBT from what the stock navigation sends as it arrives.
 */

/**
 * Android Auto's directions as the Korean stock navigation shows them: the picture numbers of the cluster and the HUD list, the near turn
 * picture with its side streets, direction and distance bar, and what stands while the phone has no right distance yet.
 *
 * KorAa calls, for each update: name() with the road's name, then route(), row() for the turn ahead and up to two after it, and show(), which
 * sends the frames; end() and over() at the end of a guidance. The route comes on one thread and the end of a session on another, so all of them
 * are synchronized. CarPlay's directions are epp/KorTbt's. 0.3.0 (approval 198): what only CarPlay's route had is out.
 */
public final class KorTurn {
    private static final String TAG = "EPP-TBT";

    /** the route's state (KorAa): it runs, the destination is reached, the phone looks for another way */
    private static final int GUIDING = 1, ARRIVED = 2;
    static final int REROUTING_AA = 16;
    private static final int RESEARCH = 10;
    /** row's between: there is such a turn, but how far after the one before it is not known */
    static final int APART = Integer.MIN_VALUE;
    /** pictures: the stock's search, destination, first stopover, rest area */
    private static final int SEARCH = 9, DESTINATION = 112, STOP = 115, REST = 183;
    private static final int EXIT_RIGHT = 17, EXIT_LEFT = 18, COMBO_RIGHT = 19, COMBO_LEFT = 20;

    /** the near picture stays up this much farther than it came up at */
    private static final int MARGIN = 50;
    /** a distance up to this can be the old turn's last one, given with the new turn */
    private static final int LAST_M = 30;
    /** the turn before is this close to done: the next one's near picture may come at once */
    private static final int QUICK_M = 60;
    /** the same turn under a new number: its distance is at most this much shorter */
    private static final int CARRY_M = 60;
    /** a stopover left behind from its last metres is passed */
    private static final int STOP_PASS_M = 60;
    /** the next turn this close after a motorway exit: the stock's combined picture */
    private static final int COMBO_M = 300;
    /** guidance that ends farther than this from the destination may end to reroute; the search picture then, at most so long */
    private static final int REROUTE_TRIP_M = 1000;
    private static final long REROUTE_MS = 30000L;
    /** without a first distance: nothing for so long, then the search picture; an update right after the end counts for neither */
    private static final long BLANK_MS = 3000L, END_QUIET_MS = 2500L;
    /** the route's first turn named again for a moment while the phone sends its list anew */
    private static final long ZERO_MS = 500L;
    /** the distance that stands in: without a sign of the car going on, and in all */
    private static final long FILL_MS = 3000L, HOLD_MS = 180000L;
    /** a new turn's distance equal to the old one's is believed after this; a fee in place of a toll gate's name */
    private static final long PUT_MS = 2000L, TOLL_MS = 10000L;
    /** guidance that ends this close to the destination has arrived: Naver Map ended it with 0 to 49 m left, or with 113 m and more */
    private static final int ARRIVED_TRIP_M = 60;
    /** the flag stands as long as on CarPlay (KorTbt.FLAG_MS, approval 151); the stock's stood for 2.9 to 3.8 s */
    static final long FLAG_MS = 10000L;
    /** the way to the destination: up by more, or down by more than a car goes, is not the way along this stretch */
    private static final int TRIP_UP_M = 50, TRIP_STEP_M = 30, TRIP_MPS = 60;

    static final class Row {
        int index, type, side, junction, exit, between;
        /** the phone gave the exit's angle: 0 degrees is not "none" */
        boolean known;
        String desc = "", road = "";
        int[] angles;

        String text() {
            return desc + " " + road;
        }

        int key() {
            return index * 64 + type;
        }

        boolean same(Row o) {
            return type == o.type && side == o.side && junction == o.junction && exit == o.exit && text().equals(o.text());
        }
    }

    /** what goes to the cluster: far and near picture, side streets, direction in 7.5-degree steps, bar 10..100 (0: far), metres */
    static final class Shot {
        final int far, pic, streets, dir, bar, metres;
        /** the phone's distance is not this turn's: none is shown */
        final boolean wait;
        final String name;
        /** the numbers of the enlarged picture of an underpass, overpass or motorway exit, from the car's map or the phone's lanes; 0 none */
        int road, arrow;

        Shot(int far, int pic, int streets, int dir, int bar, int metres, boolean wait, String name) {
            this.far = far;
            this.pic = pic;
            this.streets = streets;
            this.dir = dir;
            this.bar = bar;
            this.metres = metres;
            this.wait = wait;
            this.name = name;
        }
    }

    // ---- the update as the glue gives it

    private static final Row[] rows = new Row[3];
    private static int state, trip = -1, metres;
    private static String told = "";

    private KorTurn() {}

    public static synchronized void route(int routeState, int toDestination, int toTurn, String text) {
        state = routeState;
        trip = toDestination > 0 && toDestination < 100000000 ? toDestination : -1;
        if (trip > 0) tripLeft = trip;
        metres = Math.max(toTurn, 0);
        told = text == null ? "" : text;
        rows[0] = rows[1] = rows[2] = null;
    }

    /** n: 0 the turn ahead, 1 and 2 the ones after it; between: metres from the turn before it */
    public static synchronized void row(int n, int index, int type, int side, int junction, int exit, boolean known, int between,
            String desc, String road, int[] angles) {
        if (n < 0 || n > 2 || n > 0 && (rows[n - 1] == null || between <= 0 && between != APART)) return;
        Row r = new Row();
        r.index = index;
        r.type = type;
        r.side = side;
        r.junction = junction;
        r.exit = exit;
        r.known = known;
        r.between = between;
        r.desc = desc == null ? "" : desc;
        r.road = road == null ? "" : road;
        r.angles = angles;
        rows[n] = r;
    }

    // ---- the name field

    /** the name that belongs to the last picture shown; it is empty beside a far picture, as the stock sends it */
    private static String wanted;
    private static boolean roadless;
    /** the name the app sends in this update */
    private static String sent;

    /** the road's name on its way to the cluster, before the update's picture is known: as the last picture had it */
    public static synchronized String name(String road) {
        if (road == null) return null;
        String s = wanted != null && wanted.length() == 0 ? "" : road.length() == 0 && roadless ? wanted : road;
        return sent = s;
    }

    /** the name on the cluster after show() */
    static synchronized String shownName() {
        return sent == null ? "" : sent;
    }

    // ---- the frames

    /** the update as it is now; icon: the picture without a turn, or when the turn fails */
    static synchronized void show(NavigationCluster c, int icon, boolean miles, long now) {
        if (c == null) return;
        if (flag) {
            if (now - flagAt < FLAG_MS && !leaves()) return;
            lower();
        }
        Shot s;
        try {
            s = rows[0] == null ? plain(icon) : turn(now);
        } catch (RuntimeException e) {
            Log.i(TAG, "turn failed: " + e + KorErr.at(e));
            s = plain(icon);
        }
        prev = s;
        log(s);
        KorNavi.bar(s.bar, s.bar > 0 && s.far == KorRules.TOLL);
        wanted = s.name;
        roadless = rows[0] == null || rows[0].road.length() == 0;
        if (s.name != null && !s.name.equals(sent)) {
            NavigationCluster.CrossroadName n = new NavigationCluster.CrossroadName();
            n.name = s.name;
            c.updateTPCrossroadName(n);
            KorRaw.name(s.name);
            sent = s.name;
        }
        frame(c, s, miles);
        enlarge(c, s);
        list(c, s, miles);
    }

    /** the enlarged picture that is up, and the cluster it is on */
    private static int enlarged, enlargedArrow;
    private static NavigationCluster cluster;
    private static final int NO_PICTURE = 0xffff;

    /**
     * Beside the near picture, once as it comes up and once as it goes, as the stock does. The last two numbers are the lanes the stock
     * colours at some motorway exits; it takes them from its own route, so there are none here.
     */
    private static void enlarge(NavigationCluster c, Shot s) {
        int road = s.bar > 0 ? s.road : 0;
        int arrow = road == 0 ? NO_PICTURE : s.arrow;
        if (road == enlarged && (road == 0 || arrow == enlargedArrow)) return;
        enlarged = road;
        enlargedArrow = arrow;
        cluster = road == 0 ? null : c;
        try {
            c.updateCluDataNew_14(road, arrow, NO_PICTURE, 0, 0);
        } catch (LinkageError e) {
            // a car without it
            Log.i(TAG, "no enlarged pictures: " + e);
        }
    }

    private static Shot plain(int icon) {
        drop();
        int p = icon >= 64 && !going ? 0 : icon;
        return new Shot(p, p, 0, 0, 0, metres, false, null);
    }

    private static void frame(NavigationCluster c, Shot s, boolean miles) {
        if (s.pic == KorRules.ARRIVED) {
            flagFrame(c);
            return;
        }
        if (s.wait && s.pic == RESEARCH) {
            // as Korea Projection sends it (AaTurnsFit.sendRerouting)
            c.updateTBTInfo(s.pic, 0, 0f, 0f, -3, 0, 15, 0, 0);
            return;
        }
        if (s.wait || s.pic == SEARCH) {
            // the stock's search picture and a turn without its distance yet: side streets 65535, distance error, no unit
            c.updateTBTInfo(s.pic, 0xffff, 0f, 0f, -3, s.pic == SEARCH ? 15 : 0, 15, 0, -1);
            return;
        }
        // far pictures and the toll gate: no direction (255) and the "no side street" of the combination meter
        boolean none = s.pic != 0 && (s.pic == KorRules.TOLL
                || s.bar == 0 && (s.pic < DESTINATION || s.pic > STOP + 9));
        float[] d = distance(KorSet.shift(s.metres), miles);
        c.updateTBTInfo(s.pic, s.streets, none ? -7.5f : s.dir * 7.5f, d[0], s.metres > 0 ? 0 : -1, none ? 15 : 0, (int) d[1], s.bar,
                s.bar > 0 ? 0 : -1);
    }

    /** the HUD list: this turn and the next two, its name, and their distances */
    private static boolean listed;

    private static void list(NavigationCluster c, Shot s, boolean miles) {
        if (s.far < 64) {
            // the HUD has no arrow for these: the last one goes, once
            if (listed) blank(c);
            return;
        }
        Row r = rows[0];
        int next = r == null || rows[1] == null ? 0 : farNext(rows[1], stops + (stopping ? 1 : 0));
        int third = next == 0 || rows[2] == null ? 0 : farOf(rows[2], stops + (stopping ? 1 : 0) + (stop(rows[1]) ? 1 : 0));
        String name = r == null ? "" : r.desc.length() > 0 && (r.road.length() == 0 || r.type == 9 || motorway(r.type)) ? r.desc : r.road;
        byte[] w;
        try {
            w = name.getBytes("UTF-16LE");
        } catch (java.io.UnsupportedEncodingException e) {
            return;
        }
        int l = Math.min(w.length, 78);
        byte[] b = new byte[5 + l];
        b[0] = (byte) 0xf2;
        b[1] = (byte) (third != 0 ? 3 : next != 0 ? 2 : 1);
        b[2] = (byte) s.far;
        b[3] = (byte) next;
        b[4] = (byte) third;
        System.arraycopy(w, 0, b, 5, l);
        c.updateTPTurnListNew(b);
        listed = true;
        if (s.wait || s.metres <= 0) return;
        int[] d = parts(KorSet.shift(s.metres), miles), n = after(next, 1, miles), t = after(third, 2, miles);
        c.updateTBTSubInfo2C(d[0], d[1], d[2], n[0], n[1], n[2], t[0], t[1], t[2]);
    }

    private static int[] after(int picture, int n, boolean miles) {
        return picture == 0 || rows[n].between == APART ? NO_PARTS : parts(rows[n].between, miles);
    }

    private static void blank(NavigationCluster c) {
        listed = false;
        c.updateTBTSubInfo2C(0, 0, 0, 0, 0, 0, 0, 0, 0);
        byte[] b = new byte[2];
        b[0] = (byte) 0xf2;
        c.updateTPTurnListNew(b);
        c.updateTPTurnListNew(b);
    }

    // ---- distances

    /** cluster units */
    private static final int M = 0, KM = 1, MILES = 2, FEET = 3;
    /** {unit, tenths, whole}: no distance, as the stock gives it */
    private static final int[] NO_PARTS = {15, 15, 65535};

    /**
     * The metres as the stock navigation shows them from 300 on: hundreds (to the nearest), so tenths of a km from 950 m; whole km from
     * 99.95 km. Below 300 the phone's own metres, as KorTbt.shown (approval 255).
     */
    static int shown(int m) {
        if (m <= 0) return 0;
        if (m >= 99950) return (int) ((m + 500L) / 1000L * 1000L);
        if (m >= 300) return (m + 50) / 100 * 100;
        return m;
    }

    /** {value, unit}; below 290 m a car set to miles shows feet, as CarPlay does */
    static float[] distance(int m, boolean miles) {
        if (miles) {
            if (m < 290) return new float[] {(int) (Math.max(m, 0) * 3.28084f) / 10 * 10, FEET};
            // the cluster cuts off after the tenth
            return new float[] {Math.round(m / 160.9344f) / 10f, MILES};
        }
        int s = shown(m);
        return s >= 1000 ? new float[] {s / 1000f, KM} : new float[] {s, M};
    }

    private static int[] parts(int m, boolean miles) {
        float[] d = distance(m, miles);
        int u = (int) d[1], tenths = Math.round(d[0] * 10f);
        boolean whole = u == M || u == FEET;
        return new int[] {u, whole ? 0 : tenths % 10, Math.min(tenths / 10, 4095)};
    }

    // ---- the turn

    private static Shot prev;
    /** the turn whose distance was believed last, and that distance */
    private static int key = -1, last = -1;
    /** a new turn that came with the old one's distance */
    private static int putKey = -1;
    private static long putAt;
    /** the last metres of a route given up: a turn of the new one can still come with them */
    private static int leftM = -1, leftKey = -1;
    /** the update before: its turn, distance, whether that was the turn's own, and whether the turn was a stopover */
    private static Row was;
    private static int wasM;
    private static boolean wasOwn, wasStop;
    private static boolean held;
    private static long zeroAt = -1;
    /** a distance came in this guidance; before that the last guidance's (stale) may still be there */
    private static boolean going;
    private static int staleM;
    private static String stale = "";
    private static long endAt = Long.MIN_VALUE / 2, blankAt = -1;
    private static boolean rerouting;
    private static int tollKey = -1;
    /** the turn whose name told a toll gate, a rest area, an underpass or overpass, and which */
    private static int saidKey = -1;
    private static boolean saidToll, saidRest, saidWords;
    private static int[] said;
    private static long tollAt;
    /** stopovers passed in this guidance; the turn ahead is one */
    private static int stops;
    private static boolean stopping;
    /** the near picture: it is up, and the distance and base it came up at (the bar counts from there) */
    private static boolean near;
    private static int nearD, nearBase;
    private static int guided = -1;

    private static Shot turn(long now) {
        final Row r = rows[0];
        final int m = metres, k = r.key();
        final String text = r.text(), name = r.road.length() > 0 ? r.road : r.desc;
        // Naver Map names the route's first turn for a moment when it sends its list again: what is up stays
        if (r.index != 0) zeroAt = -1;
        else if (state == GUIDING && guided > 0 && prev != null) {
            if (zeroAt < 0) zeroAt = now;
            if (now - zeroAt < ZERO_MS) return prev;
        }
        if (!going && (m > 0 || told.length() > 0) && !(m == staleM && told.equals(stale))) going = true;
        boolean stop = stopping;
        stopping = false;
        if (state == REROUTING_AA) {
            drop();
            return new Shot(RESEARCH, RESEARCH, 0, 0, 0, 0, true, "");
        }
        if (state == GUIDING && !going) {
            // no distance yet: nothing to show, as the stock shows no turn before the car is on the route
            drop();
            if (now - endAt > END_QUIET_MS) {
                if (blankAt < 0) blankAt = now;
                if (now - blankAt >= BLANK_MS) return search();
            }
            // a new route right after a guidance that ended far from the destination: the phone looks for another way
            if (rerouting && now - endAt <= REROUTE_MS) return search();
            return new Shot(0, 0, 0, 0, 0, 0, m > 0 || told.length() > 0, "");
        }
        rerouting = false;
        blankAt = -1;
        guided = r.index;
        // the turn shown at 0 m for a moment: neither its own distance nor a new turn's
        if (state == GUIDING && m == 0 && k == key && prev != null) {
            stopping = stop; // 0.3.1 (approval 222): still ahead when it is a stopover: the next one's number counts on from it
            return prev;
        }

        boolean same = was != null && state == GUIDING && wasOwn && r.index != was.index && r.same(was) && text.trim().length() > 0
                && wasM > LAST_M && m <= wasM && wasM - m <= CARRY_M && r.between > 0 && wasM - r.between <= CARRY_M;
        // the phone goes on to a later turn from a stopover's last metres: it is passed. A list sent anew begins at a lower number
        if (state == GUIDING && was != null && wasStop && !same && r.index > was.index && wasM <= STOP_PASS_M
                && !(stop(r) && m <= wasM + STOP_PASS_M)) stops++;

        boolean arrived = state == ARRIVED;
        boolean toll = !arrived && KorWords.ahead(r.type) && r.junction == 0 && (KorWords.toll(text)
                || k == tollKey && now - tollAt <= TOLL_MS && (KorWords.fee(r.road) || KorWords.fee(r.desc)));
        if (toll) {
            tollKey = k;
            tollAt = now;
        } else if (k != tollKey) tollKey = -1;
        boolean rest = !arrived && !toll && r.side == 0 && r.junction == 0 && KorWords.rest(r.type, text);
        int[] f = arrived || toll || rest || r.junction != 0 || r.side != 0 ? null : KorStruct.facility(r.type, text);
        // 1.0.2 (approval 280): TMAP gives one turn two names in turns, every 3 s; only one of them says what is there. What a name of this turn said first stays
        // until the turn is passed (until 1.0.1 an overpass went back to a plain straight for 1 s): the map's answer, near or far go on as before.
        // Words of what to do there ("into the underpass") count for more than a structure's name, once
        boolean words = f != null && KorStruct.said(r.type, text) != null;
        if (k != saidKey || words && !saidWords) {
            saidKey = -1;
            if (toll || rest || f != null) {
                saidKey = k;
                saidWords = words;
                saidToll = toll;
                saidRest = rest;
                said = f;
            }
        } else if (!arrived) {
            toll = saidToll;
            rest = saidRest;
            f = said;
        }
        stopping = !arrived && !toll && f == null && stop(r);
        int far = arrived ? KorRules.ARRIVED : toll ? KorRules.TOLL : f != null ? f[0] : rest ? REST : stopping ? stopFar(stops + 1) : picture(r);
        // {picture, bit of the way out, direction}
        int[] disp = arrived ? null : toll ? new int[] {KorRules.TOLL, -1, 0}
                : rest ? new int[] {KorRules.NEAR_TURN, -1, r.type == 14 ? 6 : r.type == 13 ? 42 : 0}
                : KorNear.nearDisplay(r.type, r.side, r.junction, r.exit, far, known(r));

        // Kakao Navi sends the next turn's distance with the old turn's number first: what is up stays, once
        if (k == key && !held && prev != null && last >= 0 && !arrived && (last <= 30 && m > last + 20 || m > last + 100)) {
            held = true;
            return prev;
        }
        held = false;

        boolean own = !arrived && m > 0 && (same ? adopt(k, m) : accept(k, m, now));
        if (own) pace(k, m, now, same);
        if (same) {
            KorFork.same(k);
            KorWay.same(k);
        }
        if (state == GUIDING) KorWay.turn(k, r.type, r.junction, m, toll, text);
        int kmh = speed(k, now); // with every update: the next turn begins with the last one's
        // the old turn's last metres, or its 0 m, must not stand beside the new turn
        boolean waits = !arrived && !own && (m > 0 || state == GUIDING && key >= 0 && k / 64 != key / 64);
        int fill = waits ? standIn(k, r, m, now) : 0;
        if (!waits) fillKey = -1;
        int metre = own ? m : fill;

        // the car's own map knows better than the phone's words which side of an underpass or overpass it is, but not which of the two
        if (same) KorMap.same(k);
        boolean fixed = toll || rest || stopping; // its picture has nothing to do with the map, its distance has
        KorMap.Found map = arrived || disp == null || metre <= 0 ? null
                : KorMap.at(k, r, fixed ? 0 : r.type, metre, own, kmh, motorwayNext(), nextAsked(), now);
        if (fixed) map = null;
        boolean read = map != null && map.ahead;
        boolean onto = map != null && f == null && KorMap.way(map.far);
        boolean exit = map != null && f == null && (map.far == 164 || map.far == 165);
        if (map != null && map.far >= 81 && map.far <= 91 && (f == null || under(f[0]) == under(map.far)))
            f = new int[] {map.far, map.near, map.dir};
        else if (onto) {
            far = map.far;
            if (disp == null || disp[0] != map.near) map = null;
        } else if (!exit && (map == null || map.far != 0 || f != null || disp == null || disp[0] != map.near)) map = null;
        if (f != null) far = f[0];
        else if (exit) {
            far = map.far;
            disp = new int[] {map.near, -1, map.dir};
        }

        int base = base(KorMap.road(k), toll, exit || KorNear.expressway(r.type));
        boolean wide = base != KorRules.D_GENERAL;
        // the distance that stands in brings up a plain turn's near picture as the turn before is done, as the stock goes from one near
        // picture to the next; not a toll gate's, motorway's or the destination's, an underpass's or overpass's only when the map was read ahead
        boolean quick = fill > 0 && fill <= KorRules.D_GENERAL && m <= QUICK_M && (f == null || read) && !exit && !toll && !rest && !motorway(r.type)
                && !arrives(r.type) && state == GUIDING;
        int bar = 0;
        if (disp != null && (own || quick)) {
            if (!near || base != nearBase) {
                int d = grown(base, wide, kmh);
                if (metre <= d) {
                    near = true;
                    nearD = d;
                    nearBase = base;
                } else near = near && prev != null && prev.far == far && metre <= nearD + MARGIN; // the same picture, up already: the road does not take it down
            } else near = metre <= nearD + MARGIN;
            if (near) bar = bar(KorSet.shift(metre), nearD);
        } else near = false;

        Shot s;
        if (bar == 0) s = new Shot(far, far, 0, 0, 0, waits ? fill : m, waits && fill == 0 && m <= LAST_M, "");
        else {
            int[] p = f != null ? new int[] {f[1], 0, f[2]} : map != null && !exit ? new int[] {map.near, map.streets, map.dir} : combined(new int[] {disp[0], exit ? 0 : streets(r, disp, rest), disp[2]});
            s = new Shot(far, p[0], p[1], p[2], bar, metre, false, name);
            if (map != null) {
                s.road = map.road;
                s.arrow = map.arrow;
            }
        }
        // the map goes first, and the phone's own word of an underpass or overpass: the lanes only tell of a plain fork
        Row then = rows[1];
        boolean two = then != null && then.junction == 0 && KorFork.rightExit(then.type) && then.between != APART && then.between <= KorFork.TWO_M;
        int[] fork = KorFork.at(k, r.type, r.junction, two, KorMap.knows(k, r.type), own, metre, KorFork.last());
        // a keep in town has none (approval 150), and it does not come before the map's answer (approval 156)
        int[] road = KorMap.road(k);
        boolean town = (r.type == 13 || r.type == 14) && !KorWay.motorway(road == null ? -1 : road[0], then == null ? -1 : then.type,
                then != null && (KorWords.motorway(then.text()) || then.junction == 0 && KorWords.ahead(then.type) && KorWords.toll(then.text())),
                then == null || then.between == APART ? -1 : then.between);
        if (fork != null && f == null && !town && !KorMap.waits(k, now)) {
            s.road = fork[0];
            s.arrow = fork[1];
        }
        was = arrived ? null : r;
        wasM = m;
        wasOwn = own;
        wasStop = stopping;
        return s;
    }

    /** road types and link types of the engine: a motorway, an urban expressway, and the links of its main carriageway up to this one */
    private static final int MOTORWAY = 0, CITY = 1, CITY_LINK = 2;
    /** the stock's near picture on an urban expressway came up at 500 to 600 m on drives with it */
    private static final int D_CITY = 550;

    /** the distance the near picture comes up at, by the road into the turn; by the phone's kind of turn (wide) when that is not known */
    static int base(int[] road, boolean toll, boolean wide) {
        if (road == null) return toll || wide ? KorRules.D_EXPRESSWAY : KorRules.D_GENERAL;
        if (road[0] == CITY && road[1] <= CITY_LINK) return D_CITY;
        return toll || road[0] <= CITY && !slip(road[0], road[1]) ? KorRules.D_EXPRESSWAY : KorRules.D_GENERAL;
    }

    /** the engine counts these links as an ordinary road's */
    private static boolean slip(int road, int link) {
        return link == 3 || link == 5 || link == 7 || road == MOTORWAY && link == 14;
    }

    /** the turn after the one ahead is a motorway's: this one may be the way onto it (motorwayNext of the K7 edition) */
    private static boolean motorwayNext() {
        Row n = rows[1];
        return n != null && (motorway(n.type) || KorWords.motorway(n.text()) || n.junction == 0 && KorWords.ahead(n.type) && KorWords.toll(n.text()));
    }

    /** the turn after the one ahead, when the map has something to say of it */
    private static Row nextAsked() {
        Row n = rows[1];
        if (n == null || n.between == APART || n.side != 0 || n.junction != 0 || stop(n)) return null;
        String text = n.text();
        return KorWords.ahead(n.type) && KorWords.toll(text) || KorWords.rest(n.type, text) ? null : n;
    }

    /** the far picture of the turn after the one ahead in the HUD list: the one it will have as the turn ahead, when the map was read already */
    private static int farNext(Row r, int passed) {
        int p = farOf(r, passed);
        KorMap.Found m = nextAsked() == r ? KorMap.next(r) : null;
        if (m == null || m.far == 0) return p;
        int[] f = KorStruct.facility(r.type, r.text());
        return f == null || m.far >= 81 && m.far <= 91 && under(f[0]) == under(m.far) ? m.far : p;
    }

    private static boolean under(int far) {
        return far >= 84 && far <= 85 || far >= 90;
    }

    private static Shot search() {
        return new Shot(SEARCH, SEARCH, 0, 0, 0, 0, true, "");
    }

    /** 1.0.2 (approval 281): the guidance that ends now has arrived, although the phone did not say so (KorAa.finished) */
    static synchronized void arrive() {
        state = ARRIVED;
    }

    /** guidance is over */
    static synchronized void end(long now) {
        reached = state == ARRIVED || state == GUIDING && going && tripLeft > 0 && tripLeft <= ARRIVED_TRIP_M;
        tripLeft = -1;
        // the end looks the same when the driver ends the guidance: nothing is shown for it but the
        // flag at the destination (over), only for a new route that follows
        rerouting = state == GUIDING && going && (trip > REROUTE_TRIP_M || rerouting) || state != GUIDING && rerouting;
        drop();
        KorMap.end();
        KorFork.end();
        KorWay.end();
        flagName = rows[0] == null ? "" : rows[0].road.length() > 0 ? rows[0].road : rows[0].desc;
        KorNavi.bar(-1, false);
        if (enlarged != 0) enlarge(cluster, new Shot(0, 0, 0, 0, 0, 0, false, null));
        leftM = leftKey = -1;
        endAt = now;
        blankAt = -1;
        going = false;
        staleM = metres;
        stale = told;
        stops = 0;
        stopping = false;
        state = 0;
        trip = -1;
        prev = null;
        guided = -1;
        zeroAt = -1;
        listed = false;
        wanted = sent = null;
        roadless = false;
        rows[0] = rows[1] = rows[2] = null;
        logged = "";
    }

    // ---- the destination

    /** metres to the destination, as this guidance last had them; the guidance that ended had arrived */
    private static int tripLeft = -1;
    private static boolean reached;
    /** the flag stands although guidance is over, since when, and which one it is */
    private static boolean flag;
    private static long flagAt;
    private static int flags;
    private static String flagName = "";

    /** after end(): the picture goes. At the destination the stock's flag stands first, and goes by itself */
    public static synchronized void over(final NavigationCluster c) {
        if (!over(c, System.nanoTime() / 1000000L)) return;
        final int n = flags;
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() {
                flagEnd(c, n);
            }
        }, FLAG_MS);
    }

    /**
     * after the app told the cluster at the end of a guidance that its navigation is off, which wipes the flag: "on" is said again and the flag
     * goes out once more, with the destination's name and in the HUD list, as epp/KorTbt.arrived does (approval 151)
     */
    public static synchronized void again(NavigationCluster c) {
        if (!flag || c == null) return;
        c.responseNaviAliveStatus(true);
        c.updateOperationStatus(1);
        NavigationCluster.CrossroadName n = new NavigationCluster.CrossroadName();
        n.name = flagName;
        c.updateTPCrossroadName(n);
        KorRaw.name(flagName);
        flagFrame(c);
        byte[] w;
        try {
            w = flagName.getBytes("UTF-16LE");
        } catch (java.io.UnsupportedEncodingException e) {
            return;
        }
        int l = Math.min(w.length, 78);
        byte[] b = new byte[5 + l];
        b[0] = (byte) 0xf2;
        b[1] = 1;
        b[2] = (byte) KorRules.ARRIVED;
        System.arraycopy(w, 0, b, 5, l);
        c.updateTPTurnListNew(b);
    }

    /** the direction of the near picture that is up, in 7.5-degree steps, -1 none: the compass of the sub-info frame (epp/ArHud, approval 160) */
    static synchronized int angle() {
        return prev == null || prev.bar <= 0 || prev.pic == KorRules.TOLL || !KorSet.angle() ? -1 : prev.dir;
    }

    /** true: the flag came up, flagEnd() is to follow */
    static synchronized boolean over(NavigationCluster c, long now) {
        // Naver Map repeats its last update and ends once more: the flag stays, no longer than it would have
        boolean up = !flag && reached;
        reached = false;
        if (up) {
            flag = true;
            flagAt = now;
            flags++;
            KorNavi.hold((int) FLAG_MS);
            flagFrame(c);
        } else if (!flag) clear(c);
        if (flag) wanted = sent = "";
        return up;
    }

    /** the n-th flag's time is over; a new guidance may have taken it down already */
    static synchronized void flagEnd(NavigationCluster c, int n) {
        if (!flag || n != flags) return;
        lower();
        NavigationCluster.CrossroadName e = new NavigationCluster.CrossroadName();
        e.name = "";
        c.updateTPCrossroadName(e);
        KorRaw.name("");
        clear(c);
        byte[] b = new byte[2];
        b[0] = (byte) 0xf2;
        c.updateTPTurnListNew(b);
        c.updateTPTurnListNew(b);
        c.responseNaviAliveStatus(false);
        c.updateOperationStatus(1);
    }

    /** a new guidance shows its own */
    static synchronized void lower() {
        if (!flag) return;
        flag = false;
        KorNavi.hold(0);
        wanted = null;
    }

    /** this update is a new guidance's, not the last one's repeated */
    private static boolean leaves() {
        if (state != GUIDING) return false;
        return trip > 0 ? trip > ARRIVED_TRIP_M : metres > 0 && !(metres == staleM && told.equals(stale));
    }

    /** the stock's frame at the destination: no side streets, direction, distance or bar */
    private static void flagFrame(NavigationCluster c) {
        c.updateTBTInfo(KorRules.ARRIVED, 0xffff, -7.5f, 0f, -3, 15, 15, 0, -1);
    }

    private static void clear(NavigationCluster c) {
        c.updateTBTInfo(KorRules.NO_ICON, 0, 0f, 0f, -1, 0, 0, 0, -1);
    }

    /** no turn is shown now: what was kept of the last one goes */
    private static void drop() {
        if (last > 0) {
            leftM = last <= LAST_M ? last : -1;
            leftKey = key;
        }
        key = last = putKey = tollKey = saidKey = fillKey = -1;
        held = near = false;
        was = null;
    }

    // ---- whose distance it is

    /** the turn goes on under a new number */
    private static boolean adopt(int k, int m) {
        leftM = putKey = -1;
        key = k;
        last = m;
        return true;
    }

    /**
     * A new turn's first distance can still be the old turn's: equal to it, it waits for a change or PUT_MS; the old turn's last metres
     * wait for the change alone (Naver Map once repeated them for 23 s).
     */
    private static boolean accept(int k, int m, long now) {
        if (key < 0 && m == leftM && k / 64 != leftKey / 64) return false;
        leftM = -1;
        if (k != key) {
            if (k / 64 != key / 64 && key >= 0 && m == last && (m <= LAST_M || putKey != k || now - putAt < PUT_MS)) {
                if (putKey != k) {
                    putKey = k;
                    putAt = now;
                }
                return false;
            }
            key = k;
            if (fillKey != k) near = false; // up already by the distance that stood in: it stays
        }
        putKey = -1;
        last = m;
        return true;
    }

    /** the new turn that has no distance of its own yet, since when, and how the way to the destination went since */
    private static int fillKey = -1, tripFrom, tripLow, fillLeast;
    private static long fillAt, tripMovedAt;
    private static boolean tripRough;

    /**
     * Metres that stand in while the phone still gives the old turn's: the distance between the two turns, down by what the way to the
     * destination has become shorter. 0: none.
     */
    private static int standIn(int k, Row r, int m, long now) {
        if (fillKey != k) {
            fillKey = k;
            near = false;
            fillAt = tripMovedAt = now;
            tripFrom = tripLow = trip;
            tripRough = trip <= 0;
            fillLeast = r.between;
        }
        int est = r.between;
        if (trip > 0 && tripFrom > 0) {
            if (rough(trip) || rough(tripFrom) || trip > tripLow + TRIP_UP_M
                    || tripLow - trip > TRIP_STEP_M + (now - tripMovedAt) * TRIP_MPS / 1000L) tripRough = true;
            if (!tripRough && trip < tripLow) {
                tripLow = trip;
                tripMovedAt = now;
            }
            if (!tripRough) est -= tripFrom - tripLow;
        } else tripRough = true;
        est = fillLeast = Math.min(est, fillLeast); // never up again
        if (r.between <= 0 || r.between >= 100000) return 0;
        long age = now - fillAt, since = age > HOLD_MS ? FILL_MS + 1 : tripRough || est <= 0 ? age : now - tripMovedAt;
        if (since <= FILL_MS) return Math.max(est, 1);
        // the car stands right after the turn, most often at a light: the new turn stays. Farther out the phone's distance counts again
        return m <= LAST_M && !arrives(r.type) ? est > 0 ? est : r.between : 0;
    }

    /** rounded to 100 m or 1 km, as long ways are: no way gone can be read from it */
    private static boolean rough(int m) {
        return m >= 1000 && m % 100 == 0;
    }

    // ---- the near picture's distance

    /**
     * The stock's distance to the near picture grows with the speed above 40 km/h: 350 m is 370 m at 60 km/h and 390 m at 80; 1050 m
     * is 1126 m at 80 km/h.
     */
    static int grown(int base, boolean wide, int kmh) {
        if (kmh <= 40) return base;
        double n = (kmh - 40) / 20.0;
        return base + (int) Math.round(n * (wide ? 38 : 20) + 0.5 * n * (n - 1.9615));
    }

    /** the stock's bar: tenths of the distance the picture came up at */
    static int bar(int m, int d) {
        return Math.max(1, Math.min(10, (int) (m * 10L / d))) * 10;
    }

    /** the turn's last distances that went down, for the car's speed: this app does not know it */
    private static final int PACES = 6, SPEED_MOST = 140;
    private static final long PACE_MS = 6000L, PACE_LEAST_MS = 800L, PACE_OLD_MS = 15000L, PACE_KEPT_MS = 4000L;
    private static final long[] paceAt = new long[PACES];
    private static final int[] paceM = new int[PACES];
    private static int paces, paceKey = -1, paceV;
    private static long paceVAt = Long.MIN_VALUE / 2;
    /** the oldest one kept is rounded and did not come as its step began: too short a time for a speed */
    private static boolean paceSoft;

    private static void pace(int k, int m, long now, boolean same) {
        if (same && paceKey >= 0) paceKey = k;
        if (k != paceKey || paces > 0 && (m > paceM[paces - 1] || now < paceAt[paces - 1])) {
            paceKey = k;
            paces = 0;
            paceSoft = rough(m);
        }
        if (paces > 0 && m == paceM[paces - 1]) return;
        if (paces == PACES) {
            System.arraycopy(paceAt, 1, paceAt, 0, PACES - 1);
            System.arraycopy(paceM, 1, paceM, 0, PACES - 1);
            paces--;
            paceSoft = false;
        }
        paceAt[paces] = now;
        paceM[paces++] = m;
    }

    /** km/h, 0 when the distances do not tell */
    private static int speed(int k, long now) {
        int v = paced(k, now);
        if (v < 0) return now >= paceVAt && now - paceVAt <= PACE_KEPT_MS ? paceV : 0;
        paceV = v;
        paceVAt = now;
        return v;
    }

    private static int paced(int k, long now) {
        int low = paceSoft ? 1 : 0;
        if (k != paceKey || paces - low < 2 || now - paceAt[paces - 1] > PACE_OLD_MS) return -1;
        int i = paces - 2;
        while (i > low && paceAt[paces - 1] - paceAt[i - 1] <= PACE_MS) i--;
        while (i > low && paceAt[paces - 1] - paceAt[i] < PACE_LEAST_MS) i--;
        if (paceAt[paces - 1] - paceAt[i] < PACE_LEAST_MS) return -1;
        // up to now, so that it falls while the distance stands
        long v = (paceM[i] - paceM[paces - 1]) * 3600L / (now - paceAt[i]);
        return (int) Math.max(0, Math.min(SPEED_MOST, v));
    }

    // ---- the pictures

    static boolean known(Row r) {
        return r.known || r.exit != 0;
    }

    private static boolean arrives(int type) {
        return type == 10 || type == 12 || type == 24 || type == 25 || type == 27;
    }

    /** motorway exits and changes of motorway */
    private static boolean motorway(int type) {
        return type == 8 || type == 22 || type == 23 || type >= 51 && type <= 53;
    }

    private static boolean stop(Row r) {
        return KorWords.stopover(r.type, r.text());
    }

    /** the stock numbers its stopovers: 115, 118, 121, 124 */
    private static int stopFar(int n) {
        return STOP + 3 * (Math.max(1, Math.min(n, 4)) - 1);
    }

    private static int farOf(Row r, int passed) {
        String text = r.text();
        if (r.junction == 0 && KorWords.ahead(r.type) && KorWords.toll(text)) return KorRules.TOLL;
        if (r.junction == 0 && r.side == 0) {
            int[] f = KorStruct.facility(r.type, text);
            if (f != null) return f[0];
            if (KorWords.rest(r.type, text)) return REST;
        }
        return stop(r) ? stopFar(passed + 1) : picture(r);
    }

    /** the far picture of an iAP2 maneuver, 0 for none */
    static int picture(Row r) {
        int t = r.type, x = r.exit;
        if (KorNear.roundabout(t, r.junction)) {
            int p = t == 19 && x == 0 ? KorRules.roundaboutFar(180) : KorRules.roundaboutFar(x);
            return r.side == 1 ? p + 96 : p; // driving on the left: the clockwise set
        }
        switch (t) {
            case 1: case 20: return x == 0 ? 70 : bend(x, 71, 70, 69);
            case 2: case 21: return x == 0 ? 67 : bend(x, 66, 67, 68);
            case 3: case 5: case 11: return KorRules.STRAIGHT;
            case 4: case 18: case 26: return r.side == 1 ? 73 : 72;
            case 7: return KorRules.roundaboutExitFar();
            case 8: case 51: return 163;
            case 9: return KorRules.onRampFar(KorNear.rampSide(x, r.side));
            case 10: case 12: case 27: return DESTINATION;
            case 13: case 52: return KorRules.forkFar(true);
            case 14: case 53: return KorRules.forkFar(false);
            case 15: case 16: case 17: return 176;
            case 22: return 165;
            case 23: return 164;
            case 24: return 114;
            case 25: return 113;
            case 47: return 69;
            case 48: return 68;
            case 49: return 71;
            case 50: return 66;
            default: return 0;
        }
    }

    /** a turn's angle in the stock's bands: slight up to 67 degrees, sharp above 112 */
    private static int bend(int angle, int slight, int plain, int sharp) {
        int a = Math.abs(angle);
        if (a > 180) a = 360 - a;
        return a <= 67 ? slight : a <= 112 ? plain : sharp;
    }

    private static int streets(Row r, int[] disp, boolean rest) {
        if (rest) return KorRules.forkNear(r.type == 13)[1];
        int b = disp[1] < 0 ? 0 : KorNear.sideBits(r.angles, disp[1]);
        if (KorNear.fork(r.type) || r.type == 52 || r.type == 53) b |= KorRules.forkNear(r.type == 13 || r.type == 52)[1];
        else if (r.type == 9) b |= KorRules.onRampNear(KorNear.rampSide(r.exit, r.side))[1];
        return b;
    }

    /** a motorway exit with a plain turn close after it: the stock's picture of both */
    private static int[] combined(int[] p) {
        Row n = rows[1];
        if (p[0] != EXIT_RIGHT && p[0] != EXIT_LEFT || n == null || n.between == APART || n.between > COMBO_M) return p;
        int side;
        switch (n.type) {
            case 1: case 20: case 47: case 49: side = -1; break;
            case 2: case 21: case 48: case 50: side = 1; break;
            case 4: case 26: side = n.side == 1 ? 1 : -1; break;
            default: return p;
        }
        boolean right = p[0] == EXIT_RIGHT;
        return new int[] {right ? COMBO_RIGHT : COMBO_LEFT, p[1], right ? side > 0 ? 12 : 0 : side < 0 ? 36 : 0};
    }

    // ---- logcat: numbers only, no names

    private static String logged = "";

    private static void log(Shot s) {
        Row r = rows[0];
        String l = "kor " + (r == null ? "no turn" : "turn " + r.index + " type " + r.type + " side " + r.side + " junction " + r.junction + " exit " + r.exit)
                + " state " + state + " -> " + s.far + " / " + s.pic + " streets " + s.streets + " dir " + s.dir + " bar " + s.bar + (s.wait ? " wait" : "");
        if (l.equals(logged)) return;
        logged = l;
        Log.i(TAG, l + " remain " + metres + " shown " + s.metres);
    }
}
