package epp;import java.util.*;
/** 1.7.0: approvals 42 (a plain turn's way onto a motorway, 161/162, beyond 650 m only when the turn after it is a motorway's, by the phone's
 *  100 m steps, one coded way in within 40 m, two steps in a row), 41 (a motorway exit 164/165 at a keep beyond 1,200 m), 47 test 1 (the
 *  map's walks out of time: no wrong picture, the phone's stays), 48 (a Java exception drops one lookup, three alike in a row stop them).
 *  Real time, MapT168's helpers. */
public class MapT170{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static MapRead.Ask take()throws Exception{android.content.Intent q=MapT168.ask;if(q==null)return null;MapRead.onAsk(q);java.lang.reflect.Field af=MapRead.class.getDeclaredField("ask");af.setAccessible(true);MapRead.Ask a=(MapRead.Ask)af.get(null);af.set(null,null);return a;}
 /** one update: the car real metres before the turn at north 0, the phone's turn k saying shown, the HUD list's next turn (nType -1 none) */
 static int[] frame(int k,int type,int real,int shown,int nType,int nDist,String nRoad)throws Exception{MapT168.at(-real);MapT168.ask=null;KorTbt.seen(shown,shown+" m");KorTbt.between(0);KorTbt.trip(-1);
  int[] r=KorTbt.turn(71,k,type,0,0,0,shown,1,"","가 방면",null);KorTbt.none();if(nType>=0)KorTbt.ahead(1,71,nType,0,0,0,nDist,nDist+"m",nRoad);KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);
  MapRead.Ask a=take();
  if(a!=null){float[] f=MapRead.look(a);java.lang.reflect.Method m=MapRead.class.getDeclaredMethod("answer",MapRead.Ask.class,float[].class);m.setAccessible(true);m.invoke(null,a,f);}
  Thread.sleep(MapT168.gap);return r;}
 /** from..to by 10 m: "far@m" each time the far picture changes, the first near bar */
 static String drive(int k,int type,int from,int to,int nType,int nDist,String nRoad)throws Exception{String s="";int pf=-1,near=-1;
  for(int real=from;real>=to;real-=10){int[] r=frame(k,type,real,MapT168.naver(real),nType,nDist,nRoad);int f=r[3]>0?-1:KorTbt.far;if(r[3]>0&&near<0)near=real;if(r[3]==0&&f!=pf){s+=" "+f+"@"+real;pf=f;}}
  return s.trim()+(near>0?" near@"+near:"");}
 static MapLib.L in(){for(MapLib.L l:MapLib.R)if(l.b.equals("m1"))return l;return null;}
 /** a crossroad at m1 (north 0): straight on m2, left W, right R; the right way has the stock's code of a way onto a motorway (161). two: a
  *  second such crossroad 30 m before */
 static void ramp(boolean two)throws Exception{MapT168.clear();
  if(two){MapLib.node("ma",0,-30);MapLib.road("m0","ma");MapLib.node("Ra",300,10);MapLib.node("Wa",-300,-30);MapLib.L ra=MapLib.road("ma","Ra");MapLib.road("ma","Wa");MapLib.node("m1",0,0);MapLib.L am=MapLib.road("ma","m1");MapLib.ncode(MapLib.R.get(0),ra,3,13);}
  else{MapLib.node("m1",0,0);MapLib.road("m0","m1");}
  MapLib.node("m2",0,500);MapLib.node("R",300,40);MapLib.node("W",-300,0);MapLib.road("m1","m2");MapLib.L r=MapLib.road("m1","R");MapLib.road("m1","W");MapLib.ncode(in(),r,3,13);}
 static int first(String s,int p){return MapT168.firstOf(s,p);}
 static boolean dead()throws Exception{java.lang.reflect.Field d=MapRead.class.getDeclaredField("dead");d.setAccessible(true);return d.getBoolean(null);}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT168.gap=Long.getLong("gap",420);
  System.out.println("code from "+KorTbt.class.getProtectionDomain().getCodeSource().getLocation().getPath());String s;int f;int idx=10;int FROM=Integer.getInteger("from",2500);
  System.out.println("-- W1 (42) right turn, the way onto the motorway coded, the next turn a motorway fork (52), from "+FROM+" m");
  ramp(false);s=drive(idx,2,FROM,300,52,800,"가나고속도로");f=first(s,161);
  ck("W1 161 beyond 650 m, from about the second clean 100 m step",f>=FROM-400,s);
  System.out.println("-- W2 (42) the same, the next turn a plain right turn on a plain road: as 1.6.9, from 650 m only");
  MapT168.rest();ramp(false);idx+=3;s=drive(idx,2,FROM,300,2,800,"가길");f=first(s,161);
  ck("W2 no 161 beyond 650 m",f<=650,s);
  System.out.println("-- W3 (42) the next turn on a road named 도시고속도로 (plain right turn there): beyond 650 m");
  MapT168.rest();ramp(false);idx+=3;s=drive(idx,2,FROM,300,2,800,"아라도시고속도로");f=first(s,161);
  ck("W3 161 beyond 650 m",f>=FROM-400,s);
  System.out.println("-- W4 (42) two coded ways in 30 m apart: not beyond 650 m (one within 40 m only)");
  MapT168.rest();ramp(true);idx+=3;s=drive(idx,2,FROM,300,52,800,"가나고속도로");f=first(s,161);
  ck("W4 no 161 beyond 650 m",f<=650,s);
  System.out.println("-- X1 (41) keep right (14), the right way a motorway exit by the stock's code: 164 beyond 1,200 m");
  MapT168.rest();MapT168.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");MapLib.node("U",0,400);MapLib.node("X",120,280);{MapLib.L u=MapLib.road("m1","U"),x=MapLib.road("m1","X");MapLib.ecode(in(),x,3,13);}
  idx+=3;s=drive(idx,14,2800,300,-1,0,"");f=first(s,164);
  ck("X1 164 from far out (1.6.9: from 1,200 m)",f>=2700,s);
  System.out.println("-- X2 (41) the same at a plain right turn (2): the exit is not a keep's, nothing new beyond 1,200 m");
  MapT168.rest();MapT168.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");MapLib.node("U",0,400);MapLib.node("X",120,280);{MapLib.L u=MapLib.road("m1","U"),x=MapLib.road("m1","X");MapLib.ecode(in(),x,3,13);}
  idx+=3;s=drive(idx,2,2800,300,-1,0,"");f=first(s,164);
  ck("X2 no 164 beyond 1,200 m",f<=1200,s);
  System.out.println("-- B1 (47-1) the walk to an underpass fork out of time (road reads 150 ms, approach in 30 m pieces): no wrong picture");
  MapT168.rest();MapT168.clear();{String prev="m0";MapLib.N.put("m0",new double[]{0,-1500});for(int y=-1470;y<0;y+=30){String n="m"+(1500+y);MapLib.node(n,0,y);MapLib.road(prev,n);prev=n;}MapLib.node("m1",0,0);MapLib.L last=MapLib.road(prev,"m1");
   MapLib.node("L",-80,300);MapLib.node("U",0,400);MapLib.node("R",88,287);MapLib.L l=MapLib.road("m1","L"),u=MapLib.road("m1","U");MapLib.road("m1","R");MapLib.code(last,l,1,1);MapLib.code(last,u,3,12);}
  MapLib.SLOW=150;idx+=3;s=drive(idx,13,800,300,-1,0,"");MapLib.SLOW=0;
  boolean only=true;for(String t:s.split(" "))if(!(t.startsWith("71@")||t.startsWith("91@")||t.startsWith("near@")))only=false;
  ck("B1 the phone's 71 first, then only the right 91 (the walk goes farther each lookup as the roads read stay cached)",s.startsWith("71@")&&only,s);
  System.out.println("-- B2 (47-1) a plain right turn's junction picture out of time (geometry reads 400 ms): the phone's picture or the map's own, nothing else");
  // the phone's far picture (base[0], before the bar) may stay one update longer while the slow read runs: 1.6.9 does the same
  int[][] base=new int[20][],map=new int[20][];String odd="";
  for(int run=0;run<3;run++){MapT168.rest();MapT168.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");MapLib.node("m2",0,500);MapLib.node("R",300,40);MapLib.node("W",-300,0);MapLib.road("m1","m2");MapLib.road("m1","R");MapLib.road("m1","W");
   MapLib.DEAD=run==0;MapLib.SLOW=run==2?400:0;idx+=3;
   for(int i=0;i<20;i++){int real=400-i*20;int[] r=frame(idx,2,real,real,-1,0,"");int[] v={r[0],r[1],r[2]};if(run==0)base[i]=v;else if(run==1)map[i]=v;else if(!Arrays.equals(v,base[i])&&!Arrays.equals(v,map[i])&&!Arrays.equals(v,base[0]))odd+=" "+real+":"+Arrays.toString(v);}}
  MapLib.DEAD=false;MapLib.SLOW=0;
  ck("B2 every update the phone's own or the map's own picture",odd.isEmpty(),"phone "+Arrays.toString(base[19])+" map "+Arrays.toString(map[19])+(odd.isEmpty()?"":" other"+odd));
  System.out.println("-- E1 (48) Java exceptions in lookups: two in a row go on, a good one counts anew, three alike in a row stop the lookups");
  MapT168.rest();MapT168.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");MapLib.node("L",-80,300);MapLib.node("U",0,400);MapLib.node("R",88,287);{MapLib.L l=MapLib.road("m1","L"),u=MapLib.road("m1","U");MapLib.road("m1","R");MapLib.code(in(),l,1,1);MapLib.code(in(),u,3,12);}
  idx+=3;String seq="";int real=900;
  int[] plan={1,1,0,1,1,1,0};
  for(int p:plan){MapT168.at(-real);MapT168.ask=null;KorTbt.seen(real,real+" m");KorTbt.between(0);KorTbt.trip(-1);KorTbt.turn(71,idx,13,0,0,0,real,1,"","가 방면",null);KorTbt.send(MapT168.c);
   Sim.wipe();MapLib.THROW=p==1?1000:0;MapRead.Ask a=take();boolean go=a!=null&&MapRead.lookup(a);MapLib.THROW=0;seq+=(p==1?"x":"o")+(go?"+":"-")+(dead()?"D ":" ");real-=10;Thread.sleep(MapT168.gap);}
  ck("E1 x x o x x x: on, on, on, on, on, stopped",seq.trim().equals("x+ x+ o+ x+ x+ x-D o-D"),seq.trim());
  System.out.println(bad==0?"MapT170 ok":"MapT170 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
