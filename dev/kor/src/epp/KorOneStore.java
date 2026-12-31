package epp;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 * What the CarPlay app reads and writes (approval 91). own: the registered phone, address and name (scripts/phone.sh writes it, 644). set: the
 * switches. now(): the phone that has the wireless CarPlay link, for the settings page.
 */
public final class KorOneStore {
    static String own = System.getProperty("k7.own", "/data/nemesis/epp/tbt-one"), set = System.getProperty("k7.set", "/data/nemesis/epp/settings"),
            boot = System.getProperty("k7.boot", "/proc/sys/kernel/random/boot_id");
    /** the most letters of a phone's name kept */
    static final int NAME = 60;

    static String[] lines(File f) {
        String[] r = {"", "", "", ""};
        try {
            BufferedReader b = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            try {
                String l;
                for (int i = 0; i < 4 && (l = b.readLine()) != null; i++) r[i] = l.trim();
            } finally {
                b.close();
            }
        } catch (IOException e) {
            // none
        }
        return r;
    }

    static boolean address(String a) { return a.matches("([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}"); }

    /** the registered phone's address; "" (every phone may) without one, with a file that is not one, or without the switch tbt_one on */
    public static String own() {
        String a = lines(new File(own))[0];
        // off without a line (approval 278); registering a phone writes it (scripts/phone.sh), an update does for a phone registered before (post.sh)
        return address(a) && on("tbt_one") ? a : "";
    }

    /** a switch; off without a line in the settings file */
    static boolean on(String key) {
        try {
            BufferedReader b = new BufferedReader(new InputStreamReader(new FileInputStream(set), "UTF-8"));
            try {
                for (String l; (l = b.readLine()) != null;) if (l.trim().equals(key + "=1")) return true;
            } finally {
                b.close();
            }
        } catch (IOException e) {
            // nothing chosen: off
        }
        return false;
    }

    /** one line, not too long: NEMESIS writes a value that does not fit a setting into its log, and a name must not get there */
    static String clean(String name) {
        if (name == null) return "";
        String s = name.replaceAll("\\p{Cntrl}", " ").trim();
        return s.codePointCount(0, s.length()) <= NAME ? s : s.substring(0, s.offsetByCodePoints(0, NAME));
    }

    /** the phone that has the link now, for the settings page: boot id, this app's pid, address, name; addr null: none */
    public static void now(File f, int pid, String addr, String name) {
        try {
            if (addr == null || !address(addr)) { f.delete(); return; }
            File t = new File(f.getPath() + ".new");
            FileOutputStream o = new FileOutputStream(t);
            try {
                o.write((lines(new File(boot))[0] + "\n" + pid + "\n" + addr + "\n" + clean(name) + "\n").getBytes("UTF-8"));
            } finally {
                o.close();
            }
            if (!t.renameTo(f)) f.delete();
        } catch (IOException e) {
            f.delete();
        }
    }
}
