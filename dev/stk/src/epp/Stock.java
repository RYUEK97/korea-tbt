package epp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.mnsoft.navi.NativeCall;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package, December 2026, partly after the projects named below.
 *
 * Logs what the car's own navigation sends the cluster (tag EPP-STOCK), so the phone's directions can be compared with it.
 * Numbers only, but the name field's text (1.7.1, approval 61). Runs before the package's own check, so it also sees what is
 * held back while the phone guides.
 *
 * Also puts the phone's distance bar in the speed camera frame. The car's own navigation sends every bar twice, in the turn
 * frame and in this one (K7 drives: 848 of 857), and only this app sends this frame. Cameras and speed limits stay its own.
 * The way it is done is Korea Projection's PhoneBar and TrapBar (StopDragon/HMG-API, branch korea-build, AGPL-3.0); the toll
 * field is from HMG_Phone_Projection_TBT (ch0iiih, AGPL-3.0).
 */
public final class Stock {
    private static final String[] LAST = new String[12];

    /** sendClusterData type 1, the speed camera frame: w[16] displayTG, w[19] barGraphLevel */
    private static final int TRAP = 1, W_TOLL = 16, W_BAR = 19, W_MIN = 20;
    /**
     * The camera frame the K7 sends most: no camera, no limit, no warning (154 of its 1285 in 10 drives). Goes out with the
     * phone's bar only while the car has not sent one of its own since this app started, so it replaces no warning of it.
     */
    private static final int[] EMPTY = {0, 0, 3, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0};
    private static final long EXPIRE_MS = 180000L;
    private static boolean listening;
    private static Handler handler;
    /** the phone guides (the package's own check, just before data()) */
    private static volatile boolean phone;
    /** the phone's bar, -1 for none; the car's last camera frame as it sent it; whether the cluster has the phone's bar */
    private static int bar = -1, toll;
    private static long barAt;
    private static int[] frame;
    private static boolean ours;
    private static int seq;
    private static final ThreadLocal<Boolean> REPLAY = new ThreadLocal<Boolean>();

    private static final Runnable AGAIN = new Runnable() {
        @Override
        public void run() {
            again();
        }
    };

    private Stock() {}

    /**
     * The phone's guidance ended on the turn just before the destination and its flag stands a little longer (epp/KorTbt.arrived, HOLD with
     * the time in ms, 0 to end it): until then this app's turn frames are held back as while the phone guides. HOLD_MAX_MS at most, also
     * when no end is told.
     */
    static final String HOLD = "epp.tbt.HOLD";
    private static final String OWN_SEARCH = "android.intent.action.VIT_START_ROUTESEARCH", OWN_STATE = "com.mnsoft.navi.action.Route_Guide_Status";
    private static final long HOLD_MAX_MS = 15000L;
    private static volatile long holdUntil = Long.MIN_VALUE / 2;

    static void hold(int ms) {
        long now = System.nanoTime() / 1000000L;
        holdUntil = ms > 0 ? now + Math.min(ms + 500L, HOLD_MAX_MS) : Long.MIN_VALUE / 2;
        Log.i("EPP-STOCK", "hold " + (ms > 0 ? Math.min(ms + 500L, HOLD_MAX_MS) : 0));
    }

    /**
     * 1.7.1.1 (approval 64): the car's own guidance's last turn picture (sendClusterData type 0). Without a route it shows the compass 8 (K7: 8 at every start and after every end of its guidance); 0 before the first.
     */
    private static volatile int carShown;

    /**
     * 0.4.0 (approval 243): the route the navigation follows is the car's own (projectionRoute in the navigation reads this). Until 0.3.4 a line in
     * the stock's postMessage told it, a function that is not the same in other cars' navigation, where the install stopped. Now by what the
     * navigation tells everybody: it begins to look for a route of its own, and its guidance has ended.
     */
    public static volatile boolean own;

    /**
     * 1.7.1.1 (approval 64): a guidance runs: the phone's (or its flag still stands) or the car's own (its turn picture
     * neither 0 nor the compass 8). For MapRead's track lines only
     */
    static boolean guides() {
        int d = carShown;
        return phone || System.nanoTime() / 1000000L < holdUntil || d != 0 && d != 8;
    }

    /** whether the turn frames are held back: the phone guides, or its flag still stands */
    public static boolean phone(boolean on) {
        boolean was = phone;
        phone = on;
        if (on && !was) carLanes(true); // 1.0.99 (approval 297): the phone begins to guide: the lanes ahead as they are now
        boolean held = on || System.nanoTime() / 1000000L < holdUntil;
        if (REPLAY.get() != null) return held;
        try {
            listen();
            synchronized (Stock.class) {
                // the phone stopped without a word, or its bar came before this app knew that it guides
                if (handler != null && stale()) {
                    handler.removeCallbacks(AGAIN);
                    handler.post(AGAIN);
                }
            }
        } catch (Throwable e) {
            // the car's own guidance goes on
        }
        return held;
    }

