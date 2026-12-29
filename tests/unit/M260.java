package epp;
import java.io.File;
/** 0.4.1, approval 260: the guard of the enlarged pictures (MapRead.Guard). The app ending after one, not in it, keeps them off until the car is started
 *  again, however often; ending in one still does for good. */
public class M260{static int bad,pid=100;static File f;
 static void ck(String w,Object got,Object want){boolean ok=String.valueOf(got).equals(String.valueOf(want));System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+got+"]");if(!ok)bad++;}
 static String start(long boot,boolean used,boolean in)throws Exception{MapRead.Guard g=MapRead.Guard.open(f,boot,++pid);String w=g.begin();if(w!=null)return "map off";String s=g.picturesOff()?"off":"on";g.active();if(!g.picturesOff()&&used){g.picture(true);if(!in)g.picture(false);}return s;}
 static void fresh()throws Exception{f=File.createTempFile("guard",".state");f.deleteOnExit();}
 public static void main(String[] a)throws Exception{
  fresh();String s="";for(int b=1;b<6;b++)s+=start(b,true,false)+" "+start(b,true,false)+", ";
  ck("one unrelated end after a picture in each start: off in that start only",s,"on off, on off, on off, on off, on off, ");
  fresh();start(1,true,true);ck("an end inside a picture: off",start(1,false,false),"off");ck("  for good",start(2,true,false)+start(3,true,false),"offoff");
  fresh();start(1,true,false);try(java.io.RandomAccessFile r=new java.io.RandomAccessFile(f,"rw")){r.seek(40);r.writeInt(1);r.seek(44);r.writeInt(2);}ck("off for good by the count of the versions before: on again",start(2,true,false),"on");
  fresh();start(1,true,false);try(java.io.RandomAccessFile r=new java.io.RandomAccessFile(f,"rw")){r.seek(40);r.writeInt(1);r.seek(44);r.writeInt(1);}ck("off for good for an end in one, by a version before: stays off",start(2,true,false),"off");
  System.out.println(bad==0?"M260 ok":"M260: "+bad+" WRONG");System.exit(bad==0?0:1);}}
