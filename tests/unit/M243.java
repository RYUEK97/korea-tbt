package epp;
import android.content.*;import com.mnsoft.navi.NativeCall;
/** 0.4.0, approval 243: which route the car's own navigation follows, by what it tells everybody (epp/Stock), in place of a line in its postMessage. */
public class M243{static int bad;static void ck(String w,boolean got,boolean want){System.out.println((got==want?"  ok    ":"  WRONG ")+w+"  ["+got+"]");if(got!=want)bad++;}
 static final String S="android.intent.action.VIT_START_ROUTESEARCH",G="com.mnsoft.navi.action.Route_Guide_Status";static BroadcastReceiver r;
 static void send(String a,int state,boolean sticky){Intent i=new Intent(a);if(state>=0)i.putExtra("ROUTE_GUIDE_STATE",state);r.sticky=sticky;r.onReceive(null,i);r.sticky=false;}
 public static void main(String[] a){Stock.phone(false);r=Context.all.get(S);if(r==null){System.out.println("  WRONG no receiver");System.exit(1);}
  ck("nothing told yet: not the car's own route",Stock.own,false);
  send(G,0,true);send(G,1,true);ck("the state kept from before the start",Stock.own,false);
  send(S,-1,true);ck("nor a kept search",Stock.own,false);
  send(S,-1,false);ck("the navigation looks for a route: its own",Stock.own,true);
  send(G,1,false);ck("its guidance runs",Stock.own,true);
  send(G,-1,false);ck("a state without a number changes nothing",Stock.own,true);
  send(S,-1,false);ck("another search on the way",Stock.own,true);
  send(G,0,false);ck("its guidance ended",Stock.own,false);
  send(G,1,false);ck("the state alone never says that the route is its own",Stock.own,false);
  Stock.own=true;send(G,0,true);ck("a kept end changes nothing",Stock.own,true);
  System.out.println(bad==0?"M243 ok":"M243: "+bad+" WRONG");System.exit(bad==0?0:1);}}
