package epp;

import android.util.Log;

import java.util.Arrays;
import java.util.HashMap;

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
    private static final HashMap<Integer, int[]> BY_INDEX = new HashMap<Integer, int[]>();
    /** what the phone gave of each lane, for the record */
    private static final String[] GIVEN = new String[8];
    private static final HashMap<Integer, String> TEXT = new HashMap<Integer, String>();
    /** where each lane of the message leads on the route: bits of the arrow classes 1..8 (icon) */
    private static final int[] WAY = new int[8];
    /** per lane set: {WAY of the lanes to take together, the first lane is one of them, the last is} */
    private static final HashMap<Integer, int[]> LEAD = new HashMap<Integer, int[]>();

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
            if (LEAD.size() > 64) LEAD.clear();
            LEAD.put(Integer.valueOf(index), new int[] {w, count > 0 && STATE[0] == want ? 1 : 0, count > 0 && STATE[count - 1] == want ? 1 : 0});
            if (TEXT.size() > 64) TEXT.clear();
            if (t == null) TEXT.remove(Integer.valueOf(index));
            else TEXT.put(Integer.valueOf(index), t);
            if (BY_INDEX.size() > 64) BY_INDEX.clear();
            BY_INDEX.put(Integer.valueOf(index), Arrays.copyOf(now, count));
        } catch (Throwable t) {
            KorErr.log("lanes " + index, t);
            // the name alone
        }
    }

    static synchronized int[] get(int index) {
        return BY_INDEX.get(Integer.valueOf(index));
    }

    static synchronized void clear() {
        count = 0;
        BY_INDEX.clear();
        TEXT.clear();
        LEAD.clear();
        shown = false;
        said = lane = out = null;
        keep();
    }

    // ---- the lanes to take as words, in turn with the road's name (the K7's cluster and HUD draw no lane arrows)

    /**
     * how long the name stands, then the lanes; the phone updates about once a second, at most two seconds apart. 1.6.9 (approval 34), again in 1.7.0 (approval 50, after 39 took them out):
     * name 4 s, lanes 2 s (until 1.6.8 5 s each). 1.7.1 (approval 51): lanes 3 s
     */
    private static final long NAME_MS = 4000L, LANE_MS = 3000L;
    /** "lanes to drive " (1.6.8, approval 29: until 1.6.7 "recommended lanes ", \ucd94\ucc9c\ucc28\ub85c) */
    private static final String WORD = "\uc9c4\ud589\ucc28\ub85c ";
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
     * 1.7.1 (approval 52): the word before the lanes by the phone's kind of the turn: "좌회전 2,3차로", "오른쪽 방향 3,4차로".
     * Not by the lanes' own arrows: at forks Naver Map marks them straight on (K7: 53 of 91 lane sets shown). A kind without
     * such a word (a roundabout and the like): WORD as until 1.7.0. The name field cuts a long text at its end by itself
     */
    static String lead(int type) {
        switch (type) {
            case 1: case 20: case 47:
                return "\uc88c\ud68c\uc804 "; // 좌회전
            case 2: case 21: case 48:
                return "\uc6b0\ud68c\uc804 "; // 우회전
            case 4: case 18: case 26:
                return "\uc720\ud134 "; // 유턴
            case 0: case 3: case 5:
                return "\uc9c1\uc9c4 "; // 직진
            case 13: case 22: case 49: case 52:
                return "\uc67c\ucabd \ubc29\ud5a5 "; // 왼쪽 방향
            case 14: case 23: case 50: case 53:
                return "\uc624\ub978\ucabd \ubc29\ud5a5 "; // 오른쪽 방향
            case THROUGH:
                return "\uc804\ubc29\uad50\ucc28\ub85c "; // 전방교차로
            default:
                return WORD;
        }
    }

    /**
     * 1.7.3 (approval 81): the lanes of a crossroad the route goes straight over before the turn shown (fits() says
     * they are not that turn's) as "전방교차로 2,3차로", in turn with the road's name as the turn's own lanes. Only a set whose lanes to
     * take all lead straight on and nowhere else (K7: 147 of the 176 sets refused, 24 of them with every lane good, so
     * without words; the other 29 have a lane to take that turns, mostly to the other side: refused as before). THROUGH: the kind that
     * stands for it in now() and lead(). The switch tbt_lane_ahead (default on) turns it off: then refused as until 1.7.2.2
     */
    static final int THROUGH = -2;
    private static final String SETTINGS = "/data/nemesis/epp/settings";
    /** the switch, read once (it applies after a restart); a test sets it */
    static Boolean aheadOn;

    static synchronized boolean aheadOn() {
        if (!wordsOn()) return false;
        if (aheadOn == null) {
            boolean on = true;
            try {
                java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(SETTINGS));
                try {
                    for (String l; (l = r.readLine()) != null;)
                        if (l.startsWith("tbt_lane_ahead=")) on = !"0".equals(l.substring(15).trim());
                } finally {
                    r.close();
                }
            } catch (Throwable e) {
                // no file yet: on
            }
            aheadOn = Boolean.valueOf(on);
        }
        return aheadOn.booleanValue();
    }

    /** 0.0.2 (approval 155): tbt_lane_words, on without a line: off, the road's name alone; the lanes' frames and the fork's picture stay */
    static Boolean wordsOn;

    private static boolean wordsOn() {
        if (wordsOn == null) wordsOn = !"0".equals(KorSet.value("tbt_lane_words"));
        return wordsOn;
    }

    /** whether the lanes to take of this set all lead straight on only: those of a crossroad passed straight */
    static synchronized boolean through(int index) {
        int[] l = LEAD.get(Integer.valueOf(index));
        return l != null && l[0] == AHEAD;
    }

    /**
     * WORD and "2,3\ucc28\ub85c" for the lanes marked preferred (2), else for the good ones (1) when there are others; null when the phone gave none
     * or all of them will do. Lanes count from the left, as signs and the phone's own words do. Only characters the K7 has shown in names:
     * a comma, no middle dot or tilde.
     */
    static String text(int[] state, int n) {
        int want = want(state, n), take = 0;
        for (int i = 0; i < n; i++) if (state[i] == want) take++;
        if (take == 0 || take == n) return null;
        StringBuilder s = new StringBuilder(WORD);
        for (int i = 0; i < n; i++) {
            if (state[i] != want) continue;
            if (s.length() > WORD.length()) s.append(',');
            s.append(i + 1);
        }
        return s.append("\ucc28\ub85c").toString();
    }

    /** the status of the lanes to take: preferred (2) when there is one, else good (1) */
    private static int want(int[] state, int n) {
        for (int i = 0; i < n; i++) if (state[i] == 2) return 2;
        return 1;
    }

    private static int way(int[] angles) {
        int w = 0;
        if (angles != null) for (int a : angles) if (a >= -180 && a <= 180) w |= 1 << KorLane.icon(a);
        return w;
    }

    private static final int AHEAD = 1 << 1, RIGHT = 1 << 2 | 1 << 3 | 1 << 4, BACK = 1 << 5, LEFT = 1 << 6 | 1 << 7 | 1 << 8;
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
                + (l[0] == AHEAD ? aheadOn() ? ": straight on, the junction ahead" : ": straight on, switched off" : ""));
        refused = k;
        return ok;
    }

    static boolean fits(int type, int way, boolean first, boolean last) {
        switch (type) {
            case 0: case 3: case 5:
                return way == 0 || (way & (AHEAD | 1 << 2 | 1 << 8)) != 0;
            case 1: case 20: case 47:
                return way != 0 ? (way & LEFT) != 0 : first || !last;
            case 4: case 18: case 26:
                return way != 0 ? (way & (LEFT | BACK)) != 0 : first || !last;
            case 2: case 21: case 48:
                return way != 0 ? (way & RIGHT) != 0 : last || !first;
            // a fork: its lanes may all be marked straight on, then their side tells
            case 13: case 49: case 52: case 22:
                return (way == 0 || (way & (LEFT | AHEAD)) != 0) && (first || !last);
            case 14: case 50: case 53: case 23:
                return (way == 0 || (way & (RIGHT | AHEAD)) != 0) && (last || !first);
            default:
                return true;
        }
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

    static synchronized String say(String name, long now) {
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
        if (l != null && l.startsWith(WORD)) l = lead(currentType) + l.substring(WORD.length());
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
