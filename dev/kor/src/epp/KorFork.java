package epp;

import android.util.Log;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md.
 *
 * From HMG-Seogaemo (seogaemo, AGPL-3.0, 0e4b9bd), CpJunctions.java.src: which exits and keeps have an enlarged picture, what the lanes
 * must look like for it, and the pictures' numbers (select, exitLanes). Changed 2026-12-26 for Korea TBT: the lanes are read from the
 * frame that goes to the cluster, so that Android Auto's count as well; eight lanes and lanes with a sharp turn give no picture; the
 * picture for two exits in a row only when the second is close; the picture stays as it is in the last metres; the car's map goes first;
 * one file for both apps: the turn as plain numbers, each lane by its status byte and pictures (lane).
 */

/**
 * The enlarged picture of a motorway exit or fork by the phone's lanes, for when the car's own map says nothing of the turn. The stock
 * picks its picture from the map, so these are the usual shapes and not the very junction: one or two lanes that leave at one edge, and
 * the lanes that go on.
 * 0.3.3 (approval 229): public, because Android Auto's own class calls auto() and dropped() from another package
 */
public final class KorFork {
    /** the lane frame: 0xf1, lanes, 0, a status byte for each of up to 8 (two bits an arrow), three pictures for each from FIRST on */
    private static final int STATUS = 3, FIRST = 19, MOST = 8;
    /** the turn is this near: the phone may show the next one's lanes already */
    private static final int LAST_M = 30;
    /** an exit this close after an exit: the picture with both (the stock's combined turn pictures have the same limit) */
    static final int TWO_M = 300;

    /** a bit for each side a lane has an arrow to, and one for the route on it */
    private static final int LEFT = 1, RIGHT = 2, BACK = 4, ROUTE = 8;

    private static int[] lanes = {};
    /** the frame that came last, null without lanes (Android Auto) */
    private static byte[] frame;
    /** the turn the picture is for, and whether the map has known it */
    private static int key = -1;
    private static boolean mapped;
    private static int[] picture;

    private KorFork() {}

    /** Android Auto's lanes as they go to the cluster: only the blue ones are on the route */
    public static synchronized void auto(byte[] f) {
        int n = f == null || f.length < FIRST + 3 * MOST ? 0 : f[1];
        // there is room for eight: with more, those at the right edge are missing
        int[] l = new int[n < 0 || n >= MOST ? 0 : n];
        for (int i = 0; i < l.length; i++) l[i] = lane(f[STATUS + i], f[FIRST + 3 * i], f[FIRST + 3 * i + 1], f[FIRST + 3 * i + 2], true);
        lanes = l;
        frame = n < 1 || n > MOST ? null : f.clone();
        given(f, n);
    }

    private static String logged = "";

    /**
     * 0.1.0 (approval 184), log only: the lanes Android Auto gave, as they go to the cluster, for the record: "lanes auto COUNT" and for each
     * status:picture,picture,picture (KorLane's pictures; two bits of the status for each). The same as before: no line
     */
    private static void given(byte[] f, int n) {
        try {
            StringBuilder s = new StringBuilder("lanes auto ").append(n);
            for (int i = 0; i < n && i < MOST; i++)
                s.append(' ').append(f[STATUS + i] & 255).append(':').append(f[FIRST + 3 * i] & 255).append(',').append(f[FIRST + 3 * i + 1] & 255)
                        .append(',').append(f[FIRST + 3 * i + 2] & 255);
            once(s.toString());
        } catch (Throwable e) {
            // the lanes without the record
        }
    }

    /** 0.1.0 (approval 184), log only: lanes that came but do not go to the cluster (more than 8, or not to be read), as the phone's message has them */
    public static synchronized void dropped(String s) {
        once("lanes auto not shown " + (s.length() > 200 ? s.substring(0, 200) : s));
    }

    private static void once(String s) {
        if (s.equals(logged)) return;
        logged = s;
        Log.i("EPP-TBT", s);
    }

    /** where one lane leads: its status byte and pictures. blue: only a blue arrow is on the route (Android Auto), else every one but the grey */
    static int lane(int status, int a, int b, int c, boolean blue) {
        int l = 0;
        for (int j = 0; j < 3; j++) {
            int p = j == 0 ? a : j == 1 ? b : c, color = status >> 2 * j & 3;
            if (j > 0 && p == 0) break;
            int side = KorLane.side(p);
            l |= side == 0 ? 0 : side == 1 ? RIGHT : side == -1 ? LEFT : BACK;
            if (blue ? color == KorLane.BLUE : color != KorLane.GREY) l |= ROUTE;
        }
        return l;
    }

