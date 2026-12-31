package epp;import android.content.*;import java.io.*;import java.util.*;
/** 1.1.2, approval 337: on a car whose own map is not read, whether the road ahead to the turn is a motorway, by the package's map (OsmFork.motorway). Made-up
 *  roads (MapT304's file): only the main road, no slip road, no other class, no road the car is not on. */
public class MapT337{static int bad;static OsmFork o;static final int ONE=64,MW=0,SLIP=5,TRUNK=1;
 static void ck(String w,boolean got,boolean want){System.out.println((got==want?"  ok   ":"  WRONG ")+w+"  ["+got+"]");if(got!=want)bad++;}
 static boolean at(double north,double east,int heading,double metres)throws Exception{return o.motorway(37+north/6371000*180/Math.PI,127+east/(6371000*Math.cos(Math.toRadians(37)))*180/Math.PI,heading,metres);}
 static void file()throws Exception{String p=System.getProperty("eppdir")+"/m.map";new File(System.getProperty("eppdir")).mkdirs();MapT304.file(p);o=new OsmFork(p);}
 public static void main(String[] z)throws Exception{
  MapT304.ROADS.clear();MapT304.road(MW|ONE,7,0,-1500,0,0);MapT304.road(MW|ONE,7,0,0,0,1500);MapT304.road(SLIP|ONE,0,0,0,80,300,300,500);MapT304.road(TRUNK|ONE,8,400,-1500,400,1500);file();
  ck("a motorway, an exit 1,200 m on",at(-1200,0,0,1200),true);ck("  500 m on",at(-500,0,0,500),true);ck("  5 m beside the road, 10 degrees off",at(-500,5,10,500),true);
  ck("on a trunk road beside it",at(-1000,400,0,1000),false);ck("on the slip road",at(150,40,15,200),false);ck("against the way",at(-500,0,180,300),false);ck("on no road",at(-500,150,0,500),false);
  ck("a turn far beyond the end of the road",at(1000,0,0,1200),false);
  MapT304.ROADS.clear();MapT304.road(MW|ONE,7,0,-1500,0,-700);MapT304.road(TRUNK|ONE,8,0,-700,0,1500);file();ck("the motorway ends 700 m before the turn",at(-1200,0,0,1200),false);
  MapT304.ROADS.clear();MapT304.road(TRUNK|ONE,8,0,-1500,0,-700);MapT304.road(MW|ONE,7,0,-700,0,1500);file();ck("the motorway begins 500 m on",at(-1200,0,0,1200),false);
  System.out.println(bad==0?"MapT337 ok":"MapT337 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
