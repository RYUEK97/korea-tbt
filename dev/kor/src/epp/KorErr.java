package epp;

import android.util.Log;

import java.util.HashSet;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for Korea TBT on 2026-12-27 (approvals 188, 191).
 */

/**
 * An exception in one line for the record: what it is and where, "NullPointerException at KorTbt.java:1620 < KorTbt.java:1580". No message, which could
 * hold a name, but an index's, which holds numbers. One file for all three apps. KorTbt.java's lines are those of dev/kor/head.java.
 */
final class KorErr {
    /** the places given: up to the third in this package, and no more than so many */
    private static final int OURS = 3, MOST = 6;
    /** what log() has written in this guidance */
    private static final HashSet<String> SAID = new HashSet<String>();

    private KorErr() {}

    /** never throws, like the others here: they stand in catches that keep the app going */
    static String of(Throwable t) {
        try {
            String m = t instanceof IndexOutOfBoundsException ? t.getMessage() : null;
            return t.getClass().getSimpleName() + (m == null ? "" : " (" + m + ")") + at(t);
        } catch (Throwable e) {
            return "?";
        }
    }

    /** " at File.java:line < File.java:line", the innermost first; "" when it is not known */
    static String at(Throwable t) {
        try {
            StringBuilder b = new StringBuilder();
            StackTraceElement[] s = t.getStackTrace();
            for (int i = 0, ours = 0; i < s.length && i < MOST && ours < OURS; i++) {
                b.append(i == 0 ? " at " : " < ").append(s[i].getFileName() == null ? s[i].getClassName() : s[i].getFileName()).append(':');
                if (s[i].getLineNumber() > 0) b.append(s[i].getLineNumber());
                else b.append(s[i].getMethodName());
                if (s[i].getClassName().startsWith("epp.")) ours++;
            }
            return b.toString();
        } catch (Throwable e) {
            return "";
        }
    }

    /** for a catch that goes on without what failed: a line, once for each text in a guidance */
    static void log(String what, Throwable t) {
        try {
            String s = "error in " + what + ": " + of(t);
            synchronized (SAID) {
                if (SAID.size() >= 64) SAID.clear();
                if (!SAID.add(s)) return;
            }
            Log.i("EPP-TBT", s);
        } catch (Throwable e) {
            // the turn goes on without the line
        }
    }

    /** the guidance is over */
    static void clear() {
        synchronized (SAID) {
            SAID.clear();
        }
    }
}
