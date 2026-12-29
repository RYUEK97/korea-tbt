package epp;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for the K7 edition of this package; 0.4.2 (approval 268): taken out of epp/KorLanes as it was, so
 * that Android Auto's lanes are put into words by the same rules (epp/KorSaid).
 */

/** The lanes to take as words, "좌회전 1,2차로", and whether lanes belong to a turn. */
final class KorSay {
    /** "lanes to drive " (1.6.8, approval 29: until 1.6.7 "recommended lanes ", \ucd94\ucc9c\ucc28\ub85c) */
    static final String WORD = "\uc9c4\ud589\ucc28\ub85c ";
    /** the kind that stands for a crossroad the route goes straight over before the turn shown (KorLanes, 1.7.3, approval 81) */
    static final int THROUGH = -2;
    /** a way: a bit for each arrow, 1 << KorLane.icon */
    static final int AHEAD = 1 << 1, RIGHT = 1 << 2 | 1 << 3 | 1 << 4, BACK = 1 << 5, LEFT = 1 << 6 | 1 << 7 | 1 << 8;

    private KorSay() {}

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
    static int want(int[] state, int n) {
        for (int i = 0; i < n; i++) if (state[i] == 2) return 2;
        return 1;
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
}
