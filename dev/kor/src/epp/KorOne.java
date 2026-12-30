package epp;

import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.phoneprojection.PPManager;
import android.util.Log;
import com.broadcom.bt.hfdevice.hfbtcm.HfDeviceBTCMManager;
import com.daudio.app.dipo.service.DipoService;
import java.io.File;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 * 1.7.6. What DiPO's iAP2 listener (e/a.connected, e/a.disconnected) calls. Nothing thrown leaves here.
 *
 * Approval 91, only the registered phone on wireless CarPlay: KorOneGuard, KorOneStore. The phone that has the link is written down for the
 * record fetch page, which registers it.
 *
 * Approval 92 (1.7.6, 1.7.7: this package asked the phone for the song on wireless CarPlay, e/b.korSong) is out since 1.7.7.1 (approval
 * 93): projection.carplay-aa 1.0.24 does it itself (e/b.nemNowPlaying), to be installed before this version.
 * Log tag EPP-ONE, numbers only: no phone's name or address, also not from an exception (0.1.1, approval 192: in the drive record, too).
 * 0.3.2 (approval 226), CarPlay offered again when it does not come up: KorOneOffer.
 * 1.7.7 (approval 94): the phone written down is written and cleared by the wireless link (comp 5) alone.
 */
public final class KorOne implements HfDeviceBTCMManager.BTCMServiceListener, Runnable {
    static final String TAG = "EPP-ONE";
    static final int COMP = 5, BIND_MS = 500, BIND_TRIES = 20;
    static HfDeviceBTCMManager bt;
    static KorOneGuard g;
    static Handler h;
    static KorOne binding;
    static volatile boolean ready;
    static String waitAddr;

    int n;

    public void onBTCMServiceConnected() { ready = true; }

    public void onBTCMServiceDisconnected() { bt = null; g = null; ready = false; }

    static Handler handler() {
        if (h == null) h = new Handler(Looper.getMainLooper());
        return h;
    }

    /** the Bluetooth manager answers: it tells that this phone's link, which has just come up, is open */
    static boolean works(String addr) {
        try {
            return bt != null && addr != null && bt.IbtcmIsSppConnectedDevice(addr);
        } catch (Throwable t) {
            return false;
        }
    }

    static void now(Context c, String addr) {
        String n = null;
        try {
            if (addr != null) n = BluetoothAdapter.getDefaultAdapter().getRemoteDevice(addr.toUpperCase(java.util.Locale.US)).getName();
        } catch (Throwable t) {
            // without a name
        }
        KorOneStore.now(new File(c.getFilesDir(), "tbt-now"), android.os.Process.myPid(), addr, n);
    }

    /** approval 91; true: this phone's link is being closed */
    static boolean guard(int comp, String addr) {
        try {
            Context c = DipoService.bC();
            if (c == null) return false;
            // 1.7.7 (approval 94): the fetch page's "phone that has the link" is the wireless link's alone: a link of another kind
            // coming up (USB, the Bluetooth one) no longer clears it while the wireless one stands
            if (comp == COMP) now(c, addr);
            // 1.0.99 (approval 301): in the five minutes in which every phone may (KorOneStore.open; own() is empty then) the Bluetooth manager
            // is asked for all the same: KorOneOffer asks it whether the registered phone's link is open before it offers CarPlay again.
            // Until 1.0.3 nothing was bound in those minutes, so nothing was offered. No link is closed in them, as before
            if (KorOneStore.registered().isEmpty()) return false;
            if (bt == null) {
                ready = false;
                bt = HfDeviceBTCMManager.getLocalBTCMService(c, new KorOne());
            }
            if (bt == null) return false;
            // The manager binds to the Bluetooth app after it is asked for (the stock's own use, DiPO f/c, waits for onBTCMServiceConnected
            // too), and the first link of an ignition is the one that counts. Until it answers, the other phone's link waits here.
            if (!ready && works(addr)) ready = true;
            if (KorOneStore.own().isEmpty()) return false;
            if (g == null) g = new KorOneGuard(bt, (PPManager) c.getSystemService("phoneprojection"), true);
            if (!ready && comp == COMP && addr != null && !addr.equalsIgnoreCase(KorOneStore.own())) {
                waitAddr = addr;
                if (binding != null) handler().removeCallbacks(binding);
                binding = new KorOne();
                handler().postDelayed(binding, BIND_MS);
                return true;
            }
            if (comp == COMP) waitAddr = null;
            return g.connected(comp, addr);
        } catch (Throwable t) {
            Log.i(TAG, "guard: " + KorErr.of(t));
            return false;
        }
    }

    /** e/a.connected: the iAP2 link is up; comp 5 the wireless one, addr its phone, b the app's iAP2 object */
    public static void connected(com.daudio.app.dipo.e.b b, int comp, String addr) {
        guard(comp, addr);
        KorTbt.ready();
        KorOneOffer.connected(b, comp, addr);
    }

    /** e/a.disconnected */
    public static void disconnected(int comp) {
        try {
            if (comp != COMP) return; // 1.7.7 (approval 94): only the wireless link going clears the phone that has it
            Context c = DipoService.bC();
            if (c != null) now(c, null);
            waitAddr = null;
        } catch (Throwable t) {
            Log.i(TAG, "disconnected: " + KorErr.of(t));
        }
    }

    /** waiting for the Bluetooth manager: once it tells that the other phone's link is open, the guard gets that link */
    void bind() {
        String a = waitAddr;
        if (binding != this || a == null || g == null) return;
        if (works(a)) {
            ready = true;
            waitAddr = null;
            g.connected(COMP, a);
        } else if (ready) {
            waitAddr = null; // bound, and that link is no longer open
        } else if (++n < BIND_TRIES) {
            h.postDelayed(this, BIND_MS);
        } else {
            waitAddr = null;
            Log.i(TAG, "no answer from the Bluetooth manager, nothing closed");
        }
    }

    public void run() {
        try {
            bind();
        } catch (Throwable t) {
            Log.i(TAG, "run: " + KorErr.of(t));
        }
    }
}
