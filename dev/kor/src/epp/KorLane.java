package epp;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md.
 *
 * From HMG-Seogaemo (seogaemo, AGPL-3.0, 0e4b9bd), CpLaneFrame.java.src and CpTurns.java.src: laneIcon, LaneGlyphs, which Korea Projection
 * uses as well. Changed 2026-12-26 for Korea TBT: one class; the lane is worked out from the phone's angles here; an angle that only the
 * highlight has counts as an arrow of the lane too, as in HMG Phone Projection TBT (ch0iiih, AGPL-3.0, LaneGlyphs.java), since some map apps
 * give the arrow on the route nowhere else; side() is new.
 */

/** One lane as the cluster takes it: a status byte with two bits an arrow (1 white, 2 blue, 3 grey) and up to three pictures. */
final class KorLane {
    static final int WHITE = 1, BLUE = 2, GREY = 3;

    private static final int ST = 1, SLR = 2, R = 3, SHR = 4, UT = 5, SHL = 6, L = 7, SLL = 8;
    /** the arrows of a lane, and the pictures that lie over each other to draw them */
    private static final int[][][] SETS = {
        {{UT, L}, {10, 14}}, {{UT, SLL}, {10, 15}}, {{ST, L}, {9, 12}}, {{ST, SLL}, {9, 13}}, {{ST, SHL}, {9, 11}}, {{ST, UT}, {9, 10}},
        {{L, SLL}, {12, 13}}, {{ST, R}, {16, 18}}, {{ST, SLR}, {16, 19}}, {{ST, SHR}, {16, 17}}, {{R, SLR}, {18, 21}}, {{L, R}, {31, 32}},
        {{SLL, SLR}, {30, 33}}, {{UT, R}, {26, 32}}, {{UT, SLR}, {26, 33}}, {{L, ST, R}, {28, 22, 24}}, {{SLL, ST, R}, {30, 22, 24}},
        {{L, ST, SLR}, {28, 22, 33}}, {{SHL, ST, R}, {27, 22, 24}}, {{L, ST, SHR}, {28, 22, 25}}, {{SLL, ST, SLR}, {30, 22, 33}},
        {{L, SLL, ST}, {12, 13, 9}}, {{ST, SLR, R}, {16, 19, 18}}, {{UT, L, ST}, {26, 31, 22}}, {{UT, ST, R}, {26, 22, 24}},
        {{UT, L, R}, {26, 31, 32}},
    };

    /**
     * status: CarPlay's 0 not good, 1 good, 2 preferred, anything else as 1. Arrows on the route white (preferred: blue), the lane's
     * others grey; no arrow marked: all alike; status 0: all grey. {status byte, picture, picture, picture}
     */
    public static int[] lane(int status, int[] angles, int[] route) {
        int on = status == 2 ? BLUE : status == 0 ? GREY : WHITE, n = 0;
        int[] cls = new int[8];
        boolean[] hit = new boolean[8];
        boolean any = false;
        for (int pass = 0; pass < 2; pass++) {
            int[] from = pass == 0 ? angles : route;
            if (from == null) continue;
            for (int a : from) {
                if (a < -180 || a > 180) continue; // 1000: none
                int c = icon(a), i = 0;
                while (i < n && cls[i] != c) i++;
                if (i == n) cls[n++] = c;
                if (pass == 1) hit[i] = any = true;
            }
        }
        int[] r = new int[4];
        if (n == 0) {
            r[0] = on;
            return r;
        }
        boolean snap = false;
        int[][] row = find(cls, n, false);
        if (row == null) {
            row = find(cls, n, true);
            snap = row != null;
        }
        if (row == null) {
            // no such set: the arrow on the route alone, else the first
            int pick = 0;
            for (int i = n - 1; i >= 0; i--) if (hit[i]) pick = i;
            r[0] = on;
            r[1] = cls[pick];
            return r;
        }
        for (int j = 0; j < row[0].length; j++) {
            boolean lit = !any;
            for (int i = 0; i < n; i++) if (hit[i] && fold(cls[i], snap) == row[0][j]) lit = true;
            r[0] |= (lit ? on : GREY) << 2 * j;
            r[1 + j] = row[1][j];
        }
        return r;
    }

    /** the arrow a picture shows, as icon() numbers them; 0 none */
    static int arrow(int picture) {
        int c = picture;
        if (picture > SLL) for (int[][] row : SETS) for (int j = 0; j < row[1].length; j++) if (row[1][j] == picture) c = row[0][j];
        return c;
    }

    /** where a picture of a lane's arrow points: 0 straight on or none, -1 left, 1 right, 2 back or sharply to a side */
    static int side(int picture) {
        switch (arrow(picture)) {
            case 0: case ST: return 0;
            case SLR: case R: return 1;
            case SLL: case L: return -1;
            default: return 2;
        }
    }

    /** snap: slight and sharp turns count as the plain left and right */
    private static int fold(int c, boolean snap) {
        if (!snap) return c;
        return c == SLR || c == SHR ? R : c == SLL || c == SHL ? L : c;
    }

    private static int[][] find(int[] cls, int n, boolean snap) {
        int mask = 0, count = 0, first = 0;
        for (int i = 0; i < n; i++) {
            int c = fold(cls[i], snap);
            if ((mask & 1 << c) != 0) continue;
            mask |= 1 << c;
            if (count++ == 0) first = c;
        }
        if (count == 1) return new int[][] {{first}, {first}};
        for (int[][] row : SETS) {
            int m = 0;
            for (int c : row[0]) m |= 1 << c;
            if (m == mask) return row;
        }
        return null;
    }

    /** a lane angle (degrees, right positive) as the cluster's arrow */
    static int icon(int a) {
        boolean right = a >= 0;
        if (!right) a = -a;
        if (a <= 22) return ST;
        if (a <= 67) return right ? SLR : SLL;
        if (a <= 112) return right ? R : L;
        return a > 157 ? UT : right ? SHR : SHL;
    }

    private KorLane() {}
}
