package epp;import java.util.*;
/** 1.6.9, approval 36: the way into an underpass or overpass by the stock's own code (91, 90, 88, 87) looked for from up to 3000 m when it is
 *  the only coded fork about the phone's distance; the roads beside them (84, 85, 81, 82) from 1200 m as before. Real time, MapT168's frame(). */
public class MapT169{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static MapLib.L in(){for(MapLib.L l:MapLib.R)if(l.b.equals("m1"))return l;return null;}
 /** keep-left fork at m1 (north 0): left L coded underpass (91), straight U coded other (as MapT D), right R plain */
 static void coded()throws Exception{MapT168.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");MapLib.node("L",-80,300);MapLib.node("U",0,400);MapLib.node("R",88,287);
  MapLib.L l=MapLib.road("m1","L"),u=MapLib.road("m1","U");MapLib.road("m1","R");MapLib.code(in(),l,1,1);MapLib.code(in(),u,3,12);}
 static String drive(int k,int type,int from,int to,java.util.function.IntUnaryOperator shown)throws Exception{return MapT168.drive(k,type,from,to,shown);}
 static int first(String s,int p){return MapT168.firstOf(s,p);}
 static String run(String name)throws Exception{return name;}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT168.gap=Long.getLong("gap",420);
  boolean nw=!Boolean.getBoolean("base");String s;int f;int idx=40;int FROM=Integer.getInteger("from",2800);
  System.out.println("code from "+KorTbt.class.getProtectionDomain().getCodeSource().getLocation().getPath()+"  expect "+(nw?"FAR":"BASE"));
  System.out.println("-- F1 one coded underpass fork, turn from "+FROM+" m");
  coded();s=drive(idx,13,FROM,300,MapT168::naver);f=first(s,91);
  ck("F1 91 first shown at",nw?f>=FROM-60:f<=1250&&f>=1100,s);
  System.out.println("-- F2 two coded underpass forks 60 m apart");
  MapT168.rest();coded();MapLib.node("ma",0,-60);MapLib.R.clear();MapLib.road("m0","ma");MapLib.road("ma","m1");MapLib.node("L",-80,300);MapLib.node("U",0,400);MapLib.node("R",88,287);MapLib.node("La",-80,240);
  {MapLib.L inA=MapLib.R.get(0),inB=MapLib.R.get(1);MapLib.L la=MapLib.road("ma","La");MapLib.code(inA,la,1,1);MapLib.code(inA,inB,3,12);MapLib.L l=MapLib.road("m1","L"),u=MapLib.road("m1","U");MapLib.road("m1","R");MapLib.code(inB,l,1,1);MapLib.code(inB,u,3,12);}
  idx+=3;s=drive(idx,13,FROM,300,MapT168::naver);f=first(s,91);
  ck("F2 nothing beyond 1200 m (two coded forks; the phone says 1200 m up to a real 1249 m)",f>0&&f<=1250,s);
  System.out.println("-- F3 누리 shape (no code, one underpass mark)");
  MapT168.rest();MapT168.seobyeon(true);idx+=3;s=drive(idx,13,FROM,300,MapT168::naver);f=first(s,91);
  ck("F3 91 from the second clean step, as far as 5 km (approval 391; until 1.3.0 beta about 1.1-1.2 km)",f<=FROM-200&&f>=2400,s+" |"+MapT168.early);
  System.out.println("-- F4 phone 40 m longer than the map");
  MapT168.rest();coded();idx+=3;s=drive(idx,13,FROM,300,r->MapT168.naver(r+40));f=first(s,91);
  ck("F4 91 first shown at",nw?f>=FROM-80:f<=1250,s);
  System.out.println("-- F5 Naver's fork is a plain one 70 m before the coded underpass fork (route keeps left at the plain one)");
  MapT168.rest();MapT168.clear();MapLib.node("mp",0,-70);MapLib.node("m1",0,0);MapLib.road("m0","mp");MapLib.L mid=MapLib.road("mp","m1");MapLib.node("P",-80,230);MapLib.road("mp","P");
  MapLib.node("L",-80,300);MapLib.node("U",0,400);MapLib.node("R",88,287);{MapLib.L l=MapLib.road("m1","L"),u=MapLib.road("m1","U");MapLib.road("m1","R");MapLib.code(mid,l,1,1);MapLib.code(mid,u,3,12);}
  idx+=3;s=drive(idx,13,FROM,300,r->MapT168.naver(r-70));f=first(s,91);
  // 0.0.2 (approval 165): the coded fork 70 m beyond is not the phone's. In the phone's steps of 100 m from 1000 m on it cannot be told apart yet
  ck("F5 no 91 from 1000 m on; before that only by the phone's steps of 100 m (known limit)",s.contains(" 71@")&&f>1000&&Integer.parseInt(s.replaceAll(".* 71@(\\d+).*","$1"))>=1000&&s.indexOf(" 91@")==s.lastIndexOf(" 91@")&&s.lastIndexOf(" 91@")<s.lastIndexOf(" 71@"),s);
  MapT168.rest();idx+=3;s=drive(idx,13,FROM,300,r->r-70);
  ck("F5b the phone's distance to the metre: never 91",first(s,91)<0,s);
  MapT168.rest();idx+=3;s=drive(idx,13,1190,300,r->r-70);ck("F5c the same from 1190 m",first(s,91)<0,s);
  MapT168.rest();idx+=3;s=drive(idx,13,1190,300,r->r+75);f=first(s,91);ck("F5d the coded fork 75 m before the phone's place: found",f>=1000,s);
  System.out.println("-- F6 the main road in 30 m pieces (the walk reads at most 70 roads)");
  MapT168.rest();MapT168.clear();{String prev="m0";MapLib.N.put("m0",new double[]{0,-3000});for(int y=-2970;y<0;y+=30){String n="m"+(3000+y);MapLib.node(n,0,y);MapLib.road(prev,n);prev=n;}MapLib.node("m1",0,0);MapLib.L last=MapLib.road(prev,"m1");
   MapLib.node("L",-80,300);MapLib.node("U",0,400);MapLib.node("R",88,287);MapLib.L l=MapLib.road("m1","L"),u=MapLib.road("m1","U");MapLib.road("m1","R");MapLib.code(last,l,1,1);MapLib.code(last,u,3,12);}
  idx+=3;s=drive(idx,13,FROM,300,MapT168::naver);f=first(s,91);
  ck("F6 91 first shown at (walk limit), as 0.0.1 gives it",f==2770,s);
  System.out.println("-- F7 motorway exit (52) with the exit code: nothing new beyond 1200 m");
  // this mock's exit code (road 1) gives no exit picture in 1.6.9 or 1.7.0; the far exit of approval 41 is tested in MapT170 X1, X2
  MapT168.rest();MapT168.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");MapLib.node("U",0,400);MapLib.node("X",-120,280);{MapLib.L u=MapLib.road("m1","U"),x=MapLib.road("m1","X");MapLib.ecode(in(),x,1,9);}
  idx+=3;s=drive(idx,52,FROM,300,MapT168::naver);
  ck("F7 the exit's far picture not beyond 1200 m",(first(s,165)<0||first(s,165)<=1200)&&(first(s,164)<0||first(s,164)<=1200),s);
  System.out.println("-- F8 keep right at the F1 fork (the right way is plain, the beside code 84 is on the way straight on): no 84 beyond 1200 m");
  MapT168.rest();coded();idx+=3;s=drive(idx,14,FROM,300,MapT168::naver);f=first(s,84);
  ck("F8 no beside picture (84) beyond 1200 m (no stock record of a far one; the phone says 1200 m up to a real 1249 m)",f<0||f<=1250,s);
  System.out.println(bad==0?"MapT169 ok":"MapT169 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
