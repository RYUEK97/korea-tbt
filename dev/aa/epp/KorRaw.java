package epp;

import android.util.Log;

import java.util.HashSet;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for Korea TBT on 2026-12-27 (approval 187).
 */

/**
 * What Android Auto gave, before KorAa makes anything of it, and the names that went to the cluster, for the drive record: lines "aa ...", so that a
 * drive can be played again. There are roads' names in them: only while the drive recorder is on (tbt_record=1; read once). A name stands last and
 * is called "road name", which epp's system log masks to the end of the line (KorMask). The destination's name is not written, as for CarPlay
 * (svc/record.sh): the text of a start or an arrival, and the same text wherever it comes again, is only told by its length.
 */
final class KorRaw {
    private static final int DEPART = 1, DESTINATION = 19, ACTIVE = 1, REROUTING = 3, LONGEST = 120;
    /** a test sets it */
    static Boolean on;
    private static boolean live;
    /** the last lines, each written again only when it changes */
    private static String turn = "", trip = "", name = "", end = "";
    private static final String[] AHEAD = {"", "", ""};
    private static final int[] METRES = {-1, -1, -1};
    /** the texts of this guidance's starts and arrivals */
    private static final HashSet<String> ENDS = new HashSet<String>();

    private KorRaw() {}

    /** the drive recorder is off */
    static boolean off() {
        if (on == null) on = "1".equals(KorSet.value("tbt_record"));
        return !on;
    }

    private static void say(String s) {
        Log.i("EPP-TBT", "aa " + s);
    }

    static synchronized void status(int s) {
        if (off()) return;
        boolean l = s == ACTIVE || s == REROUTING;
        if (l && !live) {
            turn = trip = name = end = "";
            for (int i = 0; i < 3; i++) {
                AHEAD[i] = "";
                METRES[i] = -1;
            }
            ENDS.clear();
        }
        live = l;
        say("status " + s);
    }

    /** the same turn given again is told as such: it counts for how long a turn is held */
    static synchronized void turn(int event, int side, int angle, int number, String text) {
        if (off()) return;
        String s = row(event, side, angle, number, text);
        say(s.equals(turn) ? "turn again" : "turn " + s);
        turn = s;
    }

    /**
     * 1.0.99 (approval 289), for the record only: the seconds to the turn that the phone gives with the distance (seconds(), just before it), beside
     * it: "distance M s S". Whether a distance that changes while its seconds stand still tells a camera's notice from the turn is tried on these
     */
    static synchronized void distance(int m) {
        if (!off()) say("distance " + m + (seconds >= 0 ? " s " + seconds : ""));
        seconds = -1;
    }

    private static int seconds = -1;

    static synchronized void seconds(int s) {
        seconds = s;
    }

    /** the way to the destination or the next stopover, and what else goes into the picture */
    static synchronized void trip(int metres, int point, boolean au, boolean miles) {
        if (off()) return;
        String s = "trip " + metres + " point " + point + (au ? " au" : "") + (miles ? " miles" : "");
        if (s.equals(trip)) return;
        trip = s;
        say(s);
    }

    /** k 0..2: the turns after the one ahead */
    static synchronized void ahead(int k, int event, int side, int angle, int number, String text) {
        if (off()) return;
        String s = row(event, side, angle, number, text);
        if (s.equals(AHEAD[k])) return;
        AHEAD[k] = s;
        say("ahead " + k + " " + s);
    }

    static synchronized void aheadMetres(int k, int m) {
        if (k < 0 || k > 2 || off() || m == METRES[k]) return;
        METRES[k] = m;
        say("ahead " + k + " distance " + m);
    }

    static synchronized void aheadEnd(int n) {
        if (off()) return;
        String s = "ahead end " + n;
        if (s.equals(end)) return;
        end = s;
        say(s);
    }

    /** the name field of the cluster and the HUD */
    static synchronized void name(String s) {
        if (off()) return;
        String l = "sent " + text(s);
        if (l.equals(name)) return;
        name = l;
        say(l);
    }

    private static String row(int event, int side, int angle, int number, String text) {
        if ((event == DEPART || event == DESTINATION) && text != null && text.length() > 0) ENDS.add(text);
        return "event " + event + " side " + side + " angle " + angle + " number " + number + " " + text(text);
    }

    private static String text(String s) {
        if (s == null) return "road name none";
        if (ENDS.contains(s)) return "road name hidden " + s.length();
        StringBuilder b = new StringBuilder("road name \"");
        for (int i = 0; i < s.length() && i < LONGEST; i++) {
            char c = s.charAt(i);
            b.append(c < ' ' ? ' ' : c == '"' ? '\'' : c); // one line, one pair of quotes
        }
        return b.append('"').toString();
    }
}
