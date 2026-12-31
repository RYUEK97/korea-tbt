package epp;import android.content.*;import java.util.*;
/** 1.1.3, approval 347: MapT345 as CarPlay really sends it: the new turn's number comes first beside the old turn's last metres. Made-up roads: right at m1 (north 0) into an east road, 300 m on a keep right at R. Straight on, the old road goes on
 *  north to another crossroads N at nd m. After the turn the car's map place stays lag seconds on the old road (it goes on north), then it is on the east road. */
public class MapT345W{static int bad,k=6400;static int G=420;static boolean under;static StringBuilder o;static String was;static double t;static int wrongMs,plainMs;static String right;
static void ap(int len)throws Exception{for(int m=640;m>=20;m-=20)MapT173.frame(k,2,m,"가길",14,len,"나길");}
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
  if(ahead)ap(len);else for(int m=640;m>=20;m-=20)MapT173.frame(k,2,m,"가길",-1,0,"");
  double v=6;double S0=0;for(int w=0;w<Integer.getInteger("stand",2);w++){pos("m1","N",Math.min(1+w,nd-3),0,Math.min(1+w,nd-3),20);MapT168.ask=null;KorTbt.seen(20,"20 m");KorTbt.between(len);KorTbt.trip(-1);KorTbt.turn(66,k+192,14,0,0,0,20,1,"","나길",null);KorTbt.none();KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);MapT173.answer();int[] q=KorTbt.turn(66,k+192,14,0,0,0,20,1,"","나길",null);String c="old m:"+(q[3]>0?q[0]+"/"+q[1]+"/"+q[2]:"far");if(!c.equals(was)){o.append(' ').append(c);was=c;}SimClock.sleep(420);}was="";
  o.append(" |");for(double s=0;s*v<len-8;s+=G/1000.0){double e=s*v;if(s<lag)pos("m1","N",Math.min(e,nd-3),0,Math.min(e,nd-3),20);else if(stay!=null)pos("m1",stay,Math.min(e,290),0,0,90);else pos("m1","R",e,e,0,90);
   int shown=(int)Math.max(1,len-e+off);MapT168.ask=null;KorTbt.seen(shown,shown+" m");KorTbt.between(len);KorTbt.trip(-1);int[] r=KorTbt.turn(66,k+192,14,0,0,0,shown,1,"","나길",null);KorTbt.none();KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);MapT173.answer();
   int[] q=KorTbt.turn(66,k+192,14,0,0,0,shown,1,"","나길",null);String c=q[3]>0?q[0]+"/"+q[1]+"/"+q[2]:"far";if(!c.equals(was)){o.append(' ').append(c).append('@').append(String.format("%.1fs",s));was=c;}
   SimClock.sleep(G);}
  MapT168.rest();return o.toString().trim();}
 static String run0(int a,int b,int c,double d,boolean e,String f)throws Exception{String r=run(a,b,c,d,e,f);return r.substring(r.indexOf('|')+1).trim();}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT173.gap=MapT168.gap=420;
  for(int gap:new int[]{420,1000})for(boolean ah:new boolean[]{true,false})for(int nd:new int[]{300,270})for(double lag:new double[]{0,0.4,0.9,1.3,2.1,4.1}){G=gap;under=false;String s=run0(nd,300,0,lag,ah,null);
   ck("every "+gap+" ms, "+(ah?"":"not ")+"read ahead, the old road's fork at "+nd+" m, the place "+lag+" s on it: never its underpass",s.equals("13/3/3@0.0s"),s);}
  for(boolean ah:new boolean[]{true,false})for(double lag:new double[]{0,0.9,2.1,4.1}){G=420;under=true;String s=run0(300,300,0,lag,ah,null);
   ck("the new road's own underpass, "+(ah?"":"not ")+"read ahead, the place "+lag+" s on the old road: "+(ah||lag==0?"at once":"once the place is on the new road"),
    ah||lag==0?s.equals("46/0/12@0.0s"):s.matches("13/3/3@0\\.0s 46/0/12@\\d\\.\\ds")&&Double.parseDouble(s.replaceAll(".*@|s$",""))<=lag+0.5,s);}
  System.out.println(bad==0?"MapT345W ok":"MapT345W PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
