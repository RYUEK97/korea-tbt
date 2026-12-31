package epp;import java.util.*;
/** 1.1.2, approvals 342 and 344, made-up roads. 342: a fork on the way to the turn, where the walk cannot tell which way goes on: every way is read, and the
 *  junction that fits the turn counts when only one way has it. 344: a junction near the phone's distance without a road on the turn's side is not the one. */
public class MapT342{static int bad,k=100;
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 /** a right turn from 400 m: the near pictures in turn, picture/streets/direction@metres */
 static String drive(double off)throws Exception{k+=10;String o="",was="";for(int m=400;m>=170;m-=5){int[] r=MapT173.frame(k,2,(int)(m+off),"\uac00\uae38",-1,0,"");int[] q=KorTbt.turn(66,k,2,0,0,0,(int)(m+off),1,"","\uac00\uae38",null);
   String c=q[3]>0?q[0]+"/"+q[1]+"/"+q[2]:"far";if(!c.equals(was))o+=" "+c+"@"+m;was=c;}MapT168.rest();return o.trim();}
 /** the way in comes to a fork at y -150: L goes up to JL, R to JR, both 150 m on; right: which of them has a road to the right */
 static void fork(boolean left,boolean right)throws Exception{MapT168.clear();MapLib.node("m1",0,-150);MapLib.road("m0","m1");
  MapLib.node("JL",-28,-3);MapLib.node("JR",28,-3);MapLib.road("m1","JL");MapLib.road("m1","JR");
  for(int s=-1;s<2;s+=2){String j=s<0?"JL":"JR";MapLib.node(j+"N",s*60,250);MapLib.road(j,j+"N");MapLib.node(j+"W",s*28-200,60);MapLib.road(j,j+"W");if(s<0?left:right){MapLib.node(j+"E",s*28+200,-60);MapLib.road(j,j+"E");}}}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT173.gap=MapT168.gap=420;String s;
  MapT168.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");s=null;
  fork(false,true);s=drive(0);ck("342 a fork on the way, a right turn on one way only: its junction",s.matches(".*13/(?!16/)\\d+/1[123]@.*"),s+" | "+StockMapLookahead.bend);
  fork(true,true);s=drive(0);ck("342 a right turn on both: neither",!s.matches(".*13/(?!16/)\\d+/.*"),s);
  fork(false,false);s=drive(0);ck("342 on neither: the arrow alone",!s.matches(".*13/(?!16/)\\d+/.*"),s);
  // 344: a junction with a road to the left 32 m before the one with the right turn; the phone's distance is the nearer one's
  MapT168.clear();MapLib.node("m1",0,-32);MapLib.node("m2",0,0);MapLib.node("m3",0,300);MapLib.node("W",-200,-32);MapLib.node("E",200,0);MapLib.road("m0","m1");MapLib.road("m1","m2");MapLib.road("m1","W");MapLib.road("m2","m3");MapLib.road("m2","E");
  s=drive(0);String q=s;ck("344 the phone's distance at the right turn: its road to the right, no road to the left",s.contains("13/")&&s.matches(".*/12@.*"),s);
  s=drive(-32);ck("344 the phone's distance at the junction before it: the same shape",last(s).equals(last(q)),s);
  System.out.println(bad==0?"MapT342 ok":"MapT342 PROBLEMS "+bad);System.exit(bad==0?0:1);}
 static String last(String s){s=s.substring(s.lastIndexOf(' ')+1);return s.substring(0,s.indexOf('@'));}
}
