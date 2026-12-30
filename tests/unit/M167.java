package epp;
import java.io.File;import java.lang.reflect.*;import java.nio.*;import java.nio.channels.FileChannel;import java.io.RandomAccessFile;
/** 1.6.7, approval 25: the guard flags of MapRead's map reads are cleared also when Java throws in a read. Here the native library is not
 *  loaded, so every MapLib call throws UnsatisfiedLinkError: exactly the case. After it, a new start in the same boot must find all reads on. */
public class M167{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static Field G;static File F;
 static int at(int b)throws Exception{RandomAccessFile a=new RandomAccessFile(F,"r");try{return a.getChannel().map(FileChannel.MapMode.READ_ONLY,0,64).order(ByteOrder.BIG_ENDIAN).getInt(b);}finally{a.close();}}
 static String flags()throws Exception{return "in "+at(12)+" pic "+at(32)+" kind "+at(48)+" lane "+at(56);}
 static Object call(String name,Class<?>[] t,Object... a)throws Exception{Method m=MapRead.class.getDeclaredMethod(name,t);m.setAccessible(true);try{return m.invoke(null,a);}catch(InvocationTargetException e){return e.getCause();}}
 static MapRead.Guard start(long boot,int pid)throws Exception{MapRead.Guard g=MapRead.Guard.open(F,boot,pid);String why=g.begin();g.active();G.set(null,g);ck("start of boot "+boot+" pid "+pid+": lookups on ("+why+")",why==null,""+why);return g;}
 public static void main(String[] a)throws Exception{MapRead.places=Boolean.TRUE;
  F=File.createTempFile("epp_map",".state");F.delete();G=MapRead.class.getDeclaredField("guard");G.setAccessible(true);
  MapRead.Guard g=start(77L,100);
  Object e;
  e=call("query",new Class<?>[]{long[].class},(Object)new long[]{0,1});ck("query throws, guard in cleared",e instanceof UnsatisfiedLinkError&&at(12)==0,e+" "+flags());
  e=call("geometry",new Class<?>[]{long[].class},(Object)new long[7]);ck("geometry throws, guard in cleared",e instanceof UnsatisfiedLinkError&&at(12)==0,e+" "+flags());
  e=call("roadRead",new Class<?>[]{long.class,long.class,int.class},1L,2L,0);ck("road throws, guard in cleared",e instanceof UnsatisfiedLinkError&&at(12)==0,e+" "+flags());
  e=call("placeRead",new Class<?>[]{});ck("place throws, guard in cleared",e instanceof UnsatisfiedLinkError&&at(12)==0,e+" "+flags());
  e=call("kindOf",new Class<?>[]{long.class,long.class},1L,2L);ck("kind throws, guard kind cleared",e instanceof UnsatisfiedLinkError&&at(48)==0,e+" "+flags());
  MapRead.Ask q=new MapRead.Ask();q.id=5;q.type=13;
  e=call("big",new Class<?>[]{MapRead.Ask.class,long[][].class},q,new long[][]{{1,2,0,3,4}});ck("enlarged picture throws, guard picture cleared",e instanceof UnsatisfiedLinkError&&at(32)==0,e+" "+flags());
  // lane read: its way through GuideFork's kept roads, so that the first MapLib call is MapLib.lanes
  Field fw=MapRead.class.getDeclaredField("laneWay");fw.setAccessible(true);Field fm=MapRead.class.getDeclaredField("laneM");fm.setAccessible(true);
  Method dec=GuideFork.class.getDeclaredMethod("road",GuideFork.Reader.class,long.class,long.class,int.class,long.class);dec.setAccessible(true);
  final long[] roadRec={1,0,100,0,2,0,0,0,1,0,0, 0L,1L, 9,8};
  GuideFork.Reader rd=new GuideFork.Reader(){public long[] read(long p,long l,int d){return roadRec;}};
  Method now=MapRead.class.getDeclaredMethod("now");now.setAccessible(true);long n=(Long)now.invoke(null);
  dec.invoke(null,rd,1L,2L,0,n);dec.invoke(null,rd,3L,4L,0,n);
  fw.set(null,new long[][]{{3,4,0,500},{1,2,0,400}});fm.setFloat(null,500f);
  e=call("lanes",new Class<?>[]{});ck("lane read throws, guard lane cleared",e instanceof UnsatisfiedLinkError&&at(56)==0,e+" "+flags());
  System.out.println("-- the app started again in the same boot (no flag left: not taken for a death in a lookup)");
  MapRead.Guard s=start(77L,101);
  ck("road kinds and lane reads on (the enlarged pictures until the next boot, as designed: a restart after they were used counts as a death)",!s.kindsOff()&&!s.lanesOff(),"pictures "+s.picturesOff()+" kinds "+s.kindsOff()+" lanes "+s.lanesOff());
  System.out.println("-- the next boot");
  s=start(78L,102);
  ck("enlarged pictures, road kinds, lane reads all on (until 1.6.6 a flag left by the exception: that read off for good)",!s.picturesOff()&&!s.kindsOff()&&!s.lanesOff(),"pictures "+s.picturesOff()+" kinds "+s.kindsOff()+" lanes "+s.lanesOff());
  System.out.println("-- as until 1.6.6: a flag left set (a native crash) still turns that read off at the next start");
  MapRead.Guard h=(MapRead.Guard)G.get(null);h.kind(true);h.lane(true);
  MapRead.Guard k=MapRead.Guard.open(F,78L,103);String why=k.begin();
  ck("kind and lane reads off, lookups on",why==null&&k.kindsOff()&&k.lanesOff()&&!k.picturesOff(),why+" kinds "+k.kindsOff()+" lanes "+k.lanesOff());
  F.delete();System.out.println("-- 1.1.0 (approval 319): the same flags met at the first start of another boot: the car's power went, no crash");
  h=start(78L,102);h.kind(true);h.lane(true);k=MapRead.Guard.open(F,79L,103);why=k.begin();
  ck("kind and lane reads on",why==null&&!k.kindsOff()&&!k.lanesOff(),why+" kinds "+k.kindsOff()+" lanes "+k.lanesOff());
  F.delete();
  System.out.println(bad==0?"M167 ok":"M167 WRONG "+bad);System.exit(bad==0?0:1);
 }}
