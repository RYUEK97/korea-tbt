package epp;

import android.content.Context;
import android.util.Log;

import com.hkmc.cluster.NavigationCluster;
import com.hkmc.usm.USMManager;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md.
 *
 * From Korea Projection 1.8.2 (StopDragon/HMG-API, branch korea-build, 85263cc, AGPL-3.0), hmgapi/mods/wireless/AaTurnsFit.java:
 * what an Android Auto turn event means, the name change that is held while the turn ahead is the same (A-2, I-4), low distances
 * that come in between (F-5), the wait after rerouting (T-6), arrival at 30 m (TB-1).
 * Changed 2026-12-26 for Korea TBT: rewritten to hand the turns to KorTurn as CarPlay's kinds, so that pictures, near turn, bar, name
 * and HUD list are the same for both; a few deadlines looked at with each update instead of a timer each; no Car, Cluster, PhoneBar or
 * lanes. Roundabouts without an angle and the choice of their direction follow projection.turn-by-turn 1.4.6 (xwtk, AGPL-3.0).
 */

/**
 * Android Auto directions for KorTurn. GPM GpmNaviTBTManager calls status(), turn(), distance() and the ahead ones as the phone's
 * messages come, on the receiver's thread, and show() from updateTBTInfo on the main thread; so all of them are synchronized.
 * Android Auto gives no angles of a junction's other roads, and no numbers for its turns: a new one is told by its kind and distance.
 */
public final class KorAa {
    private static final String TAG = "EPP-TBT";

    /** NavigationNextTurnEvent: events and sides */
    private static final int DEPART = 1, NAME_CHANGE = 2, SLIGHT_TURN = 3, TURN = 4, SHARP_TURN = 5, U_TURN = 6, ON_RAMP = 7, OFF_RAMP = 8,
            FORK = 9, MERGE = 10, ROUNDABOUT_ENTER = 11, ROUNDABOUT_EXIT = 12, ROUNDABOUT_ENTER_AND_EXIT = 13, STRAIGHT = 14, FERRY_BOAT = 16,
            FERRY_TRAIN = 17, DESTINATION = 19;
    private static final int LEFT = 1, RIGHT = 2;
    /** NavigationStatus */
    private static final int ACTIVE = 1, REROUTING = 3;
    /** KorTurn's route states */
    private static final int GUIDING = 1, ARRIVED = 2;
    /** a kind KorTurn has no picture for */
    private static final int NO_PICTURE = 63;
    /** a junction kind that is neither plain (0) nor a roundabout (1): the words of such a turn are not looked at */
    private static final int WORDLESS = 2;

    /** the destination is reached at this many metres, and left again this much farther out */
    private static final int ARRIVE_M = 30, LEAVE_M = 130;
    /** a distance up by more than this: the turn is passed */
    private static final int WOBBLE_M = 5;
    /** without a distance after a turn of the same kind and another name: passed if it was this close */
    private static final int PASSED_NEAR_M = 50;
    /** the same turn's distance up by this from its last metres, or by this from anywhere: the next one, just like it */
    private static final int LAST_M = 30, RISE_M = 20, JUMP_M = 100;
    /** 1.0.1 (approval 277): from here on a distance under half of the last one waits also without a name change (until 1.0.0 from 1,000 m: an exit at 950 m was
     *  shown at a speed camera's 239 m for 7 s) */
    private static final int LOW_FROM_M = 300;
    /** waiting for the distance that decides; a name change held at most, from the turn's last event */
    private static final long PEND_MS = 2000L, HOLD_MS = 8000L;
    /** a distance down by more than SLACK and SPEED (m/s) while a name change is held is not the turn's, unless it goes on so long */
    private static final int SLACK_M = 20, SPEED = 40, OWN_FROM_M = 100;
    private static final long LOW_MS = 3000L;
    /** and one up by more than SLACK this far before the turn */
    private static final int HIGH_FROM_M = 30;
    private static final long HIGH_MS = 3000L;
    /** 1.1.2 (approval 334): the same with no notice waiting: the notice of the turn after a U-turn comes up to a second after its distance */
    private static final long NOTICE_MS = 1500L;
    /**
     * 1.0.2 (approval 281): TMAP stops at the destination without a word: its last 37 m stood for the rest of the drive. The destination ahead, at most so
     * far, and no distance for QUIET_MS: arrived once the car has gone on as far as was left, else (a light, or parked just before it) after LEFT_MS
     */
    private static final int CLOSE_M = 50;
    private static final long QUIET_MS = 10000L, LEFT_MS = 120000L;
    /** rerouting is over, but no turn or distance has come */
    private static final long REROUTED_MS = 3000L;