    private static synchronized void listen() {
        if (listening) return;
        Context c = NativeCall.getCurrentContext();
        if (c == null) return;
        listening = true;
        handler = new Handler(Looper.getMainLooper());
        c.registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                onBar(i.getIntExtra("bar", -1), i.getIntExtra("tg", 0));
            }
        }, new IntentFilter("epp.tbt.BAR"));
        c.registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                tell(c != null ? c : NativeCall.getCurrentContext(), true);
            }
        }, new IntentFilter(DIR_ASK));
        c.registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                hold(i.getIntExtra("ms", 0));
            }
        }, new IntentFilter(HOLD));
        IntentFilter route = new IntentFilter(OWN_SEARCH);
        route.addAction(OWN_STATE);
        c.registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                // the state kept from before this start says nothing about now
                if (isInitialStickyBroadcast()) return;
                boolean was = own;
                if (OWN_SEARCH.equals(i.getAction())) own = true;
                else if (i.getIntExtra("ROUTE_GUIDE_STATE", -1) == 0) own = false;
                if (own != was) Log.i("EPP-STOCK", "own route " + (own ? 1 : 0));
            }
        }, route);
        Log.i("EPP-STOCK", "bar receiver on");
        try {
            MapRead.listen(c);
        } catch (Throwable e) {
            Log.w("EPP-MAP", "not started");
        }
    }

    static void onBar(int b, int t) {
        synchronized (Stock.class) {
            if (b < 0 || b > 100) b = -1;
            boolean changed = b != bar || (t == 1 ? 1 : 0) != toll;
            bar = b;
            toll = t == 1 ? 1 : 0;
            barAt = System.nanoTime() / 1000000L;
            if (handler != null) {
                handler.removeCallbacks(AGAIN);
                if (b >= 0) handler.postDelayed(AGAIN, EXPIRE_MS + 500L);
            }
            if (!changed && !stale()) return;
        }
        again();
    }

    private static boolean active() {
        return phone && bar >= 0 && System.nanoTime() / 1000000L - barAt < EXPIRE_MS;
    }

    /** whether the cluster has the wrong bar; an empty frame with no bar is not worth sending */
    private static boolean stale() {
        boolean a = active();
        return a != ours && !(a && frame == null && bar == 0);
    }

    /** a camera frame on its way to the cluster: the phone's bar in place of the car's */
    private static synchronized void trap(int[] w) {
        if (w == null || w.length < W_MIN) return;
        if (REPLAY.get() == null) {
            frame = w.clone();
            seq++;
        }
        ours = active();
        if (ours) {
            w[W_BAR] = bar;
            w[W_TOLL] = toll;
        }
        log(6, "camera frame bar " + w[W_BAR] + " toll " + w[W_TOLL] + " phone " + (ours ? 1 : 0) + " car " + (frame == null ? 0 : 1), "");
        all(w, REPLAY.get() == null);
    }

    /**
     * 1.6.8 (approval 30): the whole camera frame as it goes to the cluster, to find why the HUD's camera goes away for a moment and comes
     * back. All its numbers in order (stock e/a.d into NavigationCluster.NaviTbtTrapInfo: 0 fixedSpeed, 1 mobileSpeed, 2
     * overSpeedAlarm, 3 redlineSpeed, 4 nonSpeed, 5 warningZone, 6 curveWarning, 9 busSpeed, 13 to 15 warningZone2 to 4, 16 displayTG, 19
     * barGraphLevel, 20 displayCountry, 21 cameraSafetyAlert; 7, 8, 10 to 12, 17 and 18 go through a conversion there into mergeWarning,
     * the toll gate fields and the speed limit's), and who sent it: "car" the car's own navigation, "again" this
     * app sending the car's last one again with the phone's bar (again()). Numbers only, no place; the same numbers from the same sender
     * again are left out. The time is logcat's.
     */
    private static void all(int[] w, boolean car) {
        StringBuilder x = new StringBuilder(car ? "camera all car" : "camera all again");
        for (int i = 0; i < w.length; i++) x.append(' ').append(w[i]);
        log(car ? 8 : 9, x.toString(), "");
    }

    /** sends the car's last camera frame again, with the bar that belongs there now; before its first one an empty one */
    static void again() {
        for (int n = 0; n < 3; n++) {
            int[] w;
            int at;
            synchronized (Stock.class) {
                if (!ours && (!active() || (frame == null && bar == 0))) return;
                w = (frame == null ? EMPTY : frame).clone();
                at = seq;
            }
            REPLAY.set(Boolean.TRUE);
            try {
                NativeCall.sendClusterData(TRAP, w, null, null, null);
            } catch (Throwable e) {
                return;
            } finally {
                REPLAY.remove();
            }
            // the car sent a newer one in between: that one must be the last
            synchronized (Stock.class) {
                if (at == seq) return;
            }
        }
    }

    /**
     * The car's heading as it gives the cluster (display 8 its compass; 7.5-degree steps), to the phone's directions in DiPO (epp/KorTbt):
     * the stock shows this compass while its guidance has no distance yet. Sent when it changes, and asked. 1.6.5 (D1): display 8 only; the
     * engine's display 2 (off the route) points to the route's end, not north (SetDestOffRoute, GetDirectioOfDirtoDest).
     */
    static final String DIR = "epp.tbt.DIR", DIR_ASK = "epp.tbt.DIRQ", DIPO = "com.daudio.app.dipo";
    private static int heading = -1;

    private static void heading(int dir) {
        if (dir < 0 || dir >= 48) return;
        synchronized (Stock.class) {
            if (dir == heading) return;
            heading = dir;
        }
        tell(NativeCall.getCurrentContext(), false);
    }

    static void tell(Context c, boolean asked) {
        int dir;
        synchronized (Stock.class) {
            dir = heading;
        }
        if (c == null || dir < 0) return;
        try {
            Intent i = new Intent(DIR);
            i.setPackage(DIPO);
            i.putExtra("dir", dir);
            c.sendBroadcast(i);
            if (asked) Log.i("EPP-STOCK", "heading asked: " + dir);
        } catch (Throwable e) {
            // the car's own guidance goes on
        }
    }

    /** sendClusterData type 4: the distance to the camera (stock e/a.g, NavigationCluster.updateNaviWarnDist, frame 0x4F) */
    private static final int CAM_DIST = 4;

    /** e/a.sendClusterData: 0 the turn, 1 the camera, 4 the distance to the camera, 0x64 the crossroad name, 0x66 the HUD list */
    public static void data(int type, int[] w, double[] l, String[] s, byte[] b) {
        try {
            if (type == TRAP)
                trap(w);
            else if (type == CAM_DIST && w != null && w.length >= 3)
                // 1.6.8 (approval 30): numbers only, as the stock app logs them: 0 overDec, 1 scale, 2 underDec
                log(10, "camera distance " + w[0] + " scale " + w[1] + " decimal " + w[2], "");
            else if (type == 0 && w != null && w.length >= 8) {
                carShown = w[0];
                if (w[0] == 8) heading(w[2]);
                // 1.8.0 (approval 111): also when only the distance changed (until 1.7.9.1 with a new picture or bar only)
                log(0, "turn display " + w[0] + " streets " + w[1] + " dir " + w[2] + " combi " + w[5] + " unit " + w[4] + " bar " + w[6]
                        + " dist " + w[3] + "." + w[7], "");
            } else if (type == 0x64)
                // 1.7.1 (approval 61, for this field only): the name the car's own navigation gives the cluster as
                // text (until 1.7.0 only whether there was one), to see whether it is the way's direction names (MakeName) or the road's
                name("name " + (s != null && s.length > 0 && s[0] != null && s[0].trim().length() > 0 ? "\"" + s[0].trim() + "\"" : "0"));
            else if (type == 0x66)
                bytes(b, 0xF2);
            else if (type == LANES)
                lanes(b);
        } catch (Throwable e) {
            // the car's own guidance goes on
        }
    }

    /**
     * 1.7.2 (approval 65): sendClusterData type 0x17EF, the car's own lane frame for the cluster (F1, lanes, pockets, a status byte per lane, three
     * arrow pictures per lane; empty when its lane stretch ends). Logged for the comparison with the phone's lanes only, as hex without the zeros
     * at the end, on change; its distance is the "remain" line. The package's own check after this still holds it back while the phone guides.
     */
    private static final int LANES = 0x17EF, LANE_FRAME = 81;

    private static void lanes(byte[] b) {
        if (b == null || b.length < 1 || (b[0] & 255) != 0xF1) return;
        int n = Math.min(b.length, LANE_FRAME);
        while (n > 1 && b[n - 1] == 0) n--;
        StringBuilder x = new StringBuilder("car lanes ");
        for (int i = 0; i < n; i++) x.append(Character.forDigit(b[i] >> 4 & 15, 16)).append(Character.forDigit(b[i] & 15, 16));
        log(11, x.toString(), " phone " + (phone ? 1 : 0));
        synchronized (Stock.class) {
            laneN = b.length > 1 ? b[1] & 255 : 0;
        }
        carLanes(false);
    }

    /**
     * 1.0.99 (approval 297): how many lanes the car's own navigation tells ahead (the lane frame's second byte; 0: none, its stretch has ended)
     * and how far they are (the "remain" below, in metres; -1 when it has none or counts in another unit), to the phone's lanes in DiPO
     * (epp/KorTbt.carLanes), which calls lanes the turn's own by them. Only while the phone guides, and only when one of the two has changed; with
     * no lanes ahead the distance alone is not sent. On the K7 both come about once in 10 m driven
     */
    static final String CAR_LANES = "epp.tbt.LANES";
    private static int laneN, laneM = -1, laneSentN = -1, laneSentM = -1;

    private static void carLanes(boolean anew) {
        int n, m;
        synchronized (Stock.class) {
            if (anew) laneSentN = -1;
            n = laneN;
            m = n > 0 ? laneM : -1;
            if (!phone || n == laneSentN && m == laneSentM || n == 0 && laneSentN < 0 && !anew) return;
            laneSentN = n;
            laneSentM = m;
        }
        try {
            Context c = NativeCall.getCurrentContext();
            if (c == null) return;
            Intent i = new Intent(CAR_LANES);
            i.setPackage(DIPO);
            i.putExtra("n", n);
            i.putExtra("m", m);
            c.sendBroadcast(i);
        } catch (Throwable e) {
            // the car's own guidance goes on
        }
    }

    /**
     * 1.6.3: message/a.b, the car's own navigation's NativeCall.sendNaviInsideData: type 0x17E6 is its remaining distance to the turn for
     * the cluster (NavigationCluster.updateRemainDis: distance, unit, decimal, display, CLU PE_07), also sent during the far picture.
     * Logged for the comparison only, numbers only; the projection's own check after this still holds it back while the phone guides.
     */
    private static final int REMAIN = 0x17E6;

    public static void inside(int type, int[] w) {
        try {
            if (type == REMAIN && w != null && w.length >= 4) {
                log(7, "remain " + w[0] + " unit " + w[1] + " decimal " + w[2] + " display " + w[3] + " phone " + (phone ? 1 : 0), "");
                synchronized (Stock.class) {
                    laneM = w[1] == 0 && w[0] >= 0 && w[0] < 65535 ? w[0] : -1; // unit 0: metres (K7: 10-metre steps); none is 65535 with unit 15
                }
                carLanes(false);
            }
        } catch (Throwable e) {
            // the car's own guidance goes on
        }
    }

    /** NativeCall.sendClusterParser: frames whose first byte is 0xF1 (lanes) or 0xF2 (HUD list: count and icons, not the road) */
    public static void bytes(byte[] b, int type) {
        try {
            if (b == null || b.length < 2) return;
            boolean list = (b[0] & 255) == 0xF2;
            if (!list && (b[0] & 255) != 0xF1) return;
            StringBuilder x = new StringBuilder(list ? "list" : "lanes");
            for (int i = 1; i < b.length && i < (list ? 5 : 41); i++) x.append(' ').append(Integer.toHexString(b[i] & 255));
            log(list ? 2 : 3, x.toString(), "");
        } catch (Throwable e) {
            // the car's own guidance goes on
        }
    }

    /** message/a.d and f, the same information as raw frames: 0x4E the turn, 0xF0 the crossroad name (its length only) */
    public static void frame(byte[] b, int type) {
        try {
            if (b == null || (type != 0x4E && type != 0xF0)) return;
            StringBuilder x = new StringBuilder(type == 0x4E ? "frame 4e" : "frame f0 length " + b.length);
            for (int i = 0; type == 0x4E && i < b.length && i < 12; i++) x.append(' ').append(Integer.toHexString(b[i] & 255));
            log(type == 0x4E ? 4 : 5, x.toString(), "");
        } catch (Throwable e) {
            // the car's own guidance goes on
        }
    }

    /**
     * 1.8.0 (approval 111): the stock sends the name again with every cycle, changed or not. How often: a line "name again N in M ms" for the
     * same name sent N times since the send before them M ms ago, about every AGAIN_LOG_MS and when another name comes, only while the car's own guidance runs. Not one line for
     * each: the rate is not known, and a folder of the recorder ends at 150,000 lines
     */
    private static final long AGAIN_LOG_MS = 1000L;
    private static int sames;
    private static long samesAt, nameSentAt;

    private static synchronized void name(String key) {
        long now = System.nanoTime() / 1000000L;
        boolean same = key.equals(LAST[1]);
        if (sames == 0) samesAt = nameSentAt;
        nameSentAt = now;
        if (same && !phone && guides()) sames++;
        if (sames > 0 && (!same || now - samesAt >= AGAIN_LOG_MS)) {
            Log.i("EPP-STOCK", "name again " + sames + " in " + (now - samesAt) + " ms" + (same ? " " + key.substring(5) : ""));
            sames = 0;
        }
        log(1, key, "");
    }

    private static synchronized void log(int slot, String key, String rest) {
        if (key.equals(LAST[slot])) return;
        LAST[slot] = key;
        Log.i("EPP-STOCK", key + rest);
    }
}
