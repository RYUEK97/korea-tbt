package epp;import java.util.*;
/** 1.6.9, approval 40: the next keep left 1200 m after a plain keep left (K7 해솔·한결 shape): looked for ahead from the plain fork's
 *  way on the phone's side when that fork has two ways only, for an underpass or overpass only. Real time, MapT168's helpers. */
public class MapT169B{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int far(){return KorTbt.far;}
 /** one update at y metres north of the first fork's point (the car), the phone's turn k with shown metres, and the HUD list's next turn */
 static int[] frame(int k,int type,double y,int shown,int between,int nType,int nDist,String road)throws Exception{MapT168.at(y);MapT168.ask=null;KorTbt.seen(shown,shown+" m");KorTbt.between(between);KorTbt.trip(-1);
  int[] r=KorTbt.turn(71,k,type,0,0,0,shown,1,"",road,null);KorTbt.none();if(nType>=0)KorTbt.ahead(1,71,nType,0,0,0,nDist,nDist+"m","한결");KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);
  android.content.Intent q=MapT168.ask;
  if(q!=null){MapRead.onAsk(q);java.lang.reflect.Field af=MapRead.class.getDeclaredField("ask");af.setAccessible(true);MapRead.Ask a=(MapRead.Ask)af.get(null);af.set(null,null);
   if(a!=null){float[] f=MapRead.look(a);java.lang.reflect.Method m=MapRead.class.getDeclaredMethod("answer",MapRead.Ask.class,float[].class);m.setAccessible(true);m.invoke(null,a,f);}}
  Thread.sleep(MapT168.gap);return r;}
 static String run(int k,boolean rightRoute)throws Exception{StringBuilder s=new StringBuilder();int pf=-1;
  for(int real=800;real>=10;real-=10){frame(k,rightRoute?14:13,-real,real,0,13,1200,"해솔");}
  s.append("A done; ");long t0=System.nanoTime();int got=-1;double gotY=0;
  // the next turn comes up with the old turn's last distance (fill), then its own
  int[] r=frame(k+3,13,0,10,1200,-1,0,"한결");s.append("fill:").append(far()).append(' ');pf=far();if(far()==91){got=0;}
  for(int realB=1190;realB>=300;realB-=10){r=frame(k+3,13,1200-realB,MapT168.naver(realB),0,-1,0,"한결");if(far()!=pf){s.append(far()).append('@').append(realB).append(" (").append((System.nanoTime()-t0)/1000000).append(" ms) ");pf=far();}if(far()==91&&got<0)got=(int)((System.nanoTime()-t0)/1000000);}
  return s.append("| 91 after ").append(got).append(" ms").toString();}
 /** P4: three ways at the first fork (-34, -4, +14); the route takes -4 (no fork 1200 m on), the -34 way has a coded underpass fork 1200 m on */
 static void risk()throws Exception{MapT168.clear();MapLib.node("mA",0,0);MapLib.road("m0","mA");
  MapLib.node("X",-680,1000);MapLib.L ax=MapLib.road("mA","X");MapLib.node("R1",100,400);MapLib.road("mA","R1");MapLib.node("mB",-80,1200);MapLib.road("mA","mB");
  MapLib.node("XL",-840,1250);MapLib.node("XU",-760,1350);MapLib.node("XR",-600,1220);MapLib.L l=MapLib.road("X","XL"),u=MapLib.road("X","XU");MapLib.road("X","XR");MapLib.code(ax,l,1,1);MapLib.code(ax,u,3,12);}
 static void shape(boolean third,boolean rightRoute)throws Exception{MapT168.clear();MapLib.node("mA",0,0);MapLib.road("m0","mA");
  MapLib.node("mB",-80,1200);MapLib.L ab=MapLib.road("mA","mB");
  if(third){MapLib.node("X",-200,300);MapLib.road("mA","X");}
  if(rightRoute){MapLib.node("mR",300,1200);MapLib.road("mA","mR");}else{MapLib.node("R1",100,400);MapLib.road("mA","R1");}
  MapLib.node("BL",-160,1500);MapLib.node("BU",-80,1600);MapLib.node("BR",8,1487);MapLib.L l=MapLib.road("mB","BL"),u=MapLib.road("mB","BU");MapLib.road("mB","BR");MapLib.code(ab,l,1,1);MapLib.code(ab,u,3,12);}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT168.gap=Long.getLong("gap",420);
  System.out.println("code from "+KorTbt.class.getProtectionDomain().getCodeSource().getLocation().getPath());
  System.out.println("-- P1 plain keep left (two ways, -4 and +14), the next keep left 1200 m on: coded underpass fork 91");
  shape(false,false);String w=run(10,false);ck("P1 91 from the fill (1.6.9 as first built: 71, 91 after about 1.7 s)",w.contains("fill:91"),w);
  MapT168.rest();System.out.println("-- P2 the same with a third plain way (-34) at the first fork: the side is not clear");
  shape(true,false);w=run(20,false);ck("P2 three ways: not looked for ahead, as before (91 after about 1.7 s)",w.contains("fill:71")&&w.contains("91@"),w);
  MapT168.rest();System.out.println("-- P3 the route keeps right at the first fork (plain road on, no fork 1200 m on); the coded fork is on the left branch");
  shape(false,true);w=run(30,true);ck("P3 no 91",w.contains("91 after -1"),w);
  MapT168.rest();System.out.println("-- P4 three ways at the first fork, the outermost (-34) has a coded underpass fork 1200 m on, the route keeps left on -4");
  risk();w=run(40,false);ck("P4 no wrong 91 from the way not taken",w.contains("91 after -1"),w);
  System.out.println(bad==0?"MapT169B ok":"MapT169B PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