    /** the turn goes on under a new number */
    static synchronized void same(int k) {
        if (key >= 0) key = k;
    }

    static synchronized void end() {
        key = -1;
        picture = null;
    }

    /**
     * 0.4.2 (approval 268): the words for the lanes that came last, for a turn of this kind, as epp/KorLanes gives CarPlay's: "" without lanes to choose
     * from, null when they are not that turn's. Only a blue arrow is on the route
     */
    static synchronized String words(int type) {
        if (frame == null) return "";
        int n = frame[1], way = 0;
        int[] state = new int[n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < 3; j++) {
                int p = frame[FIRST + 3 * i + j];
                if (j > 0 && p == 0) break;
                if ((frame[STATUS + i] >> 2 * j & 3) != KorLane.BLUE) continue;
                state[i] = 2;
                if (p != 0) way |= 1 << KorLane.arrow(p);
            }
        String t = KorSay.text(state, n);
        if (t == null) return "";
        if (!KorSay.fits(type, way, state[0] == 2, state[n - 1] == 2)) {
            if (way != KorSay.AHEAD) return null;
            type = KorSay.THROUGH;
        }
        return KorSay.lead(type) + t.substring(KorSay.WORD.length());
    }

    /** the lanes that came last (Android Auto) */
    static synchronized int[] last() {
        return lanes;
    }

    /**
     * {road picture, arrow picture} for turn k, or null. With every update, also from far: once the map has known the turn (known), it is
     * the map's, also where the map has no picture. two: a right exit follows TWO_M behind at most. own: metres are the phone's for this turn.
     */
    static synchronized int[] at(int k, int type, int junction, boolean two, boolean known, boolean own, int metres, int[] l) {
        if (k != key) {
            key = k;
            mapped = false;
            picture = null;
        }
        mapped |= known;
        if (own && metres > LAST_M) picture = junction != 0 || l == null || l.length >= MOST ? null : select(type, two, l);
        return mapped ? null : picture;
    }

    /** exits, keeps and changes of motorway: the turns that can have such a picture */
    static boolean fork(int type) {
        return type == 8 || type == 13 || type == 14 || type == 22 || type == 23 || type >= 51 && type <= 53;
    }

    private static int[] select(int type, boolean two, int[] l) {
        if (!fork(type)) return null;
        int n = l.length, side = type == 13 || type == 22 || type == 52 ? LEFT : type == 14 || type == 23 || type == 53 ? RIGHT : 0;
        int right = side == LEFT ? 0 : leaving(l, RIGHT, true), left = side == RIGHT ? 0 : leaving(l, LEFT, true);
        if (right > 0 && left > 0) return null;
        if (right == 1) return n == 2 ? pair(10046, 10047) : two ? pair(10168, 10170) : pair(10193, 10194);
        if (right == 2) return n >= 4 ? pair(10320, 10322) : null;
        if (left == 1) return n >= 3 ? pair(10016, 10018) : null;
        if (left == 2) return null;
        // a keep away from an exit: the route goes on, the lanes at the other edge leave
        if (type == 13) {
            int exit = leaving(l, RIGHT, false);
            if (exit == 1) return n == 2 ? pair(10046, 10048) : pair(10193, 10195);
            if (exit == 2 && n >= 4) return pair(10320, 10323);
        } else if (type == 14 && leaving(l, LEFT, false) == 1) return n == 2 ? pair(10001, 10002) : pair(10016, 10017);
        return null;
    }

    /**
     * How many lanes leave at this edge, one or two, when the lanes show just that: the others have no arrow to a side, and the route is
     * only on the lanes that leave (take) or only on the others. 0 otherwise. A lane to turn back in is an ordinary road's.
     */
    private static int leaving(int[] l, int side, boolean take) {
        int n = l.length, exit = 0;
        while (exit < n && (l[side == RIGHT ? n - 1 - exit : exit] & side) != 0) exit++;
        if (exit == 0 || exit > 2 || exit == n) return 0;
        boolean route = false;
        for (int i = 0; i < n; i++) {
            boolean leaves = side == RIGHT ? i >= n - exit : i < exit, on = (l[i] & ROUTE) != 0;
            if ((l[i] & BACK) != 0 || !leaves && (l[i] & (LEFT | RIGHT)) != 0 || on && leaves != take) return 0;
            route |= on;
        }
        return route ? exit : 0;
    }

    static boolean rightExit(int type) {
        return type == 8 || type == 23 || type == 53;
    }

    private static int[] pair(int road, int arrow) {
        return new int[] {road, arrow};
    }
}
