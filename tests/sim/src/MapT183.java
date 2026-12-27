package epp;import android.content.*;import java.io.*;import java.lang.reflect.*;
/** 1.8.3, approval 126 (for the record only): the road taken is written down after every turn straight on or keep left / right that was asked
 *  about at 300 m or less, also when the map had no answer for it. Not for plain turns, not from far away, not for a question that waits
 *  for the turn before (approval 121). Nothing is answered. What is said after an underpass or overpass answer: MapT172. */
public class MapT183{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got.trim().replace("\n"," | ")+"]");if(!ok)bad++;}
 static ByteArrayOutputStream got;static void catchLog(){got=new ByteArrayOutputStream();android.util.Log.out=new PrintStream(got,true);}
 static String logged()throws Exception{android.util.Log.out=null;return got.toString("UTF-8").replaceAll(" (at|on) [\\d.]+ [\\d.]+","");}
 static Method PASS;static MapRead.Ask ask(int id,int type,int m){MapRead.Ask a=new MapRead.Ask();a.id=id;a.type=type;a.meters=m;a.limit=650;a.at=MapRead.now();return a;}
 static String pass(MapRead.Ask a,boolean fresh)throws Exception{catchLog();PASS.invoke(null,a,fresh);return logged();}
 static void setL(String f,long v)throws Exception{Field x=MapRead.class.getDeclaredField(f);x.setAccessible(true);x.setLong(null,v);}
 static void reset()throws Exception{Sim.set("gradeId",0);setL("passUntil",MapRead.now()-1);}
 /** a road is written down once: after each turn here the car is on the other one, beyond the node (link 5) or before it (link 0) */
 static boolean on;static String move(){on=!on;MapT.at(on?100:-100);return on?"link 5 ":"link 0 ";}
 /** the turn's last question, then none for longer than 3 s */
 static String after(MapRead.Ask a)throws Exception{String s=pass(a,true);Thread.sleep(3200);return s+pass(null,false);}
 public static void main(String[] z)throws Exception{MapRead.places=Boolean.TRUE;MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT.c);KorTbt.heading(0);
  PASS=MapRead.class.getDeclaredMethod("passage",MapRead.Ask.class,boolean.class);PASS.setAccessible(true);
  MapT.clear();MapLib.node("m2",0,400);MapLib.kind(MapLib.road("m1","m2"),1,5);MapT.lastAnswer=null;String s,at="";int q0,n=600;
  for(int type:new int[]{3,13,14,49,50,52,53}){reset();n++;at=move();s=after(ask(n,type,40));
   ck("type "+type+", no answer from the map: passed, then the road taken",s.contains("EPP-MAP passed turn "+n+": the car's road read on")&&s.contains(at)&&s.contains(" after turn "+n),s);}
  reset();s=after(ask(650,13,40));ck("the road after it is the one of before: its line all the same",s.contains(at)&&s.contains(" after turn 650"),s);
  s=pass(null,false);ck("the next read on it: no second line",s.length()==0,s);
  for(int type:new int[]{1,2,11,12}){reset();n++;q0=MapLib.queries;s=after(ask(n,type,40));
   ck("type "+type+", a plain turn: no read, no line",s.length()==0&&MapLib.queries==q0,s);}
  reset();s=after(ask(700,13,300));ck("last asked about at 300 m: counts",s.contains("passed turn 700"),s);
  reset();q0=MapLib.queries;s=after(ask(701,13,301));ck("last asked about at 301 m (a route given up): no read, no line",s.length()==0&&MapLib.queries==q0,s);
  reset();s=pass(ask(702,13,900),true)+pass(ask(702,13,250),true);ck("far, then near, still asked about: nothing yet",s.length()==0,s);
  s=pass(ask(703,1,800),true);ck("the next turn asked about: the one before is passed, once",s.contains("passed turn 702")&&!s.contains("after turn"),s);
  at=move();s=pass(null,false);ck("between its questions: the road taken",s.contains(at)&&s.contains(" after turn 702"),s);
  reset();MapRead.Ask w=ask(704,13,200);w.wait=true;q0=MapLib.queries;s=after(w);ck("a question that waits for the turn before: not this turn's metres, nothing",s.length()==0&&MapLib.queries==q0,s);
  reset();s=pass(ask(705,13,100),true)+pass(ask(706,14,200),true);Thread.sleep(3200);at=move();s+=pass(null,false);
  ck("two in a row: each passed, the road after the second",s.contains("passed turn 705")&&s.contains("passed turn 706")&&s.contains(at)&&s.contains(" after turn 706"),s);
  ck("nothing was answered to the CarPlay app",MapT.lastAnswer==null,""+MapT.lastAnswer);
  System.out.println(bad==0?"MapT183 ok":"MapT183 PROBLEMS "+bad);System.exit(bad==0?0:1);}}
