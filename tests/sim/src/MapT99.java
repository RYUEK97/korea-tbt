package epp;import android.content.*;
/** 1.5.9.9, the map's side: the car's speed from the navigation's positions (MapRead.kmh), with the answers to KorTbt */
public class MapT99{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static void pos(double north,double east){Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",Sim.lat(north)).putExtra(X+"LON",127.0+east/(6371000*Math.cos(Math.toRadians(37)))*180/Math.PI);g.putExtra(X+"HEADING",0);MapRead.position(g);}
 /** n positions, every ms, v km/h to the north from s; returns where it ends */
 static double go(double s,double v,int n,long ms)throws Exception{long t0=System.nanoTime();for(int i=0;i<n;i++){pos(s+v/3.6*(System.nanoTime()-t0)/1e9,0);Thread.sleep(ms);}return s+v/3.6*(System.nanoTime()-t0)/1e9;}
 static int carV()throws Exception{java.lang.reflect.Field f=KorTbt.class.getDeclaredField("carV");f.setAccessible(true);return f.getInt(null);}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT.c);KorTbt.heading(0);
  System.out.println("code from "+MapRead.class.getProtectionDomain().getCodeSource().getLocation().getPath());
  ck("no position yet: not known",MapRead.kmh()==-1,""+MapRead.kmh());
  pos(-5000,0);ck("one position: not known",MapRead.kmh()==-1,""+MapRead.kmh());
  Thread.sleep(600);pos(-4990,0);ck("two positions 0.6 s apart: not yet (1.5 s at least)",MapRead.kmh()==-1,""+MapRead.kmh());
  double s=go(-4990,100,9,500);int v=MapRead.kmh();ck("a position every 0.5 s at 100 km/h: about 100",Math.abs(v-100)<=6,""+v);
  s=go(s,60,10,500);v=MapRead.kmh();ck("then 5 s at 60 km/h: about 60",Math.abs(v-60)<=4,""+v);
  s=go(s,30,60,100);v=MapRead.kmh();ck("a position every 0.1 s at 30 km/h for 6 s: about 30 (one in 0.25 s is kept)",Math.abs(v-30)<=3,""+v);
  for(int i=0;i<10;i++){pos(s,0);Thread.sleep(500);}v=MapRead.kmh();ck("standing for 5 s, positions go on: 0",v==0,""+v);
  s=go(s,50,8,500);pos(s+600,0);v=MapRead.kmh();ck("the position leaps 600 m: not known, no speed of 500 km/h",v==-1,""+v);
  s=go(s+600,50,12,500);v=MapRead.kmh();ck("6 s after the leap at 50 km/h: about 50 again",Math.abs(v-50)<=4,""+v);
  // a curve: a quarter circle of 60 m radius at 40 km/h (the straight way between two positions is shorter than the road)
  {long t0=System.nanoTime();double w=40/3.6/60;for(int i=0;i<12;i++){double a=w*(System.nanoTime()-t0)/1e9;pos(s+60*Math.sin(a),60*(1-Math.cos(a)));Thread.sleep(500);}v=MapRead.kmh();ck("in a tight curve at 40 km/h: a little less, 35 to 40",v>=34&&v<=41,""+v);}
  Thread.sleep(2700);v=MapRead.kmh();ck("no position for 2.7 s: not known",v==-1,""+v);
  // with an answer to KorTbt: a right turn at a crossing, the car at 70 km/h
  MapT.clear();MapLib.node("m2",0,400);MapLib.node("e",200,0);MapLib.node("w",-200,0);MapLib.road("m1","m2");MapLib.road("m1","e");MapLib.road("m1","w");
  MapT.idx=3;double m=600;long t0=System.nanoTime();int[] r=null;int sent=-99;for(int i=0;i<8;i++){m=600-70/3.6*(System.nanoTime()-t0)/1e9;r=MapT.frame(70,2,(int)m,"라온로",-1,-1,0,"");if(MapT.lastAnswer!=null)sent=MapT.lastAnswer.getIntExtra("kmh",-99);}
  ck("the answer to the CarPlay app has the speed (about 70)",Math.abs(sent-70)<=5,""+sent);
  ck("KorTbt has taken it",Math.abs(carV()-70)<=5,""+carV());
  System.out.println(bad==0?"MapT99 ok":"MapT99 PROBLEMS "+bad);System.exit(bad==0?0:1);}}
