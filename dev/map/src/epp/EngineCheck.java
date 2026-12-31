package epp;

import android.content.Context;
import android.os.Process;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.RandomAccessFile;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 * 1.2.0 (approval 357): the map engine of the DN8's V040 (ENGINE) is read as the K7's. It is another build of it, so what it answers is checked first, once
 * after the package was installed: tag EPP-MAP, lines "engine check: ...". In steps, each only after the one before gave GOOD answers that fit what is known
 * otherwise: 1 names, 2 the car's place (against the navigation's own), 3 its road, 4 the roads at the junction, 5 a road's kind and the roads that go on,
 * 6 whole lookups. The pictures come from the package's map meanwhile, if there is one. A car that passed reads its map at once from then on, and
 * MapRead.Guard watches over it as over the K7's. MISSES answers that do not fit end the check until the app starts again, and the package's map goes on
 * alone; no answer at all (a car park, no position) is only waited out, NONE times. If the app dies inside a step the engine is left alone for good, also
 * after a second start of the car inside one (the app hung); switching the car's map off and on again clears that.
 */
final class EngineCheck {
    static String ENGINE = "f85b0704756d6013938c4a474b7f0c3af8519d8592bb93df066610e586e637c9";
    static final int GOOD = 3, MISSES = 10, NONE = 150, LAST = 6, LIVE = 7;
    private static final double APART_M = 120;
    /** on: being checked; live: gone well, the engine is read */
    static volatile boolean on, live;
    /** why it is not read */
    static String why = "";
    static State state;
    private static int step, told, slow, good, misses, none, looks, found, looksMs, most;
    private static long parcel, link;
    private static int dir;
    private static String said = "";

    private EngineCheck() {}

    static void forget(Context c) {
        try {
            file(c).delete();
        } catch (Throwable e) {
            // it stays off
        }
    }

    private static File file(Context c) {
        return new File(c.getFilesDir(), "epp_v040.state");
    }

    static void say(String s) {
        Log.i("EPP-MAP", "engine check: " + s);
    }

    /** on the map's thread, the helper loaded: whether the check goes on or has gone well (live); else why */
    static boolean open(Context c) {
        try {
            BufferedReader r = new BufferedReader(new FileReader("/proc/sys/kernel/random/boot_id"));
            String boot;
            try {
                boot = r.readLine();
            } finally {
                r.close();
            }
            state = State.open(file(c), boot.hashCode() * 31L + 7L, Process.myPid());
            begin();
        } catch (Throwable e) {
            on = live = false;
            why = "not begun, " + KorErr.of(e);
        }
        return on || live;
    }

    static void begin() throws Exception {
        on = live = false;
        step = 1;
        told = slow = 0;
        good = misses = none = looks = found = looksMs = most = 0;
        said = why = "";
        if (state.passed()) {
            // the names have to be looked up in every run of the app
            String bad = names();
            if (bad == null) {
                step = LIVE;
                live = true;
            } else why = bad;
            return;
        }
        String off = state.begin();
        on = off == null;
        if (on) say("begins");
        else why = off;
    }

    private static void stop(String w) {
        on = false;
        why = w;
        state.rest();
        say("stopped at step " + step + ", " + w);
    }

    /** after the package's map has answered this question; osm: what it said, for the line */
    static void step(MapRead.Ask a, String osm) {
        if (!on || a.wait) return;
        long t = MapRead.now();
        try {
            if (told != step) say("step " + step + " begins"); // before the first call: the last line if the app dies in it
            told = step;
            state.in(step);
            String bad;
            try {
                bad = step < LAST ? one() : look(a, osm, t);
            } finally {
                state.in(0);
            }
            if (bad != null) {
                boolean no = bad.startsWith("no ");
                if (no) none++;
                else misses++;
                String s = "step " + step + " no: " + bad;
                if (!s.equals(said)) say(s);
                said = s;
                if (misses >= MISSES) stop(misses + " answers did not fit");
                else if (none >= NONE) stop(none + " times no answer");
                return;
            }
            if (++good >= (step == 1 ? 1 : GOOD)) {
                say("step " + step + " done, " + (MapRead.now() - t) + " ms");
                step++;
                good = misses = none = 0;
                if (step == LIVE) {
                    state.pass();
                    on = false;
                    live = true;
                    looks = found = looksMs = most = slow = 0;
                    say("passed, the pictures come from the car's own map");
                }
                said = "";
            }
        } catch (Throwable e) {
            if (++misses >= MISSES || e instanceof Error) stop("error " + KorErr.of(e));
            else say("step " + step + " error " + KorErr.of(e));
        }
    }

