package epp;
import android.content.*;import java.lang.reflect.*;
/** 1.5.9.11, KorTbt alone with a clock of its own: the 550 m of an urban expressway by the road into the turn, and the third row of the HUD list */
public class V11{static int bad;static long t=9000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int fi(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getInt(null);}
 static boolean fb(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getBoolean(null);}
 static int icon=70;
 static int[] up(int idx,int type,int rem,String road,long dt){t+=dt;KorTbt.seen(rem,rem+" m");KorTbt.between(0);KorTbt.trip(-1);int[] r=KorTbt.turn(icon,idx,type,0,0,0,rem,1,"",road,null,t);ask=null;KorTbt.send(ctx);return r;}
 static int id(){return ask==null?0:ask.getIntExtra("id",0);}
 /** towards a turn, one distance a second at 30 km/h (no speed added); after each the map answers with the car's road and the road into the turn; the first distance with the near picture */
 static int run(int idx,int type,int from,int carType,int carLink,int tRoad,int tLink,int mapType)throws Exception{int first=-1;for(double m=from;m>=40;m-=8.3){int[] r=up(idx,type,(int)m,"r",1000);if(r[3]>0&&first<0)first=(int)m;
   if(id()!=0){if(mapType!=0)KorTbt.answer(id(),mapType,0,12,t);KorTbt.road(id(),carType,carLink,tRoad,tLink,t);}}return first;}
 static String st()throws Exception{return "counts from "+fi("nearD")+(fb("city")?fb("cityOwn")?" city own":" city":"");}
 static void list(int nIcon,int nType,int nDist,String nRoad,int tIcon,int tType,int tDist,String tRoad){KorTbt.none();int f=KorTbt.ahead(1,nIcon,nType,0,0,0,nDist,nDist+"m",nRoad);if(f!=0&&tType>=0)KorTbt.ahead(2,tIcon,tType,0,0,0,tDist,tDist+"m",tRoad);}
 public static void main(String[] a)throws Exception{
  KorTbt.end(ctx);KorTbt.heading(10);int idx=3,f;
  System.out.println("-- the 550 m rule");
  f=run(idx+=3,13,800,1,0,1,0,0);ck("the road into the turn: road type 1, link type 0 (urban expressway, main carriageway): near picture from 550 m",fi("nearD")==550&&f<=550&&f>540&&fb("city")&&!fb("cityOwn"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,13,800,1,0,1,2,0);ck("link type 2: the same",fi("nearD")==550&&fb("city"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,13,800,1,0,1,5,0);ck("the road into the turn is a slip road of it (link type 5), the car still on the main carriageway: 350 m",fi("nearD")==350&&f<=350&&f>340&&!fb("city"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,13,800,1,0,1,3,0);ck("link type 3: 350 m",fi("nearD")==350&&!fb("city"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,13,800,1,0,5,0,0);ck("the road into the turn is an ordinary road (type 5), the car on the expressway: 350 m",fi("nearD")==350&&!fb("city"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,13,800,5,0,1,0,0);ck("the car on an ordinary road, the road into the turn the expressway: 550 m",fi("nearD")==550&&fb("city")&&!fb("cityOwn"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,13,800,1,0,-1,-1,0);ck("the road into the turn not known, the car on the main carriageway: 550 m by the car's own road",fi("nearD")==550&&fb("city")&&fb("cityOwn"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,13,800,1,3,-1,-1,0);ck("not known, the car on a slip road: 350 m",fi("nearD")==350&&!fb("city"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,13,800,2,0,2,0,0);ck("road type 2 (until 1.5.9.10: 550 m): 350 m, as the stock's table for it",fi("nearD")==350&&!fb("city"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,13,800,1,-1,1,-1,0);ck("road type 1 without a link type: 350 m",fi("nearD")==350&&!fb("city"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,13,800,-1,-1,-1,-1,0);ck("the map tells no road at all: 350 m",fi("nearD")==350&&!fb("city"),"from "+f+" m, "+st());
  // speed
  t+=20000;idx+=3;f=-1;for(double m=900;m>=300;m-=22){KorTbt.car(80,t+1000);int[] r=up(idx,13,(int)m,"r",1000);if(r[3]>0&&f<0)f=(int)m;if(id()!=0)KorTbt.road(id(),1,0,1,0,t);}
  ck("80 km/h on it: 626 m (the motorway table's 38 a step, not 20)",fi("nearD")==626&&KorTbt.grown(550,true,80)==626&&f<=626&&f>600,"from "+f+" m, "+st()+" grown(550, 60) "+KorTbt.grown(550,true,60));
  // an exit
  t+=20000;icon=66;f=run(idx+=3,23,1500,1,0,1,0,17);ck("a motorway exit (type 23, the map's 17) on the urban expressway: 550 m, not 1050 m",fi("nearD")==550&&f<=550&&f>540&&fb("city"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,23,1500,0,0,0,0,17);ck("the same on a motorway (road type 0): 1050 m",fi("nearD")==1050&&f<=1050&&f>1040&&!fb("city"),"from "+f+" m, "+st());
  t+=20000;f=run(idx+=3,23,1500,-1,-1,-1,-1,17);ck("the same, no road known: 1050 m as before",fi("nearD")==1050&&!fb("city"),"from "+f+" m, "+st());
  // a toll gate by its name: asked about the road from 1200 m
  t+=20000;icon=65;idx+=3;f=-1;int askedAt=0,askType=0;for(double m=1400;m>=300;m-=8.3){int[] q=KorTbt.turn(65,idx,3,0,0,0,(int)m,1,"","서가온TG",null,t+=1000);KorTbt.seen((int)m,"");ask=null;KorTbt.send(ctx);if(q[3]>0&&f<0)f=(int)m;if(id()!=0){if(askedAt==0){askedAt=(int)m;askType=ask.getIntExtra("type",-1);}KorTbt.road(id(),1,0,-1,-1,t);}}
  ck("a toll gate on an urban expressway: the road is asked about from 1200 m (type 63), 178 from 550 m by the car's own road",askedAt<=1200&&askedAt>1190&&askType==63&&fi("nearD")==550&&f<=550&&f>540&&fb("cityOwn")&&KorTbt.far==178,"asked from "+askedAt+" m type "+askType+", from "+f+" m, far "+KorTbt.far+", "+st());
  t+=20000;idx+=3;f=-1;for(double m=1400;m>=300;m-=8.3){int[] q=KorTbt.turn(65,idx,3,0,0,0,(int)m,1,"","서가온TG",null,t+=1000);KorTbt.seen((int)m,"");ask=null;KorTbt.send(ctx);if(q[3]>0&&f<0)f=(int)m;if(id()!=0)KorTbt.road(id(),0,0,-1,-1,t);}
  ck("a toll gate on a motorway: from 1050 m as before",fi("nearD")==1050&&f<=1050&&f>1040&&!fb("city"),"from "+f+" m, "+st());
  icon=70;
  // comes up inside 550 m
  t+=20000;idx+=3;for(double m=300;m>=40;m-=8.3){up(idx,2,(int)m,"q",1000);if(id()!=0)KorTbt.road(id(),1,0,1,0,t);}
  idx+=3;int[] r=up(idx,13,400,"r",1000);ck("a turn comes up 400 m ahead, the old turn's answers 1 s old (the car on the main carriageway): near picture at once, by the car's road",r[3]>0&&fi("nearD")==550&&fb("cityOwn"),"bar "+r[3]+" "+st());
  t+=20000;idx+=3;for(double m=300;m>=40;m-=8.3){up(idx,2,(int)m,"q",1000);if(id()!=0)KorTbt.road(id(),5,0,5,0,t);}
  idx+=3;r=up(idx,13,400,"r",1000);boolean none=r[3]==0;KorTbt.road(id(),5,0,1,0,t);r=up(idx,13,392,"r",1000);
  ck("the same, the car still on an ordinary road: none at 400 m; the map says the road into it is the expressway: from the next update, bar by 550 m",none&&r[3]==70&&fi("nearD")==550&&fb("city")&&!fb("cityOwn"),"first "+!none+" then bar "+r[3]+" "+st());
  // up by 350 m, the road is told later: counted again from 550 m (since 1.6.0001, the road into the turn whenever the map has told it)
  t+=20000;idx+=3;r=up(idx,13,300,"r",1000);int b0=r[3];KorTbt.road(id(),5,0,1,0,t);r=up(idx,13,292,"r",1000);
  ck("up at 300 m by 350 m before any answer, then the map says expressway: the bar counted again from 550 m",b0==80&&r[3]==50&&fi("nearD")==550&&fb("city"),"bar "+b0+" -> "+r[3]+" "+st());
  // ... unless the map makes an exit of it
  t+=20000;idx+=3;icon=66;r=up(idx,14,300,"r",1000);b0=r[3];KorTbt.road(id(),1,5,1,0,t);KorTbt.answer(id(),17,0,12,t);r=up(idx,14,292,"r",1000);
  ck("up at 300 m by 350 m, then the map says exit and expressway: counted anew from 550 m (until 1.5.9.10: 1050 m)",b0==80&&r[0]==17&&fi("nearD")==550&&r[3]==50,"bar "+b0+" -> display "+r[0]+" bar "+r[3]+" "+st());
  icon=70;
  // the answers run out
  t+=20000;idx+=3;up(idx,13,800,"r",1000);KorTbt.road(id(),1,0,1,0,t);r=up(idx,13,540,"r",6000);ck("the last answer is 6 s old: not used (none at 540 m)",r[3]==0,"bar "+r[3]);
  // asked ahead: the road into the next turn comes with the answer about it
  System.out.println("-- asked ahead");
  t+=20000;KorTbt.end(ctx);idx=3;int nid=0;
  int lastM=0;for(double m=300;m>=20;m-=8.3){up(idx,2,lastM=(int)m,"q",1000);list(66,14,400,"가람청사",-1,-1,0,"");if(id()!=0){KorTbt.road(id(),5,0,5,0,t);nid=ask.getIntExtra("nid",0);if(nid!=0)KorTbt.next(nid,46,12,0,1,0,t);}}
  ck("the next turn (keep right, 400 m after) is asked about",nid!=0,"nid "+nid);
  idx+=3;icon=66;r=up(idx,14,lastM,"가람청사",1000);boolean waits=r[3]==0;r=up(idx,14,395,"가람청사",1000);
  ck("it comes up 395 m ahead: 84 and its near picture at once, counted from 550 m (the road into it came with the answer ahead)",KorTbt.far==84&&r[0]==46&&r[3]==70&&fi("nearD")==550&&fb("city")&&!fb("cityOwn"),"far "+KorTbt.far+" display "+r[0]+" bar "+r[3]+" "+st());
  icon=70;
  System.out.println("-- the third row");
  t+=20000;KorTbt.end(ctx);idx=3;int tid=0;nid=0;
  r=up(idx,2,300,"q",1000);list(66,14,300,"가람청사",71,13,350,"나래교");r=up(idx,2,292,"q",1000);nid=ask.getIntExtra("nid",0);tid=ask.getIntExtra("tid",0);
  ck("next and third are plain forks within 1200 m: both are asked about",nid!=0&&tid!=0&&tid!=nid&&ask.getIntExtra("ttype",-1)==13&&ask.getIntExtra("tm",0)==350,"nid "+nid+" tid "+tid+" ttype "+ask.getIntExtra("ttype",-1)+" tm "+ask.getIntExtra("tm",0));
  KorTbt.third(tid+2,44,36,0,t);list(66,14,300,"가람청사",71,13,350,"나래교");ck("an answer to another question: the phone's picture stays",KorTbt.third==71,"third "+KorTbt.third);
  KorTbt.third(tid,44,36,0,t);list(66,14,300,"가람청사",71,13,350,"나래교");ck("the map: onto an overpass to the left -> the third row shows 88",KorTbt.third==88,"third "+KorTbt.third);
  KorTbt.next(nid,46,12,0,1,0,t);list(66,14,300,"가람청사",71,13,350,"나래교");r=up(idx,2,284,"q",1000);
  f=KorTbt.ahead(1,66,14,0,0,0,300,"300m","가람청사");ck("and the next row 84, both at once",f==84,"next "+f);
  KorTbt.third(tid,0,0,161,t+1);list(66,14,300,"가람청사",71,13,350,"나래교");ck("'way onto a motorway' for a keep left: not taken, 88 stays",KorTbt.third==88,"third "+KorTbt.third);
  // the turn ahead is passed: the third becomes the next
  for(double m=276;m>=20;m-=8.3){up(idx,2,lastM=(int)m,"q",1000);list(66,14,300,"가람청사",71,13,350,"나래교");if(id()!=0){KorTbt.next(ask.getIntExtra("nid",0),46,12,0,1,0,t);KorTbt.third(ask.getIntExtra("tid",0),44,36,0,t);}}
  idx+=3;icon=66;up(idx,14,lastM,"가람청사",1000);r=up(idx,14,290,"가람청사",1000);KorTbt.none();f=KorTbt.ahead(1,71,13,0,0,0,350,"350m","나래교");
  ck("the next turn comes up: what was the third is the next now and keeps its 88, before any answer about it as the next",f==88&&KorTbt.far==84,"next "+f+" far "+KorTbt.far);
  r=up(idx,14,282,"가람청사",6000);KorTbt.none();f=KorTbt.ahead(1,71,13,0,0,0,350,"350m","나래교");ck("6 s without an answer: the phone's picture again",f==71,"next "+f);
  // what is not asked
  t+=20000;KorTbt.end(ctx);idx=3;up(idx,2,300,"q",1000);list(66,14,500,"a",71,13,500,"b");up(idx,2,292,"q",1000);
  ck("292 + 500 + 500 m is more than 1200 m: the third is not asked about, the next is",ask.getIntExtra("nid",0)!=0&&ask.getIntExtra("tid",0)==0,"nid "+ask.getIntExtra("nid",0)+" tid "+ask.getIntExtra("tid",0));
  t+=20000;KorTbt.end(ctx);idx=3;up(idx,2,300,"q",1000);list(67,2,300,"a",71,13,350,"b");up(idx,2,292,"q",1000);int n2=ask.getIntExtra("nid",0);
  list(64,4,300,"a",71,13,350,"b");up(idx,2,284,"q",1000);
  ck("the next turn is one the map is not asked about (a U-turn): the third is not either",n2!=0&&ask.getIntExtra("nid",0)==0&&ask.getIntExtra("tid",0)==0,"right turn nid "+n2+"; U-turn nid "+ask.getIntExtra("nid",0)+" tid "+ask.getIntExtra("tid",0));
  t+=20000;KorTbt.end(ctx);idx=3;up(idx,2,300,"q",1000);list(66,14,300,"a",65,3,350,"서가온TG");up(idx,2,292,"q",1000);
  ck("the third is a toll gate by its name: not asked about, the toll picture stays",ask.getIntExtra("nid",0)!=0&&ask.getIntExtra("tid",0)==0&&KorTbt.third==178,"tid "+ask.getIntExtra("tid",0)+" third "+KorTbt.third);
  // a new guidance does not take the old answers
  t+=20000;KorTbt.end(ctx);idx=3;up(idx,2,300,"q",1000);list(66,14,300,"가람청사",71,13,350,"나래교");up(idx,2,292,"q",1000);KorTbt.third(ask.getIntExtra("tid",0),44,36,0,t);list(66,14,300,"가람청사",71,13,350,"나래교");int b4=KorTbt.third;
  KorTbt.end(ctx);t+=1000;up(idx,2,300,"q",1000);list(66,14,300,"가람청사",71,13,350,"나래교");
  ck("the guidance ends and another begins with the same turns 2 s later: the old answer is gone",b4==88&&KorTbt.third==71,"before "+b4+" after "+KorTbt.third);
  System.out.println("-- stopovers");
  t+=20000;KorTbt.end(ctx);idx=3;icon=112;
  // the first stopover: ahead from 300 m, the phone sends its list anew on the way (turn 0 for a moment, then the same turn), passed at 4 m
  r=up(idx,2,200,"q",1000);KorTbt.none();f=KorTbt.ahead(1,112,12,0,0,0,300,"300m","경유지 주변");int f2=KorTbt.ahead(2,112,12,0,0,0,500,"500m","경유지 주변");
  ck("two stopovers in the list's rows: 115 and 118",f==115&&f2==118,f+" "+f2);
  for(int m=40;m>=20;m-=10)up(idx,2,m,"q",1000);
  idx+=3;up(idx,12,20,"경유지 주변",1000);r=up(idx,12,280,"경유지 주변",1000);ck("the first stopover ahead: 115",KorTbt.far==115,"far "+KorTbt.far);
  KorTbt.none();f=KorTbt.ahead(1,70,1,0,0,0,200,"200m","a");f2=KorTbt.ahead(2,112,12,0,0,0,400,"400m","경유지 주변");ck("the next stopover in the third row while the first is ahead: 118",f2==118,"third "+f2);
  for(int m=250;m>=50;m-=50)up(idx,12,m,"경유지 주변",1000);
  int[] z=KorTbt.turn(70,0,1,0,0,0,50,1,"","b",null,t+=100);r=up(idx,12,50,"경유지 주변",100);ck("the list is sent anew (turn 0 for 0.1 s, then the stopover again at 50 m): still 115",KorTbt.far==115&&fi("stops")==0,"far "+KorTbt.far+" passed "+fi("stops"));
  up(idx,12,20,"경유지 주변",1000);up(idx,12,4,"경유지 주변",1000);
  idx+=3;icon=70;up(idx,1,4,"a",1000);r=up(idx,1,190,"a",1000);ck("the phone goes on to the next turn from 4 m: one stopover passed",fi("stops")==1&&KorTbt.far==70,"passed "+fi("stops")+" far "+KorTbt.far);
  KorTbt.none();f=KorTbt.ahead(1,112,12,0,0,0,400,"400m","경유지 주변");f2=KorTbt.ahead(2,112,12,0,0,0,900,"900m","도착지 주변");ck("the list: the second stopover 118, the destination 112",f==118&&f2==112,f+" "+f2);
  for(int m=150;m>=30;m-=40)up(idx,1,m,"a",1000);
  idx+=3;icon=112;up(idx,12,30,"경유지 주변",1000);r=up(idx,12,380,"경유지 주변",1000);ck("the second stopover ahead: 118",KorTbt.far==118,"far "+KorTbt.far);
  // the same turn under a new number on the way
  KorTbt.between(380);z=KorTbt.turn(112,idx+3,12,0,0,0,330,1,"","경유지 주변",null,t+=1000);idx+=3;ck("it gets a new number on the way (the same turn): not counted, still 118",fi("stops")==1&&KorTbt.far==118,"passed "+fi("stops")+" far "+KorTbt.far);
  // given up 200 m before it: the phone goes on to another turn
  up(idx,12,200,"경유지 주변",1000);idx+=3;icon=70;up(idx,1,200,"c",1000);r=up(idx,1,150,"c",1000);ck("the phone goes on to another turn 200 m before the stopover: not passed",fi("stops")==1,"passed "+fi("stops"));
  for(int m=100;m>=20;m-=40)up(idx,1,m,"c",1000);idx+=3;icon=112;up(idx,12,20,"경유지 주변",1000);r=up(idx,12,300,"경유지 주변",1000);ck("so the stopover after it is the second still: 118",KorTbt.far==118,"far "+KorTbt.far);
  for(int m=200;m>=10;m-=95)up(idx,12,m,"경유지 주변",1000);idx+=3;icon=70;up(idx,1,10,"d",1000);up(idx,1,400,"d",1000);idx+=3;icon=112;for(int m=40;m>=20;m-=10)up(idx-3,1,m,"d",1000);up(idx,12,20,"경유지 주변",1000);up(idx,12,300,"경유지 주변",1000);
  ck("passed; the third: 121",fi("stops")==2&&KorTbt.far==121,"passed "+fi("stops")+" far "+KorTbt.far);
  ck("the fourth 124, and a fifth and sixth keep it",KorTbt.stopFar(4)==124&&KorTbt.stopFar(5)==124&&KorTbt.stopFar(6)==124&&KorTbt.stopFar(1)==115&&KorTbt.stopFar(0)==115,KorTbt.stopFar(4)+" "+KorTbt.stopFar(5));
  // the guidance ends (a reroute of Naver Map's, or the trip's end): from the first again
  KorTbt.end(ctx);t+=4000;idx=3;up(idx,12,300,"경유지 주변",1000);r=up(idx,12,292,"경유지 주변",1000);ck("the guidance ends and another begins 5 s later: its stopover is the first again, 115",fi("stops")==0&&KorTbt.far==115,"passed "+fi("stops")+" far "+KorTbt.far);
  // a search in between (state 3) is no passing
  KorTbt.end(ctx);t+=20000;idx=3;up(idx,12,300,"경유지 주변",1000);up(idx,12,40,"경유지 주변",1000);KorTbt.turn(112,idx,12,0,0,0,40,3,"","경유지 주변",null,t+=1000);idx+=3;icon=70;up(idx,1,40,"e",1000);up(idx,1,300,"e",1000);
  ck("the phone looks for a route 40 m before the stopover and then names another turn: not passed",fi("stops")==0,"passed "+fi("stops"));
  System.out.println(bad==0?"V11 ok":"V11 WRONG "+bad);System.exit(bad==0?0:1);}
}
