package epp;
import java.lang.reflect.*;import java.util.ArrayList;
/** 1.7.9, approval 104: epp/GuideFork.choose alone. A fork of three ways or more whose way farthest to the phone's side has no code: the one way
 *  coded to that side within 17 degrees (1.8.3, approval 128; until 1.8.2 15). The first fork is K7 (동가온역), its raw codes as the car's map gave them. */
public class M179{static int bad;static Class<?> E;
 static void ck(String w,int got,int want){boolean ok=got==want;System.out.println((ok?"  ok    ":"  WRONG ")+w+"  ["+got+"]");if(!ok)bad++;}
 static void set(Object e,String n,Object v)throws Exception{Field f=E.getDeclaredField(n);f.setAccessible(true);f.set(e,v);}
 static double chosen;
 /** ways: angle, raw code (0: none) in turn */
 static int go(int type,int... w)throws Exception{ArrayList<Object> l=new ArrayList<Object>();Constructor<?> c=E.getDeclaredConstructor();c.setAccessible(true);
  for(int i=0;i<w.length;i+=2){Object e=c.newInstance();set(e,"angle",(double)w[i]);if(w[i+1]!=0){GuideFork.Record r=GuideFork.code(0xffL<<56,(long)w[i+1]<<16,0);set(e,"c",r);set(e,"pic",GuideFork.picture(r.code,r.clock));}l.add(e);}
  Method m=GuideFork.class.getDeclaredMethod("choose",ArrayList.class,int.class);m.setAccessible(true);Field f=GuideFork.class.getDeclaredField("chosen");f.setAccessible(true);f.set(null,null);
  int p=(Integer)m.invoke(null,l,GuideFork.side(type,GuideFork.NO_EXIT));Object o=f.get(null);if(o==null)chosen=999;else{Field a=E.getDeclaredField("angle");a.setAccessible(true);chosen=a.getDouble(o);}return p;}
 /** raw code: what 1 into an underpass, 2 onto an overpass, 3 beside an underpass, 4 beside an overpass; clock 1 left, 3 right */
 static int raw(int what,int clock){return clock<<10|what+3<<5;}
 public static void main(String[] z)throws Exception{E=Class.forName("epp.GuideFork$Exit");int OL=0x4a0,BR=0xce0,TURN=0x2420;
  ck("the codes: onto the overpass left, beside it right",raw(2,1)==OL&&raw(4,3)==BR?1:0,1);
  ck("K7, slight left: the overpass on the left",go(49,-9,0,1,OL,11,BR),88);ck("  and it is the coded way that is taken",(int)chosen,1);
  ck("the same, keep left",go(13,-9,0,1,OL,11,BR),88);
  ck("the same, keep right: beside it, as before",go(14,-9,0,1,OL,11,BR),81);
  ck("the same, straight on: as before",go(3,-9,0,1,OL,11,BR),88);
  ck("two ways, both coded: as before",go(49,1,OL,11,BR),88);
  ck("two ways, the left one without a code: the other half, as before",go(49,-9,0,1,OL),82);
  ck("an underpass, left",go(13,-9,0,1,raw(1,1),11,raw(3,3)),91);
  ck("mirrored, keep right: the way beside the overpass",go(14,9,0,-1,BR,-11,OL),81);
  ck("18 degrees off: none",go(49,-17,0,1,OL,11,BR),0);
  ck("17 degrees off: taken (1.8.3)",go(49,-16,0,1,OL,11,BR),88);
  ck("16 degrees off, as at 누리: taken (1.8.3; none until 1.8.2)",go(49,-15,0,1,OL,11,BR),88);
  ck("15 degrees off: taken",go(49,-14,0,1,OL,11,BR),88);
  ck("the farthest way has a code of its own (a plain turn): none, as before",go(49,-9,TURN,1,OL,11,BR),0);
  ck("two ways coded to the left: none",go(49,-9,0,1,OL,4,raw(1,1),11,BR),0);
  ck("the only coded way is the other side's: none",go(49,-9,0,1,0,11,BR),0);
  ck("three plain ways: none",go(49,-9,0,1,0,11,0),0);
  System.out.println(bad==0?"M179 ok":"M179 WRONG "+bad);System.exit(bad==0?0:1);}}
