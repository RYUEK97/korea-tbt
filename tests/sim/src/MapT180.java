package epp;import java.util.*;import android.content.*;
/** 1.8.0, approval 112 from the map's lookup to the picture (MapT170C's island junction, made up): the car comes west, a 20 m square, arms north (the turn, right), west and
 *  south. Without the engine's reads all of them (2065); by the stock's order the roads of the square have to be inside roads (link type 8). Real time. */
public class MapT180{static int bad;
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 /** right turn number k at J1 from 460 m on; the map dead until dead metres: "R/D@m" with every change of the near picture */
 static String run(int k,int dead)throws Exception{StringBuilder s=new StringBuilder();String p="";KorTbt.heading(36);
  for(int real=460;real>=100;real-=10){MapLib.DEAD=real>dead;MapT170C.pos(MapT170C.in,1300-real,real,0,270);
   int[] r=MapT170C.frame(k,67,2,real,0,-1,0);String n=r[3]>0?r[0]+"/"+r[1]+"/"+r[2]:"far";if(!n.equals(p))s.append(n).append('@').append(real).append(' ');p=n;}
  MapLib.DEAD=false;return s.toString().trim();}
 static void shape(int inside)throws Exception{MapT170C.shape(980,true,false);MapLib.TYPE.clear();for(int i=1;i<=4;i++)MapLib.TYPE.put(MapLib.R.get(i+0).id,inside);java.lang.reflect.Field f=MapRead.class.getDeclaredField("OUTS");f.setAccessible(true);((Map)f.get(null)).clear();}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT168.gap=Long.getLong("gap",420);
  System.out.println("code from "+KorTbt.class.getProtectionDomain().getCodeSource().getLocation().getPath());String o;
  KorTbt.turn(67,1,2,0,0,0,900,1,"","길",null);KorTbt.send(MapT168.c);
  shape(8);StringBuilder r=new StringBuilder();for(MapLib.L l:MapLib.R)r.append(l.a+">"+l.b+":"+MapLib.TYPE.getOrDefault(l.id,0)+" ");System.out.println("   "+r);
  MapRead.sideOff=true;o=run(10,9999);ck("112 switched off: every road out of the loop, nothing read",o.contains("13/2065/12@")&&MapLib.outs==0,o+" outs "+MapLib.outs);
  MapT168.rest();MapRead.sideOff=false;o=run(20,9999);ck("112 the engine's read is not there: the same",o.contains("13/2065/12@"),o+" outs "+MapLib.outs);
  MapT168.rest();MapLib.OUTS=0;shape(8);o=run(30,9999);
  ck("112 the square's roads inside: two of them walked from J1 each way, all three arms",o.contains("13/2065/12@"),o);
  MapT168.rest();shape(0);o=run(40,9999);
  ck("112 no inside road: the node alone (the square's own two roads there), as the stock",o.contains("13/17/12@")&&!o.contains("2065"),o);
  MapT168.rest();MapLib.OUTS=-40;shape(0);o=run(50,200);ck("Korea TBT 0.0.1, 134: nothing kept of the drives before: the phone's arrow until the map answers",o.matches("far@460 13/16/12@\\d+ 13/2065/12@1\\d\\d"),o);
  System.out.println(bad==0?"MapT180 ok":"MapT180 "+bad+" WRONG");System.exit(bad==0?0:1);}}
