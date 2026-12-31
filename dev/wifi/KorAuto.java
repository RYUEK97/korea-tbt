import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package, 2026-12-29 (approval 279); out in 1.1.0 to 1.1.3, back in 1.2.0 (approval 365).
 */

/**
 * Opens the CarPlay or Android Auto screen by itself, once for each connection, when the car's own navigation or the home screen is in front
 * (svc/auto.sh, tbt_auto). It changes no app: it asks the car's services what is connected and sends the word the split home screen's own
 * buttons send. Where one of those services is not there it does nothing.
 *
 *   KorAuto <mark>    until it is stopped; mark is there to find it by. 3: not in this car
 *
 * CarPlay says "active" (4) twice: first when the phone was found, 1.2 to 16 s before its picture is there or without one ever coming (then it
 * gives up after 41 s), again when the session runs, with 2 and 3 in between for 0.4 s or more (K7, 12 links in the system log of 2026-12-28 and
 * 29). Opened at the first one the screen stays empty and the car closes it again, so only the second one counts.
 */
public final class KorAuto {
    /** ms: after the link is there; the camera, a call and so on must be over for as long */
    static final long AFTER = 1000;
    /** ms another screen may be in front before this connection is left alone */
    static final long OTHER = 10000;
    /** ms: a link that is back within this is the same connection */
    static final long AGAIN = 60000;
    /** ms of "active" without a break that count as a session when 2 and 3 were not seen: longer than the 41 s without a session */
    static final long LONG = 45000;
    /** ms for the screen to come before it is asked for again, and how often in all */
    static final long OPENS = 4000;
    static final int TRIES = 3;

    /** what is in front */
    static final int NONE = 0, HOME = 1, PHONE = 2;

    /** one kind of phone link: what was read last, and whether its screen is to be opened */
    static final class Link {
        final boolean carplay;
        private long four = -1, since = -1, lost = -1, clear = -1, last = -1, other, next;
        private boolean seen, done;
        private int tries;
        /** what happened at the last step, for the log; null nothing */
        String note;

        Link(boolean carplay) {
            this.carplay = carplay;
        }

        /** @param raw DiPOManager's connect status, or the Android Auto service's; -1 not known */
        private boolean linked(int raw, long now) {
            if (!carplay) return raw == 6;
            if (raw == 2 || raw == 3) seen = true;
            else if (raw != 4) seen = false;
            if (raw != 4) {
                four = -1;
                return false;
            }
            if (four < 0) four = now;
            return seen || now - four >= LONG;
        }

        /** the link as read now; true while its screen may still have to be opened: then act() */
        boolean read(int raw, long now) {
            note = null;
            boolean was = since >= 0;
            if (!linked(raw, now)) {
                if (was) {
                    since = -1;
                    lost = now;
                    note = "link gone";
                }
                return false;
            }
            if (!was) {
                since = now;
                boolean same = done && lost >= 0 && now - lost < AGAIN;
                note = same ? "link back after " + (now - lost) / 1000 + " s: the same connection" : "link";
                if (!same) {
                    done = false;
                    tries = 0;
                    next = 0;
                    other = 0;
                }
                clear = last = -1;
            }
            return !done;
        }

        /** a link is on its way and the short 2 and 3 must not be missed */
        boolean near() {
            return carplay && since < 0 && (four >= 0 || seen);
        }

        /** @param busy the camera, a call, the start confirmation or a dark screen; or not known @param sending the last word is still on its way
         *  @return true: send the word now */
        boolean act(boolean busy, int front, boolean sending, long now) {
            note = null;
            long gone = last < 0 ? 0 : now - last;
            last = now;
            if (front == PHONE) {
                // the car opens CarPlay's screen itself too early and closes it again: what is there in the first moment does not count
                if (tries == 0 && now - since < AFTER) return false;
                done = true;
                note = tries > 0 ? "opened, " + (now - since) + " ms after the link" : "is open already";
                return false;
            }
            if (busy) {
                clear = -1;
                return false;
            }
            if (clear < 0) {
                clear = now;
                gone = 0;
            }
            if (sending || now < next) return false;
            if (now - since < AFTER || now - clear < AFTER) return false;
            if (front != HOME) {
                other += gone;
                if (other >= OTHER) {
                    done = true;
                    note = "another screen is in front: left alone";
                }
                return false;
            }
            if (tries == TRIES) {
                done = true;
                note = "did not open";
                return false;
            }
            tries++;
            note = "open, try " + tries;
            return true;
        }