    private static final class Turn {
        final int event, side, angle;
        /** the exit of a roundabout: another one is not another turn (take()) */
        int number;
        String text;
        /** CarPlay's {type, side, junction, exit, exit known}, once asked for */
        int[] kind;

        Turn(int event, int side, int angle, int number, String text) {
            this.event = event;
            this.side = side;
            this.angle = angle;
            this.number = number;
            this.text = text == null ? "" : text;
        }

        boolean like(Turn o) {
            return o != null && event == o.event && side == o.side && angle == o.angle;
        }

        int[] kind(boolean au) {
            if (kind == null) kind = KorAa.kind(event, side, angle, number, au);
            return kind;
        }
    }

    private static boolean live, rerouting;
    /** counts the guidances: a new one's first distance is never the last one's */
    private static int route;
    private static Turn turn;
    private static int index, metres = -1;
    /** 1.2.0 (approval 363): the turn's own distance from before a name change, -1 none */
    private static int ownBase = -1;
    private static long metresAt;
    /** the next distance is the first of a new turn; the distance before a jump that may be the next turn's */
    private static boolean first;
    private static int jumpFrom = -1;
    private static boolean arrived, via;

    /** a turn like the one shown with another name: waits for the next distance */
    private static String sameText;
    private static int sameBase;
    /** a name change while a turn is ahead: waits for the next distance (base -1: for two), then it is held or shown */
    private static Turn change;
    private static boolean held;
    private static int changeBase;
    private static long pendAt, turnAt = -1;
    private static boolean passed;
    /** the name change that was held for this turn, by its distance: held again when it comes back */
    private static String heldText;
    private static Turn heldTurn;
    private static long lowAt = -1, highAt = -1;
    /** the last distance that was another point's: a name change is held on while such ones come in between */
    private static long oddAt = -1;
    /** since when a camera's notice is held, for CAMERA_MS at most: longer than that it is held as any other name change */
    private static long cameraAt = -1;
    private static final long CAMERA_MS = 20000L;
    /** a name change's words do not take the turn's place while the other point's distances have come within this time */
    private static final long OTHER_MS = 1500L;

    /**
     * 1.0.3 (approval 284): metres shown instead of the turn's last own ones while another point's distances come in between (until 1.0.2 the
     * number stood still for 2 to 4 s), -1: its own. What is decided by the distance goes on by metres
     */
    private static int est = -1;
    /** that other point's last distance and its time, -1 none; the car's m/s by the turn's own distances: the last step's, and the smaller of the last two */
    private static int oddM = -1, stepSpeed = -1, speed;
    private static long oddMAt = -1;
    /** the turn's distance goes on only nearer than this, and never below this; two distances further apart in time tell no way */
    private static final int GOES_ON_M = 1000, GOES_ON_TO_M = 10;
    private static final long GOES_ON_MS = 2500L, SPEED_LEAST_MS = 300L;

    /** when the distance last changed: one that has stood still for long (no position) may jump by itself */
    private static long movedAt = -1;
    private static final long STALE_MS = 15000L;

    private static boolean turned;
    /** rerouting began or ended: the picture changes without a message of the phone's */
    private static boolean switched;
    private static long waitAt = -1;

    /** the last distance of the destination close by, -1: not close, or a stopover; the guidance is being ended here */
    private static long closeAt = -1;
    private static boolean ending;
    /** the destination of a guidance ended here, and its last distance: the phone may still go on with it */
    private static Turn over;
    private static int overM;

    /** turns ahead: as they come in, and the ones that count */
    private static final Turn[] coming = new Turn[3], ahead = new Turn[3];

    /** the name on the cluster */
    private static String shown = "";

    private KorAa() {}

    private static long now() {
        return System.nanoTime() / 1000000L;
    }

    /**
     * 1.0.99 (approval 295): the car's distance unit (USMManager.getDistanceSpeedUnit(): 1 miles), asked at most once in UNIT_MS. The app's
     * tick asked the car's settings for it four times a second through a whole guidance (GpmNaviTBTManager.updateTBTSubInfo), and with every
     * update again (show(), sendRemain, sendClusterAhead): all of them ask here now. A change of the unit shows up to UNIT_MS later. What the
     * car throws goes on to the caller, as before, and is not kept
     */
    public static int unit(Context context) {
        return unit(context, now());
    }

