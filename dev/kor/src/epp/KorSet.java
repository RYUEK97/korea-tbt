package epp;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for Korea TBT on 2026-12-27 (approvals 159, 160).
 */

/** Settings that count for both phones (/data/nemesis/epp/settings, read once: a change counts after a restart). One file for both apps. */
final class KorSet {
    /** tbt_offset: the choices' metres, off first */
    private static final int[] SHIFTS = {0, -20, -10, 10, 20};
    /** read when first asked for; a test sets them */
    static Integer shift;
    static Boolean angle;

    private KorSet() {}

    /** the distance to the turn as the cluster and the HUD get it, number and bar: the map lookup and the choice of pictures go by the phone's own */
    static int shift(int metres) {
        if (shift == null) {
            int i = 0;
            try {
                i = Integer.parseInt(value("tbt_offset"));
            } catch (NumberFormatException e) {
                // no such line: off
            }
            shift = i >= 0 && i < SHIFTS.length ? SHIFTS[i] : 0;
        }
        return metres <= 0 || shift == 0 ? metres : Math.max(1, metres + shift);
    }

    /** tbt_angle: whether the turn's angle goes out as the sub-info frame's compass; on without a line */
    static boolean angle() {
        if (angle == null) angle = !"0".equals(value("tbt_angle"));
        return angle;
    }

    /** the first line's value, as every reader of the file takes it, or "" */
    static String value(String key) {
        try {
            java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader("/data/nemesis/epp/settings"));
            try {
                for (String l; (l = r.readLine()) != null;)
                    if (l.startsWith(key + "=")) return l.substring(key.length() + 1).trim();
            } finally {
                r.close();
            }
        } catch (java.io.IOException e) {
            // no file yet
        }
        return "";
    }
}
