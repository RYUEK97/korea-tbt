package epp;

import java.io.File;
import java.io.FileOutputStream;

/**
 * 1.0.99, approval 292: the map engine file's check sum is kept with the file's size, the time it was last written and the car's software version,
 * and the whole file is read again only when one of them differs (9 to 13 s at every start in the car). The helper's library is not written anew
 * when the same bytes are there. Made-up files.
 */
public class M292 {
    private static int bad;

    private static void ck(String what, boolean ok, String got) {
        System.out.println((ok ? "  ok    " : "  WRONG ") + what + "  [" + got + "]");
        if (!ok) bad++;
    }

    private static void write(File f, String s) throws Exception {
        FileOutputStream o = new FileOutputStream(f);
        try {
            o.write(s.getBytes("UTF-8"));
        } finally {
            o.close();
        }
    }

    public static void main(String[] z) throws Exception {
        File d = new File(System.getProperty("eppdir"), "m292");
        d.mkdirs();
        File e = new File(d, "engine.so"), k = new File(d, "epp_engine.sum");
        k.delete();
        write(e, "engine one");
        e.setLastModified(1700000000000L);
        String whole = MapRead.sha256(e), s = MapRead.engineSum(e, k, "V039");
        ck("the first start: the whole file is read, and the sum kept", s.equals(whole) && !MapRead.sumKept && k.length() > 64, s + " " + MapRead.sumKept);
        s = MapRead.engineSum(e, k, "V039");
        ck("the next start, nothing changed: the kept sum", s.equals(whole) && MapRead.sumKept, s + " " + MapRead.sumKept);
        s = MapRead.engineSum(e, k, "V040");
        ck("another software version of the car: read again", s.equals(whole) && !MapRead.sumKept, "" + MapRead.sumKept);
        s = MapRead.engineSum(e, k, "V040");
        ck("  and kept for that one", s.equals(whole) && MapRead.sumKept, "" + MapRead.sumKept);
        write(e, "engine two");
        e.setLastModified(1700000500000L);
        String two = MapRead.sha256(e);
        s = MapRead.engineSum(e, k, "V040");
        ck("the file written anew (same size, another time): read again, the new sum", s.equals(two) && !two.equals(whole) && !MapRead.sumKept, s);
        write(e, "engine three!");
        e.setLastModified(1700000500000L);
        String three = MapRead.sha256(e);
        s = MapRead.engineSum(e, k, "V040");
        ck("another size at the same time: read again", s.equals(three) && !MapRead.sumKept, s);
        s = MapRead.engineSum(e, k, "");
        ck("the car's version is not known: read as before, whatever is kept", s.equals(three) && !MapRead.sumKept, "" + MapRead.sumKept);
        write(k, "1 13 1700000500000 V040\nnot a sum\n");
        s = MapRead.engineSum(e, k, "V040");
        ck("what is kept is no sum: read again, and kept right", s.equals(three) && !MapRead.sumKept && MapRead.engineSum(e, k, "V040").equals(three) && MapRead.sumKept, s);
        write(k, "1 13 1700000500000 V040");
        s = MapRead.engineSum(e, k, "V040");
        ck("  or cut short", s.equals(three) && !MapRead.sumKept, s);
        k.delete();
        k.mkdir();
        s = MapRead.engineSum(e, k, "V040");
        ck("it cannot be kept at all: read every time, as until 1.0.3", s.equals(three) && !MapRead.sumKept && MapRead.engineSum(e, k, "V040").equals(three) && !MapRead.sumKept, s);
        k.delete();
        boolean threw = false;
        try {
            MapRead.engineSum(new File(d, "none.so"), k, "V040");
        } catch (Exception x) {
            threw = true;
        }
        ck("no engine file: the error as before, nothing kept", threw && !k.exists(), "" + threw);
        // the limit that stays: other bytes under the same size, time and version are not seen
        write(e, "engine four!!");
        e.setLastModified(1700000500000L);
        MapRead.engineSum(e, k, "V040");
        write(e, "engine five!!");
        e.setLastModified(1700000500000L);
        s = MapRead.engineSum(e, k, "V040");
        ck("(the limit: other bytes with the very same size, time and version pass for the old ones)", MapRead.sumKept && !s.equals(MapRead.sha256(e)), "" + MapRead.sumKept);

        File lib = new File(d, "libeppmap.so");
        lib.delete();
        String r = MapRead.helper(lib);
        ck("the helper's library is written", r == null && lib.length() > 1000, r + " " + lib.length());
        String sum = MapRead.sha256(lib);
        lib.setLastModified(1600000000000L);
        r = MapRead.helper(lib);
        ck("the same bytes are there: not written again", r == null && lib.lastModified() == 1600000000000L, r + " " + lib.lastModified());
        write(lib, "damaged");
        r = MapRead.helper(lib);
        ck("other bytes there: written anew", r == null && MapRead.sha256(lib).equals(sum), r + "");
        System.out.println(bad == 0 ? "M292 ok" : "PROBLEMS " + bad);
        System.exit(bad == 0 ? 0 : 1);
    }
}
