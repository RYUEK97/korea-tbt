package epp;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md.
 *
 * From Korea Projection 1.8.2 (StopDragon/HMG-API, branch korea-build, 85263cc, AGPL-3.0), hmgapi/mods/wireless/dipo/CpTurnsFit.java:
 * the near turn picture of a CarPlay maneuver and its side streets.
 * Changed 2026-12-26 for Korea TBT: package and class name; only the members used here are kept; types 52 and 53 (change of
 * motorway to a side) are forks and types 6 and 19 (into a roundabout, round it) take the roundabout picture where the exit is known.
 */

/** 카플레이 회전의 곧 회전 그림 */
final class KorNear {
    private static final int NEAR_EXIT_RIGHT = 17, NEAR_EXIT_LEFT = 18, NEAR_UTURN = 31;

    private KorNear() {}

    /**
     * nearDisplay + 출구 각도 칸이 실제로 왔는지(exitKnown, 2.4.11 TB-2). 회전교차로에서 각도 0은 "12시 출구"다(전에는 "각도 없음"과 같아
     * 곧 회전 32가 안 나가고 표에 없는 종류는 빈 그림 8이었다: #647). 다른 회전에서는 지금처럼 0을 "각도 없음"으로 본다
     */
    static int[] nearDisplay(int type, int side, int junction, int exit, int icon, boolean exitKnown) {
        switch (type) {
            // Korea TBT: a change of motorway to a side is a fork (a stock drive of 2026-12 showed 66 or 71, then 13)
            case 52: return new int[] { KorRules.NEAR_TURN, 14, KorRules.forkNear(true)[2] };
            case 53: return new int[] { KorRules.NEAR_TURN, 1, KorRules.forkNear(false)[2] };
            case 22: return new int[] { NEAR_EXIT_LEFT, -1, 36 };
            case 23: return new int[] { NEAR_EXIT_RIGHT, -1, 12 };
            case 8: case 51: {
                boolean left = exit < 0 || (exit == 0 && side == 1);
                return left ? new int[] { NEAR_EXIT_LEFT, -1, 36 } : new int[] { NEAR_EXIT_RIGHT, -1, 12 };
            }
            case 4: case 26: return new int[] { NEAR_UTURN, -1, side == 1 ? 12 : 36 };
            // 1.8.0: 갈림(13 왼쪽 유지, 14 오른쪽 유지)은 Y자 25가 아니라 회전 13 + 비스듬한 방향(왼쪽 337.5도 = 칸 45·비트 14,
            // 오른쪽 22.5도 = 칸 3·비트 1)이다. 옆길에는 다른 길 비트를 더한다(near(), forkOtherBit: 오른쪽 갈림 직진 비트 0,
            // 왼쪽 갈림 22.5도 비트 1). 근거: 니로 순정 내비 기록. 오른쪽 갈림은 13, dir 22.5, side 3(직진 + 22.5도),
            // 왼쪽 갈림은 13, dir 337.5, side 16386(22.5도 + 337.5도, 직진 없음, 세 번 모두)이었고 25는 한 번도 없었다
            // 2.4.11(1.8.2 TB-3): 폰 각도와 상관없이 순정 두 방향(KorRules.forkNear: 오른쪽 22.5도 비트 1·칸 3, 왼쪽 337.5도 비트 14·칸 45).
            // 순정 갈림 83곳이 모두 이 두 방향이었고 AA(각도 없음)와 같은 값이 된다. 전에는 비스듬한 범위의 폰 각도(예: 45도)를 썼다
            case 13: return new int[] { KorRules.NEAR_TURN, 14, KorRules.forkNear(true)[2] };
            case 14: return new int[] { KorRules.NEAR_TURN, 1, KorRules.forkNear(false)[2] };
            // 진입 램프(KorRules.onRampNear, near()가 직진 비트를 더함): 2.4.11(1.8.2 TB-6) 폰 각도가 왼쪽이면 순정 왼쪽 진입 13@337.5(162 뒤 1곳),
            // 오른쪽이면 13@22.5(161 뒤 3곳). 각도가 없으면 1.8.1 L-2(소유자 결정 Y-9)대로 오른쪽 모양: iAP2의 side는 통행 방향이지 램프가
            // 어느 쪽인지가 아니라 가를 수 없다(왼쪽 통행 side 1이면 거울)
            case 9: {
                boolean left = rampSide(exit, side) == KorRules.SIDE_LEFT;
                return left ? new int[] { KorRules.NEAR_TURN, 14, 45 } : new int[] { KorRules.NEAR_TURN, 1, 3 };
            }
            default: break;
        }
        // 2.4.11(1.8.2 TB-2): 회전교차로 나가기(7) = 순정 나가기 단계 13 + 오른쪽 22.5도(KorRules.roundaboutExitNear). 왼쪽 통행은 전처럼
        if (type == 7 && side == 0) {
            int[] e = KorRules.roundaboutExitNear();
            return new int[] { e[0], Integer.numberOfTrailingZeros(e[1]), e[2] };
        }
        if (roundabout(type, junction) || type == 7) {
            // 회전교차로: 출구 아이콘 그대로 + 막대, 방향은 출구 칸
            if (icon == KorRules.NO_ICON || icon <= 0) return null;
            // 2.4.10(1.8.1 L-1): 오른쪽 통행(side 0)이고 출구 각도를 알면 순정처럼 32 + 출구 칸. 옆길은 near()가 출구 비트와 폰이 준 다른 길
            // 각도로 채운다. 들어가기(6)는 출구를 모르므로, 각도가 없으면 지금처럼 출구 아이콘.
            // 2.4.11(1.8.2 TB-2): 출구 각도는 순정처럼 45도 칸으로 묶고(KorRules.roundaboutNear), 각도 칸이 0으로 온 12시 출구도 32
            // Korea TBT: 들어가기(6)도 각도가 있으면 같고, 회전교차로 유턴(19)은 각도가 없으면 뒤쪽 출구
            if (side == 0 && (type == 19 || exitKnown && (type != 6 || exit != 0))) {
                int[] r = KorRules.roundaboutNear(type == 19 && exit == 0 ? 180 : exit);
                return new int[] { r[0], Integer.numberOfTrailingZeros(r[1]), r[2] };
            }
            return new int[] { icon, exitBit(exit), exitSlot(exit) };
        }
        int dir;
        switch (type) {
            case 1: case 20: dir = 36; break;
            case 2: case 21: dir = 12; break;
            case 47: dir = 30; break;
            case 48: dir = 18; break;
            case 49: dir = 42; break;
            case 50: dir = 6; break;
            case 3: case 5: case 9: dir = 0; break;
            default: return null;   // 0 회전 없음, 10·12·24·25·27 목적지, 11·18 출발, 15~17 페리
        }
        // 2.4.4 후보(나): 종류의 기본 방향도 각도로 옆길 비트를 구한다(왼쪽 36 = 270도 = 비트 11, 칸÷3이 아님)
        return exit != 0 ? new int[] { KorRules.NEAR_TURN, exitBit(exit), exitSlot(exit) } : new int[] { KorRules.NEAR_TURN, KorRules.streetBit((int) (dir * 7.5f)), dir };
    }

