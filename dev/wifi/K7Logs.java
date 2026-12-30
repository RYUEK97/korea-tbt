import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.*;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 * 1.7.2 (approval 66): the drive records of svc/record.sh for the phone, over the car's own hotspot
 * (wireless CarPlay): a page with the drives, newest first, each as a zip, and all that were not fetched yet as one zip. Fetching is read only:
 * nothing but the record folder's log.txt, turns.txt and summary.txt (1.7.2.2: and this program's own log of the windows before) is given out, nothing is deleted or changed there except the list
 * of what was fetched (.got). No password, so it listens on the hotspot's own address only, answers its own network only, and not at
 * all while the car is a client of another Wi-Fi network (a default route through the interface).
 * It runs only while svc/logs.sh keeps a window open: the files "auto" and "launch" in the control folder hold the car's uptime (s) at
 * which each window ends. A zip being sent is finished after that (at most OVER_S longer), then the program ends.
 * Tried in the K7 (7 MB whole, CarPlay undisturbed).
 * 1.7.4 (approvals 83 and 84): the page also deletes drives, one by one or all that were fetched, never the
 * one being written; and takes a new version of this package: the file is checked here (size, every member's CRC, which NEMESIS does not
 * compare, and the package's id), then svc/logs.sh "ask" puts the question on the car's screen and hands it to NEMESIS's install queue on
 * Yes only. Those three are POSTs with a header no other site's page can send without asking first (which is not answered) and with the
 * car's own address as the Host; what is fetched stays read only.
 * 1.7.5.1 (approval 90): the page tells how far a zip it asked for is and when the car has sent it whole (or that
 * it broke off): the page's link carries a number of its own (?t=), and GET /sent?t= answers with that zip's state. Read only.
 * 1.7.6 (approval 91): the page registers the phone that has the wireless CarPlay link as the only one that may
 * keep it, and unregisters it (POST /one/on/<mark>, /one/off, under the same rule as the three above).
 * 1.8.2 (approval 124): the page turns this package's switches on and off (POST /set/<name>/<0|1>, the same rule):
 * the EPP app has no place for them from 4.1.4 on. And for 5 minutes after a launch from the Manager every phone may take the wireless
 * CarPlay link (svc/logs.sh writes it down, epp/KorOneStore reads it): a new phone can reach the page and be registered.
 * 1.8.3 (approvals 127 and 129): the page also sets the guidance as a whole,
 * the distances' unit and the two sizes of projection.carplay-aa (POST /set/<name>/<number>), tells the state of the packages and patches
 * (GET /state, read only, by svc/logs.sh "status"), and turns the system log of svc/syslog.sh on and off, sends and deletes it
 * (GET /syslog.zip, POST /syslog/on, /syslog/off, /syslog/delete, the same rule).
 * Korea TBT 0.0.1 (approvals 133, 135 and 136): the drive records are off until turned on here or in the Manager; the page works without them.
 * The versions and approval numbers above are those of the K7 edition this comes from (NOTICE.md).
 * 0.4.0 (approval 246): one switch (tbt_record), one download (/new.zip) and one button to delete them all (POST /delete-all) for the drive records and
 * the system log; /syslog.zip and the POSTs /syslog/... and /delete-got are gone. 0.4.1 (approval 254): POST /road/... is gone.
 * 1.0.0 (approval 274): the page no longer asks the car for P (0.4.2, approval 262, K7Gear): the windows go by the clock again.
 * K7Logs <port> <record folder> <control folder> [interface] [version] [svc/logs.sh]
 */
public final class K7Logs {
    static final int OVER_S = 600;
    static final String[] FILES = {"log.txt", "turns.txt", "summary.txt"};
    static File dir, ctl, log;
    static String dev;
    static final AtomicInteger sending = new AtomicInteger();
    static volatile long left;
    /** 1.7.3 (approval 80): the installed package's version as svc/logs.sh read it from the Manager's list; "" not known */
    static String ver = "";
    /** 1.7.4 (approval 83): svc/logs.sh, for its "ask"; "" none: no updates taken */
    static String script = "";

    public static void main(String[] a) throws Exception {
        final int port = Integer.parseInt(a[0]);
        dir = new File(a[1]);
        ctl = new File(a[2]);
        log = new File(ctl, "log.txt");
        dev = a.length > 3 ? a[3] : "wlan0";
        ver = a.length > 4 && !"-".equals(a[4]) ? a[4] : "";
        script = a.length > 5 ? a[5] : "";
        clean();
        File state = new File(ctl, "state");
        ExecutorService pool = Executors.newFixedThreadPool(6);
        InetAddress at = null;
        ServerSocket s = null;
        String was = "";
        say("start");
        long ended = 0;
        while (true) {
            long up = uptime(), end = Math.max(until("auto"), until("launch"));
            left = end - up;
            // OVER_S from when it ended here: svc/logs.sh takes the file away as a guidance starts, and until() is 0 then (0.4.2; until 0.4.1 a zip
            // being sent was cut off there, once the car had run for OVER_S)
            long t = System.nanoTime();
            if (left > 0) ended = 0;
            else {
                if (ended == 0) ended = t;
                if (sending.get() == 0 && !updating.get() || t - ended >= OVER_S * 1000000000L) break;
            }
            // window over: no new connections, the zips being sent go on; while the car asks about an update the page still gets its answer
            InetAddress now = left > 0 || updating.get() ? address() : null;
            if (s == null || now == null || !now.equals(at)) { // the hotspot came, went or changed
                if (s != null) { s.close(); s = null; }
                if (now == null) {
                    String why = left <= 0 ? "finishing" : client() ? "client" : "none";
                    if (!why.equals(was)) { write(state, why); say(why.equals("finishing") ? "window over, " + sending.get() + " being sent" : why.equals("client") ? dev + " is a client of another network: closed" : "no address on " + dev); }
                    was = why;
                    at = null;
                    Thread.sleep(1000);
                    continue;
                }
                try {
                    s = new ServerSocket();
                    s.setReuseAddress(true);
                    s.bind(new InetSocketAddress(now, port), 16);
                    s.setSoTimeout(1000);
                } catch (IOException e) {
                    say("bind: " + e);
                    s = null;
                    Thread.sleep(1000);
                    continue;
                }
                at = now;
                was = at.getHostAddress();
                write(state, was);
                say("listening on " + was + ":" + port);
            }
            try {
                final Socket c = s.accept();
                final InetAddress mine = at;
                pool.execute(new Runnable() {
                    public void run() { serve(c, mine); }
                });
            } catch (SocketTimeoutException e) {
                // look at the address and the time again
            } catch (IOException e) {
                say("accept: " + e);
                Thread.sleep(500);
            }
        }
        if (s != null) s.close();
        say("end");
        System.exit(0);
    }

    /** the car's uptime in s: the clock can be set while it runs (2015 after a start) */
    static long uptime() {
        String p = System.getProperty("k7.uptime", "/proc/uptime");
        try {
            String l = first(new File(p));
            int dot = l.indexOf('.'), sp = l.indexOf(' ');
            return Long.parseLong(l.substring(0, dot >= 0 ? dot : sp >= 0 ? sp : l.length()).trim());
        } catch (Exception e) {
            return System.nanoTime() / 1000000000L;
        }
    }

    static long until(String kind) {
        try {
            return Long.parseLong(first(new File(ctl, kind)).trim());
        } catch (Exception e) {
            return 0;
        }
    }

    static String first(File f) throws IOException {
        BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
        try {
            String l = r.readLine();
            return l == null ? "" : l;
        } finally {
            r.close();
        }
    }

    /** the car joined another Wi-Fi network: its default route goes through the interface (the hotspot has none: the car is the gateway) */
    static boolean client() {
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(System.getProperty("k7.route", "/proc/net/route")), "US-ASCII"));
            try {
                for (String l; (l = r.readLine()) != null; ) {
                    String[] p = l.trim().split("\\s+");
                    if (p.length >= 3 && p[0].equals(dev) && p[1].equals("00000000") && !p[2].equals("00000000")) return true;
                }
            } finally {
                r.close();
            }
        } catch (IOException e) {
            // not readable: the address check alone
        }
        return false;
    }

    static short prefix = 24;

    static InetAddress address() {
        try {
            if (client()) return null;
            NetworkInterface n = NetworkInterface.getByName(dev);
            if (n == null) return null;
            for (InterfaceAddress i : n.getInterfaceAddresses())
                if (i.getAddress() instanceof Inet4Address) {
                    short p = i.getNetworkPrefixLength();
                    prefix = p >= 8 && p <= 30 ? p : 24;
                    return i.getAddress();
                }
        } catch (IOException e) {
            // none
        }
        return null;
    }

    /** only the hotspot's own network is answered */
    static boolean near(InetAddress who, InetAddress mine) {
        byte[] a = who.getAddress(), b = mine.getAddress();
        if (a.length != 4 || b.length != 4) return false;
        int x = (a[0] & 255) << 24 | (a[1] & 255) << 16 | (a[2] & 255) << 8 | a[3] & 255, y = (b[0] & 255) << 24 | (b[1] & 255) << 16 | (b[2] & 255) << 8 | b[3] & 255;
        int mask = -1 << (32 - prefix);
        return (x & mask) == (y & mask);
    }

    // ---- 1.7.4 (approval 83): a new version of this package from the phone

    static final String ID = "korea.tbt";
    /** the USB bundle is 12 MB (0.4.0: OpenStreetMap's part of it 9 MB) */
    static final long MAX_UP = 16L << 20, MAX_OUT = 96L << 20;
    static final AtomicBoolean updating = new AtomicBoolean();
    /** what the page shows of the last update: "" none, else "<busy 1|0> <words>" */
    static volatile String news = "";

    static File updateDir() {
        return new File(dir, ".update");
    }

    /** what a cut-off upload or delete left (the ignition went off) */
    static void clean() {
        remove(updateDir());
        File[] l = dir.listFiles();
        if (l != null) for (File f : l) if (f.getName().startsWith(".del-")) remove(f);
    }

    /** a folder with files only, as the recorder's are */
    static boolean remove(File d) {
        File[] l = d.listFiles();
        if (l != null) for (File f : l) f.delete();
        return d.delete() || !d.exists();
    }

    /** whether a guidance runs, from the recorder's .guiding: 0, 1, or -1 when it wrote none in this start of the car (switched off) */
    static int guiding() {
        try {
            String boot = first(new File(System.getProperty("k7.boot", "/proc/sys/kernel/random/boot_id"))).trim();
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(new File(dir, ".guiding")), "US-ASCII"));
            try {
                String b = r.readLine(), g = r.readLine();
                if (boot.length() == 0 || b == null || g == null || !b.trim().equals(boot)) return -1;
                return g.trim().equals("0") ? 0 : 1;
            } finally {
                r.close();
            }
        } catch (IOException e) {
            return -1;
        }
    }

    /** why no update can be taken now, or null */
    static String closed() {
        if (script.length() == 0) return "이 설치에서는 무선 업데이트를 쓸 수 없습니다.";
        int g = guiding();
        if (g > 0) return "길안내 중에는 업데이트할 수 없습니다. 안내가 끝난 뒤 다시 해 주세요.";
        if (g < 0) return "길안내 중인지 확인할 수 없어 업데이트하지 않습니다. 차 시동을 다시 건 뒤 해 주세요.";
        return null;
    }

    /** the [nemesis] values of a descriptor that stand on one line; the first of a key counts, as for NEMESIS */
    static Map<String, String> descriptor(ZipFile z) throws IOException {
        Map<String, String> m = new HashMap<String, String>();
        ZipEntry e = z.getEntry("NEMESIS.data");
        if (e == null) return m;
        BufferedReader r = new BufferedReader(new InputStreamReader(z.getInputStream(e), "UTF-8"));
        try {
            boolean in = false;
            for (String l; (l = r.readLine()) != null; ) {
                l = l.trim();
                if (l.startsWith("[")) in = l.startsWith("[nemesis]");
                int q = l.indexOf('=');
                if (!in || q <= 0 || l.startsWith(";") || l.startsWith("#")) continue;
                String k = l.substring(0, q).trim(), v = l.substring(q + 1).trim();
                if (v.length() > 1 && v.startsWith("\"") && v.endsWith("\"")) v = v.substring(1, v.length() - 1);
                if (!m.containsKey(k)) m.put(k, v);
            }
        } finally {
            r.close();
        }
        return m;
    }

    /** every member unpacks to its size and CRC, no name leaves the folder; "to" gets the member "want" */
    static void check(ZipFile z, String want, File to) throws IOException {
        byte[] buf = new byte[32768];
        long all = 0;
        int n = 0;
        for (Enumeration<? extends ZipEntry> l = z.entries(); l.hasMoreElements(); ) {
            ZipEntry e = l.nextElement();
            String name = e.getName();
            if (++n > 2000 || name.startsWith("/") || name.startsWith("\\") || name.contains("..")) throw new IOException("member " + n);
            if (e.isDirectory()) continue;
            CRC32 c = new CRC32();
            long size = 0;
            InputStream in = z.getInputStream(e);
            FileOutputStream o = name.equals(want) ? new FileOutputStream(to) : null;
            try {
                for (int r; (r = in.read(buf)) > 0; ) {
                    c.update(buf, 0, r);
                    size += r;
                    if ((all += r) > MAX_OUT) throw new IOException("too much inside");
                    if (o != null) o.write(buf, 0, r);
                }
                if (o != null) o.getFD().sync();
            } finally {
                in.close();
                if (o != null) o.close();
            }
            if (size != e.getSize() || c.getValue() != e.getCrc()) throw new IOException("member " + n + " damaged");
        }
        if (n == 0) throw new IOException("empty");
    }

    /** the package inside what the phone sent (the package itself, or the USB bundle around it) and its version, or null when it is not ours */
    static Object[] open(File up) throws IOException {
        ZipFile z = new ZipFile(up);
        try {
            Map<String, String> d = descriptor(z);
            String in = "install".equals(d.get("type")) ? d.get("path") : null;
            if (in == null) {
                check(z, null, null);
                return ID.equals(d.get("id")) ? new Object[] {up, d.get("package-version")} : null;
            }
            if (z.getEntry(in) == null) return null;
            File p = new File(up.getParentFile(), "package.zip");
            check(z, in, p);
            ZipFile y = new ZipFile(p);
            try {
                d = descriptor(y);
                check(y, null, null);
                return ID.equals(d.get("id")) ? new Object[] {p, d.get("package-version")} : null;
            } finally {
                y.close();
            }
        } finally {
            z.close();
        }
    }

    /** takes the file and has the car ask; the answer comes later (GET /update). Returns {status, words} */
    static String[] update(InputStream in, long size) throws IOException {
        String no = closed();
        if (no != null) return new String[] {"409 Conflict", no};
        if (size < 0) return new String[] {"411 Length Required", "파일 크기를 알 수 없습니다."};
        if (size == 0 || size > MAX_UP) return new String[] {"413 Request Entity Too Large", "업데이트 파일이 아닙니다(크기가 맞지 않음)."};
        if (!updating.compareAndSet(false, true)) return new String[] {"409 Conflict", "앞서 올린 업데이트를 처리하는 중입니다."};
        boolean asked = false;
        try {
            remove(updateDir());
            news = "1 파일을 받는 중입니다.";
            if (!updateDir().mkdirs()) return bad("500 Internal Server Error", "차에 파일을 저장하지 못했습니다.");
            if (dir.getUsableSpace() < size * 4) return bad("507 Insufficient Storage", "차의 저장 공간이 모자랍니다.");
            File up = new File(updateDir(), "upload.zip");
            FileOutputStream o = new FileOutputStream(up);
            try {
                byte[] buf = new byte[32768];
                long n = size;
                while (n > 0) {
                    int r = in.read(buf, 0, (int) Math.min(buf.length, n));
                    if (r < 0) throw new IOException("upload ended early, " + n + " bytes missing");
                    o.write(buf, 0, r);
                    n -= r;
                }
                o.getFD().sync();
            } finally {
                o.close();
            }
            final Object[] p;
            try {
                p = open(up);
            } catch (Exception e) { // ZipFile throws more than IOException on a broken file
                say("update: " + e);
                return bad("400 Bad Request", "파일이 손상되었거나 zip 파일이 아닙니다. 다시 받아서 올려 주세요.");
            }
            if (p == null) return bad("400 Bad Request", "이 패키지의 업데이트 파일이 아닙니다.");
            final String v = p[1] == null ? "" : (String) p[1];
            if (!v.matches("[0-9]{1,6}(\\.[0-9]{1,6}){0,7}")) return bad("400 Bad Request", "업데이트 파일의 버전을 읽을 수 없습니다.");
            say("update " + v + " received, " + size + " bytes");
            news = "1 차 화면에 " + v + " 설치를 묻는 창을 띄웠습니다. 차에서 60초 안에 Yes를 눌러 주세요. 설치가 끝나고 다시 시작될 때까지 P단에 두세요.";
            Thread t = new Thread() {
                public void run() { ask((File) p[0], v); }
            };
            t.start();
            asked = true;
            return new String[] {"200 OK", news.substring(2)};
        } catch (IOException e) {
            news = "0 파일을 끝까지 받지 못했습니다. 다시 올려 주세요.";
            throw e;
        } finally {
            if (!asked) {
                remove(updateDir());
                updating.set(false);
            }
        }
    }

    private static String[] bad(String status, String words) {
        news = "0 " + words;
        return new String[] {status, words};
    }

    static void ask(File zip, String v) {
        int rc = -1;
        try {
            Process p = new ProcessBuilder("sh", script, "ask", zip.getPath(), v, ver.length() > 0 ? ver : "?").redirectErrorStream(true).start();
            p.getOutputStream().close();
            InputStream in = p.getInputStream();
            while (in.read() >= 0) { /* it says nothing */ }
            rc = p.waitFor();
        } catch (Exception e) {
            say("update: " + e);
        }
        say("update " + v + ": answer " + rc);
        news = rc == 0 ? "0 " + v + " 설치를 시작했습니다. 설치하는 동안 이 화면은 끊깁니다. 진행 상황은 차 화면에서 보세요. 설치가 끝나고 다시 시작될 때까지 P단에 두세요."
                : rc == 2 ? "0 차에서 No를 눌러 설치하지 않았습니다."
                : rc == 3 ? "0 60초 동안 답이 없어 설치하지 않았습니다. 파일을 다시 올려 주세요."
                : rc == 4 ? "0 길안내가 시작되어 설치하지 않았습니다. 안내가 끝난 뒤 다시 올려 주세요."
                : rc == 7 ? "0 이 파일은 시스템을 직접 고치는 패키지라 무선으로 설치하지 않습니다."
                : "0 설치를 시작하지 못했습니다(" + rc + "). USB로 설치해 주세요.";
        remove(updateDir());
        // the window ended meanwhile: the page, which looks every 2 s, still gets the answer before the program ends
        if (left <= 0) try {
            Thread.sleep(6000);
        } catch (InterruptedException e) {
            // ends now
        }
        updating.set(false);
    }

    // ---- 1.7.4 (approval 84): deleting drives in the car

    /** the drives being sent now: not deleted */
    private static final Map<String, Integer> OUT = new HashMap<String, Integer>();

    private static void out(List<Drive> l, int by) {
        synchronized (OUT) {
            for (Drive d : l) {
                int n = (OUT.containsKey(d.name) ? OUT.get(d.name).intValue() : 0) + by;
                if (n > 0) OUT.put(d.name, Integer.valueOf(n));
                else OUT.remove(d.name);
            }
        }
    }

    /** the drive "one", or null: all of them. Never one being written or sent. How many went; -1 "one" cannot go */
    static synchronized int delete(String one) {
        int n = 0;
        for (Drive d : drives()) {
            if (one != null && !d.name.equals(one)) continue;
            boolean busy = d.keep;
            synchronized (OUT) {
                busy |= OUT.containsKey(d.name);
                // out of the list at once, whatever happens while its files go (clean() takes what stays)
                File f = new File(dir, d.name), t = new File(dir, ".del-" + d.name);
                if (!busy && f.renameTo(t)) {
                    n++;
                    remove(t);
                }
            }
        }
        if (n > 0) {
            gotAdd(new HashMap<String, Long>()); // they leave the list of what was fetched
            say("deleted " + n + " drives");
            note("deleted " + n + " drives");
        }
        return n == 0 && one != null ? -1 : n;
    }

    // ---- 1.7.5.1 (approval 90): how far the zips are that the page asked for

    /** a zip the page asked for with a number of its own */
    static final class Sent {
        /** 1 being sent, 2 sent whole (the phone took it all), 3 broken off */
        volatile int state = 1;
        /** bytes of the drives' files (as they are in the car, before packing) put into the zip so far, and of all of them */
        volatile long done, all;
        int drives;
    }

    /** the last ones by the page's number; a link asked for again (a browser may) counts as the newer one */
    private static final Map<String, Sent> SENT = new LinkedHashMap<String, Sent>() {
        protected boolean removeEldestEntry(Map.Entry<String, Sent> e) { return size() > 16; }
    };

    /** the page's number of a link: "t=<1 to 16 letters and digits>" alone, or null */
    static String token(String query) {
        if (query == null || !query.startsWith("t=")) return null;
        String t = query.substring(2);
        return t.matches("[0-9a-z]{1,16}") ? t : null;
    }

    /** what GET /sent says: "0" not known (not asked for yet), else "<state> <done> <all> <drives>" */
    static String sent(String t) {
        Sent x;
        synchronized (SENT) {
            x = t == null ? null : SENT.get(t);
        }
        return x == null ? "0" : x.state + " " + Math.min(x.done, x.all) + " " + x.all + " " + x.drives;
    }

    // ---- the drives

    static final long GOT_SLACK = 65536L;

    static final class Drive {
        String name;
        long size, lines, when;
        /** keep: not to be deleted, it is being written or may be (1.7.4) */
        boolean got, open, keep;
        int turns = -1;
    }

    static boolean name(String n) {
        if (n.length() == 0 || n.length() > 40) return false;
        for (int i = 0; i < n.length(); i++) {
            char c = n.charAt(i);
            if (!(c >= '0' && c <= '9' || c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c == '-')) return false;
        }
        return true;
    }

    /** what was fetched whole: "name bytes of turns.txt" a line; a drive that grew since counts as not fetched */
    static synchronized Map<String, Long> got() {
        Map<String, Long> m = new HashMap<String, Long>();
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(new File(dir, ".got")), "US-ASCII"));
            try {
                for (String l; (l = r.readLine()) != null; ) {
                    String[] p = l.split(" ");
                    if (p.length == 2 && name(p[0])) m.put(p[0], Long.valueOf(p[1]));
                }
            } finally {
                r.close();
            }
        } catch (Exception e) {
            // none yet
        }
        return m;
    }

    static synchronized void gotAdd(Map<String, Long> sent) {
        Map<String, Long> m = got();
        m.putAll(sent);
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Long> e : m.entrySet()) // drives that left the car (USB, the oldest) leave the list
            if (new File(new File(dir, e.getKey()), "turns.txt").isFile()) b.append(e.getKey()).append(' ').append(e.getValue()).append('\n');
        try {
            File t = new File(dir, ".got.new");
            FileOutputStream o = new FileOutputStream(t);
            o.write(b.toString().getBytes("US-ASCII"));
            o.close();
            if (!t.renameTo(new File(dir, ".got"))) say("got: not renamed");
        } catch (IOException e) {
            say("got: " + e);
        }
    }

    static List<Drive> drives() {
        List<Drive> l = new ArrayList<Drive>();
        File[] ds = dir.listFiles();
        if (ds == null) return l;
        Map<String, Long> g = got();
        String cur = "";
        try {
            cur = new File(first(new File(dir, ".current")).trim()).getName();
        } catch (IOException e) {
            // none being written
        }
        for (File d : ds) {
            File t = new File(d, "turns.txt");
            if (!d.isDirectory() || !name(d.getName()) || !t.isFile()) continue;
            Drive x = new Drive();
            x.name = d.getName();
            x.size = t.length();
            x.when = t.lastModified();
            x.open = x.name.equals(cur);
            Long had = g.get(x.name);
            // 1.7.2.1 (approval 73): fetched also when it grew a little since (GOT_SLACK at most): a fetch of the
            // drive being written puts its own lines there (EPP-LOGS "sent", "window closed"), and until 1.7.2 that made it new again
            x.got = had != null && had.longValue() + GOT_SLACK >= x.size;
            try {
                BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(new File(d, "summary.txt")), "US-ASCII"));
                try {
                    for (String s; (s = r.readLine()) != null; ) if (s.startsWith("turns ")) x.turns = Integer.parseInt(s.substring(6).trim());
                } finally {
                    r.close();
                }
            } catch (Exception e) {
                // an older record has none
            }
            l.add(x);
        }
        Collections.sort(l, new Comparator<Drive>() {
            public int compare(Drive a, Drive b) { return a.when != b.when ? (a.when > b.when ? -1 : 1) : b.name.compareTo(a.name); }
        });
        // the one being written is the recorder's note .current; without a note that names a folder, the one written last (as svc/record.sh newest)
        boolean noted = cur.length() > 0 && new File(dir, cur).isDirectory();
        // 0.0.1 (approval 135): an empty note: the recorder is off and writes none
        File note = new File(dir, ".current");
        boolean none = note.isFile() && note.length() == 0;
        for (Drive d : l) d.keep = noted ? d.open : !none && d == l.get(0);
        return l;
    }

    /** the drives as a zip, <name>/log.txt and so on as on the USB stick, packed while it is sent; each file as long as it was at the start */
    static Map<String, Long> zip(OutputStream to, List<Drive> ds, File windows, List<File> sys, Sent tell) throws IOException {
        ZipOutputStream z = new ZipOutputStream(to);
        Map<String, Long> sent = new HashMap<String, Long>();
        byte[] buf = new byte[32768];
        for (Drive d : ds) {
            for (String f : FILES) {
                File file = new File(new File(dir, d.name), f);
                if (file.isFile()) add(z, d.name + "/" + f, file, f.equals("turns.txt") ? d.size : file.length(), buf, tell);
            }
            sent.put(d.name, Long.valueOf(d.size));
        }
        // 1.7.2.2 (approval 76): the log of the windows before this one, by the name it has on the USB stick
        if (windows != null && windows.isFile()) add(z, "wifi-log.txt", windows, windows.length(), buf, tell);
        for (File f : sys) sysAdd(z, f, buf, tell);
        z.finish();
        z.flush();
        return sent;
    }

    /** what zip() will put in, in bytes as the files are now (one being written can have grown a little by the time it is read) */
    static long size(List<Drive> ds, File windows) {
        long n = windows != null && windows.isFile() ? windows.length() : 0;
        for (Drive d : ds)
            for (String f : FILES) {
                File file = new File(new File(dir, d.name), f);
                if (file.isFile()) n += f.equals("turns.txt") ? d.size : file.length();
            }
        return n;
    }

    private static void add(ZipOutputStream z, String name, File file, long n, byte[] buf, Sent tell) throws IOException {
        ZipEntry e = new ZipEntry(name);
        e.setTime(file.lastModified());
        z.putNextEntry(e);
        InputStream in = new FileInputStream(file);
        try {
            while (n > 0) {
                int r = in.read(buf, 0, (int) Math.min(buf.length, n));
                if (r <= 0) break;
                z.write(buf, 0, r);
                n -= r;
                if (tell != null) tell.done += r;
            }
        } finally {
            in.close();
        }
        z.closeEntry();
    }

    static void serve(Socket c, InetAddress mine) {
        String who = c.getInetAddress().getHostAddress(), what = "";
        boolean counted = false;
        List<Drive> going = null;
        Sent tell = null;
        try {
            c.setSoTimeout(15000);
            if (!near(c.getInetAddress(), mine)) { say(who + " not of the hotspot: refused"); return; }
            InputStream in = new BufferedInputStream(c.getInputStream());
            String first = line(in);
            if (first == null || first.length() == 0) return; // a browser opens spare ones
            Map<String, String> hs = new HashMap<String, String>();
            for (int i = 0; i < 100; i++) {
                String h = line(in);
                if (h == null || h.length() == 0) break;
                int k = h.indexOf(':');
                if (k > 0) hs.put(h.substring(0, k).trim().toLowerCase(Locale.US), h.substring(k + 1).trim());
            }
            String[] p = first.split(" ");
            boolean head = p[0].equals("HEAD");
            String path = p.length > 1 ? p[1] : "", query = null;
            int q = path.indexOf('?');
            if (q >= 0) {
                query = path.substring(q + 1);
                path = path.substring(0, q);
            }
            if (p[0].equals("POST") && (path.equals("/update") || path.equals("/delete-all") || path.startsWith("/delete/") || path.equals("/one/off") || path.startsWith("/one/on/") || path.startsWith("/set/"))) {
                post(c, in, who, path, hs, mine);
                return;
            }
            if (!head && !p[0].equals("GET")) { send(c, "405 Method Not Allowed", "text/plain", new byte[0], false); return; }
            List<Drive> all = drives(), pick = null;
            List<File> sys = new ArrayList<File>();
            String file = null;
            if (path.equals("/")) {
                say(who + " GET /");
                send(c, "200 OK", "text/html; charset=utf-8", page(all).getBytes("UTF-8"), head);
                return;
            } else if (path.equals("/update")) {
                send(c, "200 OK", "text/plain; charset=utf-8", news.getBytes("UTF-8"), head);
                return;
            } else if (path.equals("/sent")) { // 1.7.5.1 (approval 90); asked every second, so not into the log
                send(c, "200 OK", "text/plain; charset=utf-8", sent(token(query)).getBytes("US-ASCII"), head);
                return;
            } else if (path.equals("/state")) { // 1.8.3 (approval 129)
                send(c, "200 OK", "text/plain; charset=utf-8", state().getBytes("UTF-8"), head);
                return;
            } else if (path.equals("/new.zip")) {
                pick = new ArrayList<Drive>();
                for (Drive d : all) if (!d.got) pick.add(d);
                // 0.4.0 (approval 246): the system log's files come with them, all there are; or alone
                sys = sysFiles();
                file = !pick.isEmpty() ? "Korea-TBT-new-" + pick.size() + "-" + pick.get(0).name + ".zip"
                        : sys.isEmpty() ? null : "Korea-TBT-syslog-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date()) + ".zip";
            } else if (path.startsWith("/d/") && path.endsWith(".zip") && name(path.substring(3, path.length() - 4))) {
                for (Drive d : all) if (d.name.equals(path.substring(3, path.length() - 4))) pick = Collections.singletonList(d);
                file = pick == null ? null : "Korea-TBT-" + pick.get(0).name + ".zip";
            }
            if (file == null) { send(c, "404 Not Found", "text/plain", new byte[0], head); return; }
            what = file;
            long t = System.nanoTime(), bytes = 0;
            for (Drive d : pick) bytes += d.size;
            OutputStream o = zipHead(c, file);
            if (head) { o.flush(); end(c); return; }
            sending.incrementAndGet();
            counted = true;
            out(pick, 1);
            going = pick;
            File windows = path.equals("/new.zip") ? new File(dir, ".wifi-log.txt") : null;
            tell = tell(c, token(query), size(pick, windows) + sysSize(sys), pick.size());
            say(who + " " + what + " started, " + pick.size() + " drives " + bytes + " bytes" + (sys.isEmpty() ? "" : ", system log " + sys.size() + " files " + sysSize(sys) + " bytes"));
            c.setSoTimeout(60000);
            Map<String, Long> sent = zip(new BufferedOutputStream(o, 32768), pick, windows, sys, tell);
            end(c);
            gotAdd(sent);
            if (tell != null) tell.state = 2; // after the list of what was fetched: the page reads it anew on this
            say(who + " " + what + " sent in " + (System.nanoTime() - t) / 1000000 + " ms");
            note("sent " + pick.size() + " drives " + bytes + " bytes in " + (System.nanoTime() - t) / 1000000 + " ms");
        } catch (IOException e) {
            if (what.length() > 0) { say(who + " " + what + " broken off: " + e); note("broken off"); }
        } finally {
            if (tell != null && tell.state == 1) tell.state = 3;
            if (going != null) out(going, -1);
            if (counted) sending.decrementAndGet();
            try { c.close(); } catch (IOException e) { /* closed */ }
        }
    }

    private static OutputStream zipHead(Socket c, String file) throws IOException {
        OutputStream o = c.getOutputStream();
        o.write(("HTTP/1.1 200 OK\r\nContent-Type: application/zip\r\nContent-Disposition: attachment; filename=\"" + file + "\""
                + "\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n").getBytes("US-ASCII"));
        return o;
    }

    /** notes a zip the page asked for by its number, or null without one */
    private static Sent tell(Socket c, String tok, long all, int files) throws IOException {
        if (tok == null) return null;
        Sent x = new Sent();
        x.all = all;
        x.drives = files;
        // little kept waiting in the car: what was put into the zip is then nearly what the phone has, and "sent whole" (end() waits
        // 15 s at most for the phone) cannot come while much is still on its way
        c.setSendBufferSize(65536);
        synchronized (SENT) {
            SENT.remove(tok); // asked for again: the newest of the list
            SENT.put(tok, x);
        }
        return x;
    }

    /** 1.7.4: what changes something in the car. Only from this page: another site's page cannot send the header x-k7 (a browser asks first,
     *  with OPTIONS, which is refused), and a name that was made to lead to the car's address (DNS) is not the Host expected */
    static void post(Socket c, InputStream in, String who, String path, Map<String, String> hs, InetAddress mine) throws IOException {
        String host = mine.getHostAddress() + ":" + c.getLocalPort(), from = hs.get("origin");
        String type = "text/plain; charset=utf-8";
        if (!host.equals(hs.get("host")) || !"1".equals(hs.get("x-k7")) || from != null && !from.equals("http://" + host)) {
            say(who + " POST " + (path.startsWith("/one/") ? "/one" : path.replaceAll("[^0-9A-Za-z/-]", "?")) + " not from this page: refused"); // 1.7.6: not the phone's mark
            send(c, "403 Forbidden", type, "이 화면에서만 할 수 있습니다.".getBytes("UTF-8"), false);
            return;
        }
        String[] r;
        if (path.equals("/update")) {
            long n = -1;
            try {
                n = Long.parseLong(hs.get("content-length"));
            } catch (NumberFormatException e) {
                // none
            }
            r = update(in, n);
        } else if (path.startsWith("/one/")) {
            r = one(path.equals("/one/off") ? null : path.substring(8));
            path = "/one";
        } else if (path.startsWith("/set/")) {
            r = set(path.substring(5));
            if (r[0].startsWith("404")) path = "/set";
        } else if (path.equals("/delete-all")) {
            int n = delete(null), logs = sysDelete();
            r = new String[] {"200 OK", "주행 기록 " + n + "개와 시스템 로그 파일 " + logs + "개를 지웠습니다."};
        } else {
            String one = path.substring(8);
            int n = !name(one) ? -1 : delete(one);
            r = n < 0 ? new String[] {"409 Conflict", "기록 중이거나 받는 중인 기록, 또는 이미 없는 기록이라 지우지 못했습니다."} : new String[] {"200 OK", "기록 " + n + "개를 지웠습니다."};
        }
        say(who + " POST " + (path.equals("/update") || path.equals("/one") || path.equals("/delete-all") || path.startsWith("/set") ? path : "/delete") + ": " + r[0].substring(0, 3));
        send(c, r[0], type, r[1].getBytes("UTF-8"), false);
    }

    // ---- 1.7.6 (approval 91): only the registered phone keeps the wireless CarPlay link (epp/KorOne in the CarPlay app does the work).
    // OWN: the registered phone, address and name, written here and read by the app. NOW: the phone that has the link, written by the app
    // (boot id, its pid, address, name). The page shows names only; a press names the phone by mark(), never by its address, and counts
    // only while that phone still has the link. Nothing of this goes into a log.

    static final String OWN = System.getProperty("k7.own", "/data/nemesis/epp/tbt-one"), NOW = System.getProperty("k7.now", "/data/data/com.daudio.app.dipo/files/tbt-now");

    static String[] four(String f) {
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

    /** address and name of the phone that has the wireless CarPlay link now, as the CarPlay app wrote them; null none (or the app that wrote it is gone) */
    static String[] phone() {
        String[] n = four(NOW);
        if (n[2].length() != 17 || !n[0].equals(four(System.getProperty("k7.boot", "/proc/sys/kernel/random/boot_id"))[0]) || !n[1].matches("[0-9]+") || !new File("/proc/" + n[1]).exists()) return null;
        return new String[] {n[2], n[3].length() > 0 ? n[3] : "이름 모름"};
    }

    /** what the page sends back instead of the address */
    static String mark(String a) {
        try {
            byte[] d = java.security.MessageDigest.getInstance("SHA-256").digest(a.toUpperCase(Locale.US).getBytes("US-ASCII"));
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 8; i++) b.append(String.format("%02x", d[i] & 255));
            return b.toString();
        } catch (Exception e) {
            return "";
        }
    }

    static synchronized String[] one(String want) throws IOException {
        File f = new File(OWN), t = new File(OWN + ".new");
        if (want == null) {
            if (f.exists() && !f.delete()) return new String[] {"500 Internal Server Error", "해제하지 못했습니다."};
            return new String[] {"200 OK", "해제했습니다. 이제 모든 폰이 카플레이에 붙을 수 있습니다."};
        }
        String[] p = phone();
        if (p == null || !mark(p[0]).equals(want)) return new String[] {"409 Conflict", "그 사이 카플레이에 연결된 폰이 바뀌었습니다. 화면을 새로 고쳐 주세요."};
        FileOutputStream o = new FileOutputStream(t);
        try {
            o.write((p[0] + "\n" + p[1] + "\n").getBytes("UTF-8"));
        } finally {
            o.close();
        }
        // 1.0.1 (approval 278): the switch is off until a phone is registered. First the switch: when it cannot be saved nothing is registered
        if (!"1".equals(setting("tbt_one")) && !put("tbt_one", 1, "")[0].startsWith("200")) { t.delete(); return new String[] {"500 Internal Server Error", "등록하지 못했습니다."}; }
        if (!t.setReadable(true, false) || !t.renameTo(f)) { t.delete(); return new String[] {"500 Internal Server Error", "등록하지 못했습니다."}; } // logs.sh has umask 077; the CarPlay app must read it
        return new String[] {"200 OK", p[1] + "만 카플레이에 붙게 했습니다."};
    }

    static String onePart() {
        String[] p = phone(), o = four(OWN);
        boolean reg = o[0].length() == 17, same = reg && p != null && o[0].equalsIgnoreCase(p[0]);
        StringBuilder b = new StringBuilder("<div id=o><p><b>내 폰만 카플레이</b></p><p class=s>");
        if (reg) b.append("등록된 폰: ").append(esc(o[1])).append("1".equals(setting("tbt_one")) ? "" : " (아래 스위치가 꺼져 있어 모든 폰이 붙을 수 있음)").append("<br>");
        else b.append("등록된 폰이 없습니다. 모든 폰이 카플레이에 붙을 수 있습니다.<br>");
        long all = allPhones();
        if (reg && all > 0) b.append("지금은 등록하지 않은 폰도 붙을 수 있습니다(약 ").append((all + 59) / 60).append("분 동안). 새 폰을 연결한 뒤 이 화면에서 등록해 주세요.<br>");
        b.append(p == null ? "지금 무선 카플레이에 연결된 폰이 없습니다." : "지금 연결된 폰: " + esc(p[1])).append("</p>");
        if (p != null && !same) b.append("<button class=w onclick=\"one('on/").append(mark(p[0])).append("')\">이 폰만 카플레이 허용</button>");
        if (reg) b.append("<button class=w onclick=\"one('off')\">등록 해제</button>");
        return b.append("</div>").toString();
    }

    /** 1.8.2 (approval 124): s left of the 5 minutes after a launch from the Manager in which every phone may take the link, as epp/KorOneStore
     *  counts them (the start of the car, the uptime they end at); 0 none */
    static long allPhones() {
        String[] a = four(System.getProperty("k7.all", "/data/nemesis/epp/tbt-one-all"));
        if (a[0].length() == 0 || !a[0].equals(four(System.getProperty("k7.boot", "/proc/sys/kernel/random/boot_id"))[0]) || !a[1].matches("[0-9]{1,12}")) return 0;
        long s = Long.parseLong(a[1]) - uptime();
        return s > 0 && s <= 300 ? s : 0;
    }

    // ---- 1.8.2 (approval 124): this package's switches. The file is EPP's own, one <key>=<number> a line, read by the patched apps when they
    // start, by svc/record.sh when it starts, tbt_one and tbt_offer at every link. All but the drive
    // records, tbt_offer and (1.0.1, approvals 278, 279) tbt_one and tbt_auto are on without a line, off with 0.
    // 1.8.3 (approval 127): tbt, the guidance as a whole, and the choices below. The page in NEMESIS Manager (scripts/settings.sh) has the same.

    static final String SET = System.getProperty("k7.set", "/data/nemesis/epp/settings");
    /** key, name, what it does, what the page says before it is turned off ("" nothing more); "0": off without a line in the file */
    static final String[][] SWITCHES = {
        {"tbt", "길안내 표시", "카플레이와 안드로이드 오토의 길안내를 계기판과 HUD에 보여 줍니다.", "계기판과 HUD에 순정 내비의 안내만 나오게 됩니다."},
        {"tbt_lane_words", "차로를 글자로 보여 주기", "카플레이의 차로 안내를 도로 이름과 번갈아 글자로 보여 줍니다. 계기판이 차로 화살표를 그리는 차에서는 꺼도 됩니다.", ""},
        {"tbt_auto", "폰 프로젝션 자동 전환", "폰이 연결되면 안드로이드 오토나 카플레이 화면을 자동으로 엽니다. 순정 내비나 홈 화면이 떠 있을 때만, 연결마다 한 번 바뀝니다.", "", "0"},
        {"tbt_one", "내 폰만 카플레이", "등록한 폰만 무선 카플레이에 붙습니다. 등록한 폰이 없으면 모든 폰이 붙습니다. 폰을 등록하면 저절로 켜집니다.", "모든 폰이 카플레이에 붙을 수 있게 됩니다.", "0"},
        {"tbt_offer", "카플레이 다시 연결 요청", "등록한 폰이 무선으로 연결됐는데 45초가 지나도 카플레이 화면이 안 뜨면 한 번 더 연결을 요청합니다(최대 2번).", "", "0"},
        {"tbt_map", "차 지도의 교차로 모양", "차 지도에서 읽은 옆길, 지하차도, 고가를 안내 그림에 보여 줍니다.", ""},
        {"tbt_osm", "고가와 지하차도 보충 지도", "차 지도를 읽을 수 없는 차에서, 또는 차 지도의 답이 없는 갈림길에서만 OpenStreetMap 지도로 고가와 지하차도 그림을 고릅니다. 지도 자료 © OpenStreetMap 기여자.", ""},
        {"tbt_angle", "회전 각도 보내기 (AR HUD용)", "회전 그림이 떠 있는 동안 도는 각도를 나침반 값으로 보냅니다. 계기판 나침반이 이상하면 끄세요.", ""},
        {"tbt_record", "문제 기록", "문제를 찾을 때만 켜세요. 끌 때까지 주행 기록(지나간 도로 이름과 차 위치, 재시동한 뒤부터)과 시스템 로그(개인정보를 가림, 바로)를 차 안에 남깁니다.", "", "0"}};

    /** as the apps and the recorder read it: only its own word against the default counts */
    static boolean isOn(String[] w) {
        String v = setting(w[0]);
        return w.length > 4 ? "1".equals(v) : !"0".equals(v);
    }

    /** when a change counts */
    static String counts(String key) {
        return key.equals("tbt_one") || key.equals("tbt_offer") ? "다음 연결부터" : "차 시동을 다시 건 뒤부터";
    }

    /** 1.8.3 (approval 127): a setting with choices; in the file it is the number of the one chosen */
    static final class Choice {
        final String key, name, what;
        final String[] all;
        int now;

        Choice(String key, String name, String what, String[] all, int std) {
            this.key = key;
            this.name = name;
            this.what = what;
            this.all = all;
            now = std;
            String v = setting(key);
            if (v.matches("[0-9]{1,3}") && Integer.parseInt(v) < all.length) now = Integer.parseInt(v);
        }
    }

    static final String LISTS = System.getProperty("k7.lists", "/data/nemesis/epp/switches");

    static List<Choice> choices() {
        List<Choice> l = new ArrayList<Choice>();
        l.add(new Choice("tbt_offset", "거리 보정", "계기판과 HUD에 나오는 남은 거리와 막대에 더하거나 뺍니다. 그림이 바뀌는 때는 그대로입니다.",
                new String[] {"끔", "-20 m", "-10 m", "+10 m", "+20 m"}, 0)); // epp/KorSet.SHIFTS
        // the sizes are projection.carplay-aa's, which writes down its choices when it is installed; not there without that file
        for (String[] w : new String[][] {{"carplay_scale", "카플레이 화면 크기"}, {"aa_scale", "안드로이드 오토 화면 크기"}}) {
            String of = value(new File(LISTS, w[0]).getPath(), "choices"), std = value(new File(LISTS, w[0]).getPath(), "default");
            String[] all = of.split("\\|");
            if (of.length() == 0 || all.length < 2 || all.length > 32) continue;
            int d = std.matches("[0-9]{1,2}") ? Integer.parseInt(std) : 0;
            l.add(new Choice(w[0], w[1], "글자와 단추의 크기입니다.", all, d < all.length ? d : 0));
        }
        return l;
    }

    /** "<name>/<number>" of the switches (0 or 1) and the choices */
    static synchronized String[] set(String what) {
        for (String[] w : SWITCHES) {
            boolean on = what.equals(w[0] + "/1");
            if (!on && !what.equals(w[0] + "/0")) continue;
            String[] r = put(w[0], on ? 1 : 0, w[1] + ": " + (on ? "켰습니다. " : "껐습니다. "));
            if (w[0].equals("tbt_auto") && r[0].startsWith("200")) return new String[] {r[0], w[1] + ": " + (on ? "켰습니다. " : "껐습니다. ") + auto(on)};
            return w[0].equals("tbt_record") && r[0].startsWith("200") ? new String[] {r[0], syslog(on)} : r;
        }
        for (Choice h : choices())
            for (int i = 0; i < h.all.length; i++)
                if (what.equals(h.key + "/" + i)) return put(h.key, i, h.name + ": " + h.all[i] + ". ");
        return new String[] {"404 Not Found", "없는 설정입니다."};
    }

    /** the file read again, that line alone changed, put in place whole and readable for the apps */
    private static String[] put(String key, int number, String done) {
        File f = new File(SET), t = new File(SET + ".k7logs");
        try {
            // bytes as they are (ISO-8859-1): the other lines are not ours. A file that is there but cannot be read is left alone (throws)
            StringBuilder b = new StringBuilder();
            if (f.exists()) {
                BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "ISO-8859-1"));
                try {
                    for (String l; (l = r.readLine()) != null; ) if (!l.startsWith(key + "=")) b.append(l).append('\n');
                } finally {
                    r.close();
                }
            }
            b.append(key).append('=').append(number).append('\n');
            FileOutputStream o = new FileOutputStream(t);
            try {
                o.write(b.toString().getBytes("ISO-8859-1"));
                o.getFD().sync();
            } finally {
                o.close();
            }
            // logs.sh has umask 077: without this every app would read none of the switches
            if (!t.setReadable(true, false) || !t.renameTo(f)) throw new IOException("not put in place");
        } catch (IOException e) {
            t.delete();
            say("set: " + e);
            return new String[] {"500 Internal Server Error", "저장하지 못했습니다."};
        }
        return new String[] {"200 OK", done + counts(key) + " 적용됩니다."};
    }

    static String switchPart() {
        StringBuilder b = new StringBuilder("<div id=w><p><b>설정</b></p><p class=s>저장된 값입니다. 폰 프로젝션 자동 전환은 바로, 내 폰만 카플레이는 다음 연결부터, 나머지는 차 시동을 다시 건 뒤부터 적용됩니다. 차의 NEMESIS Manager에서도 바꿀 수 있습니다.</p><ul>");
        for (String[] w : SWITCHES) {
            boolean on = isOn(w);
            b.append("<li><span>").append(w[1]).append(on ? "<span class='t f'>켜짐</span>" : "<span class=t>꺼짐</span>").append("<br><span class=s>").append(w[2]).append("</span></span>")
                    .append("<button onclick=\"sw('").append(w[0]).append(on ? "/0','" : "/1','").append(w[1]).append(on ? " 스위치를 끌까요? " + w[3] : " 스위치를 켤까요?").append("')\">")
                    .append(on ? "끄기" : "켜기").append("</button></li>");
        }
        for (Choice h : choices()) {
            b.append("<li><span>").append(h.name).append("<br><span class=s>").append(h.what).append("</span></span><select data-v=").append(h.now)
                    .append(" onchange=\"ch(this,'").append(h.key).append("','").append(h.name).append("')\">");
            for (int i = 0; i < h.all.length; i++)
                b.append("<option value=").append(i).append(i == h.now ? " selected>" : ">").append(esc(h.all[i])).append("</option>");
            b.append("</select></li>");
        }
        return b.append("</ul></div>").toString();
    }

    // ---- 1.8.3 (approval 129): the state, read only, and the system log (svc/syslog.sh writes it, in a folder of its own)

    /** what a script of the package prints, ended after s seconds; {null} when it could not be run or did not end. [1]: its end number */
    static String[] run(int s, String... cmd) {
        try {
            final Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            p.getOutputStream().close();
            final boolean[] over = {false};
            Timer t = new Timer(true);
            t.schedule(new TimerTask() {
                public void run() { over[0] = true; p.destroy(); }
            }, s * 1000L);
            StringBuilder b = new StringBuilder();
            try {
                BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
                for (String l; (l = r.readLine()) != null && b.length() < 65536; ) b.append(l).append('\n');
                r.close();
                int rc = p.waitFor();
                return over[0] ? new String[] {null, "-1"} : new String[] {b.toString(), "" + rc};
            } finally {
                t.cancel();
            }
        } catch (Exception e) {
            say("run: " + e);
            return new String[] {null, "-1"};
        }
    }

    /** state() and syslog() wait for the car's programs: a lock of their own, or the page and its log would wait with them */
    private static final java.util.concurrent.locks.ReentrantLock BUSY = new java.util.concurrent.locks.ReentrantLock();
    private static String stateWas;
    private static long stateAt;

    static final String[][] PACKAGES = {{ID, "Korea TBT"}, {"projection.carplay-aa", "무선 카플레이·안드로이드 오토"}, {"wireless.projection", "무선 기능"},
            {"projection.wifi-recovery", "와이파이 뒤 연결 복구"}};
    /** what this package patches (its NEMESIS.data) */
    static final String[][] PATCHES = {{"/system/app/HKMC_DiPO.odex", "카플레이 앱"}, {"/system/app/Iap2ServerApp.odex", "아이폰 연결 앱"},
            {"/system/app/HKMC_GPM.odex", "안드로이드 오토 앱"},
            {"/system/app/HKMC_Navi_ExSL.odex", "순정 내비 앱"}, {"/system/lib/libautoreceiver_infobank.so", "안드로이드 오토 안내 수신"},
            {"/system/lib/libiap2session.so", "카플레이 차로 정보"}};

    /** the lines the page shows; asked again within 5 s: the same */
    static String state() {
        if (!BUSY.tryLock()) return "앞의 일을 하는 중입니다. 잠시 뒤 화면을 새로 고쳐 주세요.";
        try {
            return stateNow();
        } finally {
            BUSY.unlock();
        }
    }

    private static String stateNow() {
        long t = System.nanoTime() / 1000000L;
        if (stateWas != null && t - stateAt < 5000) return stateWas;
        String out = script.length() == 0 ? null : run(15, "sh", script, "status")[0];
        if (out == null || !out.endsWith("end\n")) return "상태를 읽지 못했습니다.";
        Map<String, String> m = new HashMap<String, String>();
        for (String l : out.split("\n")) {
            String[] p = l.split(" ");
            if (p.length == 3) m.put(p[0] + " " + p[1], p[2]);
            else if (p.length == 2) m.put(p[0], p[1]);
        }
        StringBuilder b = new StringBuilder();
        String safe = m.get("safe");
        b.append("NEMESIS 안전 모드: ").append(safe == null ? "알 수 없음" : safe.equals("0") ? "아님"
                : (safe.equals("1") ? "켜져 있음" : safe.equals("2") ? "부팅이 되풀이되어 이번 시동에 켜짐" : "화면이 되풀이해 종료되어 이번 시동에 켜짐") + " (앱 수정이 모두 빠져 있습니다)").append('\n');
        for (String[] w : PACKAGES) {
            String v = m.get("pkg " + w[0]);
            b.append(w[1]).append(": ").append(v == null ? "설치 안 됨" : v).append('\n');
        }
        for (String[] w : PATCHES) {
            String v = m.get("lp " + w[0]);
            b.append(w[1]).append(" 수정: ").append(v == null ? "없음" : v.equals("mounted") || v.equals("farmed") ? "적용됨" : v.equals("unmounted") ? "적용 안 됨" : v).append('\n');
        }
        stateAt = System.nanoTime() / 1000000L;
        return stateWas = b.toString().trim();
    }

    static final File SYS = new File(System.getProperty("k7.sys", "/data/nemesis/tbt-syslog"));

    static List<File> sysFiles() {
        List<File> l = new ArrayList<File>();
        File[] fs = SYS.listFiles();
        if (fs != null) for (File f : fs) if (f.getName().matches("kor-[0-9]+\\.log(\\.gz)?") && f.isFile() && f.length() > 0
                && !(f.getName().endsWith(".gz") && new File(f.getPath().substring(0, f.getPath().length() - 3)).exists())) l.add(f); // still being packed
        Collections.sort(l);
        return l;
    }

    static long sysSize(List<File> l) {
        long n = 0;
        for (File f : l) n += f.length();
        return n;
    }

    /** as long as it is when its turn comes; one that svc/syslog.sh packed or dropped meanwhile: its packed one, or none */
    private static void sysAdd(ZipOutputStream z, File f, byte[] buf, Sent tell) throws IOException {
        if (!f.isFile()) f = new File(f.getPath() + ".gz");
        try {
            add(z, "syslog/" + f.getName(), f, f.length(), buf, tell);
        } catch (FileNotFoundException e) {
            // gone just now
        }
    }

    /** the one being written too: svc/syslog.sh begins a new one within 10 s */
    static int sysDelete() {
        int n = 0;
        for (File f : sysFiles()) if (f.delete()) n++;
        // 0.4.1 (approval 261): those the page does not list too, an empty one just begun and one being packed; sys-* are K7 TBT 1.8.3's, not masked: never sent
        File[] old = SYS.listFiles();
        if (old != null) for (File f : old) if (f.getName().startsWith("kor-") || f.getName().startsWith("sys-")) f.delete();
        return n;
    }

    /** 1.0.1 (approval 279): svc/auto.sh starts or ends at once */
    private static String auto(boolean on) {
        String rc = "-1";
        BUSY.lock();
        try {
            if (script.length() > 0) rc = run(20, "sh", new File(new File(script).getParentFile(), "auto.sh").getPath(), on ? "on" : "off")[1];
        } finally {
            BUSY.unlock();
        }
        say("auto " + (on ? "on: " : "off: ") + rc);
        return rc.equals("0") ? "바로 적용됩니다." : "차 시동을 다시 건 뒤부터 적용됩니다.";
    }

    /** the switch has just been saved: the system log goes by it at once, the drive record from the next start on. What the page says */
    private static String syslog(boolean on) {
        String later = " 주행 기록은 차 시동을 다시 건 뒤부터 " + (on ? "남깁니다." : "남기지 않습니다."), rc = "-1";
        BUSY.lock();
        try {
            if (script.length() > 0) rc = run(20, "sh", new File(new File(script).getParentFile(), "syslog.sh").getPath(), on ? "on" : "off")[1];
        } finally {
            BUSY.unlock();
        }
        say("syslog " + (on ? "on: " : "off: ") + rc);
        if (!on) return "문제 기록: 껐습니다. " + (rc.equals("0") ? "" : "시스템 로그는 차 시동을 다시 걸면 꺼집니다.") + later + " 남긴 파일은 그대로 있습니다.";
        return "문제 기록: 켰습니다. " + (rc.equals("0") ? "시스템 로그를 남기기 시작했습니다." : why(rc)) + (rc.equals("4") ? "" : later);
    }

    private static String why(String rc) {
        return rc.equals("4") ? "차의 저장 공간이 모자라 주행 기록과 시스템 로그를 남기지 않습니다. 200 MB가 비어 있을 때 차 시동을 다시 걸면 남깁니다."
                : rc.equals("3") ? "개인정보 가리기가 이 차에서 되지 않아 시스템 로그는 남기지 않습니다." : "시스템 로그를 켜지 못했습니다. 차 시동을 다시 걸면 다시 켭니다.";
    }

    /** the records' part of the page: whether they are on, and the system log. The drives stand above it */
    static String sysPart() {
        List<File> l = sysFiles();
        boolean on = "1".equals(setting("tbt_record"));
        String no = value(new File(SYS, ".why"));
        StringBuilder b = new StringBuilder("<div id=x><p><b>상태</b></p><p class=s id=st style='white-space:pre-line'>읽는 중입니다</p></div>");
        b.append("<div id=y><p><b>문제 기록</b>").append(on ? "<span class='t f'>켜짐</span>" : "<span class=t>꺼짐</span>")
                .append("</p><p class=s>문제를 찾을 때만 위 설정에서 켜세요. 끌 때까지 주행 기록(150 MB까지)과 시스템 로그(50 MB까지)를 차 안에 남깁니다. 시스템 로그는 기기 주소, 폰 이름, 전화번호, 위치, 도로 이름을 가린 뒤 저장하지만 빠진 것이 있을 수 있으니 공개된 곳이나 GitHub에 올리지 마세요.</p>");
        if (on && no.length() > 0) b.append("<p class=s>").append(why(no)).append("</p>");
        // 0.4.2 (approval 263): it filled up while a drive was written; a full disk may leave the note empty
        File full = new File(dir, ".why");
        if (on && full.isFile() && !value(full).equals("4")) b.append("<p class=s>차의 저장 공간이 꽉 차 주행 기록을 멈췄습니다. 그 전까지의 기록은 그대로 있습니다. 자리를 비운 뒤 차 시동을 다시 걸면 다시 남깁니다.</p>");
        // 0.4.1 (approval 257): the drive record looks for itself (svc/record.sh)
        if (on && !no.equals("4") && value(new File(dir, ".why")).equals("4")) b.append("<p class=s>차의 저장 공간이 모자라 주행 기록을 남기지 않습니다. 200 MB가 비어 있을 때 차 시동을 다시 걸면 남깁니다.</p>");
        return b.append("<p class=s>").append(l.isEmpty() ? "남긴 시스템 로그가 없습니다." : "시스템 로그 " + l.size() + "개, " + mb(sysSize(l)) + ". 기록 받기에 함께 들어 있습니다.").append("</p></div>").toString();
    }

    /** a small file's one line, "" without it */
    private static String value(File f) {
        try {
            return first(f).trim();
        } catch (IOException e) {
            return "";
        }
    }

    static String line(InputStream in) throws IOException {
        StringBuilder b = new StringBuilder();
        int c;
        while ((c = in.read()) >= 0 && c != '\n') {
            if (c != '\r') b.append((char) c);
            if (b.length() > 8192) throw new IOException("line too long");
        }
        return c < 0 && b.length() == 0 ? null : b.toString();
    }

    static void send(Socket c, String status, String type, byte[] body, boolean head) throws IOException {
        OutputStream o = c.getOutputStream();
        o.write(("HTTP/1.1 " + status + "\r\nContent-Type: " + type + "\r\nContent-Length: " + body.length
                + "\r\nCache-Control: no-store\r\nX-Frame-Options: DENY\r\nConnection: close\r\n\r\n").getBytes("US-ASCII"));
        if (!head) o.write(body);
        o.flush();
        end(c);
    }

    static void end(Socket c) throws IOException {
        c.shutdownOutput();
        try {
            c.setSoTimeout(15000);
            while (c.getInputStream().read() >= 0) { /* until the phone has it all */ }
        } catch (SocketTimeoutException e) {
            // it keeps its end open
        }
    }

    static String mb(long bytes) {
        long t = (bytes * 10 + 524288) / 1048576;
        return t / 10 + "." + t % 10 + " MB";
    }

    /** "20260102-030405" as "01-02 03:04"; another name as it is */
    static String shown(String n) {
        if (n.length() >= 15 && n.charAt(8) == '-') {
            boolean digits = true;
            for (int i = 0; i < 15; i++) if (i != 8 && !Character.isDigit(n.charAt(i))) digits = false;
            if (digits) return n.substring(4, 6) + "-" + n.substring(6, 8) + " " + n.substring(9, 11) + ":" + n.substring(11, 13) + n.substring(15);
        }
        return n;
    }

    /**
     * 1.7.3 (approval 80): one line for the page: the package's version, and whether the map is read (epp/MapRead in
     * the navigation app) or why not. From the map helper's own last line about itself in this start of the car, which the recorder
     * (svc/record.sh) keeps in .map-state beside the drives: "ready ..." (with a part that is off), "stopped: <why>", "off by switch".
     * Without one: the switch as the settings file has it, else not started yet (the helper starts with the first guidance). Read only.
     */
    static String status() {
        String v = ver.length() > 0 && ver.matches("[0-9A-Za-z._-]{1,24}") ? ver : "\uc54c \uc218 \uc5c6\uc74c";
        return "\ud328\ud0a4\uc9c0 " + v + " \u00b7 \uc9c0\ub3c4 \uc77d\uae30 " + map();
    }

    static String setting(String key) {
        return value(SET, key);
    }

    /** the first line of a key in a file of key=value lines, "" without one */
    static String value(String file, String key) {
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            try {
                for (String l; (l = r.readLine()) != null;) if (l.startsWith(key + "=")) return l.substring(key.length() + 1).trim();
            } finally {
                r.close();
            }
        } catch (Exception e) {
            // no file: nothing chosen
        }
        return "";
    }

    static String map() {
        String st = null;
        // 1.0.99 (approval 302): the car's own map is not read, and the package's map of the forks goes on (the file's third line, "osm alone")
        boolean osm = false;
        try {
            String boot = first(new File(System.getProperty("k7.boot", "/proc/sys/kernel/random/boot_id")));
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(new File(dir, ".map-state")), "UTF-8"));
            try {
                String b = r.readLine(), l = r.readLine(), o = r.readLine();
                if (b != null && l != null && boot != null && b.trim().equals(boot.trim()) && b.trim().length() > 0) {
                    st = l.trim();
                    osm = o != null && o.trim().equals("osm alone");
                }
            } finally {
                r.close();
            }
        } catch (Exception e) {
            // none kept in this start of the car
        }
        String again = " \uc774 \ud654\uba74\uc5d0\uc11c \ucc28 \uc9c0\ub3c4 \uc2a4\uc704\uce58\ub97c \ub044\uace0 \uc2dc\ub3d9\uc744 \ub2e4\uc2dc \uac74 \ub4a4, \ucf1c\uace0 \ud55c \ubc88 \ub354 \uac78\uba74 \ub2e4\uc2dc \uc2dc\ub3c4\ud569\ub2c8\ub2e4";
        if (st == null) {
            if ("0".equals(setting("tbt_map"))) return "\uaebc\uc9d0 (\uc2a4\uc704\uce58\ub85c \ub054)";
            return "\uc544\uc9c1 \uc2dc\uc791 \uc804 (\uc774\ubc88 \uc2dc\ub3d9\uc758 \uccab \uc548\ub0b4 \ub54c \uc2dc\uc791)";
        }
        if (st.startsWith("ready")) {
            String off = (st.contains("enlarged pictures off") ? ", \ud655\ub300 \uadf8\ub9bc" : "") + (st.contains("lane reads off") ? ", \ucc28\ub85c" : "")
                    + (st.contains("place reads off") ? ", \uc704\uce58" : "")
                    + (st.contains("road kinds off") ? ", \ub3c4\ub85c \uc885\ub958" : "") + (st.contains("road names off") ? ", \ub3c4\ub85c \uc774\ub984" : "") // 0.3.0 (approvals 207, 219)
                    + (st.contains("side street reads off") ? ", \uc606\uae38" : ""); // 1.0.99 (approval 302): until 1.0.3 this one was left out
            return "\ucf1c\uc9d0" + (off.length() > 0 ? " (" + off.substring(2) + " \uc77d\uae30\ub294 \uaebc\uc9d0: \uc804\uc5d0 \uadf8 \uc77d\uae30 \uc911 \ub0b4\ube44 \uc571\uc774 \uc885\ub8cc\ub428)" : "");
        }
        if (st.startsWith("off by switch")) return "\uaebc\uc9d0 (\uc2a4\uc704\uce58\ub85c \ub054)";
        if (st.startsWith("stopped: ")) return stopped(st.substring(9), again) + (osm ? " \u00b7 \uace0\uac00\uc640 \uc9c0\ud558\ucc28\ub3c4 \ubcf4\ucda9 \uc9c0\ub3c4\ub294 \uc0ac\uc6a9 \uc911" : "");
        return esc(st);
    }

    private static final String[][] STOPPED = {
            {"map engine not read", "\ucc28\uc758 \uc9c0\ub3c4 \uc5d4\uc9c4 \ud30c\uc77c\uc744 \uc77d\uc9c0 \ubabb\ud568"}, // 차의 지도 엔진 파일을 읽지 못함
            {"map engine's place not read", "\ucc28\uc758 \uc9c0\ub3c4 \uc5d4\uc9c4 \uc790\ub9ac\ub97c \uc54c\uc544\ub0b4\uc9c0 \ubabb\ud568"}, // 차의 지도 엔진 자리를 알아내지 못함
            {"helper damaged", "\uc9c0\ub3c4 \ub3c4\uc6b0\ubbf8 \ud30c\uc77c\uc774 \uc190\uc0c1\ub428"}, // 지도 도우미 파일이 손상됨
            {"helper not written", "\uc9c0\ub3c4 \ub3c4\uc6b0\ubbf8 \ud30c\uc77c\uc744 \uc800\uc7a5\ud558\uc9c0 \ubabb\ud568"}, // 지도 도우미 파일을 저장하지 못함
            {"helper not loaded", "\uc9c0\ub3c4 \ub3c4\uc6b0\ubbf8\ub97c \ubd88\ub7ec\uc624\uc9c0 \ubabb\ud568"}, // 지도 도우미를 불러오지 못함
            {"no state file", "\uc9c0\ub3c4 \uc0c1\ud0dc \ud30c\uc77c\uc744 \uc5f4\uc9c0 \ubabb\ud568"}, // 지도 상태 파일을 열지 못함
            {"error ", "\uc9c0\ub3c4 \uc77d\uae30\uc5d0\uc11c \uc624\ub958\uac00 \ub0a8"}, // 지도 읽기에서 오류가 남
    };

    /** the words for "stopped: <why>" */
    private static String stopped(String why, String again) {
        if (why.startsWith("the app died")) return "\uaebc\uc9d0 (\uc21c\uc815 \ub0b4\ube44 \uc571\uc774 \uc9c0\ub3c4 \uc870\ud68c " + (why.contains("twice") ? "\ub4a4 \ub450 \ubc88" : "\uc911\uc5d0")
                + " \uc885\ub8cc\ub418\uc5b4 " + (why.contains("twice") ? "\ub2e4\uc74c \uc2dc\ub3d9\uae4c\uc9c0 \uaebc \ub460" : "\uaebc \ub460." + again) + ")"; // 0.4.1 (approval 256)
        if (why.startsWith("error ") && why.endsWith("in a row")) return "\uaebc\uc9d0 (\uc870\ud68c \uc624\ub958\uac00 3\ubc88 \uc774\uc5b4\uc838 \ub2e4\uc74c \uc2dc\ub3d9\uae4c\uc9c0 \uaebc \ub460)";
        if (why.startsWith("other map engine")) return "\uaebc\uc9d0 (\ucc28\uc758 \uc9c0\ub3c4 \uc5d4\uc9c4\uc774 \ub2e4\ub978 \ubc84\uc804)";
        if (why.startsWith("map engine not loaded")) return "\uaebc\uc9d0 (\ucc28\uc758 \uc9c0\ub3c4 \uc5d4\uc9c4\uc774 \uc62c\ub77c\uc624\uc9c0 \uc54a\uc74c, \ub2e4\uc74c \uc2dc\ub3d9\uae4c\uc9c0)";
        // 1.1.0 (approval 321): the rest of what epp/MapRead can say; until then in its own English words, with where it went wrong (that is in the record)
        for (String[] w : STOPPED) if (why.startsWith(w[0])) return "\uaebc\uc9d0 (" + w[1] + ", \ub2e4\uc74c \uc2dc\ub3d9\uae4c\uc9c0)";
        return "\uaebc\uc9d0 (" + esc(why) + ")";
    }

    static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    static String page(List<Drive> all) {
        int fresh = 0, may = 0, lost = 0; // may, lost: what can be deleted, and of that what was not fetched yet
        long bytes = 0;
        for (Drive d : all) {
            if (!d.got) { fresh++; bytes += d.size; }
            if (!d.keep) { may++; if (!d.got) lost++; }
        }
        List<File> sys = sysFiles();
        String log = "시스템 로그 " + mb(sysSize(sys));
        long m = Math.max(1, (left + 59) / 60);
        StringBuilder b = new StringBuilder("<!doctype html><html lang=ko><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'>"
                + "<title>Korea TBT</title><style>:root{color-scheme:light dark}body{font:17px -apple-system,sans-serif;margin:28px 18px;line-height:1.5}"
                + "h1{font-size:24px;margin:0 0 4px}p{margin:6px 0}.s{opacity:.65;font-size:15px}"
                + "a.b{display:block;margin:22px 0;padding:16px;border-radius:12px;background:#0a5fd0;color:#fff;text-align:center;text-decoration:none;font-weight:600}"
                + "a.b.n{background:#8884}ul{list-style:none;padding:0;margin:18px 0}li{padding:12px 0;border-top:1px solid #8884;display:flex;justify-content:space-between;align-items:center;gap:12px}"
                + "li a{padding:8px 14px;border-radius:10px;border:1px solid #0a5fd0;color:#0a5fd0;text-decoration:none;white-space:nowrap}"
                + ".t{font-size:13px;border-radius:6px;padding:1px 7px;margin-left:6px;background:#8883}.t.f{background:#0a5fd0;color:#fff}"
                + "button{font:inherit;padding:8px 14px;border-radius:10px;border:1px solid #c33;color:#c33;background:none;white-space:nowrap}li div{display:flex;gap:8px}"
                + "button.w{display:block;width:100%;padding:12px;margin:0 0 18px}#u,#o,#w,#x,#y,#r{border-top:1px solid #8884;margin-top:22px;padding-top:8px}#u button,#o button,#w button,#r button{border-color:#0a5fd0;color:#0a5fd0;margin-top:10px}"
                + "#w li button{margin-top:0}#r li button{margin-top:0}input{font:inherit;padding:8px;border-radius:10px;border:1px solid #8888;width:100%;box-sizing:border-box}select{font:inherit;padding:8px;border-radius:10px;max-width:45%}"
                + "#k{display:none;position:fixed;left:0;right:0;top:0;z-index:9;padding:14px 18px;padding-top:max(14px,env(safe-area-inset-top));background:#0a5fd0;color:#fff;box-shadow:0 2px 10px #0006}"
                + "#k.ok{background:#1a7f37}#k.bad{background:#c33}#k b{display:block;font-size:24px}#k span{font-size:15px}#k i{display:block;height:6px;border-radius:3px;background:#fff;margin-top:8px;width:0}</style><div id=k></div>"
                + "<h1>Korea TBT</h1><p class=s>약 ").append(m).append("분 뒤 닫힙니다. 받는 중인 파일은 끝까지 받습니다.</p><p class=s>").append(status()).append("</p>");
        b.append("<div id=l>"); // 1.7.5.1 (approval 90): this part is read anew when a zip was sent whole
        if (all.isEmpty()) b.append("<p>차 안에 주행 기록이 없습니다.</p>");
        if (fresh > 0) b.append("<a class=b href='/new.zip' onclick='dl(this)'>안 받은 기록 모두 받기 (").append(fresh).append("개, ").append(mb(bytes)).append(sys.isEmpty() ? "" : " + " + log).append(")</a>");
        else if (!sys.isEmpty()) b.append("<a class=b href='/new.zip' onclick='dl(this)'>").append(log).append(" 받기</a>");
        else if (!all.isEmpty()) b.append("<a class='b n'>안 받은 기록이 없습니다</a>");
        b.append("<ul>");
        for (Drive d : all) {
            b.append("<li><span>").append(shown(d.name)).append(d.open ? "<span class=t>기록 중</span>" : "").append(d.got ? "<span class=t>받음</span>" : "<span class='t f'>새 기록</span>")
                    .append("<br><span class=s>").append(mb(d.size)).append(d.turns >= 0 ? " · 안내 " + d.turns + "개" : "").append("</span></span>")
                    .append("<div><a href='/d/").append(d.name).append(".zip' onclick='dl(this)'>받기</a>")
                    .append(d.keep ? "" : "<button onclick=\"del('" + d.name + "','" + shown(d.name) + "'," + d.got + ")\">삭제</button>").append("</div></li>");
        }
        b.append("</ul>");
        if (may > 0 || !sys.isEmpty()) b.append("<button class=w onclick='delAll(").append(lost).append(")'>기록 모두 지우기 (주행 ").append(may).append("개, ").append(log).append(")</button>");
        b.append("</div>");
        b.append(onePart());
        b.append(switchPart());
        b.append(sysPart());
        String no = closed();
        b.append("<div id=u><p><b>업데이트 올리기</b></p>");
        if (no != null && !updating.get()) b.append("<p class=s>").append(no).append("</p>");
        else b.append("<p class=s>이 패키지의 새 버전 zip 파일(USB용 파일 그대로)을 고르면, 차 화면에서 Yes를 눌러야 설치됩니다. 주차한 상태에서 하고, 설치가 끝나고 다시 시작될 때까지 P단에 두세요.</p>"
                + "<input type=file id=f accept='.zip,application/zip'><button class=w id=go onclick=up()>올리기</button>");
        b.append("<p id=m></p></div>").append(SCRIPT);
        b.append("<p class=s>받아도 차 안의 기록은 지워지지 않습니다. 지운 기록은 되살릴 수 없습니다. 기록에는 지나간 길과 차 위치가 들어 있으니 공개된 곳에 올리지 마세요.</p></html>");
        return b.toString();
    }

    /** 1.7.4: the page's deleting and updating. post(): the header x-k7 (see post above); say(): words of ours, as text */
    static final String SCRIPT = "<script>"
            + "function $(i){return document.getElementById(i)}function say(t){$('m').textContent=t}"
            + "function post(u,b,ok,bad,pr){var x=new XMLHttpRequest();x.open('POST',u);x.setRequestHeader('x-k7','1');if(pr)x.upload.onprogress=pr;"
            + "x.onload=function(){(x.status==200?ok:bad)(x.responseText)};x.onerror=function(){bad('차와 연결이 끊겼습니다. 화면을 새로 고쳐 주세요.')};x.send(b)}"
            + "function gone(t){alert(t);location.reload()}"
            + "function del(n,s,g){if(confirm(s+' 기록을 차에서 지울까요? '+(g?'':'아직 받지 않은 기록입니다. ')+'지우면 되살릴 수 없습니다.'))post('/delete/'+n,null,gone,gone)}"
            + "function delAll(n){if(confirm('주행 기록과 시스템 로그를 차에서 모두 지울까요? '+(n?'아직 받지 않은 주행 기록이 '+n+'개 있습니다. ':'')+'지우면 되살릴 수 없습니다.'))post('/delete-all',null,gone,gone)}"
            + "function one(w){if(confirm(w=='off'?'등록을 해제할까요? 모든 폰이 카플레이에 붙을 수 있게 됩니다.':'지금 연결된 폰만 카플레이에 붙게 할까요? 다른 폰은 음악과 통화만 됩니다.'))post('/one/'+w,null,gone,gone)}"
            + "function sw(w,q){if(confirm(q))post('/set/'+w,null,gone,gone)}"
            // 1.8.3 (approvals 127, 129)
            + "function ch(s,k,n){if(confirm(n+': '+s.options[s.selectedIndex].text+'. 바꿀까요?'))post('/set/'+k+'/'+s.value,null,gone,gone);else s.value=s.getAttribute('data-v')}"
            + "(function(){var x=new XMLHttpRequest();x.open('GET','/state');x.timeout=25000;x.onload=function(){$('st').textContent=x.status==200?x.responseText:'상태를 읽지 못했습니다.'};"
            + "x.onerror=x.ontimeout=function(){$('st').textContent='상태를 읽지 못했습니다.'};x.send()})();"
            + "function busy(b){if($('go'))$('go').disabled=$('f').disabled=b}"
            + "function up(){var f=$('f').files[0];if(!f){say('먼저 파일을 골라 주세요.');return}if(f.size>" + MAX_UP + "){say('업데이트 파일이 아닙니다(너무 큼).');return}"
            + "busy(true);say('올리는 중');post('/update',f,function(t){say(t);poll(0)},function(t){say(t);busy(false)},"
            + "function(e){if(e.lengthComputable)say('올리는 중 '+Math.floor(e.loaded*100/e.total)+'%')})}"
            + "function poll(k){setTimeout(function(){var x=new XMLHttpRequest();x.open('GET','/update');x.timeout=5000;"
            + "x.onload=function(){var t=x.responseText;if(t.length<3)return;say(t.substring(2));if(t.charAt(0)=='1')poll(0);else busy(false)};"
            + "x.onerror=x.ontimeout=function(){if(k<3)poll(k+1);else say('차와 연결이 끊겼습니다. 차 화면을 확인해 주세요.')};x.send()},2000)}"
            // 1.7.5.1 (approval 90): a link to a zip gets a number of this page's own, and /sent is asked about it every second.
            // "broken off" counts after 3 s only: a browser may drop its first request and ask again by its download list
            + "var N=0;function bar(c,h,s,w){var k=$('k');k.className=c;k.style.display='block';k.textContent='';var b=document.createElement('b');b.textContent=h;k.appendChild(b);"
            + "if(s){var e=document.createElement('span');e.textContent=s;k.appendChild(e)}if(w>=0){var i=document.createElement('i');i.style.width=w+'%';k.appendChild(i)}"
            + "k.onclick=c?function(){k.style.display='none'}:null}"
            + "function mb(n){return (Math.round(n/104857.6)/10).toFixed(1)+' MB'}"
            + "function dl(a){var t=Math.random().toString(36).slice(2,12)||'0';a.href=a.pathname+'?t='+t;N++;bar('','받기를 시작합니다','',-1);watch(t,N,0,0,0)}"
            + "function fresh(){var x=new XMLHttpRequest();x.open('GET','/');x.timeout=5000;x.onload=function(){try{var d=new DOMParser().parseFromString(x.responseText,'text/html').getElementById('l');"
            + "if(d)$('l').innerHTML=d.innerHTML}catch(e){}};x.send()}"
            + "function watch(t,n,fail,br,idle){setTimeout(function(){if(n!=N)return;var x=new XMLHttpRequest();x.open('GET','/sent?t='+t);x.timeout=5000;"
            + "x.onload=function(){if(n!=N)return;var p=x.responseText.split(' '),s=p[0];"
            + "if(x.status!=200||s=='0'){if(idle<120){if(idle==5)bar('','받기를 기다리는 중입니다','Safari가 물으면 다운로드를 눌러 주세요.',-1);watch(t,n,0,br,idle+1)}else $('k').style.display='none';return}"
            + "var q=p[2]>0?Math.min(100,Math.floor(p[1]*100/p[2])):0;"
            + "if(s=='1'){bar('','보내는 중 '+q+'%',mb(+p[1])+' / '+mb(+p[2])+' (압축 전 크기)',q);watch(t,n,0,0,idle)}"
            + "else if(s=='2'){bar('ok','전송 완료','차가 '+(+p[3]?'주행 기록 '+p[3]+'개':'시스템 로그')+'('+mb(+p[2])+')를 끝까지 보냈습니다. 아이폰에 저장됐는지는 Safari의 다운로드 목록에서 확인해 주세요. 누르면 닫힙니다.',-1);fresh()}"
            + "else{if(br>=2)bar('bad','전송이 끊겼습니다','다시 받아 주세요. 누르면 닫힙니다.',-1);if(br<30)watch(t,n,0,br+1,idle)}};"
            + "x.onerror=x.ontimeout=function(){if(n!=N)return;if(fail<3)watch(t,n,fail+1,br,idle);"
            + "else bar('bad','차와 연결이 끊겼습니다','전송이 끝났는지 확인하지 못했습니다. Safari의 다운로드 목록에서 확인해 주세요. 누르면 닫힙니다.',-1)};x.send()},1000)}"
            + "</script>";

    static void write(File f, String s) {
        try {
            FileOutputStream o = new FileOutputStream(f);
            o.write((s + "\n").getBytes("US-ASCII"));
            o.close();
        } catch (IOException e) {
            say("state: " + e);
        }
    }

    /** into the car's log under the tag the recorder keeps (numbers only); nothing on a host */
    static void note(String s) {
        try {
            Class.forName("android.util.Log").getMethod("i", String.class, String.class).invoke(null, "EPP-LOGS", s);
        } catch (Throwable e) {
            // not on Android
        }
    }

    static synchronized void say(String s) {
        try {
            FileOutputStream o = new FileOutputStream(log, true);
            o.write((new java.text.SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(new Date()) + " " + s + "\n").getBytes("UTF-8"));
            o.close();
        } catch (IOException e) {
            // goes on without it
        }
    }
}
