package epp;
import android.content.*;import java.io.*;import java.lang.reflect.*;import java.nio.*;import java.nio.channels.FileChannel;
/** Korea TBT 0.0.1, approval 137, in MapRead: without the drive recorder no place goes into the log; the navigation's position still reaches the lookups. Places made up. */
public class MR1{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static PrintStream real=System.out;static ByteArrayOutputStream got;
 static void catchLog(){got=new ByteArrayOutputStream();System.setOut(new PrintStream(got,true));}
 static String logged(){System.setOut(real);try{return got.toString("UTF-8");}catch(Exception e){return "";}}
 static void pos(double la,double lo,int h){Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",la).putExtra(X+"LON",lo);g.putExtra(X+"HEADING",h);MapRead.position(g);}
 public static void main(String[] a)throws Exception{
  {Field ph=Stock.class.getDeclaredField("phone");ph.setAccessible(true);ph.setBoolean(null,true);}
  catchLog();pos(1.2345678,2.3456789,90);Thread.sleep(1050);pos(1.2347,2.3457,95);String s=logged();
  ck("no settings file: off, a guidance runs, no line",!MapRead.places()&&s.trim().isEmpty(),s.trim());
  Method atm=MapRead.class.getDeclaredMethod("at");atm.setAccessible(true);ck("no place for a lookup line",((String)atm.invoke(null)).isEmpty(),(String)atm.invoke(null));
  Field la=MapRead.class.getDeclaredField("lat");la.setAccessible(true);ck("the lookups have the place",la.getDouble(null)==1.2347,""+la.getDouble(null));
  System.out.println(bad==0?"MR1 ok":"MR1 WRONG "+bad);System.exit(bad==0?0:1);}}
