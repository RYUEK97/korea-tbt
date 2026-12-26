package epp;import android.content.*;import java.util.*;
/** 1.6.8, approval 28: the far picture of an underpass or overpass fork that only the roads' marks tell, before 650 m, by the phone's 100 m
 *  steps (KorTbt.step / estimate -> MapRead.early -> GuideFork.soon). Real time: KorTbt and MapRead keep their own clocks (System.nanoTime).
 *  The phone's distance above 1 km is rounded to 100 m as Naver Map does; 10 m an update (gap ms apart, about 80 km/h). */
public class MapT168{static int bad,idx=0;static Intent lastAnswer,ask;static long gap=420;static String early="";
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static Context c=new Context(){@Override public void sendBroadcast(Intent i){if(i.action.equals("epp.tbt.MAP")){ask=i;return;}if(i.action.equals("epp.tbt.MAPR"))lastAnswer=i;BroadcastReceiver b=all.get(i.action);if(b!=null)b.onReceive(this,i);}};
 static com.hkmc.cluster.NavigationCluster CL=new com.hkmc.cluster.NavigationCluster();
 static void at(double s){for(MapLib.L l:MapLib.R){double[] a=MapLib.N.get(l.a),b=MapLib.N.get(l.b);if(l.a.startsWith("m")&&l.b.startsWith("m")&&a[1]<=s&&b[1]>s){MapLib.at=l.id;MapLib.dir=1;MapLib.along=s-a[1];}}
  Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",Sim.lat(s)).putExtra(X+"LON",127.0);g.putExtra(X+"HEADING",0);MapRead.position(g);}
 static int naver(int real){return real>=1000?(real+50)/100*100:real;}
 /** one update: the car real metres before the turn at north 0, the phone saying shown; the map answers as in the app (MapRead.onAsk) */
 static int[] frame(int k,int type,int real,int shown,String road)throws Exception{return frame(k,type,real,shown,road,0);}
 static int[] frame(int k,int type,int real,int shown,String road,int between)throws Exception{at(-real);ask=null;lastAnswer=null;KorTbt.seen(shown,shown+" m");KorTbt.between(between);KorTbt.trip(-1);
  int[] r=KorTbt.turn(71,k,type,0,0,0,shown,1,"",road,null);KorTbt.send(c);KorTbt.junction(CL,false,-1);
  if(ask!=null){MapRead.onAsk(ask);java.lang.reflect.Field af=MapRead.class.getDeclaredField("ask");af.setAccessible(true);MapRead.Ask a=(MapRead.Ask)af.get(null);af.set(null,null);
   if(a!=null){float[] f=MapRead.look(a);java.lang.reflect.Method m=MapRead.class.getDeclaredMethod("answer",MapRead.Ask.class,float[].class);m.setAccessible(true);m.invoke(null,a,f);
    if(GuideFork.earlyNote.length()>0)early+=" "+real+"m:"+GuideFork.earlyNote.replace("early step ","s").replace(" marked ","/");}}
  Thread.sleep(gap);return r;}
 static void clear()throws Exception{Sim.wipe();java.lang.reflect.Field kf=MapRead.class.getDeclaredField("KINDS");kf.setAccessible(true);((Map)kf.get(null)).clear();MapLib.CODE.clear();MapLib.N.clear();MapLib.R.clear();MapLib.PICS.clear();MapLib.KINDS.clear();MapLib.KIND=5;MapLib.LINK=0;MapLib.PIC=new long[]{-43,0,0,0,3};MapLib.node("m0",0,-3000);}
 static void rest()throws Exception{KorTbt.end(c);Thread.sleep(5300);early="";}
 /** 누리 (K7): keep left, at the fork ways at -15 (no mark), +1 (underpass mark), +17; no codes. under 0: an overpass mark */
 static void seobyeon(boolean under)throws Exception{clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");MapLib.node("L",-78,290);MapLib.node("U",5,300);MapLib.node("R",88,287);
  MapLib.road("m1","L");MapLib.road("m1","U",under?0:1,under?1:0,0,0);MapLib.road("m1","R");}
 /** from 1500 m by 10 m, the phone's distance from shown(real): "far@m" each time the far picture changes, the first near bar */
 static String drive(int k,int type,int from,int to,java.util.function.IntUnaryOperator shown)throws Exception{String s="";int pf=-1,near=-1;
  for(int real=from;real>=to;real-=10){int[] r=frame(k,type,real,shown.applyAsInt(real),"가 방면");int f=r[3]>0?-1:KorTbt.far;if(r[3]>0&&near<0)near=real;if(r[3]==0&&f!=pf){s+=" "+f+"@"+real;pf=f;}}
  return s.trim()+(near>0?" near@"+near:"");}
 static int firstOf(String s,int pic){for(String t:s.split(" "))if(t.startsWith(pic+"@"))return Integer.parseInt(t.substring(t.indexOf('@')+1));return -1;}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",c);Sim.set("started",true);KorTbt.heading(0);gap=Long.getLong("gap",420);
  System.out.println("code from "+KorTbt.class.getProtectionDomain().getCodeSource().getLocation().getPath());String s;int f;
  System.out.println("-- 누리: one underpass-marked way almost straight on, keep left");
  seobyeon(true);idx=3;s=drive(idx,13,1500,300,MapT168::naver);f=firstOf(s,91);
  ck("E1 91 from the second clean 100 m step above 1 km (about 1.15 km; until 1.6.7: 650 m), never back to 71 before the near picture",f>=1100&&f<=1200&&s.indexOf("71@",s.indexOf("91@"))<0&&s.contains("near@"),s+" |"+early);
  ck("E1 judged once a step: one marked fork at the first clean step, taken at the next",early.trim().split(" taken")[0].contains("/1 ")&&early.contains(" taken")&&early.indexOf("taken")>early.indexOf("/1 "),early.trim());
  rest();seobyeon(false);idx=6;s=drive(idx,13,1500,300,MapT168::naver);f=firstOf(s,88);
  ck("E2 the same with an overpass mark: 88 early",f>=1100&&f<=1200,s);
  System.out.println("-- not early");
  rest();clear();MapLib.node("ma",0,-30);MapLib.node("m1",0,0);MapLib.road("m0","ma");MapLib.road("ma","m1");MapLib.node("O",-78,260);MapLib.road("ma","O",1,0,0,0);MapLib.node("L",-78,290);MapLib.node("U",5,300);MapLib.node("R",88,287);
  MapLib.road("m1","L");MapLib.road("m1","U",0,1,0,0);MapLib.road("m1","R");idx=9;s=drive(idx,13,1500,300,MapT168::naver);
  ck("N1 a second marked fork 30 m before (overpass on the left): two within 40 m, nothing early: the phone's 71 to 650 m as until 1.6.7",firstOf(s,91)<=650&&firstOf(s,88)<=650,s+" |"+early);
  rest();seobyeon(true);idx=12;s=drive(idx,13,1500,300,r->r>=1000?(r+100)/200*200:r);f=firstOf(s,91);
  ck("N2 the phone's distance in steps of 200 m above 1 km (no clean steps): nothing early there; below 1 km by its exact distance (about 850 m)",f<1000&&f>650,s+" |"+early);
  rest();seobyeon(true);idx=15;s=drive(idx,14,1500,300,MapT168::naver);
  ck("E4 keep right there (14): beside the underpass on the right (84, as marks() gives it at 650 m) early",firstOf(s,84)>=1100&&firstOf(s,84)<=1200,s+" |"+early);
  System.out.println("-- the same turn under a new number after it was taken (the phone's list sent again at 1000 m)");
  rest();seobyeon(true);idx=18;String seq="";int pf=-1,c1=0,c2=0;for(int real=1500;real>=600;real-=10){int k=real>1000?idx:idx+1;int n=naver(real);
   int[] r=frame(k,13,real,n,"가 방면",real>1000?0:n);if(r[3]==0&&KorTbt.far!=pf){seq+=" "+KorTbt.far+"@"+real;pf=KorTbt.far;}
   if(ask!=null&&real==1010)c1=ask.getIntExtra("chain",0);if(ask!=null&&real==990)c2=ask.getIntExtra("chain",0);}
  ck("E3 91 stays across the new number (the map's chain goes on with it)",firstOf(seq,91)>=1100&&seq.indexOf("71@",seq.indexOf("91@"))<0&&c1>0&&c1==c2,seq.trim()+" | chain "+c1+" -> "+c2+" |"+early);
  System.out.println(bad==0?"MapT168 ok":"MapT168 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
