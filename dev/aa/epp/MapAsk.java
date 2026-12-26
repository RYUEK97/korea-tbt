package epp;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for Korea TBT on 2026-12-26.
 */

/** Which turns the car's map is asked about, and from how far on: the same for the one who asks (KorMap) and the question to epp/MapRead (KorNavi). */
final class MapAsk {
    /** the near picture of a motorway comes up at 1050 m and somewhat more at speed: from here on the road into the turn is of use */
    static final int ROAD_M = 1300;
    /** forks and ways onto a motorway; the side streets of a plain junction; farther than NEAR_M the phone's distance is too rough for most */
    static final int FAR_M = 5000, JUNCTION_M = 500, NEAR_M = 650;
    /** a next turn this far behind the turn ahead: anything, a plain junction's side streets */
    static final int NEXT_M = 1200, NEXT_JUNCTION_M = 600;
    /** the turn ahead is this near: a fork after it is looked for as far as FAR_M */
    private static final int CLOSE_M = 200;

    private MapAsk() {}

    /** an underpass, an overpass or a motorway exit (iAP2 maneuver types) */
    static boolean fork(int type) {
        return type == 3 || type == 8 || type == 13 || type == 14 || type == 22 || type == 23 || type >= 49 && type <= 53;
    }

    /** plain turns; roundabouts, U-turns and ramps have the stock's fixed pictures */
    static boolean plain(int type) {
        return type == 1 || type == 2 || type == 20 || type == 21 || type == 47 || type == 48;
    }

    /** way: the turn after it is a motorway's */
    static boolean asks(int type, int side, int junction, int metres, boolean way) {
        if (metres <= 0) return false;
        return metres <= ROAD_M || metres <= FAR_M && side == 0 && junction == 0 && (fork(type) || way && plain(type));
    }

    /** the turn after the one that is metres ahead, between metres behind that one */
    static boolean next(int type, int metres, int between) {
        if (between <= 0 || !fork(type) && !plain(type)) return false;
        return metres + between <= NEXT_M || metres <= CLOSE_M && between <= (fork(type) ? FAR_M : NEXT_M);
    }
}
