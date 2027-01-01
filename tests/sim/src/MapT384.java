package epp;import java.util.*;
/** 1.2.2 (approvals 383 and 384): a junction merged from a loop drawn by the first road of the way, where that road leads round the loop to our way out; a keep at a fork
 *  whose first metres turn more than 60 degrees. And approval 343 at the angles of a crossing of five roads (386). Made-up roads */
public class MapT384 extends MapT376{static int kk=500;
 static double[] q(double deg,double m){double a=Math.toRadians(deg);return new double[]{m*Math.sin(a),m*Math.cos(a)};}
 static void nd(String n,double e,double no){MapLib.node(n,e,no);}
 static MapLib.L one(String a,String b){MapLib.L l=MapLib.road(a,b);MapLib.ONE.add(l.id);return l;}
 /** a slip road from A (the way in from the south) to C on the cross road; s 1 right, -1 left; how: 0 as found, 1 the slip road is one way toward the car, 2 the way out at B's own corner, 3 no stock reads */
 static String slip(int type,int s,int how)throws Exception{KorTbt.end(MapT168.c);Thread.sleep(2200);MapT168.rest();MapT168.clear();MapLib.KINDS.clear();MapLib.ONE.clear();MapLib.MID.clear();MapLib.OUTS=how==3?-40:0;
  nd("m1",0,0);MapLib.L in=MapLib.road("m0","m1");nd("B",0,50);nd("C",s*33.7,50);nd("E",s*300,50);nd("W",-s*300,50);nd("N",0,350);nd("D",-s*136,267);
  MapLib.road("m1","B");if(how==1)one("C","m1");else one("m1","C");MapLib.road("B","C");MapLib.road("C","E");MapLib.road("B","W");MapLib.road("B","N");one("D","m1");
  StringBuilder b=new StringBuilder();String p="";int k=++kk*10;for(int m=1400;m>=20;m-=30){pos(in,3000-m);String x=s(frame(k,type,m,0,"가길",0,0,""));if(!x.equals(p)){b.append(" {"+m+"m} "+x+";");p=x;}}MapLib.ONE.clear();MapLib.OUTS=-40;return b.toString();}
 /** a fork: own way first metres at a1, then to a2 at 50 m and on; the other b1, b2 */
 static String fork(int type,double a1,double a2,double b1,double b2)throws Exception{KorTbt.end(MapT168.c);Thread.sleep(2200);MapT168.rest();MapT168.clear();MapLib.KINDS.clear();MapLib.MID.clear();
  nd("m1",0,0);MapLib.L in=MapLib.road("m0","m1");double[] x=q(a2,300),y=q(b2,300);nd("a",x[0],x[1]);nd("b",y[0],y[1]);MapLib.L u=MapLib.road("m1","a"),v=MapLib.road("m1","b");
  if(a1!=a2)MapLib.MID.put(u.id,new double[][]{q(a1,8),q(a2,50)});if(b1!=b2)MapLib.MID.put(v.id,new double[][]{q(b1,8),q(b2,50)});
  StringBuilder b=new StringBuilder();String p="";int k=++kk*10;for(int m=1400;m>=20;m-=30){pos(in,3000-m);String z=s(frame(k,type,m,0,"가길",0,0,""));if(!z.equals(p)){b.append(" {"+m+"m} "+z+";");p=z;}}MapLib.MID.clear();return b.toString();}
 static String five(int type,double... w)throws Exception{KorTbt.end(MapT168.c);Thread.sleep(2200);MapT168.rest();MapT168.clear();MapLib.KINDS.clear();nd("m1",0,0);MapLib.L in=MapLib.road("m0","m1");int i=0;for(double d:w){double[] x=q(d,300);nd("w"+i,x[0],x[1]);MapLib.road("m1","w"+i++);}
  StringBuilder b=new StringBuilder();String p="";int k=++kk*10;for(int m=1400;m>=20;m-=30){pos(in,3000-m);String z=s(frame(k,type,m,0,"가길",0,0,""));if(!z.equals(p)){b.append(" {"+m+"m} "+z+";");p=z;}}return b.toString();}
 static void e(String w,String want,String g){ck(w,g.contains("near "+want+";"),g);}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);gap=420;MapT168.gap=gap;
  e("383: right over a slip road of 34 degrees: the stock's 16389/6","13/16389/6",slip(2,1,0));
  e("383: the same to the left","13/8195/42",slip(1,-1,0));
  e("383: the slip road is one way toward the car: as it was","13/18449/12",slip(2,1,1));
  e("383: the stock's reads are not there: as it was","13/18449/12",slip(2,1,3));
  e("383: left, past the slip road on the right: as it was","13/18449/36",slip(1,1,0));
  e("384: keep right, 72 in the first metres, 32 after 50 m: the stock's 9/9","13/9/9",fork(14,72,32,-2,-15));
  e("384: keep left the same way","13/4097/39",fork(13,-72,-32,2,15));
  e("384: keep right, the other way 93 to the left at first","13/2050/3",fork(14,-4,10,-93,-45));
  e("384: a side road of 90 degrees at a keep left: as it was","13/16386/45",fork(13,0,0,90,90));
  e("384: a way out of 80 degrees, no fork: as it was","13/3/3",fork(14,80,80,0,0));
  e("386: five roads, 98, -92, -1 and 60: the stock's 2073/12","13/2073/12",five(2,98,-92,-1,60));
  System.out.println(bad==0?"MapT384 ok":"MapT384: "+bad+" WRONG");System.exit(bad==0?0:1);}}
