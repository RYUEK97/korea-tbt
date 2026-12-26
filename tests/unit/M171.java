package epp;
import android.content.*;import java.io.*;import java.lang.reflect.*;import java.nio.*;import java.nio.channels.FileChannel;
/** 1.7.1, approvals 60 and 62 in MapRead: the track line (the navigation's position about every second, six decimals, the speed worked out
 *  and the engine's beside it), the place on the lookup lines, and the guard of the engine read for them: a Java throw clears its flag;
 *  the app dying inside it turns these reads off and nothing else. Here the native library is not loaded (MapLib.where throws). The places
 *  are made up. */
public class M171{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static Field G;static File F;
 static int at(int b)throws Exception{RandomAccessFile a=new RandomAccessFile(F,"r");try{return a.getChannel().map(FileChannel.MapMode.READ_ONLY,0,72).order(ByteOrder.BIG_ENDIAN).getInt(b);}finally{a.close();}}
 static PrintStream real=System.out;static ByteArrayOutputStream got;
 static void catchLog(){got=new ByteArrayOutputStream();System.setOut(new PrintStream(got,true));}
 static String logged(){System.setOut(real);try{return got.toString("UTF-8");}catch(Exception e){return "";}}
 static void pos(double la,double lo,int h){Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",la).putExtra(X+"LON",lo);g.putExtra(X+"HEADING",h);MapRead.position(g);}
 public static void main(String[] a)throws Exception{MapRead.places=Boolean.TRUE;
  F=File.createTempFile("epp_map",".state");F.delete();G=MapRead.class.getDeclaredField("guard");G.setAccessible(true);
  {Field ph=Stock.class.getDeclaredField("phone");ph.setAccessible(true);ph.setBoolean(null,true);} // 1.7.1.1 (approval 64): track lines only while a guidance runs
  System.out.println("-- 62: the track line");
  catchLog();pos(1.2345678,2.3456789,90);pos(1.2346400,2.3457400,90);Thread.sleep(1000);pos(1.2347,2.3457,95);String s=logged();
  String[] l=s.trim().split("\n");int tr=0;for(String x:l)if(x.contains("EPP-MAP track "))tr++;
  ck("two positions within a second: one line; a second later the next",tr==2,s.trim().replace("\n"," | "));
  ck("six decimals, heading, the speed worked out (none yet: -1), no engine speed while the lookups do not run",
     l[0].trim().equals("EPP-MAP track 1.234568 2.345679 h 90 kmh -1"),l[0].trim());
  Method atm=MapRead.class.getDeclaredMethod("at");atm.setAccessible(true);
  ck("the place for a lookup line: ' at' the navigation's",((String)atm.invoke(null)).equals(" at 1.234700 2.345700"),(String)atm.invoke(null));
  Field on=MapRead.class.getDeclaredField("onAt");on.setAccessible(true);Field ola=MapRead.class.getDeclaredField("onLat");ola.setAccessible(true);Field olo=MapRead.class.getDeclaredField("onLon");olo.setAccessible(true);
  Field rs=MapRead.class.getDeclaredField("rawSpeed");rs.setAccessible(true);Method now=MapRead.class.getDeclaredMethod("now");now.setAccessible(true);
  ola.setDouble(null,1.23465);olo.setDouble(null,2.34565);rs.setInt(null,418);on.setLong(null,(Long)now.invoke(null));
  ck("and ' on' the engine's place on its road",((String)atm.invoke(null)).equals(" at 1.234700 2.345700 on 1.234650 2.345650"),(String)atm.invoke(null));
  Thread.sleep(1000);catchLog();pos(1.2348,2.3458,95);s=logged().trim();
  ck("with the engine's speed (0.1 km/h) beside ours: 'engine 41.8'",s.endsWith(" engine 41.8"),s);
  System.out.println("-- 60/62: the guard of the engine read for them");
  MapRead.Guard g=MapRead.Guard.open(F,77L,100);String why=g.begin();g.active();G.set(null,g);
  Method sm=MapRead.class.getDeclaredMethod("sample");sm.setAccessible(true);Object e=null;try{sm.invoke(null);}catch(InvocationTargetException x){e=x.getCause();}
  ck("where() throws (no library here): its flag cleared",e instanceof UnsatisfiedLinkError&&at(64)==0,e+" in "+at(64));
  // the app dies inside it: the flag stays set
  g.where(true);
  MapRead.Guard g2=MapRead.Guard.open(F,77L,101);why=g2.begin();
  ck("next start: the lookups stay on",why==null,""+why);
  ck("next start: these reads off, the others on",g2.whereOff()&&!g2.lanesOff()&&!g2.kindsOff()&&!g2.picturesOff(),"where "+g2.whereOff());
  g2.active();MapRead.Guard g3=MapRead.Guard.open(F,77L,102);why=g3.begin();
  ck("a later start: the lookups still on, these reads still off",why==null&&g3.whereOff(),why+" "+g3.whereOff());
  F.delete();
  System.out.println(bad==0?"M171 ok":"M171 WRONG "+bad);System.exit(bad==0?0:1);}}
