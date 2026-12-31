package epp;import android.content.*;import java.util.*;
/** 1.1.3, approval 346: an underpass's picture read ahead stays until the map's place is on the new road, 8 s at most (5 s until 1.1.2). Made-up roads: right at m1 (north 0) into an east road, 300 m on a keep right at R. Straight on, the old road goes on
 *  north to another crossroads N at nd m. After the turn the car's map place stays lag seconds on the old road (it goes on north), then it is on the east road. */
public class MapT346{static int bad,k=100;static int G=420;static boolean under;static StringBuilder o;static String was;static double t;static int wrongMs,plainMs;static String right;
static void ap(int len)throws Exception{for(int m=640;m>=40;m-=30)MapT173.frame(k,2,m,"가길",14,len,"나길");}
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static MapLib.L of(String a,String b){for(MapLib.L l:MapLib.R)if(l.a.equals(a)&&l.b.equals(b))return l;return null;}
 static void world(int nd,int len)throws Exception{MapT173.world(len);MapLib.R.remove(of("m1","m2"));MapLib.R.removeIf(l->l.a.equals("R"));
  // the new road: a plain fork at R; the old road straight on: an underpass fork by the code nd m on (under: the other way round)
  MapLib.node("RS",len+300,-5);MapLib.node("RB",len+280,-90);MapLib.L rs=MapLib.road("R","RS"),rb=MapLib.road("R","RB");if(under){MapLib.code(of("m1","R"),rs,1,18);MapLib.code(of("m1","R"),rb,3,12);}
  MapLib.node("N",0,nd);MapLib.L in=MapLib.road("m1","N");MapLib.node("NS",0,nd+300);MapLib.node("NB",75,nd+290);MapLib.L a=MapLib.road("N","NS"),b=MapLib.road("N","NB");if(!under){MapLib.code(in,a,1,18);MapLib.code(in,b,3,12);}}
 static void pos(String a,String b,double along,double x,double y,int h)throws Exception{MapLib.L l=of(a,b);MapLib.at=l.id;MapLib.dir=1;MapLib.along=along;Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";
  g.putExtra(X+"LAT",Sim.lat(y)).putExtra(X+"LON",127.0+x/(6371000*Math.cos(Math.toRadians(37)))*180/Math.PI);g.putExtra(X+"HEADING",h);MapRead.position(g);}
 /** shape shown over time after the first turn; stay: the place never comes onto the east road */
 static String run(int nd,int len,int off,double lag,boolean ahead,String stay)throws Exception{world(nd,len);k+=640;o=new StringBuilder();was="";wrongMs=plainMs=0;
  if(ahead)ap(len);else for(int m=640;m>=40;m-=30)MapT173.frame(k,2,m,"가길",-1,0,"");
  double v=6;for(double s=0;s*v<len-8;s+=G/1000.0){double e=s*v;if(s<lag)pos("m1","N",Math.min(e,nd-3),0,Math.min(e,nd-3),20);else if(stay!=null)pos("m1",stay,Math.min(e,290),0,0,90);else pos("m1","R",e,e,0,90);
   int shown=(int)Math.max(1,len-e+off);MapT168.ask=null;KorTbt.seen(shown,shown+" m");KorTbt.between(len);KorTbt.trip(-1);int[] r=KorTbt.turn(66,k+192,14,0,0,0,shown,1,"","나길",null);KorTbt.none();KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);MapT173.answer();
   int[] q=KorTbt.turn(66,k+192,14,0,0,0,shown,1,"","나길",null);String c=q[3]>0?q[0]+"/"+q[1]+"/"+q[2]:"far";if(!c.equals(was)){o.append(' ').append(c).append('@').append(String.format("%.1fs",s));was=c;}
   SimClock.sleep(G);}
  MapT168.rest();return o.toString().trim();}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT173.gap=MapT168.gap=420;
  for(boolean ah:new boolean[]{true,false})for(double lag:new double[]{2.1,4.1,5,6,7,9}){G=420;under=true;System.out.println("own underpass ahead "+ah+" lag "+lag+" ["+run(300,300,0,lag,ah,null)+"]");}
  System.exit(0);}
}
