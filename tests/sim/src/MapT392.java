package epp;import java.util.*;
/** approvals 391 (an underpass or overpass fork by the roads' marks beyond 1.2 km) and 392 (the one coded fork 45 to 90 m before the phone's point). The clock of MapT168. Prints what is shown; all three are in since 1.3.1 beta; WANT (391, 392, none) for a copy without one */
public class MapT392{static int bad,idx=0;
 static void ck(String w,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+got+"]");if(!ok)bad++;}
 static MapLib.L in(String b){for(MapLib.L l:MapLib.R)if(l.b.equals(b))return l;return null;}
 /** 12-31 (Niro): keep left, ways -12 (no code), +1 (onto the overpass), +15 (beside it) at north 0 */
 static void coded()throws Exception{MapT168.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");tail();}
 static void tail(){MapLib.node("L",-62,293);MapLib.node("U",5,300);MapLib.node("R",78,290);MapLib.L i=in("m1"),u=MapLib.road("m1","U",1,0,0,0);MapLib.road("m1","L");MapLib.L r=MapLib.road("m1","R");MapLib.code(i,u,2,1);MapLib.code(i,r,4,3);}
 /** near pictures with the metres they began at */
 static String near(int type,int from,int off)throws Exception{MapT168.rest();idx+=3;String s="",was="";for(int real=from;real>=20;real-=10){int[] r=MapT168.frame(idx,type,real,real+off,"가 방면");String n=r[3]>0?r[0]+"/"+r[1]+"/"+r[2]:"far"+KorTbt.far;if(!n.equals(was))s+=" "+n+"@"+(real+off);was=n;}return s.trim();}
 static boolean pic(String s,int p){return s.contains(" "+p+"/")||s.startsWith(p+"/");}
 static int at(String s,int p){for(String t:s.split(" "))if(t.startsWith(p+"/"))return Integer.parseInt(t.substring(t.indexOf('@')+1));return -1;}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT168.gap=Long.getLong("gap",420);
  String w=System.getenv("WANT");if(w==null)w="all";String s;boolean b=w.equals("392")||w.equals("401")||w.equals("all");
  coded();s=near(13,300,0);ck("A the phone's point at the fork: 44",at(s,44)>=270,s);int a=at(s,44);
  coded();s=near(13,300,60);ck("B the fork 60 m before the phone's point, all the way: "+(b?"44":"never found"),b?at(s,44)>=300:!pic(s,44),s);
  coded();s=near(13,300,85);ck("C 85 m before: "+(b?"44":"never found"),b?at(s,44)>=300:!pic(s,44),s);
  coded();s=near(13,300,110);ck("D 110 m before: never",!pic(s,44),s);
  // the phone means another fork, 60 m after the coded one
  MapT168.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");MapLib.node("m2",5,60);MapLib.node("L",-62,293);MapLib.node("R",78,290);{MapLib.L i=in("m1"),u=MapLib.road("m1","m2",1,0,0,0);MapLib.road("m1","L");MapLib.L r=MapLib.road("m1","R");MapLib.code(i,u,2,1);MapLib.code(i,r,4,3);}
  MapLib.node("L2",-80,330);MapLib.node("U2",5,360);MapLib.road("m2","L2");MapLib.road("m2","U2");s=near(13,300,60);ck("E a plain fork at the phone's point, 60 m after the coded one: never the overpass",!pic(s,44),s);
  // a cross street between them is no fork
  coded();MapLib.R.clear();MapLib.node("m0b",0,-20);MapLib.road("m0","m0b");MapLib.road("m0b","m1");MapLib.node("X",200,-20);MapLib.road("m0b","X");tail();s=near(13,300,60);ck("F a cross street 20 m before the fork: "+(b?"44 all the same":"never found"),b?at(s,44)>=300:!pic(s,44),s);
  // 391
  b=w.equals("391")||w.equals("all");MapT168.rest();MapT168.seobyeon(true);idx+=3;s=MapT168.drive(idx,13,4000,300,MapT168::naver);int f=MapT168.firstOf(s,91);ck("G a marked fork without codes from 4 km: 91 "+(b?"beyond 1.2 km":"about 1.15 km"),b?f>2000:f>1050&&f<=1200,s);
  MapT168.rest();MapT168.clear();MapLib.node("ma",0,-30);MapLib.node("m1",0,0);MapLib.road("m0","ma");MapLib.road("ma","m1");MapLib.node("O",-78,260);MapLib.road("ma","O");MapLib.node("L",-78,290);MapLib.node("U",5,300);MapLib.node("R",88,287);MapLib.road("m1","L");MapLib.road("m1","U",0,1,0,0);MapLib.road("m1","R");
  idx+=3;s=MapT168.drive(idx,13,4000,300,r->MapT168.naver(r-30));System.out.println("  note the turn is the plain fork 30 m before the marked one (the map cannot tell): "+s);
  System.out.println(bad==0?"MapT392 ok":"MapT392 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
