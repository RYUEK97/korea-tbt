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
 static void other(){for(MapLib.L l:MapLib.R)if(l.a.equals("m1")&&l.b.equals("JL")){l.a="JL";l.b="m1";MapLib.ONE.add(l.id);}}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT173.gap=MapT168.gap=420;String s;
  MapT168.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");s=null;
  fork(false,true);s=drive(0);ck("342 a fork on the way, a right turn on one way only: its junction",s.matches(".*13/(?!16/)\\d+/1[123]@.*"),s+" | "+StockMapLookahead.bend);
  fork(true,true);s=drive(0);ck("342 a right turn on both: neither",!s.matches(".*13/(?!16/)\\d+/.*"),s);
  // 404: the way to the left is the other side of a divided road: it may not be entered from the fork
  long outs=MapLib.OUTS;MapLib.OUTS=0;fork(true,true);other();s=drive(0);ck("404 a right turn on both, the left way may not be entered: the junction on the right",s.matches(".*13/(?!16/)\\d+/1[123]@3[45]\\d.*")&&StockMapLookahead.bend.contains("shut"),s+" | "+StockMapLookahead.bend);
  MapLib.OUTS=-5;fork(true,true);other();s=drive(0);ck("404 the roads' directions not known: neither, as before",!s.matches(".*13/(?!16/)\\d+/.*"),s);MapLib.OUTS=0;
  fork(true,true);other();for(MapLib.L l:MapLib.R)if(l.a.equals("m1")&&l.b.equals("JR")){l.a="JR";l.b="m1";MapLib.ONE.add(l.id);}s=drive(0);ck("404 no way on that may be entered: as before",!s.matches(".*13/(?!16/)\\d+/.*"),s);MapLib.ONE.clear();
  // 405: two junctions 14 m apart, the phone's distance is the first one's; its road to the right leads to the junction only
  for(int one=0;one<2;one++){MapT168.clear();MapLib.ONE.clear();MapLib.node("m1",0,0);MapLib.node("m2",0,14);MapLib.node("m3",0,300);MapLib.node("E1",200,-80);MapLib.node("E",200,0);MapLib.road("m0","m1");MapLib.road("m1","m2");MapLib.L no=MapLib.road("E1","m1");MapLib.road("m2","m3");MapLib.road("m2","E");if(one>0)MapLib.ONE.add(no.id);
   s=drive(0);String n=String.valueOf(StockMapJunction.node());ck(one>0?"405 the nearer junction's right road may not be entered: the next one":"405 both may be entered: the nearer one",n.endsWith(":"+(MapLib.pt("m"+(one+1))[1])),s+" | "+n+" "+StockMapLookahead.lastReason+" "+StockMapLookahead.nodes+" "+StockMapJunction.diagnostic());}
  // two roads to the right at one junction
  for(int one=0;one<2;one++){MapT168.clear();MapLib.ONE.clear();MapLib.node("m1",0,0);MapLib.node("m3",0,300);MapLib.node("E1",200,-60);MapLib.node("E",200,60);MapLib.road("m0","m1");MapLib.road("m1","m3");MapLib.L no=MapLib.road("E1","m1");MapLib.road("m1","E");if(one>0)MapLib.ONE.add(no.id);
   s=drive(0);ck(one>0?"405 one of two roads to the right may not be entered: the other one, both drawn":"405 two roads to the right, both may be entered: neither",one>0?last(s).matches("13/\\d+/(9|10)")&&Integer.bitCount(Integer.parseInt(last(s).split("/")[1]))==3:!s.matches(".*13/(?!16/)\\d+/.*"),s);}
  for(int one=0;one<2;one++){MapT168.clear();MapLib.ONE.clear();MapLib.OUTS=one>0?0:-5;MapLib.node("m1",0,0);MapLib.node("m3",0,300);MapLib.node("E1",200,0);MapLib.road("m0","m1");MapLib.road("m1","m3");MapLib.ONE.add(MapLib.road("E1","m1").id);
   s=drive(0);ck(one>0?"405 the only road to the right may not be entered: the arrow alone":"405 not known: as before",one>0!=s.matches(".*13/(?!16/)\\d+/12@.*"),s);}
  MapLib.ONE.clear();MapLib.OUTS=outs;
  fork(false,false);s=drive(0);ck("342 on neither: the arrow alone",!s.matches(".*13/(?!16/)\\d+/.*"),s);
  // 344: a junction with a road to the left 32 m before the one with the right turn; the phone's distance is the nearer one's
  MapT168.clear();MapLib.node("m1",0,-32);MapLib.node("m2",0,0);MapLib.node("m3",0,300);MapLib.node("W",-200,-32);MapLib.node("E",200,0);MapLib.road("m0","m1");MapLib.road("m1","m2");MapLib.road("m1","W");MapLib.road("m2","m3");MapLib.road("m2","E");
  s=drive(0);String q=s;ck("344 the phone's distance at the right turn: its road to the right, no road to the left",s.contains("13/")&&s.matches(".*/12@.*"),s);
  s=drive(-32);ck("344 the phone's distance at the junction before it: the same shape",last(s).equals(last(q)),s);
  System.out.println(bad==0?"MapT342 ok":"MapT342 PROBLEMS "+bad);System.exit(bad==0?0:1);}
 static String last(String s){s=s.substring(s.lastIndexOf(' ')+1);return s.substring(0,s.indexOf('@'));}
}
