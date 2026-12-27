package epp;import android.content.*;import java.util.*;
/** 1.6.3 test read: the lanes at the junctions before a turn (MapRead.laneLater, lanes) are read once for each turn, after the lookup's
 * answer, for the junctions within 350 m before it along the walked way, and change nothing the lookup answers (1.6.8: again, 1.6.7's rule undone) */
public class LaneT{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static java.io.ByteArrayOutputStream log=new java.io.ByteArrayOutputStream();
 static List<String> lines(){List<String> r=new ArrayList<>();for(String s:log.toString().split("\n"))if(s.contains("lanes before turn"))r.add(s.trim());return r;}
 static void lanes()throws Exception{java.lang.reflect.Method m=MapRead.class.getDeclaredMethod("lanes");m.setAccessible(true);m.invoke(null);}
 /** the car on the road north, a junction 200 m before the turn (roads east and west) and one 450 m before it (none), the turn at north 0 */
 static void world()throws Exception{MapT11.clear();MapLib.node("ma",0,-450);MapLib.node("mb",0,-200);MapLib.node("m1",0,0);MapLib.node("e",150,-200);MapLib.node("w",-150,-200);
  MapLib.node("e1",200,0);MapLib.node("w1",-200,0);MapLib.node("m2",0,400);MapLib.road("m0","ma");MapLib.road("ma","mb");MapLib.road("mb","m1");MapLib.road("mb","e");MapLib.road("mb","w");
  MapLib.road("m1","e1");MapLib.road("m1","w1");MapLib.road("m1","m2");}
 /** a U-turn (the map asked about the road only) from 640 m to 60 m, lanes() after each lookup as the app's loop does; the answers of each frame */
 static List<String> drive(int idx)throws Exception{MapT11.idx=idx;List<String> a=new ArrayList<>();for(int m=640;m>=60;m-=20){int[] r=MapT11.frame(64,4,m,"유턴");a.add(m+":"+Arrays.toString(r)+":"+MapT11.x("troad"));lanes();}return a;}
 public static void main(String[] z)throws Exception{MapRead.places=Boolean.TRUE;MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT11.c);KorTbt.heading(0);MapT11.gap=Long.getLong("gap",420);
  android.util.Log.out=new java.io.PrintStream(log,true,"UTF-8");
  world();MapLib.LANES=new long[]{0,3,5,2,1,0,0};MapLib.laneReads=0;List<String> with=drive(40);List<String> l=lines();
  ck("L1 one line for the turn, the junction 200 m before it: 3 roads listed there, 3 lanes, records 5 (2/1/0/0), no code, status 0; the one 450 m before it not read",
   l.size()==1&&l.get(0).contains(" 200:3:3:5/2/1/0/0:-:0")&&!l.get(0).contains(" 450:")&&MapLib.laneReads==1,l+" reads "+MapLib.laneReads+" "+MapLib.laneAsked);
  MapT11.rest();log.reset();world();MapLib.LANES=new long[]{0,-1,0,0,0,0,0};MapLib.laneReads=0;List<String> again=drive(43);l=lines();
  ck("L2 no lanes there: -1, still one read",l.size()==1&&l.get(0).contains(" 200:3:-1:0/0/0/0/0:-:0")&&MapLib.laneReads==1,l.toString());
  ck("L3 what the turn shows is the same with and without lanes",with.equals(again),with.size()+" frames"+(with.equals(again)?"":" first "+with+" then "+again));
  MapT11.rest();log.reset();world();java.lang.reflect.Field f=MapRead.Guard.class.getDeclaredField("m");f.setAccessible(true);((java.nio.MappedByteBuffer)f.get(g)).putInt(60,1);MapLib.laneReads=0;drive(46);
  ck("L4 lane reads off (the app died in one before): none",lines().isEmpty()&&MapLib.laneReads==0,lines()+" reads "+MapLib.laneReads);
  ((java.nio.MappedByteBuffer)f.get(g)).putInt(60,0);
  MapT11.rest();log.reset();world();MapRead.places=Boolean.FALSE;MapLib.laneReads=0;List<String> off=drive(49);MapRead.places=Boolean.TRUE;
  ck("L6 0.3.0 (approval 196) the drive recorder off: no lanes read, and the turn shows the same",lines().isEmpty()&&MapLib.laneReads==0&&with.equals(off),lines()+" reads "+MapLib.laneReads+(with.equals(off)?"":" first "+with+" then "+off));
  log.reset();Stock.inside(0x17E6,new int[]{300,0,0,1});Stock.inside(0x17E6,new int[]{300,0,0,1});Stock.inside(0x17E5,new int[]{1,2,3,4,5,6});Stock.inside(0x17E6,new int[]{2});Stock.inside(0x17E6,null);Stock.inside(0x17E6,new int[]{290,0,0,1});
  {List<String> r=new ArrayList<>();for(String s:log.toString().split("\n"))if(s.contains("EPP-STOCK"))r.add(s.trim());
  ck("L5 the car's own remaining distance (type 0x17E6): numbers only, each change once, other types and short frames none",r.size()==2&&r.get(0).endsWith("remain 300 unit 0 decimal 0 display 1 phone 0")&&r.get(1).contains("remain 290 "),r.toString());}
  System.out.println(bad==0?"LaneT: all ok":"LaneT: "+bad+" WRONG");System.exit(bad==0?0:1);}
}
