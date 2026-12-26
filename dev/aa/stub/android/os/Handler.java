package android.os;

/** Only for compiling, and for the tests: they run what was posted last. The car has its own. */
public class Handler {
    public static Runnable posted;
    public static long delay;

    public Handler(Looper looper) {}

    public final boolean postDelayed(Runnable r, long ms) {
        posted = r;
        delay = ms;
        return true;
    }
}
