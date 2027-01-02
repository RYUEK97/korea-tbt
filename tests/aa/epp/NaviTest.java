package epp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

import java.util.ArrayList;
import java.util.List;

/** What Android Auto's side asks of the car's navigation app and how it reads the answer (KorNavi). Made-up numbers only. Run by tests/aa/t.sh. */
public final class NaviTest {
    static final List<Intent> sent = new ArrayList<Intent>();
    static BroadcastReceiver answers;
    /** the navigation app's answer: name, number, name, number ... ; null: none */
    static Object[] reply;
    static int off;

    static final Context CAR = new Context() {
        @Override public String getPackageName() {
            return "the.app";
        }

        @Override public Intent registerReceiver(BroadcastReceiver r, IntentFilter f) {
            answers = r;
            return null;
        }

        @Override public void sendBroadcast(final Intent i) {
            sent.add(i);
            if (reply == null || !"epp.tbt.MAP".equals(i.action)) return;
            final Intent a = new Intent("epp.tbt.MAPR");
            a.putExtra("id", i.getIntExtra("id", 0) + off);
            for (int k = 0; k < reply.length; k += 2) a.putExtra((String) reply[k], (Integer) reply[k + 1]);
            new Thread() {
                @Override public void run() {
                    answers.onReceive(CAR, a);
                }
            }.start();
        }
    };

    static void is(String what, Object got, Object want) {
        KorTest.is("navi, " + what, got, want);
    }

    /** turn 7: type side junction exit known metres own step at way ntype nexit nknown nmetres */
    static String ask(String rest) {
        return KorNavi.map("2 7 " + rest, 36, reply == null ? 50 : 2000);
    }

    static Intent last() {
        return sent.get(sent.size() - 1);
    }

    static String of(Intent i, String... names) {
        StringBuilder b = new StringBuilder();
        for (String n : names) b.append(i.getIntExtra(n, -9)).append(' ');
        return b.toString().trim();
    }

    static void run() throws Exception {
        String q = "2 0 0 90 1 400 1 0 -1 0 0 0 0 0";
        is("no context: no question", ask(q) + " " + sent.size(), "null 0");
        KorNavi.context(CAR);
        long t = System.nanoTime();
        is("nobody answers", ask(q), null);
        is("and it does not wait on", System.nanoTime() - t < 1000000000L, true);
        is("the answer goes to this app", last().getStringExtra("to"), "the.app");
        is("a plain turn near", of(last(), "id", "type", "exit", "m", "limit", "nid", "step"), "1073741831 2 90 400 650 -9 -9");
        is("the turn's own metres: the road into it counts", last().getBooleanExtra("has", false) + " " + last().getBooleanExtra("wait", true), "true false");
        ask("2 0 0 90 1 900 0 0 -1 0 0 0 0 0");
        is("a plain turn far: the road into it only", of(last(), "type", "limit"), "63 1200");
        is("metres of the turn before", last().getBooleanExtra("wait", false), true);
        ask("2 0 0 90 1 900 1 0 -1 1 0 0 0 0");
        is("a plain turn far, a motorway's after it", of(last(), "type", "limit"), "2 5000");
        ask("14 0 0 0 0 3000 1 3 2950 0 13 -10 1 800");
        is("a keep right from far, with the phone's step and the next turn", of(last(), "type", "limit", "est", "step", "estv", "ntype", "nexit", "nm"),
                "14 5000 2950 3 1000 13 -10 800");
        int n = last().getIntExtra("nid", 0);
        is("the next turn's number is its own", (n & 0xf0000000) == 0x50000000 && n != last().getIntExtra("id", 0), true);

        reply = new Object[] {"type", 13, "roads", 2065, "dir", 12, "troad", 2, "tlink", 1};
        is("a junction with side streets", ask(q), "2 7 0 13 2065 12 0 0 2 1 0 0 0 0 0 0");
        reply = new Object[] {"type", 13, "roads", 0, "dir", 12};
        is("one without: none", ask(q), "2 7 0 0 0 0 0 0 -1 -1 0 0 0 0 0 0");
        reply = new Object[] {"type", 46, "dir", 36, "roads", 5, "big", 10193, "arrow", 10194, "ntype", 17, "ndir", 12};
        is("into the underpass on the left, then an exit", ask(q), "2 7 91 46 0 36 10193 10194 -1 -1 164 17 0 12 0 0");
        // 1.2.2 (approval 358): a roundabout with its way out known is asked about as one, its ways out come back as side streets
        reply = new Object[] {"type", 32, "roads", 2065, "dir", 36};
        is("a roundabout", ask("30 0 1 -90 1 300 1 0 -1 0 0 0 0 0"), "2 7 0 32 2065 36 0 0 -1 -1 0 0 0 0 0 0");
        is("its question", of(last(), "type", "junction", "exit", "limit"), "30 1 -90 650");
        ask("30 0 1 0 0 300 1 0 -1 0 0 0 0 0");
        is("its way out not known: the road alone", of(last(), "type", "junction"), "63 0");
        ask("30 0 1 -90 1 700 1 0 -1 0 0 0 0 0");
        is("too far yet: the road alone", of(last(), "type", "junction"), "63 0");
        for (int[] p : new int[][] {{46, 12, 84}, {45, 36, 85}, {45, 12, 90}, {44, 36, 88}, {44, 12, 81}, {43, 36, 82}, {43, 12, 87}, {17, 12, 164}, {18, 36, 165}})
            is("near " + p[0] + " to " + p[1], KorNavi.far(p[0], p[1]), p[2]);
        reply = new Object[] {"far", 161};
        is("the way onto a motorway alone", ask(q), "2 7 161 0 0 0 0 0 -1 -1 0 0 0 0 0 0");
        reply = new Object[] {"far", 161, "type", 13, "roads", 17, "dir", 12};
        is("with the junction", ask(q), "2 7 161 13 17 12 0 0 -1 -1 0 0 0 0 0 0");
        off = 1;
        KorNavi.map("2 7 " + q, 36, 60);
        is("another turn's answer is not taken", KorNavi.map("2 7 " + q, 36, 60), null);
        off = 0;

        sent.clear();
        KorNavi.bar(50, false);
        KorNavi.bar(50, false);
        KorNavi.bar(50, true);
        KorNavi.bar(-1, false);
        KorNavi.bar(-1, false);
        StringBuilder b = new StringBuilder();
        for (Intent i : sent) b.append(i.action).append(' ').append(of(i, "bar", "tg")).append(';');
        is("the bar goes out once each", b, "epp.tbt.BAR 50 0;epp.tbt.BAR 50 1;epp.tbt.BAR -1 0;");
        sent.clear();
        KorNavi.hold(5000);
        is("the arrival flag", last().action + " " + of(last(), "ms"), "epp.tbt.HOLD 5000");
        reply = null;
    }
}
