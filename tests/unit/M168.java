package epp;
import java.io.*;
/** 1.6.8, approval 30: the car's camera frames (sendClusterData type 1) logged whole as they go to the cluster, with who sent them (the car,
 *  or this app sending the car's last one again with the phone's bar), and the camera distance (type 4); numbers only, repeats left out. */
public class M168{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got.trim().replace("\n"," | ")+"]");if(!ok)bad++;}
 static PrintStream out=System.out;static ByteArrayOutputStream b;
 static void catchOn(){b=new ByteArrayOutputStream();System.setOut(new PrintStream(b,true));}
 static String caught(){System.setOut(out);String s=b.toString();StringBuilder r=new StringBuilder();for(String l:s.split("\n"))if(l.contains("camera all")||l.contains("camera distance"))r.append(l.trim()).append('\n');return r.toString();}
 static int n(String s,String what){int c=0;for(String l:s.split("\n"))if(l.contains(what))c++;return c;}
 public static void main(String[] a)throws Exception{
  int[] cam={60,0,3,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,1,1};
  catchOn();com.mnsoft.navi.NativeCall.guiding=false;Stock.data(1,cam.clone(),null,null,null);String s=caught();
  ck("a camera frame from the car (60 km/h fixed camera): all 22 numbers, sender car",s.contains("camera all car 60 0 3 0 0 0 0 0 0 0 0 1 0 0 0 0 0 0 0 0 1 1"),s);
  catchOn();Stock.data(1,cam.clone(),null,null,null);s=caught();ck("the same numbers from the car again: left out",n(s,"camera all")==0,s);
  catchOn();com.mnsoft.navi.NativeCall.guiding=true;Stock.phone(true);Stock.onBar(40,0);s=caught();
  ck("the phone guides, its bar 40: this app sends the car's last frame again with bar 40 (index 19), sender again",s.contains("camera all again 60 0 3 0 0 0 0 0 0 0 0 1 0 0 0 0 0 0 0 40 1 1"),s);
  catchOn();Stock.onBar(30,0);s=caught();ck("bar 30: again, logged (other numbers)",s.contains("camera all again 60 0 3 0 0 0 0 0 0 0 0 1 0 0 0 0 0 0 0 30 1 1"),s);
  int[] none=cam.clone();none[0]=0;none[21]=0;
  catchOn();Stock.data(1,none.clone(),null,null,null);s=caught();
  ck("the car's next frame (camera gone) while the phone guides: logged as it goes, with the phone's bar 30, sender car",s.contains("camera all car 0 0 3 0 0 0 0 0 0 0 0 1 0 0 0 0 0 0 0 30 1 0"),s);
  catchOn();Stock.data(4,new int[]{12,1,5},null,null,null);Stock.data(4,new int[]{12,1,5},null,null,null);Stock.data(4,new int[]{11,1,8},null,null,null);s=caught();
  ck("camera distance (type 4): numbers only, repeats left out",n(s,"camera distance")==2&&s.contains("camera distance 12 scale 1 decimal 5")&&s.contains("camera distance 11 scale 1 decimal 8"),s);
  catchOn();Stock.data(4,new int[]{12},null,null,null);Stock.data(1,new int[]{1,2},null,null,null);s=caught();ck("short frames: nothing logged, nothing thrown",s.isEmpty(),s);
  System.out.println(bad==0?"M168 ok":"M168 WRONG "+bad);System.exit(bad==0?0:1);}
}
