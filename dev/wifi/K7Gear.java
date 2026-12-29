import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 * 0.4.2 (approval 262): whether the car is in P, for the wireless page: the head unit's own service "com.hkmc.micom.system" says so (getGearPStatus, 1 in P,
 * else 0; seen in the K7 on 2026-12-28 with another package). Only asked, nothing is sent to the car. Asked on a thread of its own: a service that does
 * not answer must not hold the page. A car without the service, or in which it has never said P (its 0 may mean nothing there), counts as not known.
 */
final class K7Gear extends Thread {
    /** an answer counts for this long */
    private static final long FRESH_NS = 5000000000L;
    private static final K7Gear ONE = new K7Gear();
    /** the note that P was seen in this car, kept beside the drives */
    private static File seen;
    private static boolean was;
    private static volatile int value = -1;
    private static volatile long at;

    private K7Gear() {
        setDaemon(true);
    }

    static void begin(File dir) {
        seen = new File(dir, ".gear-p");
        ONE.start();
    }

    /** 1 in P, 0 not in P, -1 not known */
    static int p() {
        int v = value;
        return v < 0 || System.nanoTime() - at > FRESH_NS ? -1 : v;
    }

    /** svc/logs.sh "is it in P": the exit code 11 yes, 10 no, 12 not known */
    static int once(File dir) throws InterruptedException {
        begin(dir);
        for (int i = 0; i < 30 && at == 0; i++) Thread.sleep(100);
        return 11 - (p() < 0 ? -1 : 1 - p());
    }

    @Override public void run() {
        try {
            for (;; Thread.sleep(1000)) {
                int v = ask();
                if (v >= 0 && !was) was = seen.exists();
                if (v == 1 && !was) try {
                    was = true;
                    new FileOutputStream(seen).close();
                } catch (IOException e) {
                    // seen anew the next time
                }
                // one that failed: the answer before it counts until it is too old
                if (v == 0 && !was) v = -1;
                else if (v < 0 && at != 0) continue;
                value = v;
                at = System.nanoTime();
            }
        } catch (InterruptedException e) {
            // ends
        }
    }

    private static int ask() {
        String f = System.getProperty("k7.gear"); // the tests' own
        try {
            if (f != null) {
                FileInputStream in = new FileInputStream(f);
                try {
                    return in.read() - '0';
                } finally {
                    in.close();
                }
            }
            Object b = Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "com.hkmc.micom.system");
            if (b == null) return -1;
            Class<?> binder = Class.forName("android.os.IBinder");
            String d = (String) binder.getMethod("getInterfaceDescriptor").invoke(b);
            Object s = Class.forName(d + "$Stub").getMethod("asInterface", binder).invoke(null, b);
            Object v = Class.forName(d).getMethod("getGearPStatus").invoke(s);
            if (v instanceof Boolean) return (Boolean) v ? 1 : 0;
            return v instanceof Number ? ((Number) v).intValue() == 1 ? 1 : 0 : -1;
        } catch (Throwable e) {
            return -1;
        }
    }
}
