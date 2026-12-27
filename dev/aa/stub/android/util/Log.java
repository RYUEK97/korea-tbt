package android.util;

/** Only for compiling; the car has its own. */
public class Log {
    /** the tests read them here when they put a list */
    public static java.util.List<String> lines;

    public static int i(String tag, String text) {
        if (lines != null) lines.add(tag + ": " + text);
        return 0;
    }
}
