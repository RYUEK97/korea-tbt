package epp;import android.content.*;import java.util.*;
/** 1.7.5, approvals 88 and 89, the map's side and the CarPlay side together, real time, MapT168's and MapT173's helpers.
 *  88: two places that are both "right turn, 300 m on a left turn" with different junctions: the second one's shape is its own from the
 *  start (K7: the first place's for 3.0 s); the turn ahead under a new number: the shape read ahead is there again.
 *  89: a turn and len m behind it a keep left / right: its near picture at once, an underpass or overpass fork read ahead (43 to 46) at
 *  once too, one not read ahead asked early, by the distance between the turns; never an underpass picture where there is none, also
 *  while the car is, for the map, still on the road before (STAY) and where the turn before was itself such a fork (FIRST, SIDE).
 *  The phone keeps the old turn's 10 m for LATE updates before the fork's own distance. */
public class MapT175 extends MapT173{static int LATE=3,SPL=0;static boolean FIRST,SIDE,STAY;
 static MapLib.L world2(int len)throws Exception{MapT168.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");MapLib.node("m2",0,500);MapLib.node("W",-300,0);MapLib.node("R",len,0);MapLib.road("m1","m2");MapLib.road("m1","W");MapLib.L e=MapLib.road("m1","R");
  MapLib.node("RN",len+212,212);MapLib.node("RE",len+300,-30);MapLib.road("R","RN");MapLib.road("R","RE");return e;}
 static int[] frame(int k,int type,int shown,int between,String road,int nType,int nDist,String nRoad)throws Exception{MapT168.ask=null;MapT168.lastAnswer=null;KorTbt.seen(shown,shown+" m");KorTbt.between(between);KorTbt.trip(-1);
  int[] r=KorTbt.turn(ic(type),k,type,0,0,0,shown,1,"",road,null);KorTbt.none();if(nType>=0)KorTbt.ahead(1,ic(nType),nType,0,0,0,nDist,nDist+"m",nRoad);KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);answer();Thread.sleep(gap);return r;}
 static int ic(int t){return t==1?70:t==2?67:t==13?71:t==14?66:65;}
 static void pos(MapLib.L l,double along){MapLib.at=l.id;MapLib.dir=1;MapLib.along=along;double[] a=MapLib.N.get(l.a),b=MapLib.N.get(l.b);double n=Math.hypot(b[0]-a[0],b[1]-a[1]),e=a[0]+(b[0]-a[0])*along/n,no=a[1]+(b[1]-a[1])*along/n;
  Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",Sim.lat(no)).putExtra(X+"LON",127.0+e/(6371000*Math.cos(Math.toRadians(37)))*180/Math.PI);g.putExtra(X+"HEADING",(int)Math.round((Math.toDegrees(Math.atan2(b[0]-a[0],b[1]-a[1]))+360)%360));MapRead.position(g);}
 static String s(int[] r){return r[3]>0?"near "+r[0]+"/"+r[1]+"/"+r[2]:"FAR "+KorTbt.far;}
static int T1=2;static double br(){return Math.toRadians(T1==14?30:T1==13?-30:90);}
 /** node n, a metres along the way out of the first guidance (90 deg right for a turn, 30 deg for a fork) and r metres to its right */
 static void nd(String n,double a,double r){MapLib.node(n,a*Math.sin(br())+r*Math.cos(br()),a*Math.cos(br())-r*Math.sin(br()));}
 /** kind: U underpass, O overpass, P plain; code: by the stock's code, else by the roads' marks; into: the route takes the marked way (keep left), else beside it (keep right);
  *  clear: the way out of the first turn is clear (two ways to the right when not: nothing can be read ahead) */
 static String run(String name,char kind,boolean code,boolean into,int len,boolean clear,boolean dead)throws Exception{MapT168.rest();MapT168.clear();MapLib.DEAD=false;
  MapLib.node("m1",0,0);MapLib.L in,sp=null;if(SPL>0){MapLib.node("mA",0,-SPL);in=MapLib.road("m0","mA");sp=MapLib.road("mA","m1");}else in=MapLib.road("m0","m1");MapLib.node("m2",T1==14?-60:T1==13?60:0,500);MapLib.road("m1","m2");if(T1<3){MapLib.node("W",-300,0);MapLib.road("m1","W");}
  nd("R",len,0);MapLib.L e=MapLib.road("m1","R");if(!clear){nd("E2",280,T1==13?-60:60);MapLib.road("m1","E2");}
  // at R eastwards: straight on slightly left = the underpass / overpass, to the right the road beside it
  nd("S",len+300,-8);nd("B",len+290,75);boolean u=kind=='U',o=kind=='O';
  MapLib.L st=code||kind=='P'?MapLib.road("R","S"):MapLib.road("R","S",o?1:0,u?1:0,0,0),b=MapLib.road("R","B");
  if(code&&kind!='P'){MapLib.code(e,st,u?1:2,18);MapLib.code(e,b,u?3:4,12);}
  // -Dfirst=1: the first guidance's own fork is an underpass one by the code. -Dside=1: the road NOT taken there has an underpass fork len m on
  MapLib.L m2=MapLib.R.get(1);if(FIRST){MapLib.code(in,e,1,18);MapLib.code(in,m2,3,12);}
  if(SIDE){double a=Math.atan2(MapLib.N.get("m2")[0],MapLib.N.get("m2")[1]);double sx=Math.sin(a),sy=Math.cos(a);MapLib.node("m2",len*sx,len*sy);
   MapLib.node("X1",(len+300)*sx-8*sy,(len+300)*sy+8*sx);MapLib.node("X2",(len+290)*sx+75*sy,(len+290)*sy-75*sx);MapLib.L x1=MapLib.road("m2","X1"),x2=MapLib.road("m2","X2");MapLib.code(m2,x1,1,18);MapLib.code(m2,x2,3,12);}
  int t2=into?13:14;int k=100;StringBuilder q=new StringBuilder();String p="";for(int m=400;m>=10;m-=30){pos(in,3000-m);String x=s(frame(k,T1,m,0,"가길",t2,len,"나길"));if(!x.equals(p)){q.append(" {turn before "+m+"m} "+x+";");p=x;}}p="";
  if(dead)MapLib.DEAD=true;long t0=System.nanoTime();double east=0;
  for(int i=0;i<LATE;i++){if(STAY&&i<LATE-1){if(sp!=null)pos(sp,Math.min(SPL-1,1+i));else pos(in,2990);}else pos(e,Math.min(len-1,east+=4));String x=s(frame(k+3,t2,10,len,"나길",-1,0,""));if(!x.equals(p)){q.append(String.format(" [%.1fs before own] %s;",(System.nanoTime()-t0)/1e9-gap/1000.0,x));p=x;}}
  for(int m=len-(int)east;m>=8;m-=len>150?10:5){pos(e,len-m);String x=s(frame(k+3,t2,m,len,"나길",-1,0,""));if(!x.equals(p)){q.append(String.format(" [%.1fs %dm] %s;",(System.nanoTime()-t0)/1e9-gap/1000.0,m,x));p=x;}}
  MapLib.DEAD=false;return q.toString();}

 /** scene name:kind:code:into:len:clear[:dead], the turn before of type t1 (2 right turn, 13 / 14 a fork itself) */
 static String scene(String a,int t1,int late,String opt,int spl)throws Exception{T1=t1;LATE=late;SPL=spl;FIRST=opt.contains("first");SIDE=opt.contains("side");STAY=opt.contains("stay");String[] f=a.split(":");
  KorTbt.end(MapT168.c);Thread.sleep(2200);return run(a,f[0].charAt(0),f[1].equals("code"),f[2].equals("into"),Integer.parseInt(f[3]),f[4].equals("ahead"),f.length>5&&f[5].equals("dead"));}
 static boolean firstNear(String q,String pic){int i=q.indexOf("own] ");return i>0&&q.substring(i+5).startsWith(pic);}
 static boolean noFarBehind(String q){int i=q.indexOf(" [");return i>0&&!q.substring(i).contains("FAR");}
 static boolean none4x(String q){return !q.matches(".*near 4[3-6].*");}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);gap=420;MapT168.gap=gap;
  System.out.println("code from "+KorTbt.class.getProtectionDomain().getCodeSource().getLocation().getPath());String q;int[] r;
  System.out.println("-- 88 A two places, both: right turn, 300 m on a left turn; the junctions differ");
  world2(300);String a=approach(10,1,300);int ra=x("nroads"),da=x("ndir");world(300);String b=approach(20,1,300);int rb=x("nroads"),db=x("ndir");
  r=frameE(23,1,5,5,300,"나길");String f=s(r);r=frameE(23,1,10,290,300,"나길");String h=s(r);for(int e=30;e<=110;e+=20)r=frameE(23,1,e,300-e,300,"나길");
  ck("88 A the two places' shapes differ in the map",ra!=rb&&da!=db,a+" | "+b);
  ck("88 A the second place's turn has its own shape from the start, the same as its own answer later",f.equals("near 13/"+rb+"/"+db)&&h.equals(f)&&r[0]==13&&r[1]==rb&&r[2]==db,f+" | "+h+" | "+s(r));
  System.out.println("-- 88 B the turn ahead gets a new number 300 m before it: the next turn's shape is read again and there at the turn");
  KorTbt.end(MapT168.c);Thread.sleep(2200);world2(300);/* 1.1.2 (approval 341): to 100 m only, nearer than 60 m the turn counts as passed */for(int m=640;m>=100;m-=30)MapT173.frame(30,2,m,"가길",1,300,"나길");ra=x("nroads");da=x("ndir");StringBuilder w=new StringBuilder();for(int m=300;m>=20;m-=20){frame(33,2,m,"가길",1,300,"나길");w.append(x("nroads")+"/"+x("ndir")+" ");}
  r=frameE(36,1,5,5,300,"나길");r=frameE(36,1,10,290,300,"나길");ck("88 B shape "+ra+"/"+da+" again after the new number",r[0]==13&&r[1]==ra&&r[2]==da&&ra>0,w+"| "+s(r));
  System.out.println("-- 89 a right turn, 150 m on a keep left / right");
  q=scene("P:plain:into:150:ahead",2,3,"",0);ck("89 plain fork: its near picture 13 at once, no far arrow behind the turn, no underpass picture",firstNear(q,"near 13/")&&noFarBehind(q)&&none4x(q),q);
  q=scene("U:code:into:150:ahead",2,3,"",0);ck("89 underpass read ahead: 46 at once",firstNear(q,"near 46/0/36")&&noFarBehind(q),q);
  q=scene("O:code:into:150:ahead",2,3,"",0);ck("89 overpass read ahead: 44 at once",firstNear(q,"near 44/0/36")&&noFarBehind(q),q);
  q=scene("U:code:beside:150:ahead",2,3,"",0);ck("89 beside the underpass, read ahead: 46 to the right at once",firstNear(q,"near 46/0/12")&&noFarBehind(q),q);
  q=scene("U:code:into:150:blocked",2,4,"",0);ck("89 underpass NOT read ahead: no far arrow, asked early: 46 before the fork's own distance",noFarBehind(q)&&q.matches(".*before own\\] near 46/0/36;.*"),q);
  q=scene("U:mark:into:150:blocked",2,4,"",0);ck("89 the same by the roads' marks",noFarBehind(q)&&q.contains("near 46/0/36"),q);
  q=scene("U:code:into:150:blocked",2,4,"stay",0);ck("89 the map keeps the car on the road before for a while: no far arrow, 46 once it is on the new road",noFarBehind(q)&&q.contains("near 46/0/36"),q);
  q=scene("P:plain:into:150:blocked",2,4,"first stay",0);ck("89 the turn before was an underpass fork itself, the car still there for the map: no underpass picture for the plain fork",noFarBehind(q)&&none4x(q.substring(q.indexOf(" ["))),q);
  q=scene("P:plain:into:150:blocked",2,4,"side",0);ck("89 an underpass fork on the road not taken: no underpass picture",noFarBehind(q)&&none4x(q.substring(q.indexOf(" ["))),q);
  q=scene("U:code:into:150:blocked",2,4,"stay",40);ck("89 the road before in pieces (40 m) before the turn: 46, never another picture",noFarBehind(q)&&q.contains("near 46/0/36"),q);
  q=scene("U:code:into:120:blocked",14,4,"",0);ck("89 a keep right, 120 m on a keep left into an underpass: no far arrow, 46",noFarBehind(q)&&q.contains("near 46/0/36"),q);
  q=scene("P:plain:into:400:ahead",2,3,"",0);ck("89 400 m between: far arrow as before",!noFarBehind(q),q);
  System.out.println(bad==0?"MapT175 ok":"MapT175 "+bad+" WRONG");System.exit(bad==0?0:1);}}
