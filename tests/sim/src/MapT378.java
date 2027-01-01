package epp;import java.util.*;
/** 1.2.2 (approvals 377, 378 and 358): a keep right and the slight turns at a plain fork with the side streets the engine's maths gives them, a roundabout with its ways
 *  out by the map. Made-up roads, those of MapT376 and MapT328 */
public class MapT378 extends MapT376{
 static void has(String w,String want,String s){ck(w,s.contains(want),s);}
 static void not(String w,String no,String s){ck(w,!s.contains(no),s);}
 static double[] p(int deg){double a=Math.toRadians(deg);return new double[]{300*Math.sin(a),300*Math.cos(a)};}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);
  t("377: straight on, the other way 33 to the left","near 13/16386/3",go(14,p(-20),p(0),null,0));
  t("377: right 5, the other way 45 to the left","near 13/8194/3",go(14,p(-45),p(5),null,0));
  t("377: right 20, the other way straight on: as it was","near 13/3/3",go(14,p(0),p(20),null,0));
  t("377: three ways: as it was","near 13/3/3",go(14,p(-30),p(5),p(30),0));
  t("keep left, the other way 45 to the right","near 13/16388/45",go(13,p(-5),p(45),null,0));
  t("376: as it was","near 13/16385/45",go(13,p(-33),p(0),null,0));
  t("378: slight left 45, straight on passed by","near 13/8193/42",go(49,p(-45),p(0),null,0));
  t("378: slight right 45, straight on and right 90 passed by","near 13/21/6",go(50,p(0),p(45),p(90),0));
  t("378: slight left 45, right 45 passed by","near 13/8196/42",go(49,p(-45),p(45),null,0));
  t("378: two ways on the turn's side: as it was","near 13/8192/42",go(49,p(-30),p(-60),p(0),0));
  t("378: none on the turn's side: as it was","near 13/4/6",go(50,p(-45),p(0),null,0));
  MapT328.places(false);MapLib.OUTS=0;String s;int k=900;
  MapT328.ring(300,300,300);s=MapT328.drive(k+=3,30,-90,64,1,120,0,0,false);has("358: left, without the drive recorder: straight on and right as side streets","32/"+(1<<11|1|1<<4)+"/36",s);
  ck("358: one shape only",s.split(" 32/").length==2||s.replaceAll("@\\d+| \\d+(?= |$)","").split(" 32/").length<=3,s);
  MapT328.ring(300,300,300);s=MapT328.drive(k+=3,28,0,43,1,120,0,0,false);has("358: straight on","32/"+(1<<11|1|1<<4)+"/0",s);
  MapT328.ring(300,300,300);s=MapT328.drive(k+=3,29,90,21,1,120,0,0,false);has("358: right","32/"+(1<<11|1|1<<4)+"/12",s);
  MapT328.ring(300,300,300);s=MapT328.drive(k+=3,31,180,80,1,120,0,0,false);has("358: back where it came from","32/"+(1<<8|1<<11|1|1<<4)+"/27",s);
  MapT328.ring(300,300,300);MapLib.ONE.clear();s=MapT328.drive(k+=3,30,-90,64,1,120,0,0,false);has("358: no ring by the map: the picture of before","32/2065/36",s);
  MapT328.ring(300,300,300);MapLib.OSLOW=30;s=MapT328.drive(k+=3,30,-90,64,1,120,0,0,false);MapLib.OSLOW=0;has("358: slow reads, in parts","32/"+(1<<11|1|1<<4)+"/36",s);
  MapLib.OUTS=-40;MapT328.ring(300,300,300);s=MapT328.drive(k+=3,30,-90,64,1,120,0,0,false);has("358: the engine does not give the roads: the picture of before","32/2065/36",s);MapLib.OUTS=0;
  // the way in and the way out apart (an island), where the picture of before has no side streets
  MapT168.rest();MapT168.clear();MapLib.ONE.clear();int R=20;int[][] v={{180,0},{160,1},{100,2},{80,3},{10,4},{-10,5},{-80,6},{-100,7},{-160,8}};
  MapLib.node("m1",R*Math.sin(Math.toRadians(160)),R*Math.cos(Math.toRadians(160)));String[] r=new String[8];r[0]="m1";for(int i=2;i<=8;i++){double a=Math.toRadians(v[i][0]);r[i-1]="r"+i;MapLib.node(r[i-1],R*Math.sin(a),R*Math.cos(a));}
  MapLib.road("m0","m1");for(int i=0;i<8;i++)MapLib.ONE.add(MapLib.road(r[i],r[(i+1)%8]).id);
  String[] out={"r3","r5","r7"},in={"r2","r4","r6"};int[] dg={90,0,-90};for(int i=0;i<3;i++){double a=Math.toRadians(dg[i]);MapLib.node("j"+i,80*Math.sin(a),80*Math.cos(a));MapLib.node("k"+i,400*Math.sin(a),400*Math.cos(a));
   MapLib.ONE.add(MapLib.road(out[i],"j"+i).id);MapLib.ONE.add(MapLib.road("j"+i,in[i]).id);MapLib.road("j"+i,"k"+i);}
  s=MapT328.drive(k+=3,30,-90,90,1,300,0,0,false);has("358: ways in and out apart","32/"+(1<<11|1|1<<4)+"/36",s);
  System.out.println(bad==0?"MapT378 ok":"MapT378: "+bad+" WRONG");System.exit(bad==0?0:1);}}
