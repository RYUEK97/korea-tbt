package epp;

import android.content.Context;
import android.os.Handler;
import com.broadcom.bt.hfdevice.hfbtcm.HfDeviceBTCMManager;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 0.3.2, approval 226: epp/KorOneOffer with the build's stand-ins (kor/stub): when CarPlay is asked for again, and when it is not. A step is one
 * round of the main thread's waiting list: 3 s while CarPlay is waited for, 15 s afterwards. Addresses are made up.
 */
public final class V032 {
    private static final String MINE = "AA:00:00:00:00:01", OTHER = "BB:00:00:00:00:02";
    private static final HfDeviceBTCMManager BT = HfDeviceBTCMManager.one;
    private static int bad;
    private static String own, set;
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

    private static void steps(int n) {
        for (int i = 0; i < n; i++) {
            List<Runnable> now = new ArrayList<Runnable>(Handler.later);
            Handler.later.clear();
            for (Runnable r : now) r.run();
        }
    }

    /** how often CarPlay was asked for since the last time */
    private static int sent() {
        int n = 0;
        // 1.0.3 (approval 287): the word to the navigation, with each link
        for (java.util.Iterator<android.content.Intent> i = Context.sent.iterator(); i.hasNext();) if (KorTbt.ASK.equals(i.next().action)) i.remove();
        for (android.content.Intent i : Context.sent) if ("com.nemesis.carplay.REOFFER".equals(i.action)) n++;
        if (n != Context.sent.size()) ck("no other broadcast", false, Context.sent.size() + "");
        Context.sent.clear();
        return n;
    }

    /** a new link of the registered phone, everything as it should be, the switch on */
    private static void fresh() throws IOException {
        BT.spp.clear();
        HfDeviceBTCMManager.bound = true;
        steps(40); // what still waits sees that the link is gone
        Handler.later.clear();
        Context.sent.clear();
        put(set, "tbt=1\ntbt_one=1\ntbt_offer=1\n");
        put(own, MINE + "\n");
        app = new com.daudio.app.dipo.e.b();
        KorOne.bt = null;
        KorOne.g = null;
        KorOne.ready = false;
        BT.did.clear();
        BT.spp.add(MINE);
    }

    private static void is(String what, int want) {
        int n = sent();
        ck(what, n == want, n + "");
    }

