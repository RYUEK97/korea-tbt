package epp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.util.Log;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for Korea TBT on 2026-12-26; the broadcasts are those of epp/KorTbt, epp/Stock and
 * epp/MapRead of this package.
 */

/**
 * Android Auto's side of what the car's own navigation app does for the phone's guidance: it puts the turn's bar into its camera frame and keeps
 * its own turn frames back while the arrival flag stands (epp/Stock), and it looks at its map (epp/MapRead). CarPlay's side is in epp/KorTbt.
 */
final class KorNavi {
    private static final String TAG = "EPP-TBT", NAVI = "com.mnsoft.navi", BAR = "epp.tbt.BAR", HOLD = "epp.tbt.HOLD", ASK = "epp.tbt.MAP",
            ANSWER = "epp.tbt.MAPR";
    /** the same bar again after so long: the navigation app may have started anew */
    private static final long RESEND_MS = 3000L;
    /** turns' numbers as the map sees them: apart from CarPlay's */
    private static final int TURNS = 0x40000000, NEXT = 0x50000000;
    /** kinds of question (epp/MapRead): the road into the turn only */
    private static final int ROAD_ONLY = 63;
    /** how far out a turn is asked about: a plain one, a motorway's, one that can lead under or over a road */
    private static final int NEAR_M = 650, FAR_M = 1200, GRADE_M = 5000;

    private static volatile Context context;
    private static int bar = -1;
    private static boolean toll, guiding;
    private static long barAt;

    private KorNavi() {}

    static void context(Context c) {
        if (c == null || context != null) return;
        Context a = c.getApplicationContext();
        context = a == null ? c : a;
    }

    private static long now() {
        return System.nanoTime() / 1000000L;
    }

    /** a guidance starts or ends: the recorder (svc/record.sh) goes by this line */
    static synchronized void guiding(boolean on) {
        if (on == guiding) return;
        guiding = on;
        Log.i(TAG, "aa guidance " + (on ? 1 : 0));
    }

    /** 1.0.3 (approval 287): the phone is there: the navigation prepares its map reader (epp/MapRead) and answers the first question sooner */
    static void ready() {
        Intent i = new Intent(ASK);
        i.putExtra("ready", true);
        send(i);
    }

    /** the turn's bar, 10 to 100, 0 for a far picture, -1 without guidance */
    static synchronized void bar(int b, boolean gate) {
        long now = now();
        if (b == bar && gate == toll && (b < 0 || now - barAt < RESEND_MS)) return;
        bar = b;
        toll = gate;
        barAt = now;
        Intent i = new Intent(BAR);
        i.putExtra("bar", b);
        i.putExtra("tg", gate ? 1 : 0);
        send(i);
    }

    /** the arrival flag stands for so long; 0: no more */
    static void hold(int ms) {
        Intent i = new Intent(HOLD);
        i.putExtra("ms", ms);
        send(i);
    }

    // ---- how far the car goes on (approval 281)

    /** the position the car's navigation tells all apps about every second; listened to only while the destination is close */
    private static final String GPS = "com.hkmc.telematics.gis.action.NAVI_GPS_CHANGED", LAT = "com.hkmc.telematics.gis.extra.LAT",
            LON = "com.hkmc.telematics.gis.extra.LON";
    /** a shorter way is a standing car's wobble; a longer one between two positions a jump */
    private static final double STEP_M = 5, JUMP_M = 100;
    private static BroadcastReceiver places;
    private static double fromLat = Double.NaN, fromLon, gone;
    private static boolean placed;

    /** counts the car's way from now on, or stops that */
    static synchronized void track(boolean on) {
        gone = 0;
        placed = false;
        Context c = context;
        if (c == null || on == (places != null)) return;
        try {
            if (on) {
                fromLat = Double.NaN;
                BroadcastReceiver r = new BroadcastReceiver() {
                    @Override public void onReceive(Context c, Intent i) {
                        place(i.getDoubleExtra(LAT, Double.NaN), i.getDoubleExtra(LON, Double.NaN));
                    }
                };
                c.registerReceiver(r, new IntentFilter(GPS));
                places = r;
            } else {
                BroadcastReceiver r = places;
                places = null;
                c.unregisterReceiver(r);
            }
        } catch (RuntimeException e) {
            // no way is known: the longer wait counts
        }
    }

