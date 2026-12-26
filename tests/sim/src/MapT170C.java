package epp;import java.util.*;import android.content.*;
/** 1.7.0, approval 46 (the mock test of 2026-12-21): the next turn asked after a compound (island)
 *  junction, K7 미르동 shape. Real time, MapT168's helpers. */
public class MapT170C{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int far(){return KorTbt.far;}
 static double lon(double e){return 127.0+e/(6371000*Math.cos(Math.toRadians(37)))*180/Math.PI;}
 /** the car on link l, along metres from its start, at (e, n), heading h degrees */
 static void pos(MapLib.L l,double along,double e,double n,int h){MapLib.at=l.id;MapLib.dir=1;MapLib.along=along;Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",Sim.lat(n)).putExtra(X+"LON",lon(e));g.putExtra(X+"HEADING",h);MapRead.position(g);}
 static int lastNear;
 static int[] frame(int k,int icon,int type,int shown,int between,int nType,int nDist)throws Exception{MapT168.ask=null;KorTbt.seen(shown,shown+" m");KorTbt.between(between);KorTbt.trip(-1);
  int[] r=KorTbt.turn(icon,k,type,0,0,0,shown,1,"","길",null);KorTbt.none();if(nType>=0)KorTbt.ahead(1,71,nType,0,0,0,nDist,nDist+"m","길");KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);
  android.content.Intent q=MapT168.ask;
  if(q!=null){MapRead.onAsk(q);java.lang.reflect.Field af=MapRead.class.getDeclaredField("ask");af.setAccessible(true);MapRead.Ask a=(MapRead.Ask)af.get(null);af.set(null,null);
   if(a!=null){float[] f=MapRead.look(a);java.lang.reflect.Method m=MapRead.class.getDeclaredMethod("answer",MapRead.Ask.class,float[].class);m.setAccessible(true);m.invoke(null,a,f);}}
  lastNear=r[0];Thread.sleep(MapT168.gap);return r;}
 static MapLib.L in,arm;static int A;
 /** island junction: the car comes west along E0-J1; a 20 m square J1 mJ2 J3 J4; arms: north mJ2-mB (A m), west J3-W, south J4-S.
  *  island: true = the square (compound), false = one plain crossing node J1 (no square). At mB: left BL coded underpass (1/1), straight BU (3/12). */
 static void shape(int a,boolean island,boolean code)throws Exception{MapT168.clear();A=a;
  MapLib.node("E0",1300,0);MapLib.node("J1",0,0);in=MapLib.road("E0","J1");
  if(island){MapLib.node("mJ2",0,20);MapLib.node("J3",-20,20);MapLib.node("J4",-20,0);MapLib.road("J1","mJ2");MapLib.road("mJ2","J3");MapLib.road("J3","J4");MapLib.road("J4","J1");
   MapLib.node("W",-400,20);MapLib.road("J3","W");MapLib.node("S",-20,-400);MapLib.road("J4","S");MapLib.node("mB",0,20+a);arm=MapLib.road("mJ2","mB");}
  else{MapLib.node("mJ2",0,0.5);MapLib.road("J1","mJ2");MapLib.node("W",-400,0);MapLib.road("J1","W");MapLib.node("S",0,-400);MapLib.road("J1","S");MapLib.node("mB",0,20+a);arm=MapLib.road("mJ2","mB");}
  MapLib.node("BL",-80,20+a+300);MapLib.node("BU",0,20+a+400);MapLib.L l=MapLib.road("mB","BL"),u=MapLib.road("mB","BU");if(code){MapLib.code(arm,l,1,1);MapLib.code(arm,u,3,12);}}
 /** right turn at J1 (type 2), then keep left (13) D m on (D = 20 + A) */
 static String run(int k,int D,int startNear)throws Exception{StringBuilder s=new StringBuilder();int pf;String turn="";
  KorTbt.heading(36);
  for(int real=600;real>=10;real-=10){pos(in,1300-real,real,0,270);int[] r=frame(k,67,2,real,0,13,D);if(real==150)turn="turn near "+r[0]+" streets "+r[1]+" dir "+r[2]*7.5;}
  KorTbt.heading(0);
  long t0=System.nanoTime();
  pos(arm,1,0,21,0);frame(k+3,71,13,10,D,-1,0);s.append(turn).append(" | fill:").append(far()).append(' ');pf=far();
  for(int realB=A-10;realB>=Math.max(300,A-600);realB-=10){MapT168.at(20+A-realB);frame(k+3,71,13,realB,0,-1,0);if(far()!=pf){s.append(far()).append('@').append(realB).append(" (").append((System.nanoTime()-t0)/1000000).append(" ms) ");pf=far();}}
  return s.toString();}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT168.gap=Long.getLong("gap",420);
  System.out.println("code from "+KorTbt.class.getProtectionDomain().getCodeSource().getLocation().getPath());
  System.out.println("-- C1 right turn at an island (compound) junction, keep left 1,000 m on: coded underpass fork 91 [K7 미르동 shape]");
  shape(980,true,true);String o=run(10,1000,0);ck("C1 91 from the fill (1.6.9: 71, 91 after about 1.7 s)",o.contains("fill:91"),o);
  MapT168.rest();System.out.println("-- C2 the same with a plain crossing (one node): as 1.6.9 already does");
  shape(980,false,true);o=run(20,1000,0);ck("C2 91 from the fill, as 1.6.9",o.contains("fill:91"),o);
  MapT168.rest();System.out.println("-- C3 island junction, no code at the fork 1,000 m on: nothing early");
  shape(980,true,false);o=run(30,1000,0);ck("C3 no 91 (no code)",!o.contains("91"),o);
  MapT168.rest();System.out.println("-- C4 island junction, keep left 700 m on");
  shape(680,true,true);o=run(40,700,0);ck("C4 91 from the fill",o.contains("fill:91"),o);
  MapT168.rest();System.out.println("-- C5 island junction, the coded underpass fork 1,000 m on the way straight on (west, not taken); the way taken (north) has a plain fork: no 91");
  shape(980,true,false);MapLib.node("WB",-1000,20);MapLib.L w=null;for(MapLib.L x:MapLib.R)if(x.a.equals("J3")&&x.b.equals("W"))w=x;MapLib.R.remove(w);w=MapLib.road("J3","WB");MapLib.node("WL",-1300,-80);MapLib.node("WU",-1400,20);MapLib.L wl=MapLib.road("WB","WL"),wu=MapLib.road("WB","WU");MapLib.code(w,wl,1,1);MapLib.code(w,wu,3,12);
  o=run(50,1000,0);ck("C5 no 91 from the way not taken",!o.contains("91"),o);
  System.out.println(bad==0?"MapT170C ok":"MapT170C PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
