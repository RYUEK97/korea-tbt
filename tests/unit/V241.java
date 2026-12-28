package epp;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import com.broadcom.bt.hfdevice.hfbtcm.HfDeviceBTCMManager;
import com.daudio.app.dipo.service.DipoService;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 0.4.0, approval 241: epp/KorOneAsk with the build's stand-ins (kor/stub): when the car asks the phone for its guidance, when it stops, and when
 * the car's navigation is told to hold its frames. Addresses are made up.
 */
public final class V241 {
    private static final String MINE = "AA:00:00:00:00:01", OTHER = "BB:00:00:00:00:02";
    private static final HfDeviceBTCMManager BT = HfDeviceBTCMManager.one;
    private static int bad, asked;
    private static boolean takes = true, dead;
    private static String set, own;
    private static com.daudio.app.dipo.e.b app;

    private static void ck(String what, boolean ok, String got) {
        System.out.println((ok ? "  ok    " : "  WRONG ") + what + "  [" + got + "]");
        if (!ok) bad++;
    }

    private static void put(String file, String text) throws IOException {
        FileOutputStream o = new FileOutputStream(file);
        o.write(text.getBytes("UTF-8"));
        o.close();
    }

    /** what waits for the guidance comes round once; the registered phone's offers (KorOneOffer) wait on */
    private static boolean round() {
        for (Runnable r : new ArrayList<Runnable>(Handler.later))
            if (r instanceof KorOneAsk) {
                Handler.later.remove(r);
                r.run();
                return true;
            }
        return false;
    }

    private static int waits() {
        int n = 0;
        for (Runnable r : Handler.later) if (r instanceof KorOneAsk) n++;
        return n;
    }

    private static void is(String what, int want) {
        ck(what, asked == want, asked + "");
        asked = 0;
    }

    /** the holds told since the last time */
    private static String holds() {
        StringBuilder b = new StringBuilder();
        for (Intent i : Context.sent) if (KorTbt.HOLD.equals(i.action)) b.append(i.getIntExtra("ms", -1)).append(' ');
        Context.sent.clear();
        return b.toString().trim();
    }

    private static void fresh(String settings) throws IOException {
        for (int c : new int[]{1, 5, 6}) KorOneAsk.disconnected(c);
        Handler.later.clear();
        Context.sent.clear();
        put(set, settings);
        new File(own).delete();
        KorOne.bt = null;
        KorOne.g = null;
        KorOne.ready = false;
        HfDeviceBTCMManager.bound = true;
        BT.spp.clear();
        BT.spp.add(MINE);
        BT.spp.add(OTHER);
        DipoService.inst.own = dead = false;
        takes = true;
        app = new com.daudio.app.dipo.e.b();
        app.service = new com.tcc.iap2.IIap2Service() {
            @Override
            public boolean Iap2SvcStartRouteGuidanceUpdate(String[] p, boolean a, boolean b) {
                if (dead) throw new IllegalStateException("the service is gone");
                if (p.length == 1 && "RouteGuidanceComponent0".equals(p[0]) && a && b) asked++;
                return takes;
            }
        };
        asked = 0;
    }