    static synchronized void place(double lat, double lon) {
        if (!(Math.abs(lat) <= 90) || !(Math.abs(lon) <= 180) || lat == 0 && lon == 0) return;
        placed = true;
        double north = (lat - fromLat) * 111320.0, east = (lon - fromLon) * 111320.0 * Math.cos(Math.toRadians(lat)), d = Math.sqrt(north * north + east * east);
        if (d < STEP_M) return;
        if (d <= JUMP_M) gone += d;
        fromLat = lat;
        fromLon = lon;
    }

    /** metres the car has gone since track(true), -1 when no position came */
    static synchronized int moved() {
        return placed ? (int) gone : -1;
    }

    private static boolean send(Intent i) {
        Context c = context;
        if (c == null) return false;
        try {
            i.setPackage(NAVI);
            i.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
            c.sendBroadcast(i);
            return true;
        } catch (RuntimeException e) {
            // the turn itself goes on
            return false;
        }
    }

    // ---- the map

    private static final Object LOCK = new Object();
    private static boolean listening;
    /** the question that waits, and its answer */
    private static int waiting;
    private static String answer;
    /** the phone's last step (KorMap.step) of the turn asked about */
    private static int stepTurn, step, stepM, stepV;
    private static long stepAt;

    /** 0.3.0 (approval 219), for the drive record: the phone's text of the turn asked about, sent with the question only while the recorder is on */
    private static int roadTurn;
    private static String road = "";

    static synchronized void road(int turn, String text) {
        roadTurn = turn;
        road = text;
    }

    private static synchronized String road(int turn) {
        return turn == roadTurn ? road : "";
    }

    /**
     * KorMap's question, "2 turn type side junction exit known metres own step at way ntype nexit nknown nmetres", put to epp/MapRead, and its
     * answer as KorMap reads it: "2 turn far near streets direction road arrow kind link", then the next turn's "far near streets direction road
     * arrow". null when none comes in so many ms. On KorMap's own thread.
     */
    static String map(String line, int kmh, int ms) {
        int[] q = numbers(line);
        if (q == null || q[0] != 2 || context == null) return null;
        long now = now();
        if (q[9] > 0 || q[1] != stepTurn) {
            stepTurn = q[1];
            step = q[9];
            stepM = q[10];
            stepV = kmh * 1000 / 36;
            stepAt = now;
        }
        Intent i = question(q, now);
        int id = i.getIntExtra("id", 0);
        synchronized (LOCK) {
            waiting = id;
            answer = null;
            if (!listening) {
                try {
                    context.registerReceiver(new BroadcastReceiver() {
                        @Override public void onReceive(Context c, Intent i) {
                            answered(i);
                        }
                    }, new IntentFilter(ANSWER));
                } catch (RuntimeException e) {
                    return null;
                }
                listening = true;
            }
            if (!send(i)) return null;
            try {
                for (long left = ms; answer == null && left > 0; left = now + ms - now()) LOCK.wait(left);
            } catch (InterruptedException e) {
                // as without an answer
            }
            waiting = 0;
            return answer == null ? null : "2 " + q[1] + answer;
        }
    }

    private static int[] numbers(String line) {
        String[] f = line.split(" ");
        if (f.length != 16) return null;
        int[] q = new int[16];
        for (int i = 0; i < 16; i++) q[i] = Integer.parseInt(f[i]);
        return q;
    }