    public static void main(String[] a) throws Exception {
        File d = File.createTempFile("v032", "");
        d.delete();
        d.mkdirs();
        KorOneStore.own = own = d + "/own";
        KorOneStore.set = set = d + "/set";
        Context.dir = new File(d, "app");
        Context.service = new android.phoneprojection.PPManager();

        fresh();
        KorOne.connected(app, 5, MINE);
        steps(14);
        is("42 s: nothing yet", 0);
        steps(1);
        is("45 s without CarPlay: asked for", 1);
        steps(14);
        is("not again before another 45 s", 0);
        steps(1);
        is("then the second time", 1);
        steps(200);
        is("and never a third time", 0);
        ck("the link was not closed or opened by it", BT.did.isEmpty(), BT.did.toString());
        KorOne.disconnected(5);
        KorOne.connected(app, 5, MINE);
        steps(100);
        is("the same Bluetooth link, iAP2 up again: not a third time either", 0);
        BT.spp.clear();
        steps(2);
        ck("the Bluetooth link gone: nothing waits any more", Handler.later.isEmpty(), Handler.later.size() + "");
        BT.spp.add(MINE);
        KorOne.connected(app, 5, MINE);
        steps(15);
        is("a new Bluetooth link counts anew", 1);

        fresh();
        KorOne.connected(app, 5, MINE);
        steps(15);
        KorOne.disconnected(5); // what the offer brings about
        steps(2);
        KorOne.connected(app, 5, MINE);
        is("asked for once", 1);
        steps(5);
        app.nemSess = true;
        steps(1);
        app.nemSess = false;
        steps(300);
        is("CarPlay came up after it and went again: left alone", 0);
        KorOne.connected(app, 5, MINE);
        steps(60);
        is("the same link once more: one is left of the two", 1);

        fresh();
        KorOne.connected(app, 5, MINE);
        steps(3);
        app.nemSess = true;
        steps(1);
        ck("CarPlay up after 12 s, as it should be: nothing waits any more", Handler.later.isEmpty(), Handler.later.size() + "");
        steps(60);
        is("and nothing is sent", 0);

        for (String s : new String[] {"tbt=1\ntbt_one=1\n", "tbt_one=1\ntbt_offer=0\n", "tbt_one=1\ntbt_offer=\n", "tbt=1\ntbt_offer=1\n", "tbt_offer=1\ntbt_one=0\n"}) {
            fresh();
            put(set, s);
            KorOne.connected(app, 5, MINE);
            ck("switched off (" + s.trim().replace('\n', ' ') + "): nothing waits", Handler.later.isEmpty(), Handler.later.size() + "");
            steps(60);
            is("and nothing is sent", 0);
        }
        fresh();
        new File(set).delete();
        KorOne.connected(app, 5, MINE);
        steps(60);
        is("no settings file: off", 0);
        fresh();
        KorOne.connected(app, 5, MINE);
        steps(5);
        put(set, "tbt_one=1\ntbt_offer=0\n");
        steps(60);
        is("switched off while it waits", 0);

        fresh();
        put(own, "");
        KorOne.connected(app, 5, MINE);
        steps(60);
        is("no phone registered", 0);
        fresh();
        KorOne.connected(app, 1, MINE);
        steps(60);
        is("on USB", 0);
        fresh();
        KorOne.connected(app, 5, MINE);
        steps(5);
        KorOne.connected(app, 1, MINE);
        steps(60);
        is("USB plugged in while it waits", 0);
        fresh();
        KorOne.connected(app, 5, MINE);
        KorOne.connected(app, 3, MINE);
        steps(15);
        is("another kind of link beside the wireless one changes nothing", 1);
        fresh();
        app.aa = true;
        KorOne.connected(app, 5, MINE);
        steps(60);
        is("Android Auto up", 0);
        fresh();
        KorOne.connected(app, 5, MINE);
        steps(5);
        BT.spp.clear();
        steps(60);
        is("the phone gone while it waits", 0);
        fresh();
        HfDeviceBTCMManager.bound = false;
        KorOne.connected(app, 5, MINE);
        steps(60);
        is("the Bluetooth manager never answers", 0);
        fresh();
        KorOne.connected(null, 5, MINE);
        KorOne.connected(app, 5, null);
        steps(60);
        is("nothing given: nothing thrown, nothing sent", 0);

        // with approval 91's guard: another phone first
        fresh();
        BT.spp.clear();
        BT.spp.add(OTHER);
        BT.hfp = new android.bluetooth.BluetoothDevice(MINE, "x");
        KorOne.connected(app, 5, OTHER);
        steps(60);
        is("another phone's link, closed by the guard: nothing sent for it", 0);
        ck("the guard did its work as before", BT.did.contains("close " + OTHER) && BT.did.contains("open " + MINE), BT.did.toString());
        KorOne.connected(app, 5, MINE);
        steps(15);
        is("the registered phone's link after it, without CarPlay: asked for", 1);
        KorOne.connected(app, 5, OTHER);
        steps(60);
        is("another phone in between: the registered one's waiting is over", 0);
        // the guard closes the registered phone's link too, to open it again
        ck("the guard did only its own work", BT.did.toString().equals("[close " + OTHER + ", open " + MINE + ", close " + OTHER + ", close " + MINE + ", open " + MINE + "]"),
                BT.did.toString());
        fresh(); // 0.3.3 (approval 230)
        KorOne.connected(app, 5, MINE);
        steps(200);
        is("both times used", 2);
        KorOne.connected(app, 5, OTHER);
        KorOne.connected(app, 5, MINE);
        steps(200);
        is("another phone came in between: the registered one's count begins anew", 2);
        fresh();
        KorOne.connected(app, 5, MINE);
        steps(14);
        KorOne.g.state = 1;
        KorOne.g.own = MINE;
        KorOne.g.other = OTHER;
        BT.spp.add(OTHER);
        steps(1);
        is("while the guard closes another phone's link: not sent", 0);

        // 1.0.99 (approval 301): in the five minutes in which every phone may connect (approval 124), the registered phone is still offered
        // CarPlay again; until 1.0.3 not, because the registered phone counted as none in those minutes
        fresh();
        KorOneStore.all = d + "/all";
        KorOneStore.boot = d + "/boot";
        KorOneStore.up = d + "/up";
        put(d + "/boot", "b1\n");
        put(d + "/up", "1000.0 1\n");
        put(d + "/all", "b1\n1200\n");
        ck("301 the five minutes run: every phone may, and the registered one is still known", KorOneStore.open() && KorOneStore.own().isEmpty() && MINE.equalsIgnoreCase(KorOneStore.registered()),
                KorOneStore.open() + " [" + KorOneStore.own() + "]");
        KorOne.connected(app, 5, MINE);
        steps(15);
        is("301 the registered phone without CarPlay for 45 s in those minutes: asked for", 1);
        fresh();
        BT.spp.clear();
        BT.spp.add("AA:BB:CC:00:00:09");
        KorOne.connected(app, 5, "AA:BB:CC:00:00:09");
        steps(60);
        is("301 another phone in those minutes: may connect, but is not asked", 0);
        ck("301   and its link is not closed", BT.did.isEmpty(), BT.did.toString());
        fresh();
        put(set, "tbt=1\ntbt_offer=1\n");
        KorOne.connected(app, 5, MINE);
        steps(60);
        is("301 one-phone switch off: none is registered, in those minutes too", 0);
        new File(d + "/all").delete();
        ck("301 the minutes over: as before", !KorOneStore.open(), "");
        System.out.println(bad == 0 ? "V032 ok" : "V032 PROBLEMS " + bad);
        System.exit(bad == 0 ? 0 : 1);
    }
}