    public static void main(String[] a) throws Exception {
        File d = File.createTempFile("v241", "");
        d.delete();
        d.mkdirs();
        KorOneStore.own = own = d + "/own";
        KorOneStore.set = set = d + "/set";
        Context.dir = new File(d, "app");
        Context.service = new android.phoneprojection.PPManager();
        final String on = "tbt=1\ntbt_offer=1\n";

        fresh("tbt=1\n");
        KorOne.connected(app, 5, MINE);
        ck("without the switch nothing waits", waits() == 0, waits() + "");
        fresh("tbt=0\ntbt_offer=1\n");
        KorOne.connected(app, 5, MINE);
        ck("with the guidance switched off neither", waits() == 0, waits() + "");

        fresh(on);
        KorOne.connected(app, 5, MINE);
        long[] want = {1500, 8500, 15000, 30000};
        for (int i = 0; i < 4; i++) {
            ck("wait " + (i + 1), Handler.delay == want[i], Handler.delay + "");
            round();
            is("request " + (i + 1) + ", without a registered phone too", 1);
        }
        ck("and no fifth", waits() == 0, waits() + "");

        fresh(on);
        KorOne.connected(app, 5, MINE);
        round();
        KorOneAsk.heard(0, 1000);
        ck("the phone says no guidance: goes on asking", waits() == 1, waits() + "");
        round();
        is("two requests", 2);
        KorOneAsk.heard(1, 2000);
        ck("the guidance has come: nothing waits", waits() == 0, waits() + "");
        ck("and the car's navigation holds its frames", holds().equals("10000"), "sent");
        KorOneAsk.heard(1, 3000);
        KorOneAsk.heard(1, 4900);
        ck("not told again at once", holds().isEmpty(), "none");
        KorOneAsk.heard(6, 5000);
        ck("again after 3 s", holds().equals("10000"), "sent");
        KorOneAsk.heard(0, 6000);
        ck("the guidance is over: the hold too", holds().equals("0"), "sent");
        KorOneAsk.heard(0, 7000);
        ck("once", holds().isEmpty(), "none");
        KorOneAsk.heard(1, 8000);
        ck("the next guidance of this link holds again, nothing is asked", holds().equals("10000") && waits() == 0, waits() + "");
        KorOne.disconnected(5);
        ck("the link gone in the middle: the hold ends", holds().equals("0"), "sent");
        KorOneAsk.heard(1, 9000);
        ck("without a link nothing is held", holds().isEmpty(), "none");

        fresh(on);
        KorOne.connected(app, 5, MINE);
        KorOneAsk.heard(1, 500);
        ck("the guidance came by itself: not asked", waits() == 0 && !round(), waits() + "");
        DipoService.inst.own = true;
        holds();
        KorOneAsk.heard(1, 9500);
        ck("the car's own guides as well: its frames are not held", holds().isEmpty(), "none");

        fresh(on);
        DipoService.inst.own = true;
        KorOne.connected(app, 5, MINE);
        round();
        is("the car's own navigation guides: not asked", 0);
        DipoService.inst.own = false;
        round();
        is("it has ended: the next one goes out", 1);

        fresh(on);
        KorOne.connected(app, 5, MINE);
        KorOne.disconnected(1);
        ck("another kind of link goes: goes on", waits() == 1, waits() + "");
        KorOne.connected(app, 6, MINE);
        KorOne.disconnected(5);
        ck("the link has moved, the old one goes: the new one's go on, once", waits() == 1, waits() + "");
        KorOne.disconnected(6);
        ck("that one gone: nothing waits", waits() == 0, waits() + "");

        fresh(on);
        put(own, MINE + "\n");
        KorOne.connected(app, 5, OTHER);
        ck("another phone's link, which is being closed: not asked", waits() == 0, waits() + "");
        KorOne.connected(app, 5, MINE);
        ck("the registered one's is", waits() == 1, waits() + "");

        fresh(on);
        app.service = null;
        KorOne.connected(app, 5, MINE);
        round();
        is("no service yet", 0);
        ck("later again", waits() == 1, waits() + "");
        fresh(on);
        PrintStream out = System.out;
        ByteArrayOutputStream x = new ByteArrayOutputStream();
        System.setOut(new PrintStream(x, true, "UTF-8"));
        T.log = true;
        takes = false;
        KorOne.connected(app, 5, MINE);
        round();
        KorOneAsk.heard(0);
        dead = true;
        round();
        T.log = false;
        System.setOut(out);
        System.out.print(x.toString("UTF-8"));
        ck("refused, then the service fails: goes on, nothing thrown", waits() == 1, waits() + "");
        ck("the log has no address", x.toString("UTF-8").contains("guidance asked: 1 of 4, refused") && x.toString("UTF-8").contains("answer: state 0") && !x.toString("UTF-8").contains(":00"), x.size() + " bytes");
        for (int c : new int[]{1, 5, 6}) KorOneAsk.disconnected(c);
        System.out.println(bad == 0 ? "V241 ok" : "V241: " + bad + " WRONG");
        if (bad > 0) System.exit(1);
    }
}
