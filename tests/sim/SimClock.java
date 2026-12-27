package epp;
/** the simulated drives' clock (approval 178): run.sh puts it in the place of System.nanoTime() and Thread.sleep() in copies of the program and of
 *  the drives, so that a drive waits for nothing and gives the same result every time. The package itself is built from the sources as they are.
 *  What was planned for later (approval 214: Handler.postDelayed; 215: the map's answer) runs in sleep() when its time comes, in the order of the times. */
public final class SimClock {
    private static final class Due {
        final long at;
        final Object key;
        final Runnable run;

        Due(long at, Object key, Runnable run) {
            this.at = at;
            this.key = key;
            this.run = run;
        }
    }

    private static final java.util.List<Due> DUE = new java.util.ArrayList<Due>();
    private static long nanos = 1000000000000L;

    public static synchronized long nano() {
        return nanos;
    }

    /** run r ms from now; key: what drop() takes it back by */
    public static synchronized void later(long ms, Object key, Runnable r) {
        DUE.add(new Due(nanos + Math.max(0, ms) * 1000000L, key, r));
    }

    public static synchronized void drop(Object key) {
        for (java.util.Iterator<Due> i = DUE.iterator(); i.hasNext();) if (i.next().key == key) i.remove();
    }

    public static void sleep(long ms) throws InterruptedException {
        long end = nano() + ms * 1000000L;
        for (;;) {
            Due next = null;
            synchronized (SimClock.class) {
                for (Due d : DUE) if (d.at <= end && (next == null || d.at < next.at)) next = d;
                if (next == null) {
                    // a task run meanwhile may have slept itself
                    nanos = Math.max(nanos, end);
                    return;
                }
                DUE.remove(next);
                nanos = Math.max(nanos, next.at);
            }
            next.run.run();
        }
    }
}
