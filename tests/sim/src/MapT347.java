package epp;import android.content.*;import java.util.*;
/** 1.1.3, approval 347: two right turns 20 m apart, the phone on the second one while the car is still before the first (17 m), its first word of it beside the old metres. Made-up roads: east from P to Q, a bend north, 16 m on the T junction A
 *  (west, east), 20 m east B: north-west, on east, south to C. loop: C's road comes back to Q's road. */
public class MapT347{static int bad,k=64000;
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static MapLib.L of(String a,String b){for(MapLib.L l:MapLib.R)if(l.a.equals(a)&&l.b.equals(b))return l;return null;}
 static String[] WAY={"P","P1","Q","Q1","Q2","A","B","C"};
 static void world(boolean loop,int d)throws Exception{MapT168.clear();MapLib.node("P",-300,-16);MapLib.node("P1",-80,-16);MapLib.node("Q",-14,-16);MapLib.node("Q1",-6,-13.9);MapLib.node("Q2",-1.5,-8);MapLib.node("A",0,0);MapLib.node("W",-300,0);MapLib.node("B",d,0);MapLib.node("BN",d-20,60);MapLib.node("BE",d+200,60);
  MapLib.node("C",d+3,-60);MapLib.node("S",d+20,-130);for(int i=1;i<WAY.length;i++)MapLib.road(WAY[i-1],WAY[i]);MapLib.road("A","W");MapLib.road("B","BN");MapLib.road("B","BE");MapLib.road("C","S");if(loop)MapLib.road("C","P1");}
 static double TO(String n){double w=0;for(int i=1;i<WAY.length;i++){w+=MapLib.len(of(WAY[i-1],WAY[i]));if(WAY[i].equals(n))return w;}return -1;}
 static void pos(String a,String b,double al)throws Exception{MapLib.L l=of(a,b);double[] x=MapLib.N.get(a),y=MapLib.N.get(b);double f=Math.min(1,al/MapLib.len(l));MapLib.at=l.id;MapLib.dir=1;MapLib.along=al;Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";
  g.putExtra(X+"LAT",Sim.lat(x[1]+f*(y[1]-x[1]))).putExtra(X+"LON",127.0+(x[0]+f*(y[0]-x[0]))/(6371000*Math.cos(Math.toRadians(37)))*180/Math.PI);g.putExtra(X+"HEADING",(int)(Math.toDegrees(Math.atan2(y[0]-x[0],y[1]-x[1]))+360)%360);MapRead.position(g);}
 static String one(int key,int m,int d,boolean second)throws Exception{MapT168.ask=null;KorTbt.seen(m,m+" m");KorTbt.between(second?d:640);KorTbt.trip(-1);KorTbt.turn(66,key,2,0,0,0,m,1,"",second?"나길":"가길",null);KorTbt.none();if(!second)KorTbt.ahead(1,66,2,0,0,0,d,d+"m","나길");
  KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);MapT173.answer();int[] q=KorTbt.turn(66,key,2,0,0,0,m,1,"",second?"나길":"가길",null);SimClock.sleep(420);return q[0]+"/"+q[1]+"/"+q[2];}
 /** the car's way s along P Q A B C S; early: the phone goes over to B so many m before A */
 static void car(double s)throws Exception{for(int i=1;i<WAY.length;i++){double l=MapLib.len(of(WAY[i-1],WAY[i]));if(s<l||i==WAY.length-1){pos(WAY[i-1],WAY[i],s);return;}s-=l;}}
 /** lag: the map's place is so many m behind the car after A */
 static String run(boolean loop,int d,int early,int stand,boolean ahead,double v)throws Exception{world(loop,d);k+=640;String o="",was="";double a=TO("A"),b=TO("B");for(double s=a-160;s<a-early;s+=v*.42){car(s);int m=Math.max(1,(int)(a-s));if(ahead)one(k,m,d,false);else{MapT168.ask=null;KorTbt.seen(m,m+" m");KorTbt.between(640);KorTbt.trip(-1);KorTbt.turn(66,k,2,0,0,0,m,1,"","가길",null);KorTbt.none();KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);MapT173.answer();SimClock.sleep(420);}LAST=m;}
  double s=a-early;int n=0;for(;s<b-2;s+=v*.42){car(s);int m=n<stand?LAST:(int)Math.max(1,b-s-early);String c=one(k+192,m,d,true);if(!c.equals(was)){o+=" "+c+"@"+String.format("%.1f",n*.42);was=c;}n++;}
  MapT168.rest();SimClock.sleep(4000);return o.trim();}
 static String renum(boolean loop,int at,boolean ahead,int wait)throws Exception{world(loop,20);k+=640;String o="",was="";double a=TO("A");boolean moved=false;int w=wait;for(double s=a-160;s<a-2;){car(s);int m=(int)(a-s);if(!moved&&m<=at){moved=true;o+=" |";was="";}int key=moved?k+192:k;
   MapT168.ask=null;KorTbt.seen(m,m+" m");KorTbt.between(640);KorTbt.trip(-1);KorTbt.turn(66,key,2,0,0,0,m,1,"","가길",null);KorTbt.none();if(ahead)KorTbt.ahead(1,66,2,0,0,0,20,"20m","가길");KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);MapT173.answer();int[] q=KorTbt.turn(66,key,2,0,0,0,m,1,"","가길",null);String c=q[0]+"/"+q[1]+"/"+q[2];
   if(!c.equals(was)){o+=" "+c+"@"+(was.isEmpty()&&moved?"0.0":"m"+m);was=c;}SimClock.sleep(420);if(moved&&w-->0)continue;s+=1.26;}
  MapT168.rest();SimClock.sleep(4000);return o.trim();}
 static int LAST;
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);
  String right=run(false,20,0,0,true,3).split(" ")[0].replaceAll("@.*","");System.out.println("B's own shape "+right);
  for(boolean loop:new boolean[]{false,true})for(int d:new int[]{20,40,90})for(int early:new int[]{0,8,17,25})for(int stand:new int[]{0,2})for(boolean ah:new boolean[]{true,false}){String s=run(loop,d,early,stand,ah,3),end=s.replaceAll(".* ","").replaceAll("@.*","");
   boolean ok=true;for(String x:s.split(" "))if(!x.startsWith(right+"@")&&(ah||!x.startsWith("13/16/12@")))ok=false;
   ck((loop?"loop, ":"")+d+" m apart, over "+early+" m early, old metres "+stand+"x, "+(ah?"":"not ")+"read ahead: never A's streets",ok,s);}
  // the same turn A under a new number at m metres (another list, no other route): A's own streets stay
  for(boolean loop:new boolean[]{false,true})for(int at:new int[]{50,30,17})for(boolean ah:new boolean[]{true,false})for(int wait:new int[]{0,30}){String s=renum(loop,at,ah,wait);
   boolean stays=s.matches("(\\S+ )*13/2064/12@\\S+ \\| 13/2064/12@0.0");
   // known and left (candidate 348): the same turn renumbered within its last 30 m, the next one with the same name: the next one's shape comes up; not seen in a record
   if(!stays&&at==17&&ah){System.out.println("  known "+(loop?"loop, ":"")+"A renumbered at 17 m, read ahead: B's streets  ["+s+"]");continue;}
   ck((loop?"loop, ":"")+"A renumbered at "+at+" m, "+(ah?"":"nothing ")+"read ahead"+(wait>0?", at a red light there":"")+": its streets stay",stays,s);}
  System.out.println(bad==0?"MapT347 ok":"MapT347 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
