package epp;

import android.util.Log;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package. The lane itself is in KorLane.
 */

/**
 * CarPlay's lanes as they go to the cluster, and all of them as words in turn with the road's name, since the K7's cluster and HUD draw no
 * lane arrows.
 */
public final class KorLanes {
    private static int count;
    private static final int[] STATE = new int[8];
    /** the same lanes for the motorway fork's picture (KorFork.lane) */
    private static final int[] now = new int[8];
    /**
     * 1.0.99 (approval 296): the sets as they came, SETS of them at most: one more takes the oldest away. Until 1.0.3 the 65th cleared them all, the
     * one before it too, which may be the one on the display (most in one drive so far: 33)
     */
    private static final int SETS = 64;

    private static final class Sets<V> extends LinkedHashMap<Integer, V> {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, V> e) {
            return size() > SETS;
        }
    }

    private static final HashMap<Integer, int[]> BY_INDEX = new Sets<int[]>();
    /** what the phone gave of each lane, for the record */
    private static final String[] GIVEN = new String[8];
    private static final HashMap<Integer, String> TEXT = new Sets<String>();
    /** where each lane of the message leads on the route: bits of the arrow classes 1..8 (icon) */
    private static final int[] WAY = new int[8];
    /** per lane set: {WAY of the lanes to take together, the first lane is one of them, the last is} */
    private static final HashMap<Integer, int[]> LEAD = new Sets<int[]>();

    private KorLanes() {
    }

    /** a lane message begins */
    public static synchronized void begin() {
        count = 0;
    }

    /** one lane: {status byte, three arrow pictures}; status -1 when the phone gave none */
    public static synchronized int[] one(int status, int[] angles, int[] highlights) {
        try {
            int[] r = KorLane.lane(status, angles, highlights);
            if (count < STATE.length) {
                now[count] = KorFork.lane(r[0], r[1], r[2], r[3], false);
                WAY[count] = way(highlights) != 0 ? way(highlights) : way(angles);
                GIVEN[count] = status + ":" + degrees(angles) + "/" + degrees(highlights);
                STATE[count++] = status;
            }
            return r;
        } catch (Throwable t) {
            KorErr.log("lane " + count, t);
            // a plain lane below
        }
        return new int[] {status == 0 ? KorLane.GREY : KorLane.WHITE, 0, 0, 0};
    }

    /** the angles the phone gave, "-" for none */
    private static String degrees(int[] a) {
        StringBuilder s = new StringBuilder();
        if (a != null) for (int x : a) if (x >= -180 && x <= 180) s.append(s.length() > 0 ? "," : "").append(x);
        return s.length() == 0 ? "-" : s.toString();
    }

    /** the lane message is complete: the words for its lanes, under the phone's lane index (it counts up through a drive) */
    public static synchronized void end(int index) {
        try {
            String t = text(STATE, count);
            StringBuilder s = new StringBuilder("lanes index ").append(index).append(" count ").append(count).append(" status");
            for (int i = 0; i < count; i++) s.append(i == 0 ? " " : ",").append(STATE[i]);
            for (int i = 0; i < count; i++) s.append(i == 0 ? " way " : ",").append(Integer.toHexString(WAY[i] >> 1));
            Log.i("EPP-TBT", s.append(" -> ").append(t).toString());
            // 0.0.1 (approval 146): each lane as the phone gave it, status:angles/angles on the route
            s = new StringBuilder("lanes given ").append(index);
            for (int i = 0; i < count; i++) s.append(' ').append(GIVEN[i]);
            Log.i("EPP-TBT", s.toString());
            int want = want(STATE, count), w = 0;
            for (int i = 0; i < count; i++) if (STATE[i] == want) w |= WAY[i];
            LEAD.put(Integer.valueOf(index), new int[] {w, count > 0 && STATE[0] == want ? 1 : 0, count > 0 && STATE[count - 1] == want ? 1 : 0});
            if (t == null) TEXT.remove(Integer.valueOf(index));
            else TEXT.put(Integer.valueOf(index), t);
            BY_INDEX.put(Integer.valueOf(index), Arrays.copyOf(now, count));
        } catch (Throwable t) {
            KorErr.log("lanes " + index, t);
            // the name alone
        }
    }

    static synchronized int[] get(int index) {
        return BY_INDEX.get(Integer.valueOf(index));
    }

    /** 1.0.99 (approval 297): how many lanes the set has, 0 when it is not known */
    static synchronized int count(int index) {
        int[] l = BY_INDEX.get(Integer.valueOf(index));
        return l == null ? 0 : l.length;
    }

    static synchronized void clear() {
        count = 0;
        BY_INDEX.clear();
        TEXT.clear();
        LEAD.clear();
        shown = stayed = false;
        said = lane = out = null;
        keep();
    }

    // ---- the lanes to take as words, in turn with the road's name (the K7's cluster and HUD draw no lane arrows)

    /**
     * how long the name stands, then the lanes; the phone updates about once a second, at most two seconds apart. 1.6.9 (approval 34), again in 1.7.0 (approval 50, after 39 took them out):
     * name 4 s, lanes 2 s (until 1.6.8 5 s each). 1.7.1 (approval 51): lanes 3 s
     */
    private static final long NAME_MS = 4000L, LANE_MS = 3000L;
    private static boolean shown;
    private static int current = -1, currentType = -1;
    private static String said, lane;
    private static long since, nameAt;
    /** what went out last, and all of this as it was with the last turn shown (KorTbt.ZERO_MS) */
    private static String out, keptOut, keptSaid, keptLane;
    private static long keptSince, keptNameAt;

    static synchronized void keep() {
        keptOut = out;
        keptSaid = said;
        keptLane = lane;
        keptSince = since;
        keptNameAt = nameAt;
    }

    /** as it was: the name that belongs to the turn still shown, or null */
    static synchronized String back() {
        out = keptOut;
        said = keptSaid;
        lane = keptLane;
        since = keptSince;
        nameAt = keptNameAt;
        return out == null || out.length() == 0 ? null : out;
    }

    /** 1.8.0 (approval 106): what say() gave out last */
    static synchronized String sent() {
        return out;
    }

    /** 1.8.0 (approval 106): the name sent by KorTbt itself in place of what say() gave: it belongs to the turn just shown; the name comes first */
    static synchronized void put(String name) {
        out = name;
        said = lane = null;
        keep();
    }

    /**
     * 0.1.0 (approval 181): an enlarged picture is up, which says the lanes itself: the road's name when say() gave the lanes' words out in this
     * very update, before the picture was decided; null when the name stands already
     */
    static synchronized String alone() {
        if (out == null || said == null || !out.equals(lane) || out.equals(said)) return null;
        out = said;
        lane = null;
        keep();
        return out;
    }

    /** whether the phone shows lanes now, and which set: from each route guidance update */
    public static synchronized void now(boolean on, int index) {
        now(on, index, -1);
    }

    /** 1.7.1 (approval 52): and the phone's kind of the turn shown, for the word before the lanes (lead()) */
    public static synchronized void now(boolean on, int index, int type) {
        shown = on;
        current = index;
        currentType = type;
    }

    /**
     * 1.7.3 (approval 81): the lanes of a crossroad the route goes straight over before the turn shown (fits() says
     * they are not that turn's) as "전방교차로 2,3차로", in turn with the road's name as the turn's own lanes. Only a set whose lanes to
     * take all lead straight on and nowhere else (K7: 147 of the 176 sets refused, 24 of them with every lane good, so
     * without words; the other 29 have a lane to take that turns, mostly to the other side: refused as before). THROUGH: the kind that
     * stands for it in now() and lead(). 0.4.0 (approval 247): goes with tbt_lane_words; 1.3.3 beta (approval 399): with a
     * switch of its own again, tbt_lane_ahead
     */
    static final int THROUGH = KorSay.THROUGH;
    /** 0.0.2 (approval 155): tbt_lane_words, on without a line: off, the road's name alone; the lanes' frames and the fork's picture stay */
    static Boolean wordsOn;

    static synchronized boolean wordsOn() {
        if (wordsOn == null) wordsOn = !"0".equals(KorSet.value("tbt_lane_words"));
        return wordsOn;
    }

    /** 1.3.3 beta (approval 399): tbt_lane_ahead, on without a line: off, no words for the lanes of a crossroad ahead; the turn's own stay */
    static Boolean aheadOn;

    static synchronized boolean aheadOn() {
        if (aheadOn == null) aheadOn = !"0".equals(KorSet.value("tbt_lane_ahead"));
        return aheadOn;
    }

    /** whether the lanes to take of this set all lead straight on only: those of a crossroad passed straight */
    static synchronized boolean through(int index) {
        int[] l = LEAD.get(Integer.valueOf(index));
        return l != null && l[0] == AHEAD;
    }

    // the words themselves: epp/KorSay, one file with Android Auto's (0.4.2, approval 268)
    static String lead(int type) {
        return KorSay.lead(type);
    }

    static String text(int[] state, int n) {
        return KorSay.text(state, n);
    }

    private static int want(int[] state, int n) {
        return KorSay.want(state, n);
    }

    static boolean fits(int type, int way, boolean first, boolean last) {
        return KorSay.fits(type, way, first, last);
    }

    private static int way(int[] angles) {
        int w = 0;
        if (angles != null) for (int a : angles) if (a >= -180 && a <= 180) w |= 1 << KorLane.icon(a);
        return w;
    }

    private static final int AHEAD = KorSay.AHEAD;
    private static long refused = -1;

    /**
     * Whether the lanes are those of the turn on the display. Naver Map gives the lanes of the next crossroad also when the route only goes
     * straight over it and the turn shown comes after it (K7: "right in 817 m" with lanes 2,3,4 marked straight on).
     */
    static synchronized boolean fits(int type, int index) {
        int[] l = LEAD.get(Integer.valueOf(index));
        boolean ok = l == null || fits(type, l[0], l[1] != 0, l[2] != 0);
        long k = ok ? -1 : index * 64L + type;
        if (k != refused && !ok) Log.i("EPP-TBT", "lanes index " + index + " are not for type " + type
                + (l[0] == AHEAD ? wordsOn() && aheadOn() ? ": straight on, the junction ahead" : ": straight on, switched off" : ""));
        refused = k;
        return ok;
    }

    /** the name to show now: the road's, or in turn with it the lanes to take; none before the route is reached (KorTbt.blank) */
    public static synchronized String say(String name) {
        try {
            return say(name, System.nanoTime() / 1000000L);
        } catch (Throwable t) {
            KorErr.log("lanes' words", t);
            return name;
        }
    }

    /**
     * 1.0.99 (approval 300): the app asks for the name before it tells the turn (e/u.a: say(), then KorTbt.turn()). When the turn before is in
     * its last metres and its picture may stay (KorTbt.hold, approval 131) and the name is not that turn's road, the turn has most likely changed:
     * what stood beside the old picture stays for this update (KorTbt.staying). turn() then decides: the picture stays, and its name with it; or it
     * does not, and the new turn's name goes out right after (stayed(), told()). Until 1.0.3 the next turn's name went out first in every update
     * while the picture stayed, the old one's 0.03 s after it (K7, 4 of 4 such turns); nor do the next turn's lanes go out as words meanwhile
     */
    static synchronized String say(String name, long now) {
        String[] s = KorTbt.staying;
        stayed = s != null && (s[0] == null || !s[0].equals(name == null ? "" : name));
        return out = stayed ? s[1] : words(name, now);
    }

    private static boolean stayed;

    /** whether say() kept the old turn's name in this update; asked once by KorTbt.turn() */
    static synchronized boolean stayed() {
        boolean s = stayed;
        stayed = false;
        return s;
    }

    /** the name as say() gives it, for KorTbt itself: the turn is known there */
    static synchronized String told(String name, long now) {
        return out = words(name, now);
    }

    private static String words(String name, long now) {
        if (name == null || name.length() == 0) return name;
        if (KorTbt.blank || KorTbt.away) {
            said = lane = null;
            return "";
        }
        if (!KorTbt.on) {
            // the far picture has no name (1.8.0, approval 106: an empty one goes out with it, as the stock's); with the near one the name comes first
            said = lane = null;
            return KorTbt.farUp ? "" : name;
        }
        String l = shown && wordsOn() ? TEXT.get(Integer.valueOf(current)) : null;
        if (l != null && l.startsWith(KorSay.WORD)) l = lead(currentType) + l.substring(KorSay.WORD.length());
        boolean turned = !name.equals(said);
        if (turned) nameAt = now;
        said = name;
        if (l == null) {
            lane = null;
            return name;
        }
        // 1.7.4 (approval 85): the phone gave a movement in place of a road ("좌회전") and it is the word before
        // the lanes: "좌회전 1차로" says both, so it stands alone, not in turn with the name. A road's name and 전방교차로 as before
        String w = lead(currentType).trim();
        if (l.startsWith(w + " ") && name.trim().replace("U턴", "유턴").equals(w)) {
            lane = l;
            since = nameAt;
            return l;
        }
        // a new turn: its name first; new lanes later on the same turn: the lanes first
        if (turned || !l.equals(lane)) since = now - nameAt < NAME_MS ? nameAt : now - NAME_MS;
        lane = l;
        long at = (now - since) % (NAME_MS + LANE_MS);
        return at < NAME_MS ? name : l;
    }
}
