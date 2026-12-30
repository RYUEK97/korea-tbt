package epp;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;

/** Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 *  1.7.6, approval 91: the two files between the record fetch page (root, svc K7Logs) and the CarPlay app: "own", the registered phone
 *  (the page writes it, the app reads it), and "now", the phone that has the wireless CarPlay link (the app writes it, the page reads it). */
public final class KorOneStore {
    static String own = System.getProperty("k7.own", "/data/nemesis/epp/tbt-one"), set = System.getProperty("k7.set", "/data/nemesis/epp/settings"),
            boot = System.getProperty("k7.boot", "/proc/sys/kernel/random/boot_id"),
            all = System.getProperty("k7.all", "/data/nemesis/epp/tbt-one-all"), up = System.getProperty("k7.uptime", "/proc/uptime");
    /** 1.8.2 (approval 124): the most s that every phone may */
    static final int ALL_S = 300;

    /** 1.8.2 (approval 124): the 5 minutes after this package was launched from the Manager (svc/logs.sh writes the start of the car and the uptime
     *  they end at): every phone may take the link, so that a new one can reach the page and be registered. A phone that has it keeps it
     *  after that, until its link next comes up: the guard looks only then */
    static boolean open() {
        try {
            String[] a = lines(new File(all));
            if (a[0].isEmpty() || !a[0].equals(lines(new File(boot))[0])) return false;
            String u = lines(new File(up))[0];
            int dot = u.indexOf('.');
            long left = Long.parseLong(a[1]) - Long.parseLong(dot < 0 ? u : u.substring(0, dot));
            return left > 0 && left <= ALL_S;
        } catch (RuntimeException e) {
            return false; // not a number
        }
    }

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

    /** the registered phone's address; "" (every phone may) without one, with a file that is not one, without the switch tbt_one on, or while open() */
    public static String own() {
        return open() ? "" : registered();
    }

    /**
     * 1.0.99 (approval 301): the registered phone's address also while every phone may (open(), the five minutes): for KorOneOffer, which
     * offers CarPlay again to that phone alone. Until 1.0.3 it asked own(), which is empty in those minutes: no offer then (approvals 124, 226)
     */
    static String registered() {
        String a = lines(new File(own))[0];
        // 1.0.1 (approval 278): off without a line; registering a phone writes it (K7Logs.one), the update does for a phone registered before (post.sh)
        return address(a) && on("tbt_one") ? a : "";
    }

    /** 0.3.2 (approval 226): a switch that is off without a line in the settings file */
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

    /** the phone that has the link now, for the page: boot id, this app's pid, address, name; addr null: none */
    public static void now(File f, int pid, String addr, String name) {
        try {
            if (addr == null || !address(addr)) { f.delete(); return; }
            File t = new File(f.getPath() + ".new");
            FileOutputStream o = new FileOutputStream(t);
            try {
                o.write((lines(new File(boot))[0] + "\n" + pid + "\n" + addr + "\n" + (name == null ? "" : name.replaceAll("[\\r\\n]", " ")) + "\n").getBytes("UTF-8"));
            } finally {
                o.close();
            }
            if (!t.renameTo(f)) f.delete();
        } catch (IOException e) {
            f.delete();
        }
    }
}
