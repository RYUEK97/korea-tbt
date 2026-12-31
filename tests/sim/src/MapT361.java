package epp;import java.util.*;
/** 1.2.0, approvals 361 and 362, made-up roads. 361: the way parts, both ways come to a junction with a road to the left, at different distances; which one
 *  fits the phone's distance turns over. 362: the last road before the junction bends to the side of the turn. */
public class MapT361{static int bad,k=100;
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 /** a left turn from m1 to m2 metres: the near pictures in turn, picture/streets/direction@metres; off: the phone's distance is so much more until 330 m */
 static String drive(int from,int to,double off,int stand)throws Exception{k+=10;String o="",was="";for(int m=from;m>=to;m-=5)for(int i=0;i<(m==to?stand:1);i++){int s=(int)(m+(m>330?off:0));MapT173.frame(k,1,m,"가길",-1,0,"");MapT168.at(-m);int[] q=KorTbt.turn(71,k,1,0,0,0,s,1,"","가길",null);
   String c=q[3]>0?q[0]+"/"+q[1]+"/"+q[2]:"far";if(!c.equals(was))o+=" "+c+"@"+m;was=c;}WHY=StockMapLookahead.lastReason+StockMapLookahead.bend+" / "+StockMapJunction.diagnostic()+" / "+StockMapJunction.refused()+" / "+StockMapJunction.bend()+" / "+StockMapJunction.streets();MapT168.rest();return o.trim();}static String WHY;
 /** one update, the phone's distance not the car's */
 static String part(int[] shown,double car)throws Exception{k+=10;String o="",was="";for(int s:shown){MapT168.at(car);MapT168.ask=null;MapT168.lastAnswer=null;KorTbt.seen(s,s+" m");KorTbt.between(0);KorTbt.trip(-1);KorTbt.turn(71,k,1,0,0,0,s,1,"","가길",null);KorTbt.none();KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);
   MapT173.answer();Thread.sleep(700);int[] q=KorTbt.turn(71,k,1,0,0,0,s,1,"","가길",null);String c=q[3]>0?q[0]+"/"+q[1]+"/"+q[2]:"far";if(!c.equals(was))o+=" "+c;was=c;}MapT168.rest();return o.trim();}
 static int bits(String s){return Integer.bitCount(Integer.parseInt(s.split("/")[1]));}
 static String last(String s){s=s.substring(s.lastIndexOf(' ')+1);return s.contains("@")?s.substring(0,s.indexOf('@')):s;}
 static MapLib.L bend(double[]... mid)throws Exception{MapT168.clear();MapLib.MID.clear();MapLib.node("m1",0,-60);MapLib.road("m0","m1");MapLib.node("mJ",-35,-12);MapLib.L l=MapLib.road("m1","mJ");MapLib.MID.put(l.id,mid);return l;}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT173.gap=MapT168.gap=420;String s;
  // the way parts at y -200: left to JL, 120 m on, a sharp left there; right to JR, 155 m on, a plain left
  MapT168.clear();MapLib.node("m1",0,-200);MapLib.road("m0","m1");MapLib.node("JL",-20,-82);MapLib.node("JR",25,-47);MapLib.road("m1","JL");MapLib.road("m1","JR");
  MapLib.node("a",-90,-150);MapLib.node("b",-40,100);MapLib.node("c",-190,10);MapLib.node("d",50,170);MapLib.road("JL","a");MapLib.road("JL","b");MapLib.road("JR","c");MapLib.road("JR","d");
  String x=part(new int[]{220,220,220,220},-300),y=part(new int[]{255,255,255,255},-300);
  ck("361 each alone: its own shape",x.startsWith("13/")&&y.startsWith("13/")&&!last(x).equals(last(y)),x+" | "+y);
  s=part(new int[]{220,220,220,255,255,255,255},-300);ck("the one that fits first is drawn at once, the other one takes its place",s.equals(last(x)+" "+last(y)),s+" | "+WHY);
  s=part(new int[]{220,220,220,255,220,255,220,255,220},-300);ck("in turn: no to and fro",s.equals(last(x)),s+" | "+WHY);
  // 362
  bend(new double[]{-3,-40},new double[]{-15,-18});MapLib.node("e",-180,-54);MapLib.node("f",60,40);MapLib.road("mJ","e");MapLib.road("mJ","f");
  s=drive(300,20,0,3);ck("362 the last road bends left by about 60 degrees, the way out goes on straight there: a left turn, the other road beside it; the same when the car is on that road itself",s.contains("13/")&&Integer.parseInt(last(s).split("/")[2])>=33&&Integer.parseInt(last(s).split("/")[2])<=39&&bits(last(s))==2,s+" | "+WHY);
  // the same junction, the way comes straight: the junction's own angle
  MapT168.clear();MapLib.MID.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");MapLib.node("e",-86,123);MapLib.node("f",130,60);MapLib.road("m1","e");MapLib.road("m1","f");
  s=drive(300,60,0,3);ck("  a slight way out to the left, no bend before it: the junction's own angle",s.contains("13/")&&Integer.parseInt(last(s).split("/")[2])>=41,s+" | "+WHY);
  // a real left turn after a bend to the left: its own angle stays
  bend(new double[]{-3,-40},new double[]{-15,-18});MapLib.node("e",-70,-127);MapLib.node("f",-160,25);MapLib.road("mJ","e");MapLib.road("mJ","f");
  s=drive(300,60,0,3);ck("  a left turn of 90 degrees at the junction itself, bent way: 90 stays",s.contains("13/")&&last(s).matches("13/\\d+/3[4-7]"),s+" | "+WHY);MapLib.MID.clear();
  System.out.println(bad==0?"MapT361 ok":"MapT361 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
