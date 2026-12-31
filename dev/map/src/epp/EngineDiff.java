package epp;

import android.content.Context;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 * 0.4.2 (approval 269), log only: on a car with another map engine than the K7's, which of the engine's functions the map helper calls
 * (dev/map/native, by name) are there and the same as the K7's. The engine's file is only read, a few KB of it: nothing in it is run, copied or sent.
 * Worked out once for an engine on a thread of its own; the lines are kept beside the app's files, from where the drive record takes them into
 * its log.txt (svc/record.sh); the counts go into the car's log at every start. EngineList holds the K7's: each function's name, size, place in a word and check numbers, no code.
 *
 * Where a function lies in the engine changes the targets of its calls and the words it reads from behind its code. The former are left out of the
 * comparison; the latter are numbers of their own ("constants"), told apart from the code because they can be real ones too.
 */
final class EngineDiff {
    private static final String TAG = "EPP-MAP", SAY = "engine compare: ";

    static void start(final Context c, final String path, final String sum) {
        try {
            Thread t = new Thread(new Runnable() {
                @Override public void run() {
                    try {
                        File kept = new File(c.getFilesDir(), "epp_engine.txt");
                        // 1.2.0 (approval 356): just worked out: all of it goes into the log too. The drive's record takes the kept file as it opens, and
                        // that can be before the comparison is done: until 1.1.3 it then had the last version's lines, and nothing of the new ones
                        boolean had = read(kept, head(sum)) != null;
                        List<String> l = lines(kept, path, sum);
                        Log.i(TAG, SAY + l.get(0));
                        for (int i = 1; !had && i < l.size(); i++) Log.i(TAG, SAY + l.get(i));
                    } catch (Throwable e) {
                        Log.w(TAG, SAY + "failed, " + KorErr.of(e));
                    }
                }
            }, "epp-engine");
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
        } catch (Throwable e) {
            // for the record only
        }
    }

    private static String head(String sum) {
        return sum + " " + EngineList.VERSION;
    }

    /** what was kept for this engine, or worked out now and kept */
    static List<String> lines(File kept, String path, String sum) throws IOException {
        String head = head(sum);
        List<String> l = read(kept, head);
        if (l != null) return l;
        l = compare(path, EngineList.K7);
        l.addAll(places(path, EngineList.K7));
        File t = new File(kept.getPath() + ".new");
        FileOutputStream o = new FileOutputStream(t);
        try {
            StringBuilder b = new StringBuilder(head).append('\n');
            for (String s : l) b.append(s).append('\n');
            o.write(b.append("end\n").toString().getBytes("US-ASCII"));
        } finally {
            o.close();
        }
        if (!t.renameTo(kept)) t.delete();
        return l;
    }

