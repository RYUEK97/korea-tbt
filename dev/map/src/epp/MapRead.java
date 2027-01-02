package epp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Process;
import android.util.Base64;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.RandomAccessFile;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.security.MessageDigest;
import java.util.HashMap;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package, December 2026, after HMG_Phone_Projection_TBT (below).
 *
 * Reads the junction ahead from the car's own map, in the navigation app, for CarPlay turns. DiPO (epp/KorTbt) asks with the
 * turn and its distance, Android Auto (epp/KorNavi) as well; the answer is the cluster's near picture, its side streets and its direction, or none.
 *
 * The lookup and the checks that phone and map mean the same junction are HMG_Phone_Projection_TBT's (ch0iiih, 1.0.12,
 * AGPL-3.0): StockGraphNative.collect and the classes it uses, copied into this package. Nothing here needs HMG-API or any
 * other package: the helper library is in MapBlob, the car's position is the broadcast the navigation sends anyway.
 *
 * 0.4.0 (approval 242): where that engine cannot be read, a map of the bigger roads in the package tells whether the way goes over a bridge or into
 * an underpass (OsmFork, OsmUse). 1.2.0 (approval 364): never both: while the car's own map is read the package's is not asked, also not for a fork
 * the car's map has no answer for (until 1.1.3 it was, approval 245). The setting tbt_osm: see OSM_NONE.
 *
 * Only for the engine file whose SHA-256 is ENGINE (K7 Premier YGPE V039 260902; DN8, DL3 and CK have the same file), and since 1.2.0 (approval
 * 357) EngineCheck.ENGINE (DN8 V040), once that one's check has gone well. Off after
 * the app died inside a lookup, or twice after one; switch tbt_map off and on again to clear that. Log tag EPP-MAP; the car's place on
 * the track and lookup lines since 1.7.1 (approval 62).
 */
final class MapRead {
    static final String ASK = "epp.tbt.MAP", ANSWER = "epp.tbt.MAPR", DIPO = "com.daudio.app.dipo";
    private static final String GPS = "com.hkmc.telematics.gis.action.NAVI_GPS_CHANGED", X = "com.hkmc.telematics.gis.extra.";
    static String enginePath = "/data/data/com.mnsoft.navi/BIN/libExSLNavi.so";
    static String ENGINE = "9ac94499c66fb56f6acf6214c5cfb9abaf7b04396d06262376549f17506bbcd9";
    /** a new number forgets what the last build's lookups did */
    private static final int BUILD = 15911;
    private static final long REQUEST_MS = 3000L, POSITION_MS = 2500L, GAP_MS = 600L, FAR_GAP_MS = 1500L;
    private static int looks, looksMs, looksMost, farLooks, farMs, farMost, placeMs;

    private static Context ctx;
    private static boolean started;
    private static volatile boolean dead;
    private static final Object LOCK = new Object();
    private static Ask ask;
    private static double lat, lon, heading;
    private static long posAt = -100000L;
    /**
     * 1.5.9.9: the car's speed, for the distance at which the near picture comes up (KorTbt.grown: the stock's grows with it). From the
     * positions the navigation sends anyway: the way from the oldest of the last SPEED_MS to the newest, when they are SPEED_LEAST_MS
     * apart; one position every SPOT_MS at most is kept. -1: not known (KorTbt then works it out from the phone's distances as before).
     */
    private static final int SPOTS = 16, SPEED_NONE = 250;
    private static final long SPEED_MS = 4000L, SPEED_LEAST_MS = 1500L, SPOT_MS = 250L;
    private static final long[] spotAt = new long[SPOTS];
    private static final double[] spotLat = new double[SPOTS], spotLon = new double[SPOTS];
    private static int spots;

    private static void spot(double a, double o, long t) {
        if (spots > 0 && t < spotAt[spots - 1]) spots = 0;
        if (spots > 0 && t - spotAt[spots - 1] < SPOT_MS) return;
        if (spots == SPOTS) {
            System.arraycopy(spotAt, 1, spotAt, 0, SPOTS - 1);
            System.arraycopy(spotLat, 1, spotLat, 0, SPOTS - 1);
            System.arraycopy(spotLon, 1, spotLon, 0, SPOTS - 1);
            spots--;
        }
        spotAt[spots] = t;
        spotLat[spots] = a;
        spotLon[spots] = o;
        spots++;
    }

    /** km/h by the navigation's last positions, -1 when they do not tell */
    static int kmh() {
        synchronized (LOCK) {
            int last = spots - 1;
            if (last < 1 || now() - spotAt[last] > POSITION_MS || now() < spotAt[last]) return -1;
            int i = last;
            while (i > 0 && spotAt[last] - spotAt[i - 1] <= SPEED_MS) i--;
            long ms = spotAt[last] - spotAt[i];
            if (ms < SPEED_LEAST_MS) return -1;
            double north = (spotLat[last] - spotLat[i]) * 111320.0;
            double east = (spotLon[last] - spotLon[i]) * 111320.0 * Math.cos(Math.toRadians(spotLat[last]));
            double v = Math.sqrt(north * north + east * east) * 3600.0 / ms;
            // a jump of the position is no speed
            return v > SPEED_NONE ? -1 : (int) Math.round(v);
        }
    }
    private static Guard guard;
    private static String logged = "";
    private static final StockGeometryCache CACHE = new StockGeometryCache();
    private static final MapJunctionDisplay DISPLAY = new MapJunctionDisplay();

    private MapRead() {}

    /** 1.1.2 (approval 351): the reader looks a second time by itself at a node found once, so long after the first look (MapJunctionDisplay wants 350 ms) */
    private static final long AGAIN_MS = 350L;

    /** the question for that second look; null: none */
    static Ask again(Ask a) {
        if (a.again || !"confirming-node".equals(DISPLAY.state)) return null;
        try {
            Ask b = a.clone();
            b.again = true;
            return b;
        } catch (CloneNotSupportedException e) {
            return null;
        }
    }

    /** the second look begins: the metres the car has gone on since the question are taken off */
    static void begin(Ask b) {
        long t = now();
        b.meters = Math.max(1, b.meters - Math.max(0, kmh()) / 3.6f * Math.min(1000L, t - b.at) / 1000f);
        b.at = t;
    }

    static final class Ask implements Cloneable {
        /** the reader's own second look */
        boolean again;

        @Override
        public Ask clone() throws CloneNotSupportedException {
            return (Ask) super.clone();
        }

        int id, type, junction, exit, limit;
        /** the app that asked, for the answer: DiPO (CarPlay) unless it names itself, as Android Auto's does */
        String to = DIPO;
        /** early, 1.7.5 (approval 89): asked by the distance between the turns, before the turn's own distance came */
        boolean hasExit, early;
        /** 1.1.0 (approval 318): the asker has this map's answer for this turn already, read ahead while it was the next one (KorTbt, paKey) */
        boolean known;
        /** 0.3.0 (approval 219): the road the phone names for this turn, "" none; until 1.3.1 beta sent only while the drive recorder was on */
        String road = "";
        /** 1.3.2 beta (approval 397): the phone's guidance after this turn, a plain turn (0 none), and its metres from this turn */
        int ctype;
        float cm;
        /** 0.3.0 (approval 216): which of the phone's routes, and the turn's place in its list, for TurnCheck alone; 0 not known.
         *  0.3.4 (approval 231): how often the phone has found another way (KorTbt.reroutes) */
        int route, place, reroutes;
        /** 1.1.3 (approval 347) the phone's metres between the turn before and this one, 0 not told, -1 not sent (Android Auto) */
        int between = -1;
        /** 1.8.2 (approval 121): asked for the car's speed and road only, by the last metres of the turn before (KorTbt.waitAsk) */
        boolean wait;
        float meters;
        long at;
        /** the turn after it (KorTbt.askNext), nid 0 none: its question type, exit angle and metres after this turn */
        int nid, ntype, nexit, njunction;
        boolean nhas;
        float nm;
        /** 1.5.9.11: and the one after that (tid 0 none), metres after the turn before it: looked up only where the map has the next one */
        int tid, ttype, texit;
        boolean thas;
        float tm;
        /** 1.1.1 (approval 328), for the record: a roundabout ahead: the phone's kind of turn (0 none), and the next two turns, their kinds and metres */
        int ring, rtype1, rtype2;
        float rm1, rm2;
        /** 1.6.8 (approval 28): KorTbt.estimate of this turn (est -1 none; estAt and stepAt ms by now(), from their ages; estV cm/s), its step and chain */
        int est = -1, estV, step, chain;
        long estAt, stepAt;
    }

    static long now() {
        return System.nanoTime() / 1000000L;
    }

