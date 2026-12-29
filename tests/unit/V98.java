package epp;
import android.content.*;import com.hkmc.cluster.NavigationCluster;import java.lang.reflect.*;
/** 1.5.9.8: the new rules of KorTbt, with a clock of its own */
public class V98{static int lastM;static int bad;static long t=5000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int fi(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getInt(null);}
 static int[] up(int idx,int type,int rem,String road,int btw,long dt){t+=dt;KorTbt.seen(rem,rem+" m");KorTbt.between(btw);KorTbt.trip(-1);int[] r=KorTbt.turn(70,idx,type,0,0,0,rem,1,"",road,null,t);ask=null;KorTbt.send(ctx);return r;}
 static void list(int icon,int type,int dist,String road){KorTbt.none();KorTbt.ahead(1,icon,type,0,0,0,dist,dist+"m",road);}
 /** drives towards a turn at a speed: one distance a second */
 static int[] drive(int idx,int type,int from,int to,double kmh,String road,int nextIcon,int nextType,int nextDist,String nextRoad){int[] r=null;double m=from;while(m>=to){lastM=(int)m;r=up(idx,type,(int)m,road,0,1000);if(nextType>=0)list(nextIcon,nextType,nextDist,nextRoad);m-=kmh/3.6;}return r;}
 public static void main(String[] a)throws Exception{
  // ---- 1. the distance as the stock shows it
  int[][] w={{0,0},{1,1},{7,7},{8,8},{10,10},{11,11},{18,18},{19,19},{20,20},{299,299},{300,300},{349,300},{350,400},{449,400},{450,500},{949,900},{950,1000},{1049,1000},{1050,1100},{1949,1900},{9949,9900},{9950,10000},{99949,99900},{99950,100000},{100499,100000},{100500,101000}};
  int e=0;for(int[] x:w)if(KorTbt.shown(x[0])!=x[1]){e++;System.out.println("   shown("+x[0]+") = "+KorTbt.shown(x[0])+" not "+x[1]);}
  ck("distance as shown: the phone's metres below 300 m (255), the engine's rule from there",e==0,e+" wrong");
  // every metre: the unit, and what the cluster service makes of the float (ClusterService$NaviCluster.updateTBTInfo: whole part, tenths = (int)(x*10 % 10))
  e=0;for(int m=1;m<=120000;m++){int s=KorTbt.shown(m,2),u=KorTbt.unitOf(s,2);float f=u==0?s/1000f:s;int tenth=(int)((f*10f)%10f),whole=(int)f;
   if(m<300?s!=m:m<99950?s>m+50||s<m-50:s>m+500||s<m-500){e++;continue;}if(s<=0){e++;continue;}
   if(u==0){if(s<1000||whole!=s/1000||tenth!=s/100%10)e++;}else if(u!=2||s>=1000||whole!=s||tenth!=0)e++;}
  ck("every metre to 120 km: unit and the cluster's whole and tenths",e==0,e+" wrong");
  ck("miles, feet and yards are left alone",KorTbt.shown(417,1)==417&&KorTbt.shown(417,4)==417&&KorTbt.shown(417,3)==417&&KorTbt.unitOf(417,1)==1&&KorTbt.unitOf(2000,4)==4,"");
  KorTbt.shown(385,2);KorTbt.none();KorTbt.ahead(1,70,2,0,0,0,385,"385m","r");KorTbt.ahead(2,70,2,0,0,0,1650,"1.7km","r");int[] mo=KorTbt.more();
  ck("the next turns' distances in the HUD list: 385 m -> 400 m, 1650 m -> 1.7 km",mo[0]==0&&mo[2]==400&&mo[3]==1&&mo[4]==7&&mo[5]==1,java.util.Arrays.toString(mo));
  // ---- 2. the near picture by the speed
  ck("general road: 350 / 355 / 370 / 390 at 40 / 45 / 60 / 80 km/h",KorTbt.grown(350,false,40)==350&&KorTbt.grown(350,false,45)==355&&KorTbt.grown(350,false,60)==370&&KorTbt.grown(350,false,80)==390,KorTbt.grown(350,false,45)+" "+KorTbt.grown(350,false,60)+" "+KorTbt.grown(350,false,80));
  ck("motorway: 1050 / 1088 / 1126 / 1166 at 40 / 60 / 80 / 100 km/h",KorTbt.grown(1050,true,40)==1050&&KorTbt.grown(1050,true,60)==1088&&KorTbt.grown(1050,true,80)==1126&&KorTbt.grown(1050,true,100)==1166,KorTbt.grown(1050,true,60)+" "+KorTbt.grown(1050,true,80)+" "+KorTbt.grown(1050,true,100));
  ck("middle road: 550 / 570 / 590 at 40 / 60 / 80 km/h",KorTbt.grown(550,false,60)==570&&KorTbt.grown(550,false,80)==590,KorTbt.grown(550,false,60)+" "+KorTbt.grown(550,false,80));
  KorTbt.end(ctx);KorTbt.heading(10);
  double[] v={30,60,80,100};int[] want={350,370,390,415};int idx=3;
  for(int i=0;i<v.length;i++){idx+=3;double m=700;int first=-1,bar0=-1;while(m>=20){int[] r=up(idx,2,(int)m,"r",0,1000);if(r[3]>0&&first<0){first=(int)m;bar0=r[3];}if(first>0&&r[3]==0)ck("near picture stays",false,"lost at "+m);m-=v[i]/3.6;}
   int d=fi("nearD");ck("right turn at "+(int)v[i]+" km/h: near picture from "+want[i]+" m (one distance a second)",Math.abs(d-want[i])<=3&&first<=d&&first>d-v[i]/3.6-1,"from "+first+" m, bar counts from "+d+", speed "+fi("nearV"));}
  // the car stands: the speed falls, no near picture from afar
  idx+=3;for(double m=900;m>=500;m-=22)up(idx,2,(int)m,"r",0,1000);int[] r=null;for(int i=0;i<8;i++)r=up(idx,2,480,"r",0,1000);r=up(idx,2,395,"r",0,1000);
  ck("80 km/h, then the car stands for 8 s, then 395 m: still the far picture",r[3]==0,"bar "+r[3]+" speed "+KorTbt.speed(idx*64+2,t));
  // a jump of the phone's distance is no speed
  idx+=3;up(idx,2,2500,"r",0,1000);up(idx,2,2400,"r",0,300);r=up(idx,2,2300,"r",0,300);
  ck("distances in steps of 100 m: the first step of a turn is not used for a speed",KorTbt.speed(idx*64+2,t)<=140,"speed "+KorTbt.speed(idx*64+2,t));
  // ---- 3. a plain turn onto a motorway
  KorTbt.end(ctx);idx=30;r=drive(idx,2,640,600,36,"다솜순환로",-1,-1,0,"");int id=ask==null?0:ask.getIntExtra("id",0);
  ck("right turn within 650 m: the map is asked",id!=0&&ask.getIntExtra("type",0)==2,"id "+id);
  ck("no answer yet: the phone's far picture",KorTbt.far==70&&r[0]==70,"far "+KorTbt.far);
  KorTbt.enter(id,161,t);r=up(idx,2,590,"다솜순환로",0,1000);ck("the map says: way onto a motorway to the right -> far picture 161",KorTbt.far==161&&r[0]==161&&r[3]==0,"far "+KorTbt.far+" display "+r[0]);
  KorTbt.answer(id,13,0x802,12,t);KorTbt.enter(id,161,t);r=up(idx,2,340,"다솜순환로",0,1000);ck("within 350 m: the turn's own near picture, 161 stays for the HUD list",r[0]==13&&r[3]>0&&KorTbt.far==161,"display "+r[0]+" bar "+r[3]+" far "+KorTbt.far);
  r=up(idx,2,300,"다솜순환로",0,6000);ck("no such answer for more than 5 s: back to the phone's picture",KorTbt.far==70,"far "+KorTbt.far);
  KorTbt.enter(id,163,t);KorTbt.enter(id,0,t);r=up(idx,2,290,"다솜순환로",0,1000);ck("only 160 to 162 are taken",KorTbt.far==70,"far "+KorTbt.far);
  idx+=3;r=up(idx,14,600,"가람청사",300,1000);id=ask.getIntExtra("id",0);KorTbt.enter(id,161,t);r=up(idx,14,590,"가람청사",0,1000);ck("a keep right is no plain turn: its picture stays",KorTbt.far==66,"far "+KorTbt.far);
  // ---- 5. the turn after this one, asked ahead of time
  KorTbt.end(ctx);idx=60;list(71,13,772,"다솜순환로, 나래교");r=drive(idx,13,1150,1000,72,"해솔, 한결, 다솜순환로",71,13,772,"다솜순환로, 나래교");
  ck("1000 m + 772 m is more than 1200 m: the next turn is not asked about yet",ask!=null&&ask.getIntExtra("nid",0)==0,"nid "+(ask==null?-1:ask.getIntExtra("nid",0)));
  r=drive(idx,13,420,400,72,"해솔, 한결, 다솜순환로",71,13,772,"다솜순환로, 나래교");int nid=ask.getIntExtra("nid",0);
  ck("400 m + 772 m: asked with this turn's question",nid!=0&&nid%2==0&&ask.getIntExtra("ntype",0)==13&&ask.getIntExtra("nm",0)==772&&ask.getIntExtra("id",0)%2!=0,"nid "+nid+" ntype "+ask.getIntExtra("ntype",0)+" nm "+ask.getIntExtra("nm",0));
  int f0=KorTbt.ahead(1,71,13,0,0,0,772,"772m","다솜순환로, 나래교");ck("no answer yet: the list has the phone's picture of it",f0==71,"next "+f0);
  KorTbt.next(nid,46,36,0,-1,-1,t);f0=KorTbt.ahead(1,71,13,0,0,0,772,"772m","다솜순환로, 나래교");ck("the map: underpass to the left -> the HUD list's next picture 91",f0==91,"next "+f0);
  int f1=KorTbt.ahead(1,71,13,0,0,0,400,"400m","다솜순환로, 나래교");ck("another distance: not that turn",f1==71,"next "+f1);
  f1=KorTbt.ahead(1,71,13,0,0,0,772,"772m","다른 길");ck("another name: not that turn",f1==71,"next "+f1);
  KorTbt.next(nid+2,44,36,0,-1,-1,t);f0=KorTbt.ahead(1,71,13,0,0,0,772,"772m","다솜순환로, 나래교");ck("an answer to another question is not taken",f0==91,"next "+f0);
  // the turn comes up: first with the old turn's last metres, then its own distance
  r=drive(idx,13,60,10,72,"해솔, 한결, 다솜순환로",71,13,772,"다솜순환로, 나래교");KorTbt.next(nid,46,36,0,-1,-1,t);
  r=up(idx+3,13,lastM,"다솜순환로, 나래교",772,300);ck("the next turn comes up with the old turn's last metres: no near picture, distance stands in",r[3]==0&&KorTbt.fill>0,"bar "+r[3]+" fill "+KorTbt.fill);
  r=up(idx+3,13,765,"다솜순환로, 나래교",772,700);ck("its own distance: the map's answer from before is there at once (far 91)",KorTbt.far==91&&r[0]==91,"far "+KorTbt.far+" display "+r[0]);
  int id2=ask.getIntExtra("id",0);r=up(idx+3,13,745,"다솜순환로, 나래교",772,1000);r=up(idx+3,13,640,"다솜순환로, 나래교",772,5000);ck("no answer of its own for 5 s: 1.7.0 (approval 44) the far picture of the answer from before stays (until 1.6.9: it ran out, 71)",KorTbt.far==91,"far "+KorTbt.far);
  KorTbt.answer(id2,46,0,36,t);r=up(idx+3,13,620,"다솜순환로, 나래교",772,1000);ck("its own answer: 91 again",KorTbt.far==91,"far "+KorTbt.far);
  // two turns in a row with the same name and kind: the answer about the second is not the first's
  KorTbt.end(ctx);idx=90;list(70,2,101,"전시관");r=drive(idx,2,379,300,36,"전시관",70,2,101,"전시관");nid=ask.getIntExtra("nid",0);id=ask.getIntExtra("id",0);
  ck("right turn, then a right turn of the same name 101 m on: asked ahead",nid!=0&&ask.getIntExtra("ntype",0)==2,"nid "+nid);
  KorTbt.next(nid,0,0,161,-1,-1,t);r=up(idx,2,290,"전시관",0,1000);list(70,2,101,"전시관");ck("the answer is about the second: the first keeps its picture",KorTbt.far==70,"far "+KorTbt.far);
  f0=KorTbt.ahead(1,70,2,0,0,0,101,"101m","전시관");ck("the list's next picture: 161",f0==161,"next "+f0);
  r=up(idx+3,2,150,"전시관",379,1000);r=up(idx+3,2,140,"전시관",379,1000);ck("the first turn under a new number at 150 m: still not the second's answer",KorTbt.far==70,"far "+KorTbt.far);
  KorTbt.next(nid,0,0,161,-1,-1,t);r=drive(idx+3,2,60,8,36,"전시관",70,2,101,"전시관");KorTbt.next(ask.getIntExtra("nid",0),0,0,161,-1,-1,t);
  r=up(idx+6,2,lastM,"전시관",101,300);r=up(idx+6,2,96,"전시관",101,700);ck("the second comes up: now it is its answer (far 161, near picture of the turn)",KorTbt.far==161&&r[0]==13&&r[3]>0,"far "+KorTbt.far+" display "+r[0]);
  // what the phone's own words say comes first
  KorTbt.end(ctx);idx=120;list(71,13,300,"누리지하차도 옆길");r=drive(idx,2,500,480,36,"r",71,13,300,"누리지하차도 옆길");ck("the next turn's words name the road beside an underpass: not asked ahead",ask!=null&&ask.getIntExtra("nid",0)==0,"nid "+ask.getIntExtra("nid",0));
  list(112,12,300,"목적지");r=up(idx,2,470,"r",0,1000);ck("the next is the destination: not asked ahead",ask.getIntExtra("nid",0)==0,"");
  list(96,30,300,"회전교차로");r=up(idx,2,460,"r",0,1000);ck("the next is a roundabout exit: not asked ahead",ask.getIntExtra("nid",0)==0,"");
  KorTbt.end(ctx);
  System.out.println(bad==0?"V98 ok":"V98 PROBLEMS "+bad);System.exit(bad==0?0:1);}}
