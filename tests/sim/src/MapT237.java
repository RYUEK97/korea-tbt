package epp;import java.io.*;import java.nio.file.*;import java.util.*;
/** 0.4.0, approval 237: a road of type 5 and link type 2 whose name the driver registered counts as an urban expressway for the turn into it: its near picture
 *  comes up from 550 m. Through the real MapRead and KorTbt; the names and places are made up. */
public class MapT237{static int bad,idx=0;static File f;static ByteArrayOutputStream log=new ByteArrayOutputStream();
 static void ck(String w,Object got,Object want){boolean ok=String.valueOf(got).equals(String.valueOf(want));System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+got+"]"+(ok?"":", not ["+want+"]"));if(!ok)bad++;}
 static MapLib.L into;
 /** crossroads at 0; the last 450 m to it are the road into the turn */
 static void world(int type,int link,String name,int own)throws Exception{MapT168.clear();MapLib.NAMES.clear();MapLib.names=0;KorRoads.again();MapLib.node("ma",0,-450);MapLib.node("m1",0,0);MapLib.node("m2",0,400);MapLib.node("w1",-200,0);MapLib.node("e1",300,0);
  MapLib.L car=MapLib.road("m0","ma");into=MapLib.road("ma","m1");MapLib.road("m1","m2");MapLib.road("m1","w1");MapLib.road("m1","e1");MapLib.kind(into,type,link);MapLib.kind(car,own,2);if(name!=null)MapLib.NAMES.put(into.id,name);log.reset();}
 static void names(String...n)throws Exception{Files.write(f.toPath(),String.join("\n",n).getBytes("UTF-8"));}
 /** metres at which the near picture came up; "a-b" when it went down again */
 static String near()throws Exception{String s="";boolean up=false;idx+=3;for(int m=900;m>=100;m-=5){int[] r=MapT168.frame(idx,2,m,m,"가 방면");if(r[3]>0!=up){up=!up;s+=(s.isEmpty()?"":up?" ":"-")+m;}}MapT168.rest();int at=s.isEmpty()||s.contains("-")?0:Integer.parseInt(s);/* by the speed a little farther out */return at>=350&&at<=375?"350 m":at>=550&&at<=575?"550 m":s;}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);
  f=File.createTempFile("tbt-roads",null);KorRoads.file=f.getPath();android.util.Log.out=new PrintStream(log,true,"UTF-8");
  names("가나 순환로","","다라대로 ");
  world(5,2,"마바로",5);ck("a general road, its name not registered",near(),"350 m");
  world(5,2,"가나순환로",5);ck("registered, but for a blank",near(),"550 m");ck("  its name read once",MapLib.names,1);
  String l=log.toString("UTF-8");if(System.getProperty("show")!=null)System.out.println(l);ck("  the line says so",l.contains("type 5 link 2")&&l.contains(" registered"),true);ck("  without the name",l.contains("가나"),false);
  world(5,2,"다라대로",5);ck("another one of the list",near(),"550 m");
  world(5,2,null,5);ck("no name in the map",near(),"350 m");
  world(5,2,"가나순환로2",5);ck("a longer name",near(),"350 m");
  world(5,0,"가나순환로",5);ck("another link type (a side road of that name)",near(),"350 m");ck("  its name not read",MapLib.names,0);
  world(3,2,"가나순환로",5);ck("another road type",near(),"350 m");
  world(1,2,"마바로",5);ck("an urban expressway of the map as before",near(),"550 m");
  world(5,2,"마바로",5);MapLib.NAMES.put(MapLib.R.get(0).id,"가나순환로");ck("the car's own road registered, the one into the turn not: 350 m as before",near(),"350 m");
  names();world(5,2,"가나순환로",5);ck("none registered",near(),"350 m");ck("  no name read",MapLib.names,0);
  f.delete();world(5,2,"가나순환로",5);ck("no file",near(),"350 m");
  System.out.println(bad==0?"MapT237 ok":"MapT237: "+bad+" WRONG");System.exit(bad==0?0:1);}}