    /** 나가는 길의 옆길 비트 번호: 보통 streetBit, 뒤쪽이면 179도 이하 7, 그 밖 8(순정 SetSideStreetBit) */
    static int exitBit(int exit) {
        int b = KorRules.streetBit(exit);
        if (b >= 0) return b;
        int cw = ((exit % 360) + 360) % 360;
        return cw <= 179 ? 7 : 8;
    }

    /**
     * 옆길 비트(16비트): 교차로의 다른 길 각도(iAP2 item 10)와 나가는 길(방향 칸)의 비트. 나가는 길이 뒤쪽이면 비트 7(179도
     * 이하) 또는 8(순정). 다른 길 각도가 없으면 나가는 길 비트만(차-3에서 나가는 길 비트가 주황으로 그려짐, V-9).
     */
    static int sideBits(int[] angles, int exitBit) {
        int bits = 0;
        if (angles != null) {
            for (int a : angles) {
                int b = KorRules.streetBit(a);
                if (b >= 0) bits |= 1 << b;
            }
        }
        if (exitBit >= 0 && exitBit <= 15) bits |= 1 << exitBit;
        return bits & 0xFFFF;
    }

    /**
     * 나가는 길 각도(도, 들어온 방향 기준, 오른쪽 +)의 방향 칸(7.5도 단위, 비트 칸의 가운데 각도): 오른쪽 비트 n(1~7)이면 3n,
     * 왼쪽 비트 n(8~14)이면 3(n + 1)(뒤쪽에 비트가 없어 한 칸 당겨짐: 270도 = 비트 11·칸 36, 247.5도 = 비트 10·칸 33),
     * 뒤쪽이면 21·27(순정 SetSideStreetBit). 2.4.4 후보(나): 전에는 늘 3n이었다
     */
    static int exitSlot(int exit) {
        int b = KorRules.streetBit(exit);
        if (b >= 0) return b <= 7 ? 3 * b : 3 * (b + 1);
        int cw = ((exit % 360) + 360) % 360;
        return cw <= 179 ? 21 : 27;
    }

    static int rampSide(int exit, int side) {
        if (exit < 0) return KorRules.SIDE_LEFT;
        if (exit > 0) return KorRules.SIDE_RIGHT;
        return side == 1 ? KorRules.SIDE_LEFT : KorRules.SIDE_NONE;
    }

    /** 갈림(iAP2 ManeuverType 13 왼쪽 유지, 14 오른쪽 유지): 곧 회전 그림은 13, 옆길에 다른 길 비트를 더한다(1.8.0) */
    static boolean fork(int type) {
        return type == 13 || type == 14;
    }

    /** D를 고속도로 값(1050m)으로 쓰는 종류: 고속도로 출구·출구 램프·고속도로 바꾸기(iAP2는 도로 종류를 주지 않음) */
    static boolean expressway(int type) {
        return type == 8 || type == 22 || type == 23 || type == 51 || type == 52 || type == 53;
    }

    /** 회전교차로인지(오른쪽 통행·왼쪽 통행 모두): 교차로 종류 1, 들어가기 6, 회전교차로 유턴 19, 출구 번호 28~46. 나가기(7)는 따로 본다 */
    static boolean roundabout(int type, int junction) {
        return junction == 1 || type == 6 || type == 19 || (type >= 28 && type <= 46);
    }
}
