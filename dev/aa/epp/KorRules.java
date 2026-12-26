package epp;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md.
 *
 * From Korea Projection 1.8.2 (StopDragon/HMG-API, branch korea-build, 85263cc, AGPL-3.0), hmgapi/mods/wireless/dipo/StockTbt.java:
 * the picture numbers, directions and side streets the Korean stock navigation uses.
 * Changed 2026-12-26 for Korea TBT: package and class name; only the members used here are kept.
 */

/** 순정 길안내 번호 규칙 */
final class KorRules {
    private KorRules() {}

    /** 상황의 쪽: 모름, 왼쪽, 오른쪽 */
    static final int SIDE_NONE = 0, SIDE_LEFT = 1, SIDE_RIGHT = 2;

    /** 곧 회전 표시 번호(순정 SetCase*): 회전 지점 13, 회전교차로(오른쪽 통행) 32, 왼쪽 고가 44, 지하차도 46, 요금소 178 */
    static final int NEAR_TURN = 13, NEAR_ROUNDABOUT_R = 32, NEAR_OVERPASS_L = 44, NEAR_UNDERPASS = 46;

    /** 요금소: 멀리·곧·HUD 목록 모두 178(순정 10곳·4차종, 181~184는 0번) */
    static final int TOLL = 178;

    /** 도착 3, 그림 없음 8, 직진 65 */
    static final int ARRIVED = 3, NO_ICON = 8, STRAIGHT = 65;

    /** 곧 회전 D(m): 일반 350, 고속도로 출구·요금소 1050 */
    static final int D_GENERAL = 350, D_EXPRESSWAY = 1050;

    /**
     * 각도(들어온 방향 기준 시계 방향, 도)의 옆길 비트 번호(순정 SetSideStreetBit): 직진(348~12도) 0, 뒤쪽(180도 ±12도) -1,
     * 오른쪽 12~168도는 22.5도 칸마다 비트 1~7, 왼쪽 192~348도는 그 거울로 비트 14~8(270도 = 비트 11)
     */
    static int streetBit(int angle) {
        int cw = ((angle % 360) + 360) % 360;
        if (cw >= 348 || cw <= 12) return 0;
        if (cw > 168 && cw < 192) return -1;
        if (cw < 180) return Math.min(7, (int) ((cw - 12) / 22.5) + 1);
        return 15 - Math.min(7, (int) ((360 - cw - 12) / 22.5) + 1);
    }

    /** 옆길 비트 번호의 방향 칸(7.5도 단위): 오른쪽 비트 n이면 3n, 왼쪽 비트 n(8~14)이면 3(n + 1) */
    static int slotOf(int bit) {
        return bit <= 7 ? 3 * bit : 3 * (bit + 1);
    }

    /**
     * 출구 시계 각도(0 = 12시, 90 = 3시, 270 = 9시)를 순정처럼 45도 칸(0·45·…·315)으로 묶는다. 순정 14곳에서 dir과 옆길 비트가 모두
     * 45도 칸이었다(비트 0·2·4·6·9·11·13). 카플레이 출구 -30도와 AA 호 210(둘 다 10시 반 쪽)이 같은 값이 되게 한다
     */
    static int roundaboutClock(int cw) {
        int a = ((cw % 360) + 360) % 360;
        return ((a + 22) / 45 % 8) * 45;
    }

    /**
     * 회전교차로 멀리·HUD 첫 칸 그림(A 계열): 0 → 96, 45 → 97, 90 → 99, 225 → 104, 270 → 105, 315 → 107(순정 기록 HUD 10곳·멀리 5곳).
     * 135 → 100, 180 → 102는 순정 DiPO 표 값(기록에는 없음). 98·101·103·106은 순정이 쓰지 않는다(전에 AA가 225·315도에 103·106을,
     * 카플레이가 -45도에 104를 냈다: #226·#685)
     */
    static int roundaboutFar(int cw) {
        switch (roundaboutClock(cw)) {
            case 0: return 96;
            case 45: return 97;
            case 90: return 99;
            case 135: return 100;
            case 180: return 102;
            case 225: return 104;
            case 270: return 105;
            default: return 107;
        }
    }

    /**
     * 회전교차로 곧 회전 {32, 출구 옆길 비트(값), 방향 칸}. 순정은 곧 회전에 늘 32를 쓰고(14곳, 33은 0번) dir = 출구 시계 각도,
     * 옆길에 출구 비트가 있다. 12시 출구(0도)도 32·dir 0·비트 0이다(14곳 중 6곳, #647). 뒤쪽(180도)은 순정 SetSideStreetBit대로 비트 8·칸 27
     */
    static int[] roundaboutNear(int cw) {
        int c = roundaboutClock(cw);
        if (c == 180) return new int[] { NEAR_ROUNDABOUT_R, 1 << 8, 27 };
        int b = streetBit(c);
        return new int[] { NEAR_ROUNDABOUT_R, 1 << b, slotOf(b) };
    }

