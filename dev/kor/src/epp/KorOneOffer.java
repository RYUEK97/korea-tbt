package epp;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.util.Log;
import com.daudio.app.dipo.e.b;
import com.daudio.app.dipo.service.DipoService;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 * 0.3.2 (approval 226), switch tbt_offer, off without a line: the registered phone's wireless link has come up, but no CarPlay screen for
 * WAIT_MS. projection.carplay-aa gives up after 40 s and offers CarPlay again only when the car is turned on; this asks it to, with its own
 * broadcast. Its Bluetooth part still decides: it does nothing while the driver has ended CarPlay, on USB, or without the phone's link.
 * At most MAX times a Bluetooth link; that link is never closed here, and a CarPlay that was up once is left alone.
 * Whether a session is up comes from projection.carplay-aa's own fields in e/b (seen in 1.0.27): without them nothing is done.
 * Not seen in the car yet. Log tag EPP-ONE, never an address.
 */
public final class KorOneOffer implements Runnable {
    static final String AGAIN = "com.nemesis.carplay.REOFFER";
    static final int WIRELESS = 5, USB = 1, STEP_MS = 3000, WAIT_MS = 45000, WATCH_MS = 15000, MAX = 2;

    /** the one that runs; an older one that still comes round does nothing */
    private static KorOneOffer now;
    /** the phone whose link the offers were for, and how many it has had since that link came up */
    private static String phone = "";
    private static int offers;

    private final b app;
    private int ms;
    /** nothing is offered any more: only the end of the Bluetooth link is waited for, so that the next one counts anew */
    private boolean over;

    private KorOneOffer(b app) {
        this.app = app;
    }

    /** the iAP2 link of this kind is up; another phone's is KorOneGuard's to close, nothing is offered to it */
    static synchronized void connected(b app, int comp, String addr) {
        try {
            if (comp != WIRELESS) {
                if (comp == USB) {
                    stop();
                    phone = "";
                }
                return;
            }
            stop();
            if (app == null || addr == null || !mayFor(addr)) {
                phone = "";
                return;
            }
            if (!addr.equalsIgnoreCase(phone)) {
                phone = addr;
                offers = 0;
            }
            now = new KorOneOffer(app);
            KorOne.handler().postDelayed(now, STEP_MS);
        } catch (Throwable t) {
            Log.i(KorOne.TAG, "offer: " + KorErr.of(t));
        }
    }

    /** the switch is on, and this is the registered phone; 1.0.99 (approval 301): also while every phone may connect (KorOneStore.registered) */
    private static boolean mayFor(String addr) {
        return KorOneStore.on("tbt_offer") && addr.equalsIgnoreCase(KorOneStore.registered());
    }

    private static void stop() {
        Handler h = KorOne.handler();
        if (now != null) h.removeCallbacks(now);
        now = null;
    }

    public void run() {
        synchronized (KorOneOffer.class) {
            if (now != this) return;
            boolean on = false;
            try {
                on = step();
            } catch (Throwable t) {
                Log.i(KorOne.TAG, "offer: " + KorErr.of(t));
            }
            if (on) {
                KorOne.handler().postDelayed(this, over ? WATCH_MS : STEP_MS);
            } else {
                now = null;
            }
        }
    }

    /** true: look again later */
    private boolean step() throws Exception {
        ms += STEP_MS;
        boolean open = KorOne.works(phone);
        if (!open && KorOne.ready) { // the Bluetooth manager answers, and the link is gone: the next one counts anew
            offers = 0;
            return false;
        }
        if (over) return true;
        if (b.class.getField("nemSess").getBoolean(app)) return over();
        if (ms < WAIT_MS) return true;
        if (offers >= MAX || !mayFor(phone)) return over();
        String not = !open ? "its Bluetooth link is not known to be open"
                : KorOne.g != null && KorOne.g.state != 0 ? "another phone's link is being closed"
                : (Boolean) b.class.getMethod("nemAa").invoke(app) ? "Android Auto is up" : null;
        Context c = DipoService.bC();
        if (not != null || c == null) {
            Log.i(KorOne.TAG, "no CarPlay yet, not offered again: " + (not != null ? not : "no service"));
            return over();
        }
        offers++;
        ms = 0;
        c.sendBroadcast(new Intent(AGAIN));
        Log.i(KorOne.TAG, "no CarPlay " + WAIT_MS / 1000 + " s after the link, offered again, " + offers + " of " + MAX);
        return true;
    }

    private boolean over() {
        over = true;
        return offers > 0;
    }
}
