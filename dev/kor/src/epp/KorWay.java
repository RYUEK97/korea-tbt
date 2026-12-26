package epp;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for Korea TBT on 2026-12-27 (approval 150).
 */

/**
 * Whether a "keep left" or "keep right" (iAP2 13, 14) is on a motorway: only there may it have the motorway fork's picture that KorFork picks
 * by the phone's lanes, as the same lanes are drawn at many keeps in town. The car's map tells when it knows the road into the turn. Without
 * it the phone's own turns do: the motorway begins with a toll gate, a change of motorway or a motorway's name, and ends with an exit or a
 * plain turn. Checked on all kept drives without the map: 15 keeps have such a picture, 8 on motorways and their ramps, 7 in town.
 * One file for both apps, as KorFork.
 */
final class KorWay {
    private static final int UNKNOWN = 0, TOWN = 1, RAMP = 2, MOTORWAY = 3;
    /** a turn with at most this much left as the next one came is passed: when the phone looks for another way the turns change farther out */
    private static final int PASSED_M = 100;
    /** the first keep after an exit is on the exit's ramp up to here; a toll gate or a motorway's name so close ahead belongs to the ramp there */
    static final int NEAR_M = 2000;

    /** the road after the last turn passed */
    private static int road;
    /** the turn ahead: its number, kind, the way left to it now and as it came up, whether it is a toll gate or names a motorway */
    private static int key = -1, kind, left, from;
    private static boolean toll, named;

    private KorWay() {}

    /** with every update: the turn ahead */
    static synchronized void turn(int k, int type, int junction, int metres, boolean gate, String text) {
        if (k != key) {
            if (key >= 0 && left <= PASSED_M) road = after(road, kind, toll, named);
            key = k;
            left = Integer.MAX_VALUE;
            from = 0;
            toll = named = false;
        }
        kind = junction == 1 ? 1 : type; // a roundabout is as good as a plain turn
        if (metres > 0) left = metres;
        from = Math.max(from, metres);
        toll |= gate; // some phones show the fee in place of the gate's name for a while
        named |= named(text);
    }

    /** the turn goes on under a new number */
    static synchronized void same(int k) {
        if (key >= 0) key = k;
    }

    static synchronized void end() {
        road = UNKNOWN;
        key = -1;
    }

    /** the road after a turn of this kind */
    private static int after(int road, int type, boolean toll, boolean named) {
        if (exit(type)) return RAMP;
        if (toll) return road == RAMP ? TOWN : MOTORWAY; // the gate behind an exit is the way out
        if (named || type >= 51 && type <= 53 || type == 9) return MOTORWAY;
        switch (type) {
            case 10: case 12: return road; // a stopover
            case 0: case 3: case 5: case 13: case 14: return road == RAMP ? TOWN : road;
            default: return TOWN;
        }
    }

    /**
     * Whether the keep ahead is on a motorway or its ramp. known: the map's road type of the road into it (0 a motorway), -1 when it does not
     * tell; next: the kind of the turn after it, -1 none, gate: whether that is a toll gate or names a motorway, and how far after it, below 0
     * when the phone does not tell
     */
    static synchronized boolean motorway(int known, int next, boolean gate, int nextM) {
        if (known >= 0) return known == 0;
        if (road == MOTORWAY || named || road == RAMP && from <= NEAR_M) return true;
        return exit(next) || next >= 51 && next <= 53 || gate && nextM >= 0 && nextM <= NEAR_M;
    }

    private static boolean exit(int type) {
        return type == 8 || type == 22 || type == 23;
    }

    static boolean named(String text) {
        return text.contains("고속도로") || text.contains("고속국도") || text.contains("도시고속");
    }
}
