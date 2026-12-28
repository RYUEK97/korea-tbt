package epp;
import android.content.*;import java.io.*;import java.util.*;
/** 0.3.0, approvals 216 and 219: what the drive record gets of a turn: how it went against its arrow, and the names of the roads. Through the real
 *  epp/KorTbt and epp/MapRead; nothing of it with the recorder off, and the pictures the same */
public class MapT300{static int bad;static ByteArrayOutputStream log=new ByteArrayOutputStream();
 static void ck(String what,Object got,Object want){boolean ok=String.valueOf(got).equals(String.valueOf(want));System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+(ok?"":"], not ["+want)+"]");if(!ok)bad++;}
 static List<String> lines(String with){List<String> r=new ArrayList<>();for(String s:new String(log.toByteArray(),java.nio.charset.StandardCharsets.UTF_8).split("\n"))if(s.contains(with))r.add(s.trim().replaceAll("turn \\d+ ","turn N ").replaceAll("^.*EPP-MAP ",""));return r;}
 static void names()throws Exception{java.lang.reflect.Method m=MapRead.class.getDeclaredMethod("names");m.setAccessible(true);m.invoke(null);}
 /** crossroads at north 0; the way right leaves at so many degrees */
 static MapLib.L[] world(double right)throws Exception{MapT11.clear();MapLib.node("m1",0,0);MapLib.node("w1",-200,0);MapLib.node("m2",0,400);double a=Math.toRadians(right);MapLib.node("e1",200*Math.sin(a),200*Math.cos(a));
  return new MapLib.L[]{MapLib.road("m0","m1"),MapLib.road("m1","w1"),MapLib.road("m1","m2"),MapLib.road("m1","e1")};}
 static double lat(double n){return 37+n/6371000*180/Math.PI;}static double lon(double e){return 127+e/(6371000*Math.cos(Math.toRadians(37)))*180/Math.PI;}
 static void place(double e,double n)throws Exception{TurnCheck.place(lat(n),lon(e),MapRead.now());Thread.sleep(1000);}
 /** right turn "가나대로" from 300 m to 10 m, then the car goes off at so many degrees; next: the phone goes on to a later turn */
 static List<String> drive(int idx,double off,boolean next,boolean rec)throws Exception{return drive(idx,off,next,rec,2300);}
 /** then: the way left to the destination as the phone goes on, after 2300 m on the way to the turn */
 static List<String> drive(int idx,double off,boolean next,boolean rec,int then)throws Exception{MapT11.rest();Thread.sleep(130000);for(int i=0;i<2;i++)TurnCheck.place(lat(5000+i),lon(0),MapRead.now());log.reset();MapRead.places=KorTbt.places=rec;MapT11.idx=idx;KorTbt.trip(2300);KorTbt.list(turns);List<String> a=new ArrayList<>();
  for(int m=300;m>=10;m-=10){a.add(Arrays.toString(MapT11.frame(67,2,m,"가나대로")));names();if(rec)place(0,-m);else Thread.sleep(1000);}
  double r=Math.toRadians(off);if(rec){double e=0,n=0;for(int m=10;m<=120;m+=10){double q=m>20?r+Math.toRadians(bend):r;place(e+=10*Math.sin(q),n+=10*Math.cos(q));}}
  KorTbt.trip(2300);Thread.sleep(500);KorTbt.trip(then);if(next){MapT11.idx=idx+3;MapT11.at(100);MapT11.frame(67,2,250,"다라로");early=lines("check turn");if(shorter>=0){Thread.sleep(shorter);KorTbt.list(--turns);}for(int i=0;i<(more?5:0);i++){Thread.sleep(1000);MapT11.frame(67,2,245-i*10,"다라로");}}return a;}
 /** the phone's list gets another number of turns so many ms after the next turn, -1 not */
 static double bend;static boolean more=true;static int shorter=-1,turns=9;static List<String> early;
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT11.c);KorTbt.heading(0);MapT11.gap=420;android.util.Log.out=new PrintStream(log,true,"UTF-8");
  System.out.println("-- 216");world(90);
  more=false;List<String> on=drive(10,90,true,true);more=true;ck("right turn, driven right",lines("check turn"),"[check turn N arrow 90 car 90 right]");
  drive(20,0,true,true);ck("driven straight on, the phone goes on to its next turn: the arrow was not the way",lines("check turn"),"[check turn N arrow 90 car 0 different]");
  drive(30,0,false,true);ck("driven straight on, nothing more of the phone: not judged yet",lines("check turn"),"[]");
  log.reset();for(int i=0;i<190;i++)place(0,130+i);ck("and never",lines("check turn"),"[check turn N arrow 90 car 0 not known: route]");
  drive(40,20,true,true);ck("20 degrees off to the right: not the arrow's way",lines("check turn"),"[check turn N arrow 90 car 20 different]");
  drive(50,70,true,true);ck("one step of the arrow off: right",lines("check turn"),"[check turn N arrow 90 car 70 right]");
  System.out.println("-- 231");
  drive(51,0,true,true,3700);ck("driven straight on, the phone found a longer way and goes on in the same list",lines("check turn"),"[check turn N arrow 90 car 0 left the route]");
  drive(52,90,true,true,3700);ck("driven as shown, then another way: right",lines("check turn"),"[check turn N arrow 90 car 90 right]");
  drive(53,0,true,true,2345);ck("45 m more is no other way (as before a K7 destination)",lines("check turn"),"[check turn N arrow 90 car 0 different]");
  drive(54,0,false,true,3700);log.reset();for(int i=0;i<190;i++)place(0,130+i);ck("another way, but nothing more of the phone: not known",lines("check turn"),"[check turn N arrow 90 car 0 not known: route]");
  drive(55,0,true,true,1900);ck("the next guidance after those: different again",lines("check turn"),"[check turn N arrow 90 car 0 different]");
  System.out.println("-- 236, 238");
  drive(56,0,true,true);ck("different is not said at once: the phone may yet tell of another way",""+early+lines("check turn"),"[][check turn N arrow 90 car 0 different]");
  shorter=1000;drive(57,0,true,true,1100);ck("1200 m less left at once, and a second later another number of turns: a shorter way",lines("check turn"),"[check turn N arrow 90 car 0 left the route]");
  drive(58,0,true,true,2210);ck("90 m less is what a car drives: different",lines("check turn"),"[check turn N arrow 90 car 0 different]");
  shorter=3900;drive(59,0,true,true,1100);ck("another number of turns 3.9 s later has nothing to do with it",lines("check turn"),"[check turn N arrow 90 car 0 different]");
  shorter=-1;drive(61,0,true,true,1100);ck("the way left alone, without another list",lines("check turn"),"[check turn N arrow 90 car 0 different]");
  // the way right turns on by 60 degrees 25 m after the junction: over 10 to 60 m the car goes far off the arrow
  bend=60;drive(62,90,true,true);ck("a bend close to the junction: nothing said of the arrow",lines("check turn").toString().replaceAll("car \\d+","car C"),"[check turn N arrow 90 car C not known: the road bends]");bend=0;
  more=false;drive(63,90,true,true);System.out.println("-- 219");MapLib.L[] w=world(90);MapLib.NAMES.put(w[3].id,"가나 대로");MapLib.NAMES.put(w[1].id,"마바로");MapLib.names=0;
  List<String> named=drive(60,90,true,true);ck("the way taken has the phone's name, but for a blank: once",lines("names turn"),"[names turn N type 2 taken same lang 3 road name 가나대로 | 가나 대로]");ck("reads",MapLib.names,1);
  MapLib.NAMES.put(w[3].id,"사아길");drive(70,90,true,true);ck("another one",lines("names turn"),"[names turn N type 2 taken other lang 3 road name 가나대로 | 사아길]");
  MapLib.NAMES.remove(w[3].id);drive(80,90,true,true);ck("none",lines("names turn"),"[names turn N type 2 taken none lang -1 road name 가나대로 |]");
  w=world(70);MapLib.node("e2",200*Math.sin(Math.toRadians(112)),200*Math.cos(Math.toRadians(112)));MapLib.L two=MapLib.road("m1","e2");MapLib.NAMES.put(w[3].id,"자차로");MapLib.NAMES.put(two.id,"가나대로");MapLib.NAMES.put(w[2].id,"마바로");
  drive(90,90,true,true);ck("two ways to the right: neither picked, all named with their angles",lines("names turn").toString().replaceAll("^\\[|\\]$",""),"names turn N type 2 no way lang 3 road name 가나대로 | -90  | 0 마바로 | 70 자차로 | 112 가나대로");
  System.out.println("-- the recorder off");names();world(90);MapLib.names=0;
  List<String> off=drive(100,90,true,false);ck("no such lines, no reads",""+lines("check turn")+lines("names turn")+MapLib.names,"[][]0");
  ck("the pictures are the same",off.equals(on)&&named.equals(on),true);
  System.out.println(bad==0?"MapT300 ok":"MapT300: "+bad+" WRONG");System.exit(bad==0?0:1);}}
