package epp;

import java.io.BufferedReader;
import java.io.FileReader;

/**
 * From xwtk/projection.turn-by-turn 1.4.6 (465fd88), AGPL-3.0. Changed for Korea TBT on 2026-12-27 (approval 159): tbt_roundabouts and tbt_offset
 * are not read here any more. Android Auto's roundabouts always turn as in the car's region; tbt_offset is epp/KorSet's.
 *
 * The settings of Turn-by-Turn Navigation Projection that the Android Auto app (GPM) reads. Read once, the first time the app's process asks: a
 * change takes effect at the next head unit start. /data/nemesis/epp/settings holds key=value lines: tbt=0 turns it off (a missing file or key
 * means on). 0.4.0 (approval 247): tbt_units is gone, the distances are in the car's unit.
 */
public final class Gate {
    private static final boolean TBT = !"0".equals(read("tbt"));

    private Gate() {}

    /**
     * Whether an Android Auto roundabout turns clockwise (cars drive on the left; au: an Australian head unit). Logs what Android Auto sent, to
     * check its angles.
     */
    public static boolean cw(boolean au, int side, int angle, int exit) {
        android.util.Log.i("EPP-TBT", "roundabout side=" + side + " angle=" + angle + " exit=" + exit + (au ? " clockwise" : " anticlockwise"));
        return au;
    }

    public static boolean tbt() {
        return TBT;
    }

    /** the car's unit (0 km, 1 miles) as it is: xwtk's part of the patched app asks here (GpmNaviTBTManager) */
    public static int units(int car) {
        return car;
    }

    /** the key's value, or null without one */
    private static String read(String key) {
        BufferedReader r = null;
        try {
            r = new BufferedReader(new FileReader("/data/nemesis/epp/settings"));
            for (String l; (l = r.readLine()) != null;)
                if (l.startsWith(key + "="))
                    return l.substring(key.length() + 1).trim();
        } catch (Exception e) {
            // no file yet, or unreadable: the default
        } finally {
            if (r != null)
                try {
                    r.close();
                } catch (Exception e) {
                }
        }
        return null;
    }
}
