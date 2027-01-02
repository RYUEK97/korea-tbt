package epp;
/** 1.2.2 (approval 380), and a sharp turn's far picture stays the phone's; straight on at a plain junction with the ways passed by, as the engine's maths draws them. Made-up roads, those of MapT376 */
public class MapT380 extends MapT376{
 static double[] p(int deg){double a=Math.toRadians(deg);return new double[]{300*Math.sin(a),300*Math.cos(a)};}
 static String halves()throws Exception{KorTbt.end(MapT168.c);Thread.sleep(2200);MapT168.rest();MapT168.clear();MapLib.KINDS.clear();
  MapLib.node("m1",0,0);MapLib.node("h",0,25);MapLib.node("a",300,0);MapLib.node("b",-300,25);MapLib.node("e",0,400);MapLib.L in=MapLib.road("m0","m1");MapLib.road("m1","a");MapLib.road("m1","h");MapLib.road("h","b");MapLib.road("h","e");
  StringBuilder q=new StringBuilder();String p="";for(int m=1400;m>=20;m-=30){pos(in,3000-m);String x=s(frame(9990,3,m,0,"가길",0,0,""));if(!x.equals(p)){q.append(" {"+m+"m} "+x+";");p=x;}}return q.toString();}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);
  t("a way to the right at 30","near 13/3/0",go(3,p(0),p(30),null,0));
  t("a way to the left at 30","near 13/16385/0",go(3,p(0),p(-30),null,0));
  t("a crossroads","near 13/2065/0",go(3,p(0),p(90),p(-90),0));
  t("Naver's 5","near 13/3/0",go(5,p(0),p(30),null,0));
  t("two ways alike: as it was","near 13/1/0",go(3,p(-15),p(15),null,0));
  t("none straight on: as it was","near 13/1/0",go(3,p(-60),p(60),null,0));
  t("a wide road's two halves, one way at each: as it was","near 13/1/0",halves());
  String y;
  for(int[] q:new int[][]{{47,-100,0},{47,-112,0},{47,-135,0},{48,100,0},{48,112,0},{48,135,0}}){y=go(q[0],p(q[1]),p(0),null,0);ck("sharp, its far picture by the phone alone: "+q[1],q[2]==0?!y.contains("FAR 70")&&!y.contains("FAR 67"):y.contains("FAR "+q[2]+";"),y);}
  System.out.println(bad==0?"MapT380 ok":"MapT380: "+bad+" WRONG");System.exit(bad==0?0:1);}}
