package epp;
import java.lang.reflect.*;import java.util.*;
/** 1.6.0001, item 2 of the approval list: GuideFork.marks, Naver's keep left without an angle and one marked way almost straight on */
public class M16{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static Class<?> EX;static Constructor<?> EC;
 /** a way out: angle, u (underpass mark), o (overpass mark) */
 static Object way(double angle,boolean u,boolean o)throws Exception{Object e=EC.newInstance();GuideFork.Road r=new GuideFork.Road();r.under=u?1:0;r.over=o?1:0;
  Field f=EX.getDeclaredField("angle");f.setAccessible(true);f.setDouble(e,angle);f=EX.getDeclaredField("r");f.setAccessible(true);f.set(e,r);return e;}
 @SuppressWarnings("unchecked") static int marks(int type,int exit,Object... ways)throws Exception{ArrayList<Object> l=new ArrayList<>(Arrays.asList(ways));
  int side=GuideFork.side(type,exit);boolean exact=exit!=GuideFork.NO_EXIT;double want=exact?exit:side*(type==52||type==53?45:30);
  Method m=GuideFork.class.getDeclaredMethod("marks",ArrayList.class,GuideFork.Road.class,int.class,double.class,boolean.class,boolean.class);m.setAccessible(true);
  return (Integer)m.invoke(null,l,new GuideFork.Road(),side,want,exact,type==13);}
 public static void main(String[] a)throws Exception{
  EX=Class.forName("epp.GuideFork$Exit");EC=EX.getDeclaredConstructor();EC.setAccessible(true);int NO=GuideFork.NO_EXIT;
  int p=marks(13,NO,way(-15,false,false),way(1,true,false),way(17,false,false));
  ck("K7: keep left, ways -15, +1 underpass, +17: into the underpass on the left 91 (1.5.9.11: 85, beside it)",p==91,""+p);
  p=marks(13,NO,way(-15,false,false),way(-3,false,true),way(17,false,false));ck("the same with an overpass mark: 88",p==88,""+p);
  p=marks(13,NO,way(-20,false,false),way(0,true,false));ck("two ways, the underpass straight on: 91",p==91,""+p);
  p=marks(13,NO,way(-15,false,false),way(13,true,false),way(30,false,false));ck("the marked way at +13 (not within 12 degrees): as before, 85",p==85,""+p);
  p=marks(13,NO,way(-15,false,false),way(2,true,false),way(-8,true,false));ck("two marked ways within 12 degrees: not this rule, none (as 1.5.9.11)",p==0,""+p);
  p=marks(13,-20,way(-15,false,false),way(1,true,false),way(17,false,false));ck("keep left with the phone's exit angle (-20): as before (85)",p==85,""+p);
  p=marks(14,NO,way(-17,false,false),way(-1,true,false),way(15,false,false));ck("keep right (14), the mirror: as before, beside it on the right (84)",p==84,""+p);
  p=marks(13,NO,way(-30,true,false),way(10,false,false));ck("keep left, the marked way at -30 (to the left, no straight one marked): as before, 91",p==91,""+p);
  p=marks(13,NO,way(-30,false,false),way(5,false,false),way(30,false,false));ck("no marks at all: 0",p==0,""+p);
  System.out.println(bad==0?"M16 ok":"M16 WRONG "+bad);System.exit(bad==0?0:1);}
}