    static Intent question(int[] q, long now) {
        int type = q[2], m = q[7];
        boolean way = q[11] != 0, simple = type != 0 && q[3] == 0 && q[4] == 0;
        boolean plain = simple && MapAsk.plain(type) && (m <= NEAR_M || way), fork = simple && MapAsk.fork(type);
        Intent i = new Intent(ASK);
        i.putExtra("to", context == null ? "" : context.getPackageName());
        i.putExtra("id", TURNS | q[1]);
        // 1.2.2 (approval 358): a roundabout with its way out known
        boolean ring = type != 0 && type != 7 && q[3] == 0 && q[4] == 1 && q[6] != 0 && m <= NEAR_M;
        i.putExtra("type", plain || fork || ring ? type : ROAD_ONLY);
        i.putExtra("junction", ring ? 1 : 0);
        i.putExtra("exit", q[5]);
        i.putExtra("has", q[6] != 0);
        i.putExtra("m", m);
        i.putExtra("limit", (plain || ring) && m <= NEAR_M ? NEAR_M : plain || grade(type) ? GRADE_M : FAR_M);
        // not the turn's own distance: the road it leads to is not the one into this turn
        i.putExtra("wait", q[8] == 0);
        if (step > 0) {
            int age = (int) Math.max(0L, Math.min(600000L, now - stepAt));
            i.putExtra("est", stepM);
            i.putExtra("estage", age);
            i.putExtra("estv", stepV);
            i.putExtra("stepage", age);
            i.putExtra("step", step);
            i.putExtra("chain", TURNS | q[1]);
        }
        String text = road(q[1]);
        if ((plain || fork) && text.length() > 0) i.putExtra("name", text); // 1.3.2 beta (approval 396): with the recorder off too
        if (q[12] != 0) {
            i.putExtra("nid", NEXT | (q[1] & 0xfff) << 16 | ((q[12] * 31 + q[13]) * 31 + q[15]) & 0xffff);
            i.putExtra("ntype", q[12]);
            i.putExtra("nexit", q[13]);
            i.putExtra("nhas", q[14] != 0);
            i.putExtra("nm", q[15]);
        }
        return i;
    }

    private static boolean grade(int type) {
        return type == 3 || type == 13 || type == 14 || type == 49 || type == 50 || type == 52 || type == 53;
    }

    static void answered(Intent i) {
        synchronized (LOCK) {
            if (waiting == 0 || i.getIntExtra("id", 0) != waiting) return;
            int big = Math.max(0, i.getIntExtra("big", 0));
            answer = found(i.getIntExtra("type", 0), i.getIntExtra("far", 0), i.getIntExtra("roads", 0), i.getIntExtra("dir", 0))
                    + " " + big + " " + (big > 0 ? i.getIntExtra("arrow", 0) : 0)
                    + " " + i.getIntExtra("troad", -1) + " " + i.getIntExtra("tlink", -1)
                    + found(i.getIntExtra("ntype", 0), i.getIntExtra("nfar", 0), i.getIntExtra("nroads", 0), i.getIntExtra("ndir", 0)) + " 0 0";
            LOCK.notifyAll();
        }
    }

    /** " far near streets direction": way is the far picture of a way onto a motorway, 0 none */
    private static String found(int near, int way, int streets, int dir) {
        int far = far(near, dir);
        if (far != 0) return " " + far + " " + near + " 0 " + dir;
        // a junction without a side street is as good as none
        if ((near == KorRules.NEAR_TURN || near == KorRules.NEAR_ROUNDABOUT_R) && streets != 0) return " " + way + " " + near + " " + streets + " " + dir;
        return " " + way + " 0 0 0";
    }

    /** the far picture that belongs to a near one: motorway exits, ways under and over a road; 0 for any other */
    static int far(int near, int dir) {
        boolean left = dir == 36;
        switch (near) {
            case 17: return 164;
            case 18: return 165;
            case 43: return left ? 82 : 87;
            case 44: return left ? 88 : 81;
            case 45: return left ? 85 : 90;
            case 46: return left ? 91 : 84;
            default: return 0;
        }
    }
}
