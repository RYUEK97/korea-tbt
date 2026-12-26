package epp;
import java.lang.reflect.*;import java.util.*;
/** 1.6.5, approval 17 (A6 record): GuideFork.engine (the engine's CorrectMainAngle and SetSideStreetBit) and the " seg ... eng" words */
public class M165{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static final double U=360000.0/111194.93;// map units a metre (north; at latitude 0 east the same)
 static long[] pt(double e,double n){return new long[]{Math.round(e*U),Math.round(n*U)};}
 /** a road from the node out: first m1 metres at angle a1 (degrees right of north), then m2 metres at a2 */
 static GuideFork.Road out(double a1,double m1,double a2,double m2){GuideFork.Road r=new GuideFork.Road();double e=m1*Math.sin(Math.toRadians(a1)),n=m1*Math.cos(Math.toRadians(a1));
  r.p=new long[][]{pt(0,0),pt(e,n),pt(e+m2*Math.sin(Math.toRadians(a2)),n+m2*Math.cos(Math.toRadians(a2)))};return r;}
 static Class<?> EX;static Constructor<?> EC;
 static Object exit(GuideFork.Road r,double angle)throws Exception{Object e=EC.newInstance();Field f=EX.getDeclaredField("angle");f.setAccessible(true);f.setDouble(e,angle);
  f=EX.getDeclaredField("r");f.setAccessible(true);f.set(e,r);f=EX.getDeclaredField("dir");f.setAccessible(true);f.setInt(e,1);return e;}
 static String eng(int code,int... a){int[] o=GuideFork.engine(a,code,0);return o[0]+"/"+o[1];}
 @SuppressWarnings("unchecked") public static void main(String[] x)throws Exception{
  EX=Class.forName("epp.GuideFork$Exit");EC=EX.getDeclaredConstructor();EC.setAccessible(true);
  System.out.println("-- engine(): the six keep left / right forks of the offline test (12-19), as the engine's own code gave them");
  ck("keep right, way out 1, other 9: 3/3",eng(6,180,1,9).equals("3/3"),eng(6,180,1,9));
  ck("keep right, way out 1, other 7: 3/3",eng(6,180,1,7).equals("3/3"),eng(6,180,1,7));
  ck("keep right, way out 358, other 6: 3/3",eng(6,180,358,6).equals("3/3"),eng(6,180,358,6));
  ck("keep left, way out 354, other 1: 16385/45",eng(42,180,354,1).equals("16385/45"),eng(42,180,354,1));
  ck("keep left, way out 359, other 8: 16385/45",eng(42,180,359,8).equals("16385/45"),eng(42,180,359,8));
  ck("keep left, way out 359, other 4: 16385/45",eng(42,180,359,4).equals("16385/45"),eng(42,180,359,4));
  ck("a right turn (code 12), way out 90, other 0: straight 1 and 90 degrees 16, direction 12",eng(12,180,90,0).equals("17/12"),eng(12,180,90,0));
  System.out.println("-- segments(): first shape segments, way out by the 50 m angles");
  GuideFork.Road in=new GuideFork.Road();in.p=new long[][]{pt(0,-300),pt(0,-40),pt(0,0)};
  ArrayList<Object> ex=new ArrayList<>();ex.add(exit(out(-6,40,-30,100),-12));ex.add(exit(out(1,40,10,100),3));
  Method m=GuideFork.class.getDeclaredMethod("segments",GuideFork.Road.class,int.class,ArrayList.class,boolean.class);m.setAccessible(true);
  String s=(String)m.invoke(null,in,1,ex,true);ck("keep left: way out the left one (-6 at its first segment), other 1: \" seg *-6 1 eng 16385/45\"",s.equals(" seg *-6 1 eng 16385/45"),s);
  s=(String)m.invoke(null,in,1,ex,false);ck("keep right on the same fork: way out the right one: \" seg -6 *1 eng 3/3\"",s.equals(" seg -6 *1 eng 3/3"),s);
  ex.add(exit(out(80,40,80,100),80));s=(String)m.invoke(null,in,1,ex,true);ck("a third road at 80 degrees: in the words, not taken (over 60)",s.startsWith(" seg *-6 1 80 eng "),s);
  ArrayList<Object> far=new ArrayList<>();far.add(exit(out(90,40,90,100),90));far.add(exit(out(-90,40,-90,100),-90));
  s=(String)m.invoke(null,in,1,far,true);ck("no way within 60 degrees: \" seg ?\"",s.equals(" seg ?"),s);
  System.out.println(bad==0?"M165 ok":"M165 WRONG "+bad);System.exit(bad==0?0:1);
 }}