    private static String names() throws Exception {
        long[] ranges = LoadedEngineRanges.read(MapRead.enginePath);
        if (ranges.length == 0) return "no map engine loaded";
        long[] b = MapLib.begin(ranges);
        return b != null && b[0] == 0 ? null : "names " + (b == null ? "none" : b[0] + " " + b[1] + " " + b[2]);
    }

    /** null: it fits; else what does not */
    private static String one() throws Exception {
        if (step == 1) return names();
        if (step == 2) {
            double[] p = MapRead.placed();
            if (p == null) return "no position";
            long[] w = MapLib.where();
            if (w == null || w.length < 6 || w[0] != 0) return "no place " + (w == null || w.length == 0 ? "" : "" + w[0]);
            double m = apart(p[0], p[1], w[2] / 360000.0, w[1] / 360000.0), raw = apart(p[0], p[1], w[4] / 360000.0, w[3] / 360000.0);
            if (!(m <= APART_M)) return "place " + (m < 100000 ? Math.round(m) + " m" : "far") + " from the navigation's, the receiver's " + (raw < 100000 ? Math.round(raw) + " m" : "far");
            say("place " + Math.round(m) + " m from the navigation's, the receiver's " + (raw < 100000 ? Math.round(raw) + " m" : "far") + ", speed " + w[5] + " and " + MapRead.kmh());
            return null;
        }
        long[] p = MapLib.place();
        if (p == null || p.length < 6 || p[0] != 0) return "no road " + (p == null || p.length == 0 ? "" : "" + p[0]);
        parcel = p[1];
        link = p[2];
        dir = (int) p[3];
        if (dir < 0 || dir > 1) return "direction " + dir;
        if (step == 3) {
            if (p[4] < 0 || p[5] < 0 || p[5] > 200000 || p[4] > p[5] + 50) return "metres " + p[4] + " of " + p[5];
            say("road direction " + dir + ", " + p[4] + " of " + p[5] + " m");
            return null;
        }
        if (step == 4) {
            // the junction's own list and each road's ends first (Spawn is not called for them), then Spawn and the guidance codes
            long[] g = MapLib.queryGeometry(new long[] {0, parcel, link, dir, 0, 0, 0});
            if (g == null || g.length < 5 || g[1] != 0 && g[1] != -36) return "no junction " + (g == null || g.length < 2 ? "" : "" + g[1]);
            double[] at = MapRead.placed();
            if (g[1] == 0 && at != null) {
                double m = Double.MAX_VALUE;
                for (int i = 0; i < 4; i++) m = Math.min(m, apart(at[0], at[1], g[5 + 6 + 2 * i] / 360000.0, g[5 + 5 + 2 * i] / 360000.0));
                if (g[5 + 2] != 0 || !(m <= g[5 + 3] + 500)) return "road's ends " + g[5 + 2] + " " + (m < 100000 ? Math.round(m) + " m" : "far");
            }
            long[] r = MapLib.road(parcel, link, dir), c = MapLib.checks();
            if (r == null || r.length < 11 || r[1] != 0) return "road read " + (r == null || r.length < 2 ? "none" : "" + r[1]);
            say("junction roads " + (g[1] == 0 ? "" + g[3] : "at the edge") + ", going on " + r[8] + ", points " + r[3] + ", codes " + r[7] + " " + r[9] + ", map " + r[10] + checks(c));
            return null;
        }
        long[] k = MapLib.kind(parcel, link), o = MapLib.outs(parcel, link, dir);
        if (k == null || k.length < 7 || k[0] != 0) return "kind " + (k == null || k.length == 0 ? "none" : "" + k[0]);
        if (o == null || o.length < 6 || o[0] != 0) return "roads on " + (o == null || o.length == 0 ? "none" : "" + o[0]) + checks(MapLib.checks());
        StringBuilder s = new StringBuilder("kind");
        for (int i = 1; i < 7; i++) s.append(' ').append(k[i]);
        s.append(", roads on");
        for (int i = 0; i < o[5]; i++) s.append(' ').append(o[6 + 11 * i + 3]).append(o[6 + 11 * i + 4]).append('/').append(o[6 + 11 * i + 5]);
        say(s + checks(MapLib.checks()));
        return null;
    }

    private static String look(MapRead.Ask a, String osm, long t) throws Exception {
        float[] f = MapRead.shadow(a);
        if (!MapRead.knewRoad()) return "no road" + checks(MapLib.checks());
        misses = none = 0;
        int ms = (int) (MapRead.now() - t);
        looks++;
        if (f != null) found++;
        looksMs += ms;
        most = Math.max(most, ms);
        String s = "turn " + a.id + " type " + a.type + " car's map " + (f == null ? "none" : (int) f[0] + " streets " + (int) f[1] + " dir " + f[2]) + ", osm " + osm;
        if (!s.equals(said)) say(s + ", m " + (int) a.meters + " ms " + ms);
        said = s;
        count(ms);
        return null;
    }

