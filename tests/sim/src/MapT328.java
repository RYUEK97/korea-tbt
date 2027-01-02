package epp;
import android.content.*;import java.util.*;
/** 1.1.1. 328: a roundabout ahead and the phone's next two turns: the drive record gets the way out the car's map points to (RingExit, MapRead.ring), the
 *  screen and the answers stay as they are, in parts that do not hold the lookups. 329: a plain junction's shape with the first lookup that finds it.
 *  Made-up roads: a road north to a ring of 15 m, ways out east, north and west, each with a crossing farther on. */
public class MapT328{
 static int bad;static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static final ArrayList<String> LOG=new ArrayList<>();static java.lang.reflect.Method RING;static int FAR=500;static long most;static int parts;
 /** e, n, w: metres from the ring to the crossing on that way out; 0: the way out ends without one */
 static void ring(int e,int n,int w)throws Exception{MapT168.rest();MapT168.clear();MapLib.ONE.clear();MapLib.node("m1",0,0);MapLib.node("e",15,15);MapLib.node("n",0,30);MapLib.node("w",-15,15);MapLib.road("m0","m1");
  for(String[] r:new String[][]{{"m1","e"},{"e","n"},{"n","w"},{"w","m1"}})MapLib.ONE.add(MapLib.road(r[0],r[1]).id);
  arm("e",15,15,1,0,e);arm("n",0,30,0,1,n);arm("w",-15,15,-1,0,w);}
 static void arm(String f,int x,int y,int dx,int dy,int m){MapLib.node(f+"1",x+dx*(m>0?m:400),y+dy*(m>0?m:400));MapLib.road(f,f+"1");if(m<=0)return;
  MapLib.node(f+"2",x+dx*(m+200),y+dy*(m+200));MapLib.node(f+"L",x+dx*m-dy*90,y+dy*m+dx*90);MapLib.node(f+"R",x+dx*m+dy*90,y+dy*m-dx*90);for(String t:new String[]{"2","L","R"})MapLib.road(f+"1",f+t);}
 /** the car from 500 m to the ring, the phone's metres to the way out; the pictures, and the record's ring lines in LOG */
 static String drive(int k,int type,int exit,int out,int t1,int m1,int t2,int m2,boolean read)throws Exception{StringBuilder s=new StringBuilder();String was="";LOG.clear();most=0;parts=0;
  for(int real=FAR;real>=20;real-=10){MapT168.at(-real);MapT168.ask=null;MapT168.lastAnswer=null;int m=real+out;KorTbt.seen(m,m+" m");KorTbt.between(0);KorTbt.trip(-1);
   int[] r=KorTbt.turn(96,k,type,0,type==6?0:1,exit,m,1,"","길",null);int far=KorTbt.far;if(far>=64){KorTbt.none();if(t1>0&&KorTbt.ahead(1,71,t1,0,0,0,m1,m1+"m","가")!=0&&t2>0)KorTbt.ahead(2,71,t2,0,0,0,m2,m2+"m","나");}
   KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);
   if(MapT168.ask!=null){Sim.set("started",true);MapRead.onAsk(MapT168.ask);java.lang.reflect.Field f=MapRead.class.getDeclaredField("ask");f.setAccessible(true);MapRead.Ask a=(MapRead.Ask)f.get(null);f.set(null,null);
    if(a!=null){MapRead.lookup(a);long t=MapRead.now();if(read)RING.invoke(null,a);t=MapRead.now()-t;if(t>0){parts++;most=Math.max(most,t);}}}
   String p=r[0]+"/"+r[1]+"/"+r[2]+"/"+far+(MapT168.lastAnswer==null?"":" "+MapT168.lastAnswer.getIntExtra("type",0));if(!p.equals(was)){s.append(' ').append(p).append('@').append(real);was=p;}
   Thread.sleep(420);}
  return s.toString();}
 static String ringLine(int i){return i<LOG.size()?LOG.get(i):"none of "+LOG.size();}
 static void places(Boolean on)throws Exception{MapRead.places=on;KorTbt.places=on;}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);KorTbt.heading(0);places(true);
  RING=MapRead.class.getDeclaredMethod("ring",MapRead.Ask.class);RING.setAccessible(true);
  java.io.PrintStream real=System.out;android.util.Log.out=new java.io.PrintStream(new java.io.OutputStream(){StringBuilder b=new StringBuilder();@Override public void write(int c){if(c!='\n'){b.append((char)c);return;}String l=b.toString();b.setLength(0);if(l.contains(" ring turn "))LOG.add(l.trim());}});
  String s,o;MapLib.OUTS=0;int k=3;
  // left (270 degrees): the third way out, 64 m round the ring
  ring(0,300,120);s=drive(k+=3,30,-90,64,1,120,2,900,true);
  ck("Naver Map, left: the way out by the map is the phone's, twice in the record",LOG.size()==2&&ringLine(0).contains("phone -90 next 1+120 2+900 -> -90 sure ")&&ringLine(0).contains(" right ring 84 at ")&&ringLine(1).contains(" right "),LOG.toString());
  ring(0,300,120);o=drive(k+=3,30,-90,64,1,120,2,900,false);ck("the pictures and the answers are those without the reading",s.equals(o),s+" |"+o);
  ring(0,300,120);s=drive(k+=3,6,0,64,1,120,0,0,true);ck("Kakao Navi, no angle: chosen",ringLine(0).contains("phone - next 1+120 0+0 -> -90 sure ")&&ringLine(0).contains(" chosen "),LOG.toString());
  ring(0,300,120);o=drive(k+=3,6,0,64,1,120,0,0,false);ck("its pictures stay as they are",s.equals(o)&&s.contains("96"),s+" |"+o);
  ring(120,300,0);s=drive(k+=3,30,-90,21,2,120,0,0,true);ck("the map points another way than the phone: wrong",ringLine(0).contains("-> 90 sure ")&&ringLine(0).contains(" wrong "),LOG.toString());
  ring(200,200,200);s=drive(k+=3,6,0,43,0,0,0,0,true);ck("no next turn, the way round alone: open",ringLine(0).contains(" open "),LOG.toString());
  MapT168.rest();MapT168.clear();MapLib.ONE.clear();MapLib.node("m1",0,0);MapLib.node("E",300,0);MapLib.node("N",0,900);MapLib.road("m0","m1");MapLib.road("m1","E");MapLib.road("m1","N");
  s=drive(k+=3,6,0,40,1,120,0,0,true);ck("no ring there",ringLine(0).contains("-> none (no ring)"),LOG.toString());
  // the ring's roads go both ways: none
  ring(0,300,120);MapLib.ONE.clear();s=drive(k+=3,6,0,64,1,120,0,0,true);ck("a ring of two-way roads is none",ringLine(0).contains("-> none (no ring)")||ringLine(0).contains("-> none (road"),LOG.toString());
  // each read takes 9 ms: in parts
  ring(200,300,120);MapLib.OSLOW=30;s=drive(k+=3,30,-90,64,1,120,2,900,true);MapLib.OSLOW=0;ck("slow reads: in parts of "+MapRead.RING_MS+" ms and one read at most, and it comes to an end",most<=MapRead.RING_MS+30&&LOG.size()==2&&ringLine(0).contains(" right "),most+" ms, "+parts+" parts "+LOG);
  ring(200,300,120);MapLib.R.remove(0);for(int i=0;i<=30;i++)MapLib.node("m"+(100+i),0,-900+i*20);MapLib.road("m0","m101");for(int i=1;i<30;i++)MapLib.road("m"+(100+i),"m"+(101+i));MapLib.road("m130","m1");MapLib.OSLOW=130;FAR=600;s=drive(k+=3,6,0,64,1,120,2,900,true);MapLib.OSLOW=0;FAR=500;ck("very slow reads: given up after "+MapRead.RING_ROUNDS+" lookups",LOG.size()>=1&&ringLine(0).contains("none (too much to read)")&&parts<=2*MapRead.RING_ROUNDS,most+" ms, "+parts+" parts "+LOG);
  MapLib.OUTS=-40;ring(0,300,120);s=drive(k+=3,6,0,64,1,120,0,0,true);ck("the engine does not give the roads: said so",ringLine(0).contains("-> none (road ahead not read)"),LOG.toString());MapLib.OUTS=0;
  ring(0,300,120);places(false);int b=MapLib.outs;s=drive(k+=3,6,0,64,1,120,0,0,true);ck("without the drive recorder nothing of the ring is read or asked (408: the fork on the way, once)",LOG.isEmpty()&&MapLib.outs<=b+1&&(MapT168.ask==null||MapT168.ask.getIntExtra("ring",0)==0),LOG+" "+(MapLib.outs-b));places(true);
  ring(0,300,120);s=drive(k+=3,2,0,0,1,120,0,0,true);ck("another turn is no roundabout",LOG.isEmpty(),LOG.toString());
  // 329
  if(Sim.LATE==0)for(int off:new int[]{0,20,-20,32}){MapT168.rest();MapT168.clear();MapLib.node("m1",0,0);MapLib.node("W",-200,0);MapLib.node("E",200,0);MapLib.node("N",0,300);MapLib.road("m0","m1");for(String t:new String[]{"W","E","N"})MapLib.road("m1",t);
   k+=3;int first=-1,n=0;for(int m=300;m>=200;m-=10){MapT168.frame(k,1,m,m+off,"길");if(MapT168.ask!=null&&Sim.looked){n++;if(first<0&&MapT168.lastAnswer!=null&&MapT168.lastAnswer.getIntExtra("type",0)==13)first=n;}}
   ck("329: the phone "+off+" m off: the shape with lookup "+(Math.abs(off)<=25?1:2),off==32?first==2:first==1,"lookup "+first);}
  android.util.Log.out=null;System.out.println(bad==0?"MapT328 ok":"PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
