package epp;

import com.hkmc.cluster.NavigationCluster;

/**
 * From xwtk/projection.turn-by-turn 1.4.6 (465fd88), AGPL-3.0. Changed for Korea TBT on 2026-12-27 (approvals 158, 160): only the sub-info frame
 * is left, and it takes the turn's angle from epp/KorTurn. What went with the rest, projection icons made into the native turn pictures with
 * their side streets and bar, epp/KorTurn does by itself and never called.
 */
public final class ArHud {
    private ArHud() {}

    /** Wraps NavigationCluster.updateTBTSubInfo: the stock navigation sends a shown turn's angle as the compass. */
    public static void subInfo(NavigationCluster cluster, float distance, int distanceError, int unit, int hours, int minutes, int timeType,
            int timeFormat, float compass, int compassError, int estPoint) {
        int turn = KorTurn.angle();
        cluster.updateTBTSubInfo(distance, distanceError, unit, hours, minutes, timeType, timeFormat, turn < 0 ? compass : turn * 7.5f,
                turn < 0 ? compassError : 0, estPoint);
    }
}
