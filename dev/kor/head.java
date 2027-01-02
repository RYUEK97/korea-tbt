package epp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.hkmc.cluster.NavigationCluster;


/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Changed December 2026.
 *
 * The Korean stock navigation's "near turn" picture for CarPlay directions: display number, side streets, direction,
 * and distance bar within 350 m (550 m on an urban expressway, 1050 m on a motorway and at toll gates, by the road into the turn; farther out the far picture), underpass 46, overpass 44, toll 178.
 * The rules below turn() are Korea Projection's StockTbt and CpTurnsFit (StopDragon/HMG-API, branch korea-build,
 * AGPL-3.0), copied unchanged where possible. Straight-on underpass/overpass is this package's own addition.
 */
public final class KorTbt {
    // The app gives the route on one thread, the end of a session on another, the map's answer on a third: the ways in are synchronized, so that
    // the end never comes into the middle of a turn. KorLanes and KorFork lock after this class, never before it
    /** the far picture of the last turn: the HUD list keeps it while the cluster shows the near one */
    public static int far;
    /** the road name to send when the phone gave none, or null */
    public static String name;
    /** the bar the camera frame must repeat (the cluster draws the bar from there), and whether the turn is a toll gate */
    private static int bar, tg;
    /** not 0: the turn frame has no distance. 9 or 10 while the phone looks for a route (the picture too), 1 when the phone's distance is not this turn's */
    public static int busy;
    private static int key = -1, last = -1, putKey = -1, tollKey = -1;
    private static long putAt, tollAt, sentAt;
    private static boolean held;
    /** the near picture is up: within D_GENERAL (motorway exits and toll gates D_EXPRESSWAY), MARGIN more once it is there; farther out the far one, as the stock */
    static boolean on;
    // the stock shows "400 m" when it changes, but rounds all from 350 to 449 m to that: worked back from its speed, 41 changes in ten drives
    // were at 355 m (median), and its bar counts from 350 m
    private static final int MARGIN = 50;
    /**
     * The stock has three distances, by the road its guidance point lies at the end of (K7: ProductType 2, the base CRGILSList::MakeRGTarget):
     * 1000 m by the motorway table, 300 m by the two others and, whatever the guidance is (an exit or a toll gate too), 500 m where that road
     * has road type 1 and link type 0 to 2: an urban expressway's main carriageway. Each with what the speed adds and
     * 50 m: 550 m and more. K7 stock drives: a bar of 550 m right after the turn onto it, of 585 to 598 m at 61 to 67 km/h at
     * its underpass (three times). Until 1.5.9.10 this went by road type 2 of the road the car was on, with the other roads' speed table:
     * no drive ever met that. city: this turn's near picture came up by this rule; it stays so to the turn, whatever road follows.
     * cityOwn: by the car's own road, as the road into the turn was not known yet.
     */
    private static final int D_CITY = 550, CITY = 1, CITY_LINK = 2;
    private static boolean city, cityOwn;
    /**
     * 1.6.0001: the near picture's distance by the kind of the road into the turn whenever the map has told it, whatever the phone calls
     * the turn (K7: GetConvRoadType with IsRampGeneralRoadType 1, then the 500 m rule): road type 0, a motorway, the 1000 m table, also
     * at a keep left or right on it (K7 stock: three such forks at 1,050 to 1,150 m; ours until now 350 m); there a slip road
     * (link type 3, 5, 7, and 14) the 300 m table (K7: the fork after a toll gate, road type 0, link type 5, the stock at 400 m
     * at 79 km/h); road type 1 with link type 0 to 2 the 500 m; any other road the 300 m, also where the phone gives a motorway exit
     * (52, 53; on the K7 the stock's bar stood at 2 at 70 m, ours counted from 1050 m). A toll gate keeps its 1050 m on a motorway's slip road too (the
     * K7 stock: 1,100 to 1,150 m). Without the map's answer as until now: the car's own road for the 550 m, else the phone's kind.
     * byRoad: the last decision was by the road into the turn; nearByRoad, nearInto: so was the one the picture came up by, and its road type.
     */
    private static final int MOTORWAY = 0;
    private static boolean byRoad, nearByRoad;
    private static int nearInto = -1;
    /**
     * 1.6.4: the speed table of the last base() (CRGTargetList::UpdateRGTiming: k 38 for the engine's road class 0, road type 0 or 1 that is
     * no slip road, else 20), and of the distance the picture came up by. Until 1.6.4 it went by the distance alone (1050 m and 550 m: 38).
     */
    private static boolean wide, nearWide;

    /** whether the link type is one of a slip road's, as the engine's GetConvRoadType counts them (14 on a motorway only) */
    private static boolean slip(int road, int link) {
        return link == 3 || link == 5 || link == 7 || road == MOTORWAY && link == 14;
    }

    /**
     * the near picture's base distance for the turn askId: by the road into it when the map has told (byRoad), else as until 1.6.0001.
     * 1.6.4, as the engine (MakeRGTarget, GetConvRoadType): road type 0 and 1 both take the 1000 m table unless a slip road (B2: road type 1
     * with link type 4 or 6 was 300 m); a toll gate (b3 0x0c) 1000 m on any road, only the 500 m rule before it (B1: off a motorway it
     * was 300 m); the speed's k by the road all the same (wide). A rest area (B3) on a motorway: without the road into it yet, by the car's
     * own road as the 550 m goes (road type 0 and no slip road: 1050 m; until now 350 m until the map's answer at 650 m).
     */
    private static int base(boolean exp, boolean toll, boolean rest, long now) {
        cityOwn = false;
        byRoad = askId != 0 && tgtId == askId && now - tgtAt <= ANSWER_MS;
        if (byRoad) {
            // road type 1 only with a link type told (without it as until now: 350 m)
            wide = (tgtRoad == MOTORWAY || tgtRoad == CITY && tgtLink >= 0) && !slip(tgtRoad, tgtLink);
            if (tgtRoad == CITY && tgtLink >= 0 && tgtLink <= CITY_LINK) return D_CITY;
            if (toll || wide) return D_EXPRESSWAY;
            return D_GENERAL;
        }
        int b = city(now) ? D_CITY : exp || rest && restOwn(now) ? D_EXPRESSWAY : D_GENERAL;
        wide = b != D_GENERAL;
        return b;
    }

    /** 1.6.4 (B3): the car is on a motorway that is no slip road, by the map's last answer (ANSWER_MS) */
    private static boolean restOwn(long now) {
        return now - carRoadAt <= ANSWER_MS && carRoad == MOTORWAY && carLink >= 0 && !slip(carRoad, carLink);
    }
    /**
     * The stock's distance to the near picture grows with the car's speed above 40 km/h (CRGTargetList::UpdateRGTiming, DynamicTiming 1 in
     * the K7's road_guidance_config): n x k + 0.5 x n x (n - 1.9615) more, n = (km/h - 40) / 20, k = 38 by the motorway table and 20 by
     * the two others. 350 m is 370 m at 60 km/h and 390 m at 80; 1050 m is 1088 m, 1126 m and, at 100 km/h, 1166 m. Its bar counts
     * from the distance at which the picture came up (CJunctionViewGuidance::GetRemainDistRatio): nearD, of the kind nearBase, at nearV km/h.
     * Ten K7 stock drives: 46 of 56 near pictures began so (bars of 344 to 413 m, the longer ones at 80 km/h and more).
     */
    private static int nearD, nearBase, nearV;
    /** 0.4.0 (approval 235): the turn (its number and kind) whose picture keeps the distance it came up by */
    private static int nearKept = -1;
    /** whether nearV was the car's own speed (the map's answers) */
    private static boolean nearCar;
    /** a jump in the phone's distances must not count as a speed no car has there */
    private static final int SPEED_MOST = 140;

    static int grown(int base, boolean motorway, int kmh) {
        if (kmh <= 40) return base;
        double n = (Math.min(kmh, SPEED_MOST) - 40) / 20.0;
        return base + (int) Math.round(n * (motorway ? 38 : 20) + 0.5 * n * (n - 1.9615));
    }

    /**
     * The car's speed is not known in this app: it is worked out from the phone's own distances to the turn (Naver Map: about every
     * second, in metres below 1 km and in steps of 100 m above). The last distances that went down, back to PACE_MS before the newest and
     * at least one; counted up to now, so that it falls while the distance stands. 0: not known, the stock's distance for 40 km/h and less.
     */
    private static final int PACES = 6;
    private static final long PACE_MS = 6000L, PACE_LEAST_MS = 800L, PACE_OLD_MS = 15000L, PACE_KEPT_MS = 4000L;
    /** the last speed worked out: it stands for PACE_KEPT_MS while a new turn has too few distances of its own */
    private static int paceV;
    private static long paceVAt = Long.MIN_VALUE / 2;
    private static final long[] paceAt = new long[PACES];
    private static final int[] paceM = new int[PACES];
    private static int paces, paceKey = -1;
    /**
     * the oldest distance kept is the turn's first and one in steps of 100 m: it did not come as the step began, so the time to the
     * next step is too short for a speed (it would be too high)
     */
    private static boolean paceSoft;

    /** a distance of the turn's own; same: the turn goes on under a new number */
    private static void pace(int k, int remain, long now, boolean same) {
        if (same && paceKey >= 0) paceKey = k;
        if (k != paceKey || paces > 0 && (remain > paceM[paces - 1] || now < paceAt[paces - 1])) {
            paceKey = k;
            paces = 0;
            paceSoft = rough(remain);
        }
        if (paces > 0 && remain == paceM[paces - 1]) return;
        if (paces == PACES) {
            System.arraycopy(paceAt, 1, paceAt, 0, PACES - 1);
            System.arraycopy(paceM, 1, paceM, 0, PACES - 1);
            paces--;
            paceSoft = false;
        }
        paceAt[paces] = now;
        paceM[paces] = remain;
        paces++;
    }

    /**
     * 1.6.8 (approval 28, method 1 B): where the turn is, worked out more closely than Naver Map's distance tells it above 1 km, for epp/MapRead
     * to find an underpass or overpass fork before GuideFork.NEAR (650 m). Above 1 km Naver gives its distance rounded to 100 m (K7: 1,100 to
     * 1,000 at about 1,042 m, 26 times): the moment it steps down is the car at the middle of the two less about 8 m, and the time between
     * that step and the one before it gives the speed; only when both steps were of exactly 100 m. Below 1 km its distance is exact, and a
     * step is that distance passing a whole 100 m less 50. Each step is numbered (stepN, in the chain stepChain that the same turn under a new
     * number keeps): the map judges once a step and shows the picture only when two steps in a row found the same fork. Sent with the
     * question: est metres at estAt, estV cm/s, the step's time stepAt (both as their age when the question goes); est -1 none.
     */
    private static final int STEP = 100, STEP_LAG_M = 8, STEP_FAST_CMS = 4200;
    private static int stepKey = -1, stepRoute, stepVal, stepChain, stepN, stepDrop, stepDropBefore, stepFrom, stepTo;
    /** the chains are counted from a number of this start: after DiPO starts again the map must not take a chain for one it knew */
    private static int stepChains = (int) (System.nanoTime() >>> 24 & 0xfffffff);
    private static long stepAt = Long.MIN_VALUE / 2, stepBefore = Long.MIN_VALUE / 2;

    private static void step(int k, int remain, long now, boolean same) {
        int v = rough(remain) ? remain : (remain + STEP / 2) / STEP * STEP;
        if (same && stepKey >= 0 && stepRoute == routeNo) stepKey = k;
        if (k != stepKey || stepRoute != routeNo || v > stepVal + STEP) {
            // another turn, another route, or the distance up by more than a step: a chain of its own
            stepKey = k;
            stepRoute = routeNo;
            stepVal = v;
            stepChain = ++stepChains;
            if (stepChain == 0) stepChain = ++stepChains;
            stepN = stepDrop = stepDropBefore = 0;
            stepAt = stepBefore = Long.MIN_VALUE / 2;
            return;
        }
        if (v >= stepVal) return; // a metre or two back (an exact distance about a step's edge) is no step
        stepDropBefore = stepDrop;
        stepBefore = stepAt;
        stepDrop = stepVal - v;
        stepAt = now;
        stepFrom = stepVal;
        stepTo = v;
        stepVal = v;
        stepN++;
    }

    /** {est, estAt, estV, stepAt} for the turn k with the phone's distance remain at now; est -1: none */
    private static long[] estimate(int k, int remain, long now) {
        if (k != stepKey || stepRoute != routeNo || stepN == 0) return new long[] {-1, 0, 0, 0};
        long ms = stepAt - stepBefore;
        boolean clean = stepDrop == STEP && stepDropBefore == STEP && ms > 0;
        long cms = clean ? STEP * 100000L / ms : 0;
        if (!rough(remain)) {
            // the distance itself; the speed the car's own, else by the last two steps (the phone's distance that stood at 1 km while it
            // was rounded makes the speed by the distances too low for some seconds), else by the distances
            if (now >= carAt && now - carAt <= CAR_MS) cms = carV * 1000L / 36L;
            else if (!clean || cms > STEP_FAST_CMS) cms = Math.max(0, paced(k, now)) * 1000L / 36L;
            return new long[] {remain, now, cms, stepAt};
        }
        if (!clean) return new long[] {-1, 0, 0, stepAt};
        if (cms > STEP_FAST_CMS) return new long[] {-1, 0, 0, stepAt};
        return new long[] {(stepFrom + stepTo) / 2 - STEP_LAG_M, stepAt, cms, stepAt};
    }

    /**
     * 1.5.9.9: the car's speed as the map's answers bring it (MapRead.kmh: by the positions the navigation sends). While it is not older
     * than CAR_MS it goes before the one worked out from the phone's distances: that one is not known above 1 km, where a motorway
     * exit's near picture begins, and a jump of the phone's distance made it too high.
     */
    private static final long CAR_MS = 4000L;
    private static final int CAR_MOST = 250;
    private static int carV;
    private static long carAt = Long.MIN_VALUE / 2;
    /** whether the last speed() was the car's own */
    private static boolean byCar;

    static synchronized void car(int kmh, long now) {
        if (kmh < 0 || kmh > CAR_MOST) return;
        carV = kmh;
        carAt = now;
    }

    /** km/h: the car's own, else by the distances of the turn k, 0 when they do not tell */
    static int speed(int k, long now) {
        int v = paced(k, now);
        if (v < 0) v = now >= paceVAt && now - paceVAt <= PACE_KEPT_MS ? paceV : 0;
        else {
            paceV = v;
            paceVAt = now;
        }
        byCar = now >= carAt && now - carAt <= CAR_MS;
        return byCar ? Math.min(carV, SPEED_MOST) : v;
    }

    private static int paced(int k, long now) {
        int low = paceSoft ? 1 : 0;
        if (k != paceKey || paces - low < 2 || now - paceAt[paces - 1] > PACE_OLD_MS) return -1;
        int i = paces - 2;
        while (i > low && paceAt[paces - 1] - paceAt[i - 1] <= PACE_MS) i--;
        // two distances at nearly the same moment tell nothing: one more back
        while (i > low && paceAt[paces - 1] - paceAt[i] < PACE_LEAST_MS) i--;
        long ms = now - paceAt[i];
        if (paceAt[paces - 1] - paceAt[i] < PACE_LEAST_MS || ms <= 0) return -1;
        long v = (paceM[i] - paceM[paces - 1]) * 3600L / ms;
        return (int) Math.max(0, Math.min(SPEED_MOST, v));
    }
    /** the car's own road (type, link type) as the map's last answer had it, and the road into the turn tgtId is the question of */
    private static int carRoad = -1, carLink = -1, tgtId, tgtRoad = -1, tgtLink = -1;
    private static long carRoadAt = Long.MIN_VALUE / 2, tgtAt;

    static synchronized void road(int id, int type, int link, int troad, int tlink, long now) {
        if (type >= 0) {
            carRoad = type;
            carLink = link;
            carRoadAt = now;
        }
        if (id == 0 || troad < 0) return;
        // 1.8.2 (approval 121): while the old turn's last metres stand in (waitAsk) this is the road into the turn just passed, not into
        // the one ahead, whose bar would count from its base (280 m on a plain road: 40 after an urban expressway, 20 after a motorway,
        // for 70); as answer() does. epp/MapRead does not work it out for such a question either ("wait")
        if (waitAsk != 0 && current(id) == waitAsk) return;
        tgtId = current(id);
        tgtRoad = troad;
        tgtLink = tlink;
        tgtAt = now;
    }

    /**
     * Whether the turn askId lies at the end of an urban expressway's main carriageway: by the road into it when the map has told
     * (ANSWER_MS), else by the road the car is on (the first second of a turn, or no walk to it): the car's road is the same one
     * unless a slip road lies between, and then the near picture only comes a moment later.
     */
    private static boolean city(long now) {
        cityOwn = false;
        if (askId != 0 && tgtId == askId && now - tgtAt <= ANSWER_MS) return tgtRoad == CITY && tgtLink >= 0 && tgtLink <= CITY_LINK;
        cityOwn = now - carRoadAt <= ANSWER_MS && carRoad == CITY && carLink >= 0 && carLink <= CITY_LINK;
        return cityOwn;
    }

    private static int[] prev;
    /**
     * Naver Map names the route's very first turn (place 0) for 0.01 to 0.2 s when it sends its list again, then the right one: 17 times in six
     * drives, always back to the same turn (21 of 21 in ten drives, each with the same distance as before it). Held whatever its distance: a
     * false one with a new distance would show a wrong turn, a new route's first turn only comes ZERO_MS later. zeroAt: since when; the
     * picture before it stays meanwhile.
     */
    private static final long ZERO_MS = 500L;
    private static long zeroAt = -1;
    private static int sentBar = -2, sentTg;
    private static String logged = "";
    private static int loggedIndex = -1;
    /**
     * Before the car reaches the route Naver Map gives the first turn without any distance: nothing to show then, as the stock shows no turn
     * until the car is on the road. going: a distance came in this guidance; blank: the last turn was held back for it. The app keeps the
     * last guidance's distance (stale), which does not count.
     */
    private static boolean going;
    static boolean blank = true;
    /**
     * The compass stands in the middle of a guidance: the phone gave no distance of the new turn for FILL_MS, most often because the car left
     * the route. Then no name and no lanes either, as before the route (the stock's compass has none), and it stays until a distance of the
     * turn's own comes: the turns the phone names meanwhile are often of the route it is giving up (K7, 8 of 10 such waits were reroutes).
     */
    static boolean away;
    private static int seenM, staleM;
    private static String seenS = "", staleS = "";
    /** iAP2 route state: on the way to the route's start (Naver Map does not send it) */
    private static final int TO_ROUTE = 6;
    private static final long PUT_MS = 2000L, RESEND_MS = 3000L, TOLL_MS = 10000L;
    /** a turn that is no underpass or overpass is looked up in the map from about here on (the near picture starts at 350 m, at 550 m on some roads) */
    private static final int ASK_NEAR = 650;
    /** to the car's own navigation (epp/Stock there), which repeats the bar in its camera frame */
    public static final String ACTION = "epp.tbt.BAR", NAVI = "com.mnsoft.navi";

    /** the stock bar on the K7: 10 x floor(remain x 10 / D), 10..100 */
    static int barK7(int remain, int d) {
        int b = (int) ((long) KorSet.shift(remain) * 10L / d);
        return Math.max(1, Math.min(10, b)) * 10;
    }

    /** tells the navigation app the bar when it changed, and every 3 s */
    public static synchronized void send(Context c) {
        post(c, flagOn ? -1 : bar, tg); // 1.7.2.2: a late update under the flag (flagAgain) is no guidance
        ask(c);
        watchUsb(c);
        watchDir(c, System.nanoTime() / 1000000L);
        watchPos(c);
    }

    /**
     * 1.7.1 (approval 62; the record stays in the car and on the USB stick, and is never uploaded): the car's place on the record's lines of a scene (a new turn, a near picture coming up, a jump mark, approval
     * 57), six decimals. "at": the navigation's position as it broadcasts it anyway (NAVI_GPS_CHANGED, to any app; MapRead reads the same);
     * "on": the map engine's own place of the car on its road (map matching, epp/MapRead, only while its lookups run), each at most
     * POS_MS old.
     */
    static final String GPS = "com.hkmc.telematics.gis.action.NAVI_GPS_CHANGED", GPS_X = "com.hkmc.telematics.gis.extra.", POS = "epp.tbt.POS";
    private static final long POS_MS = 3000L;
    private static boolean posWatched;
    private static double navLat, navLon, onLat, onLon;
    private static long navAt = Long.MIN_VALUE / 2, onAt = Long.MIN_VALUE / 2;

    /**
     * Korea TBT 0.0.1 (approval 137): the place goes into the log only while the drive recorder is on (tbt_record=1; off without a line).
     * Read once, as the recorder itself does: a change counts after a restart. A test sets it
     */
    static Boolean places;

