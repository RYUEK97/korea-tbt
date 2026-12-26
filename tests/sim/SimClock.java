package epp;
/** the simulated drives' clock (approval 178): run.sh puts it in the place of System.nanoTime() and Thread.sleep() in copies of the program and of
 *  the drives, so that a drive waits for nothing and gives the same result every time. The package itself is built from the sources as they are. */
public final class SimClock {
    private static long nanos = 1000000000000L;

    public static synchronized long nano() {
        return nanos;
    }

    public static synchronized void sleep(long ms) throws InterruptedException {
        nanos += ms * 1000000L;
    }
}
