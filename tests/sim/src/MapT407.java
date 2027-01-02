package epp;import java.util.*;
/** approval 407, made-up roads, for the record alone: two junctions as near to the phone's distance, none is taken: a line with the road between them and both pictures; the
 *  screen is the same with the recorder off */
public class MapT407{static int bad,k=100;
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static void world(int inside)throws Exception{MapT168.clear();MapLib.node("m1",0,-5);MapLib.node("m2",0,5);MapLib.node("m3",0,300);MapLib.node("E1",200,-5);MapLib.node("E2",200,105);MapLib.node("W",-200,-5);
  MapLib.road("m0","m1");MapLib.TYPE.put(MapLib.road("m1","m2").id,inside);MapLib.road("m2","m3");MapLib.road("m1","E1");MapLib.road("m1","W");MapLib.road("m2","E2");}
 static String drive(boolean rec)throws Exception{MapRead.places=rec;k+=10;String o="";for(int m=400;m>=250;m-=5){MapT173.frame(k,2,m,"\uac00\uae38",-1,0,"");int[] q=KorTbt.turn(66,k,2,0,0,0,m,1,"","\uac00\uae38",null);o+=q[0]+"/"+q[1]+"/"+q[2]+" ";}MapT168.rest();return o;}
 static List<String> lines(java.io.ByteArrayOutputStream b)throws Exception{List<String> l=new ArrayList<>();for(String x:b.toString("UTF-8").split("\n"))if(x.contains("close turn"))l.add(x.trim());return l;}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT173.gap=MapT168.gap=420;MapLib.OUTS=0;
  for(int inside:new int[]{8,4}){String[] s=new String[2];List<String> l=null;for(int rec=0;rec<2;rec++){world(inside);java.io.ByteArrayOutputStream b=new java.io.ByteArrayOutputStream();android.util.Log.out=new java.io.PrintStream(b,true,"UTF-8");try{s[rec]=drive(rec==1);}finally{android.util.Log.out=null;}
    l=lines(b);if(z.length>0)System.out.println(b.toString("UTF-8"));if(rec==0)ck("recorder off: no line",l.isEmpty(),l.toString());}
   ck("road type "+inside+": one line, the type and both pictures",l.size()==1&&l.get(0).matches(".*close turn \\d+ type 2 m \\d+ road "+inside+" a \\d+ \\d+/12 b \\d+ \\d+/[89] now .*"),l.toString());
   ck("the screen is the same with it",s[0].equals(s[1]),new TreeSet<String>(Arrays.asList(s[1].split(" "))).toString());}
  System.out.println(bad==0?"MapT407 ok":"MapT407 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
