package android.os;
/** what is posted for later runs on the simulated drives' clock (approval 214); until 0.1.1 it was dropped */
public class Handler{public Handler(Looper l){}public boolean post(Runnable r){r.run();return true;}
 public boolean postDelayed(Runnable r,long t){epp.SimClock.later(t,r,r);return true;}public void removeCallbacks(Runnable r){epp.SimClock.drop(r);}}
