package epp;
import android.content.*;import java.io.*;import java.util.*;
/** 0.3.0, approval 211: epp/MapRead's own thread, work(), with a made-up engine: what it reads, in which order, and how long it waits. Real time.
 *  194, 196: with the recorder off nothing is read between the questions; 217: 1.5 s between two lookups once the junction is confirmed. */
public class WorkT{static int bad;static final List<Object[]> E=Collections.synchronizedList(new ArrayList<>());
 static void ck(String what,boolean ok,Object got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static long now(){return System.nanoTime()/1000000L;}
 static Context c=new Context(){@Override public void sendBroadcast(Intent i){if(i.action.equals("epp.tbt.MAPR"))E.add(new Object[]{"answer",now(),i.getIntExtra("id",0),i.getIntExtra("type",0)});}};
 static Intent q(int id,int type,int m){Intent i=new Intent("epp.tbt.MAP");i.putExtra("id",id);i.putExtra("type",type);i.putExtra("has",false);i.putExtra("m",m);i.putExtra("limit",m<=600?650:1200);return i;}
 static void at(double s){for(MapLib.L l:MapLib.R){double[] a=MapLib.N.get(l.a),b=MapLib.N.get(l.b);if(l.a.startsWith("m")&&l.b.startsWith("m")&&a[1]<=s&&b[1]>s){MapLib.at=l.id;MapLib.dir=1;MapLib.along=s-a[1];}}
  Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",Sim.lat(s)).putExtra(X+"LON",127.0);g.putExtra(X+"HEADING",0);MapRead.position(g);}
 /** the phone's question about a turn m metres on every 200 ms for ms */
 static List<Object[]> ask(int id,int type,int m,long ms)throws Exception{int n=E.size();long end=now()+ms;while(now()<end){at(-m);MapRead.onAsk(q(id,type,m));Thread.sleep(200);}List<Object[]> r;synchronized(E){r=new ArrayList<>(E.subList(n,E.size()));}return r;}
 /** the times from one lookup's beginning to the next */
 static List<Long> gaps(List<Object[]> l){List<Long> g=new ArrayList<>();long p=-1;for(Object[] e:l)if(e[0].equals("query")){if(p>=0)g.add((Long)e[1]-p);p=(Long)e[1];}return g;}
 static int n(List<Object[]> l,String k){int n=0;for(Object[] e:l)if(e[0].equals(k))n++;return n;}
 static boolean all(List<Long> g,int from,int a,int b){for(int i=from;i<g.size();i++)if(g.get(i)<a||g.get(i)>b)return false;return g.size()>from;}
 /** 0.4.2, approval 264: on a car with another map engine Android Auto's questions are all answered, "nothing" as well; CarPlay's as before only by a fork.
  *  269: how the engine differs is written down once (here it is no library at all: said so, nothing kept) */
 static void other()throws Exception{File lib=new File(Context.dir,"engine.so");Context.dir.mkdirs();try(FileOutputStream o=new FileOutputStream(lib)){o.write("another".getBytes());}
  MapRead.enginePath=lib.getPath();MapRead.osmPath=System.getProperty("osm");MapRead.listen(c);
  for(String to:new String[]{"com.daudio.app.dipo","com.hkmc.telematics.gpm"}){int n=E.size(),k=0;for(int i=0;i<4;i++){Intent q=q(21+i,14,300);q.putExtra("to",to);MapRead.onAsk(q);k++;Thread.sleep(900);}
   int a=0;synchronized(E){for(Object[] e:E.subList(n,E.size()))if(e[0].equals("answer")&&(Integer)e[3]==0)a++;}
   if(to.endsWith("dipo"))ck("CarPlay without a fork: no answer, as before",a==0,a+" of "+k);else ck("Android Auto: each question answered with nothing",a==k,a+" of "+k);}
  ck("no helper loaded",MapLib.loads==0,MapLib.loads);ck("nothing kept of what is no library",!new File(Context.dir,"epp_engine.txt").exists(),"");
  System.out.println(bad==0?"WorkT other ok":"WorkT other: "+bad+" WRONG");System.exit(bad==0?0:1);}
 /** 1.0.3, approval 287: a phone is connected: the files are got ready, the map is not touched; the first question is then answered at once */
 static void ready()throws Exception{File h=new File(c.getDir("epp_map",0),"libeppmap.so");h.delete();Intent i=new Intent("epp.tbt.MAP");i.putExtra("ready",true);
  MapRead.onAsk(i);MapRead.onAsk(i);long t=now();while(!h.exists()&&now()-t<10000)Thread.sleep(20);Thread.sleep(2500);
  ck("the helper's file is there",h.exists(),h.length());ck("nothing loaded, nothing of the map read, nothing answered",MapLib.loads==0&&E.isEmpty(),MapLib.loads+" "+E.size());
  ck("the app's end now would not count against the map",!new File(c.getFilesDir(),"epp_map.state").exists(),"");
  int th=0;for(Thread x:Thread.getAllStackTraces().keySet())if(x.getName().equals("epp-map"))th++;ck("told twice: one thread",th==1,th);
  at(-300);t=now();MapRead.onAsk(q(3,2,300));while(now()-t<3000&&!E.stream().anyMatch(e->e[0].equals("answer")))Thread.sleep(5);long w=now()-t;ck("the first answer within half a second",w<500,w+" ms");
  ck("loaded once",MapLib.loads==1,MapLib.loads);
  System.out.println(bad==0?"WorkT ready ok":"WorkT ready: "+bad+" WRONG");System.exit(bad==0?0:1);}
 /** 1.1.0, approval 315: the car's own map cannot be begun with, for each of the reasons that stopped the package's map too until 1.0.99: it goes on
  *  alone. Android Auto's questions get their answers ("nothing" as well), at a fork of the package's map its picture */
 static void fail(String how,File lib)throws Exception{StringBuilder s=new StringBuilder();for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest("made up".getBytes()))s.append(String.format("%02x",b));MapRead.ENGINE=s.toString();
  MapRead.enginePath=how.equals("gone")?new File(Context.dir,"none.so").getPath():lib.getPath();MapRead.osmPath=System.getProperty("osm");
  if(how.equals("state"))new File(c.getFilesDir(),"epp_map.state").mkdirs();if(how.equals("write"))new File(c.getDir("epp_map",0),"libeppmap.so.new").mkdirs();
  MapLib.refuse=how.equals("load");LoadedEngineRanges.odd=how.equals("maps");java.io.ByteArrayOutputStream o=new java.io.ByteArrayOutputStream();android.util.Log.out=new java.io.PrintStream(o,true);
  MapRead.listen(c);int n=E.size(),k=0;for(int i=0;i<4;i++){at(-300);Intent q=q(31+i,14,300);q.putExtra("to","com.hkmc.telematics.gpm");MapRead.onAsk(q);k++;Thread.sleep(900);}
  String l=o.toString("UTF-8");int a=0;synchronized(E){for(Object[] e:E.subList(n,E.size()))if(e[0].equals("answer"))a++;}
  java.lang.reflect.Field d=MapRead.class.getDeclaredField("dead");d.setAccessible(true);String w=l.contains("stopped: ")?l.substring(l.indexOf("stopped: ")).split("\n")[0]:"no line";
  ck(how+": every question answered, the package's map goes on",a==k&&!d.getBoolean(null)&&l.contains("osm: goes on alone"),a+" of "+k+", "+w);ck("  the car's map is not touched",n(E,"query")==0,n(E,"query"));
  System.out.println(bad==0?"WorkT fail "+how+" ok":"WorkT fail "+how+": "+bad+" WRONG");System.exit(bad==0?0:1);}
 static String sum(String t)throws Exception{StringBuilder s=new StringBuilder();for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(t.getBytes()))s.append(String.format("%02x",b));return s.toString();}
 static boolean dead()throws Exception{java.lang.reflect.Field d=MapRead.class.getDeclaredField("dead");d.setAccessible(true);return d.getBoolean(null);}
 static java.io.ByteArrayOutputStream log()throws Exception{java.io.ByteArrayOutputStream o=new java.io.ByteArrayOutputStream();android.util.Log.out=new java.io.PrintStream(o,true);return o;}
 static void set(String line)throws Exception{try(FileOutputStream o=new FileOutputStream(new File(System.getProperty("eppdir"),"settings"))){o.write(line.getBytes());}}
 /** 1.2.0 (approval 357): the V040's engine. check: the package's map until its steps went well, then the car's own makes the picture; -alone: the same
  *  without the package's map; -stop: then the engine goes bad: the package's map goes on; -none: the car's own finds nothing at all: never live, every
  *  question answered; -again: a car that passed before: read at once */
 static void check(String how,File lib)throws Exception{EngineCheck.ENGINE=sum("made up");
  MapRead.enginePath=lib.getPath();MapRead.osmPath=how.equals("-alone")?"/nowhere":System.getProperty("osm");MapRead.places=false;MapLib.OUTS=0;MapLib.DEAD=how.equals("-none");
  boolean again=how.equals("-again");if(again){EngineCheck.State s=EngineCheck.State.open(new File(c.getFilesDir(),"epp_v040.state"),5,5);s.pass();}
  java.io.ByteArrayOutputStream o=log();
  Sim.fork(0,90,0,0,0,0);MapRead.listen(c);int n=E.size(),k=0,shape=0;long end=now()+(how.equals("-none")||again?7000:20000);boolean broke=false;int after=0;
  while(now()<end){at(-300);MapLib.WHERE=new long[]{0,127*360000,Math.round(Sim.lat(-300)*360000),127*360000,Math.round(Sim.lat(-300)*360000),300};Intent q=q(41,2,300);q.putExtra("to","com.hkmc.telematics.gpm");MapRead.onAsk(q);k++;Thread.sleep(300);
   if(how.equals("-stop")&&!broke&&EngineCheck.live&&now()>end-6000){broke=true;MapLib.THROW=1000;MapLib.GTHROW=MapLib.at;after=E.size();}}
  String l=o.toString("UTF-8");int first=-1,all=0,late=0;synchronized(E){for(int i=n;i<E.size();i++){Object[] e=E.get(i);if(!e[0].equals("answer"))continue;all++;if((Integer)e[3]==13){shape++;if(first<0)first=all;}if(broke&&i>=after)late++;}}
  for(String x:l.split("\n"))if(x.contains("engine check")||x.contains("stopped")||x.contains("ready")||x.contains("osm:")||x.contains("error"))System.out.println("    "+x);
  if(how.equals("-none"))ck("never live, answered all along",!EngineCheck.live&&EngineCheck.on&&all>10&&shape==0,all+" answers, "+shape+" shapes");
  else if(again)ck("passed before: the shape with the first answer, no step again",first==1&&EngineCheck.live&&!l.contains("engine check: step")&&!l.contains("engine check goes on"),"first shape at answer "+first+" of "+all);
  else{ck("nothing of the car's map on the screen before it passed, then its shape",first>10&&shape>0&&l.contains("stopped: engine check goes on")&&l.indexOf("engine check: passed")>0&&l.indexOf("ready",l.indexOf("engine check: passed"))>0,"first shape at answer "+first+" of "+all+", "+shape+" shapes");
   ck("the package's map meanwhile, if there is one",l.contains("osm: goes on alone")==!how.equals("-alone"),"");
   if(broke)ck("errors: left alone, the package's map goes on, answers too",late>3&&!dead()&&l.lastIndexOf("osm: goes on alone")>l.indexOf("engine check: passed"),late+" answers after");}
  ck("none of the reads that are for the record alone",MapLib.laneReads==0&&MapLib.names==0,MapLib.laneReads+" "+MapLib.names);
  if(!how.equals("-none")&&!broke){Sim.fork(0,12,1,18,3,12);MapLib.PIC=new long[]{0,11,12163,12165,3};MapLib.pics=0;for(int i=0;i<12;i++){at(-300);MapRead.onAsk(q(42,14,300));Thread.sleep(300);}String m=o.toString("UTF-8");
   ck("a fork beside an underpass: its enlarged picture is read",MapLib.pics==1&&m.contains("big 0 kind 11 12163 12165")&&EngineCheck.live,MapLib.pics);}
  System.out.println(bad==0?"WorkT check"+how+" ok":"WorkT check"+how+": "+bad+" WRONG");System.exit(bad==0?0:1);}
 /** 1.2.0 (approval 364): the choice of three on the K7's engine. The package's map is not looked at while the car's own is read; -2: it is in place
  *  of the car's own, whose engine is not touched; -0: never, so with an engine that goes bad nothing goes on; -1: then the package's map goes on */
 static void osm(String how,File lib)throws Exception{MapRead.ENGINE=sum("made up");MapRead.enginePath=lib.getPath();MapRead.osmPath=System.getProperty("osm");MapRead.places=false;set("tbt_osm="+how.substring(1)+"\n");
  java.io.ByteArrayOutputStream o=log();Sim.fork(0,90,0,0,0,0);MapRead.listen(c);int n=E.size();
  for(int i=0;i<8;i++){at(-300);Intent q=q(51,2,300);q.putExtra("to","com.hkmc.telematics.gpm");MapRead.onAsk(q);Thread.sleep(300);}
  String l=o.toString("UTF-8");int shape=0,all=0;synchronized(E){for(Object[] e:E)if(e[0].equals("answer")){all++;if((Integer)e[3]==13)shape++;}}
  if(how.equals("-2")){ck("the package's map alone: the engine not loaded, not read, each question answered",MapLib.loads==0&&n(E,"query")==0&&shape==0&&all>2&&l.contains("stopped: the package's map alone, by the setting")&&l.contains("osm: goes on alone")&&!new File(c.getFilesDir(),"epp_engine.sum").exists(),all+" answers");}
  else{ck("the car's own map read, the package's not opened",shape>0&&!l.contains("osm:"),shape+" shapes");
   MapLib.THROW=1000;MapLib.GTHROW=MapLib.at;n=E.size();for(int i=0;i<16;i++){at(-300);Intent q=q(52,2,300);q.putExtra("to","com.hkmc.telematics.gpm");MapRead.onAsk(q);Thread.sleep(300);}
   l=o.toString("UTF-8");int late=0;synchronized(E){for(Object[] e:E.subList(n,E.size()))if(e[0].equals("answer"))late++;}for(String x:l.split("\n"))if(x.contains("stopped")||x.contains("osm:")||x.contains("error"))System.out.println("    "+x);
   if(how.equals("-0"))ck("the engine goes bad: off, nothing goes on",dead()&&l.contains("stopped: ")&&l.contains("osm: off by switch"),late+" answers after");else ck("the engine goes bad: the package's map goes on",!dead()&&l.contains("osm: goes on alone")&&late>1,late+" answers after");}
  System.out.println(bad==0?"WorkT osm"+how+" ok":"WorkT osm"+how+": "+bad+" WRONG");System.exit(bad==0?0:1);}
 public static void main(String[] z)throws Exception{if(z[0].equals("other"))other();boolean ready=z[0].equals("ready"),rec=z[0].equals("on")||ready;MapRead.places=rec;MapLib.WHERE=new long[]{0,127*360000,37*360000,0,0,300};
  File lib=new File(Context.dir,"engine.so");Context.dir.mkdirs();try(FileOutputStream o=new FileOutputStream(lib)){o.write("made up".getBytes());}
  if(z[0].startsWith("check"))check(z[0].substring(5),lib);if(z[0].startsWith("osm"))osm(z[0].substring(3),lib);
  if(z[0].startsWith("fail"))fail(z[0].substring(5),lib);
  MapRead.enginePath=lib.getPath();StringBuilder s=new StringBuilder();for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest("made up".getBytes()))s.append(String.format("%02x",b));MapRead.ENGINE=s.toString();
  MapRead.listen(c);Sim.fork(0,90,0,0,0,0);if(ready)ready();
  System.out.println("-- the recorder "+z[0]);
  // a right turn: the first lookup finds the node, the second confirms it
  List<Object[]> r=ask(3,2,300,7000);List<Long> g=gaps(r);
  ck("helper loaded once, before the first lookup",MapLib.loads==1&&E.get(0)[0].equals("load"),MapLib.loads+" "+E.get(0)[0]);
  ck("the second lookup 350 ms after the first (1.1.2, approval 351), then 1500 ms",g.size()>=4&&all(g.subList(0,1),0,345,560)&&all(g,1,1490,1700),g);
  int first=-1,k=0;boolean order=true;String last="answer";for(Object[] e:r){if(e[0].equals("answer")){order&=last.equals("query");k++;if(first<0&&(Integer)e[3]==13)first=k;last="answer";}else if(e[0].equals("query"))last="query";}
  ck("each lookup ends with one answer, the junction from the first on (approval 329)",order&&first==1,"answers "+k+", first with it "+first);
  // another turn's question comes: not the long wait
  long t=now();int n=E.size();while(now()-t<100){Thread.sleep(20);}
  r=ask(5,2,280,3000);long wait=-1;for(Object[] e:r)if(e[0].equals("answer")&&(Integer)e[2]==5){wait=(Long)e[1]-t;break;}
  ck("another turn: answered within 900 ms",wait>=0&&wait<900,wait+" ms");
  System.out.println("-- no question for 3.5 s");
  n=E.size();Thread.sleep(3500);List<Object[]> idle;synchronized(E){idle=new ArrayList<>(E.subList(n,E.size()));}
  // the last question may still be answered
  int where=n(idle,"where");ck(rec?"the place about once a second":"nothing of the engine read",rec?where>=3&&where<=4:where==0&&n(idle,"kind")==0,"places "+where+" kinds "+n(idle,"kind")+" lookups "+n(idle,"query"));
  n=0;synchronized(E){for(Object[] e:E)if(e[0].equals("where"))n++;}ck(rec?"places during the lookups too":"no place at all",rec?n>=10:n==0,n);
  System.out.println("-- keep right, then the road after it (approval 126, for the record)");
  Sim.fork(0,12,1,18,3,12);r=ask(7,14,200,3000);n=E.size();Thread.sleep(6000);synchronized(E){idle=new ArrayList<>(E.subList(n,E.size()));}
  ck(rec?"the car's road read on":"not read on",rec?n(idle,"query")>=2:n(idle,"query")<=1,"reads "+n(idle,"query"));
  java.lang.reflect.Field d=MapRead.class.getDeclaredField("dead");d.setAccessible(true);ck("still running",!d.getBoolean(null),"dead "+d.get(null));
  System.out.println(bad==0?"WorkT "+z[0]+" ok":"WorkT "+z[0]+": "+bad+" WRONG");System.exit(bad==0?0:1);}}
