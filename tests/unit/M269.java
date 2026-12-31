package epp;
import java.io.*;import java.nio.*;import java.util.*;
/** 0.4.2, approval 269: EngineDiff on made-up libraries: a function elsewhere in the file, with its calls going elsewhere and its constants other ones, is
 *  the same; another instruction, another size and none are told apart by name. With -Dengine=<the K7's library> (not in this repository) that one too. */
public class M269{static int bad;
 static void ck(String w,Object got,Object want){boolean ok=String.valueOf(got).equals(String.valueOf(want));System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+got+"]");if(!ok)bad++;}
 static int hash(String n){int h=0;for(int i=0;i<n.length();i++){h=(h<<4)+n.charAt(i);int g=h&0xf0000000;h=(h^g>>>24)&~g;}return h;}
 /** push; ldr r0,[pc,#4]; bl <call>; mov r1,#<x>; pop; <word>, at an address that is a multiple of 4 */
 static byte[] code(int x,int call,int word,boolean longer){ByteBuffer b=ByteBuffer.allocate(longer?20:16).order(ByteOrder.LITTLE_ENDIAN);
  b.putShort((short)0xb510).putShort((short)0x4802).putShort((short)(0xf000|call>>12&0x3ff)).putShort((short)(0xf800|call>>1&0x7ff)).putShort((short)(0x2100|x)).putShort((short)0xbd10).putInt(word);return b.array();}
 /** base: where it lies; the file offsets are others than the addresses */
 static File lib(int base,Object... f)throws IOException{int n=f.length/2;ByteBuffer b=ByteBuffer.allocate(8192).order(ByteOrder.LITTLE_ENDIAN);
  int va=0x10000,dyn=0x100,hash=0x200,sym=0x600,str=0xa00,at=0x1000+base;
  b.putInt(0,0x464c457f).put(4,(byte)1).put(5,(byte)1).putShort(18,(short)40).putInt(28,52).putShort(44,(short)2);
  int[] p={1,0,va,va,8192,8192,5,4096,2,dyn,va+dyn,va+dyn,48,48,6,4};for(int i=0;i<16;i++)b.putInt(52+4*i,p[i]);
  int[] d={4,va+hash,5,va+str,6,va+sym,10,0x600,0,0};for(int i=0;i<10;i++)b.putInt(dyn+4*i,d[i]);
  int buckets=3;b.putInt(hash,buckets).putInt(hash+4,n+1);int s=str+1;
  for(int i=0;i<n;i++){String nm=(String)f[2*i];byte[] c=(byte[])f[2*i+1];b.position(s);b.put(nm.getBytes("US-ASCII"));int y=sym+16*(i+1);
   b.putInt(y,s-str).putInt(y+4,va+at|1).putInt(y+8,c.length).put(y+12,(byte)0x12).putShort(y+14,(short)1);b.position(at);b.put(c);s+=nm.length()+1;at+=c.length+4;
   int q=hash+8+4*(hash(nm)%buckets);while(b.getInt(q)!=0)q=hash+8+4*buckets+4*b.getInt(q);b.putInt(q,i+1);}
  File o=File.createTempFile("lib",".so");o.deleteOnExit();try(FileOutputStream w=new FileOutputStream(o)){w.write(b.array());}return o;}
 static String[] table(File l,String... names)throws IOException{EngineDiff.Engine e=new EngineDiff.Engine(l.getPath());try{String[] t=new String[names.length];for(int i=0;i<t.length;i++)t[i]=String.join(" ",e.of(names[i]));return t;}finally{e.close();}}
 static String logged(android.content.Context c,File l,String sum)throws Exception{PrintStream was=System.out;ByteArrayOutputStream o=new ByteArrayOutputStream();System.setOut(new PrintStream(o,true));try{EngineDiff.start(c,l.getPath(),sum);
   for(int i=0;i<500;i++){boolean on=false;for(Thread t:Thread.getAllStackTraces().keySet())on|=t.getName().equals("epp-engine");if(!on)break;Thread.sleep(10);}}finally{System.setOut(was);}return o.toString();}
 static class EngineDiffLines{static List<String> of(File f,String[] k){try{return EngineDiff.places(f.getPath(),k);}catch(IOException e){throw new RuntimeException(e);}}}
 public static void main(String[] a)throws Exception{
  String[] n={"_ZN1A1aEv","_ZN1A1bEv","_ZN1A2ccEv","_ZN1B1dEi","_ZN1B2eeEv"};
  File k7=lib(0,n[0],code(1,0x100,5,false),n[1],code(2,0x200,6,false),n[2],code(3,0x300,7,false),n[3],code(4,0x400,8,false),n[4],code(5,0x500,9,false));
  String[] t=table(k7,n);ck("itself: all the same",EngineDiff.compare(k7.getPath(),t),"[of 5 functions same 5 (constants differ 0) other size 0 other code 0 not there 0]");
  File o=lib(64,"_ZN9other1xEv",code(9,2,2,true),n[4],code(5,0x7f0,9,false),n[3],code(4,0x10,80,false),n[2],code(3,0x300,7,true),n[1],code(7,0x200,6,false));
  List<String> l=EngineDiff.compare(o.getPath(),t);
  ck("another library: the counts",l.get(0),"of 5 functions same 2 (constants differ 1) other size 1 other code 1 not there 1");
  ck("and which",l.subList(1,l.size()),"["+n[0]+" not there, "+n[1]+" other code, size 16, "+n[2]+" size 20, K7 16]");
  File kept=File.createTempFile("engine",".txt");kept.deleteOnExit();
  List<String> x=EngineDiff.lines(kept,o.getPath(),"sum1");ck("worked out: each function, the count, and how many names begin with Spawn (1.1.2, approval 338)",x.size()+" "+x.get(x.size()-1),EngineList.K7.length+2+" names like CEntityLink::Spawn 0");
  String sp=EngineDiff.SPAWN;File w=lib(0,sp+"Eyyt",code(1,0x100,5,false),"X"+sp+"Eb",code(2,0x100,5,false),n[0],code(3,0x100,5,false),sp+"Eyytb",code(4,0x100,5,true));
  ck("338 the names that begin so, with size and place, and where a known one lies",EngineDiff.places(w.getPath(),new String[]{n[0]+" 16 0 0 0",n[1]+" 16 0 0 0"}),"[names like CEntityLink::Spawn 2, "+sp+"Eyyt size 16 at 11001, "+sp+"Eyytb size 20 at 1103d, "+n[0]+" at 11029]");
  // 1.2.0 (360): the code under each such name against the K7's, which stands under another one there
  String mine=sp+"EP6mArrayI13stConnectLinkEh";String[] st=table(lib(0,mine,code(1,0x100,5,false)),mine);
  File v=lib(32,mine+"b",code(1,0x7f0,5,false),sp+"Ei",code(1,0x7f0,6,false),sp+"El",code(2,0x7f0,5,false),sp+"Em",code(1,0x100,5,true));
  java.util.function.Function<String,String> has=k->{for(String q:EngineDiffLines.of(v,st))if(q.startsWith(k+" "))return q.substring(k.length()+1).replaceAll(" at [0-9a-f]+","").replaceAll("check [0-9a-f]+","check #");return "none";};
  ck("360 the renamed one: the K7's code; its constants, its code or its size are others",has.apply(mine+"b")+" | "+has.apply(sp+"Ei")+" | "+has.apply(sp+"El")+" | "+has.apply(sp+"Em"),"size 16, code as the K7's | size 16, code as the K7's, constants differ | size 16, other code than the K7's, check # | size 20, other code than the K7's, check #");
  // 1.2.0 (356): the first start after an update: all of the new lines in the log, though the record has opened with the old ones; the next start the counts alone
  android.content.Context cx=new android.content.Context();File kf=new File(cx.getFilesDir(),"epp_engine.txt");try(FileWriter fw=new FileWriter(kf)){fw.write("sum9 "+(EngineList.VERSION-1)+"\nold line\nend\n");}
  String first=logged(cx,v,"sum9"),second=logged(cx,v,"sum9");List<String> now=EngineDiff.lines(kf,"/nowhere","sum9");boolean all=true;for(String q:now)all&=first.contains("EPP-MAP engine compare: "+q+"\n");
  ck("356 worked out anew: every line in the log, the old ones nowhere",all&&!first.contains("old line")&&first.split("\n").length==now.size()&&now.size()>60,true);
  ck("  the next start: the counts alone",second.split("\n").length==1&&second.contains("engine compare: "+now.get(0)),true);
  ck("the next start: as kept, the library not read",EngineDiff.lines(kept,"/nowhere","sum1"),x);
  try{EngineDiff.lines(kept,"/nowhere","sum2");ck("another engine: anew","kept","read");}catch(IOException e){ck("another engine: anew","read","read");}
  try{EngineDiff.compare("/bin/sh",t);ck("no 32-bit ARM library","read","refused");}catch(IOException e){ck("no 32-bit ARM library","refused","refused");}
  String e=System.getProperty("engine");if(e!=null)ck("the K7's own engine",EngineDiff.compare(e,EngineList.K7),"[of 62 functions same 62 (constants differ 0) other size 0 other code 0 not there 0]");
  System.out.println(bad==0?"M269 ok":"M269: "+bad+" WRONG");System.exit(bad==0?0:1);}}