    private static List<String> read(File f, String head) {
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "US-ASCII"));
            try {
                if (!head.equals(r.readLine())) return null;
                List<String> l = new ArrayList<String>();
                for (String s; (s = r.readLine()) != null; ) {
                    if (s.equals("end")) return l;
                    l.add(s);
                }
            } finally {
                r.close();
            }
        } catch (IOException e) {
            // none kept
        }
        return null;
    }

    /** the counts, then a line for each function that is not the same; k7: "name size place code constants" each */
    static List<String> compare(String path, String[] k7) throws IOException {
        List<String> l = new ArrayList<String>();
        int same = 0, moved = 0, none = 0, size = 0, code = 0;
        Engine e = new Engine(path);
        try {
            for (String k : k7) {
                String[] w = k.split(" ");
                String[] h = e.of(w[0]);
                if (h == null) {
                    none++;
                    l.add(w[0] + " not there");
                } else if (!h[1].equals(w[1])) {
                    size++;
                    // the same code can be two bytes longer or shorter when it begins in the middle of a word
                    l.add(w[0] + " size " + h[1] + ", K7 " + w[1] + (h[2].equals(w[2]) ? "" : ", begins otherwise in a word"));
                } else if (!h[3].equals(w[3])) {
                    code++;
                    l.add(w[0] + " other code, size " + h[1] + (h[2].equals(w[2]) ? "" : ", begins otherwise in a word"));
                } else if (!h[4].equals(w[4])) moved++;
                else same++;
            }
        } finally {
            e.close();
        }
        l.add(0, "of " + k7.length + " functions same " + (same + moved) + " (constants differ " + moved + ") other size " + size + " other code " + code + " not there " + none);
        return l;
    }

    /** 1.1.2 (approval 338), for the record: the exported functions that begin with CEntityLink's Spawn, and where each of k7's lies in this engine (numbers and names, no code).
     *  1.2.0 (approval 360): and whether the code of each such Spawn is the K7's, by the check numbers: on the V040 it stands under another name */
    static final String SPAWN = "_ZN11CEntityLink5Spawn";

    static List<String> places(String path, String[] k7) throws IOException {
        List<String> l = new ArrayList<String>();
        Engine e = new Engine(path);
        try {
            List<String> n = e.names(SPAWN);
            l.add("names like CEntityLink::Spawn " + n.size());
            String[] k = null;
            for (String s : k7) if (s.startsWith(SPAWN)) k = s.split(" ");
            for (String s : n) {
                String[] h = k == null ? null : e.of(s.substring(0, s.indexOf(' ')));
                l.add(h == null ? s : s + (!h[3].equals(k[3]) ? ", other code than the K7's, check " + h[3]
                        : ", code as the K7's" + (h[4].equals(k[4]) ? "" : ", constants differ")));
            }
            for (String w : k7) {
                String s = w.substring(0, w.indexOf(' '));
                if (e.of(s) != null) l.add(s + " at " + Integer.toHexString(e.place));
            }
        } finally {
            e.close();
        }
        return l;
    }

    /** a 32-bit ARM library's exported functions, by the tables the car's own loader uses */
    static final class Engine {
        private final RandomAccessFile f;
        private final int[][] load;
        private int hash = -1, names = -1, symbols = -1, namesSize;
        /** where the function last found by of() lies */
        int place;

        Engine(String path) throws IOException {
            f = new RandomAccessFile(path, "r");
            boolean ok = false;
            try {
                ByteBuffer h = at(0, 52);
                if (h.getInt(0) != 0x464c457f || h.get(4) != 1 || h.get(5) != 1 || h.getShort(18) != 40) throw new IOException("no 32-bit ARM library");
                int n = h.getShort(44) & 0xffff;
                if (n > 64) throw new IOException("headers");
                ByteBuffer p = at(h.getInt(28), 32 * n);
                load = new int[n][];
                int dyn = -1, dynSize = 0;
                for (int i = 0; i < n; i++) {
                    int type = p.getInt(32 * i), off = p.getInt(32 * i + 4), va = p.getInt(32 * i + 8), size = p.getInt(32 * i + 16);
                    if (type == 1) load[i] = new int[] {va, off, size};
                    if (type == 2) {
                        dyn = off;
                        dynSize = Math.min(size, 4096);
                    }
                }
                if (dyn < 0) throw new IOException("no table");
                ByteBuffer d = at(dyn, dynSize & ~7);
                for (int i = 0; i + 8 <= d.capacity() && d.getInt(i) != 0; i += 8) {
                    if (d.getInt(i) == 4) hash = off(d.getInt(i + 4));
                    if (d.getInt(i) == 5) names = off(d.getInt(i + 4));
                    if (d.getInt(i) == 6) symbols = off(d.getInt(i + 4));
                    if (d.getInt(i) == 10) namesSize = d.getInt(i + 4);
                }
                if (hash < 0 || names < 0 || symbols < 0) throw new IOException("no names");
                ok = true;
            } finally {
                if (!ok) f.close();
            }
        }

        void close() throws IOException {
            f.close();
        }

        private ByteBuffer at(long off, int n) throws IOException {
            byte[] b = new byte[n];
            f.seek(off & 0xffffffffL);
            f.readFully(b);
            return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
        }

        private int off(int va) throws IOException {
            for (int[] l : load) if (l != null && va >= l[0] && va - l[0] < l[2]) return va - l[0] + l[1];
            throw new IOException("address");
        }

        /** "name size N at PLACE" of each function here whose name begins so, 32 at most; the name table is read a piece at a time */
        List<String> names(String begin) throws IOException {
            List<String> l = new ArrayList<String>();
            java.util.HashSet<Integer> at = new java.util.HashSet<Integer>();
            byte[] want = ("\0" + begin).getBytes("US-ASCII");
            final int piece = 65536;
            for (long from = 0; from < (namesSize & 0xffffffffL); from += piece) {
                int n = (int) Math.min(piece + want.length - 1, namesSize - from);
                byte[] b = at(names + from, n).array();
                next: for (int i = 0; i + want.length <= n; i++) {
                    for (int k = 0; k < want.length; k++) if (b[i + k] != want[k]) continue next;
                    at.add((int) from + i + 1);
                }
            }
            if (at.isEmpty()) return l;
            int count = at(hash, 8).getInt(4);
            for (int from = 0; from < count && l.size() < 32; from += 4096) {
                int n = Math.min(4096, count - from);
                ByteBuffer t = at(symbols + 16L * from, 16 * n);
                for (int i = 0; i < n && l.size() < 32; i++) {
                    if (t.getShort(16 * i + 14) == 0 || (t.get(16 * i + 12) & 15) != 2 || !at.contains(t.getInt(16 * i))) continue;
                    ByteBuffer s = at(names + (long) t.getInt(16 * i), (int) Math.min(256, namesSize - (long) t.getInt(16 * i)));
                    int e = 0;
                    while (e < s.capacity() && s.get(e) != 0) e++;
                    l.add(new String(s.array(), 0, e, "US-ASCII") + " size " + t.getInt(16 * i + 8) + " at " + Integer.toHexString(t.getInt(16 * i + 4)));
                }
            }
            return l;
        }

        /** {name, size, place in a word, code, constants}; null: not there */
        String[] of(String name) throws IOException {
            int h = 0;
            for (int i = 0; i < name.length(); i++) {
                h = (h << 4) + name.charAt(i);
                int g = h & 0xf0000000;
                h = (h ^ g >>> 24) & ~g;
            }
            ByteBuffer t = at(hash, 8);
            int buckets = t.getInt(0), chains = t.getInt(4);
            if (buckets <= 0 || chains <= 0) throw new IOException("name table");
            int s = at(hash + 8L + 4L * (h % buckets), 4).getInt(0);
            for (int n = 0; s > 0 && s < chains && n < 4096; n++, s = at(hash + 8L + 4L * buckets + 4L * s, 4).getInt(0)) {
                ByteBuffer y = at(symbols + 16L * s, 16);
                if (y.getShort(14) == 0 || (y.get(12) & 15) != 2) continue; // not defined here, or no function
                byte[] b = new byte[name.length() + 1];
                f.seek(names + (y.getInt(0) & 0xffffffffL));
                f.readFully(b);
                if (b[name.length()] != 0 || !new String(b, 0, name.length(), "US-ASCII").equals(name)) continue;
                int at = y.getInt(4), size = y.getInt(8);
                place = at;
                if ((at & 1) == 0) return new String[] {name, String.valueOf(size), "arm", "-", "-"};
                if (size <= 0 || size > 65536) throw new IOException("size");
                at &= ~1;
                long[] c = check(at(off(at), size), at & 2);
                return new String[] {name, String.valueOf(size), String.valueOf(at & 2), Long.toHexString(c[0]), Long.toHexString(c[1])};
            }
            return null;
        }
    }

    /** the check numbers of Thumb code: without where its calls go, and of the words it reads from behind itself */
    static long[] check(ByteBuffer b, int place) {
        int n = b.capacity() & ~1;
        boolean[] word = new boolean[n + 8];
        CRC32 code = new CRC32(), words = new CRC32();
        for (int i = 0; i < n; ) {
            int h = b.getShort(i) & 0xffff;
            if (word[i]) {
                put(words, h);
                i += 2;
                continue;
            }
            int pc = (i + place + 4 & ~3) - place;
            if (h >> 11 < 0x1d || i + 4 > n) {
                if (h >> 11 == 9) mark(word, pc + (h & 0xff) * 4, 4);
                put(code, h);
                i += 2;
                continue;
            }
            int l = b.getShort(i + 2) & 0xffff;
            if ((h & 0xf800) == 0xf000 && (l & 0xc000) == 0xc000) { // bl, blx
                h = 0xf000;
                l &= 0xd000;
            } else if ((h & 0xf800) == 0xf000 && (l & 0xd000) == 0x9000) { // b.w: a call at the end, unless it stays inside
                int s = h >> 10 & 1, i1 = ~(l >> 13 ^ s) & 1, i2 = ~(l >> 11 ^ s) & 1;
                int to = i + 4 + ((s << 24 | i1 << 23 | i2 << 22 | (h & 0x3ff) << 12 | (l & 0x7ff) << 1) << 7 >> 7);
                if (to < 0 || to >= n) {
                    h = 0xf000;
                    l = 0x9000;
                }
            } else if ((h & 0xff7f) == 0xf85f) mark(word, pc + ((h & 0x80) != 0 ? l & 0xfff : -(l & 0xfff)), 4); // ldr.w
            else if ((h & 0xff3f) == 0xed1f && (l & 0xe00) == 0xa00) // vldr
                mark(word, pc + ((h & 0x80) != 0 ? (l & 0xff) * 4 : -(l & 0xff) * 4), (l & 0x100) != 0 ? 8 : 4);
            put(code, h);
            put(code, l);
            i += 4;
        }
        return new long[] {code.getValue(), words.getValue()};
    }

    private static void mark(boolean[] word, int at, int n) {
        for (int i = at; i < at + n; i++) if (i >= 0 && i < word.length) word[i] = true;
    }

    private static void put(CRC32 c, int h) {
        c.update(h & 255);
        c.update(h >> 8);
    }

    private EngineDiff() {}
}
