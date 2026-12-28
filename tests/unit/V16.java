package epp;
import android.content.*;import java.lang.reflect.*;
/** 1.6.0001, KorTbt alone with a clock of its own: the near picture's distance by the road into the turn (items 1 and 3 of the approval list),
 *  the same turn under a new number when the phone's distance from the turn before is more than what was left (item 4) */
public class V16{static int bad;static long t=9000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int fi(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getInt(null);}
 static boolean fb(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getBoolean(null);}
 static int icon=70,kmh=-1,btw=0;static String desc="";
 static int[] up(int idx,int type,int rem,String road,long dt){t+=dt;if(kmh>=0)KorTbt.car(kmh,t);KorTbt.seen(rem,rem+" m");KorTbt.between(btw);KorTbt.trip(-1);int[] r=KorTbt.turn(icon,idx,type,0,0,0,rem,1,desc,road,null,t);ask=null;KorTbt.send(ctx);return r;}
 static int id(){return ask==null?0:ask.getIntExtra("id",0);}
 /** towards a turn, one distance a second; after each the map answers with the road into the turn (tRoad < 0: none) and, if mapType, its picture */
 static int run(int idx,int type,int from,int step,int tRoad,int tLink,int mapType,String road)throws Exception{int first=-1;for(double m=from;m>=40;m-=step){int[] r=up(idx,type,(int)m,road,1000);if(r[3]>0&&first<0)first=(int)m;
   if(id()!=0){if(mapType!=0)KorTbt.answer(id(),mapType,0,12,t);KorTbt.road(id(),5,0,tRoad,tLink,t);}}return first;}
 static String st()throws Exception{return "counts from "+fi("nearD")+(fb("nearByRoad")?" into "+fi("nearInto"):" by the phone's kind")+(fb("city")?fb("cityOwn")?" city own":" city":"");}
 public static void main(String[] a)throws Exception{
  KorTbt.end(ctx);KorTbt.heading(10);int idx=3,f;
  System.out.println("-- items 1 and 3: the road into the turn");
  f=run(idx+=3,13,1300,8,0,2,0,"r");ck("keep left (13) on a motorway's main carriageway (road type 0, link 2): from 1050 m (1.5.9.11: 350 m)",fi("nearD")==1050&&f<=1050&&f>1040&&fb("nearByRoad"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,14,1300,8,0,1,0,"r");ck("keep right (14), link 1: the same",fi("nearD")==1050&&f<=1050&&f>1040,"from "+f+" m, "+st());
  t+=20000;kmh=100;f=run(idx+=3,14,1400,28,0,2,0,"r");kmh=-1;ck("the same at 100 km/h (the car's speed): from 1166 m, as the stock 1,100 to 1,150 m",fi("nearD")==1166&&f<=1166&&f>1130,"from "+f+" m, "+st());
  for(int l:new int[]{3,5,7,14}){t+=20000;f=run(idx+=3,13,1300,8,0,l,0,"r");ck("road type 0 but a slip road (link "+l+"): 350 m, as the engine (K7 the stock at 400 m)",fi("nearD")==350&&f<=350&&f>340&&fb("nearByRoad"),"from "+f+" m, "+st());}
  t+=20000;f=run(idx+=3,3,1300,8,0,2,0,"r");ck("straight on (3) on the main carriageway: 1050 m as well",fi("nearD")==1050||f<0,"from "+f+" m, "+st()+" (a plain straight on has no near picture of its own: "+(f<0)+")");
  t+=20000;icon=66;f=run(idx+=3,52,1300,8,2,0,0,"r");ck("Naver's exit to the left (52) on road type 2: 350 m (1.5.9.11: 1050 m; K7 the stock's bar 2 at 70 m)",fi("nearD")==350&&f<=350&&f>340,"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,53,1300,8,5,2,0,"r");ck("53 on road type 5: 350 m",fi("nearD")==350&&f<=350&&f>340,"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,53,1300,8,-1,-1,0,"r");ck("53, the road into it not told: 1050 m by the phone's kind, as until now",fi("nearD")==1050&&f<=1050&&f>1040&&!fb("nearByRoad"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,23,1300,8,0,2,17,"r");ck("a motorway exit (23, the map's 17) on a motorway: 1050 m",fi("nearD")==1050&&f<=1050&&f>1040,"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,23,1300,8,5,1,17,"r");ck("the same exit but the road into it is an ordinary road (5): 350 m",fi("nearD")==350&&f<=350&&f>340,"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,23,1300,8,1,0,17,"r");ck("an exit on an urban expressway's main carriageway (1, link 0): 550 m as in 1.5.9.11",fi("nearD")==550&&f<=550&&f>540&&fb("city"),"from "+f+" m, "+st());
  icon=70;
  t+=20000;f=run(idx+=3,13,1300,8,1,0,0,"r");ck("keep left on the urban expressway (1, link 0): 550 m as in 1.5.9.11",fi("nearD")==550&&fb("city")&&!fb("cityOwn"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,13,1300,8,1,5,0,"r");ck("road type 1, link 5: 350 m",fi("nearD")==350,"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,13,1300,8,-1,-1,0,"r");ck("keep left, no road told: 350 m by the phone's kind, as until now",fi("nearD")==350&&!fb("nearByRoad"),"from "+f+" m, "+st());
  // toll gates by their name
  icon=65;
  t+=20000;f=run(idx+=3,3,1300,8,0,5,0,"가나TG");ck("a toll gate whose road in is a motorway's slip road (0, link 5): 1050 m (K7 the stock 1,100 to 1,150 m)",fi("nearD")==1050&&KorTbt.far==178&&f<=1050&&f>1040,"from "+f+" m far "+KorTbt.far+", "+st());
  t+=20000;f=run(idx+=3,3,1300,8,2,0,0,"가나TG");ck("a toll gate on road type 2, told from far out: 1050 m since 1.6.4 (B1, the engine; 1.6.0001 to 1.6.3: 350 m)",fi("nearD")==1050,"from "+f+" m, "+st());
  icon=70;
  // once up it stays
  System.out.println("-- once up");
  t+=20000;idx+=3;f=-1;int[] r=null;for(double m=1300;m>=900;m-=8){r=up(idx,14,(int)m,"r",1000);if(r[3]>0&&f<0)f=(int)m;if(id()!=0)KorTbt.road(id(),5,0,0,2,t);}
  int b0=r[3];for(double m=892;m>=700;m-=8)r=up(idx,14,(int)m,"r",1000);
  ck("up at 1050 m by the road into it, then no answers for 24 s: stays, counted from 1050 m (the phone's kind alone would say 350 m)",f<=1050&&r[3]>0&&fi("nearD")==1050,"from "+f+" bar "+b0+" -> "+r[3]+" "+st());
  t+=20000;idx+=3;icon=66;f=-1;for(double m=400;m>=300;m-=8){r=up(idx,52,(int)m,"r",1000);if(r[3]>0&&f<0)f=(int)m;if(id()!=0)KorTbt.road(id(),5,0,2,0,t);}
  b0=r[3];for(double m=292;m>=150;m-=8)r=up(idx,52,(int)m,"r",1000);
  ck("52 first by its kind (1050 m, at 400 m before the road was told), then by road type 2, then no answers: stays by the 1050 m it came up by (235)",f==400&&fi("nearD")==1050&&!fb("nearByRoad")&&r[3]>0&&r[3]<=b0,"from "+f+" bar "+b0+" -> "+r[3]+" "+st());
  icon=70;
  t+=20000;idx+=3;r=up(idx,13,300,"r",1000);b0=r[3];KorTbt.road(id(),5,0,0,2,t);r=up(idx,13,292,"r",1000);
  ck("up at 300 m by 350 m before any answer, then the road into it is a motorway: counted anew from 1050 m (1.5.9.11 kept 350 m)",b0==80&&r[3]==20&&fi("nearD")==1050,"bar "+b0+" -> "+r[3]+" "+st());
  t+=20000;idx+=3;icon=66;r=up(idx,53,112,"r",1000);b0=r[3];int n1=fi("nearD");KorTbt.road(id(),5,0,2,2,t);r=up(idx,53,100,"r",1000);
  ck("K7: a 53 comes up at 112 m by 1050 m, 1 s later the road into it is type 2: counted anew from 350 m (the stock: bar 2 at 70 m)",n1==1050&&b0==10&&fi("nearD")>=350&&fi("nearD")<360&&r[3]==20,"bar "+b0+" by "+n1+" -> "+r[3]+" "+st());
  t+=20000;idx+=3;r=up(idx,53,900,"r",1000);b0=r[3];KorTbt.road(id(),5,0,2,2,t);r=up(idx,53,880,"r",1000);
  ck("the same 900 m ahead: the near picture stays (235; until 0.3.4 down until 350 m)",b0>0&&r[3]>0&&r[3]<=b0&&KorTbt.far==66,"bar "+b0+" -> "+r[3]+" far "+KorTbt.far);
  icon=70;
  // item 4
  System.out.println("-- item 4: the same turn under a new number");
  t+=20000;KorTbt.end(ctx);idx=81;icon=66;btw=1500;f=-1;desc="가 방면, 나";
  for(double m=1300;m>=704;m-=20){r=up(idx,23,(int)m,"가 방면, 나",1000);if(r[3]>0&&f<0)f=(int)m;if(id()!=0){KorTbt.answer(id(),17,0,12,t);KorTbt.road(id(),5,0,0,2,t);}}
  int n0=fi("nearD"),d0=r[0];btw=1200;r=up(84,23,704,"가 방면, 나",100);
  ck("K7: 81 -> 84 at 704 m with 1200 m from the turn before (until now: a new turn, the map's 17 went for 3 s): the same turn, 17 stays",d0==17&&r[0]==17&&r[3]>0&&fi("nearD")==n0,"display "+d0+" -> "+r[0]+" bar "+r[3]+" "+st());
  r=up(84,23,684,"가 방면, 나",1000);ck("and its next distance: still 17",r[0]==17&&r[3]>0,"display "+r[0]+" bar "+r[3]);
  // not the same: the next turn of the same kind and words, after the old one was passed
  t+=20000;KorTbt.end(ctx);idx=3;icon=71;btw=800;desc="";for(double m=600;m>=20;m-=20)up(idx,13,(int)m,"r",1000);
  btw=500;r=up(6,13,500,"r",1000);ck("the next keep left with the same words 500 m on, its own distance at once: not the same turn",r[3]==0&&!KorTbt.class.getName().isEmpty(),"bar "+r[3]+" far "+KorTbt.far);
  t+=20000;KorTbt.end(ctx);idx=3;btw=800;for(double m=600;m>=45;m-=20)up(idx,13,(int)m,"r",1000);
  btw=1300;r=up(6,13,45,"r",100);int[] r2=up(6,13,1300,"r",1000),r3=up(6,13,1290,"r",1000);
  ck("the same, the old turn's 45 m first (no drive had this: 0 of 246 turn changes), then 1300 m: the far picture by the second distance",r3[3]==0,"first bar "+r[3]+", then bar "+r2[3]+", then "+r3[3]+" far "+KorTbt.far);
  btw=0;desc="";icon=70;
  System.out.println(bad==0?"V16 ok":"V16 WRONG "+bad);System.exit(bad==0?0:1);}
}