    static int unit(Context context, long now) {
        synchronized (UNIT) {
            if (unitAt >= 0 && now >= unitAt && now - unitAt < UNIT_MS) return unitWas;
        }
        int u = new USMManager(context).getDistanceSpeedUnit();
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

    /** 1.0.3 (approval 287): the phone is connected (GpmNaviTBTManager): the car's navigation gets its map ready before the first turn */
    public static void connected(Context c) {
        KorNavi.context(c);
        if (Gate.tbt()) KorNavi.ready();
    }

    // ---- from the phone

    /**
     * 0.3.2 (approval 228): the navigation's state while the guidance is switched off (tbt=0), when status() is not called: only the line that the
     * wireless page goes by. 0: the phone is gone
     */
    public static void heard(int s) {
        if (!Gate.tbt()) KorNavi.guiding(guided(s));
    }

    private static boolean guided(int s) {
        return s == ACTIVE || s == REROUTING;
    }

    public static synchronized void status(int s) {
        status(s, now());
    }

    static synchronized void status(int s, long now) {
        KorRaw.status(s);
        KorNavi.guiding(guided(s));
        if (!guided(s)) {
            over = ending ? turn : null;
            overM = metres;
            ending = false;
            if (live) route++;
            live = rerouting = switched = false;
            turn = null;
            index = 0;
            forget();
            shown = "";
            KorTurn.end(now);
            return;
        }
        if (!live) KorNavi.ready(); // once more: the navigation may have started after the phone was connected
        live = true;
        if (over != null && turn == null) turn = over; // the very guidance that was ended here goes on
        over = null;
        if (s == REROUTING && !rerouting) {
            // the turn and its distance are the old route's
            rerouting = switched = true;
            turned = false;
            forget();
        } else if (s == ACTIVE && rerouting) {
            rerouting = false;
            switched = true;
            waitAt = turned || turn == null ? -1 : now + REROUTED_MS;
        }
    }

    /** all but the turn itself */
    private static void forget() {
        metres = jumpFrom = -1;
        first = true;
        arrived = via = false;
        sameText = null;
        unhold();
        turnAt = lowAt = highAt = oddAt = waitAt = -1;
        passed = false;
        noOther();
        noSpeed();
        far();
        for (int i = 0; i < 3; i++) coming[i] = ahead[i] = null;
    }

    /** the destination is not close, or nobody waits for it */
    private static void far() {
        if (closeAt < 0) return;
        closeAt = -1;
        KorNavi.track(false);
    }

    /** the destination is ahead, close by, and the phone has gone quiet: the app is to end the guidance now, as if the phone had (onStatus) */
    public static synchronized boolean finished() {
        return finished(now());
    }

    static synchronized boolean finished(long now) {
        if (!live || rerouting || closeAt < 0 || now - closeAt < QUIET_MS) return false;
        int moved = KorNavi.moved();
        if (moved < metres && now - closeAt < LEFT_MS) return false;
        Log.i(TAG, "aa quiet for " + (now - closeAt) / 1000L + " s at " + metres + " m, the car " + moved + " m on: arrived");
        far();
        ending = true;
        KorTurn.arrive();
        return true;
    }

    /** the phone goes on with a guidance that was ended here, by a new distance or another turn: the app is to take it up again (onStatus) */
    public static synchronized boolean back(int m) {
        return over != null && !live && m >= 0 && m != overM;
    }

    public static synchronized boolean back(String text, int side, int event, int angle, int number) {
        // 1.0.99 (approval 305): not for a camera's notice, which is no turn (approvals 282, 298): until 1.0.3 it took the guidance up again
        // that approval 281 had ended at the destination. A distance alone (back(int)) cannot be told from the guidance's own
        if (event == NAME_CHANGE && text != null && camera(text)) return false;
        return over != null && !live && event >= 0 && event <= DESTINATION && !new Turn(event, side, angle, number, text).like(over);
    }

    private static void unhold() {
        change = heldTurn = null;
        cameraAt = -1;
        held = false;
        heldText = null;
    }

    /** the turn ahead. Returns the name the app sends to the cluster at once: the one that is there, until show() knows the picture */
    public static synchronized String turn(String text, int side, int event, int angle, int number) {
        try {
            turn(text, side, event, angle, number, now());
        } catch (RuntimeException e) {
            Log.i(TAG, "aa turn failed: " + e + KorErr.at(e));
        }
        // the app takes a guidance's first DEPART for the destination's name
        String s = event == DEPART ? text : shown;
        KorRaw.name(s);
        return s;
    }

    static synchronized void turn(String text, int side, int event, int angle, int number, long now) {
        KorRaw.turn(event, side, angle, number, text);
        if (event < 0 || event > DESTINATION) return;
        Turn t = new Turn(event, side, angle, number, text);
        // 1.1.0 (approval 316): a camera's notice is no turn of the new route: until 1.0.99 one that came while the phone looked for another way, or
        // just after, ended the search picture early and the old route's turn came up again without a distance
        if (event != NAME_CHANGE || !camera(t.text)) {
            turned = true;
            waitAt = -1;
        }
        if (event == NAME_CHANGE) {
            if (change != null) {
                // 1.2.0 (approval 355): the camera's notice is over and the very name that is ahead is back: the same point, not another one
                if (cameraAt >= 0 && !camera(t.text) && t.like(turn) && t.text.equals(turn.text)) {
                    unhold();
                    return;
                }
                if (!camera(t.text)) cameraAt = -1;
                else if (cameraAt < 0) cameraAt = now;
                // 1.1.2 (approval 335): the fee in place of the toll gate's name while the notice waits: still the gate
                if (cameraAt < 0 && t.like(change) && KorWords.toll(change.text) && KorWords.fee(t.text)) return;
                change = t;
                return;
            }
            // 1.0.99 (approval 298): a camera's notice is held whatever is ahead: also before the destination (where it took the picture and
            // approval 281's finish with it), before a roundabout, just after a turn, and when the turn's event is old. Until 1.0.3 only
            // while a plain turn was held (holds()): else the straight picture came up with the camera's name and its distance
            boolean cam = camera(t.text);
            if (holds(now) || cam && turn != null) {
                change = t;
                cameraAt = cam ? now : -1;
                held = false;
                // long after its event as well: held on only while distances of another point come in between (end())
                changeBase = sameText != null ? -1 : metres;
                pendAt = now;
                return;
            }
            // the first thing of a guidance: nothing is shown for it, and its distances are nobody's (distance(): no turn yet)
            if (cam) return;
        } else {
            if (heldTurn != null && !heldTurn.like(t)) {
                heldTurn = null;
                heldText = null;
            }
            // 1.2.0 (approval 363): the metres that came with a name change were another point's: the turn's own from before it
            if (change != null && !passed && t.like(turn) && metres >= LOW_FROM_M && changeBase > metres) ownBase = changeBase;
            else ownBase = -1;
            turnAt = now;
            passed = false;
            change = null;
            held = false;
        }
        take(t, now);
    }

    /** a real turn is ahead, and its event is not old: a name change may be about a road on the way to it */
    private static boolean holds(long now) {
        return live && !rerouting && !passed && turn != null && turnAt >= 0 && (now - turnAt < HOLD_MS || ahead(now)) && turn.event >= SLIGHT_TURN
                && turn.event != ROUNDABOUT_ENTER && turn.event <= STRAIGHT;
    }

    /** 1.0.3 (approval 282): a speed camera's notice by its name: no turn, and neither its name nor its distance is the turn's */
    static boolean camera(String name) {
        return name.contains("단속") || name.equals("박스형") || name.equals("이동식");
    }

    /** another point's distance came instead of the turn's: the one shown gets less by what that one did, or else by the car's speed */
    private static void goesOn(int m, long now) {
        if (metres < 0 || metres >= GOES_ON_M) est = -1;
        else {
            int from = est >= 0 ? est : metres;
            long ms = Math.max(0L, now - (oddMAt >= 0 ? oddMAt : metresAt));
            boolean same = oddMAt >= 0 && ms < GOES_ON_MS && m <= oddM && oddM - m <= SLACK_M + SPEED * ms / 1000L;
            int less = same ? oddM - m : (int) (speed * Math.min(ms, GOES_ON_MS) / 1000L);
            est = Math.max(from - less, Math.min(from, GOES_ON_TO_M));
        }
        oddM = m;
        oddMAt = now;
    }

    /** the turn's own distance is here, still to be put into metres */
    private static void own(int m, long now) {
        long ms = now - metresAt;
        if (metres < 0 || m > metres) noSpeed();
        else if (metres < GOES_ON_M && ms >= SPEED_LEAST_MS) {
            int v = (int) Math.min(SPEED, (metres - m) * 1000L / ms);
            speed = stepSpeed < 0 ? 0 : Math.min(stepSpeed, v);
            stepSpeed = v;
        }
        noOther();
    }

    private static void noOther() {
        est = oddM = -1;
        oddMAt = -1;
    }

    private static void noSpeed() {
        speed = 0;
        stepSpeed = -1;
    }

    /** by its last own distance the turn cannot be passed yet */
    private static boolean ahead(long now) {
        return metres >= 0 && metres - SPEED * Math.max(0L, now - metresAt) / 1000L > HIGH_FROM_M;
    }

    /** the time for which a name change is held is over */
    private static boolean over(long now) {
        return now >= end();
    }

    private static long end() {
        // 1.0.3 (approval 282)
        if (cameraAt >= 0 && change != null) return Math.max(turnAt + HOLD_MS, cameraAt + CAMERA_MS);
        return Math.max(turnAt + HOLD_MS, oddAt < 0 ? 0 : oddAt + LOW_MS);
    }

    private static void take(Turn t, long now) {
        if (!t.like(turn)) {
            follow(t);
            return;
        }
        // 0.4.2 (approval 265): until 0.4.1 the first number stayed, and with it the picture of a roundabout without an angle
        if (t.number > 0 && t.number != turn.number) {
            turn.number = t.number;
            turn.kind = null;
        }
        if (t.text.equals(turn.text)) {
            sameText = null;
            return;
        }
        if (t.event == NAME_CHANGE || metres < 0) {
            turn.text = t.text;
            sameText = null;
            return;
        }
        if (sameText == null) {
            sameBase = Math.max(metres, ownBase);
            pendAt = now;
        }
        sameText = t.text;
    }

    /** another turn is ahead now; its distance is still to come */
    private static void follow(Turn t) {
        far();
        turn = t;
        index++;
        metres = jumpFrom = -1;
        first = true;
        arrived = via = false;
        sameText = null;
        lowAt = highAt = oddAt = -1;
        noOther();
        noSpeed();
        if (t.like(ahead[0])) {
            ahead[0] = ahead[1];
            ahead[1] = ahead[2];
            ahead[2] = null;
        } else for (int i = 0; i < 3; i++) ahead[i] = null;
    }

    private static Turn renamed(Turn t, String text) {
        return new Turn(t.event, t.side, t.angle, t.number, text);
    }

    /** 1.0.99 (approval 289), for the record only: the seconds to the turn ahead, which the phone gives with its metres (the app, just before distance()) */
    public static void seconds(int s) {
        KorRaw.seconds(s);
    }

    /** metres to the turn ahead */
    public static synchronized void distance(int m) {
        distance(m, now());
    }

    static synchronized void distance(int m, long now) {
        KorRaw.distance(m);
        // while rerouting nobody knows whose distance it is
        if (m < 0 || rerouting || turn == null) return;
        if (cameraAt >= 0 && change != null && !over(now)) {
            // 1.0.3 (approval 282): until the phone names the turn again
            oddAt = now;
            if (!held) hold();
            goesOn(m, now);
            return; // nor is its distance the new route's (approval 316)
        }
        waitAt = -1;
        if (low(m, now) || high(m, now)) {
            goesOn(m, now);
            return;
        }
        boolean isFirst = first;
        first = false;
        if (sameText != null) {
            if (m > sameBase + WOBBLE_M) {
                follow(renamed(turn, sameText));
                first = false;
                isFirst = true;
            } else {
                turn.text = sameText;
                if (m > metres) metres = m; // no more than before the name change (ownBase)
            }
            sameText = null;
        }
        // 1.2.2 (approval 375): the turn's own distance is back after the nearer point's while that one's name waits: less than before the name, so nothing is passed
        boolean own = change != null && changeBase >= OWN_FROM_M && m <= changeBase && m >= changeBase - SLACK_M - SPEED * Math.max(0L, now - pendAt) / 1000L && !over(now);
        boolean up = !isFirst && metres >= 0 && m > metres + WOBBLE_M && !own;
        if (up && turnAt >= 0) passed = true;
        if (change != null && !held) {
            if (changeBase < 0) {
                changeBase = m;
                pendAt = now;
            } else if (up || over(now)) release();
            else hold();
        } else if (held && (up || over(now))) release();

        if (jumpFrom >= 0 && metres >= 0) {
            // a second distance out there: the next turn, just like this one. KorTurn held the first
            if (m > jumpFrom + RISE_M) {
                follow(renamed(turn, turn.text));
                first = false;
            }
            jumpFrom = -1;
        } else if (!isFirst && metres >= 0 && (metres <= LAST_M && m > metres + RISE_M || m > metres + JUMP_M)) jumpFrom = metres;
        own(m, now);
        if (m != metres) movedAt = now;
        metres = m;
        metresAt = now;
        if (turn.event == DESTINATION) {
            if (arrived && m > LEAVE_M) arrived = false;
            if (m <= ARRIVE_M) arrived = true;
        }
        if (turn.event == DESTINATION && m <= CLOSE_M) {
            closeAt = now;
            KorNavi.track(true);
        } else far();
    }

    private static void hold() {
        held = true;
        heldText = change.text;
        heldTurn = turn;
    }

    /** the name change is what is ahead now */
    private static void release() {
        Turn t = change;
        unhold();
        turnAt = -1;
        follow(t);
        first = false;
    }

    /** a low distance in between, as some phones give one with a voice prompt while a name change is held: not used */
    private static boolean low(int m, long now) {
        // also without a name change: some phones send the other point's distance a second before its message
        // 1.2.0 (approval 354): from 1,000 m on the distance changes in steps of 100 m: in slow traffic the same one comes again for longer than STALE_MS,
        // and it is as good as new each time. Nearer, one that does not change for so long is no measure any more (movedAt)
        // 1.2.1 (approval 368): also while only a name (a tunnel) is ahead
        boolean waiting = change == null ? (turn.event == NAME_CHANGE || turnAt >= 0 && turn.event >= SLIGHT_TURN && turn.event <= STRAIGHT) && (sameText == null || metres >= 1000) && metres >= LOW_FROM_M && (metres >= 1000 || m < metres / 2) && now - (metres >= 1000 ? metresAt : movedAt) < STALE_MS : (held || changeBase >= 0) && turnAt >= 0 && !over(now);
        if (!waiting || metres < 0 || metres - m <= (metres >= 10000 ? 1020 : metres >= 1000 ? 120 : SLACK_M) + SPEED * Math.max(0L, now - metresAt) / 1000L) {
            lowAt = -1;
            return false;
        }
        if (lowAt < 0) lowAt = now;
        if (now - lowAt >= LOW_MS) {
            lowAt = -1;
            // it stays that near: the way has changed, and a name change held with it is what is ahead now
            if (change != null && metres >= LOW_FROM_M && m < metres / 2) release();
            return false;
        }
        oddAt = now;
        if (!held && change != null) hold();
        return true;
    }

    /**
     * 0.4.0 (approval 249): a farther distance with a name change to the very same road name, well before the turn: some phones say "straight on" with
     * the distance to a later point for a moment and then the turn ahead again (a straight picture for 3 s, twice in one drive). Held for HIGH_MS
     */
    private static boolean high(int m, long now) {
        // 1.2.0 (approval 355): a name alone is ahead (a tunnel): a camera's farther distance comes up to a second before its notice there as well
        boolean named = change == null && turn.event == NAME_CHANGE && sameText == null && now - metresAt < STALE_MS;
        boolean waiting = named || turnAt >= 0 && !passed && (change == null ? sameText == null && turn.event >= SLIGHT_TURN && turn.event <= STRAIGHT && metres < GOES_ON_M && now - movedAt < STALE_MS
                : !over(now) && (change.text.equals(turn.text) || ahead(now)));
        if (!waiting || metres <= HIGH_FROM_M || m <= metres + SLACK_M) {
            highAt = -1;
            return false;
        }
        if (highAt < 0) highAt = now;
        if (now - highAt >= (change == null ? NOTICE_MS : HIGH_MS)) {
            highAt = -1;
            return false;
        }
        oddAt = now;
        if (!held && change != null) hold();
        return true;
    }

    /** a turn after the one ahead: k 0..2, packed: the event, and the exit's number from bit 8 (255 none) */
    public static synchronized void ahead(int k, String text, int side, int angle, int packed) {
        if (k < 0 || k > 2) return;
        int exit = packed >> 8 & 0xff;
        coming[k] = new Turn(packed & 0xff, side, angle, exit == 0xff ? -1 : exit, text);
        KorRaw.ahead(k, packed & 0xff, side, angle, exit == 0xff ? -1 : exit, text);
    }

    /** 0.1.1 (approval 187), log only: metres the phone gives for a turn after the one ahead; from where it counts them is not known */
    public static void aheadMetres(int k, int m) {
        KorRaw.aheadMetres(k, m);
    }

    /** that list is complete, with n turns */
    public static synchronized void aheadEnd(int n) {
        KorRaw.aheadEnd(n);
        for (int k = 0; k < 3; k++) {
            ahead[k] = k < n && (k == 0 || ahead[k - 1] != null) ? coming[k] : null;
            coming[k] = null;
        }
    }

    // ---- deadlines

    /** something waits: ask due() again soon */
    public static synchronized boolean waits() {
        return live && (deadline() >= 0 || closeAt >= 0 || KorMap.busy(now()));
    }

    /** show() has something else to show although the phone sent nothing */
    public static synchronized boolean due() {
        return due(now());
    }

    static synchronized boolean due(long now) {
        long d = deadline();
        return live && (switched || d >= 0 && now >= d || KorMap.due(now)); // 1.0.3 (approval 286): or the map has
    }

    private static long deadline() {
        if (waitAt >= 0) return waitAt;
        if (rerouting) return -1;
        if (sameText != null || change != null && !held) return pendAt + PEND_MS;
        return held ? end() : -1;
    }

    private static void expire(long now) {
        long d = deadline();
        if (d < 0 || now < d) return;
        if (waitAt >= 0) {
            waitAt = -1;
            return;
        }
        if (sameText != null) {
            if (metres <= PASSED_NEAR_M) follow(renamed(turn, sameText));
            else turn.text = sameText;
            sameText = null;
        }
        if (change == null) return;
        if (cameraAt >= 0 && !held && !over(now)) {
            hold();
            return;
        }
        // no distance came: rather the name change than a turn that may be over; but one that was held for this turn is held again
        if (!held && !passed && now - turnAt < HOLD_MS && change.text.equals(heldText) && turn.like(heldTurn)) held = true;
        else release();
    }

    // ---- to KorTurn

    /** trip: metres to the destination; point: 0 the destination, from 1 on a stopover; au: an Australian car */
    public static synchronized void show(NavigationCluster c, Context context, int trip, int point, boolean au) {
        KorNavi.context(context);
        if (c == null || !live) return;
        boolean miles = false;
        try {
            miles = unit(context) == 1;
        } catch (Exception e) {
            // a car without the setting: kilometres
        }
        try {
            show(c, trip, point, au, miles, now());
        } catch (RuntimeException e) {
            Log.i(TAG, "aa show failed: " + e + KorErr.at(e));
        }
    }

    static synchronized void show(NavigationCluster c, int trip, int point, boolean au, boolean miles, long now) {
        if (!live) return;
        KorRaw.trip(trip, point, au, miles);
        switched = false;
        KorMap.shown();
        expire(now);
        boolean searching = rerouting || waitAt >= 0;
        if (turn == null && !searching) return;
        String road = "", desc = "";
        int[] k = {NO_PICTURE, 0, 0, 0, 0};
        int state = GUIDING;
        if (searching) state = KorTurn.REROUTING_AA;
        else {
            k = turn.kind(au);
            road = turn.text;
            if (turn.event == DESTINATION) {
                // the phone goes on to the next stop's flag in the last metres already
                if (point > 0 && metres >= 0 && metres <= 2 * ARRIVE_M) via = true;
                if (point > 0 || via) {
                    k = new int[] {12, 0, 0, 0, 0};
                    if (!road.contains("경유지")) desc = "경유지";
                    far(); // the phone goes on after it
                } else if (arrived) state = ARRIVED;
            } else if (held && cameraAt < 0 && now - oddAt > OTHER_MS && change.text.length() > 0 && plain(k, turn.text) && plain(k, change.text)) road = change.text;
        }
        KorTurn.lower(); // turns come after an end only with a new guidance
        // the app has just sent a name of its own with a new turn, so it goes out with every update, as CarPlay's does
        String name = KorTurn.name(road);
        NavigationCluster.CrossroadName n = new NavigationCluster.CrossroadName();
        n.name = name;
        c.updateTPCrossroadName(n);
        KorRaw.name(name);
        int left = est >= 0 ? est : metres;
        KorTurn.route(state, trip, Math.max(left, 0), metres > 0 ? "route " + route : "");
        KorTurn.row(0, index, k[0], k[1], k[2], k[3], k[4] != 0, 0, desc, road, null);
        for (int i = 0; i < 2 && !searching && ahead[i] != null; i++) {
            int[] a = ahead[i].kind(au);
            // from where the phone counts a later turn's distance is not known
            KorTurn.row(i + 1, index + i + 1, a[0], a[1], a[2], a[3], a[4] != 0, KorTurn.APART, "", ahead[i].text, null);
        }
        KorTurn.show(c, 0, miles, now);
        shown = KorTurn.shownName();
        if (!searching) KorSaid.lanes(index, k[0], left);
    }

    /** the words say nothing of a toll gate, rest area, underpass or overpass: another name does not change the picture */
    private static boolean plain(int[] k, String text) {
        return k[2] != 0 || KorStruct.facility(k[0], text) == null && !KorWords.rest(k[0], text)
                && !(KorWords.ahead(k[0]) && KorWords.toll(text));
    }

    /** {type, side, junction, exit angle, exit known} of the CarPlay maneuver that is the same turn */
    static int[] kind(int event, int side, int angle, int number, boolean au) {
        boolean left = side == LEFT, right = side == RIGHT;
        switch (event) {
            case DEPART: return kind(11);
            case NAME_CHANGE: return kind(left ? 1 : right ? 2 : 5);
            case SLIGHT_TURN: return kind(left ? 49 : right ? 50 : NO_PICTURE);
            case TURN: return kind(left ? 1 : right ? 2 : NO_PICTURE);
            case SHARP_TURN: return kind(left ? 47 : right ? 48 : NO_PICTURE);
            case U_TURN: return new int[] {4, right ? 1 : 0, 0, 0, 0};
            // the ramp's side is in the exit's angle
            case ON_RAMP: return left ? new int[] {9, 0, 0, -22, 1} : right ? new int[] {9, 0, 0, 22, 1} : kind(9);
            case OFF_RAMP: return kind(left ? 22 : right ? 23 : 8);
            case FORK: return kind(left ? 13 : right ? 14 : NO_PICTURE);
            // straight on, but a toll gate's name is where the road leads, not what is ahead
            case MERGE: return new int[] {3, 0, WORDLESS, 0, 0};
            case ROUNDABOUT_ENTER: case ROUNDABOUT_EXIT: case ROUNDABOUT_ENTER_AND_EXIT: return roundabout(event, side, angle, number, au);
            case STRAIGHT: return kind(3);
            case FERRY_BOAT: case FERRY_TRAIN: return kind(15);
            case DESTINATION: return kind(left ? 24 : right ? 25 : 12);
            default: return kind(NO_PICTURE);
        }
    }

    private static int[] kind(int type) {
        return new int[] {type, 0, 0, 0, 0};
    }

    /**
     * Android Auto's angle is the way round, 0..360 from the entry: 180 is straight on. Korean phones give LEFT for the way round there
     * (anticlockwise); RIGHT is taken for clockwise. Without an angle the first three exits are taken for a quarter each.
     */
    private static int[] roundabout(int event, int side, int angle, int number, boolean au) {
        boolean cw = Gate.cw(au || side == RIGHT, side, angle, number);
        int a = angle >= 0 && angle <= 360 ? angle : angle < -1 && angle >= -360 ? -angle : number >= 1 && number <= 3 ? number * 90 : -1;
        // CarPlay's way out of one is a step of its own, with its own picture
        if (event == ROUNDABOUT_EXIT) return new int[] {7, cw ? 1 : 0, 0, 0, 0};
        int type = event == ROUNDABOUT_ENTER ? 6 : 28;
        if (a < 0) return new int[] {type, cw ? 1 : 0, 1, 0, 0};
        int exit = cw ? a - 180 : 180 - a;
        return new int[] {type, cw ? 1 : 0, 1, exit == -180 ? 180 : exit, 1};
    }
}
