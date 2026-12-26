package epp;import java.util.*;
/** 1.7.0, approval 45 (the mock test of 2026-12-21): the next turn asked up to 3 km, a turn 1,900 m
 *  after a plain keep left (K7 가온국제공항 shape). Real time, MapT168's helpers. */
public class MapT170N{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int at(String s,int p){java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?:^| )"+p+"@(\\d+)").matcher(s);return m.find()?Integer.parseInt(m.group(1)):-1;}
 static int far(){return KorTbt.far;}
 static int[] frame(int k,int type,double y,int shown,int between,int nType,int nDist,String road)throws Exception{MapT168.at(y);MapT168.ask=null;KorTbt.seen(shown,shown+" m");KorTbt.between(between);KorTbt.trip(-1);
  int[] r=KorTbt.turn(71,k,type,0,0,0,shown,1,"",road,null);KorTbt.none();if(nType>=0)KorTbt.ahead(1,71,nType,0,0,0,nDist,nDist+"m","공항");KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);
  android.content.Intent q=MapT168.ask;
  if(q!=null){MapRead.onAsk(q);java.lang.reflect.Field af=MapRead.class.getDeclaredField("ask");af.setAccessible(true);MapRead.Ask a=(MapRead.Ask)af.get(null);af.set(null,null);
   if(a!=null){float[] f=MapRead.look(a);java.lang.reflect.Method m=MapRead.class.getDeclaredMethod("answer",MapRead.Ask.class,float[].class);m.setAccessible(true);m.invoke(null,a,f);}}
  Thread.sleep(MapT168.gap);return r;}
 /** D: the phone's distance of the next turn (from the first fork); off: the map's fork this much nearer than the phone says */
 static String run(int k,int nType,int D,int off)throws Exception{StringBuilder s=new StringBuilder();int pf;
  for(int real=600;real>=10;real-=10){frame(k,13,-real,real,0,nType,D,"해솔");}
  long t0=System.nanoTime();
  frame(k+3,nType,0,10,D,-1,0,"공항");s.append("fill:").append(far()).append(' ');pf=far();
  for(int realB=D-10;realB>=Math.min(900,D-300);realB-=10){frame(k+3,nType,D-realB,MapT168.naver(realB-off),0,-1,0,"공항");if(far()!=pf){s.append(far()).append('@').append(MapT168.naver(realB-off)).append(" (").append((System.nanoTime()-t0)/1000000).append(" ms) ");pf=far();}}
  return s.toString();}
 /** plain keep left at mA (-4 to mB, +14 plain), mB D m on: left BL coded underpass way (1/1), straight BU (3/12), right BR plain. two: a second coded fork 60 m before mB */
 static void shape(int D,boolean two)throws Exception{MapT168.clear();MapLib.node("mA",0,0);MapLib.road("m0","mA");MapLib.node("R1",100,400);MapLib.road("mA","R1");
  MapLib.L ab;
  if(two){MapLib.node("mC",-80,D-60);MapLib.L ac=MapLib.road("mA","mC");MapLib.node("mB",-80,D);ab=MapLib.road("mC","mB");MapLib.node("CL",-160,D+200);MapLib.L cl=MapLib.road("mC","CL");MapLib.code(ac,cl,1,1);MapLib.code(ac,ab,3,12);}
  else{MapLib.node("mB",-80,D);ab=MapLib.road("mA","mB");}
  MapLib.node("BL",-160,D+300);MapLib.node("BU",-80,D+400);MapLib.node("BR",8,D+287);MapLib.L l=MapLib.road("mB","BL"),u=MapLib.road("mB","BU");MapLib.road("mB","BR");MapLib.code(ab,l,1,1);MapLib.code(ab,u,3,12);}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT168.gap=Long.getLong("gap",420);
  System.out.println("code from "+KorTbt.class.getProtectionDomain().getCodeSource().getLocation().getPath());
  System.out.println("-- N1 plain keep left, next keep left 1,900 m on: one coded underpass fork (91) [K7 shape]");
  shape(1900,false);String w=run(10,13,1900,0);ck("N1 91 from the fill (1.6.9: 71, 91 after about 1.7 s)",w.contains("fill:91"),w);
  MapT168.rest();System.out.println("-- N2 the same, next is keep right (beside the underpass, 84): beside pictures stay from 1,200 m (#36)");
  shape(1900,false);w=run(20,14,1900,0);ck("N2 no beside picture 84 beyond 1,200 m",at(w,84)<0||at(w,84)<=1200,w);
  MapT168.rest();System.out.println("-- N3 two coded forks 60 m apart near 1,900 m: should wait");
  shape(1900,true);w=run(30,13,1900,0);ck("N3 two coded forks: no 91 beyond 1,200 m",!w.contains("fill:91")&&(at(w,91)<0||at(w,91)<=1200),w);
  MapT168.rest();System.out.println("-- N4 next keep left 2,900 m on (near the 3 km limit)");
  shape(2900,false);w=run(40,13,2900,0);ck("N4 91 from the fill",w.contains("fill:91"),w);
  MapT168.rest();System.out.println("-- N5 the phone says 150 m more than the map (fork at 1,750, phone 1,900): out of tolerance?");
  shape(1750,false);w=run(50,13,1900,150);ck("N5 the phone 150 m longer than the map: no 91 at the first distance, only when its steps come within the tolerance",at(w,91)>0&&at(w,91)<=1800&&!w.contains("fill:91"),w);
  MapT168.rest();System.out.println("-- N6 next keep left 1,500 m on, no code at the fork (plain): nothing early");
  MapT168.clear();MapLib.node("mA",0,0);MapLib.road("m0","mA");MapLib.node("R1",100,400);MapLib.road("mA","R1");MapLib.node("mB",-80,1500);MapLib.road("mA","mB");MapLib.node("BL",-160,1800);MapLib.node("BU",-80,1900);MapLib.road("mB","BL");MapLib.road("mB","BU");
  w=run(60,13,1500,0);ck("N6 no 91 (no code)",!w.contains("91"),w);
  System.out.println(bad==0?"MapT170N ok":"MapT170N PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
