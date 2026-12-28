package epp;

import android.util.Log;
import com.daudio.app.dipo.e.b;
import com.daudio.app.dipo.service.DipoService;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 * 0.4.0 (approval 241), switch tbt_offer, off without a line: the car asks the phone for its route guidance by itself after each link. The stock
 * app asks once, when the phone says that it guides (turnByTurn). A guidance that began before CarPlay was connected does not say so (K7,
 * four links), and the car never asked. So: AT_MS after the link, until the phone's guidance comes, whatever turnByTurn says. Not while the
 * car's own navigation guides, not for a phone whose link is being closed, over with the link.
 * The request is the stock's own (e/b.M: Iap2SvcStartRouteGuidanceUpdate). The service is looked for by its type, not by name: a name more in
 * the list of what the installer must find in the car's app would be one more thing an install in another car can stop at.
 * While a guidance that came this way runs, the car's navigation does not know of it (it goes by turnByTurn): it is told to hold its own
 * turn frames back (KorTbt.HOLD).
 * Whether a phone answers is not known. Log tag EPP-ONE, "guidance asked" and "guidance answer", numbers only.
 */
public final class KorOneAsk implements Runnable {
    private static final int[] AT_MS = {1500, 10000, 25000, 55000};
    private static final int HOLD_MS = 10000, HOLD_AGAIN_MS = 3000;
    private static final String SERVICE = "com.tcc.iap2.IIap2Service", REQUEST = "Iap2SvcStartRouteGuidanceUpdate", PART = "RouteGuidanceComponent0";

    /** the link that stands: its requests, and what the phone said */
    private static KorOneAsk now;

    private final b app;
    private final int comp;
    /** the next of AT_MS, and the requests that went out */
    private int next, asked;
    private long askedAt, heldAt = Long.MIN_VALUE / 2;
    /** the phone's last state of the route, -1 none told since the link */
    private int state = -1;
    /** the guidance has come once: nothing is asked any more on this link */
    private boolean came;

    private KorOneAsk(b app, int comp) {
        this.app = app;
        this.comp = comp;
    }

    /** the iAP2 link of this kind is up */
    static synchronized void connected(b app, int comp) {
        try {
            stop();
            if (app == null || !KorOneStore.on("tbt_offer") || KorOneStore.has("tbt=0")) return;
            now = new KorOneAsk(app, comp);
            KorOne.handler().postDelayed(now, AT_MS[0]);
        } catch (Throwable t) {
            Log.i(KorOne.TAG, "guidance asked: " + KorErr.of(t));
        }
    }

    /** the link of this kind is gone: another one that has come up since goes on */
    static synchronized void disconnected(int comp) {
        try {
            if (now != null && now.comp == comp) stop();
        } catch (Throwable t) {
            Log.i(KorOne.TAG, "guidance asked: " + KorErr.of(t));
        }
    }

    private static void stop() {
        KorOneAsk a = now;
        now = null;
        if (a == null) return;
        KorOne.handler().removeCallbacks(a);
        a.free();
    }

    public void run() {
        synchronized (KorOneAsk.class) {
            if (now != this || came) return;
            try {
                step();
            } catch (Throwable t) {
                Log.i(KorOne.TAG, "guidance asked: " + KorErr.of(t));
            }
            int at = AT_MS[next];
            if (++next < AT_MS.length) KorOne.handler().postDelayed(this, AT_MS[next] - at);
        }
    }

    private void step() throws Exception {
        String no = (next + 1) + " of " + AT_MS.length;
        if (own()) {
            Log.i(KorOne.TAG, "guidance asked: not " + no + ", the car's own navigation guides");
            return;
        }
        Object s = service(app);
        if (s == null) {
            Log.i(KorOne.TAG, "guidance asked: not " + no + ", no service");
            return;
        }
        boolean ok;
        try {
            ok = (Boolean) Class.forName(SERVICE).getMethod(REQUEST, String[].class, boolean.class, boolean.class).invoke(s, new String[]{PART}, true, true);
        } catch (InvocationTargetException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
        asked++;
        askedAt = System.nanoTime() / 1000000L;
        Log.i(KorOne.TAG, "guidance asked: " + no + ", " + (ok ? "taken" : "refused") + ", CarPlay " + session());
    }

    /** the app's iAP2 service: the one member of e/b without arguments that gives it */
    static Object service(b app) throws Exception {
        for (Method m : b.class.getDeclaredMethods())
            if (!Modifier.isStatic(m.getModifiers()) && m.getParameterTypes().length == 0 && SERVICE.equals(m.getReturnType().getName())) {
                m.setAccessible(true);
                return m.invoke(app);
            }
        return null;
    }

    /** the car's own navigation guides, as the app itself knows it */
    private static boolean own() {
        DipoService d = DipoService.bC();
        return d != null && d.eE();
    }

    /** whether the CarPlay session is up already, by projection.carplay-aa's own field */
    private String session() {
        try {
            return b.class.getField("nemSess").getBoolean(app) ? "up" : "not up yet";
        } catch (Throwable t) {
            return "unknown";
        }
    }

    /** e/u.a: an update of the phone's route has come, state 0 no guidance. About one a second while it guides */
    public static void heard(int state) {
        if (now == null) return;
        heard(state, System.nanoTime() / 1000000L);
    }

    static synchronized void heard(int state, long t) {
        try {
            if (now != null) now.answer(state, t);
        } catch (Throwable e) {
            Log.i(KorOne.TAG, "guidance answer: " + KorErr.of(e));
        }
    }

    private void answer(int s, long t) {
        if (!came && (s != 0 || state != 0))
            Log.i(KorOne.TAG, "guidance answer: state " + s + (asked == 0 ? ", without a request" : ", " + (t - askedAt) + " ms after request " + asked));
        state = s;
        if (s == 0) {
            free();
            return;
        }
        if (!came) {
            came = true;
            KorOne.handler().removeCallbacks(this);
        }
        if (t - heldAt < HOLD_AGAIN_MS || own()) return;
        heldAt = t;
        KorTbt.hold(DipoService.bC(), HOLD_MS);
    }

    /** the picture after the guidance has gone (KorTbt.flagOff ends its hold): the next update holds again */
    static synchronized void holdAgain() {
        if (now != null) now.heldAt = Long.MIN_VALUE / 2;
    }

    private void free() {
        if (heldAt == Long.MIN_VALUE / 2) return;
        heldAt = Long.MIN_VALUE / 2;
        KorTbt.hold(DipoService.bC(), 0);
    }
}
