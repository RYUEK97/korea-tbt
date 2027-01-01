package epp;import java.util.*;
/** 1.2.1 (approval 370): a motorway exit to the right (90 deg of the stock's code) and len m after it a keep left / right: 19 (20) only when the road after the exit and the road after
 *  the fork are not both of the motorway class (road type 0, 1). Made-up roads; the map's side and the CarPlay side together as in MapT175. */
public class MapT370 extends MapT175{
 /** ex: the exit 53 right / 52 left; t2: the fork's kind; k1, k2: {road type, link type} of the way out of the exit and out of the fork; coded: the fork is an underpass by the code */
 static String go(int ex,int t2,int len,int[] k1,int[] k2,int ways)throws Exception{KorTbt.end(MapT168.c);Thread.sleep(2200);MapT168.rest();MapT168.clear();MapLib.KINDS.clear();int s=ex==53?1:-1;
  MapLib.node("m1",0,0);MapLib.L in=MapLib.road("m0","m1");MapLib.node("m2",-60*s,800);MapLib.L on=MapLib.road("m1","m2");T1=ex==53?14:13;nd("R",len,0);MapLib.L e=MapLib.road("m1","R");MapLib.ecode(in,e,3,ex==53?12:8);
  nd("A",len+300,-60);nd("B",len+290,75);MapLib.L a=MapLib.road("R","A"),b=MapLib.road("R","B"),c=null;if(more>0){nd("R2",len+more,0);nd("C2",len+more+200,60);nd("D2",len+more+200,-60);MapLib.R.remove(a);nd("A",len+more,0);a=MapLib.road("R","R2");MapLib.road("R2","C2");MapLib.road("R2","D2");}if(ways==3){nd("C",len+300,8);c=MapLib.road("R","C");}
  MapLib.KINDS.put(in.id,new int[]{0,2});MapLib.KINDS.put(on.id,new int[]{0,2});boolean left=t2==13||t2==52;if(k1!=null)MapLib.KINDS.put(e.id,k1);if(k2!=null){MapLib.KINDS.put((left?a:b).id,k2);MapLib.KINDS.put((left?b:a).id,new int[]{0,2});}
  StringBuilder q=new StringBuilder();String p="";int k=++no*10;for(int m=1400;m>=20;m-=30){pos(in,3000-m);String x=s(frame(ren&&m<=590?k+3:k,ex,m,ren&&m<=590&&m>530?m:0,"가길",t2,len,"나길"));if(!x.equals(p)){q.append(" {"+m+"m} "+x+";");p=x;}}
  return q.toString();}
 /** approval 372: another fork of two ways that many m after the first, on its way to the left */
 static int more;static int no=10;static boolean ren;static final int[] M={0,2},RAMP={0,5},CITY={1,5},GEN={2,1},LOCAL={5,1};
 static void t(String w,String want,String got){ck(w,got.endsWith(want+";")&&!got.matches(".*near (19|20)/.*near (17|18)/.*")&&(!want.matches("near (19|20).*")||!got.matches(".*near (17|18)/.*")),got);}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);gap=420;MapT168.gap=gap;
  t("exit right, 190 m on a keep left, ramp then a general road: 19 direction 0","near 19/0/0",go(53,13,190,RAMP,GEN,2));
  t("the same, both roads of the motorway class: 17","near 17/0/12",go(53,13,190,RAMP,M,2));
  t("urban expressway's ramp, then motorway class: 17","near 17/0/12",go(53,13,159,CITY,CITY,2));
  t("a general road after the exit, motorway class after the fork: 19","near 19/0/0",go(53,13,190,GEN,M,2));
  t("keep right, local road after the fork: 19 direction 12","near 19/0/12",go(53,14,190,RAMP,LOCAL,2));
  t("300 m: 19","near 19/0/0",go(53,52,300,RAMP,GEN,2));
  t("301 m: 17","near 17/0/12",go(53,13,301,RAMP,GEN,2));
  t("exit left, keep left: 20 direction 36","near 20/0/36",go(52,13,190,RAMP,GEN,2));
  t("exit left, keep right: 20 direction 0","near 20/0/0",go(52,14,190,RAMP,GEN,2));
  t("three ways at the fork, the phone's side not clear: 17 stays","near 17/0/12",go(53,13,190,RAMP,GEN,3));

  more=50;t("another fork 50 m on, the first at the phone's distance: 19","near 19/0/0",go(53,13,190,RAMP,GEN,2));
  more=15;t("another one 15 m on, not clear which: 17 stays","near 17/0/12",go(53,13,190,RAMP,GEN,2));more=0;
  ren=true;t("the phone gives the exit a new number at 590 m: 19 all along","near 19/0/0",go(53,13,190,RAMP,GEN,2));ren=false;
  System.out.println(bad==0?"MapT370 ok":"MapT370: "+bad+" WRONG");System.exit(bad==0?0:1);}}
