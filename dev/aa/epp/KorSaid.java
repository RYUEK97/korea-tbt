package epp;

import android.util.Log;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for Korea TBT on 2026-12-29 (0.4.2, approval 268).
 */

/**
 * Log only: the words Android Auto's lanes would give ("좌회전 1,2차로", as CarPlay's), for the drive record. Nothing goes to the cluster and there is no
 * switch: no phone has given lanes yet, so the words are to be compared with a real drive first.
 */
final class KorSaid {
    private static String last = "";

    private KorSaid() {}

    /** with every update: a line when the turn or its words change */
    static void lanes(int index, int type, int metres) {
        try {
            String w = KorFork.words(type), s = "".equals(w) ? "" : index + " type " + type + " " + w;
            if (s.equals(last)) return;
            last = s;
            if (s.length() > 0) Log.i("EPP-TBT", "lane words auto, not shown: turn " + index + " type " + type + " m " + metres + " -> " + (w == null ? "not this turn's" : w));
        } catch (RuntimeException e) {
            // the turn without the line
        }
    }
}
