package epp;

import android.bluetooth.BluetoothDevice;
import android.os.Handler;
import android.os.Looper;
import android.phoneprojection.PPManager;
import android.util.Log;
import com.broadcom.bt.hfdevice.hfbtcm.HfDeviceBTCMManager;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 * 1.7.6, approval 91: only the registered phone keeps the wireless CarPlay link (the Bluetooth link the phone's iAP2 runs on; the car's
 * Bluetooth app opens it to every paired iPhone, and the phone that has it gets the turns, K7). When another phone's
 * iAP2 comes up, that phone's link alone is closed (music and calls stay) and the registered phone's is opened again: closed first
 * when it is open, as an open one is not opened twice. Three times an ignition at most. The car's remembered CarPlay phone is set back to
 * the registered one (projection.carplay-aa refuses any other phone's link); a link of the other phone that does not stay closed is
 * waited out for 32 s (projection.carplay-aa keeps other phones off for 30 s after a link came up). Simulated with the stock
 * Bluetooth app's own code (18 scenes for korea.onephone 1.0.0, the same class). Addresses are never logged.
 */
public final class KorOneGuard implements Runnable {
    static final int COMP = 5, MAX = 3, STEP = 500, WAIT = 65;
    final HfDeviceBTCMManager bt; final PPManager pp; String own; final boolean fixPp;
    final Handler h = new Handler(Looper.getMainLooper());
    String other; int cuts, state, waited; // state: 0 idle, 1 waiting for the other phone's link to close, 2 for the own phone's

    public KorOneGuard(HfDeviceBTCMManager b, PPManager p, boolean fix) { bt = b; pp = p; fixPp = fix; }

    /** from DiPO's iAP2 listener (e/a.connected); true: the phone is not the registered one and its link is being closed */
    public boolean connected(int comp, String addr) {
        try {
            own = KorOneStore.own(); // read every time: registering and unregistering work without a restart
            if (own.isEmpty()) { state = 0; return false; }
            if (comp != COMP || addr == null || addr.isEmpty()) return false;
            if (addr.equalsIgnoreCase(own)) { state = 0; return false; }
            if (cuts >= MAX) { Log.i(KorOne.TAG, "stop: cut " + cuts + " times already"); return false; }
            cuts++; other = addr; state = 1; waited = 0;
            bt.IbtcmSppDisconnect(addr);
            Log.i(KorOne.TAG, "another phone's wireless CarPlay closed, " + cuts + " of " + MAX);
            h.removeCallbacks(this); h.postDelayed(this, STEP);
            return true;
        } catch (Throwable t) { Log.i(KorOne.TAG, "connected: " + KorErr.of(t)); return false; }
    }

    boolean here() {
        BluetoothDevice[] d = {bt.IbtcmGetHfpConnectedDevice(), bt.IbtcmGetA2dpConnectedDevice1(), bt.IbtcmGetA2dpConnectedDevice2()};
        for (BluetoothDevice x : d) if (x != null && own.equalsIgnoreCase(x.getAddress())) return true;
        return false;
    }

    public void run() {
        try {
            if (state == 0) return;
            if (state == 1 && !own.equals(KorOneStore.own())) { state = 0; return; } // unregistered meanwhile
            if (++waited > WAIT) { state = 0; Log.i(KorOne.TAG, "gave up waiting"); return; }
            // the other phone back at once: 32 s (projection.carplay-aa refuses the own phone only while another link is younger than 30 s)
            if (state == 1 && (!bt.IbtcmIsSppConnectedDevice(other) || fixPp && waited >= 64)) {
                waited = 0;
                if (!here()) { state = 0; Log.i(KorOne.TAG, "own phone has no Bluetooth, nothing to open"); return; }
                String cp = pp.getCPConnectedBTAddress();
                if (fixPp && cp != null && !cp.isEmpty() && !cp.equalsIgnoreCase(own)) pp.setCPConnectedBTAddress(own);
                if (bt.IbtcmIsSppConnectedDevice(own)) bt.IbtcmSppDisconnect(own);
                state = 2;
            } else if (state == 2 && !bt.IbtcmIsSppConnectedDevice(own)) {
                state = 0; bt.IbtcmSppConnect(own); Log.i(KorOne.TAG, "own phone's asked for"); return;
            }
            h.postDelayed(this, STEP);
        } catch (Throwable t) { state = 0; Log.i(KorOne.TAG, "run: " + KorErr.of(t)); }
    }
}
