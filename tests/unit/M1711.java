package epp;
import android.content.*;import java.io.*;import java.lang.reflect.*;
/** 1.7.1.1, approval 64 in MapRead and Stock: the track lines only while a guidance runs, the phone's (Stock.phone, or its flag still
 *  standing) or the car's own (its turn picture neither 0 nor the compass 8). The places are made up. */
public class M1711{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static PrintStream real=System.out;static ByteArrayOutputStream got;
 static void catchLog(){got=new ByteArrayOutputStream();System.setOut(new PrintStream(got,true));}
 static String logged(){System.setOut(real);try{return got.toString("UTF-8");}catch(Exception e){return "";}}
 static double la=1.2;
 /** one position a second later: whether a track line came */
 static boolean pos()throws Exception{Thread.sleep(1000);la+=0.0001;Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",la).putExtra(X+"LON",2.3);g.putExtra(X+"HEADING",90);
  catchLog();MapRead.position(g);return logged().contains("EPP-MAP track ");}
 static Field ph,hu,cs;
 static void car(int shown){Stock.data(0,new int[]{shown,0,15,0,0,0,15,0},null,null,null);}
 public static void main(String[] a)throws Exception{MapRead.places=Boolean.TRUE;
  ph=Stock.class.getDeclaredField("phone");ph.setAccessible(true);hu=Stock.class.getDeclaredField("holdUntil");hu.setAccessible(true);
  System.out.println("-- 64: track lines only while a guidance runs");
  ck("no guidance (nothing from the car yet): no track line",!pos(),"");
  car(8);ck("the car's compass 8 (its navigation without a route): no track line",!pos(),"");
  ph.setBoolean(null,true);ck("the phone guides: track line",pos(),"");
  ph.setBoolean(null,false);ck("the phone's guidance ended (the compass on the car): none",!pos(),"");
  hu.setLong(null,System.nanoTime()/1000000L+5000);ck("the phone's arrival flag still stands: track line",pos(),"");
  hu.setLong(null,Long.MIN_VALUE/2);
  car(13);ck("the car's own guidance (its turn picture 13): track line",pos(),"");
  car(9);ck("the car's own search picture 9: track line",pos(),"");
  car(8);ck("the car's guidance ended (compass 8 again): none",!pos(),"");
  Method atm=MapRead.class.getDeclaredMethod("at");atm.setAccessible(true);String at=(String)atm.invoke(null);
  ck("the lookups' place stays known without guidance (' at' the navigation's)",at.startsWith(" at 1.2"),at);
  System.out.println(bad==0?"M1711 ok":"M1711 WRONG "+bad);System.exit(bad==0?0:1);}}
