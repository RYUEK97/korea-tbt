package epp;import java.util.*;
/** approval 411, made-up roads, for the record alone: the junction at the phone's distance has no road to the side of the turn, the next one has: a line with the road between them
 *  and both pictures; none when the next one is farther than that or the first one has the road; the screen is the same with the recorder off */
public class MapT411{static int bad,k=100;
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static void world(int inside,int apart,boolean own)throws Exception{MapT168.clear();MapLib.node("m1",0,0);MapLib.node("m2",0,apart);MapLib.node("m3",0,400);MapLib.node("mW",-200,0);MapLib.node("mE",200,apart);MapLib.node("mF",200,0);
  MapLib.road("m0","m1");MapLib.TYPE.put(MapLib.road("m1","m2").id,inside);MapLib.road("m2","m3");MapLib.road("m1","mW");MapLib.road("m2","mE");if(own)MapLib.road("m1","mF");}
 static String drive(boolean rec)throws Exception{MapRead.places=rec;k+=10;String o="";for(int m=400;m>=150;m-=5){MapT173.frame(k,2,m,"\uac00\uae38",-1,0,"");int[] q=KorTbt.turn(66,k,2,0,0,0,m,1,"","\uac00\uae38",null);o+=q[0]+"/"+q[1]+"/"+q[2]+" ";}MapT168.rest();return o;}
 static void one(String w,int inside,int apart,boolean own,boolean line)throws Exception{String[] s=new String[2];
  for(int rec=0;rec<2;rec++){world(inside,apart,own);java.io.ByteArrayOutputStream b=new java.io.ByteArrayOutputStream();android.util.Log.out=new java.io.PrintStream(b,true,"UTF-8");try{s[rec]=drive(rec==1);}finally{android.util.Log.out=null;}
   List<String> l=MapT407.lines(b);if(rec==0)ck(w+", recorder off: no line",l.isEmpty(),l.toString());
   else ck(w+(line?": one line, the type and both":": no line"),line?l.size()==1&&l.get(0).matches(".*close turn \\d+ type 2 m \\d+ next road "+inside+" a \\d+ none \\(.*\\) b \\d+ \\d+/12 now .*"):l.isEmpty(),l.toString());}
  ck(w+": the screen is the same with it",s[0].equals(s[1]),new TreeSet<String>(Arrays.asList(s[1].split(" "))).toString());}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT173.gap=MapT168.gap=420;MapLib.OUTS=0;
  one("inside a junction",8,34,false,true);one("another road",4,34,false,true);one("60 m on",8,60,false,false);one("the first has the road",8,34,true,false);
  System.out.println(bad==0?"MapT411 ok":"MapT411 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