    /** from Stock.listen(): waits for the first question; nothing of the map is touched before it */
    static void listen(Context c) {
        // 1.7.1 (approval 62): the car's position from the start, also while the car's own navigation guides (1.7.1.1, approval 64: the
        // track lines only while a guidance runs; the lookups' places as before)
        // 1.0.99 (approval 296): not when the map is off by its switch and the drive recorder is off too: nothing reads the position then
        // (the lookups and the package's map are off, the track lines are the recorder's), and it came once a second all the same
        boolean off = off();
        if (!off || places()) c.registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                position(i);
            }
        }, new IntentFilter(GPS));
        if (off) {
            Guard.forget(c);
            EngineCheck.forget(c);
            Log.i("EPP-MAP", "off by switch");
            return;
        }
        ctx = c;
        c.registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                try {
                    onAsk(i);
                } catch (Throwable e) {
                    Log.w("EPP-MAP", "error in a question: " + KorErr.of(e));
                    stop("error " + e.getClass().getSimpleName());
                }
            }
        }, new IntentFilter(ASK));
    }

    /** the switch tbt_map of /data/nemesis/epp/settings, as epp/Gate reads its own: off only when it says 0 */
    private static boolean off() {
        return off("tbt_map=");
    }

    private static boolean off(String name) {
        return "0".equals(setting(name));
    }

    /**
     * Korea TBT 0.0.1 (approval 137): the car's and a junction's place go into the log only while the drive recorder is on (tbt_record=1; off
     * without a line). Read once, as the recorder itself does: a change counts after a restart. A test sets it
     */
    static Boolean places;

    static boolean places() {
        if (places == null) places = Boolean.valueOf("1".equals(setting("tbt_record=")));
        return places.booleanValue();
    }

    private static String setting(String name) {
        try {
            BufferedReader r = new BufferedReader(new FileReader("/data/nemesis/epp/settings"));
            try {
                for (String l; (l = r.readLine()) != null;)
                    if (l.startsWith(name)) return l.substring(name.length()).trim();
            } finally {
                r.close();
            }
        } catch (Throwable e) {
            // no file yet
        }
        return null;
    }

    static void onAsk(Intent i) {
        if (dead) return;
        if (i.getBooleanExtra("ready", false)) {
            start();
            return;
        }
        Ask a = new Ask();
        a.id = i.getIntExtra("id", 0);
        a.type = i.getIntExtra("type", -1);
        a.junction = i.getIntExtra("junction", 0);
        a.exit = i.getIntExtra("exit", 0);
        a.hasExit = i.getBooleanExtra("has", false);
        a.meters = i.getIntExtra("m", -1);
        a.limit = i.getIntExtra("limit", 0);
        a.early = i.getBooleanExtra("early", false);
        a.known = i.getBooleanExtra("known", false);
        a.wait = i.getBooleanExtra("wait", false);
        String to = i.getStringExtra("to");
        if (to != null && to.length() > 0) a.to = to;
        String road = i.getStringExtra("name");
        if (road != null) a.road = road;
        a.route = i.getIntExtra("route", 0);
        a.place = i.getIntExtra("place", 0);
        a.reroutes = i.getIntExtra("reroutes", 0);
        a.between = i.getIntExtra("btw", -1);
        a.ring = i.getIntExtra("ring", 0);
        a.rtype1 = i.getIntExtra("rtype1", 0);
        a.rm1 = i.getIntExtra("rm1", 0);
        a.rtype2 = i.getIntExtra("rtype2", 0);
        a.rm2 = i.getIntExtra("rm2", 0);
        a.at = now();
        if (a.id == 0 || a.type < 0 || a.meters <= 0 || a.meters > GuideFork.FAR_CODE_MAX || a.limit <= 0 || a.limit > GuideFork.FAR_CODE_MAX) return;
        a.nid = i.getIntExtra("nid", 0);
        a.ntype = i.getIntExtra("ntype", -1);
        a.nexit = i.getIntExtra("nexit", 0);
        a.nhas = i.getBooleanExtra("nhas", false);
        a.njunction = i.getIntExtra("njunc", 0);
        a.nm = i.getIntExtra("nm", -1);
        // 1.6.9 (approval 37): also the next turn alone within 1200 m once the turn ahead is within NEXT_NEAR (as epp/KorTbt asks).
        // 1.7.0 (approval 45): a next turn that can be an underpass or overpass fork (GuideFork.grade) alone within FAR_CODE_MAX
        if (a.ntype < 0 || a.nm <= 0 || a.meters + a.nm > 1200
                && !(a.meters <= NEXT_NEAR && a.nm <= (GuideFork.grade(a.ntype) ? GuideFork.FAR_CODE_MAX : 1200))
                // 1.2.1 (approval 370): a fork close after an exit, asked about as soon as the exit is known (epp/KorTbt.askNext)
                && !(a.nm <= COMBO_M && (a.ntype == 13 || a.ntype == 14 || a.ntype == 52 || a.ntype == 53))) a.nid = 0;
        a.ctype = i.getIntExtra("ctype", a.nid != 0 && enters(a.ntype) ? a.ntype : 0);
        a.cm = i.getIntExtra("cm", a.nid != 0 ? (int) a.nm : 0);
        a.tid = a.nid == 0 ? 0 : i.getIntExtra("tid", 0);
        a.ttype = i.getIntExtra("ttype", -1);
        a.texit = i.getIntExtra("texit", 0);
        a.thas = i.getBooleanExtra("thas", false);
        a.tm = i.getIntExtra("tm", -1);
        if (a.ttype < 0 || a.tm <= 0 || a.meters + a.nm + a.tm > 1200) a.tid = 0;
        a.est = i.getIntExtra("est", -1);
        a.estAt = a.at - i.getIntExtra("estage", 0);
        a.estV = i.getIntExtra("estv", 0);
        a.stepAt = a.at - i.getIntExtra("stepage", 600000);
        a.step = i.getIntExtra("step", 0);
        a.chain = i.getIntExtra("chain", 0);
        synchronized (LOCK) {
            ask = a;
            LOCK.notifyAll();
        }
        start();
    }

    /**
     * the map's thread, once: with the first question, or (1.0.3, approval 287) before it, when a phone is connected ("ready", from epp/KorTbt and
     * epp/KorNavi). Nothing of the map is touched before the first question then either (work())
     */
    private static void start() {
        if (started) return;
        started = true;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    work();
                } catch (Throwable e) {
                    Log.w("EPP-MAP", "error in the map's thread: " + KorErr.of(e));
                    stop("error " + e.getClass().getSimpleName());
                }
            }
        }, "epp-map");
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    static void position(Intent i) {
        try {
            double a = i.getDoubleExtra(X + "LAT", Double.NaN), o = i.getDoubleExtra(X + "LON", Double.NaN);
            int h = i.getIntExtra(X + "HEADING", -1);
            if (!(Math.abs(a) <= 90) || !(Math.abs(o) <= 180) || h < 0 || h > 360 || a == 0 && o == 0) return;
            String line = null;
            synchronized (LOCK) {
                lat = a;
                lon = o;
                heading = h % 360;
                posAt = now();
                spot(a, o, posAt);
                // 1.7.1.1 (approval 64): only while a guidance runs (the phone's or the car's own, Stock.guides)
                if (places() && posAt - trackAt >= TRACK_MS - TRACK_EARLY_MS && Stock.guides()) {
                    trackAt = posAt;
                    line = "track " + deg(a) + " " + deg(o) + " h " + (h % 360) + " kmh " + kmh()
                            + (posAt - onAt <= SAMPLE_OLD_MS && rawSpeed >= 0 ? " engine " + rawSpeed / 10 + "." + rawSpeed % 10 : "");
                }
            }
            if (line != null) Log.i("EPP-MAP", line);
        } catch (Throwable e) {
            // no position: no picture
        }
    }

    /**
     * 1.7.1 (approval 62; the record stays in the car and on the USB stick, and is never uploaded): a line "track lat lon h heading kmh speed" about every TRACK_MS, six decimals (about 0.1 m), from the
     * navigation's position broadcast (also with the car's own navigation guiding; 1.7.1.1, approval 64: only while a guidance runs, the
     * phone's or the car's own, Stock.guides). kmh: the speed worked out from the positions (kmh(),
     * the one used for the near picture's distance). 1.7.1 (approval 60): "engine" beside it, the speed the stock's guidance uses (the
     * receiver's, 0.1 km/h, MapLib.where), while the lookups run (sample()), to compare at stops, in tunnels and on bends before deciding
     * on it. The lookups' lines get the place as well ("at" the navigation's, "on" the engine's on its road)
     */
    private static final long TRACK_MS = 1000L, TRACK_EARLY_MS = 100L, SAMPLE_MS = 1000L, SAMPLE_OLD_MS = 1500L;
    private static long trackAt = Long.MIN_VALUE / 2, sampledAt = Long.MIN_VALUE / 2;
    private static volatile long onAt = Long.MIN_VALUE / 2;
    private static volatile double onLat, onLon;
    private static volatile int rawSpeed = -1;
    static final String POS = "epp.tbt.POS";
    /** the engine's coordinates: 1/360000 degree (ExSLUtility::convertMMS8ToLonLat; GuideFork.SCALE) */
    private static final double MMS8 = 360000.0;

    /** six decimals */
    static String deg(double d) {
        long u = Math.round(Math.abs(d) * 1000000.0);
        String f = String.valueOf(1000000L + u % 1000000L).substring(1);
        return (d < 0 ? "-" : "") + u / 1000000L + "." + f;
    }

    /** " at lat lon" (the navigation's), " on lat lon" (the engine's place on its road) when known */
    static String at() {
        String s = "";
        if (!places()) return s;
        synchronized (LOCK) {
            if (now() - posAt <= POSITION_MS) s += " at " + deg(lat) + " " + deg(lon);
        }
        if (now() - onAt <= SAMPLE_OLD_MS) s += " on " + deg(onLat) + " " + deg(onLon);
        return s;
    }

    /** on the lookups' thread only, as every read of the engine: its place of the car and the receiver's speed, at most every SAMPLE_MS */
    private static void sample() {
        sampledAt = now();
        if (guard.whereOff()) return;
        long[] w;
        guard.where(true);
        try {
            w = MapLib.where();
        } finally {
            guard.where(false);
        }
        if (w == null || w.length < 6 || w[0] != 0) {
            if (!(w != null && w.length > 0 ? "where " + w[0] : "where none").equals(whereLogged)) {
                whereLogged = w != null && w.length > 0 ? "where " + w[0] : "where none";
                Log.i("EPP-MAP", whereLogged);
            }
            return;
        }
        double la = w[2] / MMS8, lo = w[1] / MMS8;
        rawSpeed = w[5] >= 0 && w[5] <= 3000 ? (int) w[5] : -1;
        if (w[1] == 0 && w[2] == 0 || !(Math.abs(la) <= 90) || !(Math.abs(lo) <= 180)) {
            onAt = Long.MIN_VALUE / 2;
            return;
        }
        boolean moved = la != onLat || lo != onLon;
        onLat = la;
        onLon = lo;
        onAt = sampledAt;
        if (!moved || !places()) return;
        try {
            TurnCheck.place(la, lo, onAt);
        } catch (RuntimeException e) {
            Log.w("EPP-MAP", "error in the check of a turn: " + KorErr.of(e));
        }
        try {
            // to epp/KorTbt for its lines of a scene
            Intent i = new Intent(POS);
            i.setPackage(DIPO);
            i.putExtra("lat", la);
            i.putExtra("lon", lo);
            ctx.sendBroadcast(i);
        } catch (Throwable e) {
            // the record without it
        }
    }
    private static String whereLogged = "";

    /** the car's own map cannot be read: 0.4.2 (approval 264) whatever the reason (until 0.4.1 only for another engine) the package's map goes on alone, if it is there */
    private static void without(String why) throws InterruptedException {
        if (!osmOpen()) {
            stop(why);
            return;
        }
        Log.w("EPP-MAP", "stopped: " + why);
        // 1.0.99 (approval 302), for the page's line of the map's state (svc/record.sh keeps it, K7Logs.map): the car's own map is not read,
        // the package's goes on. The line above stays as it is: the system log lets it through by its exact form (KorMask)
        Log.i("EPP-MAP", "osm: goes on alone");
        osmOnly();
        dead = true;
    }

    /** no more lookups until the app starts again */
    private static void stop(String why) {
        dead = true;
        Log.w("EPP-MAP", "stopped: " + why);
    }

    /** 1.7.0 (approval 48): the same Java exception this many lookups in a row stops them */
    static final int ERRORS_IN_ROW = 3;
    private static String errorName;
    private static int errors;
    /** why the car's own map is not read any more, null: it is */
    static String ended;

    /**
     * 1.7.0 (approval 48): one lookup and its answer. A Java exception in it drops that lookup only (no answer: the phone's picture stays),
     * logged; the same one ERRORS_IN_ROW times in a row stops the lookups as until 1.6.9 (false). An Error (out of memory and the like)
     * still stops them (work()). 1.2.0 (approval 364): the package's map goes on then (without()). The guard flags are let go on the way out (approval 25).
     */
    static boolean lookup(Ask a) throws Exception {
        try {
            // after a map lookup that went wrong in a way Java can see, go on with the phone's picture
            float[] r = own(a);
            // 1.1.2 (approval 351): Android Auto takes one answer to a question: it gets the one of the second look
            if (r != null || DIPO.equals(a.to) || again(a) == null) answer(a, r);
            errorName = null;
            errors = 0;
            return true;
        } catch (Exception e) {
            if (e instanceof InterruptedException) throw e;
            String n = e.getClass().getSimpleName();
            errors = n.equals(errorName) ? errors + 1 : 1;
            errorName = n;
            Log.w("EPP-MAP", "lookup error " + n + " " + errors + KorErr.at(e)); // 0.1.1 (approval 191): and where
            if (errors < ERRORS_IN_ROW) return true;
            ended = "error " + n + " " + errors + " in a row";
            return false;
        }
    }

    /** the last lookup had an answer (EngineCheck.looked) */
    private static boolean ownFound;

    private static float[] own(Ask a) throws Exception {
        float[] f = look(a);
        ownFound = f != null;
        return f;
    }

    /** writes the map helper's library to lib; null, or what went wrong. 1.0.99 (approval 292): not when the very same bytes are there already */
    static String helper(File lib) throws Exception {
        byte[] b = Base64.decode(MapBlob.data(), 0);
        if (!MapBlob.SHA256.equals(hex(MessageDigest.getInstance("SHA-256").digest(b)))) return "helper damaged";
        if (same(lib, b)) return null;
        File part = new File(lib.getPath() + ".new");
        FileOutputStream out = new FileOutputStream(part);
        try {
            out.write(b);
            out.getFD().sync();
        } finally {
            out.close();
        }
        return part.renameTo(lib) ? null : "helper not written";
    }

    /** whether the file holds just these bytes; false also when it cannot be read */
    private static boolean same(File f, byte[] b) {
        try {
            if (f.length() != b.length) return false;
            byte[] have = new byte[b.length];
            FileInputStream in = new FileInputStream(f);
            try {
                for (int at = 0, n; at < have.length; at += n) if ((n = in.read(have, at, have.length - at)) <= 0) return false;
            } finally {
                in.close();
            }
            return java.util.Arrays.equals(have, b);
        } catch (Throwable e) {
            return false;
        }
    }

    /**
     * 1.0.99 (approval 292): the check sum of the map engine's file, which says whether it is the engine this package knows. Reading all 73 MB
     * of it took 9 to 13 s at every start of the car's navigation (K7, "prepared in"). The sum is kept in keep with the file's size, the time it
     * was last written and the car's software version, and taken from there while all three are as they were; else, and when keep cannot be read
     * or the version is not known, the whole file is read as before. sumKept: the last sum came from keep (for the record).
     */
    static String engineSum(File engine, File keep, String version) throws Exception {
        sumKept = false;
        String head = version == null || version.length() == 0 || engine.length() <= 0 || engine.lastModified() <= 0 ? null
                : "1 " + engine.length() + " " + engine.lastModified() + " " + version.replace('\n', ' ');
        if (head != null) {
            try {
                BufferedReader r = new BufferedReader(new java.io.InputStreamReader(new FileInputStream(keep), "UTF-8"));
                try {
                    String was = r.readLine(), sum = r.readLine();
                    if (head.equals(was) && sum != null && sum.matches("[0-9a-f]{64}")) {
                        sumKept = true;
                        return sum;
                    }
                } finally {
                    r.close();
                }
            } catch (Throwable e) {
                // none kept, or not readable: the whole file
            }
        }
        String sum = sha256(engine);
        // written while it was read: not kept
        if (head != null && head.startsWith("1 " + engine.length() + " " + engine.lastModified() + " ")) {
            try {
                File part = new File(keep.getPath() + ".new");
                FileOutputStream out = new FileOutputStream(part);
                try {
                    out.write((head + "\n" + sum + "\n").getBytes("UTF-8"));
                    out.getFD().sync();
                } finally {
                    out.close();
                }
                if (!part.renameTo(keep)) part.delete();
            } catch (Throwable e) {
                // not kept: read again the next time
            }
        }
        return sum;
    }

    static boolean sumKept;

    /** the car's software version (ro.build.display.id), "" not known */
    private static String carVersion() {
        try {
            Object v = Class.forName("android.os.Build").getField("DISPLAY").get(null);
            return v == null ? "" : v.toString();
        } catch (Throwable e) {
            return "";
        }
    }

    private static void work() throws Exception {
        // 1.0.3 (approval 287): what takes the time first, and it is files alone; then the first question, and from there on as before
        // 1.1.0 (approval 315): whatever fails on the way to the car's own map, the package's goes on (without()); until 1.0.99 a file that was not
        // there or not readable, or the helper not written or not loaded, stopped that one too
        long from = now();
        String sum = null, helper = null, failed = null;
        File lib = null;
        // 1.2.0 (approval 364): the package's map in place of the car's own: nothing of the engine is looked at, not even its file
        final boolean alone = osmMode() == OSM_ALONE;
        if (!alone) try {
            sum = engineSum(new File(enginePath), new File(ctx.getFilesDir(), "epp_engine.sum"), carVersion());
        } catch (Exception e) {
            failed = "map engine not read, " + KorErr.of(e);
        }
        final boolean v040 = EngineCheck.ENGINE.equals(sum);
        if (ENGINE.equals(sum) || v040) try {
            lib = new File(ctx.getDir("epp_map", 0), "libeppmap.so");
            helper = helper(lib);
        } catch (Exception e) {
            helper = "helper not written, " + KorErr.of(e);
        }
        synchronized (LOCK) {
            if (ask == null && failed == null && !alone) Log.i("EPP-MAP", "prepared in " + (now() - from) + " ms" + (sumKept ? ", the engine file as at the last check" : ""));
            while (ask == null) LOCK.wait();
        }
        if (alone) {
            without("the package's map alone, by the setting");
            return;
        }
        if (failed != null) {
            without(failed);
            return;
        }
        guard = Guard.open(ctx);
        if (guard == null) {
            without("no state file");
            return;
        }
        String why = guard.begin();
        if (why != null) {
            without(why);
            return;
        }
        if (!ENGINE.equals(sum)) EngineDiff.start(ctx, enginePath, sum); // 0.4.2 (approval 269), log only
        if (!ENGINE.equals(sum) && !v040) {
            // 0.1.0 (approval 183): all of it, to tell the engines of other cars apart; the system log's masking (KorMask) lets this line through
            // 0.4.0 (approval 242): then the forks by the map in the package, if there is one
            without("other map engine " + sum);
            return;
        }
        int loaded = 0;
        try {
            loaded = LoadedEngineRanges.read(enginePath).length;
        } catch (Exception e) {
            failed = "map engine's place not read, " + KorErr.of(e);
        }
        if (failed == null && loaded == 0) failed = "map engine not loaded";
        if (failed == null) failed = helper;
        if (failed == null) try {
            System.load(lib.getPath());
        } catch (Throwable e) {
            failed = "helper not loaded, " + KorErr.of(e); // an Error (UnsatisfiedLinkError)
        }
        if (failed != null) {
            without(failed);
            return;
        }
        if (v040 && (failed = checked()) != null) {
            without(failed);
            return;
        }
        guard.active();
        Log.i("EPP-MAP", (guard.picturesOff() ? "ready, enlarged pictures off: the app died with them before" : "ready")
                + (guard.lanesOff() ? ", lane reads off: the app died in one before" : "")
                + (guard.whereOff() ? ", place reads off: the app died in one before" : "")
                + (guard.kindsOff() ? ", road kinds off: the app died in one before" : "") // 0.3.0 (approval 207)
                + (guard.namesOff() ? ", road names off: the app died in one before" : "")
                + (guard.ringsOff() ? ", roundabout reads off: the app died in one before" : "") // 1.1.1 (approval 328)
                + (guard.streetsOff() ? ", side street reads off: the app died in one before" : ""));
        ended = null;
        try {
            reads();
        } catch (InterruptedException e) {
            throw e;
        } catch (Throwable e) {
            Log.w("EPP-MAP", "error in the map's thread: " + KorErr.of(e));
            ended = "error " + e.getClass().getSimpleName();
        }
        // 1.2.0 (approval 364): no more of the car's own map in this run of the app: the package's from here on, if there is one
        if (!dead && ended != null) without(ended);
    }

    /**
     * 1.2.0 (approval 357): the V040's engine: its check (EngineCheck), once after the package was installed, with the package's map meanwhile, if there
     * is one. null: gone well, now or in an earlier start; else why the car's own map is not read
     */
    private static String checked() throws InterruptedException {
        if (!EngineCheck.open(ctx)) return "engine check: " + EngineCheck.why;
        if (EngineCheck.live) return null;
        Log.w("EPP-MAP", "stopped: engine check goes on");
        if (osmOpen()) Log.i("EPP-MAP", "osm: goes on alone");
        osmOnly();
        return EngineCheck.live ? null : "engine check: " + EngineCheck.why;
    }

    /** the lookups in the car's own map, as long as it is read */
    private static void reads() throws Exception {
        final boolean v040 = EngineCheck.live;
        int done = 0;
        while (!dead && ended == null) {
            Ask a;
            synchronized (LOCK) {
                // 1.7.1 (approvals 60, 62): between the questions the engine's place and speed about every SAMPLE_MS. 0.3.0 (approvals 194, 196):
                // they and passage() are for the drive record alone: with the recorder off nothing is read until the next question
                while (ask == null) {
                    if (!places()) {
                        LOCK.wait();
                        continue;
                    }
                    long w = SAMPLE_MS - (now() - sampledAt);
                    if (w <= 0) break;
                    LOCK.wait(w);
                }
                a = ask;
                ask = null;
            }
            sampled();
            boolean fresh = a != null && now() - a.at <= REQUEST_MS;
            if (places()) try {
                passage(a, fresh);
            } catch (Throwable e) {
                // for the record only: the lookups go on
            }
            if (!fresh) continue;
            long t = now();
            if (!lookup(a)) break;
            Ask more = again(a);
            long moreAt = now() + AGAIN_MS;
            int ms = (int) (now() - t);
            if (v040) ended = EngineCheck.looked(ownFound, ms);
            looksMs += ms;
            looksMost = Math.max(looksMost, ms);
            // 1.6.9 (approval 36): the lookups beyond 1200 m on their own, to see what the longer walks cost in the car
            if (a.meters > GuideFork.FAR_CODE) {
                farLooks++;
                farMs += ms;
                farMost = Math.max(farMost, ms);
            }
            if (++looks == 20 || ++done == 3) {
                Log.i("EPP-MAP", "lookups " + looks + " took " + looksMs / looks + " ms, most " + looksMost + " ms"
                        + (farLooks > 0 ? ", far " + farLooks + " took " + farMs / farLooks + " ms, most " + farMost + " ms" : "")
                        + ", engine found in " + placeMs / looks + " ms"); // 1.1.1 (approval 330)
                looks = looksMs = looksMost = farLooks = farMs = farMost = placeMs = 0;
            }
            // these three for the record alone, and never tried on the V040's engine: not there
            if (!v040) try {
                lanes();
            } catch (Throwable e) {
                // a test read only: the lookups go on
            }
            if (!v040) try {
                names();
            } catch (Throwable e) {
                // for the record only: the lookups go on
            }
            if (!v040) try {
                ring(a);
            } catch (Throwable e) {
                // for the record only: the lookups go on
            }
            if (more != null) {
                synchronized (LOCK) {
                    for (long w; ask == null && (w = moreAt - now()) > 0;) LOCK.wait(w);
                    // a question that came meanwhile does as well, but not before its time
                    for (long w; ask != null && ask.id == a.id && (w = moreAt - now()) > 0;) LOCK.wait(w);
                    if (ask == null) {
                        begin(more);
                        ask = more;
                        continue;
                    }
                }
                if (ask.id == a.id) continue;
            }
            rest(a, t);
        }
    }

    // ---- 0.4.0 (approval 242): forks by the map in the package (OsmFork), for a car whose own map is not read; off with tbt_map too (listen())
    /**
     * 1.2.0 (approval 364): the setting tbt_osm. 0: never; 2: the package's map in place of the car's own, whose engine is left alone then; any other
     * value and none: only where the car's own map cannot be read. Read when the map's thread starts: a change counts after a restart
     */
    static final int OSM_NONE = 0, OSM_AUTO = 1, OSM_ALONE = 2;

    static int osmMode() {
        String v = setting("tbt_osm=");
        return "0".equals(v) ? OSM_NONE : "2".equals(v) ? OSM_ALONE : OSM_AUTO;
    }

    static String osmPath = "/data/nemesis/epp/osm.map";
    private static final OsmUse OSM = new OsmUse();
    private static OsmFork osm;
    private static boolean osmTried;
    private static String osmLogged = "";
    private static int osmLooks, osmMs, osmMost;

    /** the map is there and not off by the setting: looked at once, a change counts after a restart */
    private static boolean osmOpen() {
        if (osmTried) return osm != null;
        osmTried = true;
        if (osmMode() == OSM_NONE) {
            Log.i("EPP-MAP", "osm: off by switch");
            return false;
        }
        try {
            osm = new OsmFork(osmPath);
            Log.i("EPP-MAP", "osm: ready, map of " + osm.date);
        } catch (Throwable e) {
            Log.w("EPP-MAP", "osm: off, " + KorErr.of(e));
        }
        return osm != null;
    }

    /** the fork by the package's map, null none or not asked; after an error it is left alone */
    private static OsmFork.Fork osm(Ask a) {
        if (a.early || a.wait) return null;
        try {
            if (!OSM.asks(a.id, a.type, a.junction, a.meters, now()) || !osmOpen()) return null;
            double la, lo, he;
            long at;
            synchronized (LOCK) {
                if (now() - posAt > POSITION_MS) return OSM.take(null);
                la = lat;
                lo = lon;
                he = heading;
                at = posAt;
            }
            // the place as the phone's distance came
            double on = Math.max(0, kmh()) / 3600.0 * (a.at - at), k = Math.toRadians(he);
            la += on * Math.cos(k) / 111320.0;
            lo += on * Math.sin(k) / 111320.0 / Math.cos(Math.toRadians(la));
            long t = now();
            OsmFork.Fork f = osm.look(la, lo, he, a.meters, a.type, OSM.passed());
            int ms = (int) (now() - t);
            osmMs += ms;
            osmMost = Math.max(osmMost, ms);
            if (++osmLooks == 20 || osm.read > 0) {
                Log.i("EPP-MAP", "osm: lookups " + osmLooks + " took " + osmMs / osmLooks + " ms, most " + osmMost + " ms"
                        + (osm.read > 0 ? ", roads read in " + osm.read + " ms" : ""));
                osmLooks = osmMs = osmMost = 0;
            }
            f = OSM.take(f);
            // the picture with its fork, once for each turn: what a wrong one is looked for by
            String s = f == null ? "" : "osm: turn " + a.id + " type " + a.type + " -> " + f.picture + " dir " + f.degrees
                    + " road type " + f.type + " link " + f.link;
            if (f != null && !s.equals(osmLogged)) {
                osmLogged = s;
                Log.i("EPP-MAP", s + " fork " + f.metres + " m from it, m " + (int) a.meters + at());
            }
            return f;
        } catch (Throwable e) {
            osm = null;
            Log.w("EPP-MAP", "osm: off, " + KorErr.of(e));
            return null;
        }
    }

    /** from so far on: the near picture of a motorway comes up at 1050 m */
    private static final int ROAD_M = 1300;

    /** 1.1.2 (approval 337): {road type, link type} of the road into the turn when the package's map has a motorway there, else null */
    private static int[] osmRoad(Ask a) {
        if (osm == null) return null;
        try {
            double la, lo, he;
            long at;
            synchronized (LOCK) {
                if (now() - posAt > POSITION_MS) return null;
                la = lat;
                lo = lon;
                he = heading;
                at = posAt;
            }
            double on = Math.max(0, kmh()) / 3600.0 * (a.at - at), k = Math.toRadians(he);
            la += on * Math.cos(k) / 111320.0;
            lo += on * Math.sin(k) / 111320.0 / Math.cos(Math.toRadians(la));
            return osm.motorway(la, lo, he, a.meters) ? new int[] {0, 2} : null;
        } catch (Throwable e) {
            return null;
        }
    }

    /** the car's own map is not read: the package's alone. While the V040's engine is being checked (EngineCheck) that goes on here too, also without the package's map */
    private static void osmOnly() throws InterruptedException {
        roadType = roadLink = -1;
        final boolean checking = EngineCheck.on;
        while (!dead && (checking ? EngineCheck.on : osm != null)) {
            Ask a;
            synchronized (LOCK) {
                while (ask == null) LOCK.wait();
                a = ask;
                ask = null;
            }
            if (now() - a.at > REQUEST_MS) continue;
            long t = now();
            OsmFork.Fork f = osm(a);
            int[] in = f != null || a.early || a.wait || a.junction != 0 || a.meters > ROAD_M || !GuideFork.grade(a.type) && a.type != ROAD_ONLY ? null : osmRoad(a);
            if (in != null) {
                // 1.1.2 (approval 337): no such fork, but the way to the turn is a motorway: its near picture comes up at 1050 m
                tgtId = a.id;
                tgtRoad = in[0];
                tgtLink = in[1];
                answer(a, null);
            } else if (f != null) {
                tgtId = a.id;
                tgtRoad = f.type;
                tgtLink = f.link;
                answer(a, new float[] {f.picture, 0, f.degrees});
            } else if (!DIPO.equals(a.to)) answer(a, null); // 0.4.2 (approval 264): Android Auto waits for an answer, and long after none (epp/KorMap); CarPlay does not
            EngineCheck.step(a, f == null ? "none" : f.picture + " dir " + f.degrees); // 1.2.0 (approval 357)
            long w = t + GAP_MS - now();
            if (w > 0) Thread.sleep(w);
        }
    }

    /** the place for the record (sample()), when it is time for the next one */
    private static void sampled() {
        if (!places() || now() - sampledAt < SAMPLE_MS) return;
        try {
            sample();
        } catch (Throwable e) {
            // for the record only: the lookups go on
        }
    }

    /**
     * Between two lookups: GAP_MS from the beginning of the one to the next, FAR_GAP_MS farther out than GuideFork.NEAR, but for a node being
     * confirmed. 1.7.7 (approval 99): a node remembered over a miss is asked for again as soon as one being confirmed.
     * 0.3.0 (approval 217): FAR_GAP_MS also once this lookup has found the junction confirmed before (of 123 turns with an answer none changed its
     * shape after the first one); not while the way onto a motorway at this turn waits for its second finding (enter()). What is read
     * ahead goes by its own AHEAD_GAP_MS: the next lookup comes as that is over, so as often as before. Another turn's question does not wait
     * (1.1.2, approval 352; GAP_MS until then). The places for the record go on meanwhile.
     */
    static long gap(Ask a, long since) {
        boolean open = "confirming-node".equals(DISPLAY.state) || DISPLAY.remembers(now());
        // 1.0.99 (approval 299): nor while the junction is a provisional one: the lookups that can put it right come as often as before
        boolean found = stable() && !DISPLAY.provisional() && !(entId == a.id && entFar == 0 && entSeen > 0);
        if (open || !(a.meters > GuideFork.NEAR || found)) return GAP_MS;
        long g = FAR_GAP_MS;
        if (preAsked >= since) g = Math.max(g, preAsked + AHEAD_GAP_MS - since);
        if (tooAsked >= since) g = Math.max(g, tooAsked + AHEAD_GAP_MS - since);
        return g;
    }

    private static void rest(Ask a, long since) throws InterruptedException {
        long t = now(), g = gap(a, since), least = t, most = Math.max(t + 50L, since + g);
        while (true) {
            synchronized (LOCK) {
                t = now();
                long until = ask != null && ask.id != a.id ? least : most;
                if (t >= until) return;
                long w = until - t;
                if (places()) w = Math.min(w, Math.max(1L, SAMPLE_MS - (t - sampledAt)));
                LOCK.wait(w);
            }
            sampled();
        }
    }

    /** 1.7.5 (approval 89): the car's road at the last lookup of the question now (onId) and of the question before it */
    private static int onId;
    private static long onP = -1, onL = -1, beforeP = -1, beforeL = -1;

    /** 1.1.1 (approval 329): a junction's shape goes out with its first lookup when the map's and the phone's metres are at most this far apart */
    private static final int QUICK_M = 25;

    /** one lookup, as StockGraphNative.collect and CpTurns.turn of HMG_Phone_Projection_TBT do it */
    static float[] look(Ask a) throws Exception {
        StockMapLookahead.enter = entries();
        roadType = roadLink = -1;
        onRoad = false;
        walked = false;
        lookAt = now();
        double la, lo, he;
        synchronized (LOCK) {
            if (now() - posAt > POSITION_MS) return done(a, null, "no position");
            la = lat;
            lo = lon;
            he = heading;
        }
        if (places()) TurnCheck.asked(a.id, a.route, a.place, a.reroutes, now());
        long at = now();
        final long[] ranges = LoadedEngineRanges.read(enginePath);
        placeMs += (int) (now() - at);
        if (ranges.length == 0) return done(a, null, "map engine not loaded");
        at = now();
        long[] road = query(ranges);
        if (road == null || road.length < 7 || road[0] != 0) return done(a, null, "no road " + (road == null || road.length == 0 ? -99 : road[0]));
        onRoad = true;
        kind(road, a);
        roadType = kindType;
        roadLink = kindLink;
        // 1.7.5 (approval 89): asked early (epp/KorTbt, by the distance between the turns): not while the car is, for the map, still on the
        // road the turn before was asked on (the lookup would find the fork just passed)
        // 1.1.3 (approval 347) not by a question asked while the old turn's last metres stand in: the phone gives the new number beside them for up to a second, and passed()
        // took their distance for the new turn's own (341 stayed off at almost every turn on CarPlay)
        if (!a.wait) {
            if (a.id != onId) {
                beforeP = onP;
                beforeL = onL;
                passed(a);
                onId = a.id;
            }
            onM = a.meters;
            onBetween = a.between;
            onD = (int) road[3];
            onP = road[1];
            onL = road[2];
        }
        if (a.early && onP == beforeP && onL == beforeL) return done(a, null, "still on the road before");
        if (a.type == ROAD_ONLY) {
            // 1.8.2 (approval 121): the metres are the turn before's: the road they lead to is not the one into this turn, and into()
            // would keep it (known and near: no more walks)
            if (!a.wait) into(a, road, lo, la);
            return null;
        }
        float[] f = null;
        // 1.6.9 (approval 36): beyond 1200 m only the way into an underpass or overpass by the stock's own code (GuideFork.walk)
        if (a.meters > GuideFork.FAR_CODE && !(GuideFork.asks(a.type, a.junction) && GuideFork.grade(a.type))
                && !(enters(a.type) && a.junction == 0)) return done(a, null, "far, not a fork");
        // 1.7.0 (approval 42): a plain turn beyond GuideFork.NEAR (epp/KorTbt asks so far only when the turn after it is a motorway's):
        // only its way onto a motorway, no junction picture
        if (enters(a.type) && a.junction == 0 && a.meters > GuideFork.NEAR) {
            enter(a, road, lo, la);
            into(a, road, lo, la);
            ahead(a, lo, la);
            return done(a, null, "far, way in only " + (entId == a.id ? entFar : 0));
        }
        if (GuideFork.asks(a.type, a.junction)) {
            // the stock's own guidance codes first: its map marks these forks there, not on the roads
            early(a);
            try {
                f = fork(a, a.type, road, lo, la);
            } finally {
                GuideFork.early(0, 0, -1);
            }
            if (GuideFork.earlyNote.length() > 0) Log.i("EPP-MAP", GuideFork.earlyNote + " turn " + a.id + " m " + Math.round(a.meters));
            // 1.7.0 (approval 49): the plain forks beside a coded underpass or overpass fork taken, numbers only, once for each turn and
            // number of plain forks (their distances move a little with every lookup)
            String pn = GuideFork.plainNote;
            if (pn.length() > 0 && !(a.id + " " + GuideFork.plainNear).equals(plainLogged)) {
                plainLogged = a.id + " " + GuideFork.plainNear;
                Log.i("EPP-MAP", pn + " turn " + a.id);
            }
            // 0.0.2 (approval 165): every fork about the phone's distance (metres beyond it, c with a code, x one with a code left out)
            String fn = GuideFork.forksNote;
            if (fn.length() > 0 && !(a.id + " " + GuideFork.forksNear).equals(forksLogged)) {
                forksLogged = a.id + " " + GuideFork.forksNear;
                Log.i("EPP-MAP", fn + " turn " + a.id);
            }
            into(a, road, lo, la);
            if (GuideFork.byEngine + GuideFork.byGps >= 20) {
                Log.i("EPP-MAP", "place: engine " + GuideFork.byEngine + " gps " + GuideFork.byGps + " most apart " + GuideFork.apartMost + " m");
                GuideFork.byEngine = GuideFork.byGps = GuideFork.apartMost = 0;
            }
            // nothing else comes of these turns: without a fork the phone's own picture stays
            long[][] way = f == null ? null : GuideFork.pairs;
            GuideFork.Road o = f == null ? null : GuideFork.out;
            int od = GuideFork.outDir;
            String why = GuideFork.why;
            boolean plainCode = GuideFork.plainCode;
            int side = GuideFork.sideRoads << 6 | GuideFork.sideDir;
            String pn2 = GuideFork.node;
            double pm = GuideFork.nodeAt;
            // 1.1.2 (approval 345): a fork found while the car is, for the map, still on the old road counts for nothing either (approval 341 does so for plain junctions)
            if (f != null && (old(a, road) || oldNode(a, pn2, pm))) {
                note(a.id, "old road turn " + a.id + " ", "over fork " + (int) f[0] + " dir " + f[2]);
                f = null;
                o = null;
                way = null;
            }
            // 1.1.2 (approval 350): a coded fork on the straight way goes out with its first look, as a plain junction does (approval 329)
            f = DISPLAY.apply(String.valueOf(a.id), pn2, f, now(), a.meters, a.limit, lo, la, false, f != null && plainCode && !a.early && a.meters <= GuideFork.FAR_CODE
                    && pm >= 0 && Math.abs(pm - a.meters) <= Math.max(8, a.meters * 0.05) && !old(a, road));
            point(a, pn2, pm);
            if (f != null && o != null && stable()) {
                out(a, o, od);
                nameLater(a, o.parcel, o.link);
            }
            // 1.6.9 (approval 40): no fork with a picture, but one plain fork of two ways, the same in two lookups in a row: its way on the
            // phone's side is the way this turn takes, for the next turn ahead (an underpass or overpass only, ahead())
            if (f == null && GuideFork.plainOut != null) {
                if (GuideFork.plainNode.equals(plainSeenNode) && a.id == plainSeenId) {
                    if (outId != a.id || outRoad != GuideFork.plainOut) Log.i("EPP-MAP", "plain out turn " + a.id + " m " + Math.round(a.meters));
                    out(a, GuideFork.plainOut, GuideFork.plainOutDir);
                    outPlain = true;
                }
                plainSeenNode = GuideFork.plainNode;
                plainSeenId = a.id;
            }
            if (f != null && way != null && stable()) big(a, way);
            ahead(a, lo, la);
            // 1.2.2 (approvals 376 to 378): no picture of the map's own at a keep or slight turn: the plain fork there as the stock's engine draws it, where that is not the
            // fixed one; within SIDE_FAR, the same in two lookups in a row, then for the whole turn
            if (a.id != sideId) {
                sideId = a.id;
                sideSeen = sideFix = 0;
            }
            if (f != null) sideSeen = -1; // the map had a picture of its own for this turn: nothing in its place when it is lost
            else if (sideSeen >= 0 && sideSeen < 2 && a.meters <= SIDE_FAR) {
                sideSeen = side == 0 ? 0 : side == sideFix ? sideSeen + 1 : 1;
                sideFix = side;
            }
            if (f == null && sideSeen >= 2 && !old(a, road)) f = new float[] {13, sideFix >> 6, (sideFix & 63) * 7.5f, a.meters, 0, 0, 0, 0, 0};
            return done(a, f, why + " / " + DISPLAY.state);
        }
        int kind = (a.junction == 1 || a.type == 6 || a.type == 7) ? 1 : 0;
        long[] sel = null;
        final HashMap<String, long[]> seen = new HashMap<String, long[]>();
        StockMapLookahead.Reader reader = new StockMapLookahead.Reader() {
            @Override
            public long[] read(long p, long l, int d) {
                String k = p + ":" + l + ":" + d;
                if (seen.containsKey(k)) return seen.get(k);
                long[] v = CACHE.get(p, l, d, now());
                if (v == null) {
                    v = geometry(new long[] {0, p, l, d, 0, 0, 0});
                    CACHE.put(p, l, d, now(), v);
                }
                seen.put(k, v);
                return v;
            }
        };
        StockMapLookahead.side = a.type == 1 || a.type == 20 || a.type == 47 ? -1 : a.type == 2 || a.type == 21 || a.type == 48 ? 1 : 0;
        long[] g = StockMapLookahead.find(geometry(road), (int) road[3], lo, la, a.meters, a.id, kind, reader);
        String why = StockMapLookahead.lastReason + StockMapLookahead.unread + StockMapLookahead.bend;
        long[][] close = g == null && "multiple-nearby-target-nodes".equals(StockMapLookahead.lastReason) ? StockMapLookahead.close : null;
        boolean far = g == null && "target-distance-not-found".equals(StockMapLookahead.lastReason); // approval 411
        // 1.0.99 (approval 299): the walk could not read on: its junction is confirmed as a provisional one (MapJunctionDisplay)
        // 1.2.0 (approval 361): and one that was picked where the way parts
        boolean cut = StockMapLookahead.unread.length() > 0, branch = "matched-branch".equals(StockMapLookahead.lastReason);
        if (g == null) missed(0, "turn " + a.id + " type " + a.type, a.meters);
        // 1.3.2 beta (approvals 396, 397): several junctions fit: the one the phone's road name or its next guidance speaks for
        boolean sure = false;
        if (kind == 0 && StockMapLookahead.side != 0 && a.junction == 0) {
            long[] t = pair(a, geometry(road), (int) road[3], lo, la, he, at, kind, reader);
            if (t != null) {
                g = t;
                why = "matched-" + pairWhy;
                sure = true;
                cut = branch = false;
            }
        }
        // 1.7.7 (approval 100): the walk's own distance to the junction it found (StockMapLookahead.frame), for the record
        double gm = g != null && g.length > 5 && (g[0] == 3 || g[0] == 5 || g[0] == 8) ? g[5] : -1;
        if (g != null && g[0] != 6) {
            long[] c = CompoundRoadGraph.expand(g, kind, reader);
            if (c != null) g = c;
        }
        StockRoadGeometry ok = StockRoadGeometry.decode(g);
        if (ok != null && ok.status == 0 && ok.valid > 0) {
            StringBuilder s = new StringBuilder().append(at);
            for (long n : g) s.append(',').append(n);
            f = StockMapJunction.drawTarget(s.toString(), now(), lo, la, he, "", a.type, a.junction, a.hasExit, a.exit, a.meters, a.limit, a.id);
            why += " / " + StockMapJunction.diagnostic();
            if (f != null && f[0] == 13) {
                sel = StockMapJunction.out();
                note(a.id, "streets turn " + a.id + " type " + a.type + " ", StockMapJunction.streets());
                note(a.id, "bend turn " + a.id + " type " + a.type + " ", StockMapJunction.bend()); // 1.2.0 (approval 362)
                f = streets(a, f);
            }
            String refused = f == null ? StockMapJunction.refused() : null;
            if (f == null) nameLater(a, StockMapJunction.arms());
            if (f == null && !a.hasExit && a.junction == 0 && (a.type == 1 || a.type == 2)) {
                // a plain "turn right" into a motorway's slip road, too flat for a turn: only the map's road kinds may say so
                f = StockMapJunction.drawTarget(s.toString(), now(), lo, la, he, "", a.type == 1 ? 22 : 23, 0, false, 0, a.meters, a.limit, a.id);
                if (f != null && f[0] != 17 && f[0] != 18) f = null;
                if (f != null) why += " / slip road";
            }
            if (f == null) note(a.id, "refused turn " + a.id + " type " + a.type, refused);
        }
        long[][] way = null;
        GuideFork.Road o = null;
        int od = 0;
        if (f != null && (f[0] == 17 || f[0] == 18)) {
            // a motorway exit that the phone calls a turn: one only where the stock's code says so, as for all the others
            float[] e = fork(a, f[0] == 18 ? 22 : 23, road, lo, la);
            into(a, road, lo, la);
            if (e != null && e[0] == f[0]) {
                way = GuideFork.pairs;
                o = GuideFork.out;
                od = GuideFork.outDir;
            } else {
                f = null;
                why += " / no exit by the code";
            }
        }
        // 1.1.2 (approval 341): not before the car is on the road the turn before was left by
        if (f != null && f[0] == 13 && (old(a, road) || oldNode(a, StockMapJunction.node(), gm))) {
            note(a.id, "old road turn " + a.id + " ", "over streets " + (int) f[1] + " dir " + f[2]);
            f = null;
            why += " / still on the old road";
        }
        f = DISPLAY.apply(String.valueOf(a.id), StockMapJunction.node(), f, now(), a.meters, a.limit, lo, la, cut,
                f != null && f[0] == 13 && a.junction == 0 && !a.early && gm >= 0 && Math.abs(gm - a.meters) <= Math.min(QUICK_M, Math.max(8, a.meters * 0.08)), branch, sure); // 1.1.1 (approval 329), 8 % since 1.1.2 (approval 341)
        point(a, StockMapJunction.node(), gm);
        if (places() && !shadowed && f != null && f[0] == 13 && enters(a.type) && DISPLAY.node() != null && !"confirming-node".equals(DISPLAY.state))
            TurnCheck.shown(a.id, a.route, a.place, a.reroutes, DISPLAY.node(), Math.round(f[2] / 7.5f), now());
        if (f != null && stable()) {
            if (sel != null && f[0] == 13) nameLater(a, sel[0], sel[1]);
            // the way this turn takes: a motorway exit's by the code, a junction's by the road that was matched
            if (o == null && sel != null && f[0] == 13) {
                o = GuideFork.at(reader(), sel[0], sel[1], sel[2], sel[3], now());
                od = GuideFork.atDir;
            }
            if (o != null) out(a, o, od);
            if (o != null && f[0] != 13) nameLater(a, o.parcel, o.link);
        }
        if (f != null && way != null && stable()) big(a, way);
        // a plain turn: whether the way it takes leads onto a motorway, by the stock's code of that way
        if (kind == 0 && enters(a.type)) {
            enter(a, road, lo, la);
            into(a, road, lo, la);
        }
        // no walk in this lookup (a roundabout, a junction that is no plain turn): one of its own while the road into it is not known
        if (!walked) into(a, road, lo, la);
        ahead(a, lo, la);
        // 1.2.2 (approval 358): a roundabout with the phone's own angle: its ways out by the map as side streets, the way taken by the phone
        if (a.junction == 1 && a.hasExit) {
            float[] r = rounds(a);
            if (r != null) {
                f = r;
                why += " / ring";
            } else if (rpTries == 0 && rpRounds > 0) {
                f = null; // not read to its end yet: nothing that would change a moment later
                why += " / ring being read";
            }
        }
        if (close != null && g == null && kind == 0 && enters(a.type) && places() && !shadowed) close(a, f, close, "", lo, la, he, at, reader);
        if (far && g == null && kind == 0 && a.junction == 0 && enters(a.type) && places() && !shadowed) wide(a, f, geometry(road), (int) road[3], lo, la, he, at, reader);
        return done(a, f, why + " / " + DISPLAY.state);
    }

    /**
     * approval 407, for the record only: two junctions as near to the phone's distance, none was taken: "close turn N type T m M road R a SHAPE b SHAPE now SHAPE at NODE
     * NODE": R the link type of the road between them (8: inside a junction, -2 none, -1 not known), SHAPE the streets/direction each one would give, the nearer
     * first (406 would take it where R is 8), now what is shown. Once for a turn and pair, CLOSE_MOST times for a turn.
     * approval 411: "... m M next road R ...": a is the junction at the phone's distance, without a road to the side of the turn, b the next one, that has one
     */
    private static final int CLOSE_MOST = 4;
    private static int closeId, closeTries;
    private static String closeSet = "";

    /** approval 411, for the record only: the look for such a pair, every WIDE_M of the phone's distance */
    private static final float WIDE_M = 40;
    private static int wideId;
    private static float wideAt;

    private static void wide(Ask a, float[] now, long[] from, int dir, double lo, double la, double he, long at, StockMapLookahead.Reader in) {
        if (a.id == wideId && Math.abs(a.meters - wideAt) < WIDE_M) return;
        wideId = a.id;
        wideAt = a.meters;
        long[][] two = StockMapLookahead.wide(from, dir, lo, la, a.meters, a.id, 0, in);
        if (two != null) close(a, now, two, " next", lo, la, he, at, in);
    }

    private static void close(Ask a, float[] now, long[][] two, String what, double lo, double la, double he, long at, StockMapLookahead.Reader in) {
        if (a.id != closeId) {
            closeId = a.id;
            closeTries = 0;
            closeSet = "";
        }
        String k = " " + two[0][7] + ":" + two[0][8] + "+" + two[1][7] + ":" + two[1][8];
        if (closeTries >= CLOSE_MOST || closeSet.contains(k)) return;
        closeSet += k;
        closeTries++;
        Object[] was = StockMapJunction.keep();
        try {
            StringBuilder s = new StringBuilder("close turn ").append(a.id).append(" type ").append(a.type).append(" m ").append(Math.round(a.meters)).append(what).append(" road ")
                    .append(StockMapLookahead.between(two[0], two[1]));
            String nodes = "";
            for (int i = 0; i < 2; i++) {
                long[] c = CompoundRoadGraph.expand(two[i], 0, in);
                StringBuilder e = new StringBuilder().append(at);
                for (long v : c != null ? c : two[i]) e.append(',').append(v);
                float[] f = StockMapJunction.drawTarget(e.toString(), now(), lo, la, he, "", a.type, a.junction, a.hasExit, a.exit, what.length() > 0 && i == 1 ? two[1][5] : a.meters, a.limit, a.id);
                s.append(i == 0 ? " a " : " b ").append(two[i][5]).append(' ');
                if (f == null || f[0] != 13) s.append("none (").append(StockMapJunction.diagnostic()).append(')');
                else {
                    nodes += " " + StockMapJunction.node();
                    int roads = (int) f[1];
                    double dir = f[2];
                    CompoundJunction.Plain p = StockMapJunction.plain != null ? StockMapJunction.plain : CompoundJunction.reason.equals(StockMapJunction.diagnostic()) ? CompoundJunction.plain : null;
                    StockMapLookahead.Reader e2 = entries();
                    if (p != null && e2 != null) {
                        StockStreets o = StockStreets.of(p, new StockStreets.Reader() {
                            @Override
                            public long[] read(long parcel, long link, int direction) {
                                return outs(parcel, link, direction);
                            }
                        });
                        if (o.roads != 0) {
                            roads = o.roads;
                            dir = o.direction;
                        }
                    }
                    s.append(roads).append('/').append(Math.round(dir / 7.5));
                }
            }
            s.append(" now ").append(now == null ? "none" : (int) now[0] + "/" + (int) now[1] + "/" + Math.round(now[2] / 7.5));
            Log.i("EPP-MAP", s + at() + nodes);
        } finally {
            StockMapJunction.back(was);
        }
    }

    /**
     * 1.3.2 beta (approvals 396, 397): two or more junctions close together that all fit the turn. By the phone's road name: the one whose way out alone has that name
     * in the car's map. Else by its next guidance: the one from whose way out alone a junction with a way to that side is as far on as the phone says.
     * Every one of them must be known (its way out found, its name or its roads read), else nothing is said. Once found it counts for the whole turn.
     */
    static final int PAIR_MOST = 5, PAIR_TRIES = 8, NEXT_LEAST = 100;
    private static int pairId, pairTries;
    private static String pairNode, pairSet, pairWhy = "";

    private static long[] pair(Ask a, long[] from, int dir, double lo, double la, double he, long at, int kind, StockMapLookahead.Reader in) {
        if (a.id != pairId) {
            pairId = a.id;
            pairTries = 0;
            pairNode = pairSet = null;
        }
        boolean name = a.road.length() > 0 && !guard.namesOff(), next = a.cm >= NEXT_LEAST && a.cm <= 1200 && enters(a.ctype);
        if (pairNode == null && (pairTries >= PAIR_TRIES || !name && !next)) return null;
        java.util.List<StockMapLookahead.Near> l = StockMapLookahead.near(from, dir, lo, la, a.meters, a.id, kind, in);
        if (pairNode != null) {
            for (StockMapLookahead.Near n : l) if (n.node.equals(pairNode)) return n.frame;
            return null;
        }
        if (l.size() < 2 || l.size() > PAIR_MOST) return null;
        StringBuilder k = new StringBuilder();
        for (StockMapLookahead.Near n : l) k.append(n.node).append(' ');
        k.append(name ? a.road : "").append(next ? " " + a.ctype + " " + a.cm : "");
        if (k.toString().equals(pairSet)) return null;
        pairSet = k.toString();
        pairTries++;
        long t = now();
        long[][] out = new long[l.size()][];
        for (int i = 0; i < out.length; i++) {
            long[] g = l.get(i).frame, c = CompoundRoadGraph.expand(g, kind, in);
            StringBuilder s = new StringBuilder().append(at);
            for (long v : c != null ? c : g) s.append(',').append(v);
            float[] f = StockMapJunction.drawTarget(s.toString(), now(), lo, la, he, "", a.type, a.junction, a.hasExit, a.exit, a.meters, a.limit, a.id);
            out[i] = f != null && f[0] == 13 ? StockMapJunction.out() : null;
            if (out[i] == null) {
                note(a.id, "pair turn " + a.id + " ", "of " + out.length + ": one has no way out (" + StockMapJunction.diagnostic() + ")");
                return null;
            }
        }
        int one = -1, many = 0;
        StringBuilder s = new StringBuilder();
        if (name) {
            for (int i = 0; i < out.length; i++) {
                String n = name(out[i][0], out[i][1]);
                s.append(" | ").append(n);
                if (n.startsWith("?")) {
                    many = 9;
                    break;
                }
                if (n.replace(" ", "").equals(a.road.replace(" ", ""))) {
                    one = i;
                    many++;
                }
            }
            if (many == 1) {
                pairNode = l.get(one).node;
                pairWhy = "name";
            }
        }
        StringBuilder r = new StringBuilder();
        if (pairNode == null && next) {
            many = 0;
            for (int i = 0; i < out.length; i++) {
                GuideFork.Road o = GuideFork.at(reader(), out[i][0], out[i][1], out[i][2], out[i][3], now());
                int d = GuideFork.atDir;
                int v = o == null ? -1 : StockMapLookahead.reach(in.read(o.parcel, o.link, d), d, a.cm, a.ctype == 1 || a.ctype == 20 || a.ctype == 47 ? -1 : 1, in);
                r.append(' ').append(v);
                if (v < 0) {
                    many = 9;
                    pairSet = null; // once more: what was read by now is kept
                    break;
                }
                if (v == 1) {
                    one = i;
                    many++;
                }
            }
            if (many == 1) {
                pairNode = l.get(one).node;
                pairWhy = "next";
            }
        }
        if (places()) Log.i("EPP-MAP", "pair turn " + a.id + " of " + out.length + (pairNode == null ? " open" : " " + (one + 1) + " by " + pairWhy) + " next" + r + " in "
                + (now() - t) + " ms road name " + a.road + s);
        return pairNode == null ? null : l.get(one).frame;
    }

    /**
     * 1.8.0, for the record only: a line about a plain junction, once for each turn and content. "streets turn N ours R/D engine R/D arms ..."
     * (approval 107): the side streets and direction as shown and as the engine's maths (GuideFork.engine) gives them for the same roads, their
     * angles, * the way taken. "refused turn N ..." (approval 108): a junction that was found but not drawn: few (under three roads), far (none
     * near the angle asked), close (two alike), sides (not one way to the turn's side), overlap (two in one sector), and its roads. "next": the
     * turn after the one ahead, read before (shape())
     */
    private static final java.util.LinkedHashMap<String, Boolean> NOTED = new java.util.LinkedHashMap<String, Boolean>();

    private static void note(int id, String head, String what) {
        if (what == null) return;
        String s = head + what;
        if (NOTED.put(s, Boolean.TRUE) != null) return;
        if (NOTED.size() > 128) NOTED.remove(NOTED.keySet().iterator().next());
        Log.i("EPP-MAP", s);
    }

    /**
     * 0.1.1 (approval 190), for the record only: the walk found no junction where the phone has one: "missed turn N type T m METRES WHY to METRES
     * nodes METRES/ROADS ...", the junctions it came to (StockMapLookahead.nodes; next: metres after the turn ahead). At once for another turn
     * or reason, else every MISSED_MS: the distances change with every lookup. slot 0 the turn ahead, 1 the one after it
     */
    private static final long MISSED_MS = 5000L;
    private static final String[] missedWhat = {"", ""};
    private static final long[] missedAt = new long[2];

    private static void missed(int slot, String who, float metres) {
        if (StockMapLookahead.reached < 0) return; // it did not begin: no junctions, and the answer's line has the reason
        String k = who + " " + StockMapLookahead.lastReason;
        long t = now();
        if (k.equals(missedWhat[slot]) && t - missedAt[slot] < MISSED_MS) return;
        missedWhat[slot] = k;
        missedAt[slot] = t;
        Log.i("EPP-MAP", "missed " + who + " m " + Math.round(metres) + " " + StockMapLookahead.lastReason + StockMapLookahead.unread + " to "
                + Math.round(StockMapLookahead.reached) + " nodes" + (StockMapLookahead.nodes.length() == 0 ? " none" : StockMapLookahead.nodes));
    }

    /**
     * 1.8.0 (approval 112): the side streets of a junction merged from a loop of roads, by the stock's order (StockStreets) in place of all roads
     * out of the loop; without a result the old ones stand. Both in the record with every change. 0.4.0 (approval 247): no switch any more.
     */
    private static final HashMap<String, long[]> OUTS = new HashMap<String, long[]>();

    /** approval 404: which roads may be entered, for the walk where the way parts; null when these reads are off */
    private static StockMapLookahead.Reader entries() {
        if (guard.streetsOff()) return null;
        return new StockMapLookahead.Reader() {
            @Override
            public long[] read(long parcel, long link, int direction) {
                return outs(parcel, link, direction);
            }
        };
    }

    private static float[] streets(Ask a, float[] f) {
        CompoundJunction.Plain p = CompoundJunction.plain;
        // the diagnostic is the compound junction's own: a plain one in this lookup leaves an old Plain behind
        // 1.3.0 beta (trial 387): and the junctions of one node
        if (StockMapJunction.plain != null) p = StockMapJunction.plain;
        else if (p == null || !CompoundJunction.reason.equals(StockMapJunction.diagnostic())) return f;
        if (guard.streetsOff()) return f;
        StockStreets.Reader reader = new StockStreets.Reader() {
            @Override
            public long[] read(long parcel, long link, int direction) {
                return outs(parcel, link, direction);
            }
        };
        StockStreets s = StockStreets.of(p, reader);
        note(a.id, "merged turn " + a.id + " type " + a.type + " ", s.note((int) f[1], f[2]));
        float[] n = f.clone();
        if (s.roads != 0) {
            n[1] = s.roads;
            n[2] = (float) s.direction;
        }
        trial(a, p, reader, f, n);
        return n;
    }

    /**
     * 1.3.0 beta (trial 387), for the record only: where the picture is another one than without 387: "trial387 turn N type T was ROADS/DIR|none now ROADS/DIR
     * at the car's place". Once for a turn and pair of pictures; reads nothing that was not read for the picture itself but the same kept answers
     */
    private static void trial(Ask a, CompoundJunction.Plain p, StockStreets.Reader reader, float[] f, float[] n) {
        String was = (int) f[1] + "/" + Math.round(f[2] / 7.5);
        if (p == StockMapJunction.plain) {
            if (StockMapJunction.two) was = "none";
        } else {
            StockStreets o = StockStreets.of(p, reader, false);
            if (o.roads != 0) was = o.roads + "/" + Math.round(o.direction / 7.5);
        }
        String now = (int) n[1] + "/" + Math.round(n[2] / 7.5);
        if (was.equals(now)) return;
        String s = "trial387 turn " + a.id + " type " + a.type + " was " + was + " now " + now;
        if (NOTED.put(s, Boolean.TRUE) != null) return;
        if (NOTED.size() > 128) NOTED.remove(NOTED.keySet().iterator().next());
        Log.i("EPP-MAP", s + " m " + Math.round(a.meters) + at());
    }

    /** MapLib.outs under its guard; what was read is kept: the map does not change on a drive */
    private static long[] outs(long parcel, long link, int direction) {
        String k = parcel + ":" + link + ":" + direction;
        long[] r = OUTS.get(k);
        if (r != null) return r;
        guard.streets(true);
        try {
            r = MapLib.outs(parcel, link, direction);
        } finally {
            guard.streets(false);
        }
        if (r == null || r.length == 0 || r[0] != 0) return r;
        if (OUTS.size() >= 128) OUTS.clear();
        OUTS.put(k, r);
        return r;
    }

    /**
     * 1.6.8 (approval 28): the turn's place by the phone's last step (KorTbt.estimate), for GuideFork's underpass or overpass fork before
     * GuideFork.NEAR. Only within EARLY_MS of the step, and as far as the car came since by that speed; the map's place of a fork is about
     * EARLY_MAP_M nearer than the phone's (K7: 18 m on average, 13 m median, 53 forks). A step this lookup is too late for, or
     * one without an estimate, still counts as a step (GuideFork.early): two in a row must find the same fork.
     */
    private static final long EARLY_MS = 3000L;
    private static final int EARLY_MAP_M = 20;

    private static void early(Ask a) {
        if (a.chain == 0 || a.step <= 0) {
            GuideFork.early(0, 0, -1);
            return;
        }
        long t = now();
        int m = -1;
        if (a.est >= 0 && t >= a.stepAt && t - a.stepAt <= EARLY_MS && t >= a.estAt)
            m = (int) Math.round(a.est - a.estV * (t - a.estAt) / 100000.0) - EARLY_MAP_M;
        GuideFork.early(a.chain, a.step, m);
    }

    /** the phone's plain turns to a side, as KorTbt.enters, and their side */
    static boolean enters(int type) {
        return type == 1 || type == 2 || type == 20 || type == 21 || type == 47 || type == 48;
    }

    private static int side(int type) {
        return type == 1 || type == 20 || type == 47 ? -1 : 1;
    }

    private static GuideFork.Reader reader() {
        return new GuideFork.Reader() {
            @Override
            public long[] read(long p, long l, int d) {
                return roadRead(p, l, d);
            }
        };
    }

    /**
     * The road the turn ahead is left by, when the map has it (a fork or exit by its code, a junction by the road matched, a way onto a
     * motorway by its code): the turn after it is looked up from there, OUT_MS long.
     */
    private static final long OUT_MS = 5000L, AHEAD_GAP_MS = 1500L, AHEAD_MS = 6000L;
    private static int outId, outDir;
    private static GuideFork.Road outRoad;
    /** 1.6.9 (approval 40): the plain fork seen in the last lookup, and whether the way out came from one */
    private static String plainSeenNode, plainLogged = "", forksLogged = "";
    private static int plainSeenId;
    private static boolean outPlain;
    private static long outAt = -100000L;

    /**
     * 1.1.2 (approvals 341, 345): the turn before was passed (its last metres PASSED_M at most, this one's more): while the car is, for the map, still on
     * the road before that turn or on one straight on over it (not the way it was left by), a junction or fork found counts for nothing. OLD_MS at most
     */
    private static final long OLD_MS = 8000L;
    private static final int PASSED_M = 60;
    private static float onM = -1;
    private static int onD;
    private static long oldAt;
    private static int oldId, oldRoute, oldRe, oldNodeId, onBetween = -1;
    private static String oldNode;
    private static java.util.HashSet<String> oldRoads;

    private static void passed(Ask a) {
        boolean way = onId == 0 || a.route == oldRoute && a.reroutes == oldRe;
        oldRoute = a.route;
        oldRe = a.reroutes;
        oldId = 0;
        oldNode = null;
        if (!way || onId == 0 || onM < 0 || onM > PASSED_M) return;
        // 1.1.3 (approval 347) the junction confirmed for the turn just passed is not this turn's, however close the two are: the phone often goes over to the next turn
        // while the car is still before the old one. The same turn under a new number has the same metres from the turn before it: not then
        oldNode = a.between == 0 || a.between > 0 && a.between == onBetween ? null : DISPLAY.confirmed(String.valueOf(onId));
        oldNodeId = a.id;
        oldAt = now();
        if (a.meters <= onM + 20 && !a.known) return;
        oldId = a.id;
        oldRoads = new java.util.HashSet<String>();
        if (outId == onId && outRoad != null) {
            // straight on over that junction too: the map's place often goes on there a little before it comes over to the way taken
            String out = outRoad.parcel + ":" + outRoad.link;
            GuideFork.Road b = GuideFork.roadOf(reader(), beforeP, beforeL, onD, now());
            if (b != null) oldRoads = after(b, onD, out);
            oldRoads.removeAll(after(outRoad, outDir, ""));
            // 1.1.3 (approval 347) but the roads up to that junction are the old way even where the new one comes back to them (a block of 100 m)
            if (b != null) upTo(b, onD, out, 0, 0, new java.util.HashSet<String>());
        }
        oldRoads.add(beforeP + ":" + beforeL + ":" + onD);
    }

    /** the road and those that follow it, up to 300 m on, 16 at most */
    private static java.util.HashSet<String> after(GuideFork.Road r, int dir, String not) {
        java.util.HashSet<String> all = new java.util.HashSet<String>();
        java.util.ArrayList<Object[]> open = new java.util.ArrayList<Object[]>();
        open.add(new Object[] {r, dir, -r.length}); // counted from its end
        all.add(r.parcel + ":" + r.link + ":" + dir); // the way too: after a U-turn the car is on the same road
        for (int i = 0; i < open.size() && i < 16; i++) {
            GuideFork.Road q = (GuideFork.Road) open.get(i)[0];
            int d = (Integer) open.get(i)[1];
            double m = (Double) open.get(i)[2] + q.length;
            if (m > 300) continue;
            // the end the car comes to: where the road read the other way begins
            long[] e = GuideFork.endOf(q, d);
            for (long[] o : q.outs) {
                if (o[0] == q.parcel && o[1] == q.link || not.equals(o[0] + ":" + o[1])) continue;
                GuideFork.Road n = GuideFork.at(reader(), o[0], o[1], e[0], e[1], now());
                if (n != null && all.add(n.parcel + ":" + n.link + ":" + GuideFork.atDir)) open.add(new Object[] {n, GuideFork.atDir, m});
            }
        }
        return all;
    }

    /** the roads from this one to the junction the way out begins at, onM + 60 m at most, put among the old ones; whether it was reached */
    private static boolean upTo(GuideFork.Road q, int d, String out, double m, int n, java.util.HashSet<String> been) {
        String k = q.parcel + ":" + q.link + ":" + d;
        if (n > 6 || m > onM + 60 || !been.add(k)) return false;
        boolean here = false;
        for (long[] o : q.outs) if (out.equals(o[0] + ":" + o[1])) here = true;
        long[] e = GuideFork.endOf(q, d);
        if (!here) for (long[] o : q.outs) {
            if (o[0] == q.parcel && o[1] == q.link) continue;
            GuideFork.Road r = GuideFork.at(reader(), o[0], o[1], e[0], e[1], now());
            int rd = GuideFork.atDir;
            if (r != null && upTo(r, rd, out, m + (n == 0 ? 0 : q.length), n + 1, been)) {
                here = true;
                break;
            }
        }
        if (here) oldRoads.add(k);
        return here;
    }

    /** the junction or fork found is the one of the turn just passed (OLD_MS at most), m metres on by the map: the car is still close to it */
    private static boolean oldNode(Ask a, String node, double m) {
        return m <= PASSED_M + 40 && node != null && oldNode != null && oldNodeId == a.id && now() - oldAt <= OLD_MS && oldNode.equals(node);
    }

    private static boolean old(Ask a, long[] road) {
        if (oldId == 0 || oldId != a.id) return false;
        if (now() - oldAt > OLD_MS || !oldRoads.contains(road[1] + ":" + road[2] + ":" + road[3])) {
            oldId = 0;
            return false;
        }
        return true;
    }

    private static void out(Ask a, GuideFork.Road r, int dir) {
        outPlain = false;
        outId = a.id;
        outRoad = r;
        outDir = dir;
        outAt = now();
    }

    /**
     * The way onto a motorway or urban expressway at a plain turn (GuideFork.enter): the stock's far picture of it, 160 to 162. Taken
     * when two lookups in a row find it at the same fork, kept for this turn until four in a row find none. entFar goes with every answer.
     */
    private static int entId, entFar, entSeen, entMiss;
    private static String entNode = "", entNote = "";

    private static void enter(Ask a, long[] road, double lo, double la) {
        if (a.id != entId) {
            entId = a.id;
            entFar = entSeen = entMiss = 0;
            entNode = "";
        }
        long[] place = placeRead();
        boolean own = place != null && place.length == 6 && place[0] == 0 && (place[3] == 0 || place[3] == 1);
        walked = true;
        // 1.7.0 (approval 42): beyond GuideFork.NEAR by the phone's last step (early), as for an underpass far out
        boolean farIn = a.meters > GuideFork.NEAR;
        int far;
        if (farIn) {
            early(a);
            GuideFork.farEnter = true;
        }
        try {
            far = GuideFork.enter(own ? place[1] : road[1], own ? place[2] : road[2], (int) (own ? place[3] : road[3]),
                    own ? place[4] : -1, own ? place[5] : -1, lo, la, side(a.type), a.meters, now(), reader());
        } finally {
            if (farIn) {
                GuideFork.farEnter = false;
                GuideFork.early(0, 0, -1);
            }
        }
        if (farIn && GuideFork.earlyNote.length() > 0 && !GuideFork.earlyNote.equals(entNote)) {
            entNote = GuideFork.earlyNote;
            Log.i("EPP-MAP", "way in " + entNote + " turn " + a.id + " m " + Math.round(a.meters));
        }
        if (far == 0) {
            entSeen = 0;
            entNode = "";
            if (entFar != 0 && ++entMiss >= 4) {
                entFar = 0;
                Log.i("EPP-MAP", "enter none (" + GuideFork.why + ") turn " + a.id + " m " + (int) a.meters);
            }
            return;
        }
        entMiss = 0;
        String node = GuideFork.node + ":" + far;
        if (node.equals(entNode)) entSeen++;
        else {
            entNode = node;
            entSeen = 1;
        }
        if (entSeen < 2) return;
        if (far != entFar) Log.i("EPP-MAP", "enter " + far + " (" + GuideFork.why + ") turn " + a.id + " type " + a.type + " m " + (int) a.meters);
        entFar = far;
        // the way the turn takes, when the junction itself was not matched
        if ((outId != a.id || now() - outAt > OUT_MS) && GuideFork.out != null) out(a, GuideFork.out, GuideFork.outDir);
    }

    /** 1.6.9 (approval 37): the turn ahead this close, the next one is looked for also when it alone is within 1200 m */
    static final int NEXT_NEAR = 200;

    /**
     * The turn after the one ahead, from the road that one is left by: an underpass, overpass or motorway exit by the stock's codes
     * (GuideFork.from), or the way onto a motorway at a plain turn (enterFrom). Its own steadiness: AHEAD for the first, two alike in a
     * row for the second. What was found goes with every answer until it is AHEAD_MS old.
     */
    private static final MapJunctionDisplay AHEAD = new MapJunctionDisplay();
    /**
     * 1.2.1 (approval 370): whether an exit and the fork at most COMBO_M after it are drawn in one (19, 20), as the engine's IsCombinationCondition has it: not when
     * the road after the exit and the road after the fork are both of the motorway class (road type 0 or 1). For the next turn bothId: 0 not
     * known, 1 no, 2 yes.
     */
    static final int COMBO_M = 300;
    private static int bothId, both;

    private static void both(Ask a, GuideFork.Road after) {
        if (bothId != a.nid) {
            bothId = a.nid;
            both = 0;
        }
        if (outPlain || after == null || a.nm > COMBO_M || a.ntype != 13 && a.ntype != 14 && a.ntype != 52 && a.ntype != 53) return;
        long[] x = kindOk(outRoad.parcel, outRoad.link), y = kindOk(after.parcel, after.link);
        if (x == null || y == null) return;
        int v = x[1] <= 1 && y[1] <= 1 ? 1 : 2;
        if (v != both) Log.i("EPP-MAP", "roads after turn " + a.id + " type " + x[1] + " link " + x[6] + ", after next " + a.nid + " type " + y[1] + " link " + y[6]
                + " -> " + (v == 2 ? "together" : "apart"));
        both = v;
    }

    private static int sideId, sideSeen, sideFix;
    private static final int SIDE_FAR = 1000;
    private static int preId, preNear, preDir, preFar, preSeen;
    private static long preAt = -100000L, preAsked = -100000L;
    private static String preNode = "", preLogged = "";
    /** 1.5.9.11: the kind of the road into the next turn (as tgt... for the turn ahead), found with its picture */
    private static int preRoad = -1, preLink = -1;
    /**
     * 1.5.9.11: the turn after the next one, for the third row of the HUD list (the stock's list has 161, 84 and the like there too):
     * looked up from the road the next turn is left by, so only where the map has the next turn, in the same way and with its own
     * steadiness. Not in a lookup that has already taken THIRD_MS (the walks before it come first).
     */
    private static final MapJunctionDisplay THIRD = new MapJunctionDisplay();
    private static final long THIRD_MS = 800L;
    private static long lookAt;
    private static int out2Of, out2Dir;
    private static GuideFork.Road out2Road;
    private static long out2At = -100000L;
    private static int tooId, tooNear, tooDir, tooFar, tooSeen;
    private static long tooAt = -100000L, tooAsked = -100000L;
    private static String tooNode = "", tooLogged = "";

    private static void ahead(Ask a, double lo, double la) {
        if (a.nid == 0) return;
        boolean wantShape = false;
        if (a.nid != preId) {
            preId = a.nid;
            preNear = preDir = preFar = preSeen = 0;
            preRoad = preLink = -1;
            preNode = "";
            AHEAD.clear();
            out2Road = null;
        }
        if (now() - preAt > AHEAD_MS) {
            preNear = preDir = preFar = 0;
            preRoad = preLink = -1;
        }
        // 1.3.3 beta (approval 402): a roundabout next: its ways out alone, by the way this turn is left by
        if (a.njunction == 1) {
            ringAhead(a);
            return;
        }
        if (outId != a.id || outRoad == null || now() - outAt > OUT_MS) return;
        // 1.6.9 (approval 40): after a plain fork only a turn that can be an underpass or overpass fork
        if (outPlain && !GuideFork.grade(a.ntype)) return;
        if (now() - preAsked >= AHEAD_GAP_MS) {
            preAsked = now();
            String s;
            // the road the next turn is left by, when this walk finds that turn
            GuideFork.Road o = null;
            int od = 0;
            if (GuideFork.asks(a.ntype, 0)) {
                float[] f = GuideFork.from(outRoad, outDir, a.ntype, a.nhas ? a.nexit : GuideFork.NO_EXIT, a.nm, now(), reader());
                String why = GuideFork.why;
                o = GuideFork.out;
                od = GuideFork.outDir;
                both(a, o != null ? o : GuideFork.plainOut != null ? GuideFork.plainOut : GuideFork.nearOut);
                // 1.6.9 (approval 40): from a plain fork's way only an underpass or overpass picture
                if (outPlain && f != null && (f[0] < 43 || f[0] > 46)) {
                    f = null;
                    why += " / not an underpass or overpass after a plain fork";
                }
                long[] into = f != null && GuideFork.intoHow == 2 ? kindOk(GuideFork.intoParcel, GuideFork.intoLink) : null;
                // 1.7.0 (approval 45): the walk ahead as far as the next turn may be (FAR_CODE_MAX beyond 1200 m)
                f = AHEAD.apply(String.valueOf(a.nid), GuideFork.node, f, now(), a.meters + a.nm, (a.nm > 1200 ? GuideFork.FAR_CODE_MAX : 1300) + NEXT_NEAR, lo, la, false, a.nm <= 1200);
                if (f != null) {
                    preNear = (int) f[0];
                    preDir = Math.round(f[2] / 7.5f);
                    preAt = now();
                    // this walk's own fork, not one that is still held
                    if ("matched-stable".equals(AHEAD.state) && into != null) {
                        preRoad = (int) into[1];
                        preLink = (int) into[6];
                    }
                }
                if (f == null || !"matched-stable".equals(AHEAD.state)) o = null;
                s = (f == null ? "none" : (int) f[0] + " dir " + f[2]) + " (" + why + " / " + AHEAD.state + ")";
            } else if (enters(a.ntype)) {
                int far = GuideFork.enterFrom(outRoad, outDir, side(a.ntype), a.nm, now(), reader());
                // 1.7.3 (approval 82): no way onto a motorway there, none seen in the lookup before: its junction's shape (below)
                wantShape = far == 0 && preSeen == 0 && preFar == 0;
                o = GuideFork.out;
                od = GuideFork.outDir;
                long[] into = far != 0 && GuideFork.intoHow == 2 ? kindOk(GuideFork.intoParcel, GuideFork.intoLink) : null;
                String node = far == 0 ? "" : GuideFork.node + ":" + far;
                if (far != 0 && node.equals(preNode)) preSeen++;
                else {
                    preNode = node;
                    preSeen = far == 0 ? 0 : 1;
                }
                if (preSeen >= 2) {
                    preFar = far;
                    preAt = now();
                    if (into != null) {
                        preRoad = (int) into[1];
                        preLink = (int) into[6];
                    }
                } else
                    o = null;
                s = (far == 0 ? "none" : "enter " + far) + " (" + GuideFork.why + ")";
            } else
                return;
            if (o != null) {
                out2Of = a.nid;
                out2Road = o;
                out2Dir = od;
                out2At = now();
            }
            s = "next " + a.nid + " type " + a.ntype + " -> " + s;
            String k = s.replaceAll(" (at|reads) \\d+| / [a-z-]+\\)$", "");
            if (!k.equals(preLogged)) {
                preLogged = k;
                Log.i("EPP-MAP", s + " turn " + a.id + " m " + (int) a.meters + " + " + (int) a.nm);
            }
        }
        third(a, lo, la);
        // 1.0.99 (approval 299): not from the way a provisional junction would be left by
        if (wantShape && !DISPLAY.provisional()) {
            try {
                shape(a, lo, la);
            } catch (RuntimeException e) {
                // the reading ahead is an extra: it must not cost the answer about the turn ahead. No more of it for this turn
                shTries = SHAPE_TRIES;
                Log.w("EPP-MAP", "next " + a.nid + " shape error " + e.getClass().getSimpleName() + ", given up turn " + a.id + KorErr.at(e));
            }
        }
    }

    /**
     * 1.7.3 (approval 82): the junction of a plain left or right turn that follows the turn ahead within
     * AHEAD_TURN_M, read ahead as look() reads the turn ahead's (StockMapLookahead, StockMapJunction), from the beginning of the way the
     * turn ahead takes (outRoad). Only a plain junction with one way to the turn's side (13 with side streets); a compound junction, an
     * exit, an underpass or overpass: none, the turn's own lookup finds those. The same junction with the same shape in two lookups in
     * a row is the answer (sh..., sent with every answer about this turn from then on, epp/KorTbt.next) and the reading stops; after
     * SHAPE_TRIES lookups without that it stops too (the phone's plain shape as until 1.7.2.2). After the other walks of the lookup. Each
     * result is logged once with the time the reading took.
     */
    static final int AHEAD_TURN_M = 600, SHAPE_TRIES = 8;
    private static int shId, shRoads, shDir, shSeen, shTries;
    private static boolean shDone;
    private static String shKey = "", shLogged = "";

    private static void shape(Ask a, double lo, double la) {
        if (a.nid != shId) {
            shId = a.nid;
            shRoads = shDir = shSeen = shTries = 0;
            shDone = false;
            shKey = shLogged = "";
        }
        if (shDone || shTries >= SHAPE_TRIES || a.nm > AHEAD_TURN_M || a.nm <= 0) return;
        shTries++;
        long t = now();
        final HashMap<String, long[]> seen = new HashMap<String, long[]>();
        StockMapLookahead.Reader reader = new StockMapLookahead.Reader() {
            @Override
            public long[] read(long p, long l, int d) {
                String k = p + ":" + l + ":" + d;
                if (seen.containsKey(k)) return seen.get(k);
                long[] v = CACHE.get(p, l, d, now());
                if (v == null) {
                    v = geometry(new long[] {0, p, l, d, 0, 0, 0});
                    CACHE.put(p, l, d, now(), v);
                }
                seen.put(k, v);
                return v;
            }
        };
        StockMapLookahead.side = a.ntype == 1 || a.ntype == 20 || a.ntype == 47 ? -1 : a.ntype == 2 || a.ntype == 21 || a.ntype == 48 ? 1 : 0;
        long[] g = StockMapLookahead.findFrom(reader.read(outRoad.parcel, outRoad.link, outDir), outDir, a.nm, a.nid, 0, reader);
        String why = StockMapLookahead.lastReason + StockMapLookahead.unread + StockMapLookahead.bend;
        // 1.0.99 (approval 299): a junction of a walk that could not read on is not one of the two that make the answer
        boolean cut = StockMapLookahead.unread.length() > 0, branch = "matched-branch".equals(StockMapLookahead.lastReason);
        if (g == null) missed(1, "next " + a.nid + " type " + a.ntype, a.nm);
        float[] f = null;
        String node = null;
        if (g != null && g[0] == 6) why += " / compound";
        else if (g != null) {
            StockRoadGeometry ok = StockRoadGeometry.decode(g);
            if (ok != null && ok.status == 0 && ok.valid > 0) {
                StringBuilder s = new StringBuilder().append(t);
                for (long n : g) s.append(',').append(n);
                // the car's place only bounds how far the junction may be; the walk's own distance is what must fit the phone's
                f = StockMapJunction.drawTarget(s.toString(), now(), lo, la, 0, "", a.ntype, 0, a.nhas, a.nexit, a.nm, (int) (a.meters + a.nm) + 100, a.nid);
                why += " / " + StockMapJunction.diagnostic();
                if (f == null) note(a.nid, "refused next " + a.nid + " type " + a.ntype, StockMapJunction.refused());
                else {
                    note(a.nid, "streets next " + a.nid + " type " + a.ntype + " ", StockMapJunction.streets());
                    note(a.nid, "bend next " + a.nid + " type " + a.ntype + " ", StockMapJunction.bend());
                }
                node = StockMapJunction.node();
                if (f != null && ((int) f[0] != 13 || (int) f[1] <= 0 || node == null)) {
                    why += " / not a plain junction " + (int) f[0];
                    f = null;
                }
            }
        }
        int roads = f == null ? 0 : (int) f[1], dir = f == null ? 0 : Math.round(f[2] / 7.5f);
        String k = f == null ? "" : node + ":" + roads + ":" + dir;
        if (f != null && k.equals(shKey) && !cut) shSeen++;
        else {
            shKey = k;
            shSeen = f == null || cut ? 0 : 1;
        }
        // 1.1.2 (approval 353): read once is enough (54 of 54 shapes in the records were the same the second time)
        // 1.2.0 (approval 361): but where it was picked at a parting of the way
        if (shSeen >= (branch ? 2 : 1)) {
            shDone = true;
            shRoads = roads;
            shDir = dir;
        }
        String s = "next " + a.nid + " type " + a.ntype + " -> " + (f == null ? "no shape" : "shape 13 streets " + roads + " dir " + dir) + " (" + why + ")"
                + (shDone ? " taken" : shTries >= SHAPE_TRIES ? " given up" : "");
        if (!s.equals(shLogged)) {
            shLogged = s;
            Log.i("EPP-MAP", s + " took " + (now() - t) + " ms turn " + a.id + " m " + (int) a.meters + " + " + (int) a.nm);
        }
    }

    /**
     * 1.3.3 beta (approval 402): the roundabout that follows the turn ahead within AHEAD_TURN_M: its ways out read as rounds() reads those of the turn ahead, from the way
     * the turn ahead takes (outRoad; at a roundabout its own way out, rpOut). Found once it is sent with every answer about this turn (epp/KorTbt.next),
     * and stands for the roundabout as it comes up until its own look has read the ring (rpAhead).
     */
    private static final int RA_TRIES = 6;
    private static int raId, raOf, raTries, raRounds, raReads, raExit;
    private static float[] raShape;
    private static long raAt = -100000L;
    private static String raLogged = "";

    private static void ringAhead(Ask a) {
        if (a.nid != raId) {
            raId = a.nid;
            raTries = raRounds = raReads = 0;
            raShape = null;
            raLogged = "";
        }
        raOf = a.id;
        raExit = a.nexit;
        raAt = now();
        if (raShape != null || raTries >= RA_TRIES || a.wait || guard.ringsOff() || a.nm > AHEAD_TURN_M || a.nm <= 0 || now() - lookAt > THIRD_MS) return;
        long p, l;
        int d;
        if (a.junction == 1) {
            if (rpId != a.id || rpOut == null) return;
            p = rpOut.parcel;
            l = rpOut.link;
            d = rpOut.dir;
        } else {
            if (outId != a.id || outRoad == null || now() - outAt > OUT_MS || outPlain || DISPLAY.provisional()) return;
            p = outRoad.parcel;
            l = outRoad.link;
            d = outDir;
        }
        long t = now();
        // what is read here does not count for the roundabout ahead's own look
        int kept = ringReads;
        String s;
        try {
            RingReader r = new RingReader();
            RingExit x = new RingExit(r);
            double len = r.length(p, l, d);
            if (len > 0 && x.find(p, l, d, len, a.nm)) raShape = ringShape(x, a.nexit, a.nm);
            raTries++;
            raRounds = 0;
            s = raShape == null ? "none (" + (len <= 0 ? "way out not read" : x.why) + ")" : (int) raShape[1] + " dir " + raShape[2];
        } catch (Later e) {
            raReads += ringReads - kept;
            if (++raRounds < RING_ROUNDS && raReads < RING_MOST) return;
            raTries = RA_TRIES;
            s = "none (too much to read)";
        } catch (RuntimeException e) {
            raTries = RA_TRIES;
            s = "error " + e.getClass().getSimpleName() + KorErr.at(e);
        } finally {
            ringReads = kept;
        }
        if (!s.equals(raLogged)) {
            raLogged = s;
            Log.i("EPP-MAP", "ring ahead " + a.nid + " type " + a.ntype + " -> " + s + " took " + (now() - t) + " ms turn " + a.id + " m " + (int) a.meters + " + " + (int) a.nm);
        }
    }

    /** the turn after the next one, from the road the next one is left by (out2...), as ahead() does the next */
    private static void third(Ask a, double lo, double la) {
        if (a.tid == 0) return;
        if (a.tid != tooId) {
            tooId = a.tid;
            tooNear = tooDir = tooFar = tooSeen = 0;
            tooNode = "";
            THIRD.clear();
        }
        if (now() - tooAt > AHEAD_MS) tooNear = tooDir = tooFar = 0;
        if (out2Of != a.nid || out2Road == null || now() - out2At > OUT_MS || now() - tooAsked < AHEAD_GAP_MS || now() - lookAt > THIRD_MS) return;
        tooAsked = now();
        String s;
        if (GuideFork.asks(a.ttype, 0)) {
            float[] f = GuideFork.from(out2Road, out2Dir, a.ttype, a.thas ? a.texit : GuideFork.NO_EXIT, a.tm, now(), reader());
            String why = GuideFork.why;
            f = THIRD.apply(String.valueOf(a.tid), GuideFork.node, f, now(), a.meters + a.nm + a.tm, 1300, lo, la);
            if (f != null) {
                tooNear = (int) f[0];
                tooDir = Math.round(f[2] / 7.5f);
                tooAt = now();
            }
            s = (f == null ? "none" : (int) f[0] + " dir " + f[2]) + " (" + why + " / " + THIRD.state + ")";
        } else if (enters(a.ttype)) {
            int far = GuideFork.enterFrom(out2Road, out2Dir, side(a.ttype), a.tm, now(), reader());
            String node = far == 0 ? "" : GuideFork.node + ":" + far;
            if (far != 0 && node.equals(tooNode)) tooSeen++;
            else {
                tooNode = node;
                tooSeen = far == 0 ? 0 : 1;
            }
            if (tooSeen >= 2) {
                tooFar = far;
                tooAt = now();
            }
            s = (far == 0 ? "none" : "enter " + far) + " (" + GuideFork.why + ")";
        } else
            return;
        s = "third " + a.tid + " type " + a.ttype + " -> " + s;
        String k = s.replaceAll(" (at|reads) \\d+| / [a-z-]+\\)$", "");
        if (!k.equals(tooLogged)) {
            tooLogged = k;
            Log.i("EPP-MAP", s + " turn " + a.id + " m " + (int) a.meters + " + " + (int) a.nm + " + " + (int) a.tm);
        }
    }

    // what kind of road the car is on, and the road into the turn: the stock's distance to the near picture depends on the latter
    // (KorTbt.city). Its own guard too
    private static long kindParcel = -1, kindRoad = -1;
    private static String kindLast = "";
    /** the stock's road type and link type of the road the car is on, -1 unknown; roadType, roadLink: what this lookup found */
    private static int kindType = -1, kindLink = -1, roadType = -1, roadLink = -1;
    /** a question about the road alone */
    static final int ROAD_ONLY = 63;

    private static void kind(long[] road, Ask a) {
        kind(road, " turn " + a.id + " m " + (int) a.meters);
    }

    /**
     * 1.7.2 (approval 67), for the record only: the line also tells whether the car's road is an overpass or an
     * underpass (over, under: what MapLib.query reads with the road anyway), to compare the picture shown with the road taken after a drive
     */
    private static void kind(long[] road, String tail) {
        if (guard.kindsOff()) {
            kindType = kindLink = -1;
            return;
        }
        if (road[1] == kindParcel && road[2] == kindRoad) return;
        kindParcel = road[1];
        kindRoad = road[2];
        kindType = kindLink = -1;
        long[] r = kindOf(road[1], road[2]);
        // 1.1.0 (approval 318): not read: once more with the next lookup (until 1.0.99 not before the car was on another road)
        if (r == null || r[0] != 0) kindParcel = -1;
        if (r == null) return;
        if (r[0] == 0) {
            kindType = (int) r[1];
            kindLink = (int) r[6];
        }
        String s = r[0] != 0 ? "none " + r[0]
                : "type " + r[1] + " link " + r[6] + " class " + r[2] + " rank " + r[3] + " speed " + r[4] + " lanes " + r[5]
                + " over " + road[4] + " under " + road[5];
        if (s.equals(kindLast)) return;
        kindLast = s;
        Log.i("EPP-MAP", "road " + s + tail);
    }

    /**
     * 1.7.2 (approval 67), for the record only: after a turn the map answered as an underpass or overpass (near pictures 43 to 46) the
     * car's road is read on for PASS_MS, about every SAMPLE_MS, also when no question comes (the next turn far away): the "road" lines
     * then tell the road taken. The turn counts as passed when another turn is asked about or no question about it came for
     * PASS_GONE_MS (the same turn under a new number starts it too: a few reads more). Nothing is answered: the pictures stay as they are.
     * 1.8.3 (approval 126): after every turn straight on or keep left / right (GuideFork.grade) as well, whatever the map
     * answered: until 1.8.2 a fork the map had no answer for left no word of the road taken. Such a turn counts once it was asked about at
     * PASS_NEAR_M or less, so that a route given up kilometres before it is not taken for one that was driven. The first road read after a
     * turn is written down also when it is like the one before: no line would not tell "the same road" from "not read".
     */
    private static final long PASS_MS = 20000L, PASS_GONE_MS = 3000L;
    private static final int PASS_NEAR_M = 300;
    private static int gradeId, passId;
    private static boolean passNew;
    private static long gradeSeen, passUntil = Long.MIN_VALUE / 2;

    private static void passage(Ask a, boolean fresh) throws Exception {
        long t = now();
        if (gradeId != 0 && fresh && a.id == gradeId) gradeSeen = t;
        if (gradeId != 0 && (fresh && a.id != gradeId || t - gradeSeen > PASS_GONE_MS)) {
            passId = gradeId;
            passUntil = t + PASS_MS;
            gradeId = 0;
            passNew = true;
            Log.i("EPP-MAP", "passed turn " + passId + ": the car's road read on" + at());
        }
        // not a question by the last metres of the turn before ("wait"): its metres are not this turn's
        if (fresh && gradeId == 0 && !a.wait && GuideFork.grade(a.type) && a.meters <= PASS_NEAR_M) {
            gradeId = a.id;
            gradeSeen = t;
        }
        if (fresh || t >= passUntil || guard.kindsOff()) return;
        long[] ranges = LoadedEngineRanges.read(enginePath);
        if (ranges.length == 0) return;
        long[] road = query(ranges);
        if (road == null || road.length < 7 || road[0] != 0) return;
        if (passNew) {
            passNew = false;
            kindParcel = -1;
            kindLast = "";
        }
        kind(road, " after turn " + passId);
    }

    /** MapLib.kind under its guard: {status, road type, class, rank, speed category, lanes, link type}, or null */
    private static long[] kindOf(long parcel, long link) {
        if (guard.kindsOff()) return null;
        long[] r;
        guard.kind(true);
        try {
            r = MapLib.kind(parcel, link);
        } finally {
            guard.kind(false);
        }
        return r == null || r.length != 7 ? null : r;
    }

    /** as kindOf, only a road that was read; those are kept: a road's kind does not change */
    private static final HashMap<String, long[]> KINDS = new HashMap<String, long[]>();

    private static long[] kindOk(long parcel, long link) {
        String k = parcel + ":" + link;
        long[] r = KINDS.get(k);
        if (r != null) return r;
        r = kindOf(parcel, link);
        if (r == null || r[0] != 0) return null;
        if (KINDS.size() >= 256) KINDS.clear();
        KINDS.put(k, r);
        return r;
    }

    /**
     * 1.5.9.11: the kind of the road INTO the turn ahead. The stock takes the distance of the near picture from the road its guidance
     * point lies at the end of (CRGILSList::MakeRGTarget: road type 1 and link type 0 to 2, an urban expressway's main carriageway,
     * 500 m; K7 stock drives). By the walk this lookup has done (GuideFork.into...); for a turn that needs no other
     * walk, one along the straightest way, at most every AHEAD_GAP_MS (the roads read are kept, GuideFork.CACHE). The road of a fork
     * that was found (2) stands against a later guess by the distance alone (1). tgt...: what goes with the answers for this turn.
     */
    private static final int INTO_M = 300, INTO_FAR = 700;
    private static int tgtId, tgtRoad = -1, tgtLink = -1, tgtHow;
    private static String tgtKey = "", tgtLogged = "";
    private static long tgtAsked = -100000L;
    private static boolean walked;

    private static void into(Ask a, long[] road, double lo, double la) {
        if (a.id != tgtId) {
            tgtId = a.id;
            tgtRoad = tgtLink = -1;
            tgtHow = 0;
            tgtKey = "";
            tgtAsked = -100000L;
        }
        if (guard.kindsOff()) return;
        if (!walked) {
            // known and near: no more walks (the picture is up by any of the distances from INTO_M on); none from farther than INTO_FAR
            // (a toll gate is asked about from 1200 m: so far ahead the car's own road must do)
            if (tgtRoad >= 0 && a.meters <= INTO_M || a.meters > INTO_FAR || now() - tgtAsked < AHEAD_GAP_MS) return;
            tgtAsked = now();
            walked = true;
            long[] place = placeRead();
            boolean own = place != null && place.length == 6 && place[0] == 0 && (place[3] == 0 || place[3] == 1);
            if (!GuideFork.into(own ? place[1] : road[1], own ? place[2] : road[2], (int) (own ? place[3] : road[3]),
                    own ? place[4] : -1, own ? place[5] : -1, lo, la, a.meters, now(), reader())) return;
        }
        laneLater(a);
        int how = GuideFork.intoHow;
        if (how == 0 || how < tgtHow) return;
        String k = GuideFork.intoParcel + ":" + GuideFork.intoLink;
        if (k.equals(tgtKey)) {
            tgtHow = how;
            return;
        }
        long[] r = kindOk(GuideFork.intoParcel, GuideFork.intoLink);
        if (r == null) return;
        tgtKey = k;
        tgtHow = how;
        tgtRoad = (int) r[1];
        tgtLink = (int) r[6];
        String s = "type " + r[1] + " link " + r[6] + " class " + r[2] + " rank " + r[3] + " lanes " + r[5] + (how == 2 ? " at the fork" : " by the distance");
        if (s.equals(tgtLogged)) return;
        tgtLogged = s;
        Log.i("EPP-MAP", "road into the turn " + s + " turn " + a.id + " m " + (int) a.meters);
    }

    /**
     * 1.6.3 test, read and logged only (nothing shown changes): the lanes at the junctions just before the turn, as the stock's own loader
     * gives them. CRGILSList::CheckVariableGuideDistForLane: a junction without a turn of the route within GuideDist(5) before the turn
     * whose lane list has more than one lane makes the stock start the near picture after it (100 m, or that distance less 30 m). Whether
     * this map read can see those lanes is what the test is for. Once for each turn, for at most LANE_NODES junctions within LANE_M of
     * it, along the way the last walk took; numbers only: metres from the junction to the turn, roads meeting there, lanes (-1 none),
     * the guide records there (all, of type 1/2/3/4), the stock's code for going straight on there (code/clock/raw, - none), the status.
     * 1.7.7 (approval 100): the metres from a junction to the turn are the map's own, both ends along the walk (the end of the road into
     * the point less the junction's), no longer the phone's distance less the map's; "map M": the map's distance from the car to that end.
     */
    private static final int LANE_M = 350, LANE_NODES = 6;
    private static int lanesId, laneId;
    private static float laneM;
    private static long[][] laneWay;

    /** in a lookup: the way just walked, kept for lanes(), which reads only after the lookup's answer has gone out */
    private static void laneLater(Ask a) {
        // 0.3.0 (approval 196): for the record only: nothing with the drive recorder off
        if (!places() || a.id == lanesId || guard.lanesOff()) return;
        long[][] c = GuideFork.intoChain();
        if (c == null || c.length < 2) return;
        lanesId = laneId = a.id;
        laneM = a.meters;
        laneWay = c;
    }

    private static void lanes() {
        long[][] c = laneWay;
        laneWay = null;
        if (c == null || guard.lanesOff()) return;
        StringBuilder s = new StringBuilder();
        int n = 0;
        // c[i]: a road of the way, its end i roads before the road into the point (c[0]); the junction at the end of c[i] (i >= 1) leads on to c[i - 1]
        for (int i = 1; i < c.length && n < LANE_NODES; i++) {
            long d = c[0][3] - c[i][3];
            if (d <= 0) continue;
            if (d > LANE_M) break;
            int roads = GuideFork.roadsAt(c[i][0], c[i][1], (int) c[i][2], reader(), now());
            int[] code = GuideFork.codeTo(c[i][0], c[i][1], (int) c[i][2], c[i - 1][1], reader(), now());
            long[] r;
            guard.lane(true);
            try {
                r = MapLib.lanes(c[i][0], c[i][1], (int) c[i][2], c[i - 1][0], c[i - 1][1]);
            } finally {
                guard.lane(false);
            }
            s.append(' ').append(d).append(':').append(roads).append(':');
            if (r != null && r.length == 7)
                s.append(r[1]).append(':').append(r[2]).append('/').append(r[3]).append('/').append(r[4]).append('/').append(r[5]).append('/').append(r[6]);
            else
                s.append("-:-");
            s.append(':').append(code == null ? "-" : code[0] + "/" + code[1] + "/" + Integer.toHexString(code[2]));
            s.append(':').append(r != null && r.length == 7 ? r[0] : -99);
            n++;
        }
        Log.i("EPP-MAP", "lanes before turn " + laneId + " m " + Math.round(laneM) + " map " + c[0][3] + " roads " + c.length + (n == 0 ? " none" : s.toString()));
    }

    /**
     * 0.3.0 (approval 219), for the record only and only while the drive recorder is on: the names the car's map has for the roads of a turn, beside
     * the phone's. "names turn N type T no way lang L road name PHONE | ANGLE NAME | ..." where none of the junction's ways could be picked,
     * "names turn N type T taken same|other|none lang L road name PHONE | NAME" for the way an answer took (same: but for blanks). Once for
     * each turn, read after the lookup's answer has gone out; nothing on the screen goes by it. lang: the engine's number of the language
     * read. "road name" stands before the names so that the system log masks them (KorMask)
     */
    private static Ask nameAsk;
    /** {parcel, link, angle} of each way, or {parcel, link} of the one taken */
    private static long[][] nameWays;
    private static int nameOpenId, nameTakenId, nameLang;

    private static void nameLater(Ask a, long[][] ways) {
        if (ways == null || a.id == nameOpenId || !places() || guard.namesOff()) return;
        nameAsk = a;
        nameWays = ways;
    }

    private static void nameLater(Ask a, long parcel, long link) {
        if (a.id == nameTakenId || a.road.length() == 0 || !places() || guard.namesOff()) return;
        nameAsk = a;
        nameWays = new long[][] {{parcel, link}};
    }

    private static void names() {
        Ask a = nameAsk;
        long[][] ways = nameWays;
        nameAsk = null;
        nameWays = null;
        if (a == null) return;
        boolean taken = ways[0].length == 2;
        if (taken) nameTakenId = a.id;
        else nameOpenId = a.id;
        nameLang = -1;
        StringBuilder s = new StringBuilder();
        String n = "";
        for (long[] w : ways) {
            n = name(w[0], w[1]);
            s.append(" | ").append(taken ? "" : w[2] + " ").append(n);
        }
        Log.i("EPP-MAP", "names turn " + a.id + " type " + a.type + (!taken ? " no way" : n.length() == 0 || n.startsWith("?") ? " taken none"
                : n.replace(" ", "").equals(a.road.replace(" ", "")) ? " taken same" : " taken other") + " lang " + nameLang + " road name " + a.road + s);
    }

    /**
     * 1.1.1 (approval 328), for the record only, nothing shown changes: the ways out of the roundabout ahead by the car's map, and the one the phone's
     * next turns fit (RingExit), as if the phone gave no angle; the angle it did give (Naver Map) stands beside it. "ring turn N type T m M phone A next
     * T+M T+M -> X sure P right|wrong|open ring R at E exits angle/round/share ... reads N in MS ms", or "none (why)". Twice for a turn: as it comes
     * within reach and once more within RING_NEAR_M. A part of the roads with each lookup (RING_READS, RING_MS), so that the lookups go on; what
     * was read is kept for the turn. Its own guard: the app's end in one of these reads costs this record alone.
     */
    static final int RING_NEAR_M = 150, RING_READS = 40, RING_MS = 120, RING_MOST = 400, RING_ROUNDS = 12;
    /** the last lookup found the engine in place and the car on a road */
    private static boolean onRoad;
    private static int ringId, ringRuns, ringRounds, ringReads, ringMs;
    private static final HashMap<String, long[]> RING_OUTS = new HashMap<String, long[]>();
    private static final HashMap<String, Double> RING_LENGTHS = new HashMap<String, Double>();

    /** this lookup's part is read: go on with the next one */
    private static final class Later extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    private static final class RingReader implements RingExit.Reader {
        private final long from = now();
        private int reads;

        private void one() {
            if (reads >= RING_READS || now() - from >= RING_MS) throw new Later();
            reads++;
            ringReads++;
        }

        @Override
        public long[] outs(long p, long l, int d) {
            String k = p + ":" + l + ":" + d;
            if (RING_OUTS.containsKey(k)) return RING_OUTS.get(k);
            one();
            long[] r;
            guard.ring(true);
            try {
                r = MapLib.outs(p, l, d);
            } finally {
                guard.ring(false);
            }
            RING_OUTS.put(k, r);
            return r;
        }

        @Override
        public double length(long p, long l, int d) {
            String k = p + ":" + l;
            Double v = RING_LENGTHS.get(k);
            if (v == null) {
                one();
                long[] g;
                guard.ring(true);
                try {
                    g = MapLib.queryGeometry(new long[] {0, p, l, d, 0, 0, 0});
                } finally {
                    guard.ring(false);
                }
                // the first row is the road itself: parcel, link, status, length
                v = g != null && g.length >= 9 && g[1] == 0 && g[5] == p && g[6] == l && g[7] == 0 ? (double) g[8] : -1.0;
                RING_LENGTHS.put(k, v);
            }
            return v;
        }
    }

    /** 1.2.2 (approval 358): the roundabout's picture by the map for the turn rpId, or null; the tries without one, the lookups of the try now, the time of the last try */
    private static int rpId, rpTries, rpRounds;
    private static long rpAt;
    private static float[] rpShape;
    /** 1.3.3 beta (approval 402): the shape read before this roundabout came up (ringAhead), and the way out it is left by, null not known */
    private static float[] rpAhead;
    private static RingExit.Way rpOut, ringOwn;
    private static final int RP_TRIES = 6, RP_APART = 20;
    private static final long RP_MS = 3000L;

    private static float[] rounds(Ask a) {
        if (a.id != rpId) {
            rpId = a.id;
            rpTries = rpRounds = 0;
            rpShape = null;
            rpOut = null;
            rpAhead = raShape != null && raOf != a.id && raExit == a.exit && now() - raAt <= OUT_MS ? raShape : null;
        }
        float[] r = rings(a);
        return r != null ? r : rpAhead;
    }

    private static float[] rings(Ask a) {
        if (rpShape != null || a.wait || !onRoad || guard.ringsOff() || rpTries >= RP_TRIES || rpTries > 0 && rpRounds == 0 && now() - rpAt < RP_MS) return rpShape;
        // what is read here the record's own look (ring) finds read already
        if (a.id != ringId) {
            ringId = a.id;
            ringRuns = 0;
            ringFresh();
        }
        long at = now();
        try {
            long[] p = placeRead();
            if (p == null || p.length != 6 || p[0] != 0 || p[3] != 0 && p[3] != 1 || p[4] < 0 || p[4] > p[5]) return null;
            RingExit x = new RingExit(new RingReader());
            double m = Math.max(1, a.meters - Math.max(0, kmh()) * (at - a.at) / 3600.0);
            if (x.find(p[1], p[2], (int) p[3], p[5] - p[4], m)) {
                rpShape = ringShape(x, a.exit, a.meters);
                if (rpShape != null) rpOut = ringOwn;
            }
            note(a.id, "ring shape turn " + a.id + " ", rpShape == null ? "none" + (x.why.length() > 0 ? " (" + x.why + ")" : "") : (int) rpShape[1] + " dir " + rpShape[2]);
        } catch (Later e) {
            if (++rpRounds < RING_ROUNDS && ringReads < RING_MOST) return null;
        }
        rpRounds = 0;
        rpTries++;
        rpAt = now();
        return rpShape;
    }

    /** the phone's angle and the ring's other ways out; null: none of them lies near that angle */
    static float[] ringShape(RingExit x, int ask, double meters) {
        boolean u = Math.abs(RingExit.turn(ask)) > 168;
        RingExit.Exit own = null;
        double least = 36;
        for (RingExit.Exit e : x.exits) {
            double t = e.back && u ? 0 : Math.abs(RingExit.turn(e.angle - ask));
            if (t < least) {
                least = t;
                own = e;
            }
        }
        ringOwn = own == null ? null : own.way;
        if (own == null && !u) return null;
        int mine = ringBit(ask), roads = mine;
        for (RingExit.Exit e : x.exits)
            if (!e.back && e != own && (own == null || own.back || Math.abs(RingExit.turn(e.angle - own.angle)) > RP_APART)) roads |= ringBit((int) Math.round(e.angle));
        return new float[] {32, roads, PhoneJunction.displayAngle(mine), (float) meters, 0, 0, 0, 0, 0};
    }

    /** the stock takes a roundabout's angles in steps of 45 degrees, its own way and the others (the record: streets 0, 2, 4, 6, 9, 11, 13 only), 180 at 202.5 */
    private static int ringBit(int angle) {
        int c = (((angle % 360) + 360) % 360 + 22) / 45 % 8 * 45;
        return c == 180 ? 1 << 8 : PhoneJunction.roadBit(c);
    }

    private static void ring(Ask a) {
        if (a.ring == 0 || a.wait || !onRoad || !places() || guard.ringsOff()) return;
        if (a.id != ringId) {
            ringId = a.id;
            ringRuns = 0;
            ringFresh();
        }
        if (ringRuns >= 2 || ringRuns == 1 && a.meters > RING_NEAR_M) return;
        long t = now();
        String s;
        try {
            s = ring(a, new RingReader());
        } catch (Later e) {
            ringMs += (int) (now() - t);
            if (++ringRounds < RING_ROUNDS && ringReads < RING_MOST) return;
            s = "none (too much to read)";
        }
        if (s == null) return;
        ringMs += (int) (now() - t);
        ringRuns++;
        Log.i("EPP-MAP", "ring turn " + a.id + " type " + a.ring + " m " + Math.round(a.meters) + " phone " + (a.ring == 6 ? "-" : String.valueOf(a.exit))
                + " next " + a.rtype1 + "+" + Math.round(a.rm1) + " " + a.rtype2 + "+" + Math.round(a.rm2) + " -> " + s + " reads " + ringReads + " in " + ringMs
                + " ms, " + (ringRounds + 1) + " lookups");
        ringFresh();
    }

    private static void ringFresh() {
        ringRounds = ringReads = ringMs = 0;
        RING_OUTS.clear();
        RING_LENGTHS.clear();
    }

    /** null: the car is on no road now, the next lookup tries again */
    private static String ring(Ask a, RingReader in) {
        long at = now();
        long[] p = placeRead();
        if (p == null || p.length != 6 || p[0] != 0 || p[3] != 0 && p[3] != 1 || p[4] < 0 || p[4] > p[5]) return null;
        RingExit x = new RingExit(in);
        // the phone's metres as the car went on since they came
        double m = Math.max(1, a.meters - Math.max(0, kmh()) * (at - a.at) / 3600.0);
        if (!x.find(p[1], p[2], (int) p[3], p[5] - p[4], m)) return "none (" + x.why + ")";
        RingExit.Exit e = x.choose(new int[] {a.rtype1, a.rtype2}, new double[] {a.rm1, a.rm2});
        StringBuilder s = new StringBuilder();
        if (e == null) s.append("none (nothing fits)");
        else {
            s.append(Math.round(e.angle)).append(" sure ").append(Math.round(x.sure * 100));
            s.append(x.sure < RingExit.SURE ? " open" : a.ring == 6 ? " chosen" : Math.abs(RingExit.turn(e.angle - a.exit)) <= 45 ? " right" : " wrong");
        }
        s.append(" ring ").append(Math.round(x.round)).append(" at ").append(Math.round(x.entry)).append(" exits");
        for (RingExit.Exit o : x.exits)
            s.append(' ').append(Math.round(o.angle)).append('/').append(Math.round(o.arc)).append('/').append(Math.round(o.share * 100));
        return s.toString();
    }

    /** a road's name in the car's map, "" none, "?" with the status when it could not be read */
    private static String name(long parcel, long link) {
        long[] r;
        guard.name(true);
        try {
            r = MapLib.name(parcel, link);
        } finally {
            guard.name(false);
        }
        if (r == null || r.length < 2 || r[0] != 0) return r != null && r.length > 0 && r[0] == NO_NAME ? "" : "?" + (r == null || r.length == 0 ? "" : r[0]);
        nameLang = (int) r[1];
        char[] c = new char[r.length - 2];
        for (int i = 0; i < c.length; i++) c[i] = r[i + 2] < ' ' ? ' ' : (char) r[i + 2];
        return new String(c).trim();
    }

    private static final int NO_NAME = -50;

    private static float[] fork(Ask a, int type, long[] road, double lo, double la) {
        walked = true;
        long[] place = placeRead();
        boolean own = place != null && place.length == 6 && place[0] == 0 && (place[3] == 0 || place[3] == 1);
        float[] f = GuideFork.look(own ? place[1] : road[1], own ? place[2] : road[2], (int) (own ? place[3] : road[3]),
                own ? place[4] : -1, own ? place[5] : -1, lo, la, type,
                a.hasExit ? a.exit : GuideFork.NO_EXIT, a.meters, now(), new GuideFork.Reader() {
            @Override
            public long[] read(long p, long l, int d) {
                return roadRead(p, l, d);
            }
        });
        return f;
    }

    /**
     * 1.7.7 (approval 100), for the record only, nothing shown changes: the turn's point as the map has it. "point turn N node lat lon r R"
     * once for each node being confirmed or held (its key's coordinates; r: the reach its key carries, 0 none), and at most once a second,
     * or when the state changes, "point turn N map M m P state": M the map's own distance from the car along the roads to that node in
     * this lookup (- when this lookup did not find it: held, or remembered over a miss), P the phone's distance, the state of
     * MapJunctionDisplay, " kept" when the node was confirmed over a miss (approval 99), " other" when this lookup found another node
     * than the one held. From these: a wrong fork confirmed by approval 99, the rules for letting a point go, the distances beyond 1 km.
     */
    private static String pointNode = "", pointState = "";
    private static int pointId;
    private static long pointAt;
    /** 0.4.0 (approval 131): the last question whose junction is certain (matched-stable), and where that is */
    private static int sureId;
    private static double sureLat, sureLon;

    private static void point(Ask a, String found, double map) {
        String n = DISPLAY.node();
        if (n == null) return;
        String st = DISPLAY.state;
        long t = now();
        if (a.id != pointId || !n.equals(pointNode)) {
            pointId = a.id;
            pointNode = n;
            pointState = "";
            pointAt = 0;
            String[] k = n.split(":");
            if (places()) try {
                Log.i("EPP-MAP", "point turn " + a.id + " node " + deg(Long.parseLong(k[2]) / MMS8) + " " + deg(Long.parseLong(k[1]) / MMS8)
                        + " r " + (k.length == 4 ? k[3] : "0"));
            } catch (RuntimeException e) {
                // a key of another form: no place for the record
            }
        }
        // 1.0.99 (approval 299): a provisional junction is not certain: no picture is held by its place (approval 131)
        if (n.equals(found) && stable() && !DISPLAY.provisional()) try {
            String[] k = n.split(":");
            sureLat = Long.parseLong(k[2]) / MMS8;
            sureLon = Long.parseLong(k[1]) / MMS8;
            sureId = a.id;
        } catch (RuntimeException e) {
            sureId = 0; // a key of another form
        }
        if (DISPLAY.provisional()) st += " provisional"; // 1.0.99 (approval 299): the change to certain is a line of its own
        if (st.equals(pointState) && t - pointAt < 1000L && !DISPLAY.replaced) return;
        pointState = st;
        pointAt = t;
        boolean same = n.equals(found);
        Log.i("EPP-MAP", "point turn " + a.id + " map " + (same && map >= 0 ? String.valueOf(Math.round(map)) : "-") + " m " + Math.round(a.meters)
                + " " + st + (DISPLAY.over ? " kept" : "") + (found != null && !same ? " other" : "") + (DISPLAY.replaced ? " replaced" : ""));
    }

    /** the answer is this lookup's own fork, not an earlier one that is still held: only then do the roads just found belong to it */
    private static boolean stable() {
        return "matched-stable".equals(DISPLAY.state);
    }

    // the stock's enlarged picture of the fork: read once for each, its own guard, so that trouble here leaves the rest on
    private static String bigWay = "";
    private static int bigId, bigRoad, bigArrow, bigTries;
    private static boolean bigNone;

    private static void big(Ask a, long[][] ways) {
        if (guard.picturesOff()) return;
        long[] w = ways[0];
        String k = w[0] + ":" + w[1] + ":" + w[2] + ":" + w[3] + ":" + w[4];
        if (!k.equals(bigWay)) {
            bigWay = k;
            bigRoad = bigArrow = bigTries = 0;
            bigNone = false;
        }
        bigId = a.id;
        if (bigRoad != 0 || bigNone || bigTries >= 3) return;
        bigTries++;
        int none = 0;
        for (int i = 0; i < ways.length && bigRoad == 0; i++) {
            w = ways[i];
            long[] r;
            guard.picture(true);
            try {
                r = MapLib.picture(w[0], w[1], (int) w[2], w[3], w[4]);
            } finally {
                guard.picture(false);
            }
            // none in the stock's map: it shows none here either
            boolean no = r != null && r.length == 5 && (r[0] == -43 || r[0] == -41);
            if (no) none++;
            boolean ok = r != null && r.length == 5 && r[0] == 0 && r[1] == 11 && r[2] > 0 && r[2] < 20000 && r[3] > 0 && r[3] < 65535;
            if (ok) {
                bigRoad = (int) r[2];
                bigArrow = (int) r[3];
            }
            Log.i("EPP-MAP", "big " + (ok ? "" : "none ") + (r == null || r.length != 5 ? "?" : r[0] + " kind " + r[1] + " " + r[2] + " " + r[3] + " records " + r[4])
                    + (ways.length > 1 ? " fork " + i + " of " + ways.length + " before the mark" : "") + " turn " + a.id + " type " + a.type);
            // it has one that could not be read: the fork before would show another place
            if (!no) break;
        }
        bigNone = none == ways.length;
    }

    // ---- 1.2.0 (approval 357): a lookup of the V040's check, beside the package's map: what it finds is for the record only. What the
    // lookups keep for answer() is swapped with the screen's own before and after, so that nothing of it reaches a picture
    private static final int[] other = {0, 0, -1, -1, 0, 0, 0, 0, 0, -1, -1};

    private static void swap() {
        int[] was = {tgtId, tgtHow, tgtRoad, tgtLink, entId, preId, shId, tooId, bigId, roadType, roadLink};
        int sure = sureId;
        tgtId = other[0];
        tgtHow = other[1];
        tgtRoad = other[2];
        tgtLink = other[3];
        entId = other[4];
        preId = other[5];
        shId = other[6];
        tooId = other[7];
        bigId = other[8];
        roadType = other[9];
        roadLink = other[10];
        sureId = otherSure;
        otherSure = sure;
        System.arraycopy(was, 0, other, 0, was.length);
    }

    private static int otherSure;

    /** in such a lookup: what it finds is no arrow that was shown */
    private static boolean shadowed;

    static float[] shadow(Ask a) throws Exception {
        swap();
        shadowed = true;
        try {
            return look(a);
        } finally {
            shadowed = false;
            swap();
        }
    }

    /** {lat, lon} the navigation's last place, null when it is old */
    static double[] placed() {
        synchronized (LOCK) {
            return now() - posAt > POSITION_MS ? null : new double[] {lat, lon, heading};
        }
    }

    /** the last lookup knew the car's road */
    static boolean knewRoad() {
        return onRoad;
    }

    private static float[] done(Ask a, float[] f, String why) {
        String s = "turn " + a.id + " type " + a.type + " -> " + (f == null ? "none" : (int) f[0] + " streets " + (int) f[1] + " dir " + f[2])
                + " (" + why + ")" + (a.early ? " early" : ""); // 1.7.5 (approval 89): the questions asked early are marked
        // which step found the node changes all the time
        String k = s.replaceAll("matched-(hop-\\d+|nearest-node|stable)|confirmed-target-hold|rotary-entrance-physical-cycle", "ok").replaceAll(" (at|reads) \\d+| / [a-z-]+(?: / [a-z-]+)*\\)$", "");
        if (!k.equals(logged)) {
            logged = k;
            // 1.7.1 (approval 62): with the car's place
            Log.i("EPP-MAP", s + " m " + (int) a.meters + at());
        }
        return f;
    }

    private static void answer(Ask a, float[] f) {
        Intent i = new Intent(ANSWER);
        i.setPackage(a.to);
        i.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        i.putExtra("id", a.id);
        i.putExtra("type", f == null ? 0 : (int) f[0]);
        // 1.7.2 (approval 67): an underpass or overpass answered: the road taken after it is read on (passage())
        if (f != null && f[0] >= 43 && f[0] <= 46) {
            gradeId = a.id;
            gradeSeen = now();
        }
        i.putExtra("roads", f == null ? 0 : (int) f[1]);
        // in the cluster's 7.5-degree steps
        i.putExtra("dir", f == null ? 0 : Math.round(f[2] / 7.5f));
        boolean b = f != null && bigId == a.id && bigRoad != 0;
        i.putExtra("big", b ? bigRoad : f != null && bigId == a.id && bigNone ? -1 : 0);
        i.putExtra("arrow", b ? bigArrow : 0);
        i.putExtra("road", roadType);
        // 1.5.9.11: the car's link type, and road type and link type of the road into this turn (-1 not known)
        i.putExtra("link", roadLink);
        boolean g = tgtId == a.id && tgtRoad >= 0;
        i.putExtra("troad", g ? tgtRoad : -1);
        i.putExtra("tlink", g ? tgtLink : -1);
        // 1.5.9.8: the way onto a motorway at this turn, and the turn after it
        i.putExtra("far", entId == a.id ? entFar : 0);
        boolean n = a.nid != 0 && preId == a.nid && now() - preAt <= AHEAD_MS;
        // 1.7.3 (approval 82): the next turn's junction read ahead (shape()), unless a picture or a way in was found for it
        boolean sh = a.nid != 0 && shId == a.nid && shDone && !(n && (preNear != 0 || preFar != 0));
        i.putExtra("nid", a.nid);
        boolean ra = a.nid != 0 && a.njunction == 1 && raId == a.nid && raShape != null;
        i.putExtra("ntype", ra ? 32 : sh ? 13 : n ? preNear : 0);
        i.putExtra("ndir", ra ? Math.round(raShape[2] / 7.5f) : sh ? shDir : n ? preDir : 0);
        i.putExtra("nroads", ra ? (int) raShape[1] : sh ? shRoads : 0);
        i.putExtra("nfar", n ? preFar : 0);
        i.putExtra("nroad", n ? preRoad : -1);
        i.putExtra("nlink", n ? preLink : -1);
        i.putExtra("nboth", a.nid != 0 && bothId == a.nid ? both : 0);
        // 1.5.9.11: and the one after that
        boolean th = a.tid != 0 && tooId == a.tid && now() - tooAt <= AHEAD_MS;
        i.putExtra("tid", a.tid);
        i.putExtra("ttype", th ? tooNear : 0);
        i.putExtra("tdir", th ? tooDir : 0);
        i.putExtra("tfar", th ? tooFar : 0);
        // 1.5.9.9: the car's speed
        i.putExtra("kmh", kmh());
        // 0.4.0 (approval 131): the junction found for certain, for how long the turn's picture stays
        if (sureId == a.id) {
            i.putExtra("node", a.id);
            i.putExtra("nlat", sureLat);
            i.putExtra("nlon", sureLon);
        }
        ctx.sendBroadcast(i);
    }

    /*
     * 1.6.7 (approval 25): every read of the map engine runs under its guard flag, and the flag is cleared in finally, also when Java
     * throws there. Until 1.6.6 such an exception left the flag set, and the next start took it for the app having died in that read: the
     * reads were then off for good (all of them, or the enlarged pictures, the road kinds, the lane reads). A crash in the native code or
     * the power going off in the middle of a read still leaves it set, as before: that is what the guard is for.
     */
    private static long[] query(long[] ranges) {
        guard.in(true);
        try {
            return MapLib.query(ranges);
        } finally {
            guard.in(false);
        }
    }

    private static long[] geometry(long[] road) {
        guard.in(true);
        try {
            return MapLib.queryGeometry(road);
        } finally {
            guard.in(false);
        }
    }

    private static long[] roadRead(long parcel, long link, int dir) {
        guard.in(true);
        try {
            return MapLib.road(parcel, link, dir);
        } finally {
            guard.in(false);
        }
    }

    private static long[] placeRead() {
        guard.in(true);
        try {
            return MapLib.place();
        } finally {
            guard.in(false);
        }
    }

    static String sha256(File f) throws Exception {
        MessageDigest d = MessageDigest.getInstance("SHA-256");
        FileInputStream in = new FileInputStream(f);
        try {
            byte[] b = new byte[65536];
            for (int n; (n = in.read(b)) > 0;) d.update(b, 0, n);
        } finally {
            in.close();
        }
        return hex(d.digest());
    }

    private static String hex(byte[] d) {
        StringBuilder s = new StringBuilder();
        for (byte b : d) s.append(Character.forDigit(b >> 4 & 15, 16)).append(Character.forDigit(b & 15, 16));
        return s.toString();
    }

    /**
     * Remembers, in a small mapped file that outlives the app, whether it was inside a lookup. Found at the next start, in the
     * same boot: the app died there, so no more lookups. Died later than that: no more from the second time on.
     */
    static final class Guard {
        private static final int B_BUILD = 0, B_OFF = 4, B_ACTIVE = 8, B_IN = 12, B_DEATHS = 16, B_PID = 20, B_BOOT = 24, B_PIC_IN = 32, B_PIC_USED = 36,
                B_PIC_OFF = 40, B_PIC_DEATHS = 44, B_KIND_IN = 48, B_KIND_OFF = 52, B_LANE_IN = 56, B_LANE_OFF = 60, B_WHERE_IN = 64,
                B_WHERE_OFF = 68, B_STREET_IN = 72, B_STREET_OFF = 76, B_NAME_IN = 80, B_NAME_OFF = 84,
                B_RING_IN = 88, B_RING_OFF = 92, SIZE = 96;
        private final MappedByteBuffer m;
        private final long boot;
        private final int pid;

        Guard(MappedByteBuffer m, long boot, int pid) {
            this.m = m;
            this.boot = boot;
            this.pid = pid;
        }

        private static File file(Context c) {
            return new File(c.getFilesDir(), "epp_map.state");
        }

        static void forget(Context c) {
            try {
                file(c).delete();
            } catch (Throwable e) {
                // it stays off
            }
        }

        static Guard open(Context c) {
            try {
                BufferedReader r = new BufferedReader(new FileReader("/proc/sys/kernel/random/boot_id"));
                String id;
                try {
                    id = r.readLine();
                } finally {
                    r.close();
                }
                return open(file(c), id.hashCode() * 31L + 7L, Process.myPid());
            } catch (Throwable e) {
                return null;
            }
        }

        static Guard open(File f, long boot, int pid) throws Exception {
            RandomAccessFile a = new RandomAccessFile(f, "rw");
            try {
                if (a.length() != SIZE) a.setLength(SIZE);
                return new Guard(a.getChannel().map(FileChannel.MapMode.READ_WRITE, 0, SIZE), boot, pid);
            } finally {
                a.close();
            }
        }

        /** why lookups must stay off, or null */
        String begin() {
            if (m.getInt(B_BUILD) != BUILD) {
                for (int i = 0; i < SIZE; i++) m.put(i, (byte) 0);
                m.putInt(B_BUILD, BUILD);
            }
            // 0.4.1 (approval 256): off for the app's two ends outside a lookup only until the car is started again (until 0.4.0 for good)
            if (m.getLong(B_BOOT) != boot && m.getInt(B_OFF) == 2) {
                m.putInt(B_OFF, 0);
                m.putInt(B_DEATHS, 0);
            }
            // the enlarged picture is the newest part: it goes first, and alone. 1 (the app ended in one) for good, 2 until the car is started again
            if (m.getLong(B_BOOT) != boot && m.getInt(B_PIC_OFF) == 2) m.putInt(B_PIC_OFF, 0);
            // B_PIC_DEATHS was counted until 0.4.1 (approval 260): 2 means that they were off for good for such ends alone
            if (m.getInt(B_PIC_DEATHS) >= 2) m.putInt(B_PIC_OFF, 0);
            m.putInt(B_PIC_DEATHS, 0);
            if (m.getInt(B_ACTIVE) == 1) {
                // 1.1.0 (approval 319): inside a read of one of the parts below, seen in the same start of the car only, as for the lookups (approval
                // 256): after another one it was the power that went. Until 1.0.99 that turned the part off for good
                boolean here = m.getLong(B_BOOT) == boot && m.getInt(B_PID) != pid;
                boolean in = m.getInt(B_PIC_IN) == 1 && here;
                if (in) m.putInt(B_PIC_OFF, 1);
                if (m.getInt(B_KIND_IN) == 1 && here) {
                    m.putInt(B_KIND_OFF, 1);
                    in = true;
                }
                // 1.6.3 test: died reading lanes: no more lane reads, the rest goes on
                if (m.getInt(B_LANE_IN) == 1 && here) {
                    m.putInt(B_LANE_OFF, 1);
                    in = true;
                }
                // 1.7.1 (approvals 60, 62): died reading the place and speed for the record: no more of those, the rest goes on
                if (m.getInt(B_WHERE_IN) == 1 && here) {
                    m.putInt(B_WHERE_OFF, 1);
                    in = true;
                }
                // 1.8.0 (approval 112): died reading a junction's roads for the stock's side streets: no more of those, the rest goes on
                if (m.getInt(B_STREET_IN) == 1 && here) {
                    m.putInt(B_STREET_OFF, 1);
                    in = true;
                }
                // 0.3.0 (approval 219): died reading a road's name for the record: no more of those, the rest goes on
                if (m.getInt(B_NAME_IN) == 1 && here) {
                    m.putInt(B_NAME_OFF, 1);
                    in = true;
                }
                // 1.1.1 (approval 328): died reading a roundabout for the record: no more of those, the rest goes on
                if (m.getInt(B_RING_IN) == 1 && here) {
                    m.putInt(B_RING_OFF, 1);
                    in = true;
                }
                if (m.getLong(B_BOOT) != boot) m.putInt(B_DEATHS, 0);
                else if (m.getInt(B_PID) != pid && !in) {
                    if (m.getInt(B_IN) == 1) m.putInt(B_OFF, 1);
                    else if (m.getInt(B_PIC_OFF) == 0 && m.getInt(B_PIC_USED) == 1) {
                        m.putInt(B_PIC_OFF, 2); // 0.4.1 (approval 260): never for good from this alone
                    }
                    else {
                        m.putInt(B_DEATHS, m.getInt(B_DEATHS) + 1);
                        if (m.getInt(B_DEATHS) >= 2) m.putInt(B_OFF, 2);
                    }
                }
            }
            m.putInt(B_ACTIVE, 0);
            m.putInt(B_IN, 0);
            m.putInt(B_PIC_IN, 0);
            m.putInt(B_PIC_USED, 0);
            m.putInt(B_KIND_IN, 0);
            m.putInt(B_LANE_IN, 0);
            m.putInt(B_WHERE_IN, 0);
            m.putInt(B_STREET_IN, 0);
            m.putInt(B_NAME_IN, 0);
            m.putInt(B_RING_IN, 0);
            m.force();
            int off = m.getInt(B_OFF);
            return off == 0 ? null : off == 1 ? "the app died in a lookup before" : "the app died twice after a lookup";
        }

        void active() {
            m.putLong(B_BOOT, boot);
            m.putInt(B_PID, pid);
            m.putInt(B_ACTIVE, 1);
        }

        boolean picturesOff() {
            return m.getInt(B_PIC_OFF) != 0;
        }

        void picture(boolean on) {
            if (on) m.putInt(B_PIC_USED, 1);
            m.putInt(B_PIC_IN, on ? 1 : 0);
        }

        boolean kindsOff() {
            return m.getInt(B_KIND_OFF) != 0;
        }

        void kind(boolean on) {
            m.putInt(B_KIND_IN, on ? 1 : 0);
        }

        boolean lanesOff() {
            return m.getInt(B_LANE_OFF) != 0;
        }

        void lane(boolean on) {
            m.putInt(B_LANE_IN, on ? 1 : 0);
        }

        void in(boolean on) {
            m.putInt(B_IN, on ? 1 : 0);
        }

        boolean whereOff() {
            return m.getInt(B_WHERE_OFF) != 0;
        }

        void where(boolean on) {
            m.putInt(B_WHERE_IN, on ? 1 : 0);
        }

        boolean streetsOff() {
            return m.getInt(B_STREET_OFF) != 0;
        }

        void streets(boolean on) {
            m.putInt(B_STREET_IN, on ? 1 : 0);
        }

        boolean namesOff() {
            return m.getInt(B_NAME_OFF) != 0;
        }

        void name(boolean on) {
            m.putInt(B_NAME_IN, on ? 1 : 0);
        }

        boolean ringsOff() {
            return m.getInt(B_RING_OFF) != 0;
        }

        void ring(boolean on) {
            m.putInt(B_RING_IN, on ? 1 : 0);
        }
    }
}
