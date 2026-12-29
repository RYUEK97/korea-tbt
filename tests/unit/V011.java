package epp;
import android.content.*;import java.io.*;import java.util.*;
/** Korea TBT 0.1.1, approvals 188, 191, 192: an exception on CarPlay's side leaves a line that says what and where, once in a guidance, and the plain
 *  picture stands as before; closing another phone's link leaves a line without its address. */
public class V011{static int bad;static PrintStream out=System.out;static ByteArrayOutputStream log=new ByteArrayOutputStream();
 static void ck(String w,boolean ok,String g){out.println((ok?"  ok    ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static String lines(String tag){System.out.flush();StringBuilder b=new StringBuilder();try{for(String l:log.toString("UTF-8").split("\n"))if(l.startsWith(tag))b.append(l.substring(tag.length()+1)).append(" | ");}catch(Exception e){}log.reset();return b.toString();}
 static void set(String f,Object v)throws Exception{java.lang.reflect.Field x=KorTbt.class.getDeclaredField(f);x.setAccessible(true);x.set(null,v);}
 static boolean boom;static Context ctx=new Context(){public void sendBroadcast(Intent i){}};static long t=9000000;
 static com.hkmc.cluster.NavigationCluster cl=new com.hkmc.cluster.NavigationCluster(){public void updateCluDataNew_14(int a,int b,int c,int d,int e){if(boom)throw new IllegalStateException("gone");}};
 static int[] up(int rem){t+=1000;KorTbt.seen(rem,rem+" m");KorTbt.between(0);KorTbt.trip(-1);return KorTbt.turn(67,3,23,0,0,0,rem,1,"","가길",null);}
 /** as the glue calls, over an exception on purpose */
 static int row()throws Exception{set("more",null);int r=KorTbt.ahead(1,70,1,0,0,0,300,"","나길");set("more",new int[6]);return r;}
 static void step(int rem){t+=1000;KorTbt.seen(rem,rem+" m");KorTbt.between(0);KorTbt.trip(-1);KorTbt.turn(67,3,23,0,0,0,rem,1,"","가길",null,t);KorTbt.send(ctx);KorTbt.junction(cl,true,6);}
 static int[] turn1(){return KorTbt.turn(70,4,1,0,0,0,900,1,"","가길",null);}
 public static void main(String[] a)throws Exception{T.log=true;System.setOut(new PrintStream(log,true,"UTF-8"));KorTbt.end(ctx);KorTbt.heading(10);
  up(500);lines("EPP-TBT");
  int r=0;String s="",two="";for(int i=0;i<2;i++){r=row();two=s;s=lines("EPP-TBT");}String again=s;s=two;
  ck("188 a row of the turns after it: its icon, and a line",r==70&&s.matches("error in row 1 after turn 3 type 1: NullPointerException at KorTbt\\.java:\\d+.* \\| "),s);
  ck("188 the same again: no second line",again.isEmpty(),again);
  KorLanes.begin();KorLanes.one(0,new int[]{0},null);KorLanes.one(2,new int[]{45},new int[]{45});KorLanes.end(6);boom=true;lines("EPP-TBT");for(int m=600;m>450;m-=15)step(m);s=lines("EPP-TBT");boom=false;
  ck("188 the picture by the lanes: a line",s.matches("(?s).*error in the picture by the lanes, turn 3 type 23: IllegalStateException at V011\\.java:\\d+ < KorTbt\\.java:\\d+.* \\| "),s);
  ck("191 no message of the exception in it",!s.contains("gone"),"");
  int[] p=null;for(int i=0;i<3;i++){turn1();set("nextOf",4);set("nextType",1);set("nextRoad",null);p=turn1();}s=lines("EPP-TBT");
  ck("188 the turn itself: the plain picture, and a line",p[1]==0&&p[2]==0&&p[3]==0&&s.contains("error in turn 4 type 1 state 1: NullPointerException at KorWay.java:"),s);
  int n=s.split("error in turn",-1).length-1;KorTbt.end(ctx);lines("EPP-TBT");up(500);row();s=lines("EPP-TBT");
  ck("188 a new guidance: told again",s.contains("error in row 1"),s);ck("188 once for each text",n==1,""+n);
  // 192
  File d=File.createTempFile("v011","");d.delete();d.mkdirs();String MINE="AA:00:00:00:00:01",OTH="BB:00:00:00:00:02";
  KorOneStore.own=d+"/own";KorOneStore.set=d+"/set";KorOneStore.boot=d+"/b";KorOneStore.all=d+"/a";Context.dir=new File(d,"app");Context.service=new android.phoneprojection.PPManager();
  FileOutputStream o=new FileOutputStream(d+"/own");o.write((MINE+"\nmy phone\n").getBytes());o.close();o=new FileOutputStream(d+"/set");o.write("tbt_one=1\n".getBytes());o.close(); // 1.0.1 (approval 278): off without a line
  com.broadcom.bt.hfdevice.hfbtcm.HfDeviceBTCMManager bt=com.broadcom.bt.hfdevice.hfbtcm.HfDeviceBTCMManager.one;bt.spp.add(OTH);bt.hfp=new android.bluetooth.BluetoothDevice(MINE,"x");
  android.os.Handler.later.clear();lines("EPP-ONE");KorOne.connected(null,5,OTH);for(int i=0;i<4;i++){List<Runnable> l=new ArrayList<Runnable>(android.os.Handler.later);android.os.Handler.later.clear();for(Runnable q:l)q.run();}s=lines("EPP-ONE");
  ck("192 another phone's link closed and the own one asked for: two lines",s.equals("another phone's wireless CarPlay closed, 1 of 3 | own phone's asked for | "),s);
  ck("192 no address, no name",!s.contains("00:")&&!s.contains("my phone"),"");
  KorOne.connected(null,5,MINE);s=lines("EPP-ONE");ck("192 the own phone: nothing",s.isEmpty(),s);
  out.println(bad==0?"V011 ok":"V011 PROBLEMS "+bad);System.exit(bad==0?0:1);}}
