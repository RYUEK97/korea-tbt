package epp;

import java.io.EOFException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 * 0.4.0 (approvals 242, 245): at a fork that is told straight on or keep left / right, whether the way taken goes over a bridge or into an underpass,
 * or runs beside one, by a map of the bigger roads made from OpenStreetMap (dev/osm/make.py; map data (c) OpenStreetMap contributors, ODbL). For the
 * cars whose own map cannot be read, and for a fork the car's own map says nothing about (MapRead.osm). No left or right turns, no exits.
 *
 * The way is followed from the car's place straight ahead. A fork counts from BEFORE metres before the phone's point (OpenStreetMap parts the
 * roads where they begin to part, Naver Map where they have parted: 67 to 190 m on one road) to a little after it, the nearest to that point first. Each of its
 * ways is followed for BEYOND metres, a slip road only while it is one: the crossing road's bridge after it is not the fork's.
 *
 * On MapRead's thread only, but for the reading of the roads ahead of a lookup (near()). Nothing thrown is caught here: MapRead leaves the map alone after an error.
 */
final class OsmFork {
    private static final double BEFORE = 200, BEYOND = 400, OVER_ONLY = 1200, PASSED = 100;
    static final double MOST = 3000;
    private static final int TILE = 5000, HEAD = 16, ENTRY = 12, MOST_TILES = 20000, BRIDGE = 16, TUNNEL = 32, ONE_WAY = 64, CARS_ONLY = 128, LINK = 5;
    private static final double UNIT = 1.1132, STEP = 1e-5;

    /** what a fork is: the cluster's near picture (43 to 46), its direction in degrees, and the road into it as the car's own map tells it */
    static final class Fork {
        int picture, degrees, type, link, metres;
        /** the fork's point, for whether two lookups found the same */
        long node;

        boolean same(Fork f) {
            return f != null && picture == f.picture && degrees == f.degrees && node == f.node;
        }
    }

    private final RandomAccessFile file;
    private final HashMap<Integer, long[]> tiles = new HashMap<Integer, long[]>();
    final int date;
    /** ms the last reading of tiles took, 0 none was needed */
    long read;

    // the roads of the nine tiles around the car: points, and out of each point its roads
    private int row = Integer.MIN_VALUE, column;
    private int points;
    private long[] key;
    private double[] x, y;
    /** out of point p: next[i], way[i] for first[p] <= i < first[p + 1]; into it the same with in... */
    private int[] first, next, way, inFirst, inNext, inWay;
    private int[] flags, name;
    /** ms the reading of the roads in use took, until a lookup has told it (read) */
    private long took;

    /** 1.1.0 (approval 317): such roads as they were read, whole before anybody sees them; ms: how long it took */
    private static final class Roads {
        int row, column, points;
        long[] key;
        double[] x, y;
        int[] first, next, way, inFirst, inNext, inWay, flags, name;
        long ms;
    }

    private void use(Roads n) {
        row = n.row;
        column = n.column;
        points = n.points;
        key = n.key;
        x = n.x;
        y = n.y;
        first = n.first;
        next = n.next;
        way = n.way;
        inFirst = n.inFirst;
        inNext = n.inNext;
        inWay = n.inWay;
        flags = n.flags;
        name = n.name;
        took = n.ms;
    }

    /** one reading on a thread of its own: its roads, or what went wrong */
    private static final class Reading {
        volatile Roads roads;
        volatile Throwable failed;
    }

    private Reading reading;
    /** for a test with a clock of its own: near() reads at once, on the caller's thread */
    static boolean atOnce;

