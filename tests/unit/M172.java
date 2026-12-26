package epp;
import java.io.*;import java.lang.reflect.*;
/** 1.7.2, approval 65 in Stock (for the record only): the car's own lane frame (sendClusterData type 0x17EF) as one line
 *  "car lanes <hex> phone 0/1", only when it changes. The frames are made up in the shape of the recorded ones (F1, lanes, ...). */
public class M172{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got.trim()+"]");if(!ok)bad++;}
 static PrintStream real=System.out;static ByteArrayOutputStream got;
 static String lanes(byte[] b){got=new ByteArrayOutputStream();System.setOut(new PrintStream(got,true));Stock.data(0x17EF,null,null,null,b);System.setOut(real);try{return got.toString("UTF-8");}catch(Exception e){return "";}}
 static byte[] frame(int... v){byte[] b=new byte[81];for(int i=0;i<v.length;i++)b[i]=(byte)v[i];return b;}
 public static void main(String[] a)throws Exception{
  Field ph=Stock.class.getDeclaredField("phone");ph.setAccessible(true);
  String s=lanes(frame(0xF1,3,0,0x01,0x00,0x02,0x2A,0,0));
  ck("a lane frame: one line, hex without the zeros at the end, the phone flag",s.contains("EPP-STOCK car lanes f1030001000" + "22a phone 0"),s);
  s=lanes(frame(0xF1,3,0,0x01,0x00,0x02,0x2A,0,0));ck("the same frame again: no line",s.length()==0,s);
  s=lanes(frame(0xF1,3,0,0x81,0x00,0x02,0x2A,0,0));ck("a lane's status changed: a line",s.contains("car lanes f1030081000" + "22a phone 0"),s);
  ph.setBoolean(null,true);s=lanes(frame(0xF1,3,0,0x81,0x00,0x02,0x2A,0,0));ck("the phone guides now, the same frame: no line (only a changed frame is written)",s.length()==0,s);
  s=lanes(frame(0xF1));ck("the empty frame (the lane stretch ended): f1",s.contains("car lanes f1 phone 1"),s);
  s=lanes(frame(0xF2,3,1));ck("not a lane frame (first byte not F1): nothing",s.length()==0,s);
  s=lanes(null)+lanes(new byte[0]);ck("no bytes: nothing, no exception",s.length()==0,s);
  byte[] longer=new byte[120];longer[0]=(byte)0xF1;longer[1]=4;longer[100]=7;s=lanes(longer);ck("longer than a frame: 81 bytes at most are read",s.contains("car lanes f104 phone 1"),s);
  ph.setBoolean(null,false);
  System.out.println(bad==0?"M172 ok":"M172 WRONG "+bad);System.exit(bad==0?0:1);}}
