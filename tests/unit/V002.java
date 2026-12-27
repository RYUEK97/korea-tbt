package epp;
import android.content.*;import java.io.*;import java.lang.reflect.*;import java.util.*;
/** Korea TBT 0.0.2, the CarPlay side alone with a clock of its own: approvals 150 (motorway or town), 155 (lanes as words, switched off), 159 and
 *  160 (the distance's shift, the angle as the compass), and (179) the places where a fault put in on purpose had gone unseen. */
public class V002{static int bad;static long t=9000000;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){}};
 static void ck(String what,Object got,Object want){boolean ok=String.valueOf(got).equals(String.valueOf(want));if(!ok)bad++;System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]"+(ok?"":" not ["+want+"]"));}
 static Object f(Class<?> c,String n,Object... v)throws Exception{Field f=c.getDeclaredField(n);f.setAccessible(true);if(v.length>0)f.set(null,v[0]);return f.get(null);}
 static Object k(String n,Object... v)throws Exception{return f(KorTbt.class,n,v);}
 static Object call(Class<?> c,String n,Object... a)throws Exception{for(Method m:c.getDeclaredMethods())if(m.getName().equals(n)&&m.getParameterTypes().length==a.length){m.setAccessible(true);Object r=m.invoke(null,a);return r instanceof int[]?Arrays.toString((int[])r):r;}throw new Exception(n);}
 static int[] up(int idx,int type,int rem,int between,int trip,int dt){t+=dt;KorTbt.seen(rem,rem+" m");KorTbt.between(between);KorTbt.trip(trip);int[] r=KorTbt.turn(67,idx,type,0,0,0,rem,1,"","가길",null,t);KorTbt.send(ctx);return r;}
 static String log(){PrintStream out=System.out;ByteArrayOutputStream b=new ByteArrayOutputStream();T.log=true;System.setOut(new PrintStream(b,true));
  try{KorLanes.begin();KorLanes.one(1,new int[]{0,45},null);KorLanes.one(2,new int[]{0,-90},new int[]{-90});KorLanes.one(0,new int[]{180},null);KorLanes.end(77);}finally{System.setOut(out);T.log=false;}
  try{for(String l:b.toString("UTF-8").split("\n"))if(l.contains("lanes index 77"))return l.trim();}catch(Exception e){}return "";}

 static List<String> pics=new ArrayList<>();
 static com.hkmc.cluster.NavigationCluster cl=new com.hkmc.cluster.NavigationCluster(){public void updateCluDataNew_14(int a,int b,int c,int d,int e){pics.add(a+" "+b);}};
 static int idx=100;
 /** an exit to the right with the right lane marked, and what the phone says of the turn after it */
 static String two(int nextType,int nextDist,int nextJunction,boolean ofThis)throws Exception{KorTbt.end(ctx);t+=60000;idx+=3;up(idx,23,520,0,-1,1000);up(idx,23,510,0,-1,1000);up(idx,23,500,0,-1,1000);
  KorLanes.begin();KorLanes.one(0,new int[]{0},null);KorLanes.one(0,new int[]{0},null);KorLanes.one(2,new int[]{45},new int[]{45});KorLanes.end(idx);
  k("askId",0);k("nextOf",ofThis?k("jKey"):-5);k("nextType",nextType);k("nextDist",nextDist);k("nextJunction",nextJunction);pics.clear();KorTbt.junction(cl,true,idx);return pics.toString();}

 public static void main(String[] a)throws Exception{KorTbt.end(ctx);KorTbt.heading(10);
  System.out.println("-- 150: a keep on a motorway or in town, by the turns passed");
  int[][] was={{3,1},{53,0},{23,0},{2,0},{13,0},{9,0},{12,0}};String[] name={"toll gate","change of motorway","exit","right turn","keep left","9","stopover"},want={"true","true","true","false","false","true","false"};
  for(int i=0;i<was.length;i++){KorWay.end();KorWay.turn(64,was[i][0],0,800,was[i][1]==1,"");KorWay.turn(64,was[i][0],0,40,was[i][1]==1,"");KorWay.turn(128,14,0,900,false,"가 방면");ck("a keep after: "+name[i],KorWay.motorway(-1,-1,false,-1),want[i]);
   if(i<2){KorWay.turn(128,14,0,30,false,"");KorWay.turn(192,13,0,2500,false,"");ck("   and the keep after that one",KorWay.motorway(-1,-1,false,-1),true);KorWay.turn(192,13,0,20,false,"");KorWay.turn(256,1,0,900,false,"");KorWay.turn(256,1,0,20,false,"");KorWay.turn(320,13,0,900,false,"");ck("   after a left turn no more",KorWay.motorway(-1,-1,false,-1),false);}
   if(i==2){KorWay.turn(128,14,0,20,false,"");KorWay.turn(192,13,0,900,false,"");ck("   only the first keep of the ramp",KorWay.motorway(-1,-1,false,-1),false);}}
  KorWay.end();KorWay.turn(64,23,0,900,false,"");KorWay.turn(64,23,0,101,false,"");KorWay.turn(128,14,0,900,false,"");ck("the turns changed 101 m before the exit: it was not passed",KorWay.motorway(-1,-1,false,-1),false);
  KorWay.end();KorWay.turn(64,23,0,100,false,"");KorWay.turn(128,14,0,2001,false,"");ck("a keep 2,001 m after an exit is no ramp any more",KorWay.motorway(-1,-1,false,-1),false);
  KorWay.end();KorWay.turn(64,14,0,900,false,"");ck("nothing known",KorWay.motorway(-1,-1,false,-1),false);ck("the map says motorway",KorWay.motorway(0,-1,false,-1),true);ck("the map says another road, whatever the phone's turns",KorWay.motorway(1,8,true,100),false);
  ck("the next turn an exit",KorWay.motorway(-1,8,false,-1),true);ck("the next turn a right turn",KorWay.motorway(-1,2,false,500),false);ck("a toll gate 2,000 m after it",KorWay.motorway(-1,3,true,2000),true);
  KorWay.turn(64,14,0,800,false,"가나고속도로 방면");ck("a motorway's name in its words",KorWay.motorway(-1,-1,false,-1),true);KorWay.end();

  System.out.println("-- 155: the lanes as words");
  KorTbt.end(ctx);t+=60000;up(3,1,300,0,-1,1000);ck("the turn's near picture is up",k("on"),true);KorLanes.begin();KorLanes.one(2,new int[]{-90},new int[]{-90});KorLanes.one(0,new int[]{0},null);KorLanes.end(5);KorLanes.now(true,5,1);
  String s="";KorLanes.wordsOn=true;for(int i=0;i<8;i++)s+=KorLanes.say("가길",t+i*1000L)+",";ck("on: in turn with the name",s,"가길,가길,가길,가길,좌회전 1차로,좌회전 1차로,좌회전 1차로,가길,");
  KorLanes.wordsOn=false;s="";for(int i=0;i<8;i++)s+=KorLanes.say("가길",t+i*1000L)+",";ck("off: the name alone",s,"가길,가길,가길,가길,가길,가길,가길,가길,");
  KorLanes.aheadOn=true;ck("off: the crossroad's lanes before the turn are off with it",KorLanes.aheadOn(),false);ck("   the lanes themselves are there for the fork's picture",KorLanes.get(5)!=null&&KorLanes.get(5).length==2,true);KorLanes.wordsOn=true;ck("on again: by their own switch",KorLanes.aheadOn(),true);

  System.out.println("-- 159, 160: the shift and the compass");
  int[] by={-20,-10,0,10,20};String bars="",shown="";for(int b:by){KorSet.shift=b;bars+=call(KorTbt.class,"barK7",100,350)+" ";shown+=KorTbt.shown(200,0)+" ";}
  ck("the bar at 100 m of 350",bars,"20 20 20 30 30 ");ck("the number at 200 m",shown,"180 190 200 210 220 ");
  KorSet.shift=-20;ck("near the turn at least 1 m counts",KorSet.shift(15)+" "+KorSet.shift(0)+" "+KorSet.shift(21),"1 0 1");
  KorTbt.end(ctx);t+=60000;int[] far=up(7,2,360,0,-1,1000),near=up(7,2,340,0,-1,1000);ck("the picture comes up by the phone's own distance",far[3]+" "+(near[3]>0),"0 true");KorSet.shift=0;
  KorSet.angle=true;ck("the right turn's angle",KorTbt.compass()+" "+KorTbt.compassError(),"90.0 0");
  up(10,2,900,0,-1,1000);ck("none beside a far picture",KorTbt.compass()+" "+KorTbt.compassError(),"0.0 -1");
  up(10,2,200,0,-1,1000);KorSet.angle=false;up(10,2,190,0,-1,1000);ck("switched off",KorTbt.compass()+" "+KorTbt.compassError(),"0.0 -1");KorSet.angle=true;

  System.out.println("-- 179: far picture by the map's near one, left and right");
  s="";for(int n:new int[]{43,44,45,46,17,18,13})s+=n+":"+call(KorTbt.class,"farBy",n,36)+"/"+call(KorTbt.class,"farBy",n,12)+" ";ck("farBy",s,"43:82/87 44:88/81 45:85/90 46:91/84 17:164/164 18:165/165 13:0/0 ");
  s="";for(int i=0;i<8;i++)s+=call(KorStruct.class,"way",(i&4)==0,(i&2)==0,(i&1)==0)+" ";
  ck("the words' pictures: into or beside the underpass, onto or beside the overpass, left and right",s,"[91, 46, 36] [90, 45, 12] [85, 45, 36] [84, 46, 12] [88, 44, 36] [87, 43, 12] [82, 43, 36] [81, 44, 12] ");
  ck("said: keep right into the underpass",Arrays.toString(KorStruct.said(14,"오른쪽 지하차도 진입")),"[90, 45, 12]");
  s="";for(int ty:new int[]{3,5,13,14,1,2,20,21,49,50,4,8,0})s+=ty+":"+Arrays.toString(KorStruct.named(ty,"가나지하차도 진입"))+" ";
  ck("named, with the way in",s,"3:[91, 46, 36] 5:[91, 46, 36] 13:[91, 46, 36] 14:[90, 45, 12] 1:[91, 46, 36] 2:[90, 45, 12] 20:[91, 46, 36] 21:[90, 45, 12] 49:[91, 46, 36] 50:[90, 45, 12] 4:null 8:null 0:null ");
  s="";for(int ty:new int[]{3,5,13,14,1,2,49,50})s+=ty+":"+Arrays.toString(KorStruct.named(ty,"가나고가차도 측도"))+" ";
  ck("named, beside it",s,"3:null 5:null 13:[82, 43, 36] 14:[81, 44, 12] 1:[82, 43, 36] 2:[81, 44, 12] 49:[82, 43, 36] 50:[81, 44, 12] ");
  s="";for(int ty:new int[]{3,5,13,14,1,2})s+=ty+":"+Arrays.toString(KorStruct.named(ty,"가나지하차도"))+" ";ck("named, the name alone",s,"3:[91, 46, 36] 5:[91, 46, 36] 13:[91, 46, 36] 14:[84, 46, 12] 1:null 2:null ");

  System.out.println("-- 179: the phone's steps under a new number");
  call(KorTbt.class,"step",0,1300,1000L,false);call(KorTbt.class,"step",0,1200,4000L,false);Object ch=k("stepChain");call(KorTbt.class,"step",64,1100,7000L,true);ck("the turn of number 0 and kind 0 goes on in its chain",k("stepChain").equals(ch)+" "+k("stepN"),"true 2");
  call(KorTbt.class,"step",128,1000,9000L,false);ck("another turn: a chain of its own",k("stepChain").equals(ch)+" "+k("stepN"),"false 0");

  System.out.println("-- 179: the way to the destination up again");
  for(int more:new int[]{50,51}){KorTbt.end(ctx);t+=60000;up(3,2,300,0,5555,1000);up(3,2,20,0,5275,5000);up(4,1,20,700,5275,1000);up(4,1,20,700,5265,1000);Object r0=k("tripRough");up(4,1,20,700,5265+more,1000);ck("by "+more+" m: "+(more==50?"still the same way":"another way"),r0+" "+k("tripRough"),"false "+(more==51));}

  System.out.println("-- 179: the answer about the third turn");
  k("tType",13);int[][] an={{13,12,0},{46,-1,0},{46,48,0},{46,47,0},{46,12,0},{46,36,0},{17,12,0},{18,36,0},{0,12,161}};s="";
  for(int i=0;i<an.length;i++){if(i==8)k("tType",2);k("tId",i+1);k("taId",0);k("taFar",0);KorTbt.third(i+1,an[i][0],an[i][1],an[i][2],t);s+=k("taId")+":"+k("taFar")+" ";}
  ck("taken only with a picture and a direction",s,"0:0 0:0 0:0 4:84 5:84 6:91 7:164 8:165 9:161 ");
  k("tType",13);k("tId",20);k("taId",0);KorTbt.third(20,0,12,161,t);ck("a way onto a motorway is no fork's",k("taId"),0);k("tId",0);k("taId",0);

  System.out.println("-- 144, 179: the fork's picture by the lanes");
  int L=1,R=2,GO=8;String[] w={"right leaves","left leaves","two on the right leave","the way goes on, right leaves","the way goes on, left leaves"};
  int[][] ls={{0,0,R|GO},{L|GO,0,0},{0,0,R|GO,R|GO},{GO,GO,R},{L,GO,GO}};
  String[] ex={"8:[10193, 10194] 13:null 14:[10193, 10194] 22:null 23:[10193, 10194] 51:[10193, 10194] 52:null 53:[10193, 10194] 2:null ",
   "8:[10016, 10018] 13:[10016, 10018] 14:null 22:[10016, 10018] 23:null 51:[10016, 10018] 52:[10016, 10018] 53:null 2:null ",
   "8:[10320, 10322] 13:null 14:[10320, 10322] 22:null 23:[10320, 10322] 51:[10320, 10322] 52:null 53:[10320, 10322] 2:null ",
   "8:null 13:[10193, 10195] 14:null 22:null 23:null 51:null 52:null 53:null 2:null ","8:null 13:null 14:[10016, 10017] 22:null 23:null 51:null 52:null 53:null 2:null "};
  for(int i=0;i<ls.length;i++){s="";for(int ty:new int[]{8,13,14,22,23,51,52,53,2}){KorFork.end();s+=ty+":"+Arrays.toString(KorFork.at(ty,ty,0,false,false,true,500,ls[i]))+" ";}ck(w[i],s,ex[i]);}
  ck("two exits: the next one 300 m on",two(8,300,0,true),"[10168 10170]");ck("   301 m",two(8,301,0,true),"[10193 10194]");ck("   its distance not told",two(8,0,0,true),"[10193 10194]");
  ck("   the next one 23, 53",two(23,200,0,true)+two(53,200,0,true),"[10168 10170][10168 10170]");ck("   the next one to the left, a keep, a right turn",two(22,200,0,true)+two(14,200,0,true)+two(2,200,0,true),"[10193 10194][10193 10194][10193 10194]");
  ck("   the next one at a roundabout",two(8,200,1,true),"[10193 10194]");ck("   read for another turn",two(8,200,0,false),"[10193 10194]");

  System.out.println("-- 146, 179: a lane's arrows as the cluster's pictures");
  int ST=0,SLR=45,RI=90,SHR=135,UT=180,SHL=-135,LE=-90,SLL=-45;
  int[][] arrows={{ST},{SLR},{RI},{SHR},{UT},{SHL},{LE},{SLL},{UT,LE},{UT,SLL},{ST,LE},{ST,SLL},{ST,SHL},{ST,UT},{LE,SLL},{ST,RI},{ST,SLR},{ST,SHR},{RI,SLR},{LE,RI},{SLL,SLR},{UT,RI},{UT,SLR},{LE,ST,RI},{SLL,ST,RI},{LE,ST,SLR},{SHL,ST,RI},{LE,ST,SHR},{SLL,ST,SLR},{LE,SLL,ST},{ST,SLR,RI},{UT,LE,ST},{UT,ST,RI},{UT,LE,RI}};
  String[] pic={"1","2","3","4","5","6","7","8","10 14","10 15","9 12","9 13","9 11","9 10","12 13","16 18","16 19","16 17","18 21","31 32","30 33","26 32","26 33","28 22 24","30 22 24","28 22 33","27 22 24","28 22 25","30 22 33","12 13 9","16 19 18","26 31 22","26 22 24","26 31 32"};
  int wrong=0;for(int i=0;i<arrows.length;i++)for(int st=0;st<3;st++){int[] r=KorLane.lane(st,arrows[i],null);int n=arrows[i].length,on=st==0?3:st,by0=0;String g="";for(int j=0;j<n;j++){g+=(j>0?" ":"")+r[1+j];by0|=on<<2*j;}for(int j=n;j<3;j++)if(r[1+j]!=0)g+=" ?";
   if(!g.equals(pic[i])||r[0]!=by0){wrong++;System.out.println("   "+Arrays.toString(arrows[i])+" status "+st+": "+Arrays.toString(r));}}
  ck(arrows.length+" sets of arrows, three statuses each: wrong",wrong,0);
  ck("one of three on the route: that one blue, the others grey",Arrays.toString(KorLane.lane(2,new int[]{LE,ST,RI},new int[]{ST})),"["+(3|2<<2|3<<4)+", 28, 22, 24]");
  s="";for(int p=0;p<=34;p++)s+=KorLane.side(p)+" ";
  ck("where a picture points (0 on, -1 left, 1 right, 2 back or sharply)",s,"0 0 1 1 2 2 2 -1 -1 0 2 2 -1 -1 -1 -1 0 2 1 1 2 1 0 2 1 2 2 2 -1 2 -1 -1 1 1 2 ");
  ck("the record's line",log(),"EPP-TBT lanes index 77 count 3 status 1,2,0 way 3,40,10 -> 진행차로 2차로");
  ck("streets as a number: the first one's place",call(KorTbt.class,"tz",1)+" "+call(KorTbt.class,"tz",0x800)+" "+call(KorTbt.class,"tz",0),"0 11 32");
  System.out.println(bad==0?"V002 ok":"V002 PROBLEMS "+bad);System.exit(bad==0?0:1);}}