    /**
     * 1.1.0 (approval 317): whether the roads around this place are here, so that look() reads none. If not, they are read on a thread of their own,
     * one reading at a time, and this says false until that is done; then the lookups go on with them. What went wrong in it is thrown here
     */
    boolean near(double lat, double lon) throws IOException {
        final int r = tile(lat), c = tile(lon);
        if (atOnce) {
            if (r != row || c != column) use(roads(r, c));
            return true;
        }
        if (reading != null) {
            if (reading.failed != null) throw new IOException("roads not read, " + KorErr.of(reading.failed));
            Roads n = reading.roads;
            if (n == null) return false;
            reading = null;
            if (n.row == r && n.column == c) use(n);
        }
        if (r == row && c == column) return true;
        final Reading now = new Reading();
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    now.roads = roads(r, c);
                } catch (Throwable e) {
                    now.failed = e;
                }
            }
        }, "epp-osm");
        t.setPriority(Thread.MIN_PRIORITY);
        t.setDaemon(true);
        reading = now;
        t.start();
        return false;
    }

    private static int tile(double degrees) {
        return (int) Math.floor(degrees / STEP / TILE);
    }

    /** the file's head is read and checked, no road yet */
    OsmFork(String path) throws IOException {
        file = new RandomAccessFile(path, "r");
        boolean ok = false;
        try {
            byte[] h = new byte[HEAD];
            file.readFully(h);
            ByteBuffer b = ByteBuffer.wrap(h);
            if (!new String(h, 0, 8, "US-ASCII").equals("KTBTOSM1")) throw new IOException("not this map");
            date = b.getInt(8);
            int n = b.getInt(12);
            if (n <= 0 || n > MOST_TILES) throw new IOException("tiles");
            byte[] t = new byte[n * ENTRY + 4];
            file.readFully(t);
            CRC32 c = new CRC32();
            c.update(h);
            c.update(t, 0, n * ENTRY);
            b = ByteBuffer.wrap(t);
            if (b.getInt(n * ENTRY) != (int) c.getValue()) throw new IOException("head damaged");
            long end = HEAD + t.length;
            for (int i = 0; i < n; i++) {
                int at = b.getInt(i * ENTRY + 4), length = b.getInt(i * ENTRY + 8);
                if (at != end || length <= 0) throw new IOException("tiles");
                end += length;
                tiles.put(id(b.getShort(i * ENTRY), b.getShort(i * ENTRY + 2)), new long[] {at, length});
            }
            if (file.length() != end) throw new EOFException("length");
            ok = true;
        } finally {
            if (!ok) file.close();
        }
    }

    void close() throws IOException {
        file.close();
    }

    private static int id(int r, int c) {
        return r * 10000 + c;
    }

    // ---- the roads around the car

    /** grows as it is filled */
    private static final class Ints {
        int[] a = new int[4096];
        int n;

        void add(int v) {
            if (n == a.length) a = Arrays.copyOf(a, n * 2);
            a[n++] = v;
        }
    }

    private byte[] b;
    private int at;

    private int varint() {
        int r = 0, s = 0, c;
        do {
            c = b[at++] & 255;
            r |= (c & 127) << s;
            s += 7;
        } while (c > 127);
        return r >>> 1 ^ -(r & 1);
    }

    private static byte[] unpack(byte[] z) throws IOException {
        Inflater f = new Inflater();
        try {
            f.setInput(z);
            byte[] o = new byte[z.length * 4];
            int n = 0;
            while (!f.finished()) {
                if (n == o.length) o = Arrays.copyOf(o, n * 2);
                int k = f.inflate(o, n, o.length - n);
                if (k == 0 && !f.finished()) throw new IOException("tile damaged");
                n += k;
            }
            return Arrays.copyOf(o, n);
        } catch (DataFormatException e) {
            throw new IOException("tile damaged");
        } finally {
            f.end();
        }
    }

    private void load(double lat, double lon) throws IOException {
        int r = tile(lat), c = tile(lon);
        if (r != row || c != column) {
            row = Integer.MIN_VALUE; // not the old ones, should the reading fail
            use(roads(r, c));
        }
        read = took;
        took = 0;
    }

    /** the roads of tile r, c and the eight around it; one reading at a time: the file has one place */
    private synchronized Roads roads(int r, int c) throws IOException {
        long t = System.nanoTime();
        HashMap<Long, Integer> ids = new HashMap<Long, Integer>();
        HashMap<Long, Integer> known = new HashMap<Long, Integer>();
        Ints from = new Ints(), to = new Ints(), of = new Ints(), fl = new Ints(), nm = new Ints();
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            long[] z = tiles.get(id(r + i, c + j));
            if (z == null) continue;
            byte[] p = new byte[(int) z[1]];
            file.seek(z[0]);
            file.readFully(p);
            b = unpack(p);
            at = 0;
            while (at < b.length) {
                int f = b[at] & 255, s = (b[at + 1] & 255) << 8 | b[at + 2] & 255;
                at += 3;
                int n = varint(), la = (r + i) * TILE, lo = (c + j) * TILE, before = -1, w = fl.n;
                boolean twice = false;
                for (int k = 0; k < n; k++) {
                    la += varint();
                    lo += varint();
                    long q = (long) la << 32 | lo;
                    Integer v = ids.get(q);
                    if (v == null) ids.put(q, v = ids.size());
                    if (k == 1) {
                        // a road with points in two tiles stands in both: once is enough
                        twice = known.put((long) before << 32 | v, w) != null;
                        if (!twice) {
                            fl.add(f);
                            nm.add(s);
                        }
                    }
                    if (k > 0 && !twice && before != v) {
                        from.add(before);
                        to.add(v);
                        of.add(w);
                    }
                    before = v;
                }
            }
            b = null;
        }
        Roads a = new Roads();
        final int points = a.points = ids.size();
        final long[] key = a.key = new long[points];
        final double[] x = a.x = new double[points], y = a.y = new double[points];
        double kx = UNIT * Math.cos(Math.toRadians((r + .5) * TILE * STEP));
        for (java.util.Map.Entry<Long, Integer> e : ids.entrySet()) {
            int v = e.getValue();
            key[v] = e.getKey();
            x[v] = ((int) key[v] - c * TILE) * kx;
            y[v] = ((int) (key[v] >> 32) - r * TILE) * UNIT;
        }
        final int[] flags = a.flags = Arrays.copyOf(fl.a, fl.n);
        a.name = Arrays.copyOf(nm.a, nm.n);
        final int[] first = a.first = new int[points + 1], inFirst = a.inFirst = new int[points + 1];
        for (int i = 0; i < from.n; i++) {
            boolean both = (flags[of.a[i]] & ONE_WAY) == 0;
            first[from.a[i] + 1]++;
            inFirst[to.a[i] + 1]++;
            if (both) {
                first[to.a[i] + 1]++;
                inFirst[from.a[i] + 1]++;
            }
        }
        for (int i = 0; i < points; i++) {
            first[i + 1] += first[i];
            inFirst[i + 1] += inFirst[i];
        }
        final int[] next = a.next = new int[first[points]], way = a.way = new int[next.length], inNext = a.inNext = new int[next.length], inWay = a.inWay = new int[next.length];
        int[] o = first.clone(), n = inFirst.clone();
        for (int i = 0; i < from.n; i++) {
            int p = from.a[i], q = to.a[i], w = of.a[i];
            next[o[p]] = q;
            way[o[p]++] = w;
            inNext[n[q]] = p;
            inWay[n[q]++] = w;
            if ((flags[w] & ONE_WAY) != 0) continue;
            next[o[q]] = p;
            way[o[q]++] = w;
            inNext[n[p]] = q;
            inWay[n[p]++] = w;
        }
        a.row = r;
        a.column = c;
        a.ms = Math.max(1, (System.nanoTime() - t) / 1000000L);
        return a;
    }

    // ---- on them

    /** degrees from north, clockwise */
    private double course(int p, int q) {
        return Math.toDegrees(Math.atan2(x[q] - x[p], y[q] - y[p]));
    }

    private static double apart(double a, double c) {
        double d = (a - c + 180) % 360;
        return (d < 0 ? d + 360 : d) - 180;
    }

    private double metres(int p, int q) {
        return Math.hypot(x[q] - x[p], y[q] - y[p]);
    }

    private boolean link(int w) {
        return (flags[w] & 15) >= LINK;
    }

    /** the next road from q, come from p by way w: the straightest, another road by its name, kind (names) or way at a disadvantage; -1 none */
    private int straight(int p, int q, int w, boolean names) {
        double h = course(p, q), least = 1e9;
        int best = -1;
        for (int i = first[q]; i < first[q + 1]; i++) {
            if (next[i] == p) continue;
            int v = way[i];
            boolean on = names ? name[v] == name[w] && (flags[v] & 15) == (flags[w] & 15) : v == w;
            double d = Math.abs(apart(course(q, next[i]), h)) + (on ? 0 : names ? 10 : 8);
            if (d < least) {
                least = d;
                best = i;
            }
        }
        return best;
    }

    /** by way i out of point n on for BEYOND metres: the direction of its first 40 m, and the first bridge or tunnel on it (0 none) */
    private double leaves;
    private int structure;

    private void branch(int n, int i) {
        int p = n, q = next[i], w = way[i];
        boolean slip = link(w), aimed = false;
        structure = flags[w] & (BRIDGE | TUNNEL);
        double d = metres(p, q);
        double ex = x[q], ey = y[q];
        if (d >= 40) {
            aimed = true;
            ex = x[p] + (x[q] - x[p]) * 40 / d;
            ey = y[p] + (y[q] - y[p]) * 40 / d;
        }
        boolean open = structure == 0;
        for (int k = 0; k < 400 && (open || !aimed) && d < BEYOND; k++) {
            int s = straight(p, q, w, false);
            if (s < 0) break;
            p = q;
            q = next[s];
            w = way[s];
            if (open) {
                if (slip && !link(w)) open = false;
                else if ((structure = flags[w] & (BRIDGE | TUNNEL)) != 0) open = false;
            }
            double e = metres(p, q);
            if (!aimed) {
                if (d + e >= 40) {
                    aimed = true;
                    ex = x[p] + (x[q] - x[p]) * (40 - d) / e;
                    ey = y[p] + (y[q] - y[p]) * (40 - d) / e;
                } else {
                    ex = x[q];
                    ey = y[q];
                }
            }
            d += e;
        }
        leaves = Math.toDegrees(Math.atan2(ex - x[n], ey - y[n]));
    }

    private int onP, onQ, onW;
    private double onAt;

    /** the road the car is on: from onP to onQ by way onW, onAt metres from onP; false: none */
    private boolean onto(double cx, double cy, double heading) {
        int p = -1, q = -1, w = -1;
        double least = 1e9, on = 0;
        for (int i = 0; i < points; i++) {
            for (int k = first[i]; k < first[i + 1]; k++) {
                int j = next[k];
                if (Math.min(x[i], x[j]) > cx + 30 || Math.max(x[i], x[j]) < cx - 30 || Math.min(y[i], y[j]) > cy + 30 || Math.max(y[i], y[j]) < cy - 30) continue;
                double vx = x[j] - x[i], vy = y[j] - y[i], l = vx * vx + vy * vy;
                double f = Math.max(0, Math.min(1, ((cx - x[i]) * vx + (cy - y[i]) * vy) / l));
                double d = Math.hypot(x[i] + f * vx - cx, y[i] + f * vy - cy), a = Math.abs(apart(course(i, j), heading));
                if (d >= 30 || a >= 40 || d + a * .4 >= least) continue;
                least = d + a * .4;
                p = i;
                q = j;
                w = way[k];
                on = f * Math.sqrt(l);
            }
        }
        onP = p;
        onQ = q;
        onW = w;
        onAt = on;
        return p >= 0;
    }

    /** 1.1.2 (approval 337): whether the way straight ahead is a motorway (no slip road) as far as the turn: BEFORE metres before the phone's point at the latest, and here */
    boolean motorway(double lat, double lon, double heading, double metres) throws IOException {
        load(lat, lon);
        if (points == 0) return false;
        double cx = (lon / STEP - column * TILE) * UNIT * Math.cos(Math.toRadians((row + .5) * TILE * STEP)), cy = (lat / STEP - row * TILE) * UNIT;
        if (!onto(cx, cy, heading)) return false;
        int p = onP, q = onQ, w = onW;
        double d = metres(p, q) - onAt;
        for (int k = 0; k < 600; k++) {
            if ((flags[w] & 15) != 0) return false;
            if (d >= metres - BEFORE) return true;
            int s = straight(p, q, w, true);
            if (s < 0) return false;
            p = q;
            q = next[s];
            w = way[s];
            d += metres(p, q);
        }
        return false;
    }

    /**
     * the fork the phone means: type its kind (3 straight on, 13, 49, 52 to the left, 14, 50, 53 to the right), metres its distance; null: none with a
     * bridge or an underpass on one of its ways only
     */
    Fork look(double lat, double lon, double heading, double metres, int type) throws IOException {
        return look(lat, lon, heading, metres, type, 0);
    }

    /** skip: the point of a fork just passed (OsmUse.passed), not looked at while the car seems up to PASSED metres before it; 0 none */
    Fork look(double lat, double lon, double heading, double metres, int type, long skip) throws IOException {
        load(lat, lon);
        if (metres > MOST || points == 0) return null;
        double cx = (lon / STEP - column * TILE) * UNIT * Math.cos(Math.toRadians((row + .5) * TILE * STEP)), cy = (lat / STEP - row * TILE) * UNIT;
        if (!onto(cx, cy, heading)) return null;
        int p = onP, q = onQ, w = onW;
        double on = onAt;
        // straight ahead, every fork about the phone's distance
        double after = Math.max(45, Math.min(100, metres * .15)), d = metres(p, q) - on, near = 1e9;
        Fork best = null;
        for (int k = 0; k < 600; k++) {
            if (d - metres >= -BEFORE && d - metres <= after && Math.abs(d - metres) < near && (key[q] != skip || d > PASSED) && first[q + 1] - first[q] >= 2) {
                Fork f = fork(p, q, type, metres);
                if (f != null) {
                    near = Math.abs(d - metres);
                    f.metres = (int) Math.round(d - metres);
                    best = f;
                }
            }
            if (d >= metres + 110) break;
            int s = straight(p, q, w, true);
            if (s < 0) break;
            p = q;
            q = next[s];
            w = way[s];
            d += metres(p, q);
        }
        return best;
    }

    /** the fork at n, come from p */
    private Fork fork(int p, int n, int type, double metres) {
        boolean right = type == 14 || type == 50 || type == 53, left = type == 13 || type == 49 || type == 52;
        double h = course(p, n), taken = 0, far = -1e9;
        int count = 0, over = 0, under = 0, plain = 0, own = 0, ownWay = -1, other = 0;
        double otherAt = 1e9;
        for (int i = first[n]; i < first[n + 1]; i++) {
            if (next[i] == p) continue;
            branch(n, i);
            double a = apart(leaves, h);
            if (Math.abs(a) > 50) continue;
            count++;
            if (structure == 0) plain++;
            else if ((structure & TUNNEL) != 0) under++;
            else over++;
            far = Math.max(far, a);
            if (ownWay < 0 || (right ? a > taken : left ? a < taken : Math.abs(a) < Math.abs(taken))) {
                taken = a;
                own = structure;
                ownWay = way[i];
            }
            // the leftmost way with a bridge or an underpass
            if (structure != 0 && a < otherAt) {
                otherAt = a;
                other = structure;
            }
        }
        int kinds = (over > 0 ? 1 : 0) + (under > 0 ? 1 : 0) + (plain > 0 ? 1 : 0);
        if (count < 2 || kinds < 2) return null;
        Fork f = new Fork();
        f.node = key[n];
        f.type = f.link = -1;
        for (int i = inFirst[n]; i < inFirst[n + 1]; i++) if (inNext[i] == p) {
            int w = inWay[i], c = flags[w] & 15;
            f.type = c % LINK == 0 ? 0 : (flags[w] & CARS_ONLY) != 0 ? 1 : 5;
            f.link = f.type == 5 ? 4 : c >= LINK ? 5 : 2;
            // off a motorway by its slip road: an exit, not such a fork
            if (right && c == 0 && (flags[ownWay] & 15) == LINK) return null;
            break;
        }
        if (own != 0) {
            // over the bridge or into the underpass
            f.picture = (own & TUNNEL) != 0 ? 46 : 44;
            f.degrees = right ? 90 : 270;
            return f;
        }
        if (metres > OVER_ONLY) return null;
        // beside it
        boolean beside = right || type == 3 && taken == far;
        boolean tunnel = (other & TUNNEL) != 0;
        f.picture = beside ? tunnel ? 46 : 44 : tunnel ? 45 : 43;
        f.degrees = beside ? 90 : 270;
        return f;
    }
}