        /** the word was delivered */
        void sent(long now) {
            next = now + OPENS;
            last = -1;
        }
    }

    /** what kind of screen an activity is */
    static int front(String pkg, String name) {
        if (pkg == null || name == null) return NONE;
        if (pkg.equals("com.daudio.app.dipo") || pkg.equals("com.google.android.projection.sink")) return PHONE;
        if (pkg.equals("com.mnsoft.navi") || pkg.startsWith("com.android.launcher") || pkg.equals("com.mobis.splitscreen.right")) return HOME;
        return name.equals("kr.drive.home.DriveHome") ? HOME : NONE;
    }

    // ---- the car. Everything by name: this is compiled without its classes

    private static Object context;
    private static final Object[] SERVICE = new Object[3];
    private static final int DIPO = 0, GPM = 1, MODE = 2;

    static Object call(Object o, String name) throws Exception {
        Method m = o.getClass().getMethod(name);
        m.setAccessible(true);
        try {
            return m.invoke(o);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof Exception) throw (Exception) e.getCause();
            throw e;
        }
    }

    private static Object system(String name) throws Exception {
        return Class.forName("android.content.Context").getMethod("getSystemService", String.class).invoke(context, name);
    }

    /** a service of the car as its own interface, whose name the service tells; null not there (yet) */
    private static Object remote(String name) throws Exception {
        Object b = Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, name);
        if (b == null) return null;
        Class<?> binder = Class.forName("android.os.IBinder");
        String of = (String) binder.getMethod("getInterfaceDescriptor").invoke(b);
        if (of == null || of.length() == 0) return null;
        return Class.forName(of + "$Stub").getMethod("asInterface", binder).invoke(null, b);
    }

    private static Object service(int i) throws Exception {
        if (SERVICE[i] == null) SERVICE[i] = i == DIPO ? system("dipo") : remote(i == GPM ? "gpm" : "com.hkmc.micom.mode");
        return SERVICE[i];
    }

    /** a number of one of them, -1 not known */
    private static int number(int i, String name) {
        try {
            Object s = service(i);
            return s == null ? -1 : ((Integer) call(s, name)).intValue();
        } catch (Exception e) {
            fail(i, name, e);
            return -1;
        }
    }

    /** true too when it cannot be told */
    private static boolean unless(String name, boolean good) {
        try {
            Object s = service(MODE);
            return s == null || ((Boolean) call(s, name)).booleanValue() != good;
        } catch (Exception e) {
            fail(MODE, name, e);
            return true;
        }
    }

    private static final java.util.Set<String> SAID = new java.util.HashSet<String>();

    private static void fail(int i, String name, Exception e) {
        SERVICE[i] = null; // asked for anew: its program may have been started again
        if (SAID.add(name)) log(name + ": " + e.getClass().getSimpleName());
    }

    /** what keeps the screen from being opened, null nothing */
    private static String busy() {
        if (unless("isRearViewOn", false)) return "camera";
        if (unless("isCallingStatus", false)) return "call";
        if (unless("isUserClickedAgree", true)) return "start confirmation";
        return unless("isScreenOn", true) ? "screen off" : null;
    }

    private static String top; // the package in front, for the log

    private static int front() {
        try {
            Object am = system("activity");
            List<?> l = (List<?>) am.getClass().getMethod("getRunningTasks", int.class).invoke(am, 1);
            Object t = l.get(0), c = t.getClass().getField("topActivity").get(t);
            top = (String) call(c, "getPackageName");
            return front(top, (String) call(c, "getClassName"));
        } catch (Exception e) {
            if (SAID.add("front")) log("front: " + e.getClass().getSimpleName());
            top = "?";
            return NONE;
        }
    }

    private static volatile boolean sending;
    private static volatile Process am;
    private static long sentAt;

    /** in the way svc/logs.sh sends its messages: the program am, which ends when the word was delivered (right after a start that takes seconds) */
    private static void send(final String action) {
        sending = true;
        sentAt = now();
        Thread t = new Thread() {
            @Override public void run() {
                try {
                    ProcessBuilder b = new ProcessBuilder("am", "broadcast", "-a", action, "-f", "0x10000000");
                    Map<String, String> e = b.environment();
                    e.remove("CLASSPATH");
                    e.remove("NO_ADDR_COMPAT_LAYOUT_FIXUP");
                    Process p = am = b.redirectErrorStream(true).start();
                    p.getOutputStream().close();
                    InputStream in = p.getInputStream();
                    byte[] x = new byte[512];
                    while (in.read(x) >= 0) { }
                    p.waitFor();
                } catch (Exception e) {
                    log("am: " + e.getClass().getSimpleName());
                } finally {
                    sending = false;
                }
            }
        };
        t.setDaemon(true);
        t.start();
    }

    private static Method log;

    static void log(String s) {
        try {
            if (log == null) log = Class.forName("android.util.Log").getMethod("i", String.class, String.class);
            log.invoke(null, "EPP-AUTO", s);
        } catch (Exception e) {
            System.out.println("EPP-AUTO " + s);
        }
    }

    static long now() {
        return System.nanoTime() / 1000000;
    }

    public static void main(String[] a) throws Exception {
        try {
            Class.forName("android.os.Looper").getMethod("prepareMainLooper").invoke(null);
            Class<?> t = Class.forName("android.app.ActivityThread");
            context = call(t.getMethod("systemMain").invoke(null), "getSystemContext");
            Class.forName("com.hkmc.mode.IModeManager").getMethod("isCallingStatus");
        } catch (Throwable e) {
            log("not in this car: " + e.getClass().getSimpleName() + " " + e.getMessage());
            System.exit(3);
        }
        log("ready");
        Link[] links = {new Link(true), new Link(false)};
        String[] names = {"carplay", "android auto"}, words = {"com.hkmc.intent.action.DIPO_CUSTOM_SHORTCUT", "com.hkmc.intent.action.GPM_CUSTOM_SHORTCUT"};
        long aa = 0;
        int gpm = -1;
        Link on = null; // whose word is on its way
        String held = null;
        for (;;) {
            long now = now();
            if (on != null && !sending) {
                on.sent(now);
                on = null;
            }
            if (sending && now - sentAt > 60000 && am != null) am.destroy(); // it can hang: its end is waited for as always
            if (now >= aa) {
                gpm = number(GPM, "getGpmStatus");
                aa = now + 1000;
            }
            boolean open = false;
            for (int i = 0; i < 2; i++) {
                Link l = links[i];
                boolean todo = l.read(i == 0 ? number(DIPO, "getDiPOConnectStatus") : gpm, now);
                if (l.note != null) log(names[i] + ": " + l.note);
                if (!todo) continue;
                open = true;
                String b = busy();
                if (b == null ? held != null : !b.equals(held)) log(names[i] + ": " + (b == null ? "free" : "waits: " + b));
                held = b;
                int f = front();
                if (l.act(b != null, f, on != null, now)) {
                    on = l;
                    send(words[i]);
                }
                if (l.note != null) log(names[i] + ": " + l.note + (f == NONE ? " (" + top + ")" : ""));
            }
            if (!open) held = null;
            Thread.sleep(links[0].near() ? 100 : 500);
        }
    }
}
