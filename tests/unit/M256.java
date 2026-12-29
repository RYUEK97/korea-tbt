package epp;
import java.io.File;
/** 0.4.1, approval 256: the guard of the map's lookups (MapRead.Guard). The app ending twice in one start of the car, not in a lookup, keeps them off until
 *  the car is started again, no longer for good; ending in a lookup still does. */
public class M256{static int bad,pid=100;static File f;
 static void ck(String w,Object got,Object want){boolean ok=String.valueOf(got).equals(String.valueOf(want));System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+got+"]");if(!ok)bad++;}
 /** the app starts anew in this start of the car: on, or why not; in: it ends inside a lookup later */
 static String start(long boot,boolean in)throws Exception{MapRead.Guard g=MapRead.Guard.open(f,boot,++pid);String w=g.begin();if(w!=null)return w.contains("twice")?"off, twice":"off, in one";g.active();if(in)g.in(true);return "on";}
 static String many(long boot,int n)throws Exception{String s="";for(int i=0;i<n;i++)s+=start(boot,false)+"; ";return s;}
 static void fresh()throws Exception{f=File.createTempFile("guard",".state");f.deleteOnExit();}
 public static void main(String[] a)throws Exception{
  fresh();ck("two ends in one start: off, and stays so in it",many(1,5),"on; on; off, twice; off, twice; off, twice; ");
  ck("the next start: on, with two ends to go again",many(2,4),"on; on; off, twice; off, twice; ");ck("and the next",many(3,1),"on; ");
  fresh();String s="";for(int b=1;b<6;b++)s+=many(b,2);ck("one end in each start: never off",s.replace("on; ",""),"");
  fresh();start(1,true);ck("an end in a lookup: off",start(1,false),"off, in one");ck("  and in the next starts",many(2,2)+many(3,1),"off, in one; off, in one; off, in one; ");
  fresh();start(1,true);ck("an end in a lookup, seen only after the car's next start (not known whether the car was turned off): as before",start(2,false),"on");
  System.out.println(bad==0?"M256 ok":"M256: "+bad+" WRONG");System.exit(bad==0?0:1);}}
