package epp;
import android.content.*;import java.io.*;
/** Korea TBT 0.0.1, approval 137: without the drive recorder no place goes into the log or to the CarPlay app; the lookups know it all the same. Places made up. */
public class R1{static int bad;static int n;
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok    ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 public static void main(String[] a)throws Exception{PrintStream real=System.out;ByteArrayOutputStream got=new ByteArrayOutputStream();
  ck("no settings file: off",!KorTbt.places(),""+KorTbt.places);
  final StringBuilder reg=new StringBuilder();Context c=new Context(){public Intent registerReceiver(BroadcastReceiver r,IntentFilter f){n++;return null;}public void sendBroadcast(Intent i){}};
  java.lang.reflect.Method w=KorTbt.class.getDeclaredMethod("watchPos",Context.class);w.setAccessible(true);w.invoke(null,c);ck("only the navigation's position is listened to (131), not the record's",n==1,""+n);
  long t=1000000;KorTbt.nav(1.2345678,2.3456789,-1,t);KorTbt.onRoad(1.2345,2.3457,t);ck("no place for a line",KorTbt.at(t).isEmpty(),KorTbt.at(t));
  KorTbt.places=Boolean.TRUE;ck("with the recorder on: the place",KorTbt.at(t).equals(" at 1.234568 2.345679 on 1.234500 2.345700"),KorTbt.at(t));
  System.out.println(bad==0?"R1 ok":"R1 WRONG "+bad);System.exit(bad==0?0:1);}}
