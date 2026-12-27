package epp;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** 0.3.0, approvals 202 and 213: an answer of the map about the turn before is still on its way as the new turn comes; and the phone's word that no turn comes after. Run by KorTest. */
final class LateTest {
    private static Object field(String name, Object v) throws Exception {
        Field f = KorMap.class.getDeclaredField(name);
        f.setAccessible(true);
        if (v != null) f.set(null, v);
        return f.get(null);
    }

    private static void work() throws Exception {
        Method m = KorMap.class.getDeclaredMethod("work");
        m.setAccessible(true);
        m.invoke(null);
    }

    /** what is sent of the enlarged picture, an update each; late: the old turn's answer comes only after the new turn's second update */
    private static String exit(boolean late, final boolean found) throws Exception {
        KorMap.test = new KorMap.Link() {
            @Override public String send(String l) {
                String[] p = l.split(" ");
                return l.equals("9") ? null : "2 " + p[1] + (found && p[2].equals("23") ? " 164 17 0 12 10193 10194" : " 0 0 0 0 0 0") + " -1 -1 0 0 0 0 0 0";
            }
        };
        ForkTest.fresh();
        ForkTest.say(3, 2, "r", 200, 0, 0);
        ForkTest.say(3, 2, "r", 100, 0, 0);
        field("running", true); // from here on work() is an answer coming
        ForkTest.say(3, 2, "r", 20, 0, 0);
        if (!late) work();
        ForkTest.carplay(ForkTest.frame("-0 -0 *90"));
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            field("running", true);
            ForkTest.c.big.setLength(0);
            ForkTest.say(4, 23, "exit", 900 - 25 * i, 0, 0);
            s.append('[').append(ForkTest.c.big).append(']');
            if (late ? i != 1 : i != 0) work();
        }
        return s.toString();
    }

    static void run() throws Exception {
        KorTest.is("the old answer was there: the exit's enlarged picture once", exit(false, true), "[][][10193 10194;][][]");
        KorTest.is("the old answer is still on its way: once, no up and down", exit(true, true), "[][][][10193 10194;][]");
        KorTest.is("the same, and the map finds nothing", exit(true, false), "[][][][10193 10194;][]");
        KorTest.is("in time, and the map finds nothing", exit(false, false), "[][][10193 10194;][][]");
        KorMap.test = null;
        KorTest.Cluster c = new KorTest.Cluster();
        long now = 9000000000000L;
        KorAa.status(1, now);
        KorAa.turn("a", 2, 4, -1, -1, now);
        KorAa.ahead(0, "b", 1, -1, 4 | 255 << 8);
        KorAa.aheadEnd(1);
        KorAa.distance(800, now += 1000);
        KorAa.show(c, 20000, 0, false, false, now);
        int two = c.list[1];
        KorAa.aheadEnd(0);
        KorAa.distance(780, now += 1000);
        KorAa.show(c, 19980, 0, false, false, now);
        KorTest.is("no turn comes after it any more: the list has the one ahead alone", two + " " + c.list[1], "2 1");
    }
}
