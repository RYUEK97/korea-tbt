package epp;
import android.content.*;
/** 1.3.3 beta (approval 402): a roundabout that follows the turn ahead within 600 m: its ways out are read ahead from the way the turn ahead takes, and its near picture has the side streets
 *  from the first moment. A right turn at m1, len m on east a ring of 15 m, ways out south, east and north; made-up roads. */
public class MapT402{static int bad;static long gap=420;static void ck(String w,boolean ok,String s){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+s+"]");if(!ok)bad++;}
 static final int ALL=1<<11|1|1<<4;
 /** a ring of four roads, its west end at x,y; ways out of 400 m to those of south, east, north that are in which; the way out to the north leads to node to when given */
 static void ring(String n,int x,int y,String which,String to){MapLib.node(n+"S",x+15,y-15);MapLib.node(n+"E",x+30,y);MapLib.node(n+"N",x+15,y+15);
  for(String[] r:new String[][]{{n,n+"S"},{n+"S",n+"E"},{n+"E",n+"N"},{n+"N",n}})MapLib.ONE.add(MapLib.road(r[0],r[1]).id);
  if(which.contains("S")){MapLib.node(n+"S1",x+15,y-415);MapLib.road(n+"S",n+"S1");}if(which.contains("E")){MapLib.node(n+"E1",x+430,y);MapLib.road(n+"E",n+"E1");}
  if(which.contains("N")){if(to==null){to=n+"N1";MapLib.node(to,x+15,y+415);}MapLib.road(n+"N",to);}}
 static void world(int len,String which,boolean isRing)throws Exception{MapT168.rest();MapLib.ONE.clear();MapLib.OUTS=0;MapLib.OSLOW=0;MapT173.world(len);java.util.Iterator<MapLib.L> i=MapLib.R.iterator();while(i.hasNext()){MapLib.L l=i.next();if(l.a.equals("R"))i.remove();}
  if(isRing)ring("R",len,0,which,null);else{MapLib.road("R","RN");MapLib.road("R","RE");}}
 static int[] east(int k,int exit,double e,int shown,int len)throws Exception{for(MapLib.L l:MapLib.R)if(l.a.equals("m1")&&l.b.equals("R")){MapLib.at=l.id;MapLib.dir=1;MapLib.along=Math.max(0,e);}
  Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",Sim.lat(0)).putExtra(X+"LON",127.0+Math.max(0,e)/(6371000*Math.cos(Math.toRadians(37)))*180/Math.PI);g.putExtra(X+"HEADING",90);MapRead.position(g);
  return phone(k,30,exit,shown,len);}
 static int[] phone(int k,int type,int exit,int shown,int len)throws Exception{MapT168.ask=null;MapT168.lastAnswer=null;KorTbt.seen(shown,shown+" m");KorTbt.between(len);KorTbt.trip(-1);int[] r=KorTbt.turn(105,k,type,0,1,exit,shown,1,"","나길",null);KorTbt.none();KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);
  MapT173.answer();Thread.sleep(gap);return r;}
 /** towards the right turn at m1, the roundabout len on in the phone's list */
 static void approach(int k,int exit,int len)throws Exception{for(int m=640;m>=40;m-=30){MapT168.at(-m);MapT168.ask=null;MapT168.lastAnswer=null;KorTbt.seen(m,m+" m");KorTbt.between(0);KorTbt.trip(-1);KorTbt.turn(66,k,2,0,0,0,m,1,"","가길",null);KorTbt.none();
   KorTbt.ahead(1,105,30,0,1,exit,len,len+"m","나길");KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);MapT173.answer();Thread.sleep(gap);}}
 static String run(int k,int exit,int len)throws Exception{approach(k,exit,len);StringBuilder s=new StringBuilder(MapT173.x("ntype")+"/"+MapT173.x("nroads")+" then");String was="";
  for(int[] e:new int[][]{{5,40},{10,len-10},{30,len-30},{60,len-60},{90,len-90},{120,len-120}}){int[] r=east(k+3,exit,e[0],e[1],len);String p=r[0]+"/"+r[1]+"/"+r[2]+(r[3]>0?"":"-");if(!p.equals(was))s.append(' ').append(p);was=p;}return s.toString();}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);KorTbt.places=false;MapRead.places=false;MapT168.gap=gap;String s,l;int k=900;
  world(300,"SEN",true);MapT173.catchLog();s=run(k+=6,-90,340);l=MapT173.logged();ck("a right turn, then a roundabout to the left: its side streets from the first moment, no change after",s.equals("32/"+ALL+" then 32/"+ALL+"/36"),s);
  ck("read once",MapT173.count(l,"ring ahead ")==1&&l.contains("same 1 after"),l.contains("ring ahead")?l.substring(l.indexOf("ring ahead")).split("\n")[0]:"no line");
  world(300,"SE",true);s=run(k+=6,90,320);ck("two ways out, to the right",s.equals("32/17 then 32/17/12"),s);
  world(300,"SEN",true);s=run(k+=6,-90,640);ck("more than 600 m on: not read ahead",s.startsWith("0/0 then"),s);
  world(300,"",false);s=run(k+=6,-90,300);ck("no ring in the map: the phone's own shape, nothing ahead",s.startsWith("0/0 then 32/2048/36"),s);
  world(300,"SE",true);s=run(k+=6,-90,340);ck("no way out near the phone's angle: nothing ahead",s.startsWith("0/0 then 32/2048/36"),s);
  world(300,"SEN",true);MapLib.OSLOW=30;s=run(k+=6,-90,340);MapLib.OSLOW=0;ck("slow reads: in parts",s.equals("32/"+ALL+" then 32/"+ALL+"/36"),s);
  world(300,"SEN",true);MapLib.OUTS=-40;s=run(k+=6,-90,340);MapLib.OUTS=0;ck("the engine does not give the roads: the picture of before",s.startsWith("0/0 then 32/2048/36"),s);
  // read ahead, then the ring cannot be read as it comes up: what was read stays
  world(300,"SEN",true);approach(k+=6,-90,340);MapLib.OUTS=-40;s="";for(int e=5;e<=200;e+=15){int[] r=east(k+3,-90,e,e==5?40:340-e,340);String p=r[0]+"/"+r[1]+"/"+r[2];if(!s.endsWith(p))s+=" "+p;}MapLib.OUTS=0;ck("read ahead, not read again: it stays",s.equals(" 32/"+ALL+"/36"),s);
  // another roundabout than the one in the list comes up (a new route)
  world(300,"SEN",true);approach(k+=6,-90,340);int[] r=east(k+3,90,5,40,340);ck("another way out than the list had: not the shape read for that one",r[2]==12&&(r[1]==16||r[1]==ALL),r[0]+"/"+r[1]+"/"+r[2]);
  // a roundabout after a roundabout: m1 itself is one, left by its way north, 300 m on the next
  MapT168.rest();MapT168.clear();MapLib.ONE.clear();MapLib.node("m1",0,0);MapLib.node("e",15,15);MapLib.node("n",0,30);MapLib.node("w",-15,15);MapLib.road("m0","m1");for(String[] q:new String[][]{{"m1","e"},{"e","n"},{"n","w"},{"w","m1"}})MapLib.ONE.add(MapLib.road(q[0],q[1]).id);
  MapLib.node("q",0,330);MapLib.road("n","q");MapLib.node("e1",400,15);MapLib.road("e","e1");MapLib.node("qe",15,345);MapLib.node("qn",0,360);MapLib.node("qw",-15,345);for(String[] q:new String[][]{{"q","qe"},{"qe","qn"},{"qn","qw"},{"qw","q"}})MapLib.ONE.add(MapLib.road(q[0],q[1]).id);
  MapLib.node("qe1",400,345);MapLib.road("qe","qe1");MapLib.node("qn1",0,800);MapLib.road("qn","qn1");k+=6;
  for(int m=400;m>=30;m-=20){MapT168.at(-m);MapT168.ask=null;MapT168.lastAnswer=null;KorTbt.seen(m+43,m+43+" m");KorTbt.between(0);KorTbt.trip(-1);KorTbt.turn(96,k,28,0,1,0,m+43,1,"","가길",null);KorTbt.none();KorTbt.ahead(1,99,28,0,1,90,321,"321m","나길");KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);MapT173.answer();Thread.sleep(gap);}
  ck("a roundabout after a roundabout: read ahead from the first one's way out",MapT173.x("ntype")==32&&MapT173.x("nroads")==17&&MapT173.x("ndir")==12,MapT173.x("ntype")+"/"+MapT173.x("nroads")+"/"+MapT173.x("ndir"));
  System.out.println(bad==0?"MapT402 ok":"PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
