package epp;import android.content.*;import java.io.File;import java.lang.reflect.*;import java.util.*;
/** 1.2.0 (approval 357): the check of the V040's engine (EngineCheck): the steps, what stops it, what stays over the app's end, that nothing the screen is told
 *  is another thing meanwhile, and that a car that passed reads its map at once from then on. Made-up roads. */
public class MapT357{static int bad;static List<String> out=new ArrayList<>();
 static void ck(String w,boolean ok,Object g){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static Object get(Class<?> c,String n)throws Exception{Field f=c.getDeclaredField(n);f.setAccessible(true);return f.get(null);}
 static Context c=new Context(){@Override public void sendBroadcast(Intent i){if("epp.tbt.MAPR".equals(i.action))out.add(String.valueOf(new TreeMap<String,Object>((Map<String,Object>)ex(i))));}};
 static Object ex(Intent i){try{for(Field f:Intent.class.getDeclaredFields()){f.setAccessible(true);Object o=f.get(i);if(o instanceof Map)return o;}}catch(Exception e){}throw new IllegalStateException();}
 static MapRead.Ask ask(int id,int type,int m,int nid,int nm){MapRead.Ask a=new MapRead.Ask();a.id=id;a.type=type;a.meters=m;a.limit=300;a.at=MapRead.now();a.nid=nid;a.ntype=nid==0?-1:1;a.nm=nm;a.to="com.hkmc.gpm";return a;}
 static void world(){MapT.clear();MapLib.node("m2",0,300);MapLib.node("R",300,40);MapLib.node("W",-300,0);MapLib.node("RN",320,340);MapLib.node("RS",310,-300);MapLib.road("m1","m2");MapLib.L r=MapLib.road("m1","R");MapLib.road("m1","W");MapLib.road("R","RN");MapLib.road("R","RS");MapLib.OUTS=0;}
 static void answer(MapRead.Ask a,float[] f)throws Exception{Method m=MapRead.class.getDeclaredMethod("answer",MapRead.Ask.class,float[].class);m.setAccessible(true);m.invoke(null,a,f);}
 static void where(double north){long[] p=new long[]{Math.round(127*360000.),Math.round(Sim.lat(north)*360000)};MapLib.WHERE=new long[]{0,p[0],p[1],p[0],p[1],300};}
 /** a drive: 600 m to 10 m before a right turn, a left turn after it; what the screen's side is told; check: with the check beside */
 static List<String> drive(boolean check)throws Exception{world();out=new ArrayList<>();Sim.set("roadType",-1);Sim.set("roadLink",-1);
  Sim.set("spots",0);if(check)EngineCheck.begin();
  for(int k=0;k<2;k++)for(int m=600;m>=10;m-=20){MapT.at(-m);where(-m);MapRead.Ask a=ask(100+k,2,m,200+k,300);float[] f=k==1&&m<300?new float[]{46,0,90}:null;answer(a,f);if(check)EngineCheck.step(a,"none");SimClock.sleep(600);}
  return out;}
 static EngineCheck.State st(File f,long boot,int pid)throws Exception{return EngineCheck.State.open(f,boot,pid);}
 static String step()throws Exception{return get(EngineCheck.class,"step")+(EngineCheck.on||EngineCheck.live?"":" off");}
 static File fresh()throws Exception{File f=File.createTempFile("check","s");f.delete();f.deleteOnExit();return f;}
 static void go(int n)throws Exception{for(int i=0;i<n;i++){MapT.at(-400);where(-400);EngineCheck.step(ask(300,2,400,0,0),"none");SimClock.sleep(600);}}
 public static void main(String[] z)throws Exception{MapRead.places=Boolean.TRUE;MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();Sim.set("guard",g);Sim.set("ctx",c);
  List<String> plain=drive(false);EngineCheck.state=st(fresh(),1,10);android.util.Log.out=System.out;List<String> with=drive(true);android.util.Log.out=null;
  for(int i=0,n=0;i<plain.size()&&n<3;i++)if(!plain.get(i).equals(with.get(i))){n++;System.out.println(i+"\n  "+plain.get(i)+"\n  "+with.get(i));}
  ck("until it is live the screen is told the same",plain.equals(with)&&plain.size()==60,plain.size());
  ck("all six steps came: live",step().equals("7")&&EngineCheck.live,step());
  // what does not fit stops it
  MapLib.BEGIN=new long[]{-64,1,0};EngineCheck.state=st(fresh(),1,10);EngineCheck.begin();go(12);ck("names not as recorded: off at step 1, nothing of the engine run",step().equals("1 off"),step());MapLib.BEGIN=new long[]{0,1,1};
  EngineCheck.state=st(fresh(),1,10);EngineCheck.begin();for(int i=0;i<12;i++){MapT.at(-400);where(3000);EngineCheck.step(ask(300,2,400,0,0),"none");SimClock.sleep(600);}ck("the car's place 3.4 km off: off at step 2",step().equals("2 off"),step());
  EngineCheck.state=st(fresh(),1,10);EngineCheck.begin();go(9);long o=MapLib.OUTS;MapLib.OUTS=-62;go(14);ck("the roads going on do not fit: off at step 5",step().equals("5 off"),step());MapLib.OUTS=o;
  EngineCheck.state=st(fresh(),1,10);EngineCheck.begin();go(14);ck("then step 6, not live",step().equals("6")&&!EngineCheck.live,step());go(2);ck("live",EngineCheck.live,step());
  EngineCheck.begin();ck("begun again, passed: live at once, no step again",EngineCheck.live&&!EngineCheck.on,step());int q=MapLib.calls;go(5);ck("  nothing more of the check",MapLib.calls==q,MapLib.calls-q);
  MapLib.BEGIN=new long[]{-64,1,0};EngineCheck.begin();ck("passed, but the names are not found: not read",!EngineCheck.live&&!EngineCheck.on&&EngineCheck.why.startsWith("names -64"),EngineCheck.why);MapLib.BEGIN=new long[]{0,1,1};
  EngineCheck.state=st(fresh(),1,10);EngineCheck.begin();go(5);MapLib.DEAD=true;go(100);ck("a car park, no road a hundred times: waits at step 3",step().equals("3"),step());go(60);ck("150 times: off",!EngineCheck.on,step());
  // read: what ends it
  EngineCheck.State v=st(fresh(),1,10);v.pass();EngineCheck.state=v;EngineCheck.begin();MapRead.shadow(ask(300,2,400,0,0));String w=null;int k=0;while(w==null&&k<400){MapT.at(-400);k++;w=EngineCheck.looked(false,5);}ck("read: 150 times no road with a position: why it is left alone",k==150&&w.equals("engine check: 150 times no road"),k+" "+w);MapLib.DEAD=false;
  EngineCheck.begin();MapT.at(-400);MapRead.shadow(ask(300,2,400,0,0));for(k=0,w=null;w==null&&k<400;k++)w=EngineCheck.looked(true,k%2==0?2500:100);ck("  5 lookups over 2 s",k==9&&w.startsWith("engine check: too slow"),k+" "+w);
  EngineCheck.begin();for(k=0,w=null;w==null&&k<400;k++)w=EngineCheck.looked(k%3==0,100);ck("  else it goes on, an answer or none",w==null,k);
  // the app's end
  File f=fresh();EngineCheck.State s=st(f,1,10);ck("first start",s.begin()==null&&!s.passed(),"");s=st(f,1,11);ck("the app ended once outside a step: checked on",s.begin()==null,"");s=st(f,1,12);w=s.begin();ck("twice in one start of the car: not in this one",w!=null&&w.contains("twice while it ran"),w);
  ck("the next start of the car: again",st(f,2,13).begin()==null,"");
  f=fresh();s=st(f,1,10);s.begin();s.in(4);w=st(f,1,11).begin();ck("died inside step 4: off for good",w!=null&&w.contains("inside step 4")&&st(f,9,20).begin()!=null,w);
  f=fresh();s=st(f,1,10);s.begin();s.in(2);s=st(f,2,11);ck("the power went inside a step: again once",s.begin()==null,"");s.in(6);w=st(f,3,12).begin();ck("twice: off for good",w!=null&&w.contains("twice inside step 6")&&st(f,4,13).begin()!=null,w);
  f=fresh();s=st(f,1,10);s.begin();s.rest();ck("stopped by itself, then the app started again: again",st(f,1,11).begin()==null,"");
  f=fresh();s=st(f,1,10);s.begin();ck("the car off outside a step: again, as often as it likes",st(f,2,10).begin()==null&&st(f,3,10).begin()==null&&st(f,4,10).begin()==null,"");
  f=fresh();s=st(f,1,10);s.begin();s.pass();ck("passed stays over the car's starts",st(f,1,11).passed()&&st(f,7,12).passed(),"");
  f=fresh();try(java.io.RandomAccessFile o1=new java.io.RandomAccessFile(f,"rw")){o1.setLength(40);o1.writeInt(357);o1.seek(28);o1.writeInt(1);}ck("another version's file (the trial's): begins anew",!st(f,1,10).passed(),"");
  System.out.println(bad==0?"MapT357 ok":"MapT357 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
