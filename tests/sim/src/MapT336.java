package epp;import java.util.*;
/** 1.1.2, approval 336: the roads beside an underpass or overpass (84, 85, 81, 82) from up to 5 km. Made-up roads, simulated clock. */
public class MapT336{static int bad,idx=40;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static void far()throws Exception{MapT168.clear();MapLib.N.put("m0",new double[]{0,-5200});}
 /** a fork at north y after road p: straight on code a clock ca, the right (left when lf) way 10 degrees off code b clock cb */
 static void fork(MapLib.L p,String at,int y,boolean lf,int a,int ca,int b,int cb)throws Exception{MapLib.node("U"+at,0,y+400);MapLib.node("S"+at,lf?-70:70,y+390);
  MapLib.L u=MapLib.road(at,"U"+at),s=MapLib.road(at,"S"+at);if(a>0)MapLib.code(p,u,a,ca);if(b>0)MapLib.code(p,s,b,cb);}
 static void one(boolean lf,int a,int ca,int b,int cb)throws Exception{far();MapLib.node("m1",0,0);fork(MapLib.road("m0","m1"),"m1",0,lf,a,ca,b,cb);}
 static String go(int type,int from,java.util.function.IntUnaryOperator sh)throws Exception{idx+=3;String s=MapT168.drive(idx,type,from,300,sh);MapT168.rest();return s;}
 static int first(String s,int p){return MapT168.firstOf(s,p);}
 static int changes(String s){int n=0;for(String t:s.split(" "))if(t.contains("@")&&!t.startsWith("near"))n++;return n;}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);
  String s;int[][] K={{0,1,1,3,3,84},{1,1,11,3,9,85},{0,2,1,4,3,81},{1,2,11,4,9,82}};
  for(int[] k:K)for(int from:new int[]{4100,2200}){one(k[0]==1,k[1],k[2],k[3],k[4]);s=go(k[0]==1?13:14,from,MapT168::naver);int f=first(s,k[5]);
   ck("A one coded fork, beside picture "+k[5]+" from "+from,(f>=from-120)&&changes(s)<=2,s);}
  for(int d:new int[]{-60,-40,40,60,100}){one(false,1,1,3,3);final int q=d;s=go(14,4100,r->Math.max(1,MapT168.naver(r+q)));ck("B the phone's distance off by "+d+": only 66 and 84, never back",s.replaceAll("(66|84|46|near)@\\d+","").trim().isEmpty()&&changes(s)<=2,s);}
  // the way in stays 91 at the same fork
  one(false,1,1,3,3);s=go(13,4100,MapT168::naver);ck("C keep left at the same fork: never a beside picture",first(s,84)<0&&first(s,85)<0,s);
  for(int gap:new int[]{60,150,300}){far();MapLib.node("ma",0,-gap);MapLib.node("m1",0,0);fork(MapLib.road("m0","ma"),"ma",-gap,false,1,1,3,3);MapLib.L m=null;for(MapLib.L l:MapLib.R)if(l.a.equals("ma")&&l.b.equals("Uma"))m=l;
   MapLib.R.remove(m);m=MapLib.road("ma","m1");MapLib.code(MapLib.R.get(0),m,1,1);fork(m,"m1",0,false,2,1,4,3);
   s=go(14,4100,MapT168::naver);System.out.println("  info  D two coded forks "+gap+" m apart, the phone's is the second (81)  ["+s+"]");
   s=go(14,4100,r->MapT168.naver(r-gap));System.out.println("  info  D' the same, the phone's is the first (84)  ["+s+"]");}
  for(int gap:new int[]{40,70,100,150,250})for(int sg:new int[]{-1,1}){far();int y=sg*gap;String a=y<0?"mp":"m1",b=y<0?"m1":"mp";MapLib.node(a,0,Math.min(0,y));MapLib.node(b,0,Math.max(0,y));MapLib.L r0=MapLib.road("m0",a),mid=MapLib.road(a,b);
   MapLib.node("P",70,y+390);if(y<0){MapLib.road("mp","P");fork(mid,"m1",0,false,1,1,3,3);}else{MapLib.node("Sm1",70,390);MapLib.L sd=MapLib.road("m1","Sm1");MapLib.code(r0,mid,1,1);MapLib.code(r0,sd,3,3);MapLib.road("mp","P");MapLib.node("Ump",0,y+400);MapLib.road("mp","Ump");}
   s=go(14,4100,r->MapT168.naver(r+y));System.out.println("  info  E the phone's is a plain fork, a coded fork "+gap+" m "+(y<0?"after":"before")+" it  ["+s+"]");
   String s2=null;MapT168.rest();s=go(13,4100,r->MapT168.naver(r+y));System.out.println("  info  E13 the same with keep left (91's rule of today)  ["+s+"]");}
  // the turn moved to another place at 3000 m (new route): the picture must go
  one(false,1,1,3,3);idx+=3;String q="";int pf=-1;for(int real=4100;real>=2000;real-=10){boolean o=real>3000;int[] r=MapT168.frame(o?idx:idx+3,o?14:2,real,MapT168.naver(o?real:real-1500),"가 방면");int f=KorTbt.far;if(f!=pf){q+=" "+f+"@"+real;pf=f;}}
  ck("F new route at 3000 m to a right turn: no beside picture after it",q.lastIndexOf("84@")<q.lastIndexOf("@3000"),q.trim());MapT168.rest();
  System.out.println(bad==0?"MapT336 ok":"MapT336 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
