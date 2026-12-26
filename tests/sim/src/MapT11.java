package epp;import android.content.*;import java.util.*;
/** 1.5.9.11, the map's side through the package's own classes: the road into the turn (road type, link type) and the third turn */
public class MapT11{static int bad,idx=0;static double car;static Intent lastAnswer;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static Context c=new Context(){@Override public void sendBroadcast(Intent i){if(i.action.equals("epp.tbt.MAP")){ask=i;return;}if(i.action.equals("epp.tbt.MAPR"))lastAnswer=i;BroadcastReceiver b=all.get(i.action);if(b!=null)b.onReceive(this,i);}};
 static Intent ask;static com.hkmc.cluster.NavigationCluster CL=new com.hkmc.cluster.NavigationCluster();
 static void at(double s){car=s;for(MapLib.L l:MapLib.R){double[] a=MapLib.N.get(l.a),b=MapLib.N.get(l.b);if(l.a.startsWith("m")&&l.b.startsWith("m")&&a[1]<=s&&b[1]>s){MapLib.at=l.id;MapLib.dir=1;MapLib.along=s-a[1];}}
  Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",Sim.lat(s)).putExtra(X+"LON",127.0);g.putExtra(X+"HEADING",0);MapRead.position(g);}
 static int fi(String n)throws Exception{return (Integer)Sim.get(n);}
 static boolean fb(String n)throws Exception{return (Boolean)Sim.get(n);}
 static int junction=0,exit=0;static String desc="";static long gap=420;
 /** one update of the phone at rem metres before the turn at north 0, with the list's next and third turns (type -1: none); the map answers as in the app (MapRead.onAsk's checks) */
 static int[] frame(int icon,int type,int rem,String road,int nIcon,int nType,int nDist,String nRoad,int tIcon,int tType,int tDist,String tRoad)throws Exception{at(-rem);ask=null;lastAnswer=null;KorTbt.seen(rem,rem+" m");KorTbt.between(0);KorTbt.trip(-1);
  int[] r=KorTbt.turn(icon,idx,type,0,junction,exit,rem,1,desc,road,null);KorTbt.send(c);KorTbt.junction(CL,false,-1);
  if(KorTbt.far>=64){KorTbt.none();if(nType>=0){int f=KorTbt.ahead(1,nIcon,nType,0,0,0,nDist,nDist+"m",nRoad);if(f!=0&&tType>=0)KorTbt.ahead(2,tIcon,tType,0,0,0,tDist,tDist+"m",tRoad);}}
  if(ask!=null)Sim.ask(ask);
  Thread.sleep(gap);return r;}
 static int[] frame(int icon,int type,int rem,String road)throws Exception{return frame(icon,type,rem,road,-1,-1,0,"",-1,-1,0,"");}
 static void clear()throws Exception{Sim.wipe();java.lang.reflect.Field kf=MapRead.class.getDeclaredField("KINDS");kf.setAccessible(true);((Map)kf.get(null)).clear();MapLib.CODE.clear();MapLib.N.clear();MapLib.R.clear();MapLib.PICS.clear();MapLib.KINDS.clear();MapLib.KIND=5;MapLib.LINK=0;MapLib.PIC=new long[]{-43,0,0,0,3};MapLib.node("m0",0,-3000);}
 static int x(String k){return lastAnswer==null?-99:lastAnswer.getIntExtra(k,-98);}
 /** a fork by the stock's code at north 0: the car's road ends 450 m before it (ma), the road into the fork runs from there */
 static MapLib.L[] forkWorld()throws Exception{clear();MapLib.node("ma",0,-450);MapLib.node("m1",0,0);MapLib.node("L",-73,291);MapLib.node("Q",62,293);MapLib.node("s",150,-450);
  MapLib.L far=MapLib.road("m0","ma"),in=MapLib.road("ma","m1");MapLib.road("ma","s");MapLib.L x=MapLib.road("m1","L"),y=MapLib.road("m1","Q");MapLib.code(in,x,1,1);MapLib.code(in,y,3,12);return new MapLib.L[]{far,in,x,y};}
 /** towards the fork from 800 m in steps of 20 m: the first distance with the near picture */
 static int approach(int icon,int type,String road)throws Exception{return approach(icon,type,road,800);}
 static int approach(int icon,int type,String road,int start)throws Exception{int first=-1;for(int m=start;m>=60;m-=20){int[] r=frame(icon,type,m,road);if(r[3]>0&&first<0)first=m;}return first;}
 /** the sim drives fast: the distance the stock's rule gives for base at the speed the picture came up with */
 static boolean from(int base,boolean table,int f)throws Exception{int d=KorTbt.grown(base,table,fi("nearV"));return fi("nearD")==d&&f<=d&&f>d-25;}
 /** the answers about the road the car was on run out (5 s): the next case starts without them */
 static void rest()throws Exception{KorTbt.end(c);Thread.sleep(5300);}
 static String st()throws Exception{return "counts from "+fi("nearD")+(fb("city")?fb("cityOwn")?" city own":" city":"")+", answer road "+x("road")+" link "+x("link")+" into "+x("troad")+"/"+x("tlink");}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",c);KorTbt.heading(0);gap=Long.getLong("gap",420);
  System.out.println("code from "+KorTbt.class.getProtectionDomain().getCodeSource().getLocation().getPath());int f;MapLib.L[] w;
  System.out.println("-- the road into the turn");
  w=forkWorld();MapLib.KIND=1;idx=3;f=approach(71,13,"다솜순환로");
  ck("K1 an underpass fork on an urban expressway (all roads type 1, link 0): 91, near picture from 550 m",KorTbt.far==91&&from(550,true,f)&&fb("city")&&!fb("cityOwn")&&x("troad")==1&&x("tlink")==0&&x("link")==0,"from "+f+" m, far "+KorTbt.far+", "+st());
  rest();w=forkWorld();MapLib.kind(w[1],1,0);idx=6;f=approach(71,13,"다솜순환로");
  ck("K2 the car on an ordinary road (type 5) until 450 m before it, the road into the fork the expressway: from 550 m by the road into it",from(550,true,f)&&fb("city")&&!fb("cityOwn"),"from "+f+" m, "+st());
  rest();w=forkWorld();MapLib.KIND=1;MapLib.kind(w[1],1,5);idx=9;f=approach(71,13,"다솜순환로");
  ck("K3 the car on the main carriageway, the road into the fork a slip road (link 5): 350 m",from(350,false,f)&&!fb("city")&&x("tlink")==5,"from "+f+" m, "+st());
  rest();w=forkWorld();MapLib.KIND=1;MapLib.kind(w[1],5,0);idx=12;f=approach(71,13,"다솜순환로");
  ck("K4 the car on the expressway, the road into the fork an ordinary road: 350 m",from(350,false,f)&&!fb("city"),"from "+f+" m, "+st());
  rest();w=forkWorld();MapLib.KIND=0;idx=15;f=approach(71,13,"다솜순환로",1400);
  ck("K5 a motorway (type 0), no exit: from 1050 m by the road into it, as the stock (approval 3)",from(1050,true,f)&&!fb("city"),"from "+f+" m, "+st());
  // an exit by the code
  rest();clear();MapLib.node("ma",0,-900);MapLib.node("m1",0,0);MapLib.node("L",0,600);MapLib.node("Q",73,291);MapLib.road("m0","ma");MapLib.L in=MapLib.road("ma","m1");MapLib.road("m1","L");MapLib.ecode(in,MapLib.road("m1","Q"),2,11);MapLib.KIND=1;
  idx=18;f=-1;for(int m=1190;m>=60;m-=20){int[] r=frame(66,14,m,"북가온IC");if(r[3]>0&&f<0)f=m;}
  ck("K6 an exit to the right by the stock's code on an urban expressway: 164 / 17 from 550 m (until 1.5.9.10: 1050 m)",KorTbt.far==164&&from(550,true,f)&&fb("city"),"from "+f+" m, far "+KorTbt.far+", "+st());
  rest();clear();MapLib.node("ma",0,-900);MapLib.node("m1",0,0);MapLib.node("L",0,600);MapLib.node("Q",73,291);MapLib.road("m0","ma");in=MapLib.road("ma","m1");MapLib.road("m1","L");MapLib.ecode(in,MapLib.road("m1","Q"),3,11);MapLib.KIND=0;
  idx=21;f=-1;for(int m=1190;m>=60;m-=20){int[] r=frame(66,14,m,"북가온IC");if(r[3]>0&&f<0)f=m;}
  ck("K7 the same on a motorway: from 1050 m",KorTbt.far==164&&fi("nearD")==KorTbt.grown(1050,true,fi("nearV"))&&f>=1100&&!fb("city"),"from "+f+" m, far "+KorTbt.far+", "+st());
  // turns that had no walk of their own
  rest();clear();MapLib.node("ma",0,-450);MapLib.node("m1",0,0);MapLib.node("e",200,0);MapLib.node("w",-200,0);MapLib.node("m2",0,400);MapLib.node("s",150,-450);MapLib.road("m0","ma");in=MapLib.road("ma","m1");MapLib.road("ma","s");MapLib.road("m1","e");MapLib.road("m1","w");MapLib.road("m1","m2");MapLib.kind(in,1,0);
  idx=24;MapLib.calls=0;f=-1;for(int m=640;m>=60;m-=20){int[] r=frame(64,4,m,"유턴");if(r[3]>0&&f<0)f=m;}int calls=MapLib.calls;
  ck("K8 a U-turn (the map is asked about the road only), the car on an ordinary road, the road into the turn the expressway: found by a walk of its own, from 550 m (asked from 650 m only)",fi("nearD")==KorTbt.grown(550,true,fi("nearV"))&&f>=600&&fb("city")&&!fb("cityOwn")&&x("troad")==1,"from "+f+" m, "+st()+", engine calls "+calls+" in 30 lookups");
  rest();idx=27;f=-1;for(int m=640;m>=60;m-=20){int[] r=frame(71,1,m,"좌회전");if(r[3]>0&&f<0)f=m;}
  ck("K9 a left turn there (junction lookup, then the walk for the way onto a motorway): from 550 m",fi("nearD")==KorTbt.grown(550,true,fi("nearV"))&&f>=600&&fb("city")&&!fb("cityOwn")&&x("troad")==1,"from "+f+" m, "+st());
  rest();MapLib.kind(in,5,0);Sim.wipe();{java.lang.reflect.Field kf=MapRead.class.getDeclaredField("KINDS");kf.setAccessible(true);((Map)kf.get(null)).clear();}idx=30;f=-1;for(int m=640;m>=60;m-=20){int[] r=frame(71,1,m,"좌회전");if(r[3]>0&&f<0)f=m;}
  ck("K10 the same crossroads, all ordinary roads: 350 m",from(350,false,f)&&!fb("city")&&x("troad")==5,"from "+f+" m, "+st());
  // roundabout
  rest();clear();MapLib.node("ma",0,-450);MapLib.node("m1",0,0);MapLib.node("e1",20,20);MapLib.node("n1",0,40);MapLib.node("w1",-20,20);MapLib.node("E",150,20);MapLib.node("NN",0,200);MapLib.node("WW",-150,20);
  MapLib.road("m0","ma");in=MapLib.road("ma","m1");MapLib.road("m1","e1");MapLib.road("e1","n1");MapLib.road("n1","w1");MapLib.road("w1","m1");MapLib.road("e1","E");MapLib.road("n1","NN");MapLib.road("w1","WW");MapLib.kind(in,8,0);MapLib.KIND=9;
  junction=1;exit=-90;desc="회전교차로";idx=33;for(int m=640;m>=200;m-=20)frame(96,30,m,"");junction=0;exit=0;desc="";
  ck("K11 a roundabout (no walk by the fork code): the road into it is told too (type 8, link 0)",x("troad")==8&&x("tlink")==0,st());
  System.out.println("-- the third turn");
  // A: underpass fork at 0, left branch; B 310 m on: overpass fork, left; C 286 m after B on its left branch: beside an underpass, left
  rest();clear();MapLib.node("m1",0,0);MapLib.L in0=MapLib.road("m0","m1");MapLib.node("m2",0,400);MapLib.node("L",-80,300);MapLib.node("LA",-200,560);MapLib.node("LB",-40,600);MapLib.L m12=MapLib.road("m1","m2"),l=MapLib.road("m1","L");MapLib.code(in0,l,1,1);MapLib.code(in0,m12,3,12);
  MapLib.L la=MapLib.road("L","LA"),lb=MapLib.road("L","LB");MapLib.code(l,la,2,1);MapLib.code(l,lb,4,12);
  MapLib.node("CA",-380,700);MapLib.node("CB",-220,860);MapLib.L ca=MapLib.road("LA","CA"),cb=MapLib.road("LA","CB");MapLib.code(la,ca,3,9);MapLib.code(la,cb,1,18);
  int d1=(int)Math.hypot(80,300),d2=(int)Math.hypot(120,260);
  idx=40;String nseq="",tseq="";int nprev=-1,tprev=-1,tidSeen=0;for(int m=800;m>=40;m-=20){frame(71,13,m,"다솜순환로",71,13,d1,"나래교",71,13,d2,"가람청사");
   if(KorTbt.far>=64){int nf=KorTbt.ahead(1,71,13,0,0,0,d1,d1+"m","나래교");if(nf!=nprev){nseq+=" "+m+"m:next"+nf;nprev=nf;}if(KorTbt.third!=tprev){tseq+=" "+m+"m:third"+KorTbt.third;tprev=KorTbt.third;}}if(ask!=null&&ask.getIntExtra("tid",0)!=0&&tidSeen==0)tidSeen=m;}
  ck("T1 three forks by the stock's codes ("+d1+" m and "+d2+" m apart): the next row 88 as before",KorTbt.far==91&&nseq.contains("next88"),"far "+KorTbt.far+" |"+nseq);
  ck("T1 the third row: 85 (beside an underpass, to the left) once all three are within 1200 m, and to the end",tseq.contains("third85")&&tseq.endsWith("third85")&&tseq.startsWith(" 800m:third71")&&tidSeen==600,tseq.trim()+", third asked from "+tidSeen+" m");
  ck("T1 the answer carried it",x("tid")!=0&&x("ttype")==45&&x("tdir")==36,"tid "+x("tid")+" ttype "+x("ttype")+" tdir "+x("tdir"));
  // the car takes the first fork: on its left branch, the overpass fork ahead, the third is the next now
  // the map does not have the next turn: the third is not looked up
  rest();clear();MapLib.node("m1",0,0);in0=MapLib.road("m0","m1");MapLib.node("m2",0,400);MapLib.node("L",-80,300);MapLib.node("LA",-200,560);MapLib.node("LB",-40,600);m12=MapLib.road("m1","m2");l=MapLib.road("m1","L");MapLib.code(in0,l,1,1);MapLib.code(in0,m12,3,12);
  la=MapLib.road("L","LA");lb=MapLib.road("L","LB");
  MapLib.node("CA",-380,700);MapLib.node("CB",-220,860);ca=MapLib.road("LA","CA");cb=MapLib.road("LA","CB");MapLib.code(la,ca,3,9);MapLib.code(la,cb,1,18);
  idx=43;tseq="";tprev=-1;nseq="";nprev=-1;for(int m=600;m>=40;m-=20){frame(71,13,m,"다솜순환로",71,13,d1,"나래교",71,13,d2,"가람청사");if(KorTbt.far>=64&&KorTbt.third!=tprev){tseq+=" "+m+"m:third"+KorTbt.third;tprev=KorTbt.third;}}
  ck("T2 the middle fork has no code (the map does not have the next turn): the third stays the phone's, though it is asked about",tseq.equals(" 600m:third71")&&x("tid")!=0&&x("ttype")==0,tseq.trim()+", tid "+x("tid")+" ttype "+x("ttype"));
  System.out.println(bad==0?"MapT11 ok":"MapT11 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
