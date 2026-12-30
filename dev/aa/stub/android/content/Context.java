package android.content;

/** Only for compiling; the car has its own. */
public class Context {
    public void sendBroadcast(Intent i) {}

    public Intent registerReceiver(BroadcastReceiver r, IntentFilter f) {
        return null;
    }

    public void unregisterReceiver(BroadcastReceiver r) {}

    public Context getApplicationContext() {
        return this;
    }

    public String getPackageName() {
        return "";
    }
}
