package epp;
import android.content.*;
import com.hkmc.cluster.NavigationCluster;
/** 1.7.1 (approval 59, path 2; from a test version, VR2): Naver Map ends its guidance (route state 0) and begins another (state 1) to reroute.
 *  K7: state 0 for 6 s with 14 km to go, back with the old 90 m: 1.7.0 left the stock's frames, then the compass 8 for 2 s. */
public class V171R{static int bad;static long t=9000000;static int hold=-1;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if(KorTbt.HOLD.equals(i.action))hold=i.x.get("ms");}};
 static StringBuilder cl=new StringBuilder();
 static NavigationCluster c=new NavigationCluster(){public void updateTBTInfo(int a,int b,float x,float d,int e,int f,int g,int h,int i){cl.append(" tbt "+a+" combi "+f);}
  public void responseNaviAliveStatus(boolean b){cl.append(" alive "+b);}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int[] up(int idx,int type,int rem,int trip,int state,long dt){t+=dt;KorTbt.seen(rem,rem>0?rem+" m":"");KorTbt.between(0);KorTbt.trip(trip);
  return KorTbt.turn(70,idx,type,0,0,0,rem,state,"","라온청",null,t);}
 /** the guidance ends: what the app does on clearRoute (end, then arrived with the cluster); returns what went to the cluster */
 static String stop(long dt){t+=dt;cl.setLength(0);hold=-1;android.os.Handler.later.clear();KorTbt.end(ctx);KorTbt.arrived(ctx,c,t);KorTbt.none();
  return (cl.toString().trim()+(hold>=0?" hold "+hold:"")).trim();}
 static void timeout(){cl.setLength(0);for(Runnable r:new java.util.ArrayList<Runnable>(android.os.Handler.later))r.run();android.os.Handler.later.clear();}
 static void drive(int trip){KorTbt.end(ctx);KorTbt.arrived(ctx,null);KorTbt.heading(10);t+=60000;for(int m=300;m>90;m-=9)up(12,1,m,trip,1,1000);up(12,1,90,trip,1,1000);}
 static String seq(int[]... r){StringBuilder b=new StringBuilder();for(int[] x:r)b.append(x[0]).append(KorTbt.busy==9&&x[0]==9?"":"").append(' ');return b.toString().trim();}
 public static void main(String[] a)throws Exception{
  String v=a.length>0?a[0]:"pat";
  System.out.println("-- "+v+" reroute (state 1 -> 0 -> 1)");
  // R1 the K7 scene
  drive(14000);String s=stop(0);System.out.println("  R1 K7, 14 km to go, ends: "+s);
  int[] r1=up(12,1,90,13000,1,6000),r2=up(0,1,90,13000,1,110),r3=up(3,1,90,13000,1,50),r4=up(3,1,90,13000,1,1800),r5=up(3,1,33,13000,1,10);
  String back=seq(r1,r2,r3,r4)+" then "+r5[0];System.out.println("  R1 back 6 s later with the old 90 m, then 33 m: "+back);
  if(v.equals("pat")){ck("R1 the end shows nothing of ours (: no 9 while cut off)",s.isEmpty(),s);
   ck("R1 back without a distance: 9, not the compass",back.equals("9 9 9 9 then "+r5[0])&&r5[0]!=9&&r5[0]!=8,back);}
  else ck("R1 1.7.0: nothing at the end, compass on the way back",s.isEmpty()&&back.startsWith("8"),s+" / "+back);
  // R1b as K7 in the log: the phone's state 0 once more just before the new route (the app ends the guidance again)
  drive(14000);stop(0);String s2=stop(5990);int[] b1=up(12,1,90,13000,1,10),b2=up(3,1,90,13000,1,1800);System.out.println("  R1b state 0 twice: ["+s2+"] back: "+b1[0]+" "+b2[0]);
  if(v.equals("pat"))ck("R1b second end changes nothing, back 9",s2.isEmpty()&&b1[0]==9&&b2[0]==9,s2+" / "+b1[0]+" "+b2[0]);else ck("R1b 1.7.0 compass",b1[0]==8,""+b1[0]);
  // R2 arrival: Naver ends 36 m before the destination, no new route
  drive(400);for(int m=81;m>=40;m-=9)up(12,1,m,m+200>400?400:m,1,1000);s=stop(0);System.out.println("  R2 arrival, 36 m to go: ["+s+"]");
  ck("R2 arrival: no 9",!s.contains("tbt 9"),s);
  // R3 new trip after the arrival (K7): back after 27 s with 18 km, no distance yet
  int[] n1=up(0,1,0,18000,1,27000);System.out.println("  R3 new trip 27 s after the arrival: "+n1[0]);
  ck("R3 new trip: as 1.7.0 (compass)",n1[0]==8,""+n1[0]);
  // R4 the driver ends the guidance 5 km before the destination: nothing (no 9)
  drive(5000);s=stop(0);timeout();String down=cl.toString().trim();System.out.println("  R4 ended by hand, 5 km to go: ["+s+"] then after 30 s: ["+down+"]");
  ck("R4 nothing",s.isEmpty()&&down.isEmpty(),s+" / "+down);
  // R5 way to the destination not known (old records): as 1.7.0
  drive(-1);s=stop(0);System.out.println("  R5 no way to the destination: ["+s+"]");ck("R5 no 9",s.isEmpty(),s);
  // R6 back after the 30 s (K7, 42 s): the compass as 1.7.0
  drive(30000);s=stop(0);timeout();int[] l1=up(0,1,0,30000,1,42000);System.out.println("  R6 back 42 s later: "+l1[0]);
  ck("R6 after 30 s: as 1.7.0",l1[0]==8,""+l1[0]);
  // R7 back with the phone's state 3 / 5 (calculating, rerouting): 9 in both
  drive(14000);stop(0);int[] q=up(0,1,0,13000,5,3000);ck("R7 state 5: 9",q[0]==9,""+q[0]);
  // R8 back and its own distance at once (K7 kind): the new turn's picture at once
  drive(6500);stop(0);int[] w=up(2,2,250,4000,1,3700);System.out.println("  R8 back with its own 250 m: "+w[0]);ck("R8 own distance at once: its picture",w[0]!=9&&w[0]!=8,""+w[0]);
  System.out.println(bad==0?"V171R ok":"V171R WRONG "+bad);System.exit(bad==0?0:1);}}
