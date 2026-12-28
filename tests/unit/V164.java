package epp;
import android.content.*;import java.lang.reflect.*;
/** 1.6.4, KorTbt alone with a clock of its own: approval items 6 and 11 (B1, B2: toll gates and road type 1 as the engine), 7 (B3: a rest
 *  area on a motorway by the car's own road), 8 (A10: the stock's frame values), 5 (A2: no motorway template while the map is asked) */
public class V164{static int bad;static long t=9000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int fi(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getInt(null);}
 static boolean fb(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getBoolean(null);}
 static void si(String n,int v)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);f.setInt(null,v);}
 static int icon=65,kmh=-1,gap;
 static int[] up(int idx,int type,int rem,String road,long dt){t+=dt;if(kmh>=0)KorTbt.car(kmh,t);KorTbt.seen(rem,rem+" m");KorTbt.between(0);KorTbt.trip(-1);int[] r=KorTbt.turn(icon,idx,type,0,0,0,rem,1,"",road,null,t);ask=null;KorTbt.send(ctx);return r;}
 static int id(){return ask==null?0:ask.getIntExtra("id",0);}
 /** one distance a second; each question answered with the car's road (cRoad, cLink) and, from intoM on, the road into the turn (tRoad < 0: never) */
 static int run(int idx,int type,int from,int step,int cRoad,int cLink,int tRoad,int tLink,int intoM,String road)throws Exception{int first=-1;gap=0;for(double m=from;m>=40;m-=step){int[] r=up(idx,type,(int)m,road,1000);if(r[3]>0&&first<0)first=(int)m;if(first>=0&&r[3]==0)gap++;
   if(id()!=0)KorTbt.road(id(),cRoad,cLink,m<=intoM?tRoad:-1,m<=intoM?tLink:-1,t);}return first;}
 static String st()throws Exception{return "counts from "+fi("nearD")+(fb("nearByRoad")?" into "+fi("nearInto"):" without the road into it")+" k "+(fb("nearWide")?38:20);}
 static java.util.List<String> pics=new java.util.ArrayList<>();
 static com.hkmc.cluster.NavigationCluster cl=new com.hkmc.cluster.NavigationCluster(){public void updateCluDataNew_14(int a,int b,int c,int d,int e){pics.add(a+" "+b);}};
 /** a motorway exit (23) with lanes (the third marked), one update a second from 1000 m; the map answers from the second (big: -2 never, else its big) */
 static String a2(int idx,int big,int n){StringBuilder s=new StringBuilder();int k=0;for(int m=1000;m>1000-20*n;m-=20){t+=1000;pics.clear();KorTbt.seen(m,m+" m");KorTbt.between(0);KorTbt.trip(-1);
   KorLanes.begin();KorLanes.one(0,new int[]{0},null);KorLanes.one(0,new int[]{0},null);KorLanes.one(2,new int[]{45},new int[]{45});KorLanes.end(idx);
   KorTbt.turn(66,idx,23,0,0,0,m,1,"가 방면","가 방면",null,t);ask=null;KorTbt.send(ctx);KorTbt.junction(cl,true,idx);
   if(id()!=0&&big!=-2&&(big!=10114||++k>=2)){KorTbt.answer(id(),big==0?0:17,0,12,t);KorTbt.big(id(),big,big==10114?10115:0);KorTbt.road(id(),0,2,0,2,t);}
   s.append(m).append('=').append(pics).append(' ');}return s.toString().trim();}
 public static void main(String[] a)throws Exception{
  KorTbt.end(ctx);KorTbt.heading(10);int idx=3,f;
  System.out.println("-- B1: toll gates");
  f=run(idx+=3,3,1400,8,2,0,2,0,700,"가나TG");ck("toll gate, road into it type 2 (told at 700 m): up from 1050 m and stays to the end (1.6.3: down at 700 m, up again at 350 m)",fi("nearD")==1050&&f<=1050&&f>1040&&gap==0&&KorTbt.far==178,"from "+f+" m, frames without it "+gap+", "+st());
  t+=20000;kmh=100;f=run(idx+=3,3,1500,28,2,0,2,0,700,"가나TG");kmh=-1;ck("the same at 100 km/h: up at 1166 m by the name (road not told yet), stays counted from it when the road comes (same 1050 m base)",fi("nearD")==1166&&f<=1166&&f>1130&&gap==0,"from "+f+" m, frames without it "+gap+", "+st());
  t+=20000;kmh=100;f=run(idx+=3,3,1500,28,0,2,0,5,700,"가나TG");kmh=-1;ck("toll gate on a motorway's slip road (0, link 5) at 100 km/h: 1050 m, k by the road told at 700 m (20): stays 1166 m as it came up",fi("nearD")==1166,"from "+f+" m, "+st());
  t+=20000;kmh=100;f=run(idx+=3,3,1500,28,0,2,0,5,1500,"가나TG");kmh=-1;ck("the same with the road into it told from far out: 1112 m (k 20 as the engine's GetConvRoadType 2; 1.6.3: 1166 m)",fi("nearD")==1112,"from "+f+" m, "+st());
  t+=20000;kmh=100;f=run(idx+=3,3,1500,28,0,2,0,2,1500,"가나TG");kmh=-1;ck("toll gate on a motorway's main carriageway at 100 km/h: 1166 m as until now",fi("nearD")==1166,"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,3,1400,8,1,0,1,0,1400,"가나TG");ck("toll gate on an urban expressway's main carriageway (1, link 0): 550 m as until now",fi("nearD")==550&&fb("city"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,3,1400,8,2,0,-1,-1,0,"가나TG");ck("toll gate, the map never tells the road into it: 1050 m by the name, k 38 as until now",fi("nearD")==1050&&fb("nearWide"),"from "+f+" m, "+st());
  System.out.println("-- B2: road type 1");
  icon=70;
  for(int l:new int[]{4,6}){t+=20000;f=run(idx+=3,13,1400,8,1,l,1,l,1400,"r");ck("keep left, road into it type 1 link "+l+": 1050 m, k 38 (1.6.3: 350 m)",fi("nearD")==1050&&f<=1050&&f>1040&&fb("nearWide"),"from "+f+" m, "+st());}
  t+=20000;f=run(idx+=3,13,1400,8,1,-1,1,-1,1400,"r");ck("road type 1 without a link type: 350 m as until now",fi("nearD")==350,"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,13,1400,8,1,5,1,5,1400,"r");ck("road type 1, link 5 (slip road): 350 m as until now",fi("nearD")==350,"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,13,1400,8,1,2,1,2,1400,"r");ck("road type 1, link 2: 550 m as until now",fi("nearD")==550,"from "+f+" m, "+st());
  System.out.println("-- B3: rest areas");
  icon=65;
  t+=20000;f=run(idx+=3,3,1400,8,0,2,0,2,700,"가나휴게소");ck("rest area, the car on a motorway (0, link 2), road into it the same at 700 m: from 1050 m (1.6.3: 650 m)",fi("nearD")==1050&&f<=1050&&f>1040&&KorTbt.far==183,"from "+f+" m far "+KorTbt.far+", "+st());
  t+=20000;f=run(idx+=3,3,1400,8,0,2,0,5,700,"가나휴게소");ck("the same but the map calls the road into it a slip road (0, link 5) at 700 m: the picture that is up stays by its own distance (235)",fi("nearD")==1050&&f<=1050&&f>1040,"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,3,1400,8,0,5,-1,-1,0,"가나휴게소");ck("rest area, the car on a motorway's slip road, nothing more told: 350 m",fi("nearD")==350&&f<=350,"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,3,1400,8,2,0,2,0,700,"가나휴게소");ck("rest area beside an ordinary road (2): 350 m as until now",fi("nearD")==350&&f<=350&&f>340,"from "+f+" m, "+st());
  t+=20000;up(idx+=3,3,1199,"가나휴게소",1000);ck("a rest area is asked of the map from 1200 m, as a toll gate (1.6.3: 650 m)",id()!=0,"asked "+(id()!=0));
  System.out.println("-- A10: frame values");
  si("busy",0);
  ck("far picture 66 (bar 0): direction 255 and combi 15",KorTbt.frame(66,0)==2,""+KorTbt.frame(66,0));
  ck("far picture 161: the same",KorTbt.frame(161,0)==2,""+KorTbt.frame(161,0));
  ck("toll gate 178 near (bar 50): the same",KorTbt.frame(178,50)==2,""+KorTbt.frame(178,50));
  ck("toll gate 178 far: the same",KorTbt.frame(178,0)==2,""+KorTbt.frame(178,0));
  ck("near picture 13 (bar 50): as it is",KorTbt.frame(13,50)==0,""+KorTbt.frame(13,50));
  for(int i:new int[]{3,112,115,118,121,124})ck("arrival / stopover "+i+": direction 0, combi 0 as the stock",KorTbt.frame(i,0)==0,""+KorTbt.frame(i,0));
  ck("rest area 183 near: as it is",KorTbt.frame(183,50)==0,""+KorTbt.frame(183,50));
  si("busy",9);ck("the search picture 9: combi 15, direction 0",KorTbt.frame(9,0)==1,""+KorTbt.frame(9,0));
  si("busy",2);ck("the compass: as it is",KorTbt.frame(2,0)==0,""+KorTbt.frame(2,0));
  si("busy",1);ck("a frame without a distance (busy 1): as it is",KorTbt.frame(66,0)==0,""+KorTbt.frame(66,0));
  si("busy",0);
  System.out.println("-- A2: the motorway template while the map is asked");
  si("busy",0);KorTbt.end(ctx);
  String w=a2(40,-2,9);ck("never answered: no template for 5 s, then the template (1.6.3: at once)",w.startsWith("1000=[] 980=[] 960=[] 940=[] 920=[] 900=[] 880=[10193 10194]"),w);
  t+=30000;w=a2(43,0,4);ck("the map answers it found nothing (big 0): the template with the next update",!w.startsWith("1000=[10193")&&w.contains("980=[10193 10194]"),w);
  t+=30000;w=a2(46,-1,4);ck("the map answers the stock has none (-1): no template at all (1.6.3: up for 1 s)",!w.contains("10193"),w);
  t+=30000;w=a2(49,10114,4);ck("the map's picture 2 s later: no template before it (1.6.3: template first)",!w.contains("10193")&&w.contains("10114 10115"),w);
  System.out.println(bad==0?"V164 ok":"V164 WRONG "+bad);System.exit(bad==0?0:1);
 }}