    private static void count(int ms) {
        // not a reader this slow
        if (ms > 2000) slow++;
        if (looks % 20 == 0) say("lookups " + looks + " with an answer " + found + ", " + looksMs / looks + " ms, most " + most + checks(MapLib.checks()));
    }

    /** the engine is read: after a lookup, had: it had an answer. Why it is to be left alone in this run of the app, or null */
    static String looked(boolean had, int ms) {
        if (!MapRead.knewRoad()) return MapRead.placed() != null && ++none >= NONE ? "engine check: " + none + " times no road" : null;
        none = 0;
        looks++;
        if (had) found++;
        looksMs += ms;
        most = Math.max(most, ms);
        count(ms);
        return slow >= 5 ? "engine check: too slow, " + slow + " lookups over 2 s" : null;
    }

    private static String checks(long[] c) {
        return c == null || c.length < 6 ? "" : ", checked " + c[0] + " edge " + c[1] + " not as listed " + c[2] + (c[2] > 0 ? " (" + c[3] + ": " + c[4] + " for " + c[5] + ")" : "");
    }

    static double apart(double a, double b, double c, double d) {
        double n = (c - a) * 111320, e = (d - b) * 111320 * Math.cos(Math.toRadians(a));
        return Math.sqrt(n * n + e * e);
    }

    /** what stays over the app's end, from the check alone: once it has gone well MapRead.Guard counts the app's ends */
    static final class State {
        private static final int MAGIC = 1200001, B_MAGIC = 0, B_OFF = 4, B_IN = 8, B_ACTIVE = 12, B_PID = 16, B_ENDS = 20, B_HANGS = 24, B_PASS = 28, B_BOOT = 32, SIZE = 40;
        private final MappedByteBuffer m;
        private final long boot;
        private final int pid;

        private State(MappedByteBuffer m, long boot, int pid) {
            this.m = m;
            this.boot = boot;
            this.pid = pid;
        }

        static State open(File f, long boot, int pid) throws Exception {
            RandomAccessFile a = new RandomAccessFile(f, "rw");
            try {
                if (a.length() != SIZE) a.setLength(SIZE);
                State s = new State(a.getChannel().map(FileChannel.MapMode.READ_WRITE, 0, SIZE), boot, pid);
                if (s.m.getInt(B_MAGIC) != MAGIC) {
                    for (int i = 0; i < SIZE; i++) s.m.put(i, (byte) 0);
                    s.m.putInt(B_MAGIC, MAGIC);
                }
                return s;
            } finally {
                a.close();
            }
        }

        /** why it must stay off, or null */
        String begin() {
            boolean same = m.getLong(B_BOOT) == boot;
            int in = m.getInt(B_IN);
            if (!same) m.putInt(B_ENDS, 0); // as MapRead.Guard: two ends outside a step count only until the car is started again (approval 256)
            if (m.getInt(B_OFF) == 0 && m.getInt(B_ACTIVE) == 1 && !(same && m.getInt(B_PID) == pid)) {
                if (same && in != 0) m.putInt(B_OFF, in);
                else if (same) m.putInt(B_ENDS, m.getInt(B_ENDS) + 1);
                else if (in != 0) {
                    m.putInt(B_HANGS, m.getInt(B_HANGS) + 1);
                    if (m.getInt(B_HANGS) >= 2) m.putInt(B_OFF, 80 + in);
                }
            }
            m.putInt(B_IN, 0);
            m.putInt(B_ACTIVE, 0);
            m.putLong(B_BOOT, boot);
            m.putInt(B_PID, pid);
            int off = m.getInt(B_OFF);
            if (off > 80) return "the car went off twice inside step " + (off - 80);
            if (off != 0) return "the app died inside step " + off;
            if (m.getInt(B_ENDS) >= 2) return "the app died twice while it ran";
            m.putInt(B_ACTIVE, 1);
            m.force();
            return null;
        }

        /** all steps went well once */
        void pass() {
            m.putInt(B_PASS, 1);
            rest();
            m.force();
        }

        boolean passed() {
            return m.getInt(B_PASS) == 1;
        }

        void in(int step) {
            m.putInt(B_IN, step);
        }

        void rest() {
            m.putInt(B_IN, 0);
            m.putInt(B_ACTIVE, 0);
        }
    }
}
