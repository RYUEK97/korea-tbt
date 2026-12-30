package epp;
import java.io.*;import java.util.*;
/** 1.1.0 (approval 306): two more refusals of a fork with a guidance code are an answer of the car's own map (as approval 304's), so the package's
 *  map (OsmFork) is not asked: beyond 1,200 m a fork whose picture is no way in, and two forks with different pictures within 20 m of each other.
 *  318: nor for a turn the car's map has told while it was the next one ("known"). Made-up roads; both maps, the package's one says "underpass". */
public class MapT306{
 static int bad;static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static final int T=1,ONE=64,TUN=32;
 /** the package's map: the left way at 0 goes into an underpass */
 static void under(String p)throws Exception{MapT304.ROADS.clear();MapT304.road(T|ONE,7,0,-3500,0,0);MapT304.road(T|ONE,7,0,0,0,400,0,900);MapT304.road(T|ONE|TUN,8,0,0,-80,300,-90,700);MapT304.osm(p);}
 static void roads()throws Exception{MapT168.rest();MapT168.clear();MapLib.node("m1",0,0);MapLib.node("L",-80,300);MapLib.node("U",0,400);}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT168.gap=420;
  String p=System.getProperty("eppdir")+"/x.map";new File(System.getProperty("eppdir")).mkdirs();MapT304.road(T,1,0,0,0,10);MapT304.file(p);MapRead.osmPath=p;System.setProperty("withosm","true");
  int idx=40;String s;
  // beside the underpass on the left by the car's map (its code): no way in, so nothing beyond 1,200 m
  roads();MapLib.L in=MapLib.road("m0","m1"),l=MapLib.road("m1","L"),u=MapLib.road("m1","U");MapLib.code(in,l,3,9);MapLib.code(in,u,1,18);under(p);
  s=MapT168.drive(idx,13,2800,1300,r->r);System.out.println("   why: "+GuideFork.why);
  ck("a coded fork beyond 1,200 m that is no way in: the phone's picture, the package's map is not asked",GuideFork.why.startsWith("far, not a way in")&&GuideFork.declined&&!s.contains("91@"),s);
  // the same roads without a code: the package's map answers, as before
  roads();MapLib.road("m0","m1");MapLib.road("m1","L");MapLib.road("m1","U");under(p);
  idx+=3;s=MapT168.drive(idx,13,2800,1300,r->r);ck("the same fork without a code: the package's map shows its underpass as before",s.contains("91@"),s);
  // two coded forks 14 m apart, one into an underpass, one onto an overpass
  roads();MapLib.node("ma",0,-14);MapLib.node("La",-70,250);MapLib.L a=MapLib.road("m0","ma"),b=MapLib.road("ma","m1"),la=MapLib.road("ma","La");l=MapLib.road("m1","L");u=MapLib.road("m1","U");
  MapLib.code(a,la,1,1);MapLib.code(a,b,3,12);MapLib.code(b,l,2,1);MapLib.code(b,u,4,12);under(p);
  idx+=3;s=MapT168.drive(idx,13,1100,300,r->r-7);System.out.println("   why: "+GuideFork.why);
  ck("two coded forks 14 m apart with different pictures: the phone's picture, the package's map is not asked",GuideFork.why.startsWith("two forks")&&GuideFork.declined&&!s.contains("91@"),s);
  // the turn told while it was the next one
  roads();MapLib.road("m0","m1");MapLib.road("m1","L");MapLib.road("m1","U");under(p);
  for(int k=0;k<2;k++){MapRead.Ask q=new MapRead.Ask();q.id=9001+k;q.type=13;q.meters=600;q.limit=1200;q.known=k==1;MapLib.at=in(0);float[] f=null;
   for(int i=0;i<14;i++){android.content.Intent n=new android.content.Intent("x");String X="com.hkmc.telematics.gis.extra.";n.putExtra(X+"LAT",Sim.lat(-600)).putExtra(X+"LON",127.0);n.putExtra(X+"HEADING",0);MapRead.position(n);q.at=MapRead.now();f=MapRead.both(q);SimClock.sleep(420);}
   ck(k==0?"318: a turn the car's map never told: the package's map answers":"318: one it told while it was the next turn: not asked",k==0?f!=null&&f[0]==46:f==null,f==null?"none":""+(int)f[0]);}
  System.out.println(bad==0?"MapT306 ok":"PROBLEMS "+bad);System.exit(bad==0?0:1);}
 static long in(int i){MapLib.dir=1;MapLib.along=-1;return MapLib.R.get(i).id;}
}
