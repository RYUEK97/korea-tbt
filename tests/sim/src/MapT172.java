package epp;import android.content.*;import java.io.*;import java.lang.reflect.*;
/** 1.7.2, approval 67 (for the record only): the "road" line tells overpass and underpass, and after a turn the map answered as an
 *  underpass or overpass (43 to 46) the car's road is read on for 20 s without a question (MapRead.passage). Nothing is answered. */
public class MapT172{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got.trim().replace("\n"," | ")+"]");if(!ok)bad++;}
 static ByteArrayOutputStream got;static void catchLog(){got=new ByteArrayOutputStream();android.util.Log.out=new PrintStream(got,true);}
 static String logged()throws Exception{android.util.Log.out=null;return got.toString("UTF-8").replaceAll(" (at|on) [\\d.]+ [\\d.]+","");}
 static Method PASS,ANS,KIND;static MapRead.Ask ask(int id){MapRead.Ask a=new MapRead.Ask();a.id=id;a.type=13;a.meters=300;a.limit=650;a.at=MapRead.now();return a;}
 static String pass(MapRead.Ask a,boolean fresh)throws Exception{catchLog();PASS.invoke(null,a,fresh);return logged();}
 static void setL(String f,long v)throws Exception{Field x=MapRead.class.getDeclaredField(f);x.setAccessible(true);x.setLong(null,v);}
 public static void main(String[] z)throws Exception{MapRead.places=Boolean.TRUE;MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT.c);KorTbt.heading(0);
  PASS=MapRead.class.getDeclaredMethod("passage",MapRead.Ask.class,boolean.class);PASS.setAccessible(true);
  ANS=MapRead.class.getDeclaredMethod("answer",MapRead.Ask.class,float[].class);ANS.setAccessible(true);
  KIND=MapRead.class.getDeclaredMethod("kind",long[].class,MapRead.Ask.class);KIND.setAccessible(true);
  MapT.clear();MapLib.node("m2",0,400);MapLib.L main=MapLib.R.get(0),under=MapLib.road("m1","m2");MapLib.kind(under,1,5);
  MapT.at(-300);
  // the line of a lookup
  catchLog();KIND.invoke(null,MapLib.query(null),ask(777));String s=logged();
  ck("a lookup's road line tells over and under",s.contains("EPP-MAP road type 5 link 0 class 7 rank 3 speed 4 lanes 5 over 0 under 0 turn 777 m 300"),s);
  // a plain answer: nothing afterwards
  MapRead.Ask a=ask(777);ANS.invoke(null,a,new float[]{13,0,90});Thread.sleep(3200);int q0=MapLib.queries;s=pass(null,false);
  ck("after a plain turn's answers stop: no reads, no line",s.length()==0&&MapLib.queries==q0,s);
  // an underpass answered, asked on: nothing yet
  a=ask(777);ANS.invoke(null,a,new float[]{46,0,270});s=pass(ask(777),true);q0=MapLib.queries;
  ck("an underpass answered (46), the turn still asked about: nothing yet",s.length()==0,s);
  Thread.sleep(1500);s=pass(ask(777),true)+pass(null,false);
  ck("1.5 s on, a pause between its questions: nothing yet",s.length()==0&&MapLib.queries==q0,s);
  // the questions stop (the turn is passed, the next one far away)
  Thread.sleep(3200);MapT.lastAnswer=null;MapT.at(100);MapLib.UNDER=1;s=pass(null,false);
  ck("no question for 3 s: the turn counts as passed, the road is read",s.contains("EPP-MAP passed turn 777: the car's road read on")&&s.contains("EPP-MAP road type 1 link 5 class 7 rank 3 speed 4 lanes 5 over 0 under 1 after turn 777"),s);
  q0=MapLib.queries;s=pass(null,false);ck("the next read on the same road: read, no second line",s.length()==0&&MapLib.queries==q0+1,s);
  MapLib.UNDER=0;MapLib.OVER=1;MapT.at(-100);s=pass(null,false);MapLib.OVER=0;
  ck("another road (here the one beside, an overpass): its line",s.contains("road type 5 link 0 class 7 rank 3 speed 4 lanes 5 over 1 under 0 after turn 777"),s);
  ck("nothing was answered to the CarPlay app",MapT.lastAnswer==null,""+MapT.lastAnswer);
  q0=MapLib.queries;s=pass(ask(888),true);ck("while another turn is asked about: no extra read (its lookups write the line)",MapLib.queries==q0&&s.length()==0,s);
  setL("passUntil",MapRead.now()-1);q0=MapLib.queries;s=pass(null,false);ck("after the 20 s: no more reads",MapLib.queries==q0&&s.length()==0,s);
  // another turn asked about right after the underpass turn
  a=ask(901);ANS.invoke(null,a,new float[]{44,0,90});s=pass(ask(902),true);
  ck("the next turn asked about at once: passed, told once",s.contains("passed turn 901")&&!s.contains("after turn"),s);
  MapT.at(120);MapLib.UNDER=1;s=pass(null,false);MapLib.UNDER=0;ck("then between the questions: the road after turn 901",s.contains("under 1 after turn 901"),s);
  Field pm=MapRead.class.getDeclaredField("PASS_MS");pm.setAccessible(true);ck("the reads go on for 20 s",pm.getLong(null)==20000L,""+pm.getLong(null));
  System.out.println(bad==0?"MapT172 ok":"MapT172 PROBLEMS "+bad);System.exit(bad==0?0:1);}}