    /**
     * 회전교차로 나가기 단계(카플레이 종류 7, AA ROUNDABOUT_EXIT). 순정은 32 뒤에 따로 13 + 오른쪽 비스듬한 방향을 낸다(12곳, 22.5도가 가장
     * 많음, 5~50m, 막대 10). 33(왼쪽 통행 그림)이나 빈 그림 8이 아니다. 곧 회전 {13, 22.5도 비트 1, 칸 3}
     */
    static int[] roundaboutExitNear() {
        return new int[] { NEAR_TURN, 1 << 1, 3 };
    }

    /** 나가기 단계의 멀리 그림: 순정은 이 단계를 5~50m에서만 보여 멀리 꼴이 없다. 곧 회전 13@22.5와 짝인 오른쪽 약간 66(갈림과 같은 짝) */
    static int roundaboutExitFar() {
        return 66;
    }

    /** 갈림 멀리 그림: 오른쪽 66, 왼쪽 71(순정 48곳). 25·173·174는 순정에 0번 */
    static int forkFar(boolean left) {
        return left ? 71 : 66;
    }

    /**
     * 갈림 곧 회전 {13, 옆길 비트(값), 방향 칸}: 오른쪽 13@22.5(칸 3, 비트 1 + 다른 길 직진 비트 0 = 3, 순정 64곳에서 가장 흔함),
     * 왼쪽 13@337.5(칸 45, 비트 14 + 다른 길 22.5도 비트 1 = 16386, 순정 19곳 중 8곳. 16385도 11곳)
     */
    static int[] forkNear(boolean left) {
        return left ? new int[] { NEAR_TURN, (1 << 14) | (1 << 1), 45 } : new int[] { NEAR_TURN, (1 << 1) | 1, 3 };
    }

    /** 진입 램프 멀리 그림: 오른쪽 161, 왼쪽 162, 모름 160(순정 GPM 표, 순정 기록 161 3곳·162 1곳) */
    static int onRampFar(int side) {
        return side == SIDE_RIGHT ? 161 : side == SIDE_LEFT ? 162 : 160;
    }

    /**
     * 진입 램프 곧 회전 {13, 옆길 비트(값), 방향 칸}: 왼쪽은 13@337.5·옆길 16385(비트 0·14, 순정 162 뒤 1곳),
     * 오른쪽과 모름은 13@22.5·옆길 3(비트 0·1, 순정 161 뒤 3곳). 모름을 오른쪽 모양으로 두는 것은 1.8.1 L-2 결정(각도를 주지 않는 앱,
     * 오른쪽 통행 한국에서는 오른쪽 진입이 흔함)이다
     */
    static int[] onRampNear(int side) {
        return side == SIDE_LEFT ? new int[] { NEAR_TURN, 1 | (1 << 14), 45 } : new int[] { NEAR_TURN, 1 | (1 << 1), 3 };
    }

    static final String[] UNDERPASS_WORDS = { "지하차도", "지하도로" }, OVERPASS_WORDS = { "고가차도", "고가도로" };

    /** 요금소로 보는 낱말. 순정 이름 줄 21곳은 모두 "톨게이트"였다. "TG"는 다른 글에 섞일 수 있어 넣지 않는다 */
    static final String[] TOLL_WORDS = { "톨게이트", "요금소" };

    /** 요금소를 지난 뒤·그쪽 방면의 안내일 수 있는 낱말: 하나라도 있으면 요금소로 보지 않는다 */
    static final String[] TOLL_NOT_WORDS = { "지나", "통과 후", "방면", "입구", "앞", "옆길" };

    static boolean has(String s, String[] words) {
        if (s == null || s.length() == 0) return false;
        for (String w : words) if (s.indexOf(w) >= 0) return true;
        return false;
    }

    /**
     * 직진류 안내(카플레이 종류 0·3·5, AA 직진·방향 없는 이름 바뀜)가 요금소인지: 요금소 낱말이 있고 부정 낱말이 없음(소유자 결정 Q-4).
     * 회전·출구·갈림 안내는 낱말이 있어도 요금소로 보지 않는다(부르는 쪽이 직진류만 묻는다)
     */
    static boolean toll(String text) {
        return has(text, TOLL_WORDS) && !has(text, TOLL_NOT_WORDS);
    }
}
