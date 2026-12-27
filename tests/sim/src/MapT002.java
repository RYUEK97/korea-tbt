package epp;import java.io.*;import java.lang.reflect.*;
/** Korea TBT 0.0.2, approval 179: places of MapRead where a fault put in on purpose had gone unseen: the enlarged picture that is not there, the
 *  lane line of the record, how far and how often the shape of a turn ahead is read, and the kind of road into a turn read ahead. */
public class MapT002 extends MapT173{
 static Object call(String n,Object... a)throws Exception{for(Method m:MapRead.class.getDeclaredMethods())if(m.getName().equals(n)&&m.getParameterTypes().length==a.length){m.setAccessible(true);return m.invoke(null,a);}throw new Exception(n);}
 static Object v(String n,Object... x)throws Exception{Field f=MapRead.class.getDeclaredField(n);f.setAccessible(true);if(x.length>0)f.set(null,x[0]);return f.get(null);}
 static ByteArrayOutputStream got;static String log(String of,String n,Object... a)throws Exception{got=new ByteArrayOutputStream();android.util.Log.out=new PrintStream(got,true);call(n,a);android.util.Log.out=null;String s="";for(String l:got.toString("UTF-8").split("\n"))if(l.contains(of))s+=l.trim()+" ";return s.trim();}
 static MapRead.Ask q(int id,int type,float m){MapRead.Ask a=new MapRead.Ask();a.id=id;a.type=type;a.meters=m;a.limit=650;a.at=MapRead.now();return a;}
 static void eq(String what,Object g,Object want){ck(what+(String.valueOf(g).equals(String.valueOf(want))?"":" not ["+want+"]"),String.valueOf(g).equals(String.valueOf(want)),String.valueOf(g));}
 /** the enlarged picture asked for five times with this answer: the reads, and what is known then */
 static int way=50;static String big(long... pic)throws Exception{MapLib.PIC=pic;int n=MapLib.pics;way++;for(int i=0;i<5;i++)call("big",q(5,23,400),new long[][]{{7,way,1,7,way+1}});return (MapLib.pics-n)+" none "+v("bigNone")+" "+v("bigRoad");}
 static void place(double s)throws Exception{MapT168.at(s);}
 public static void main(String[] z)throws Exception{MapRead.places=Boolean.TRUE;MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT168.gap=gap=420;
  System.out.println("-- the stock's enlarged picture");
  eq("there: read once",big(0,11,12163,12165,3),"1 none false 12163");eq("none in the map (-43, -41): not asked again",big(-43,0,0,0,3)+", "+big(-41,0,0,0,0),"1 none true 0, 1 none true 0");
  eq("could not be read: three times, and not taken for none",big(-5,0,0,0,0)+", "+big(-43)+", "+big(0,3,12163,12165,3),"3 none false 0, 3 none false 0, 3 none false 0");
  System.out.println("-- the lanes before a turn, for the record");MapT168.clear();MapLib.node("m1",0,0);MapLib.node("m2",0,400);MapLib.node("X",300,0);MapLib.L in=MapLib.road("m0","m1"),on=MapLib.road("m1","m2");MapLib.road("m1","X");
  long[][] w={{7,on.id,1,400},{7,in.id,1,300}};String[] tail=new String[3];long[][] answers={{0,3,5,1,2,1,1},{-7,-1,0,0,0,0,0},{-9}};
  for(int i=0;i<3;i++){MapLib.LANES=answers[i];v("laneWay",(Object)w);v("laneId",77);v("laneM",500f);tail[i]=log("lanes before turn 77","lanes").replaceAll(".* roads 2 100:\\d+:","");}
  eq("read, refused by the engine, no answer",tail[0]+" | "+tail[1]+" | "+tail[2],"3:5/1/2/1/1:-:0 | -1:0/0/0/0/0:-:-7 | -:-:-:-99");MapLib.LANES=new long[]{0,-1,0,0,0,0,0};
  System.out.println("-- the shape of the turn after the one ahead");GuideFork.Road r=null;for(Method m:GuideFork.class.getDeclaredMethods())if(m.getName().equals("road")){m.setAccessible(true);r=(GuideFork.Road)m.invoke(null,call("reader"),7L,on.id,1,MapRead.now());}
  v("outRoad",r);v("outDir",1);String s="";for(float m:new float[]{600,601,0}){v("shId",0);MapRead.Ask a=q(9,2,300);a.nid=(int)m+20;a.ntype=2;a.nm=m;call("shape",a,127.0,37.0);s+=(int)m+":"+v("shTries")+" ";}
  eq("read up to 600 m between the two turns",s,"600:1 601:0 0:0 ");v("shId",0);MapRead.Ask b=q(9,2,300);b.nid=5;b.ntype=2;b.nm=250;for(int i=0;i<12;i++)call("shape",b,127.0,37.0);eq("eight times at most",v("shTries"),8);
  System.out.println("-- the kind of the road into a turn read ahead (its near picture's distance)");
  for(int kind=0;kind<2;kind++){MapT168.rest();MapT168.clear();MapLib.node("m1",0,0);MapLib.node("m2",0,500);MapLib.node("W",-300,0);MapLib.node("R",300,0);MapLib.road("m0","m1");MapLib.road("m1","m2");MapLib.road("m1","W");MapLib.L e=MapLib.road("m1","R");MapLib.node("S",600,kind==0?8:-8);MapLib.node("B",590,kind==0?-75:75);MapLib.L st=MapLib.road("R","S"),be=MapLib.road("R","B");
   if(kind==0){MapLib.code(e,st,1,18);MapLib.code(e,be,3,12);}else MapLib.ncode(e,be,3,9);MapLib.kind(e,3,2);
   String a=approach(200+30*kind,kind==0?13:1,300);
   eq(kind==0?"a fork into an underpass":"a turn onto a motorway",(kind==0?x("ntype"):x("nfar"))+" road "+x("nroad")+" link "+x("nlink")+" / "+v("preRoad")+" "+v("preLink"),(kind==0?46:162)+" road 3 link 2 / 3 2");}
  System.out.println(bad==0?"MapT002 ok":"MapT002 "+bad+" WRONG");System.exit(bad==0?0:1);}}