    static boolean places() {
        if (places == null) {
            boolean on = false;
            try {
                java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader("/data/nemesis/epp/settings"));
                try {
                    for (String l; (l = r.readLine()) != null;)
                        if (l.startsWith("tbt_record=")) {
                            on = "1".equals(l.substring(11).trim());
                            break;
                        }
                } finally {
                    r.close();
                }
            } catch (Throwable e) {
                // no file yet: off
            }
            places = Boolean.valueOf(on);
        }
        return places.booleanValue();
    }

    /** Korea TBT 0.0.1 (approval 134): the junction shapes K7 TBT 1.8.0 to 1.8.3 kept in this app's folder are places the car has been: they go */
    private static void forget(Context c) {
        try {
            for (String n : new String[] {"tbt-shapes", "tbt-shapes.new"}) new java.io.File(c.getFilesDir(), n).delete();
        } catch (Throwable e) {
            // not there
        }
    }

    private static void watchPos(Context c) {
        if (c == null || posWatched) return;
        posWatched = true;
        forget(c);
        try {
            // 0.4.0 (approval 131): also without the recorder: whether the car has passed the junction. It goes into the log only with it (at())
            c.registerReceiver(new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent i) {
                    nav(i.getDoubleExtra(GPS_X + "LAT", Double.NaN), i.getDoubleExtra(GPS_X + "LON", Double.NaN), i.getIntExtra(GPS_X + "HEADING", -1),
                            System.nanoTime() / 1000000L);
                }
            }, new IntentFilter(GPS));
            if (!places()) return;
            c.registerReceiver(new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent i) {
                    onRoad(i.getDoubleExtra("lat", Double.NaN), i.getDoubleExtra("lon", Double.NaN), System.nanoTime() / 1000000L);
                }
            }, new IntentFilter(POS));
        } catch (Throwable e) {
            // the record without places
        }
    }

    static synchronized void nav(double lat, double lon, int head, long now) {
        if (!(Math.abs(lat) <= 90) || !(Math.abs(lon) <= 180) || lat == 0 && lon == 0) return;
        navHead = head < 0 || head > 360 ? -1 : head % 360;
        if (navHead >= 0) {
            int gone = heads == HEADS ? 1 : 0;
            if (holding != 1) while (gone < heads && headAt[gone] < now - WAY_MS) gone++;
            else if (gone == 1) gone = 0; // the oldest one stays, the newest is written over
            for (int i = gone; i < heads; i++) {
                headV[i - gone] = headV[i];
                headAt[i - gone] = headAt[i];
            }
            heads = Math.min(heads - gone, HEADS - 1);
            headV[heads] = navHead;
            headAt[heads++] = now;
        }
        navLat = lat;
        navLon = lon;
        navAt = now;
    }

    static synchronized void onRoad(double lat, double lon, long now) {
        if (!(Math.abs(lat) <= 90) || !(Math.abs(lon) <= 180) || lat == 0 && lon == 0) return;
        onLat = lat;
        onLon = lon;
        onAt = now;
    }

    /** " at lat lon" and " on lat lon" when known, else "" */
    static String at(long now) {
        String s = "";
        if (!places()) return s;
        if (now >= navAt && now - navAt <= POS_MS) s += " at " + deg(navLat) + " " + deg(navLon);
        if (now >= onAt && now - onAt <= POS_MS) s += " on " + deg(onLat) + " " + deg(onLon);
        return s;
    }

    /** six decimals, about 0.1 m */
    static String deg(double d) {
        long u = Math.round(Math.abs(d) * 1000000.0);
        String f = String.valueOf(1000000L + u % 1000000L).substring(1);
        return (d < 0 ? "-" : "") + u / 1000000L + "." + f;
    }

    /**
     * The stock's compass while it guides without a distance (seen on the K7 before the route and between reroutes): its heading, no
     * distance, no bar. The heading is the one the car's own navigation sends the cluster all along (display 8, the same 7.5-degree steps):
     * epp/Stock there passes it on. busy 2: the glue sends no distance.
     * 1.6.5 (D1): display 8 (the engine's SetNonDestOffRoute: north compass, no route), not 2. The engine's display 2 (SetDestOffRoute, off
     * the route) points to the route's last point (GetDirectioOfDirtoDest), which the phone does not give; until 1.6.4 the heading stood in it.
     */
    static final int COMPASS = 8, COMPASS_BUSY = 2;
    /** iAP2 maneuver type 11: start the route */
    static final int START_ROUTE = 11;
    public static final String DIR = "epp.tbt.DIR", DIR_ASK = "epp.tbt.DIRQ";
    private static final long DIR_ASK_MS = 3000L;
    /** the car's heading in 7.5-degree steps, -1 none yet */
    static volatile int heading = -1;
    private static boolean dirWatched;
    private static long dirAskedAt = -DIR_ASK_MS;

    static synchronized void heading(int dir) {
        if (dir >= 0 && dir < 48) heading = dir;
    }

    private static void watchDir(Context c, long now) {
        if (c == null) return;
        try {
            if (!dirWatched) {
                dirWatched = true;
                c.registerReceiver(new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context c, Intent i) {
                        heading(i.getIntExtra("dir", -1));
                    }
                }, new IntentFilter(DIR));
                // 1.0.99 (approval 297): the car's own lanes ahead, from the same place
                c.registerReceiver(new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context c, Intent i) {
                        carLanes(i.getIntExtra("n", 0), i.getIntExtra("m", -1), System.nanoTime() / 1000000L);
                    }
                }, new IntentFilter(CAR_LANES));
            }
            // none yet: the car's navigation sends it again (it sends only changes)
            if (heading >= 0 || now - dirAskedAt < DIR_ASK_MS) return;
            dirAskedAt = now;
            Intent i = new Intent(DIR_ASK);
            i.setPackage(NAVI);
            c.sendBroadcast(i);
        } catch (Throwable e) {
            // no compass: the turn goes on as before
        }
    }

    // the junction ahead from the car's own map (epp/MapRead in the navigation app): the question, the last answer
    public static final String ASK = "epp.tbt.MAP", ANSWER = "epp.tbt.MAPR";
    private static final long ANSWER_MS = 5000L;
    /**
     * 1.1.3 (approval 346) an underpass's or overpass's picture read ahead of the turn stands so long for the map's own answer: the map keeps silent for up to 8 s
     * after a turn while its place is still on the old road (MapRead.OLD_MS), and one lookup more. aheadId: the turn it stands for, until its own answer
     */
    private static final long AHEAD_MS = 9000L;
    private static int aheadId;
    private static boolean listening;
    private static int askId, askType, askJunction, askExit, askM, askLimit;
    /** 1.6.4 (A2): the turn first asked about as askSince, at askSinceAt: the picture by the lanes waits ANSWER_MS for the map's answer */
    private static int askSince;
    /** 1.1.0 (approval 318): the turn whose underpass, overpass or exit the car's map told while it was the next one: the package's map is not asked for it */
    private static int knownId;
    private static long askSinceAt = Long.MIN_VALUE / 2;
    private static boolean askHas;
    /** 1.6.8 (approval 28): estimate() of the turn asked about, its step and chain (step()) */
    private static int askEst = -1, askEstV, askStep, askChain;
    private static long askEstAt, askStepAt;
    private static int mapId, mapType, mapRoads, mapDir;
    private static long mapAt;

    /** 1.0.3 (approval 287): the phone is there: the navigation prepares its map reader (epp/MapRead) and answers the first question sooner. Called when the
     *  iAP2 link is up (epp/KorOne.connected) */
    static void ready() {
        try {
            Context c = com.daudio.app.dipo.service.DipoService.bC();
            if (c == null || "0".equals(KorSet.value("tbt"))) return;
            Intent i = new Intent(ASK);
            i.setPackage(NAVI);
            i.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
            i.putExtra("ready", true);
            c.sendBroadcast(i);
        } catch (Throwable e) {
            // the first question does it
        }
    }

    private static void ask(Context c) {
        if (askId == 0 || c == null) return;
        try {
            if (!listening) {
                listening = true;
                c.registerReceiver(new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context c, Intent i) {
                        synchronized (KorTbt.class) {
                            answer(i.getIntExtra("id", 0), i.getIntExtra("type", 0), i.getIntExtra("roads", 0), i.getIntExtra("dir", 0),
                                    System.nanoTime() / 1000000L);
                            enter(i.getIntExtra("id", 0), i.getIntExtra("far", 0), System.nanoTime() / 1000000L);
                            next(i.getIntExtra("nid", 0), i.getIntExtra("ntype", 0), i.getIntExtra("ndir", 0), i.getIntExtra("nfar", 0),
                                    i.getIntExtra("nroad", -1), i.getIntExtra("nlink", -1), i.getIntExtra("nroads", 0), System.nanoTime() / 1000000L);
                            both(i.getIntExtra("nid", 0), i.getIntExtra("nboth", 0));
                            third(i.getIntExtra("tid", 0), i.getIntExtra("ttype", 0), i.getIntExtra("tdir", 0), i.getIntExtra("tfar", 0),
                                    System.nanoTime() / 1000000L);
                            big(i.getIntExtra("id", 0), i.getIntExtra("big", 0), i.getIntExtra("arrow", 0));
                            road(i.getIntExtra("id", 0), i.getIntExtra("road", -1), i.getIntExtra("link", -1), i.getIntExtra("troad", -1),
                                    i.getIntExtra("tlink", -1), System.nanoTime() / 1000000L);
                            car(i.getIntExtra("kmh", -1), System.nanoTime() / 1000000L);
                            node(i.getIntExtra("node", 0), i.getDoubleExtra("nlat", Double.NaN), i.getDoubleExtra("nlon", Double.NaN));
                        }
                        redraw();
                    }
                }, new IntentFilter(ANSWER));
            }
            Intent i = new Intent(ASK);
            i.setPackage(NAVI);
            i.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
            i.putExtra("id", askId);
            i.putExtra("type", askType);
            i.putExtra("junction", askJunction);
            i.putExtra("exit", askExit);
            i.putExtra("has", askHas);
            i.putExtra("m", askM);
            i.putExtra("limit", askLimit);
            i.putExtra("early", askEarly);
            i.putExtra("known", knownId != 0 && knownId == askId);
            i.putExtra("wait", waitAsk != 0 && askId == waitAsk);
            // the times as their age now (ms): the map's lookup counts them back from when the question came
            long t = System.nanoTime() / 1000000L;
            i.putExtra("est", askEst);
            i.putExtra("estage", (int) Math.max(0, Math.min(600000L, t - askEstAt)));
            i.putExtra("estv", askEstV);
            i.putExtra("stepage", (int) Math.max(0, Math.min(600000L, t - askStepAt)));
            i.putExtra("step", askStep);
            i.putExtra("chain", askChain);
            // 1.1.3 (approval 347) not for the record alone: MapRead.passed() goes by the route, and by the phone's metres between the turns, too
            i.putExtra("route", routeNo + 1);
            i.putExtra("reroutes", reroutes);
            i.putExtra("btw", Math.max(0, betweenM));
            // 1.3.2 beta (approvals 396, 397): what tells two junctions close together apart: the phone's name of the road taken, and its next guidance
            if (askType != ROAD_ONLY && jRoad.length() > 0) i.putExtra("name", jRoad);
            if (nextOf == jKey && nextDist > 0 && nextPlain && nextSide == 0 && nextJunction == 0 && enters(nextType)) {
                i.putExtra("ctype", nextType);
                i.putExtra("cm", nextDist);
            }
            // 0.3.0 (approval 216), for the drive record alone: where in the route's list
            if (places()) {
                i.putExtra("place", jKey);
                // 1.1.1 (approval 328): a roundabout ahead (6: Kakao Navi's, without its way out; 28 to 46: Naver Map's), and the phone's next two
                // turns: the map tries to tell its way out, for the drive record alone (epp/MapRead.ring); no answer comes back
                if (jType == 6 || jType >= 28 && jType <= 46) {
                    i.putExtra("ring", jType);
                    boolean one = nextOf == jKey && nextType > 0 && nextDist > 0;
                    i.putExtra("rtype1", one ? nextType : 0);
                    i.putExtra("rm1", one ? nextDist : 0);
                    boolean two = one && thirdOf == jKey && thirdType > 0 && thirdDist > 0;
                    i.putExtra("rtype2", two ? thirdType : 0);
                    i.putExtra("rm2", two ? thirdDist : 0);
                }
            }
            if (pId != 0) {
                i.putExtra("nid", pId);
                i.putExtra("ntype", pAsk);
                i.putExtra("nexit", pExit);
                i.putExtra("nhas", pHas);
                if (pJunction != 0) i.putExtra("njunc", pJunction);
                i.putExtra("nm", pDist);
                if (tId != 0) {
                    i.putExtra("tid", tId);
                    i.putExtra("ttype", tAsk);
                    i.putExtra("texit", tExit);
                    i.putExtra("thas", tHas);
                    i.putExtra("tm", tDist);
                }
            }
            c.sendBroadcast(i);
        } catch (Throwable e) {
            // the phone's own picture stays
        }
    }

    /**
     * Naver Map gives the turn ahead a new place in its list on the way (K7: at 1 km, at about 200 m). The map's picture went for 1.6 to
     * 4.9 s then, the enlarged one with it (seven times in thirteen drives), as the new place is a new question to the map. The same turn:
     * the same kind and words, on the way to it (more than LAST_M left), and what the phone gives as the new one's distance from the turn
     * before is what was left to the old one or more (CARRY_M at most less; 1.6.0001: also more, when Naver Map sends its list again it
     * gives the distance from the turn before as it was then: on the K7 1200 m for 704 m left, and the enlarged picture went for
     * about 3 s). It goes on as the one before: the phone's distance is its own at
     * once, the near picture stays up, and the map's last answer stands for the new question until its own comes, ANSWER_MS at most.
     * The picture by the lanes (KorFork) is worked out anew for the new number.
     * 1.6.9 (approval 33): the map's picture (and a way-in picture) carried so stands until the map gives a real answer to the new
     * question or the turn ends, not ANSWER_MS only: "none" does not take it back. On the K7, renumbered at 238 m, the map found
     * the fork again only in turns with "no fork" (confirming-node / no-match), the carried 46 ran out after 5 s and 13 showed from 143 m.
     * 1.6.9 (approval 38): so only for an underpass or overpass picture (43 to 46) and its enlarged picture; any other answer (a junction,
     * a motorway exit, a way-in picture) runs out after ANSWER_MS as until 1.6.8 (K7: a junction's streets stood to the end).
     * 1.7.4.1 (approval 86; takes 38 back for a plain junction): a junction's shape (NEAR_TURN: the arrow's angle
     * and its side streets) stands like an underpass's, until the map's real answer to the new number or the turn's end. On the K7,
     * the car standing 69 m before a left turn: renumbered, the map answered the new number only once the car moved again, and the arrow
     * read from the map (225 degrees) was the phone's plain left (270) for 24 s. A motorway exit and a way-in picture: ANSWER_MS as before.
     */
    private static final int CARRY_M = 60;
    private static int cKey = -1, cSide, cJunction, cExit, cRemain;
    private static String cText;
    private static boolean cMine;
    /** 1.2.1 (approval 371): the distance that stood in for the turn's own at its last update (0: its own, or none) */
    private static int cFill;
    /** the question that goes on (carriedFrom) as carried since carriedAt; open: the map has not answered the new one yet */
    private static int carried, carriedFrom;
    private static long carriedAt;
    private static boolean carryOpen;
    /** 1.6.9 (approvals 33, 38): the map's underpass or overpass picture carried to the new number, no real answer to it yet;
     *  1.7.4.1 (approval 86): or its junction shape */
    private static boolean mapCarry;

    private static int id(int k, int junction, int exit) {
        return ((k * 31 + junction) * 31 + exit + routeNo * 1000003) * 2 + 1;
    }

    /** an answer to the question before the turn's new number is one to the new */
    private static int current(int id) {
        return id != 0 && id == carriedFrom && carried != 0 && lastAt - carriedAt <= ANSWER_MS ? carried : id;
    }

    private static void carry(int from, int to, long now) {
        // 1.6.9 (approval 33): a picture already carried and not answered yet goes on also over a second renumber
        boolean mapOn = mapCarry && from == carried;
        carried = carriedFrom = 0;
        carryOpen = mapCarry = false;
        if (from == 0 || to == 0 || from == to) return;
        boolean had = false;
        // 1.7.3 (approval 82): a junction's shape read ahead and still held goes on under the new number too
        boolean pre = preHold != 0 && preHold == from && mapId == from;
        if (preHold == from) preHold = pre ? to : 0;
        // 1.8.2 (approval 122): a junction's shape whatever its age, as fromMap() shows it since 1.7.8 (approval 102): the map silent for more
        // than ANSWER_MS and then a new number of the phone's took it away
        if (mapId == from && (now - mapAt <= ANSWER_MS || mapOn || pre || mapType == NEAR_TURN)) {
            mapId = to;
            mapAt = now;
            mapCarry = mapType >= 43 && mapType <= 46 || mapType == NEAR_TURN; // 1.7.4.1 (approval 86): a junction's shape too
            had = true;
        }
        if (bigId == from) {
            bigId = to;
            had = true;
        }
        if (upId == from) upId = to;
        if (knownId == from) knownId = to;
        if (nodeId == from) nodeId = to;
        if (tgtId == from) tgtId = to;
        if (entId == from) entId = to;
        if (gaId == from) gaId = to; // 1.7.0 (approval 44)
        if (aheadId == from) aheadId = to;
        if (!had) return;
        carried = to;
        carriedFrom = from;
        carriedAt = now;
        carryOpen = true;
    }

    /**
     * keeps the last real answer; "none" does not take it back, it runs out after ANSWER_MS or with the turn.
     * 1.7.0 (approval 43): only an answer about the turn asked about now (askId; the same turn under a new number counts as it, current())
     * is taken. A late one about the turn before must not put its number in place (K7: the turn before's answer came
     * 0.05 s after the answer from before had been put in for the new turn, which was lost: the phone's 66 for 27 s in place of 84).
     */
    static synchronized void answer(int id, int type, int roads, int dir, long now) {
        if (id == 0 || type == 0) return;
        if (type != NEAR_TURN && type != 17 && type != 18 && type != 32 && (type < 43 || type > 46)) return;
        if ((roads & ~0x7fff) != 0 || dir < 0 || dir > 47) return;
        if (askId == 0 || current(id) != askId) return;
        // 1.7.1 (approval 59): asked only for the car's speed (MapRead.kmh, car()) while the old turn's last metres stand in
        if (waitAsk != 0 && current(id) == waitAsk) return;
        if (id == carried) carryOpen = mapCarry = false;
        // 1.7.0 (approval 44): the turn's own answer: the far picture of the answer from before is no longer held
        if (current(id) == gaId) gaId = 0;
        // 1.7.3 (approval 82): the turn's own answer takes the place of the shape read ahead; both in the record, and whether they agree
        if (preHold != 0 && current(id) == preHold) {
            if (mapId == preHold) Log.i("EPP-TBT", "ahead shape " + mapType + " streets " + mapRoads + " dir " + mapDir + ", own " + type + " streets " + roads + " dir " + dir
                    + ", same " + (type == mapType && roads == mapRoads && dir == mapDir ? 1 : 0) + " after " + (now - preAt) + " ms");
            preHold = 0;
        }
        aheadId = 0;
        mapId = current(id);
        mapType = type;
        mapRoads = roads;
        mapDir = dir;
        mapAt = now;
    }

    /**
     * 1.0.99 (approval 303): the map's answer has changed the shape of the turn whose near picture is up: the app draws it now, by the phone's
     * last distance, not with the phone's next one (0.1 to 0.9 s later; Android Auto does so since 1.0.3, approval 286). Once for each answer;
     * not while another turn's picture stays (hold). The turn's number for e/u.redraw, -1 none
     */
    private static int newsId, newsPic;

    static synchronized int news() {
        if (routeState != 1 || busy != 0 || bar <= 0 || blank || away || flagOn || holding == 1 || !cMine || prev == null || askId == 0 || mapId != askId
                || cKey != jKey * 64 + jType)
            return -1;
        if (prev[0] == mapType && prev[1] == mapRoads && prev[2] == mapDir) return -1;
        int pic = (mapType * 64 + mapDir) * 32768 + mapRoads;
        if (newsId == askId && newsPic == pic) return -1;
        newsId = askId;
        newsPic = pic;
        return jKey;
    }

    /**
     * The phone's updates come on a thread of the app's own (e/b's handler thread, which calls e/u.c and e/u.d); the map's answers on the main
     * thread. The redraw goes to the phone's thread, behind any update that is being worked off, and is asked for outside this class's lock:
     * e/u.redraw comes back in through turn()
     */
    private static Looper phoneLooper;
    private static Handler phone;
    private static final Runnable REDRAW = new Runnable() {
        @Override
        public void run() {
            try {
                int index = news();
                if (index < 0) return;
                Log.i("EPP-TBT", "turn " + index + ": drawn with the map's answer");
                com.daudio.app.dipo.e.u.redraw(index);
            } catch (Throwable e) {
                KorErr.log("the redraw with the map's answer", e);
            }
        }
    };

    /** from turn(): the thread it comes on is the phone's */
    static synchronized void thread() {
        Looper l = Looper.myLooper();
        if (l != null && l != phoneLooper) {
            phoneLooper = l;
            phone = new Handler(l);
        }
    }

    /** after the map's answer was taken in (not under this class's lock) */
    static void redraw() {
        Handler h;
        synchronized (KorTbt.class) {
            h = routeState == 1 && askId != 0 && mapId == askId ? phone : null;
        }
        if (h != null) h.post(REDRAW);
    }

    /**
     * A plain turn that leads onto a motorway or urban expressway: the stock shows its far picture of the way in (160 straight on, 161 to
     * the right, 162 to the left; K7 stock drives: 161 at four such turns, the near picture an ordinary turn's). It goes by the code its
     * map keeps for the way the turn takes (GetTurnIconIdByCode, icons 23 to 25), which epp/MapRead reads at that junction. Naver Map
     * says only "turn right" there. The answer is repeated while the map has it and runs out ANSWER_MS after the last one.
     */
    private static int entId, entFar;
    private static long entAt;

    static synchronized void enter(int id, int far, long now) {
        if (id == 0 || far < 160 || far > 162) return;
        entId = current(id);
        entFar = far;
        entAt = now;
    }

    /** the phone's turns that can be such a way in: left and right, slight and sharp ones */
    static boolean enters(int type) {
        return type == 1 || type == 2 || type == 20 || type == 21 || type == 47 || type == 48;
    }

    /**
     * The turn after this one is asked of the map ahead of time, from the way this turn takes (epp/MapRead: only where the map has that
     * way): the phone gives it with every turn, and what it is from the turn before (K7: 46 of 46 turns began with the two after
     * them known). So the HUD list has its far picture as the stock's has (161, 91, 84 in a row there), and when it becomes the turn
     * ahead its picture is there at once, not 1 to 3 s later. Only what the stock's codes give: an underpass or overpass, a motorway exit,
     * the way onto a motorway. p...: the question; pa...: the last answer and what it was about, ANSWER_MS long.
     */
    private static int nextSide, nextJunction, nextExit, nextOf = -1;
    private static boolean nextPlain;
    /** the road's name is the same while the turn is the next one and when it is the turn ahead; the instruction is not (Naver Map: the distance in its place) */
    private static String nextRoad = "";
    private static int pId, pAsk, pType, pExit, pDist, pJunction, paJunction;
    private static boolean pHas;
    private static String pText = "";
    private static int paId, paNear, paDir, paFar, paType, paExit, paDist, paRoad = -1, paLink = -1;
    private static String paText = "";
    private static long paAt;
    /**
     * 1.7.0 (approval 44): an underpass's or overpass's answer about the next turn (43 to 46) does not run out after ANSWER_MS: before the
     * turn comes up (paKept) while the phone's next row is the same turn (kind, words, distance from this turn paOf), after it comes up
     * its far picture (gaFar, for the turn gaId) until the map answers that turn itself or the turn ends. The near picture (46 and the
     * like), the bar and the enlarged picture still need the map's own answer (ANSWER_MS from the answer from before as until 1.6.9).
     * On the K7 the car's lookups once failed for 40 s after 91 from the answer from before: the phone's 71 stood for 34 s.
     */
    private static boolean paKept;
    private static int paOf = -1, gaId, gaFar;
    /**
     * 1.5.9.11: the turn after the next one, in the same way (t...: the question, ta...: the last answer), for the third row of the HUD
     * list: the stock's list has the far picture of a way onto a motorway, of an underpass and the like in every row (K7 stock:
     * 161 in the third, then the second, then ahead). The map looks it up only where it has the next turn. third...: what the phone
     * gave of that turn with this one (thirdOf).
     */
    private static int thirdType = -1, thirdExit, thirdDist = -1, thirdOf = -1;
    private static boolean thirdPlain;
    private static String thirdRoad = "";
    private static int tId, tAsk, tType, tExit, tDist;
    private static boolean tHas;
    private static String tText = "";
    private static int taId, taFar, taType, taExit, taDist;
    private static String taText = "";
    private static long taAt;
    /** the turn (key) that came up as the one the last answer was about, until its first distance of its own; -1 none */
    private static int paKey = -1;
    private static final int PASSED_M = 100;

    /** 1.6.9 (approval 37): this close to the turn ahead, the next one is asked about when it alone is within ASK_FAR (epp/MapRead too) */
    private static final int NEXT_NEAR = 200;

    /** the question about the next turn that goes with this turn's, or none (pId 0) */
    private static void askNext(int remain) {
        pId = tId = 0;
        // 1.6.9 (approval 37): also with the next turn alone within ASK_FAR once this one is within NEXT_NEAR (K7: 1200 m
        // after a turn, not asked before, the phone's 71 for 2.9 s). 1.7.0 (approval 45): a next turn that can be an underpass or overpass
        // fork (gradeFork) alone within ASK_GRADE (K7: the next keep left 1,900 m on, the phone's 71 for 2.8 s); beyond
        // ASK_FAR the map answers as for the turn ahead (approval 36: the stock's coded way in only, one coded fork)
        // 1.3.3 beta (approval 402): a roundabout with the phone's own way out (Naver Map) too: its ways out by the map
        boolean ring = nextJunction == 1 && nextType >= 28 && nextType <= 46 && nextDist <= AHEAD_TURN_M;
        if (nextOf != jKey || nextType < 0 || !nextPlain || nextSide != 0 || nextJunction != 0 && !ring || nextDist <= 0
                || remain + nextDist > ASK_FAR && !(comboOf == jKey && comboFork != 0 && mapId == askId && (mapType == EXIT_RIGHT || mapType == EXIT_LEFT))
                        && !(remain <= NEXT_NEAR && nextDist <= (gradeFork(nextType) ? ASK_GRADE : ASK_FAR))) return;
        if (!ring && !(mayBeGrade(nextType) || motorway(nextType) || enters(nextType))) return;
        int[] q = question(nextType, 0, nextJunction, nextExit);
        if (q == null) return;
        pAsk = q[0];
        pHas = q[1] == 1;
        pType = nextType;
        pExit = nextExit;
        pJunction = nextJunction;
        pDist = nextDist;
        pText = nextRoad;
        // 1.7.5 (approval 88): a plain turn's shape is read anew for every turn ahead (K7: another junction's, the same kinds and metres)
        int id = (((nextType * 31 + nextExit) * 31 + nextDist) * 31 + jType + (ring || enters(nextType) ? jKey * 65599 : 0) + routeNo * 1000003) * 2;
        pId = id == 0 ? 2 : id;
        if (ring) return;
        // and the one after it, of the same kinds, within the same distance in all
        if (thirdOf != jKey || thirdType < 0 || !thirdPlain || thirdDist <= 0 || remain + nextDist + thirdDist > ASK_FAR) return;
        if (!(mayBeGrade(thirdType) || motorway(thirdType) || enters(thirdType))) return;
        q = question(thirdType, 0, 0, thirdExit);
        if (q == null) return;
        tAsk = q[0];
        tHas = q[1] == 1;
        tType = thirdType;
        tExit = thirdExit;
        tDist = thirdDist;
        tText = thirdRoad;
        id = ((((thirdType * 31 + thirdExit) * 31 + thirdDist) * 31 + nextType) * 31 + nextDist + jType + routeNo * 1000003) * 2;
        tId = id == 0 ? 2 : id;
    }

    /**
     * 1.7.3 (approval 82): a plain left or right turn that follows the turn ahead within AHEAD_TURN_M: the map reads
     * its junction ahead too (epp/MapRead.shape, from the way the turn ahead takes, the same junction in two lookups), near 13 with its
     * side streets (paRoads) and direction. The turn's near picture then has that shape from the start (until 1.7.2.2 the phone's plain
     * shape first, the map's 1 to 3 s later: on the K7 37 of 67 near pictures changed after they came up). It stands until the
     * turn's own answer comes or the turn ends, not ANSWER_MS only (preHold: the turn it is held for, since preAt), also when Naver Map
     * gives the turn a new number (carry). A way onto a motorway found for the same turn (160 to 162) comes first: the shape does not
     * take its place while it stands.
     */
    static final int AHEAD_TURN_M = 600;
    private static int paRoads, preHold;
    private static long preAt;

    /** the map's answer about the next turn: near display and direction of an underpass, overpass or exit, or the far picture of a way in */
    static synchronized void next(int nid, int near, int dir, int far, int road, int link, long now) {
        next(nid, near, dir, far, road, link, 0, now);
    }

    static synchronized void next(int nid, int near, int dir, int far, int road, int link, int roads, long now) {
        if (nid == 0 || nid != pId) return;
        boolean grade = gradePic(near), ramp = near == 17 || near == 18, in = far >= 160 && far <= 162;
        // 1.7.3 (approval 82): a plain turn's junction read ahead
        boolean junc = !in && near == NEAR_TURN && enters(pType) && pDist <= AHEAD_TURN_M && roads > 0 && (roads & ~0x7fff) == 0;
        boolean round = near == 32 && pJunction == 1 && roads > 0 && (roads & ~0x7fff) == 0;
        if (pJunction == 1 && !round) return;
        junc |= round;
        // "none" does not take the last one back: it runs out
        if (!grade && !ramp && !in && !junc || dir < 0 || dir > 47) return;
        if (in && !enters(pType) || (grade || ramp) && enters(pType)) return;
        // the way onto a motorway found for this same turn stands: the shape does not take its far picture away
        if (junc && paId == nid && paNear == 0 && paFar >= 160 && paFar <= 162 && now - paAt <= ANSWER_MS) return;
        if (junc && !(paId == nid && paNear == near && paRoads == roads && paDir == dir))
            Log.i("EPP-TBT", "next turn " + pType + "+" + pDist + ": shape ahead " + near + " streets " + roads + " dir " + dir);
        paId = nid;
        paNear = grade || ramp || junc ? near : 0;
        paRoads = junc ? roads : 0;
        paDir = dir;
        paFar = grade || ramp ? farBy(near, dir) : junc ? 0 : far;
        paType = pType;
        paExit = pExit;
        paJunction = pJunction;
        paDist = pDist;
        paText = pText;
        paAt = now;
        paKept = grade && farBy(near, dir) != 0 || junc;
        paOf = jKey;
        // the road into it, where the map found its fork: the distance of its near picture is known as it comes up
        paRoad = road;
        paLink = link;
    }

    /** the map's answer about the turn after the next one: as next(), only its far picture is used */
    static synchronized void third(int tid, int near, int dir, int far, long now) {
        if (tid == 0 || tid != tId) return;
        boolean grade = gradePic(near), ramp = near == 17 || near == 18, in = far >= 160 && far <= 162;
        if (!grade && !ramp && !in || dir < 0 || dir > 47) return;
        if (in && !enters(tType) || (grade || ramp) && enters(tType)) return;
        taId = tid;
        taFar = grade || ramp ? farBy(near, dir) : far;
        taType = tType;
        taExit = tExit;
        taDist = tDist;
        taText = tText;
        taAt = now;
    }

    /** whether the last answer about a third turn is about this one (now the third, or the next: it was asked about one turn earlier) */
    private static boolean askedThird(int type, int side, int junction, int exit, String road, long now) {
        return taId != 0 && now - taAt <= ANSWER_MS && type == taType && side == 0 && junction == 0 && exit == taExit && road.equals(taText);
    }

    /** whether the last answer about a next turn is about this one */
    private static boolean asked(int type, int side, int junction, int exit, String road, long now) {
        return paId != 0 && (now - paAt <= ANSWER_MS || paKept) && type == paType && side == 0 && junction == paJunction && exit == paExit && (road.equals(paText) || metres(paText));
    }

    /** the phone's words of a turn further on are only its distance (Kakao Navi: 291m) */
    private static boolean metres(String t) {
        return t.matches("[0-9]+([.][0-9]+)? ?k?m");
    }

    /** the far picture of the map's near display: underpass and overpass by their side, a motorway exit; 0 for an ordinary junction */
    private static int farBy(int near, int dir) {
        boolean left = dir == 36;
        switch (near) {
            case 43: return left ? 82 : 87;
            case 44: return left ? 88 : 81;
            case 45: return left ? 85 : 90;
            case 46: return left ? 91 : 84;
            case 17: return 164;
            case 18: return 165;
            default: return 0;
        }
    }

    // the stock's enlarged picture of this fork, from the same map: its number and its arrow's
    private static int bigId, bigRoad, bigArrow, upRoad, upArrow;
    private static boolean bigMay, bigNone;
    private static int upId, nearNow;
    /** the turn shown came once more, at 0 m (turned): everything stays as it is for this update */
    private static boolean still;

    static synchronized void big(int id, int road, int arrow) {
        if (id == 0) return;
        boolean ok = road > 0 && road < 20000 && arrow > 0 && arrow < 65535;
        if (id == carried && (ok || road == -1)) carryOpen = false;
        id = current(id);
        // the turn goes on under a new number and the map has not found it again yet: its last picture stands meanwhile
        // 1.6.9 (approvals 33, 38): an underpass's or overpass's until the map answers the new number or the turn ends, else ANSWER_MS
        // (1.7.4.1, approval 86: a junction's too, with its shape)
        if (!ok && road != -1 && id == carried && id == bigId && carryOpen && (mapCarry || lastAt - carriedAt <= ANSWER_MS)) return;
        bigId = id;
        bigNone = road == -1;
        bigRoad = ok ? road : 0;
        bigArrow = ok ? arrow : 0;
    }

    /**
     * As the stock: sent once as the near picture comes up, taken away with the next turn (0, 65535). While it is up the road's name stands
     * alone. True while it is up.
     */
    private static boolean enlarged(NavigationCluster c) {
        if (held || still) return upRoad != 0; // turn() repeated its last picture for one update
        // once up at a motorway exit it stays with the exit's near picture, also when the map stops answering
        boolean stays = upRoad != 0 && upId == askId && (nearNow >= EXIT_RIGHT && nearNow <= COMBO_LEFT); // 1.6.5: 19, 20 too
        boolean show = c != null && routeState == 1 && on && (bigMay || stays) && bigRoad != 0 && bigId == askId && askId != 0 && !picturesOff();
        if (show && (upRoad != bigRoad || upArrow != bigArrow)) {
            c.updateCluDataNew_14(bigRoad, bigArrow, NO_PICTURE, 0, 0);
            forkRoad = forkArrow = 0; // the picture by the lanes, if it was up, is replaced by this
            upRoad = bigRoad;
            upArrow = bigArrow;
            upId = askId;
            Log.i("EPP-TBT", "big " + bigRoad + " " + bigArrow + " up at " + jRemain);
        } else if (!show)
            lower();
        return show;
    }

    private static void lower() {
        if (upRoad == 0 || cluster == null) return;
        upRoad = upArrow = 0;
        try {
            cluster.updateCluDataNew_14(0, NO_PICTURE, NO_PICTURE, 0, 0);
            Log.i("EPP-TBT", "big down");
        } catch (Throwable e) {
            // nothing more to do
        }
    }

    /**
     * whether the map may be asked about this turn, as {type, has an exit angle}, or null. The phone's own words for an
     * underpass, overpass or toll gate and its motorway exits to a side stand as they are.
     */
    private static int[] question(int type, int side, int junction, int exit) {
        if (side != 0) return null;
        boolean has = exit != 0;
        if (junction == 1) return has || type == 0 || type >= 28 && type <= 46 ? new int[] {type, 1} : null; // 1.2.2 (approval 358): straight on round it (0) too
        if (junction != 0) return null;
        switch (type) {
            case 0: case 3: case 5: return new int[] {3, has ? 1 : 0};
            case 1: case 2: case 13: case 14: case 20: case 21: case 47: case 48: case 49: case 50: return new int[] {type, has ? 1 : 0};
            case 8: case 22: case 23: case 51: case 52: case 53: return new int[] {type, has ? 1 : 0};
            default: return null;
        }
    }

    /** a question about the kind of road alone, for turns that need no other */
    private static final int ROAD_ONLY = 63;

    /** turns that can be an underpass or overpass: asked about from farther away, as the stock shows its far picture early */
    private static final int ASK_FAR = 1200;
    /**
     * 1.6.9 (approval 36): a turn that can be an underpass or overpass fork is asked about from as far as this. Beyond ASK_FAR the map
     * answers only the way into an underpass or overpass by the stock's own code (epp/GuideFork.FAR_CODE). The stock shows that picture
     * as soon as the turn comes up (K7 stock drives: 7 of 7, at 700 m to 2.4 km). 1.7.1 (approval 56): 5000 m (until 1.7.0 3000 m: on the
     * K7, with a keep left 4,000 m ahead, the phone's 71 for 57 s, the map's 91 came from 3,000 m). With it the next turn asked
     * about ahead (approval 45, askNext) and the map's own limit (epp/GuideFork.FAR_CODE_MAX). 1.7.1.1 (approval 63):
     * also a plain turn's way onto a motorway (approval 42; 1.7.1 kept it at 3000 m)
     */
    private static final int ASK_GRADE = 5000;

    /** a motorway exit, by the stock's own code of it */
    private static boolean ramp(int[] map) {
        return map != null && (map[0] == 17 || map[0] == 18);
    }

    private static boolean grade(int[] map) {
        return map != null && map[0] >= 43 && map[0] <= 46;
    }

    /** 1.6.9 (approval 36): the phone's kinds that epp/GuideFork looks at as an underpass or overpass fork (GuideFork.grade) */
    private static boolean gradeFork(int type) {
        return type == 3 || type == 13 || type == 14 || type == 49 || type == 50 || type == 52 || type == 53;
    }

    /** the phone's kinds that go straight on (0 none told, 3, 5) */
    private static boolean ahead(int type) {
        return type == 0 || type == 3 || type == 5;
    }

    /** an underpass's or overpass's near picture (43 to 46) */
    private static boolean gradePic(int p) {
        return p >= 43 && p <= 46;
    }

    /**
     * 1.7.5 (approval 89; until then the far arrow stood for 0.9 s behind a
     * turn): a fork ("keep left", "keep right", the phone's 13 and 14) at most D_GENERAL behind the turn before gets its near picture
     * at once, as the plain turns since 1.7.2 (approval 72). An underpass or overpass answer from before (43 to 46) shows at once too;
     * without one the map is asked at once, by the distance between the turns that stands in (from EARLY_ASK_M on), not only once the
     * fork's own distance came. epp/MapRead does not answer such a question while the car is, for the map, still on the road the turn
     * before was asked on (it would find the fork just passed), and marks its lines "early".
     */
    private static final int EARLY_ASK_M = 60;
    private static boolean quickFork(int type) {
        return type == 13 || type == 14;
    }

    private static boolean mayBeGrade(int type) {
        return type == 0 || type == 5 || gradeFork(type);
    }

    /** 1.2.2 (approvals 376 to 378): a keep or slight turn at a plain fork that the map knows (MapRead): its streets, and a slight turn's direction, take the fixed ones' place */
    private static boolean sideOn(int type) {
        return (type == 13 || type == 52 ? mapDir >= 33 && mapDir <= 45 : type == 14 || type == 53 ? mapDir >= 3 && mapDir <= 15 : type == 49 ? mapDir > 24 : type == 50 ? mapDir > 0 && mapDir < 24 : ahead(type) && mapDir == 0) // 1.2.2 (approval 380): straight on
                && askId != 0 && mapId == askId && mapType == NEAR_TURN && mapRoads != 0;
    }

    /**
     * The map's answer for this turn as {near display, streets, direction, far picture or 0}, or null.
     * 1.7.8 (approval 102): a plain junction's shape (NEAR_TURN) stands until the map's next answer or the turn's
     * end, not ANSWER_MS only (K7, a red light before a left turn: the phone silent for 7.5 s, then the map
     * for 11 s, the arrow 225 degrees was the phone's plain 270 meanwhile). Anything else runs out as before.
     */
    private static int[] fromMap(int id, int type, int junction, long now) {
        if (id == 0 || id != mapId || now - mapAt > (aheadId == id ? AHEAD_MS : ANSWER_MS) && mapType != NEAR_TURN && !(mapCarry && id == carried) && !(mapType == 32 && id == preHold)) return null;
        boolean grade = gradePic(mapType);
        // straight on and "keep": the phone's picture stays unless there is an underpass or overpass
        boolean ramp = mapType == 17 || mapType == 18;
        if (!grade && !ramp && junction == 0 && mayBeGrade(type)) return null;
        if ((mapType == 32) != (junction == 1)) return null;
        return new int[] {mapType, mapRoads, mapDir, farBy(mapType, mapDir)};
    }

    /** before turn(): the distance to the turn as the phone gave it, in metres and as text (0 and "" when it gave none yet) */
    public static synchronized void seen(int metres, String text) {
        String s = text == null ? "" : text;
        seenM = metres;
        seenS = s;
        if (!going && (metres > 0 || s.length() > 0) && !(metres == staleM && s.equals(staleS))) going = true;
    }

    // counts the routes: a turn of a new route with the same place and type must not get the old one's map answer
    private static int routeNo;
    private static boolean lost;

    private static void another() {
        if (!lost) routeNo++;
        lost = true;
    }

    /**
     * Naver Map ends its guidance 30 to 45 m before the destination. Where the last turn is closer to the destination than that (K7: 7 to
     * 13 m, four of nine arrivals, the way home each time) the destination never becomes the turn ahead and its flag never shows: the
     * guidance ends on the turn. Then the flag afterwards, for FLAG_MS, without a distance (none comes any more), and the car's own
     * navigation holds its frames back as long (epp/Stock, HOLD). Only when the guidance ended there: the next turn in the phone's list is
     * the destination, ARRIVE_GAP_M at most after this one, and ARRIVE_M at most ahead in all. A new guidance takes its place at once.
     */
    private static final long FLAG_MS = 10000L;
    private static final int ARRIVE_GAP_M = 30, ARRIVE_M = 60;
    public static final String HOLD = "epp.tbt.HOLD";
    private static int nextDist = -1, nextFar, flagIcon, flagNo, flagKept;
    private static String nextName = "", flagName = "", flagKeptName = "";
    /** the last update was the phone's last distance again within END_QUIET_MS of the end */
    private static boolean flagQuiet;
    private static boolean flagOn;
    private static long flagDownAt = Long.MIN_VALUE / 2;
    /**
     * 1.7.2.2 (approval 77): the app ends the guidance by two ways: CarPlay's "navigation mode off" comes first and
     * the flag goes up; the route channel's last "guiding" about the same turn is worked off after it (K7: 0.01 to 0.07 s
     * after the flag), then its "ended" (within 0.2 s). Until 1.7.2.1 that update took the flag down for a moment, once for good. Now the turn the guidance ended on (same number, kind, side, words,
     * ARRIVE_M at most ahead) leaves the flag up for FLAG_LATE_MS; any other turn, a search or a new route takes its place at once. After
     * that time the same turn counts again: the phone, which tells its distance about every second, is then still guiding.
     */
    private static final long FLAG_LATE_MS = 1000L;
    private static long flagAt = Long.MIN_VALUE / 2, flagSetAt = Long.MIN_VALUE / 2;
    private static int endKey = -1, endSide, endJunction, endExit;
    private static String endText;
    private static NavigationCluster flagCluster;
    private static Context flagContext;
    private static Handler handler;

    /** after the app has cleared the cluster for the guidance that ended (clearRoute) */
    public static synchronized void arrived(Context c, NavigationCluster cl) {
        arrived(c, cl, System.nanoTime() / 1000000L);
    }

    static synchronized void arrived(Context c, NavigationCluster cl, long now) {
        final int icon = flagIcon;
        flagIcon = 0;
        if (icon == 0 || cl == null) return;
        try {
            if (handler == null) handler = new Handler(Looper.getMainLooper());
            final int no = ++flagNo;
            // first what takes it down again
            if (!handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    flagOver(no);
                }
            }, FLAG_MS)) return;
            flagOn = true;
            flagAt = now;
            flagCluster = cl;
            flagContext = c;
            hold(c, (int) FLAG_MS);
            Log.i("EPP-TBT", "arrived: flag " + icon + " for " + FLAG_MS + " ms");
            // the app has just said that its navigation is off
            cl.responseNaviAliveStatus(true);
            cl.updateOperationStatus(1);
            NavigationCluster.CrossroadName n = new NavigationCluster.CrossroadName();
            n.name = flagName;
            cl.updateTPCrossroadName(n);
            // a far picture without a distance, as while the phone's distance is not the turn's (busy 1); the 3 with direction 255 and
            // combi 15 as the stock's own (K7 stock: streets 65535 dir 255 combi 15 unit 15 bar 15)
            boolean three = icon == ARRIVED;
            cl.updateTBTInfo(icon, 0xffff, three ? -7.5f : 0f, 0f, -3, three ? 15 : 0, NO_UNIT, 0, -1);
            byte[] w = flagName.getBytes("UTF-16LE");
            int l = Math.min(w.length, 78);
            byte[] b = new byte[5 + l];
            b[0] = (byte) 0xf2;
            b[1] = 1;
            b[2] = (byte) icon;
            System.arraycopy(w, 0, b, 5, l);
            cl.updateTPTurnListNew(b);
        } catch (Throwable e) {
            // what was sent is taken down by flagOver
        }
    }

    /** FLAG_MS later, on the app's main thread: as the app ends a guidance (e/u.nS, clearRoute) */
    static synchronized void flagOver(int no) {
        if (!flagOn || no != flagNo) return;
        flagOn = false;
        flagDownAt = System.nanoTime() / 1000000L;
        NavigationCluster cl = flagCluster;
        flagCluster = null;
        hold(flagContext, 0);
        flagContext = null;
        Log.i("EPP-TBT", "arrived: flag down");
        clear(cl);
    }

    private static void clear(NavigationCluster cl) {
        if (cl == null) return;
        try {
            NavigationCluster.CrossroadName n = new NavigationCluster.CrossroadName();
            n.name = "";
            cl.updateTPCrossroadName(n);
            cl.updateTBTInfo(0, 0, 0f, 0f, -1, 0, 0, 0, -1);
            byte[] b = new byte[2];
            b[0] = (byte) 0xf2;
            cl.updateTPTurnListNew(b);
            cl.updateTPTurnListNew(b);
            cl.responseNaviAliveStatus(false);
            cl.updateOperationStatus(1);
        } catch (Throwable e) {
            // the cluster is gone
        }
    }

    /** a guidance goes on or begins: its pictures take the flag's place, nothing is taken down */
    private static void flagOff() {
        flagIcon = 0;
        if (!flagOn) return;
        flagOn = false;
        flagNo++;
        flagCluster = null;
        hold(flagContext, 0);
        flagContext = null;
        Log.i("EPP-TBT", "arrived: flag gives way");
    }

    /** 1.7.2.2 (approval 77): the update is the late last one about the turn the guidance has just ended on, its flag up */
    private static boolean late(int index, int type, int side, int junction, int exit, int remain, int state, String text, long now) {
        // 1.8.1 (approval 117): or just before it: the end has settled the flag (end()) and the app is still clearing the cluster (arrived() comes
        // after that, from another thread). Until 1.8.0 such an update took the flag back: nothing for 0.05 to 0.09 s, the turn's near picture, then
        // the flag with the second end (K7)
        boolean soon = !flagOn && flagIcon != 0 && now >= flagSetAt && now - flagSetAt <= FLAG_LATE_MS;
        return (flagOn && now >= flagAt && now - flagAt <= FLAG_LATE_MS || soon) && state == 1 && endText != null && index * 64 + type == endKey
                && side == endSide && junction == endJunction && exit == endExit && remain <= ARRIVE_M && text.equals(endText);
    }

    /** the flag's own values for such an update; nothing of it (seen, between, trip) stays for the next guidance, as after end() */
    private static int[] flagAgain(int index, int remain, long now) {
        Log.i("EPP-TBT", "arrived: turn " + index + " again at " + remain + ", flag stays");
        lastAt = now;
        flagQuiet = true; // the app ends the guidance once more: still this flag
        going = false;
        blank = true;
        staleM = seenM;
        staleS = seenS;
        fill = betweenM = 0;
        tripM = tripFrom = tripLow = tripWas = listN = -1;
        shorterAt = listAt = -1;
        busy = 1;
        name = flagName;
        far = flagKept;
        return new int[] {flagKept, 0, 0, 0};
    }

    /** tells the car's own navigation (epp/Stock) to hold its frames back for so long, 0: no longer */
    private static void hold(Context c, int ms) {
        try {
            if (c == null) return;
            Intent i = new Intent(HOLD);
            i.setPackage(NAVI);
            i.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
            i.putExtra("ms", ms);
            c.sendBroadcast(i);
        } catch (Throwable e) {
            // its frames can then take the flag's place early
        }
    }

    /** guidance is over: the camera frame gets its own bar back */
    public static synchronized void end(Context c) {
        end(c, System.nanoTime() / 1000000L);
    }

    /**
     * 0.3.0 (approval 200): the phone's guidance is over while the car's own navigation guides: the app leaves the cluster to that one and does
     * not come to end() (e/u.nS returns before clearRoute). Only what was kept here goes, and our enlarged picture if it is up: until 0.1.1 it
     * stayed beside the car's own pictures, and the next guidance began with the old turn and its count of stopovers. No clearing frame, no flag
     */
    public static synchronized void left(Context c) {
        try {
            end(c);
            flagOff();
            flagKept = 0;
            flagName = flagKeptName = "";
            endText = null;
            Log.i("EPP-TBT", "guidance over, the car's own goes on");
        } catch (Throwable e) {
            KorErr.log("the end beside the car's own guidance", e);
        }
    }

    private static int told = -1;

    /**
     * 1.0.0 (approval 272): the phone says that it guides (turnByTurn; the app asks for its guidance, e/b.M), but sends none (K7: a guidance
     * begun before CarPlay was connected). When it then says that it has stopped (e/b.N calls e/u.nS) no "guidance 0" can come, as there was no 1: "no
     * guidance came" stands for it, by which svc/record.sh opens the page for the phone as after a guidance. Not for less than NONE_MS, and
     * not when the link goes (gone). asksAt: since when, -1 not, or its guidance has come
     */
    private static final long NONE_MS = 10000;
    private static long asksAt = -1;

    public static synchronized void asks() {
        ready(); // once more: the navigation may have started after the phone was connected
        asks(System.nanoTime() / 1000000L);
        if (told != 1 && !"0".equals(KorSet.value("tbt"))) await(++waitNo, WAIT_MS);
    }

    static void asks(long now) {
        if (told != 1 && asksAt < 0) asksAt = now;
    }

    /**
     * 1.1.0 (approval 310): the phone says that it guides (asks()), but nothing of its route comes (K7: its link down for 74 s after the start, the HUD
     * empty): after WAIT_MS the stock's search picture 9, as approval 87 has it for a route without a distance, until the route comes (guiding(true),
     * whose pictures take its place), the phone says that it no longer guides (the app clears the cluster itself, e/u.nS), the link goes (gone())
     * or WAIT_MOST_MS are over: a phone that never sends its route (approval 272) must not leave it there for the whole drive. Not while the car's
     * own navigation guides (e/u.search asks DipoService.eE as nS does), not with the guidance switched off. Seen to every WAIT_STEP_MS; the car's
     * navigation holds its own idle frames back meanwhile (HOLD).
     */
    static final long WAIT_MS = 3000L, WAIT_MOST_MS = 180000L;
    private static final long WAIT_STEP_MS = 1000L, WAIT_HOLD_MS = 10000L;
    private static int waitNo;
    private static boolean waitOn;
    private static long waitHeldAt;
    private static NavigationCluster waitCluster;
    private static Context waitContext;

    private static void await(final int no, long ms) {
        try {
            if (handler == null) handler = new Handler(Looper.getMainLooper());
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    waited(no, System.nanoTime() / 1000000L);
                }
            }, ms);
        } catch (Throwable e) {
            KorErr.log("the wait for the route", e);
        }
    }

    /** on the app's main thread */
    static void waited(int no, long now) {
        synchronized (KorTbt.class) {
            if (no != waitNo || asksAt < 0) return;
            if (now - asksAt >= WAIT_MOST_MS) {
                waitOver(true, "for too long");
                return;
            }
        }
        try {
            // outside this class's lock, as redraw: comes back in through searching() with the app's cluster
            com.daudio.app.dipo.e.u.search();
        } catch (Throwable e) {
            KorErr.log("the picture while the route is awaited", e);
        }
        synchronized (KorTbt.class) {
            if (no == waitNo && asksAt >= 0) await(no, WAIT_STEP_MS);
        }
    }

    /** from e/u.search, only within a CarPlay session; own: the car's own navigation guides */
    public static synchronized void searching(Context c, NavigationCluster cl, boolean own) {
        searching(c, cl, own, System.nanoTime() / 1000000L);
    }

    static synchronized void searching(Context c, NavigationCluster cl, boolean own, long now) {
        if (asksAt < 0 || told == 1 || cl == null) return;
        if (own) {
            waitOver(false, "the car's own guidance");
            return;
        }
        if (!waitOn || now - waitHeldAt >= WAIT_HOLD_MS) {
            waitHeldAt = now;
            hold(c, (int) (WAIT_HOLD_MS + 2 * WAIT_STEP_MS));
        }
        if (waitOn) return;
        if (flagOn) {
            flagOff();
            hold(c, (int) (WAIT_HOLD_MS + 2 * WAIT_STEP_MS));
        }
        waitOn = true;
        waitCluster = cl;
        waitContext = c;
        Log.i("EPP-TBT", "the phone guides, no route from it for " + (now - asksAt) + " ms: search picture " + SEARCH);
        try {
            cl.responseNaviAliveStatus(true);
            cl.updateOperationStatus(1);
            NavigationCluster.CrossroadName n = new NavigationCluster.CrossroadName();
            n.name = "";
            cl.updateTPCrossroadName(n);
            // the frame as e/u.a sends it for a search (busy 9: side 65535, error -3, combi 15, unit 15)
            cl.updateTBTInfo(SEARCH, 0xffff, 0f, 0f, -3, 15, NO_UNIT, 0, -1);
            byte[] b = new byte[5];
            b[0] = (byte) 0xf2;
            b[1] = 1;
            b[2] = SEARCH;
            cl.updateTPTurnListNew(b);
        } catch (Throwable e) {
            // the route's own pictures come after it
        }
    }

    /** clear: nobody else takes the picture down */
    private static void waitOver(boolean clear, String why) {
        if (!waitOn) return;
        waitOn = false;
        NavigationCluster cl = waitCluster;
        waitCluster = null;
        hold(waitContext, 0);
        waitContext = null;
        Log.i("EPP-TBT", "search picture over: " + why);
        if (clear) clear(cl);
    }

    /** the link has gone (e/u.disconnected) */
    public static synchronized void gone() {
        waitOver(true, "the link has gone");
        asksAt = -1;
        guiding(false);
    }

    /**
     * 0.3.0 (approval 195): "guidance 0/1" as the phone's guidance begins and ends (e/u.nR and nS), as epp/KorNavi does for Android Auto: with the
     * drive recorder off svc/record.sh goes by this line alone and need not read the app's own ones. 0.3.1 (approval 223): with the guidance
     * switched off (tbt=0), where neither runs, from the phone's state in e/u.a itself, and from e/u.disconnected
     */
    public static synchronized void guiding(boolean on) {
        guiding(on, System.nanoTime() / 1000000L);
    }

    static void guiding(boolean on, long now) {
        boolean none = !on && told != 1 && asksAt >= 0 && now - asksAt >= NONE_MS;
        asksAt = -1;
        if (none) Log.i("EPP-TBT", "no guidance came");
        waitOver(false, on ? "the route is here" : "the phone has stopped");
        int n = on ? 1 : 0;
        if (n == told) return;
        told = n;
        Log.i("EPP-TBT", "guidance " + n);
    }

    static synchronized void end(Context c, long now) {
        KorErr.clear();
        // on the turn just before the destination: its flag afterwards (arrived)
        // 1.5.9.10: the next turn as it was read for this very turn (nextOf): in the car it is read only while a far picture is sent
        // 0.3.0 (approval 204): the last update can have come with 0 m: the turn's distance before it counts then (until 0.1.1 no flag)
        int m = jRemain > 0 ? jRemain : jRemain == 0 && cKey == jKey * 64 + jType && cMine ? cRemain : 0;
        int icon = routeState == 1 && !blank && !away && busy == 0 && fill == 0 && cText != null && cMine && !arrives(jType) && nextOf == jKey
                && arrives(nextType) && nextFar >= 64 && nextDist >= 0 && nextDist <= ARRIVE_GAP_M && m > 0 && m + nextDist <= ARRIVE_M ? nextFar : 0;
        String flag = icon != 0 ? nextName : "";
        // 1.7.3 (approval 79): the turn shown is the destination itself (its flag 112 up) and the guidance ends with
        // ARRIVE_GAP_M or less left by the turn's own distance: the 3 as well (K7: 11 such arrivals, the 112 went at 2 to
        // 30 m and no 3 came; Naver Map never sent the state "arrived"; the stock: 112, then 3 for about 3 s). An end farther away (the
        // driver ends the guidance) shows nothing, as before. A stopover (its blue flag) as before
        if (icon == 0 && routeState == 1 && !blank && !away && busy == 0 && fill == 0 && cText != null && cMine && arrives(jType) && !jStop
                && far >= DEST && far < STOP && m > 0 && m <= ARRIVE_GAP_M) {
            icon = far;
            flag = jName;
        }
        // 1.7.2.2 (approval 78): the car is within ARRIVE_GAP_M of the destination, where the stock (about 20 m before it)
        // shows its 3 "arrived at the destination": that in place of the destination's flag 112 to 114. A stopover keeps its blue one
        if (icon >= DEST && icon < STOP) icon = ARRIVED;
        if (icon != 0) {
            endKey = cKey;
            endSide = cSide;
            endJunction = cJunction;
            endExit = cExit;
            endText = cText;
        }
        // the app ends the guidance, the phone repeats its last distance (no guidance: END_QUIET_MS, K7) and the app ends
        // it once more: still the first end's flag. Only right after such an update: an end with nothing in between shows none again
        if (icon == 0 && flagQuiet && flagKept != 0) {
            icon = flagKept;
            flag = flagKeptName;
        }
        if (icon == 0) endText = null;
        // 1.7.1 (approval 59, path 2): Naver Map ends its guidance far from the destination and begins another to reroute (seen on the
        // K7 from 1.9 to 14 km before it). The end itself looks the same when the driver ends the
        // guidance: nothing is shown for it; only a new route that comes back within REROUTE_MS shows 9 until its distance
        // (the phone's state 0 can come twice: the second end, with nothing in between, keeps it)
        if (routeState != 0) rerouting = false;
        if (icon == 0 && routeState == 1 && tripM > REROUTE_TRIP_M) rerouting = true;
        flagQuiet = false;
        flagKept = icon;
        flagKeptName = flag;
        flagIcon = icon;
        flagSetAt = now;
        flagName = flag;
        cText = null;
        // each guidance counts its stopovers from the first (1.5.9.11; Naver Map often ends a guidance and begins another to reroute:
        // the ones after that count from the first again, as all did until now)
        stops = 0;
        cStop = jStop = nextStop = false;
        carried = carriedFrom = 0;
        carryOpen = mapCarry = false;
        endAt = lastAt;
        blankAt = -1; // 1.7.5 (approval 87): a new guidance waits anew
        going = false;
        blank = true;
        another();
        on = farUp = false;
        quickDKey = -1;
        staleM = seenM;
        staleS = seenS;
        holdEnd();
        nodeId = 0;
        none();
        rowsOff();
        comboOf = bothOf = -1;
        KorLanes.clear();
        jMay = false;
        bigId = upId = 0;
        bigNone = false;
        lower();
        picture(false);
        KorFork.end();
        KorWay.end();
        angle = -1;
        bar = tg = busy = routeState = askId = mapId = tgtId = 0;
        entId = pId = paId = tId = taId = gaId = preHold = aheadId = 0;
        paKey = paOf = -1;
        paKept = false;
        key = last = putKey = tollKey = -1;
        leapAt = leapLanesAt = 0;
        leapLanesKey = ownIdx = ownKey = stoodKey = -1;
        held = still = false;
        prev = null;
        leftM = leftKey = -1;
        zeroAt = -1;
        fillKey = -1;
        fill = betweenM = 0;
        tripM = tripFrom = tripLow = tripWas = listN = -1;
        shorterAt = listAt = -1;
        unwatch(now);
        away = false;
        guided = false;
        post(c, -1, 0);
    }

    private static void post(Context c, int b, int t) {
        try {
            long now = System.nanoTime() / 1000000L;
            if (c == null || (b == sentBar && t == sentTg && (b < 0 || now - sentAt < RESEND_MS))) return;
            sentBar = b;
            sentTg = t;
            sentAt = now;
            Intent i = new Intent(ACTION);
            i.setPackage(NAVI);
            i.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
            i.putExtra("bar", b);
            i.putExtra("tg", t);
            c.sendBroadcast(i);
        } catch (Throwable e) {
            // the turn itself goes on
        }
    }

    /**
     * The turns after this one: the third picture of the HUD list, their types and distances (K7 stock: usually three). From the app's
     * e/u.ahead with every far picture it sends: until 1.5.9.9 that found nothing with Naver Map in the car (it looked in the phone's
     * list of the turns ahead, which has one), so that these stayed empty there; since 1.5.9.10 by the turns' numbers.
     */
    public static int third;
    private static int nextType = -1;
    private static final int NO_UNIT = 15, NO_DISTANCE = 65535;
    private static int[] more = {NO_UNIT, NO_UNIT, NO_DISTANCE, NO_UNIT, NO_UNIT, NO_DISTANCE};

    public static synchronized void none() {
        third = 0;
        if (holding != 1) row[0] = row[1] = 0;
        more = new int[] {NO_UNIT, NO_UNIT, NO_DISTANCE, NO_UNIT, NO_UNIT, NO_DISTANCE};
        nextType = nextDist = nextOf = -1;
        nextFar = 0;
        nextName = "";
        thirdType = thirdDist = thirdOf = -1;
    }

    /** {unit, tenths, whole} of the next turn and of the one after, each from the turn before it; none: 15, 15, 65535 as the stock */
    public static synchronized int[] more() {
        return holding == 1 ? holdMore : more;
    }

    /** the far picture of the turn at place n (1 the next, 2 the one after) in the phone's list, dist metres after the one before */
    public static synchronized int ahead(int n, int icon, int type, int side, int junction, int exit, int dist, String desc, String road) {
        try {
            String d = desc == null ? "" : desc, w = road == null ? "" : road;
            type = kind(type, junction, exit, d + " " + w);
            int f = farOf(icon, type, side, junction, exit, d + " " + w);
            // a stopover: its number counts the ones passed, the turn ahead and the row before it
            if (rowStop) f = stopFar(stops + (jStop ? 1 : 0) + (n == 2 && nextStop ? 1 : 0) + 1);
            if (n == 1) nextStop = rowStop;
            int i = n == 1 ? 0 : 3;
            if (miles) {
                // 0.3.0 (approval 205): as the turn ahead's distance, and as Android Auto's list has them (epp/KorTurn.distance): below 290 m
                // feet in tens, else miles with a tenth
                int tenths = Math.round(dist / 160.9344f);
                boolean feet = dist < 290;
                more[i] = feet ? 3 : 2;
                more[i + 1] = feet ? 0 : tenths % 10;
                more[i + 2] = feet ? (int) (Math.max(dist, 0) * 3.28084f) / 10 * 10 : Math.min(tenths / 10, 4095);
            } else {
                // as the stock shows a distance (shown)
                int sh = shown(dist);
                boolean km = sh >= 1000;
                more[i] = km ? 1 : 0;
                more[i + 1] = km ? sh / 100 % 10 : 0;
                more[i + 2] = km ? Math.min(sh / 1000, 4095) : sh;
            }
            if (n == 1) {
                // the phone's words say nothing of their own about it: the map may (ahead)
                nextPlain = f == picture(icon, type, side, junction, exit);
                nextSide = side;
                nextJunction = junction;
                nextExit = exit;
                nextRoad = w;
                nextOf = jKey;
                // 1.7.0 (approval 44): the underpass's answer stands only while this row is the turn it was about
                if (paKept && jKey == paOf && !(nextPlain && type == paType && side == 0 && junction == paJunction && exit == paExit && dist == paDist
                        && w.equals(paText))) {
                    paKept = false;
                    Log.i("EPP-TBT", "next turn changed: the answer from before runs out");
                }
                // what the map said of it ahead of time: the stock's list has that picture too
                if (nextPlain && paFar != 0 && dist == paDist && asked(type, side, junction, exit, w, lastAt)) f = paFar;
                // it was the third turn until now: what the map said of it then stands until its answer as the next one comes
                else if (nextPlain && taFar != 0 && dist == taDist && askedThird(type, side, junction, exit, w, lastAt)) f = taFar;
                nextType = type;
                nextDist = dist;
                nextFar = f;
                // 1.6.5 (N2/N3): for the motorway exit's combined picture; stands until the next read for another turn
                comboOf = jKey;
                comboNext = dist >= 0 && dist <= COMBO_M ? turnDir(type, side) : 0;
                comboFork = comboNext == 0 && dist > 0 && dist <= COMBO_M && side == 0 && junction == 0 ? forkDir(type) : 0;
                nextName = w.length() > 0 ? w : d;
            } else {
                thirdPlain = f == picture(icon, type, side, junction, exit) && side == 0 && junction == 0;
                thirdType = type;
                thirdExit = exit;
                thirdDist = dist;
                thirdRoad = w;
                thirdOf = jKey;
                if (thirdPlain && taFar != 0 && dist == taDist && askedThird(type, side, junction, exit, w, lastAt)) f = taFar;
                third = f;
            }
            // 0.4.0 (approval 131): with the picture that stays, the turns after that one
            if (holding == 1) return holdRow[n == 1 ? 0 : 1];
            return row[n == 1 ? 0 : 1] = f;
        } catch (Throwable e) {
            KorErr.log("row " + n + " after turn " + jKey + " type " + type, e);
            return icon;
        }
    }

    /** the row farOf() was last asked about is a stopover */
    private static boolean rowStop;

    private static int farOf(int icon, int type, int side, int junction, int exit, String text) {
        rowStop = false;
        boolean plain = ahead(type) && junction == 0;
        if (plain && tollGate(text)) return TOLL;
        int[] f = junction != 0 || side != 0 ? null : KorStruct.facility(type, text);
        if (f != null) return f[0];
        rowStop = stop(type, text);
        return rowStop ? STOP : picture(icon, type, side, junction, exit);
    }

    // the motorway fork's picture by the phone's lanes (KorFork): the last turn's facts, and whether this turn may have one
    private static NavigationCluster cluster;
    private static int routeState, jKey, jType, jRemain;
    /** 1.7.3 (approval 79): the name of the turn shown (its road, else its words), for the arrival picture after the destination's flag */
    private static String jName = "", jRoad = "";
    private static boolean jMay;

    /**
     * after turn(): the lanes the phone shows (not while it looks for a route), for their words and for the motorway junction picture. While
     * that picture is up the road's name stands alone: the picture says the lanes.
     */
    public static synchronized void junction(NavigationCluster c, boolean on, int index) {
        flagAfter(c, System.nanoTime() / 1000000L);
        sayOn(c, System.nanoTime() / 1000000L);
        try {
            cluster = c;
            // 1.7.0 (approval 50): the lanes to take as words in turn with the road's name again (name 4 s, lanes 2 s; reverses 39).
            // 1.7.1: lanes 3 s (approval 51), the word before them by the turn's kind (approval 52)
            // 1.7.3 (approval 81): lanes that are not this turn's but those of a crossroad passed straight before it: "전방교차로 ..."
            boolean fit = KorLanes.fits(jType, index), through = !fit && KorLanes.through(index) && KorLanes.wordsOn();
            long now = lastAt; // the update's own time, as turn() had it
            // 1.0.99 (approval 297): they are this turn's own after all, by the car's own lanes
            if (through && own(index, now)) {
                fit = true;
                through = false;
            }
            if (through && !KorLanes.aheadOn()) through = false; // 1.3.3 beta (approval 399): switched off; the turn's own, found just above, stay
            // 1.0.99 (approvals 297, 300): no words of the lanes while the distance has leapt ahead of the turn's number, nor while another turn's picture stays
            KorLanes.now(on && routeState == 1 && !blank && !away && (fit || through) && holding != 1 && !leaping(now), index, through ? KorLanes.THROUGH : jType);
            if (holding == 1) return; // 0.4.0 (approval 131): nothing of the next turn's yet
            if (enlarged(c)) {
                nameOnly(index);
                return;
            }
            if (still) {
                if (forkRoad != 0) nameOnly(index);
                return;
            }
            // the car's map has this exit: its own picture or, as the stock, none. The one by the lanes is only for an exit the map does not give
            boolean known = askId != 0 && (upId == askId || bigId == askId && bigNone);
            // 1.6.4 (A2): nor while the map has not answered yet (the stock shows only its map's picture): only when the map failed to
            // find it (an answer without a picture or "none") or has not answered in ANSWER_MS (K7: 10193/10194 over 10114 for 3 s)
            boolean waiting = askId != 0 && bigId != askId && askSince == askId && lastAt - askSinceAt <= ANSWER_MS;
            // 0.0.2 (approval 150): a keep in town has none: only on a motorway or its ramp
            boolean town = quickFork(jType) && !KorWay.motorway(askId != 0 && tgtId == askId ? tgtRoad : -1, nextOf == jKey ? nextType : -1,
                    nextOf == jKey && (nextFar == TOLL || KorWay.named(nextRoad)), nextDist);
            if (c == null || routeState != 1 || !jMay || town) {
                picture(false);
                return;
            }
            // 1.5.9.10: the next turn's type is known in the car now (e/u.ahead); the one read for another turn is none
            boolean two = nextOf == jKey && nextDist > 0 && nextDist <= KorFork.TWO_M && nextJunction == 0 && KorFork.rightExit(nextType);
            int[] p = KorFork.at(jKey, jType, 0, two, known, cMine, jRemain, on ? KorLanes.get(index) : null);
            if (p == null || waiting || !KorTbt.on || picturesOff()) {
                picture(false);
                return;
            }
            if (p[0] != forkRoad || p[1] != forkArrow) {
                c.updateCluDataNew_14(p[0], p[1], NO_PICTURE, 0, 0);
                forkRoad = p[0];
                forkArrow = p[1];
                Log.i("EPP-TBT", "fork " + p[0] + " " + p[1] + " type " + jType + " up at " + jRemain);
            }
            nameOnly(index);
        } catch (Throwable e) {
            KorErr.log("the picture by the lanes, turn " + jKey + " type " + jType, e);
            // the turn itself is shown
        }
    }

    /**
     * 1.0.99 (approval 297): lanes whose ways to take all lead straight on are called those of a crossroad before the turn (approval 81, from Naver
     * Map's lanes). Kakao Navi gave a right turn's own four lanes so (K7: "전방교차로 4차로" beside the right turn down to the turn). The car's
     * own navigation tells its lanes ahead and how far they are, also while the phone guides (epp/Stock, CAR_LANES): as many lanes as the phone's
     * and within OWN_M of the phone's distance to the turn, for OWN_MS on end and OWN_N updates at least (the two distances step apart: in one
     * drive they crossed 20 m four times in 6 s at a crossroad that was passed): the lanes are the turn's own, and stay so until the phone gives
     * another set or the turn changes. Else as before; nothing is ever decided the other way, and a car that tells no lanes changes nothing.
     * Of 84 such sets in 55 drives this one alone changes.
     */
    private static final int OWN_M = 20, OWN_N = 3;
    private static final long OWN_MS = 1500L, CAR_LANES_MS = 600000L;
    private static int ownIdx = -1, ownKey = -1, ownCount;
    private static boolean ownSure;
    private static long ownSince;
    /** the car's own lanes ahead: how many (0 none) and how far in metres (-1 not known), as epp/Stock last told them */
    private static int carLanes, carLanesM = -1;
    private static long carLanesAt;
    public static final String CAR_LANES = "epp.tbt.LANES";

    static synchronized void carLanes(int n, int m, long now) {
        carLanes = n > 0 && n <= 16 ? n : 0;
        carLanesM = m >= 0 && m < 65535 ? m : -1;
        carLanesAt = now;
    }

    private static boolean own(int index, long now) {
        int k = jKey * 64 + jType;
        if (index != ownIdx || k != ownKey) {
            ownIdx = index;
            ownKey = k;
            ownSure = false;
            ownCount = 0;
        }
        if (ownSure) return true;
        // by the turn's own distance only
        boolean near = routeState == 1 && busy == 0 && fill == 0 && cMine && cKey == k && jRemain > 0 && carLanes > 0 && carLanesM >= 0
                && now >= carLanesAt && now - carLanesAt <= CAR_LANES_MS && carLanes == KorLanes.count(index) && Math.abs(carLanesM - jRemain) <= OWN_M;
        if (!near) {
            ownCount = 0;
            return false;
        }
        if (ownCount++ == 0) ownSince = now;
        if (ownCount < OWN_N || now - ownSince < OWN_MS) return false;
        ownSure = true;
        Log.i("EPP-TBT", "lanes index " + index + " are turn " + jKey + "'s own: the car's " + carLanes + " lanes at " + carLanesM + ", the turn at " + jRemain);
        return true;
    }

    /**
     * beside an enlarged picture the road's name alone. 0.1.0 (approval 181): from the update that brings the picture up on; until 0.0.2 the
     * lanes' words that had gone out just before it stood there until the next one (about 1 s). The glue sends name after this
     */
    private static void nameOnly(int index) {
        KorLanes.now(false, index);
        String road = KorLanes.alone();
        if (road != null) name = road;
    }

    /**
     * The stock Android Auto app starts a session for a USB device that is plugged in, a stick too, and tells the cluster "navigation off" (2)
     * when that session ends, also while the iPhone guides. The CarPlay app says "on" (1) only when a route starts. So after a USB device has
     * come or gone, and only then, "on" is said again with the next turns: every 3 s for 20 s (the longest wait in the stock app is 15 s) and,
     * when no turn came in that time (the car stands), once with the first one after it.
     */
    private static final long USB_MS = 20000L, USB_GAP_MS = 3000L;
    private static boolean usbWatched;
    private static volatile long usbUntil = -1; // a USB device came or went: say it until then; -1 none
    private static long usbSaid = -1;
    private static boolean guided;

    private static void watchUsb(Context c) {
        if (usbWatched || c == null) return;
        usbWatched = true;
        try {
            BroadcastReceiver r = new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent i) {
                    usb(System.nanoTime() / 1000000L);
                }
            };
            c.registerReceiver(r, new IntentFilter("android.hardware.usb.action.USB_DEVICE_ATTACHED"));
            c.registerReceiver(r, new IntentFilter("android.hardware.usb.action.USB_DEVICE_DETACHED"));
        } catch (Throwable e) {
            // the turns go on without it
        }
    }

    static synchronized void usb(long now) {
        usbUntil = now + USB_MS;
    }

    /** the flag went down (its "navigation off" with it) within the last second, after this guidance's "on": said again */
    private static void flagAfter(NavigationCluster c, long now) {
        if (c == null || now - flagDownAt > 1000L) return;
        flagDownAt = Long.MIN_VALUE / 2;
        try {
            c.responseNaviAliveStatus(true);
            c.updateOperationStatus(1);
            Log.i("EPP-TBT", "arrived: navigation on said again");
        } catch (Throwable e) {
            // the turn goes on
        }
    }

    static void sayOn(NavigationCluster c, long now) {
        if (routeState != 1 || c == null) return;
        boolean first = !guided;
        guided = true;
        long until = usbUntil;
        if (until < 0) return;
        if (first) { // the app itself has just said it
            usbSaid = now;
            if (now >= until) usbUntil = -1;
            return;
        }
        if (usbSaid >= 0 && now < until && now - usbSaid < USB_GAP_MS) return;
        usbSaid = now;
        if (now >= until) usbUntil = -1;
        try {
            c.responseNaviAliveStatus(true);
            c.updateOperationStatus(1);
            Log.i("EPP-TBT", "usb: navigation on said again");
        } catch (Throwable e) {
            // the turn goes on
        }
    }

    /** no picture, for updateCluDataNew_14: 0 and this take one down, as the stock does */
    private static final int NO_PICTURE = 0xffff;
    /** the picture by the lanes that is up, 0 none */
    private static int forkRoad, forkArrow;
    private static Boolean picturesOff;

    /** setprop persist.epp.junction.off 1 turns the enlarged pictures off (read once) */
    static boolean picturesOff() {
        if (picturesOff == null) {
            Object v = null;
            try {
                v = Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, "persist.epp.junction.off");
            } catch (Throwable e) {
                // on
            }
            picturesOff = Boolean.valueOf(v != null && "1".equals(v.toString().trim()));
        }
        return picturesOff.booleanValue();
    }

    private static void picture(boolean sure) {
        try {
            if ((forkRoad != 0 || sure) && cluster != null) {
                forkRoad = forkArrow = 0;
                cluster.updateCluDataNew_14(0, NO_PICTURE, NO_PICTURE, 0, 0);
                Log.i("EPP-TBT", "fork down");
            }
        } catch (Throwable e) {
            // nothing was shown
        }
    }

    /** motorway exits and changes of motorway, as the phone calls them */
    static boolean motorway(int type) {
        return type == 8 || type == 22 || type == 23 || type >= 51 && type <= 53;
    }

    /**
     * 1.7.0 (approval 42): the phone's next turn after this one is a motorway's: a toll gate (its far picture 178), a motorway exit or
     * fork (8, 22, 23, 51, 52, 53), or a road named as a motorway or urban expressway. Only then is a plain turn's way onto a motorway
     * looked for beyond ASK_NEAR (the stock: 161 from 2.2 km and from 1.3 km on the K7)
     */
    private static boolean motorwayNext() {
        if (nextOf != jKey || nextType < 0) return false;
        return nextFar == TOLL || motorway(nextType) || KorWay.named(nextRoad);
    }

    private static boolean inFarLogged;

    /**
     * 1.6.4 (A10): the stock's frame values the app does not send by itself (K7 stock, all frames): far pictures (bar 0) and the
     * toll gate 178 near too direction 255 and combiSideStreet 15: 2 (direction -7.5 degrees, which ClusterService makes byte 255); the
     * search picture 9 direction 0 and combi 15: 1; the arrival 3 and 112, the stopovers 115 to 124, the compass and frames without a
     * distance as they are (0/0): 0.
     */
    public static int frame(int icon, int bar) {
        if (flagOn && icon == ARRIVED) return 2; // 1.7.2.2 (approval 78): as arrived() sends it
        if (busy == 9 || busy == 10) return 1;
        if (busy != 0 || icon == 0) return 0;
        if (icon == TOLL) return 2;
        if (bar != 0 || icon == ARRIVED || icon == COMPASS || icon == 112 || icon >= STOP && icon <= stopFar(4) && (icon - STOP) % 3 == 0) return 0;
        return 2;
    }

    /** iAP2 route state 3 (calculating) and 5 (rerouting): the stock's 9, which it shows for both (K7: the first search and three reroutes); else 0 */
    public static int search(int state) {
        return state == 3 || state == 5 ? 9 : 0;
    }

    private KorTbt() {}

    /**
     * 1.0.0 (approval 271): TMAP gives a turn at a plain junction as kind 0 (no turn) with its angle, seen in another car (a left turn of 120 degrees as 0
     * and -120): it is that turn, to the left 1, to the right 2, from UTURN_DEG on a U-turn 4. Less than PLAIN_DEG goes straight on, as it was: the
     * stock's own steps are 22.5 degrees wide. No angle, or one past 180: as it was. e/u.aheadIcon asks here too
     */
    static final int PLAIN_DEG = 23, UTURN_DEG = 157;

    public static int kind(int type, int junction, int exit) {
        int a = Math.abs(exit);
        if (type != 0 || junction != 0 || a < PLAIN_DEG || a > 180) return type;
        return a >= UTURN_DEG ? 4 : exit < 0 ? 1 : 2;
    }

    /** the same, but not where the phone's words name a toll gate, a rest area, an underpass or overpass: their pictures are those of a way straight on */
    private static int kind(int type, int junction, int exit, String text) {
        int k = kind(type, junction, exit);
        return k == type || tollGate(text) || rest(type, junction, text) || KorStruct.facility(type, text) != null ? type : k;
    }

    private static int kindOf = -1;

    /** {display, side streets, direction in 7.5-degree steps, bar 10..90 or 0 for far} */
    public static synchronized int[] turn(int icon, int index, int type, int side, int junction, int exit, int remain, int state, String desc, String road, int[] angles) {
        try {
            thread();
            return turn(icon, index, type, side, junction, exit, remain, state, desc == null ? "" : desc, road == null ? "" : road, angles,
                    System.nanoTime() / 1000000L);
        } catch (Throwable e) {
            // 0.1.1 (approval 188): until 0.1.0 the plain picture came without a word why
            KorErr.log("turn " + index + " type " + type + " state " + state, e);
            return plain(icon);
        }
    }

    /** no details of the turn: its picture as it is */
    public static synchronized int[] plain(int icon) {
        flagOff();
        flagQuiet = false;
        still = false;
        angle = -1;
        if (!going && icon >= 64) icon = 0;
        on = farUp = false;
        lower();
        far = icon;
        name = null;
        prev = null;
        zeroAt = -1;
        jMay = false;
        cText = null;
        bar = tg = busy = routeState = askId = fill = betweenM = 0;
        return new int[] {icon, 0, 0, 0};
    }

    /**
     * 1.8.0 (approval 106): while a far picture is up the name field is empty, sent with every update, as the stock
     * sends it (K7 stock: all 51 far pictures; its engine sends the name each time, changed or not). Until 1.7.9.1 the road's name went
     * out; the cluster and the HUD leave it out beside a far picture anyway. farUp: the update before showed one, so that the name the
     * glue asks for just before turn() (KorLanes.say) is empty. The first update with the near picture sends the name again right after
     * its turn, the first one of a far picture takes back the name that went out before it. Anything else (the search picture, the
     * compass, before the route, the flag after the arrival) as before.
     */
    static boolean farUp;

    /**
     * 0.0.2 (approval 160): the direction of the near picture that is up, in 7.5-degree steps, -1 none. The stock navigation sends it as the
     * compass of the sub-info frame (xwtk/projection.turn-by-turn, docs/ar-hud-mapping.md; a car with an AR HUD may turn its arrow by it);
     * without a turn that frame has no compass. e/u.sendTrip asks for both values. Never seen in a car with an AR HUD
     */
    private static int angle = -1;

    public static synchronized float compass() {
        return angle < 0 ? 0f : angle * 7.5f;
    }

    public static synchronized int compassError() {
        return angle < 0 ? -1 : 0;
    }

    static int[] turn(int icon, int index, int type, int side, int junction, int exit, int remain, int state, String desc, String road, int[] angles, long now) {
        int k = kind(type, junction, exit, desc + " " + road);
        if (k != type && index != kindOf) Log.i("EPP-TBT", "turn " + index + ": no kind, exit " + exit + ", taken as " + k);
        kindOf = k != type ? index : -1;
        type = k;
        boolean was = farUp;
        farUp = false;
        String sent = KorLanes.sent();
        oldMetres = again = false;
        watched = -1;
        leapt = false;
        int[] r = hold(turned(icon, index, type, side, junction, exit, remain, state, desc, road, angles, now), index, remain, state, now);
        // 1.0.99 (approval 300): say() kept the old turn's name for this update and its picture does not stay: this turn's name after all
        if (KorLanes.stayed() && holding != 1 && name == null) name = KorLanes.told(road, now);
        // 1.0.99 (approval 297): the distance has just leapt and the lanes' words went out in this very update, before it was known: the name alone
        if (leapt && holding != 1 && name == null) name = KorLanes.alone();
        if (watched >= 0) watch(r[0], index, now);
        angle = r[3] > 0 && r[0] != TOLL && KorSet.angle() ? r[2] : -1;
        farUp = state == 1 && !blank && !away && !flagOn && busy <= 1 && r[3] == 0 && r[0] != 0;
        if (farUp) {
            name = road.length() > 0 && sent != null && sent.length() == 0 && name == null ? null : "";
            KorLanes.put("");
        } else if (was && name == null && road.length() > 0) {
            name = road;
            KorLanes.put(road);
        }
        return r;
    }

    /**
     * 0.4.0 (approval 131): the picture of a turn stays until the car has passed its junction. Naver Map goes on to the next turn a few metres before
     * the junction, and at a red light there the next turn stood on the display for 38 s (K7, 12-24). Only when the map found the junction for certain
     * (node()), and only while the phone still gives the old turn's last metres beside the new turn (oldMetres): the new turn's own distance, a next
     * turn within QUICK_M, the junction beside or behind the car, the car going away from it, or no place of the car ends it at once. The road's
     * name, the distance (now to the junction), the bar and the rows of the turns after it stay with the picture. Replays of ten drives: 13 of 51 such
     * changes held, the red light's to its end, the others for 0.6 to 1.0 s.
     */
    private static int[] hold(int[] r, int index, int remain, int state, long now) {
        if (again) return r; // the last picture once more: nothing is decided by it
        boolean cross = holdPic != null && state == 1 && index > holdIndex && busy <= 1 && !blank && !away && !flagOn;
        if (cross) {
            int next = fill > 0 ? fill : remain;
            boolean sure = holding == 1 || nodeId != 0 && nodeId == holdAsk;
            if (holding == 0 && sure) {
                holdLat = nodeLat;
                holdLon = nodeLon;
            }
            double d = sure && now - navAt <= PLACE_MS ? far(holdLat, holdLon) : -1;
            if (holding == 0) holdLeast = d;
            else if (d >= 0 && d < holdLeast) holdLeast = d;
            String out = !oldMetres ? "own distance" : !sure ? "no junction" : d < 0 ? "no place" : reroutes != holdWay ? "another way"
                    : passed(d) ? "passed" : d > holdLeast + AWAY_M || d > NODE_M ? "going away" : next <= QUICK_M ? "next near" : null;
            if (out == null && holding < 2) {
                if (holding == 0) {
                    holdAt = now;
                    Log.i("EPP-TBT", "hold turn " + holdIndex + " for " + index + " junction " + Math.round(d) + " next " + next);
                    holdMore = more.clone();
                    holdRow = row.clone();
                }
                holding = 1;
                holdM = Math.min(holdM, Math.max(1, (int) Math.round(d)));
                fill = holdM;
                busy = 0;
                far = holdFar;
                bar = holdPic[3];
                tg = 0;
                name = holdName;
                KorLanes.put(holdName);
                staying = new String[] {null, holdName}; // 1.0.99 (approval 300): whatever name comes, until this ends
                return holdPic;
            }
            if (holding == 1) Log.i("EPP-TBT", "hold turn " + holdIndex + " over: " + out + " after " + (now - holdAt) + " ms");
            // not again for this change; a new turn's own distance ends the change
            holding = 2;
            staying = null;
            if (oldMetres) return r;
        }
        holdEnd();
        // the picture that may stay: a turn's near one in its last metres, with its own distance and nothing enlarged beside it
        if (state == 1 && busy <= 1 && fill == 0 && r[3] > 0 && r[0] != TOLL && remain > 0 && remain <= QUICK_M && !oldMetres && upRoad == 0 && forkRoad == 0) {
            holdPic = r;
            holdFar = far;
            holdIndex = index;
            holdAsk = askId;
            holdM = remain;
            holdWay = reroutes;
            String s = name != null ? name : KorLanes.sent();
            holdName = s == null ? "" : s;
            staying = new String[] {jRoad, holdName};
        }
        return r;
    }

    private static void holdEnd() {
        holdPic = null;
        holding = 0;
        staying = null;
    }

    /**
     * 1.0.99 (approval 300), for KorLanes.say(), which the app asks before it tells the turn: a picture may stay (holdPic): {the road of its turn,
     * the name that stands beside it}; the road null while it stays (holding 1): then the name stands whatever road comes. null: nothing may stay
     */
    static volatile String[] staying;

    /** the turn that may stay: its pictures, number, question, last distance shown and name; reroutes as it was up */
    private static int[] holdPic, holdMore, holdRow;
    private static int holdFar, holdIndex, holdAsk, holdM, holdWay;
    private static String holdName = "";
    /** 0 not decided for this change, 1 it stays, 2 no more */
    private static int holding;
    private static long holdAt;
    private static double holdLeast, holdLat, holdLon;
    /** in turned(): the phone gives the old turn's last metres beside this turn. watched: the picture for watch(), -1 none */
    private static boolean oldMetres;
    /** in turned(): it gave its last picture once more */
    private static boolean again;
    private static int watched;
    /** the pictures of the next turn and the one after as they went out last (ahead()) */
    private static final int[] row = new int[2];

    /** the junction the map found for certain for this question of ours, 0 none */
    private static int nodeId;
    private static double nodeLat, nodeLon;
    /** the car's heading now, and the ones of the last WAY_MS (while a picture stays: since then) */
    private static int navHead = -1;
    private static final int HEADS = 16;
    private static final int[] headV = new int[HEADS];
    private static final long[] headAt = new long[HEADS];
    private static int heads;
    private static final long PLACE_MS = 2500L, WAY_MS = 12000L;
    /** farther from the junction than it was by this: not toward it any more; beyond NODE_M it is no junction of a turn's last metres */
    private static final int AWAY_M = 8, NODE_M = 200, TURNED = 30, TURNED_M = 30;

    static synchronized void node(int id, double lat, double lon) {
        if (id == 0 || !(Math.abs(lat) <= 90) || !(Math.abs(lon) <= 180) || lat == 0 && lon == 0) return;
        nodeId = current(id);
        nodeLat = lat;
        nodeLon = lon;
    }

    private static double far(double lat, double lon) {
        return Math.hypot((lon - navLon) * Math.cos(Math.toRadians(lat)) * 111320, (lat - navLat) * 110950);
    }

    /** the junction lies beside or behind the car, or the car has turned by TURNED close to it */
    private static boolean passed(double d) {
        if (navHead < 0) return true;
        double a = Math.toRadians(navHead);
        double ahead = (holdLon - navLon) * Math.cos(Math.toRadians(holdLat)) * 111320 * Math.sin(a) + (holdLat - navLat) * 110950 * Math.cos(a);
        return ahead <= 0 || d < TURNED_M && heads > 0 && Math.abs((navHead - headV[0] + 540) % 360 - 180) >= TURNED;
    }

    private static int[] turned(int icon, int index, int type, int side, int junction, int exit, int remain, int state, String desc, String road, int[] angles, long now) {
        if (late(index, type, side, junction, exit, remain, state, desc + " " + road, now)) return flagAgain(index, remain, now);
        flagOff();
        flagQuiet = false;
        lastAt = now;
        still = false;
        if (index != 0) zeroAt = -1;
        else if (state == 1 && routeState == 1 && jKey > 0 && !blank && prev != null) {
            if (zeroAt < 0) zeroAt = now;
            if (now - zeroAt < ZERO_MS) {
                // its road name went out already: the right one after it
                name = KorLanes.back();
                again = true;
                return prev; // and the distance that stood in (fill) with it
            }
        }
        fill = 0;
        int wasAsk = askId;
        boolean was = blank || away, wasAway = away;
        away = false;
        blank = state == TO_ROUTE || state == 1 && !going;
        // the road's name went out before this (KorLanes.say), empty while blank: with the first picture it is sent again
        name = blank ? "" : road.length() == 0 && desc.length() > 0 ? KorLanes.told(desc, now) : was && road.length() > 0 ? road : null;
        busy = search(state);
        boolean wasStop = jStop;
        jStop = false;
        askId = pId = tId = 0;
        bigMay = false;
        routeState = state;
        jKey = index;
        jType = type;
        jRemain = remain;
        jName = road.length() > 0 ? road : desc;
        jRoad = road;
        if (busy == 0 && !blank) lost = false;
        else another();
        if (busy != 0) {
            drop();
            return alone(index, type, side, junction, exit, remain, state, desc, road, busy, 0);
        }
        if (!blank) {
            rerouting = false;
            blankAt = -1;
        }
        if (blank) {
            drop();
            flagQuiet = now - endAt <= END_QUIET_MS;
            if (rerouting && state == 1 && now - endAt <= REROUTE_MS) {
                // 1.7.1 (approval 59, path 2): the new route has come back without a distance yet: the stock's search picture 9, not the compass
                busy = SEARCH;
                return alone(index, type, side, junction, exit, remain, state, desc, road, SEARCH, 0);
            }
            if (now - endAt > END_QUIET_MS) {
                if (blankAt < 0) blankAt = now;
                if (state == 1 && now - blankAt >= BLANK_MS) {
                    // 1.7.5 (approval 87): no first distance for BLANK_MS (K7, 90 s): the HUD does not draw
                    // the compass, so the search picture 9 from then on; the turn's picture as soon as a distance comes
                    busy = SEARCH;
                    return alone(index, type, side, junction, exit, remain, state, desc, road, SEARCH, 0);
                }
            }
            if (heading >= 0 && now - endAt > END_QUIET_MS) {
                // as the stock while its guidance has no distance yet (before the route, no GPS at the start): its compass (the cluster draws it,
                // the HUD does not: approval 87 above)
                busy = COMPASS_BUSY;
                return alone(index, type, side, junction, exit, remain, state, desc, road, COMPASS, heading);
            }
            busy = seenM > 0 || seenS.length() > 0 ? 1 : 0; // an old distance must not stand alone
            return alone(index, type, side, junction, exit, remain, state, desc, road, 0, 0);
        }
        if (type == START_ROUTE && state == 1 && heading >= 0) {
            // 1.6.7 (approval 27): the phone's "start the route" (iAP2 11). The DiPO table gives it 2 (:ic_dest), the stock's arrow toward
            // the destination, which the phone does not tell: as with the compass of 1.6.5 (D1), 8 with the car's heading and no distance
            // (picture test on the K7: 8 with a distance shows nothing). Without a heading yet, as until 1.6.6. In 1,925 turns of 18 drives none.
            drop();
            name = "";
            busy = COMPASS_BUSY;
            return alone(index, type, side, junction, exit, remain, state, desc, road, COMPASS, heading);
        }
        String text = desc + " " + road;
        int k = index * 64 + type;
        // 1.7.1 (approval 55): the turn shown, the same number and kind, at 0 m (K7, for 1 s between two
        // underpasses, and twice more): neither its own distance (mine) nor a new turn's (zero). Until 1.7.0 the phone's plain
        // far picture came up for that moment (46 -> 71 -> 91); now the picture before stays. A new turn number goes on as before
        if (state == 1 && remain == 0 && k == key && prev != null) {
            if (zeroSameKey != k) {
                zeroSameKey = k;
                mark("same 0 m " + prev[0], index, now);
            }
            // 0.3.0 (approvals 201, 203): the enlarged picture stays as well (until 0.1.1 it went down and came up again), and a stopover is
            // still one (the next stopover's number was one too low)
            still = again = true;
            jStop = wasStop;
            return prev;
        }
        zeroSameKey = -1;
        boolean same = cText != null && state == 1 && cMine && k / 64 != cKey / 64 && k % 64 == cKey % 64 && side == cSide && junction == cJunction
                && exit == cExit && cRemain > LAST_M && remain <= cRemain && cRemain - remain <= CARRY_M && betweenM > 0
                && cRemain - betweenM <= CARRY_M && text.trim().length() > 0 && text.equals(cText);
        // 1.2.1 (approval 371): the same turn under a new number before it had a distance of its own
        boolean early = !same && cText != null && state == 1 && !cMine && cFill > 0 && fillKey == cKey && now - fillAt <= ANSWER_MS && k / 64 != cKey / 64
                && k % 64 == cKey % 64 && side == cSide && junction == cJunction && exit == cExit && betweenM > 0 && Math.abs(betweenM - cFill) <= CARRY_M
                && text.trim().length() > 0 && text.equals(cText);
        if (same) {
            KorFork.same(index);
            KorWay.same(index);
        }
        if (state == 1) KorWay.turn(index, type, junction, remain, ahead(type) && junction == 0 && tollGate(text), text);
        // a turn comes up: whether it is the one the map was asked about ahead of time. Two turns in a row can have the same name and kind:
        // only now, and only when the turn before was nearly at its end by its own last distance (the same turn under a new number is not)
        if (state == 1 && k / 64 != cKey / 64) {
            paKey = same || early ? (paKey == cKey ? k : paKey) : asked(type, side, junction, exit, road, now) && key == cKey && last >= 0 && (last <= PASSED_M || leapAt > 0 && remain == leapM && now - leapAt <= LEAP_MS)
                    && (!metres(paText) || remain <= paDist + 15 && remain >= paDist - 60) ? k : -1;
            // 1.7.0 (approval 44): this turn under a new number still has the same next turn; another turn: a kept answer was not about it
            if (same && paOf == cKey / 64) paOf = index;
            else if (!same && paKey != k) paKept = false;
            if (early) {
                if (comboOf == cKey / 64) comboOf = index;
                Log.i("EPP-TBT", "same turn " + cKey / 64 + " -> " + index + " before its own distance, " + cFill + " " + betweenM);
            }
        }
        if (same) {
            carry(wasAsk, id(k, junction, exit), now);
            if (bothOf == cKey / 64) bothOf = index;
            if (comboOf == cKey / 64) comboOf = index; // 1.6.5: the next turn read for it stands under the new number
            Log.i("EPP-TBT", "same turn " + cKey / 64 + " -> " + index + " at " + remain + (carried != 0 ? " with the map's answer" : ""));
        }
        // a stopover that was the turn ahead is passed: the phone goes on to a later turn from its last metres. Not the same turn under
        // a new number, not the stopover itself again, not a list sent anew (that begins at a lower number, or after a search: cText null)
        if (state == 1 && cText != null && cStop && !same && k / 64 > cKey / 64 && cRemain <= STOP_PASS_M
                && !(stop(type, text) && remain <= cRemain + STOP_PASS_M)) {
            stops++;
            Log.i("EPP-TBT", "stopover " + stops + " passed at " + cRemain);
        }
        boolean plain = ahead(type) && junction == 0;
        int[] map = null;
        boolean toll = plain && tollGate(text);
        // "2,200 won" in place of the toll gate's name: still the same toll gate
        if (!toll && plain && k == tollKey && now - tollAt <= TOLL_MS && (fee(road) || fee(desc))) toll = true;
        if (toll) {
            tollKey = k;
            tollAt = now;
        } else if (k != tollKey)
            tollKey = -1;
        boolean rest = !toll && side == 0 && rest(type, junction, text);
        int[] disp = state == 2 ? null : toll ? new int[] {TOLL, -1, 0} : rest ? restNear(type) : display(type, side, junction, exit, icon);
        boolean words = !(toll || rest || state == 2 || junction != 0 || side != 0);
        // what the phone says outright ("underpass entry", "road beside the overpass") comes before the car's map; a mere name after it
        int[] spoken = words ? KorStruct.said(type, text) : null;
        int[] f = spoken != null ? spoken : words ? KorStruct.named(type, text) : null;
        // arrived: the stock table's 3 (K7 DiPO e/u.a, type 12 and state 2)
        jStop = state != 2 && !toll && f == null && !rest && stop(type, text);
        // Kakao Navi sends the next turn's distance with the old turn's number first: hold the picture once. 1.1.0 (approval 320): the far one
        // too (until 1.0.99 it was the phone's plain one for that update, in place of the map's underpass)
        if (k == key && !held && prev != null && last >= 0 && state != 2 && ((last <= 30 && remain > last + 20) || remain > last + 100)) {
            held = again = true;
            leap(k, remain, now);
            return prev;
        }
        held = false;
        far = state == 2 ? ARRIVED : toll ? TOLL : f != null ? f[0] : rest ? REST : jStop ? stopFar(stops + 1) : picture(icon, type, side, junction, exit);
        int[] r = null;
        int d = 0;
        boolean mine = state != 2 && remain > 0 && (same ? adopt(k, remain) : accept(k, remain, now));
        if (mine) {
            pace(k, remain, now, same);
            step(k, remain, now, same);
        }
        // a new turn with 0 m: the old turn's (a stopover passed at 0 m, K7), its right distance a second later
        boolean zero = state == 1 && remain == 0 && key >= 0 && k / 64 != key / 64;
        // the old turn's last metres (or its 0 m) must not stand beside the new turn
        boolean waits = state != 2 && (remain > 0 && !mine || zero);
        oldMetres = waits && remain <= LAST_M;
        if (oldMetres) busy = 1;
        // 1.7.1 (approval 59): while the old turn's last metres stand in, the map is asked about the car's road only, so that its
        // answers bring the car's speed (MapRead.kmh); nothing of the answer but the speed is used for this turn
        if (waits && remain <= LAST_M && !arrives(type)) {
            askId = id(k, junction, exit);
            askType = ROAD_ONLY;
            askHas = false;
            askJunction = junction;
            askExit = exit;
            askM = remain;
            askLimit = ASK_NEAR;
            askEst = -1;
            askStep = askChain = 0;
            waitAsk = askId;
            askEarly = false;
        }
        // the old turn's distance: the phone's distance between the turns stands in for a while
        if (waits) {
            if (fillKey != k) {
                fillKey = k;
                quickDKey = -1;
                fillAt = tripMovedAt = now;
                tripFrom = tripLow = tripM;
                tripRough = tripM <= 0;
                fillLeast = betweenM;
                goAt = -1;
            }
            // how far the car has come since the turn before, by the way left to the destination
            int est = betweenM;
            if (tripM > 0 && tripFrom > 0) {
                // rounded, up again (another route, or the way to the next stopover in place of the last), or down faster than a car goes:
                // not the car's way along this stretch. From then on as without it
                if (rough(tripM) || rough(tripFrom) || tripM > tripLow + TRIP_UP_M
                        || tripLow - tripM > TRIP_STEP_M + (now - tripMovedAt) * TRIP_MPS / 1000L)
                    tripRough = true;
                if (!tripRough && tripM < tripLow) {
                    tripLow = tripM;
                    tripMovedAt = now;
                }
                if (!tripRough) est = betweenM - (tripFrom - tripLow);
            } else
                tripRough = true;
            if (est > fillLeast) est = fillLeast; // never up again
            else fillLeast = est;
            boolean spent = betweenM > 0 && est <= 0; // the whole way to the turn, and no distance of its own
            long age = now - fillAt;
            // without a sign of the car going on along the route for FILL_MS, or the way to the destination longer: the route is no more
            long since = wasAway || age > HOLD_MS ? FILL_MS + 1 : tripRough || spent ? age : now - tripMovedAt;
            // at once, also beside more than the old turn's last metres: the old distance stood beside the new picture for 0.5 to 0.9 s
            // otherwise (K7, 11 turns given up on the way, each with the right distance between the turns; in thirteen
            // drives once 3.9 km for 385 m, for 0.1 s)
            if (betweenM > 0 && betweenM < (rowMoved ? 1000000 : 100000) && !spent && since <= FILL_MS)
                fill = est;
            else if (since > FILL_MS && remain <= LAST_M && heading >= 0 && !arrives(type) && (stood(now) || !wasAway && !going(now))) {
                // 1.7.1 (approval 59): the old turn's last metres stand still for FILL_MS. The car stands, or its speed is
                // not known (a red light right after the turn; until 1.7.0 the K7 showed the compass there, for 61 s): not off the route,
                // the new turn's picture stays. 1.7.9.1 (approval 105): nor before the car is seen going for GOING_MS on end
                fill = Math.max(est, 0) > 0 ? est : betweenM;
                // 1.0.99 (approval 296): once for each turn (until 1.0.3 once, and not again until a car seen going had taken the mark back)
                if (stoodKey != k) {
                    stoodKey = k;
                    Log.i("EPP-TBT", "turn " + index + " car " + (now >= carAt && now - carAt <= CAR_MS ? (carV > STOP_KMH ? "goes " : "stands ") + carV + " kmh" : "speed not known") + ": picture kept");
                }
            } else if (since > FILL_MS && remain <= LAST_M && heading >= 0 && !arrives(type)) {
                stoodKey = -1;
                // 1.7.1 (approval 59): the car is seen going on (more than STOP_KMH) and the phone's distance does not come: most often the
                // car left the route (K7) and the phone looks for another. The stock's search picture 9 (K7:
                // the first search and three reroutes) in place of the compass (until 1.7.0), which the HUD does not draw. Not at the
                // destination or a stopover (type 12): there the phone stops counting when the car is there (K7, 3 m for 13 s),
                // and its flag stays as before
                busy = SEARCH;
                away = true;
                name = "";
                jMay = on = false;
                cText = null;
                return prev = log(index, type, side, junction, exit, remain, state, desc, road, text, far = SEARCH, new int[] {SEARCH, 0, 0, 0}, 0);
            }
        } else
            fillKey = -1;
        // the map's answer from before is about this turn, and still counts
        boolean pre = paKey == k && asked(type, side, junction, exit, road, now);
        // 1.6.9 (approval 35): the map's answer from before about this turn shows at once, also while the old turn's distance still
        // stands in (until 1.6.8 only with the turn's own distance: K7, the phone's 71 for 0.8 s before 91)
        if (waits && !mine && pre && f == null) {
            if (paNear != 0 && spoken == null && paFar != 0) far = paFar;
            else if (paNear == 0 && paFar != 0 && enters(type)) far = paFar;
        }
        // 1.7.5 (approval 89): no answer from before: the map is asked at once, by the distance that stands in, not after the turn's own distance came
        if (waits && !mine && remain <= LAST_M && fill >= EARLY_ASK_M && f == null && !toll && !rest && quickFork(type) && !(paKey == k && paNear != 0)) {
            int[] q = question(type, side, junction, exit);
            if (q != null) {
                askType = q[0];
                askHas = q[1] == 1;
                askEarly = true;
                waitAsk = 0; // its answers count, not only the car's speed in them
                askM = fill;
                askLimit = ASK_GRADE;
                map = fromMap(askId, type, junction, now);
                if (!grade(map)) map = null;
                else far = map[3];
            }
        }
        if (mine) {
            askEarly = false;
            waitAsk = 0;
            boolean before = paKey == k;
            paKey = -1;
            // only with the turn's own distance: the old turn's would find the fork just passed
            int[] q = toll || rest || (f != null && !mayBeGrade(type)) ? null : question(type, side, junction, exit);
            // 1.5.9.11: a toll gate and a rest area too: on an urban expressway theirs is the 550 m as well (a toll gate from as far as
            // its picture comes up elsewhere; so far out the map tells the car's own road only)
            if (q == null && disp != null) q = new int[] {ROAD_ONLY, 0};
            int from = q != null && junction == 0 && (q[0] != ROAD_ONLY && (mayBeGrade(type) || motorway(type)) || toll || rest) ? ASK_FAR : ASK_NEAR;
            if (q != null && junction == 0 && q[0] != ROAD_ONLY && !toll && !rest && gradeFork(type)) from = ASK_GRADE;
            // 1.7.0 (approval 42): a plain turn whose next turn is a motorway's: its way onto the motorway (161, 162) from ASK_GRADE on
            // (1.7.1.1, approval 63: 5000 m; until 1.7.1 3000 m)
            boolean inFar = q != null && junction == 0 && q[0] != ROAD_ONLY && f == null && enters(type) && motorwayNext();
            if (inFar) from = ASK_GRADE;
            if (inFar != inFarLogged && remain > ASK_NEAR) {
                inFarLogged = inFar;
                Log.i("EPP-TBT", "turn " + index + " way in far " + (inFar ? 1 : 0) + " next " + (nextOf == jKey ? nextType + " " + nextFar : "-"));
            }
            if (q != null && remain <= from) {
                askId = id(k, junction, exit);
                if (askId != askSince) {
                    askSince = askId;
                    askSinceAt = now;
                }
                askType = q[0];
                askHas = q[1] == 1;
                askJunction = junction;
                askExit = exit;
                askM = remain;
                // 1.7.0 (approval 42): within ASK_NEAR such a turn is looked up as until 1.6.9
                askLimit = inFar && remain <= ASK_NEAR ? ASK_NEAR : from;
                long[] e = estimate(k, remain, now);
                askEst = (int) e[0];
                askEstAt = e[1];
                askEstV = (int) e[2];
                askStepAt = e[3];
                askStep = k == stepKey ? stepN : 0;
                askChain = k == stepKey ? stepChain : 0;
                // asked of the map while it was the next turn: that answer stands for this one until its own comes (ANSWER_MS at most)
                if (pre && remain <= paDist + CARRY_M) {
                    if (paNear != 0) knownId = askId;
                    if (paNear != 0 && mapId != askId) {
                        mapId = askId;
                        mapType = paNear;
                        mapRoads = paRoads;
                        mapDir = paDir;
                        mapAt = now;
                        // 1.7.3 (approval 82): a junction's shape read ahead stands until this turn's own answer
                        if (paNear == NEAR_TURN || paNear == 32) {
                            preHold = askId;
                            preAt = now;
                        }
                        // 1.7.0 (approval 44): an underpass's or overpass's far picture stands until the map's own answer or the turn's end
                        aheadId = gradePic(paNear) ? askId : 0;
                        if (gradePic(paNear) && paFar != 0) {
                            gaId = askId;
                            gaFar = paFar;
                        }
                    }
                    if (paNear == 0 && entId != askId) {
                        entId = askId;
                        entFar = paFar;
                        entAt = now;
                    }
                    if (paRoad >= 0 && tgtId != askId) {
                        tgtId = askId;
                        tgtRoad = paRoad;
                        tgtLink = paLink;
                        tgtAt = now;
                    }
                    Log.i("EPP-TBT", "turn " + index + ": the map's answer from before, " + (paNear != 0 ? paNear : paFar)
                            + (paNear == NEAR_TURN || paNear == 32 ? " streets " + paRoads + " dir " + paDir : ""));
                    paId = 0;
                }
                askNext(remain);
                map = fromMap(askId, type, junction, now);
                // the phone named an underpass or the like: an exit close by is not it
                if (f != null && ramp(map)) map = null;
                bigMay = ramp(map) || grade(map) && (spoken == null || map[3] == spoken[0]);
                // the phone's own words stay; the map then only adds the enlarged picture of the same thing
                if (spoken != null) map = null;
                if (grade(map) || ramp(map)) far = map[3];
                // a plain turn onto a motorway: the stock's far picture of the way in; the near one stays the turn's
                else if (f == null && enters(type) && entId == askId && now - entAt <= ANSWER_MS) far = entFar;
                // 1.7.0 (approval 44): the answer from before ran out (ANSWER_MS) and the map has not answered this turn: its far picture
                else if (map == null && f == null && gaId == askId) far = gaFar;
            }
            // 1.7.0 (approval 44): the turn the answer from before was about has come up: it is not kept for another
            if (before) paKept = false;
            boolean exp = toll || expressway(type) || ramp(map);
            // K7 stock drives: the bar uses the distance the picture came up at (350 m, 550 m, 1050 m and what the speed adds), also right after another turn
            // decided as the picture comes up; once more when the map makes a motorway exit of a turn whose picture is up by the short
            // distance: the bar is then counted anew in any case (anew), and on an urban expressway by its 550 m, not by 1050 m
            // 1.6.0001: by the road into the turn when the map has told it (base()). A picture that came up without that road (by the
            // phone's kind or the car's own road) takes the distance the road gives as soon as it is told, longer or shorter (K7:
            // a 53 right after a U-turn came up at 112 m by 1050 m, the road into it, type 2, came 1 s later; the stock's bar
            // was by 350 m); as until now without it, one up by the short distance goes over to 1050 m when the map makes a motorway exit
            // of it. One that came up by that road keeps its distance to the turn, also when the map's answers run out or change
            int base = nearBase;
            boolean bwide = nearWide;
            if (!on || !nearByRoad) {
                int want = base(exp, toll, rest, now);
                if (!on || byRoad || nearBase == D_GENERAL && want != D_GENERAL && exp) {
                    base = want;
                    bwide = wide;
                }
                if (base != nearBase || !on) city = base == D_CITY;
            }
            int kmh = speed(k, now);
            // farther out the far picture, with which the cluster and the HUD leave the road's name out, as with the stock navigation
            int appear = grown(base, bwide, kmh);
            // 0.4.0 (approval 235): a picture that is up stays to the turn's end, with its own distance, when the road turns out to have a shorter one
            // (K7, just off an urban expressway: up at 460 m by 550 m, down at 407 m by 350 m, up again at 375 m)
            if (on && base != nearBase && appear < nearD && (remain > appear || nearKept == k)) {
                nearKept = k;
                base = nearBase;
                bwide = nearWide;
                city = base == D_CITY;
            }
            // comes up anew: not up yet, or now by a longer distance (the road into the turn, a motorway exit)
            boolean anew = !on || base != nearBase;
            on = (disp != null || map != null) && remain <= (anew ? appear : nearD + MARGIN);
            if (on && anew) {
                near(appear, base, bwide, kmh, byRoad);
            }
            d = on ? nearD : appear;
            if (on) {
                if (map != null) {
                    r = new int[] {map[0], map[1], map[2], barK7(remain, d)};
                    if (map[3] != 0) far = map[3];
                } else if (f != null)
                    r = new int[] {f[1], 0, f[2], barK7(remain, d)};
                else {
                    int bits = disp[1] < 0 ? 0 : sideBits(angles, disp[1]);
                    if (rest) bits = restStreets(type);
                    else if (sideOn(type)) bits = mapRoads;
                    else if (fork(type) || type == 52 || type == 53) bits |= forkNear(type == 13 || type == 52)[1];
                    else if (type == 9) bits |= onRampNear(rampSide(exit, side))[1];
                    r = new int[] {disp[0], bits, !rest && sideOn(type) ? mapDir : disp[2], barK7(remain, d)};
                }
                // 1.6.5 (N2/N3): a motorway exit with the next turn close after it: the stock's combined exit picture
                if (r[0] == EXIT_RIGHT || r[0] == EXIT_LEFT) r = exitCombo(r);
            }
        }
        // 1.7.2 (approval 72): the turn before is done and this one is close already: its plain near picture at
        // once, by the distance that stands in (fill, the phone's distance between the turns, D_GENERAL at most), as the stock goes from
        // near picture to near picture; until 1.7.1.1 the phone's far picture for about 0.9 s until the turn's own distance came (K7,
        // 6 of 6). Not for forks (the map may make an underpass or overpass of them), toll gates, rest areas, the
        // destination, a motorway's turns and a turn with the map's answer from before. The distance that stands in is used up by the
        // way to the destination a moment before the turn's own distance comes: the last one stays, no far picture between
        if (waits && fill == 0 && quickKey == k && quickFill > 0 && now - fillAt <= FILL_MS) fill = quickFill;
        // 1.7.8 (approval 103): with up to QUICK_M left to the turn before, not LAST_M (K7: with 44 m and
        // with 49 m left, the phone's far picture for 0.7 and 0.9 s)
        // 1.7.5 (approval 89): the underpass / overpass answer from before: its near picture at once too
        boolean preGrade = !mine && pre && quickFork(type) && gradePic(paNear) && spoken == null;
        if (!mine && r == null && fill > 0 && state == 1 && remain <= QUICK_M && disp != null && f == null && !toll && !rest && !arrives(type)
                && (!mayBeGrade(type) || quickFork(type)) && !motorway(type)
                && (!(paKey == k && paNear != 0 && paNear != NEAR_TURN && paNear != 32) || preGrade) && fill <= D_GENERAL) {
            // 1.8.0 (approvals 110 and 113): the distance its bar counts from is set once, as the picture comes
            // up (until 1.7.9.1 anew with every update, by the speed then: K7, a bar of 5 and then 6), and by the road as the
            // turn's own near picture takes it (base(): 350, 550 or 1050 m; the car's own road, the road into the turn is not known yet),
            // not always D_GENERAL: on an urban expressway the bar fell by 2 or 3 steps as the turn's own distance came (K7:
            // 7 to 4, and 5 to 3). The turn goes on with that base. Up to D_GENERAL of the distance that stands in, as before
            if (quickDKey != k) {
                quickBase = base(expressway(type), false, false, now);
                quickWide = wide;
                quickRoad = byRoad;
                quickD = grown(quickBase, quickWide, speed(k, now));
                quickDKey = k;
            }
            d = quickD;
            r = new int[] {disp[0], disp[1] < 0 ? 0 : sideBits(angles, disp[1]), disp[2], barK7(fill, d)};
            if (quickFork(type)) r[1] |= forkNear(type == 13)[1];
            // 1.7.3 (approval 82): with the junction's shape read ahead, when the map has it
            if (pre && (paNear == NEAR_TURN || paNear == 32)) r = new int[] {paNear, paRoads, paDir, r[3]};
            if (map != null) r = new int[] {map[0], map[1], map[2], r[3]};
            if (preGrade) {
                r = new int[] {paNear, 0, paDir, r[3]};
                far = paFar;
            }
            near(d, quickBase, quickWide, speed(k, now), quickRoad);
            city = quickBase == D_CITY;
            on = true;
            quickKey = k;
            quickFill = fill;
        } else if (mine) quickKey = quickDKey = -1;
        if (r == null) r = new int[] {far, 0, 0, 0};
        if (r[3] == 0) on = false;
        nearNow = r[3] == 0 ? 0 : r[0];
        jMay = words && KorFork.fork(type) && f == null && (map == null || !gradePic(map[0]));
        cKey = k;
        cSide = side;
        cJunction = junction;
        cExit = exit;
        cRemain = remain;
        cText = state == 1 ? text : null;
        cMine = mine;
        cFill = waits ? fill : 0;
        cStop = jStop;
        return prev = log(index, type, side, junction, exit, remain, state, desc, road, text, far, r, toll && r[3] > 0 ? 1 : 0);
    }

    /**
     * 1.7.1 (approval 57): a line "jump ..." where the picture jumps, for finding such places in the record (log only,
     * the screen as before): a picture back within JUMP_BACK_MS (A -> B -> A, also B nothing), a picture gone within JUMP_SHORT_MS, the
     * compass more than JUMP_COMPASS_MS while the phone guides, the same turn at 0 m (approval 55). Numbers only, and the car's place
     * (approval 62). jumps: how many so far; each compass's time is logged when it goes ("compass N ms", for the drive's summary.txt,
     * approval 58)
     */
    private static final long JUMP_BACK_MS = 3000L, JUMP_SHORT_MS = 1500L, JUMP_COMPASS_MS = 10000L;
    private static int pic0 = -1, pic1 = -1, zeroSameKey = -1;
    private static long pic1At;
    private static boolean compassMarked;
    static int jumps;

    private static void mark(String what, int index, long now) {
        jumps++;
        Log.i("EPP-TBT", "jump " + what + " turn " + index + at(now));
    }

    private static void watch(int p, int index, long now) {
        if (p == pic1) {
            if (p == COMPASS && routeState == 1 && !compassMarked && now - pic1At > JUMP_COMPASS_MS) {
                compassMarked = true;
                mark("compass " + (now - pic1At) / 1000L + " s", index, now);
            }
            return;
        }
        long held = now - pic1At;
        if (pic1 == COMPASS) Log.i("EPP-TBT", "compass " + held + " ms");
        if (pic1 >= 0 && p == pic0 && pic0 >= 0 && held < JUMP_BACK_MS) mark("back " + pic0 + " " + pic1 + " " + held + " ms", index, now);
        else if (pic1 > 0 && held < JUMP_SHORT_MS) mark("short " + pic0 + " " + pic1 + " " + p + " " + held + " ms", index, now);
        pic0 = pic1;
        pic1 = p;
        pic1At = now;
        compassMarked = false;
    }

    /** 0.4.0 (approval 239): the guidance is over: a compass that was up ends here, not when the next guidance shows its first picture */
    private static void unwatch(long now) {
        if (pic1 != COMPASS) return;
        Log.i("EPP-TBT", "compass " + (now - pic1At) + " ms");
        pic0 = pic1 = -1;
        pic1At = now;
        compassMarked = false;
    }

    /** one line when something but the distance changed; numbers only: whether there was a name, not the name */
    private static int[] log(int index, int type, int side, int junction, int exit, int remain, int state, String desc, String road,
            String text, int far, int[] r, int toll) {
        // 1.7.1 (approval 62): the car's place with a new turn and with a near picture coming up
        boolean scene = index != loggedIndex || r[3] > 0 && bar == 0;
        loggedIndex = index;
        watched = r[0];
        bar = r[3];
        tg = toll;
        KorLanes.keep();
        String s = "turn " + index + " type " + type + " side " + side + " junction " + junction + " exit " + exit + " state " + state
                + " -> " + far + " / " + r[0] + " streets " + r[1] + " dir " + r[2] + " bar " + r[3] + " toll " + toll
                + " road " + (road.length() > 0 ? 1 : 0) + " text " + (desc.length() > 0 ? 1 : 0)
                + " under " + (KorStruct.under(text) ? 1 : 0) + " over " + (KorStruct.over(text) ? 1 : 0)
                + " said " + (KorStruct.said(type, text) != null && side == 0 && junction == 0 ? 1 : 0)
                + (city && r[3] > 0 ? (cityOwn ? " city own" : " city") : "") + (r[3] > 0 && nearByRoad ? " into " + nearInto : "") + (r[3] > 0 ? " from " + nearD + " kmh " + nearV + (nearCar ? " car" : "") : "") + " map " + (askId != 0 && askId == mapId ? mapType : 0) + (pId != 0 ? " next " + pType + "+" + pDist : "") + (fill > 0 ? " fill " + fill : "");
        if (!s.equals(logged)) {
            logged = s;
            Log.i("EPP-TBT", s + " remain " + remain + (scene ? at(lastAt) : ""));
        } else if (scene && at(lastAt).length() > 0) Log.i("EPP-TBT", "turn " + index + " remain " + remain + at(lastAt));
        return r;
    }

    /**
     * A new turn's first distance can still be the old turn's: equal to it, it waits for a change or PUT_MS. The old turn's last metres are never
     * the new turn's: Naver Map repeated them for 23 s once (4 m, then 129 m), so those wait for the change alone.
     */
    private static final int LAST_M = 30;
    /** 1.7.8 (approval 103): the most left to the turn before with which the next one's near picture comes at once (turn(), approval 72) */
    private static final int QUICK_M = 60;
    /**
     * While the distance waits for the old turn's last metres to go, the distance between the turns that the phone gives with each turn of its
     * list stands in: the car has just passed the turn before. Six K7 drives, 73 such waits: 72 within 30 m of the first right distance, never
     * below it, the most 100 m (2.2 km for 2.1 km). 0: none, the distance stays empty
     */
    public static int fill;
    private static int betweenM;
    /**
     * At most this long: Naver Map can also stop giving distances for a while (once 11 s at 4 m while the car passed two turns); then the
     * phone's turn list is old too, or the car left the route (then a turn of the old route stood there with its distance): after FILL_MS
     * the stock's compass. The waits for a right distance: 138 of 140 within 3 s in twelve drives.
     */
    private static final long FILL_MS = 3000L;
    /** 1.7.1 (approval 59): up to this km/h the car stands; the stock's search picture */
    private static final int STOP_KMH = 3, SEARCH = 9;
    /** 1.7.1 (approval 59, path 2): a guidance that ends with more than this way to the destination ends to reroute; 9 at most so long */
    private static final int REROUTE_TRIP_M = 1000;
    private static final long REROUTE_MS = 30000L;
    private static boolean rerouting;
    private static final long BLANK_MS = 3000L;
    private static long blankAt = -1;
    private static int stoodKey = -1;
    private static boolean askEarly;
    private static int waitAsk;

    private static boolean stood(long now) {
        // a speed not known counts as standing (a red light right after the turn): only a car seen going gets 9
        boolean s = !(now >= carAt && now - carAt <= CAR_MS && carV > STOP_KMH);
        if (s) goAt = -1;
        return s;
    }

    /**
     * 1.7.9.1 (approval 105: 9 may come later): the car is seen going for so long on end, while the phone's distance
     * stands still, before 9 shows. Its speed is worked out from its last places and is 1 to 2 s late (K7: 9 km/h when the
     * car had just stopped 30 m before the junction, 9 for 2.1 s between two equal arrows)
     */
    private static final long GOING_MS = 3000L;
    private static long goAt = -1;

    private static boolean going(long now) {
        if (goAt < 0 || now < goAt) goAt = now;
        return now - goAt >= GOING_MS;
    }
    private static int fillKey = -1, quickKey = -1, quickFill;
    /** 1.8.0 (approvals 110, 113): the quick near picture's distance, its base, speed table and whether by the road into the turn, for the turn quickDKey */
    private static int quickDKey = -1, quickD, quickBase;
    private static boolean quickWide, quickRoad;
    private static long fillAt;
    /**
     * The update before the guidance was ended (end(), clearRoute): Naver Map clears its route first and then sends the last distance once
     * more (K7, 35 m twice, 0.04 s before state 0). Such an update is no new guidance waiting for its start: no compass
     * then, the screen as before (1.5.6: a blank for that moment).
     */
    private static final long END_QUIET_MS = 2500L;
    /**
     * The phone's distance to the destination (iAP2 0x5201, DiPO e/c.aX, metres), from the glue just before turn(). While the new turn has
     * no distance of its own it tells how far the car has come since the turn before: the distance that stands in counts down by it, and goes
     * on standing in while it keeps going down. The way of Danpung's CarPlay turn distance (WSLE816, GPL-3.0:
     * tbt_progress.rs, the leg less the way gone, never from rounded values), written anew here. None, or standing still: as before
     * (the distance between the turns for FILL_MS, then the compass).
     */
    private static int tripM = -1, tripFrom = -1, tripLow = -1, fillLeast;
    private static boolean tripRough;
    private static long tripMovedAt;
    /** up by more than this, or down by more than a car goes (TRIP_MPS, 216 km/h, and TRIP_STEP_M at once): not the way along this stretch */
    private static final int TRIP_UP_M = 50, TRIP_STEP_M = 30;
    private static final long TRIP_MPS = 60L;
    /** however the way to the destination goes on: at most this long without a distance of the turn's own */
    private static final long HOLD_MS = 180000L;

    public static synchronized void trip(int m) {
        tripM = m > 0 && m < 100000000 ? m : -1;
        if (tripM < 0) return;
        long now = System.nanoTime() / 1000000L;
        if (tripWas > 0) {
            if (tripM > tripWas + TRIP_UP_M) reroutes++;
            else if (tripWas - tripM > Math.max(SHORTER_M, (tripWas >= 10000 ? 1000 : tripWas >= 1000 ? 100 : 1) + TRIP_STEP_M + (now - tripWasAt) * TRIP_MPS / 1000L)) {
                shorterAt = now;
                shorter();
            }
        }
        tripWas = tripM;
        tripWasAt = now;
    }

    /** the number of turns in the phone's list (mRouteGuidanceManeuverCount), from the glue just before trip() */
    public static synchronized void list(int n) {
        if (n != listN && listN >= 0) {
            listAt = System.nanoTime() / 1000000L;
            shorter();
        }
        listN = n;
    }

    /** another way that is shorter: the way left has gone down by more than the car can have driven, and the list has changed beside it */
    private static void shorter() {
        if (shorterAt < 0 || listAt < 0 || Math.abs(shorterAt - listAt) > SHORTER_MS) return;
        shorterAt = -1;
        reroutes++;
    }

    /**
     * 0.3.4 (approval 231), for the drive record alone (TurnCheck): the way left to the destination went up by more than TRIP_UP_M. Naver Map
     * finds another way without ending its guidance and goes on in the same list, so routeNo stays; in 54 K7 drives each such step up was
     * followed by the new list within about a second (but for the few at the start of a guidance). 0.4.0 (approval 238): and a shorter one, by a
     * step down of more than SHORTER_M, the unit the way is told in and what a car drives meanwhile, with another number of turns in the list
     * within SHORTER_MS (16 of 18 such steps in 57 drives)
     */
    private static int reroutes, tripWas = -1, listN = -1;
    private static final int SHORTER_M = 100;
    private static final long SHORTER_MS = 3000L;
    private static long tripWasAt, shorterAt = -1, listAt = -1;

    /** rounded to 100 m or 1 km (as long ways can be given): no way gone can be read from it */
    private static boolean rough(int m) {
        return m >= 1000 && m % 100 == 0;
    }
    private static long lastAt = Long.MIN_VALUE / 2, endAt = Long.MIN_VALUE / 2;

    /** the turn's distance from the turn before it (Naver: mDistanceBetweenManeuver), from the glue just before turn() */
    public static synchronized void between(int m) {
        betweenM = rowMoved ? rowBetween : m;
    }

    // ---- 1.2.2 (approvals 379 and 381): what the phone guides and the car only passes by (a rest area, the way into a tunnel) is no turn for the stock navigation:
    // the turn after it stands as the turn ahead, with the way to it: to the point passed by, and from there on as the phone's list has it

    /** the phone's list from its turn ahead on, without what is only passed by: at most ROWS turns, each {number, metres from the turn before it here} */
    private static final int ROWS = 3, FAR_MOST = 10000000;
    private static final int[] rowNo = new int[ROWS], rowM = new int[ROWS];
    private static int rows, rowRaw = -1, rowSum, rowBetween;
    private static boolean rowMoved, toldSkip, toldOwn;
    /** the phone's turn ahead and distance as they came last; that distance is this turn's own; since when it is ahead; when the distance leapt before the number */
    private static int rawNo = -1, rawM;
    private static boolean rawOwn;
    private static long rawAt, rawLeapAt;
    /** the turn told for it last, with its distance; that distance was its own (toldOwn) */
    private static int toldNo = -1, toldM;
    /** what the turn told for it is (kind and road), and the list's first turn now: Naver Map gives the same turn a new number each time it sends its list */
    private static String toldIs = "", rowIs = "";
    /** for the glue: the metres to the turn moved() names */
    public static int movedM;

    /** the turn ahead by the phone's list; before row() */
    public static synchronized void rows(int raw) {
        rows = rowSum = rowBetween = 0;
        rowIs = "";
        rowRaw = raw;
        rowMoved = false;
    }

    /** the next row of the list, from the turn ahead on; false: no more of them needed */
    public static synchronized boolean row(int no, int type, int side, int junction, int between, String desc, String road) {
        if (rows >= ROWS) return false;
        if (no == rowRaw) rowBetween = Math.max(between, 0);
        else {
            if (between <= 0) return false;
            rowSum = Math.min(rowSum + Math.min(between, FAR_MOST), FAR_MOST);
        }
        if (passedBy(type, side, junction, desc == null ? "" : desc, road == null ? "" : road)) return true;
        if (rows == 0) rowIs = type + " " + (road != null && road.trim().length() > 0 ? road.trim() : desc == null ? "" : desc);
        rowNo[rows] = no;
        rowM[rows] = rowSum;
        rowSum = 0;
        return ++rows < ROWS;
    }

    static boolean passedBy(int type, int side, int junction, String desc, String road) {
        if (side != 0 || junction != 0 || !ahead(type)) return false;
        return rest(type, junction, desc + " " + road) || tunnel(desc) && (road.trim().length() == 0 || tunnel(road)) || tunnel(road) && desc.trim().length() == 0;
    }

    private static boolean tunnel(String s) {
        return s.replace(" ", "").equals("터널진입");
    }

    /** the turn that stands as the turn ahead (movedM: its distance) for the phone's with metres left; -1: the phone's own, as it is */
    public static synchronized int moved(int metres) {
        long now = System.nanoTime() / 1000000L;
        if (rawLeapAt > 0 && now - rawLeapAt > LEAP_MS) rawLeapAt = 0;
        if (rowRaw != rawNo) {
            rawOwn = metres > 0 && (metres != rawM || rawLeapAt > 0);
            rawAt = now;
            rawLeapAt = 0;
        } else {
            boolean own = rawOwn;
            if (metres > 0 && (metres != rawM || metres > LAST_M && now - rawAt > PUT_MS)) rawOwn = true;
            if (own && rawM > 0 && rawM <= QUICK_M && metres > rawM + 20) rawLeapAt = now;
        }
        int extra = rows == 0 ? 0 : rowM[0], to = rows == 0 ? rowRaw : rowNo[0];
        boolean skip = to != rowRaw, over = toldSkip || skip, goes = toldOwn && (to == toldNo || over && rowIs.length() > 0 && rowIs.equals(toldIs));
        int m = metres;
        if (skip && rawLeapAt > 0 && goes) m = toldM; // the next turn's distance before its number
        else if (skip && rawOwn) m = Math.min(metres, FAR_MOST) + extra;
        else if (!rawOwn && goes && toldM > 0) m = toldM; // the number has gone on, its distance not yet: what stands goes on
        if (rowRaw != rawNo && skip) Log.i("EPP-TBT", "turn " + rowRaw + " is only passed by: turn " + to + " ahead, " + extra + " m after it");
        rawM = metres;
        rawNo = rowRaw;
        toldNo = to;
        toldM = m;
        movedM = m;
        rowMoved = skip;
        rowBetween += extra;
        if (!rawOwn && goes && over && toldM > 0) { // its way as it was told last, until the phone's next distance
            rowMoved = true;
            rowBetween = toldM;
        }
        toldIs = rowIs;
        toldOwn = rawOwn || goes;
        toldSkip = skip || toldSkip && !rawOwn;
        return skip || m != metres ? to : -1;
    }

    /** the guidance is over, or its list is another app's: nothing is moved */
    public static synchronized void rowsOff() {
        rows = 0;
        rowRaw = rawNo = toldNo = -1;
        rowMoved = rawOwn = toldSkip = toldOwn = false;
        rawM = toldM = 0;
        rawLeapAt = 0;
    }

    /** the number of the n-th turn after turn no, without those only passed by; -1 none */
    public static synchronized int rowAt(int no, int n) {
        rowHit = rows > 0 && rowNo[0] == no;
        return !rowHit ? no + n : n >= 0 && n < rows ? rowNo[n] : -1;
    }

    private static boolean rowHit;

    /** the metres to the turn rowAt() named, from the turn before it; m: by the phone's list */
    public static synchronized int rowDist(int n, int m) {
        return rowHit && n >= 0 && n < rows ? rowM[n] : m;
    }

    /**
     * The distance as the stock navigation shows it (ConvertGuidance::convertDistanceToString of the K7's engine, metric; the ten K7 stock
     * drives have just these values): hundreds from 300 m (to the nearest), so tenths of a km from 950 m, whole km from 99.95 km.
     * Below 300 m the phone's own metres, unlike the stock's 5 and tens (down): 18 m read as 10 m misled the driver (approval 255).
     * The bar and the near picture go by the phone's own metres as before.
     */
    static int shown(int m) {
        if (m <= 0) return 0;
        if (m >= 99950) return (int) ((m + 500L) / 1000L * 1000L);
        if (m >= 300) return (m + 50) / 100 * 100;
        return m;
    }

    /** the car counts in miles and feet, as the turn ahead was last given (rawUnit 1, 3, 4): the turns after it then too (ahead) */
    private static boolean miles;

    /** for the glue: the metres as shown, where the car counts in km and m (e/u.rawUnit 0 and 2); miles, feet and yards as they are */
    public static int shown(int m, int rawUnit) {
        try {
            miles = rawUnit != 0 && rawUnit != 2;
            m = KorSet.shift(m);
            return rawUnit == 0 || rawUnit == 2 ? shown(m) : m;
        } catch (Throwable e) {
            return m;
        }
    }

    /**
     * 1.1.0 (approval 318): the car's distance unit (USMManager.getDistanceSpeedUnit(): 1 miles), asked at most once in UNIT_MS, as epp/KorAa does
     * since 1.0.99 (approval 295): e/u.rawUnit and e/u.sendTrip asked the car's settings for it two or three times with every update of the phone's.
     * A change of the unit shows up to UNIT_MS later. What the car throws goes on to the caller, as before, and is not kept
     */
    public static int carUnit(Context c) {
        return carUnit(c, System.nanoTime() / 1000000L);
    }

    static int carUnit(Context c, long now) {
        synchronized (UNIT) {
            if (unitAt >= 0 && now >= unitAt && now - unitAt < UNIT_MS) return unitWas;
        }
        int u = new com.hkmc.usm.USMManager(c).getDistanceSpeedUnit();
        synchronized (UNIT) {
            unitWas = u;
            unitAt = now;
        }
        return u;
    }

    private static final Object UNIT = new Object();
    private static final long UNIT_MS = 5000L;
    private static int unitWas;
    private static long unitAt = -1;

    /** e/u.rawUnit for the metres as shown: km from 1000 m on (950 m is shown as 1.0 km) */
    public static int unitOf(int m, int rawUnit) {
        return rawUnit == 0 || rawUnit == 2 ? (m >= 1000 ? 0 : 2) : rawUnit;
    }

    /** the cluster's unit of e/u.rawUnit's (0 km, 1 miles, 2 m, 3 ft, 4 yd), as the stock's switch in e/u.a gives it */
    public static int unit(int raw) {
        switch (raw) {
            case 0: return 1;
            case 1: return 2;
            case 3: return 4;
            case 4: return 3;
            default: return 0;
        }
    }
    /** such last metres of a route that was given up: another turn of the new route can still come with them */
    private static int leftM = -1, leftKey = -1;

    /**
     * 1.8.2 (approval 123, tidied, nothing works otherwise): the near picture's distance, set as it comes up: d the distance its bar counts
     * from, its base, the speed table and the speed; road: decided by the road into the turn, not by the car's own
     */
    private static void near(int d, int base, boolean wide, int kmh, boolean road) {
        nearD = d;
        nearBase = base;
        nearWide = wide;
        nearV = kmh;
        nearCar = byCar;
        nearByRoad = road;
        nearInto = road ? tgtRoad : -1;
    }

    /** 1.8.2 (approval 123): no turn is shown now (a search, no distance yet, the route's start): what was kept of the last one goes */
    private static void drop() {
        comboOf = bothOf = -1;
        cText = null;
        leave();
        key = last = putKey = -1;
        held = jMay = on = false;
        holdEnd();
    }

    /** 1.8.2 (approval 123): one picture that is no turn's (search 9, compass 8, 0 none), far and near alike, without side streets and bar */
    private static int[] alone(int index, int type, int side, int junction, int exit, int remain, int state, String desc, String road, int pic, int dir) {
        return log(index, type, side, junction, exit, remain, state, desc, road, "", far = pic, new int[] {pic, 0, dir, 0}, 0);
    }

    private static void leave() {
        if (last <= 0) return;
        leftM = last <= LAST_M ? last : -1;
        leftKey = key;
    }

    /**
     * 0.3.0 (approval 218): the phone's kinds of arrival: at the end of the guidance, at the destination, there on the left or the right, or by a
     * roundabout (iAP2 10, 12, 24, 25, 27), as epp/KorTurn has them. Until 0.1.1 only 12, the one Naver Map sends
     */
    static boolean arrives(int type) {
        return type == 10 || type == 12 || type == 24 || type == 25 || type == 27;
    }

    /** a turn that goes on under a new number (same): its distance is its own, and the near picture stays as it is */
    private static boolean adopt(int k, int remain) {
        leftM = -1;
        leapAt = 0;
        key = k;
        putKey = -1;
        last = remain;
        return true;
    }

    private static boolean accept(int k, int remain, long now) {
        if (key < 0 && remain == leftM && k / 64 != leftKey / 64) return false;
        leftM = -1;
        if (k != key) {
            if (k / 64 != key / 64 && key >= 0 && remain == last && !(leapAt > 0 && remain == leapM && now - leapAt <= LEAP_MS) && (remain <= LAST_M || putKey != k || now - putAt < PUT_MS)) {
                if (putKey != k) {
                    putKey = k;
                    putAt = now;
                }
                return false;
            }
            key = k;
            on = false;
            leapAt = 0;
        } else if (last >= 0 && last <= QUICK_M && remain > last + 20 && remain > LAST_M) {
            leapAt = now;
            leapM = remain;
            leap(k, remain, now);
        } else if (leapAt > 0) leapM = remain;
        putKey = -1;
        last = remain;
        return true;
    }

    /**
     * 1.0.99 (approval 290): Kakao Navi tells the next turn's distance before its number: the old turn's distance leaps from its last metres
     * (QUICK_M at most) by more than 20 m, and the new number comes with that distance 0.1 to 0.7 s later (K7, 10 of 10 turns of its first
     * drive). Until 1.0.3 that distance counted as the old turn's still standing beside the new number, and the far picture showed for 0.1 to
     * 0.7 s before the near one (5 times). Now, within LEAP_MS of the leap, the new number with the distance as it has gone on since (leapM) has
     * its own distance at once. leapAt: when it leapt, 0 not or the number has come.
     * (approval 291) and a turn that comes up so is the one the map was asked about ahead of time (paKey in turned())
     */
    private static final long LEAP_MS = 1500;
    private static long leapAt;
    private static int leapM;

    /**
     * 1.0.99 (approval 297): the phone sends the next turn's lanes with that distance, also before the number (K7: "전방교차로 4차로" beside
     * the old turn's picture for 0.02 to 0.25 s, three times in one drive): no lanes' words from such a leap until the new number has come,
     * LEAP_MS at most. Also for the leap that turned() holds the picture for (held), which accept() does not see. leapt: in this very update
     */
    private static long leapLanesAt;
    private static int leapLanesKey = -1;
    private static boolean leapt;

    private static void leap(int k, int remain, long now) {
        if (!(last >= 0 && last <= QUICK_M && remain > last + 20 && remain > LAST_M) || leaping(now) && leapLanesKey == k) return;
        leapLanesAt = now;
        leapLanesKey = k;
        leapt = true;
    }

    private static boolean leaping(long now) {
        return leapLanesAt > 0 && leapLanesKey == key && now >= leapLanesAt && now - leapLanesAt <= LEAP_MS;
    }

    /** a stopover with no side known, as 112 is the destination's (the engine's SetCaseDestWayPoint); Naver Map gives both as type 12 */
    static final int STOP = 115;
    /** the destination's flag: 112, on the right 113, on the left 114 */
    private static final int DEST = 112;
    /**
     * 1.5.9.11: the stock numbers its stopovers (the cluster's GetWayPointDisplayType: 115 the first, 118, 121, 124 the fourth; K7 stock:
     * 115, then 118). Naver Map gives no number ("near the stopover" for each), so the ones passed are counted: a stopover that
     * was the turn ahead with STOP_PASS_M or less left when the phone went on to a later turn (K7, seven of seven: 0 to 49 m; while
     * a stopover is ahead the phone also sends its list anew, back to the same turn: no passing). A fifth has no number of its own in
     * the stock's table: the fourth's. stops: passed in this guidance; cStop, jStop, nextStop: the turn before, this turn and the list's
     * next one are stopovers.
     */
    private static final int STOP_PASS_M = 60;
    private static int stops;
    private static boolean cStop, jStop, nextStop;

    static int stopFar(int n) {
        return STOP + 3 * (Math.max(1, Math.min(n, 4)) - 1);
    }

    static boolean stop(int type, String text) {
        return (type == 10 || type == 12) && text.contains("\uacbd\uc720\uc9c0");
    }

    /** service area: the number HMG_Phone_Projection_TBT (FacilityGlyphs) sends for one; the K7's table has it too */
    static final int REST = 183;

    /**
     * 1.6.5 (N1): the near picture of a rest area as the engine draws it (SetCaseServiceArea for its icons 48, 49 and 98): the turn picture
     * 13 with a direction (convertSAIconIDToClusterAngle: 0, or for the way in by the guide code 45 degrees right 6 or left 42) and the
     * side streets of the junction; the far picture stays 183. The phone's keep right (14) and keep left (13) are the way in, its other
     * kinds a rest area passed by (engine code; which Naver kind is which: a guess). The engine takes the side streets from the map's
     * junction; here the shape of a fork as for a keep left or right (forkNear: way in to the right and passed by straight on and 22.5
     * degrees right, 3; way in to the left 22.5 degrees left and right, 16386): a guess, the map's junction is not read for it.
     */
    static int[] restNear(int type) {
        return new int[] {NEAR_TURN, -1, type == 14 ? 6 : type == 13 ? 42 : 0};
    }

    static int restStreets(int type) {
        return forkNear(type == 13)[1];
    }

    /** the stock's motorway exit to the right and to the left, and the same with the next turn close after it (SetCaseExpExit) */
    static final int EXIT_RIGHT = 17, EXIT_LEFT = 18, COMBO_RIGHT = 19, COMBO_LEFT = 20;
    /** the engine's IsCombinationCondition: the next turn at most this far after the exit */
    static final int COMBO_M = 300;
    /** the turn the next turn's direction was read for (comboOf), and that direction: -1 left, 1 right, 0 none or too far */
    private static int comboOf = -1, comboNext;
    /** 1.2.1 (approval 370): as comboNext where the next turn is a fork (forkDir) */
    private static int comboFork;
    /** 1.2.1 (approval 370): the turn (as comboOf) for which the map says that the exit and the fork after it go together */
    private static int bothOf = -1;

    /** 1.2.1 (approval 370): the map's word on the exit ahead and the fork after it: 1 apart, 2 together, 0 not known (the last word stands) */
    static synchronized void both(int nid, int v) {
        if (nid != 0 && nid == pId && v != 0) bothOf = v == 2 ? jKey : -1;
    }

    /**
     * 1.6.5 (N2/N3): the engine's SetCaseExpExit with IsCombinationCondition (engine code): an exit to the right with the next turn at
     * most 300 m after it going right is 19 direction 12 (90 degrees right), going left 19 direction 0; an exit to the left with the next
     * turn going left 20 direction 36, going right 20 direction 0; a next turn straight on or farther: the exit as it was. The engine
     * also wants a general road (its road type 2 and up) after the exit or after the next turn and no destination or stopover next: here
     * the next turn must be a plain left or right turn or a U-turn (Naver kinds 1, 2, 4, 20, 21, 26, 47 to 50), which are turns on general
     * roads (a guess: the phone does not say the road); motorway kinds, roundabouts and stopovers make no combination.
     * 1.2.1 (approval 370): a keep or a fork does where the car's map gives the two roads (bothOf); a drive record of the stock's guidance has one such 19.
     * The next turn is the one ahead() last read for this turn (comboOf): it stands also when the HUD's list is not read again (none()
     * empties the list's own copy), until a search or the end of the route (comboOf -1) or a read for another turn.
     */
    private static int[] exitCombo(int[] r) {
        int n = comboOf != jKey ? 0 : comboNext != 0 ? comboNext : bothOf == jKey ? comboFork : 0;
        if (n == 0) return r;
        boolean right = r[0] == EXIT_RIGHT;
        return new int[] {right ? COMBO_RIGHT : COMBO_LEFT, r[1], right ? (n > 0 ? 12 : 0) : (n < 0 ? 36 : 0), r[3]};
    }

    /** 1.2.1 (approval 370): a fork's side: keep or motorway fork, -1 left, 1 right */
    static int forkDir(int type) {
        return type == 13 || type == 52 ? -1 : type == 14 || type == 53 ? 1 : 0;
    }

    /** a plain turn's side as the engine's RGUGetDirByRgCode gives it: -1 left (a U-turn too), 1 right, 0 any other kind */
    static int turnDir(int type, int side) {
        switch (type) {
            case 1: case 20: case 47: case 49: return -1;
            case 2: case 21: case 48: case 50: return 1;
            case 4: case 26: return side == 1 ? 1 : -1;
            default: return 0;
        }
    }

    static boolean rest(int type, int junction, String text) {
        if (junction != 0 || !(type == 0 || type == 3 || type == 5 || type == 13 || type == 14)) return false;
        String t = text.replace(" ", "");
        return (t.contains("휴게소") || t.contains("졸음쉼터")) && !tollGate(text);
    }

    /** a toll gate: the words of Korea Projection, or a name ending in "TG" (HMG_Phone_Projection_TBT) */
    static boolean tollGate(String text) {
        return toll(text) || (!has(text, TOLL_NOT_WORDS) && text.matches(".*[^A-Za-z]TG(?:$|[\\s()/,].*)"));
    }

    /** a fee or fuel price that maps show in turn with the name (FacilityContext of HMG_Phone_Projection_TBT) */
    static boolean fee(String s) {
        return s.replaceAll("\\s+", "").matches("[₩]?[0-9][0-9,]*(?:원|KRW)?(?:/L)?") && s.trim().length() > 0;
    }

    /**
     * the far picture: the numbers Korean stock navigation uses where this package's table (DiPO's with its edits, then
     * u.aheadIcon) has others. 160, 164 and 165 are also what the K7's own DiPO table holds.
     */
    static int picture(int icon, int type, int side, int junction, int exit) {
        switch (type) {
            case 9: return onRampFar(exit < 0 ? SIDE_LEFT : exit > 0 ? SIDE_RIGHT : SIDE_NONE);
            case 8: case 51: return 163;
            case 22: return 165;
            case 23: return 164;
            case 13: case 14: return forkFar(type == 13);
            // change motorway to a side: a fork, as K7 stock shows one (66 / 71, then 13); the DiPO table's 173 / 174 were never seen
            case 52: case 53: return forkFar(type == 52);
            default: break;
        }
        if (side != 0) return icon;
        // numbers of the DiPO table that the stock navigation never sent here: follow the road, 45 degrees right and left
        if (icon == 172) return STRAIGHT;
        if (icon == 144) return 66;
        if (icon == 145) return 71;
        if (type == 7) return roundaboutExitFar();
        boolean known = exit != 0 || (type >= 28 && type <= 46) || (type == 0 && junction == 1);
        return known && roundabout(type, junction) ? roundaboutFar(exit) : icon;
    }

    private static int[] display(int type, int side, int junction, int exit, int icon) {
        if (type == 52 || type == 53) return new int[] {NEAR_TURN, type == 52 ? 14 : 1, forkNear(type == 52)[2]};
        if (side == 0 && (type == 19 && exit == 0 || type == 6 && exit != 0)) {
            int[] n = roundaboutNear(type == 19 ? 180 : exit);
            return new int[] {n[0], tz(n[1]), n[2]};
        }
        boolean known = exit != 0 || (type >= 28 && type <= 46) || (type == 0 && junction == 1);
        return nearDisplay(type, side, junction, exit, icon, known);
    }

    private static int tz(int v) {
        int n = 0;
        while (n < 32 && (v >> n & 1) == 0) n++;
        return n;
    }

