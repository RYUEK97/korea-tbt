package epp;
import android.content.*;import java.util.*;
/** 0.3.0, approval 212: Android Auto's question (epp/KorNavi.map, KorMap's line) through the real epp/MapRead and its answer back, both ends of the
 *  build itself: a change of one end alone shows here. The line: "2 turn far near streets direction road arrow roadtype linktype", then the next turn's */
public class JoinAA{static int bad;static Intent asked;
 static Context c=new Context(){@Override public void sendBroadcast(Intent i){try{if(i.action.equals("epp.tbt.MAP")){asked=i;Sim.ask(i);if(Sim.LATE>0)SimClock.sleep(Sim.LATE+1); /* KorNavi waits for real */ }else{BroadcastReceiver b=all.get(i.action);if(b!=null)b.onReceive(this,i);}}catch(Exception e){throw new RuntimeException(e);}}};
 static void q(String what,double at,String line,String want)throws Exception{for(MapLib.L l:MapLib.R){double[] a=MapLib.N.get(l.a),b=MapLib.N.get(l.b);if(l.a.startsWith("m")&&l.b.startsWith("m")&&a[1]<=at&&b[1]>at){MapLib.at=l.id;MapLib.dir=1;MapLib.along=at-a[1];}}
  Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",Sim.lat(at)).putExtra(X+"LON",127.0);g.putExtra(X+"HEADING",0);
  String r="";for(int k=0;k<3;k++){MapRead.position(g);r=KorNavi.map(line,50,3000);SimClock.sleep(1000);}ck(what,r,want);}
 static void ck(String what,Object got,Object want){boolean ok=String.valueOf(got).equals(String.valueOf(want));System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+(ok?"":"], not ["+want)+"]");if(!ok)bad++;}
 public static void main(String[] z)throws Exception{
  MapRead.places=Boolean.FALSE;KorRaw.on=Boolean.FALSE;MapRead.Guard g=MapRead.Guard.open(c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",c);
  java.lang.reflect.Field f=KorNavi.class.getDeclaredField("context");f.setAccessible(true);f.set(null,c);
  Sim.fork(-14,4,1,1,3,12);
  q("keep left into the underpass",-400,"2 7 13 0 0 0 0 400 1 0 0 0 0 0 0 0","2 7 91 46 0 36 12163 12165 5 0 0 0 0 0 0 0");
  Sim.fork(0,12,1,18,3,12);q("keep right beside the underpass",-400,"2 8 14 0 0 0 0 400 1 0 0 0 0 0 0 0","2 8 84 46 0 12 12163 12165 5 0 0 0 0 0 0 0");
  Sim.fork(0,90,0,0,0,0);q("right turn",-300,"2 9 2 0 0 0 0 300 1 0 0 0 0 0 0 0","2 9 0 13 17 12 0 0 5 0 0 0 0 0 0 0");
  Sim.fork(0,90,0,0,0,0);MapLib.node("QE",600,0);MapLib.node("QN",300,300);MapLib.node("QS",300,-300);MapLib.road("Q","QE");MapLib.road("Q","QN");MapLib.road("Q","QS");
  q("right turn, the next one 300 m on",-300,"2 9 2 0 0 0 0 300 1 0 0 1 2 0 0 300","2 9 0 13 17 12 0 0 5 0 0 13 2065 12 0 0");
  System.out.println("-- 219: the phone's text of the turn, since 1.3.2 beta (approval 396) with the drive recorder off too");
  KorNavi.road(9,"가나대로");KorNavi.map("2 9 2 0 0 0 0 300 1 0 0 0 0 0 0 0",50,3000);ck("off",asked.getStringExtra("name"),"가나대로");
  KorRaw.on=Boolean.TRUE;KorNavi.map("2 9 2 0 0 0 0 300 1 0 0 0 0 0 0 0",50,3000);ck("on",asked.getStringExtra("name"),"가나대로");
  KorNavi.map("2 10 2 0 0 0 0 300 1 0 0 0 0 0 0 0",50,3000);ck("another turn: not the last one's",asked.getStringExtra("name"),null);
  KorNavi.road(11,"집");KorNavi.map("2 11 0 0 0 0 0 300 1 0 0 0 0 0 0 0",50,3000);ck("only the road is asked for (a destination): no text",asked.getStringExtra("name"),null);
  System.out.println(bad==0?"JoinAA ok":"JoinAA: "+bad+" WRONG");System.exit(bad==0?0:1);}}
