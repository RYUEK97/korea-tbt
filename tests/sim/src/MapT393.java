package epp;import java.util.*;
/** approval 393: which marked fork is not the phone's: fewer than two ways ahead, or another fork nearer to the turn's place. Both 391 and 393 are in since 1.3.1 beta; WANT (391, 393, none) for a copy without one */
public class MapT393{static int bad,idx=0;
 static void ck(String w,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+got+"]");if(!ok)bad++;}
 static boolean any(String s,int... p){for(int q:p)if(s.contains(" "+q+"/")||s.contains(" far"+q+"@"))return true;return false;}
 static String run(int type,int from,int off)throws Exception{MapT168.rest();idx+=3;String s="",was="";for(int real=from;real>=20;real-=10){int sh=MapT168.naver(real+off);int[] r=MapT168.frame(idx,type,real,sh,"가 방면");String n=r[3]>0?r[0]+"/"+r[1]+"/"+r[2]:"far"+KorTbt.far;if(!n.equals(was))s+=" "+n+"@"+real;was=n;}return s;}
 static int far(String s,int p){for(String t:s.trim().split(" "))if(t.startsWith("far"+p+"@"))return Integer.parseInt(t.substring(t.indexOf('@')+1));return -1;}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT168.gap=420;
  String w=System.getenv("WANT");if(w==null)w="all";boolean b=w.equals("393")||w.equals("394")||w.equals("401")||w.equals("all"),f=w.equals("391")||w.equals("394")||w.equals("all");String s;
  // a cross street where an overpass begins: one way ahead
  for(int from:new int[]{1500,300}){MapT168.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");MapLib.node("O",0,300);MapLib.node("X",300,-20);MapLib.road("m1","O",1,0,0,0);MapLib.road("m1","X");
   s=run(13,from,20);ck("A"+from+" keep left, the overpass beyond a cross street: "+(b?"never":"44/88 drawn until now"),any(s,44,88)!=b,s);
   s=run(3,from,20);ck("B"+from+" straight on there: the overpass as before",any(s,44,88),s);}
  // a real fork
  MapT168.seobyeon(true);s=run(13,3500,18);int a=far(s,91);ck("C a real fork: 91 "+(f?"beyond 1.2 km":"from about 1.15 km"),(f?a>2000:a>1000&&a<=1250)&&any(s,46),s);
  // a plain fork 35 m before the marked one (Gimpo): the turn's place by the phone tells which
  for(int off:new int[]{18,-17}){MapT168.clear();MapLib.node("ma",0,-35);MapLib.node("m1",0,0);MapLib.road("m0","ma");MapLib.road("ma","m1");MapLib.node("O",-78,260);MapLib.road("ma","O");MapLib.node("L",-78,290);MapLib.node("U",5,300);MapLib.node("R",88,287);MapLib.road("m1","L");MapLib.road("m1","U",0,1,0,0);MapLib.road("m1","R");
   s=run(13,1500,off);if(off>0)ck("D the turn is the marked fork, a plain one 35 m before: 91 early",far(s,91)>1000,s);else ck("E the turn is the plain fork 35 m before: 91 beyond 650 m "+(b?"never":"drawn until now"),far(s,91)>660!=b,s);}
  System.out.println(bad==0?"MapT393 ok":"MapT393 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
