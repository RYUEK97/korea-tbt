package epp;
import android.content.*;import java.lang.reflect.*;
/** 1.6.8, KorTbt alone with a clock of its own: approval items 31 (1.6.7's lane junction start undone), 28 (the phone's 100 m steps sent
 *  with the question: KorTbt.step / estimate; 1.6.9: asked from 3000 m, approval 36), 29 (the lanes as "진행차로") and 27 kept (from V167). One update a second, 20 m each: 72 km/h. */
public class V168{static int bad;static long t=9000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int id(){return ask==null?0:ask.getIntExtra("id",0);}
 static int x(String k){return ask==null?-99:ask.getIntExtra(k,-99);}
 static String s(int[] r){return r[0]+" "+r[1]+" "+r[2]+" "+r[3];}
 /** Naver's distance for a real one: 100 m steps (rounded) from 1 km up */
 static int naver(int real){return real>=1000?(real+50)/100*100:real;}
 static int[] up(int idx,int type,int rem,String road){t+=1000;KorTbt.seen(rem,rem+" m");KorTbt.between(0);KorTbt.trip(-1);
  int[] r=KorTbt.turn(70,idx,type,0,0,0,rem,1,"",road,null,t);ask=null;KorTbt.send(ctx);return r;}
 static String run(int idx,int type,String road,int troad,int tlink){int first=-1,fb=0,drops=0,ups=0,pb=0;
  for(int m=1400;m>=40;m-=20){int[] r=up(idx,type,m,road);
   if(id()!=0&&troad>-2)KorTbt.road(id(),2,1,troad,tlink,t);
   if(r[3]>0&&first<0){first=m;fb=r[3];}if(pb>0&&r[3]==0&&m>30)drops++;if(pb>0&&r[3]>pb)ups++;pb=r[3];}
  return "first "+fb+"@"+first+" drops "+drops+" ups "+ups;}
 public static void main(String[] a)throws Exception{
  KorTbt.end(ctx);KorTbt.heading(10);int idx=3;String w;
  System.out.println("-- 31: the lane junction start of 1.6.7 undone (as 1.6.6)");
  boolean gone=true;for(Method m:KorTbt.class.getDeclaredMethods())if(m.getName().equals("lane")||m.getName().equals("laneD"))gone=false;
  for(Field f:KorTbt.class.getDeclaredFields())if(f.getName().startsWith("lane")||f.getName().equals("nearLane"))gone=false;
  ck("KorTbt has no lane(), laneD(), lane* fields any more",gone,"");
  t+=20000;w=run(idx+=3,2,"가길",2,1);ck("right turn, road into it type 2: 350 m and what 72 km/h adds (382 m), as 1.6.6",w.equals("first 90@380 drops 0 ups 0"),w);
  t+=20000;w=run(idx+=3,1,"가길",5,1);ck("left turn, road type 5: 382 m (1.6.7 with a lane junction 300 m before: 270 m)",w.equals("first 90@380 drops 0 ups 0"),w);
  t+=20000;w=run(idx+=3,2,"가길",1,1);ck("road into the turn type 1 link 1 (urban expressway): 550 m and what the speed adds",w.matches("first 90@(580|600) drops 0 ups 0"),w);
  t+=20000;w=run(idx+=3,2,"가길",-2,0);ck("no road into the turn told: 382 m",w.equals("first 90@380 drops 0 ups 0"),w);
  System.out.println("-- 28: the phone's 100 m steps with the question (est, estv, step, chain)");
  // keep left (13), real distance from 1500 m by 20 m a second; Naver above 1 km in 100 m steps
  t+=20000;idx+=3;int chain=-1;String log="";boolean estOk=true,vOk=true,chainOk=true,stepUp=true;int lastStep=-1,firstEst=-1,firstAt=-1;
  for(int real=1500;real>=700;real-=20){up(idx,13,naver(real),"가 방면");if(id()==0)continue;
   int est=x("est"),v=x("estv"),st=x("step"),ch=x("chain");
   if(chain<0)chain=ch;else if(ch!=chain)chainOk=false;
   if(lastStep>=0&&st<lastStep)stepUp=false;lastStep=st;
   if(est>=0){if(firstEst<0){firstEst=est;firstAt=real;}
    // rough: the step's own estimate (the real distance at the step, within 8 m); exact: the distance itself
    if(naver(real)<1000&&est!=real)estOk=false;
    if(v!=2000)vOk=false;}
   log+=naver(real)+":"+est+"/"+st+"@"+v+" ";}
  ck("asked from 3000 m on (1.6.9, approval 36; 1.6.8: 1200 m), one chain for the turn",chain>0&&chainOk,"chain "+chain);
  ck("step numbers only go up",stepUp,log);
  ck("first estimate at the 1400 to 1300 step (1.6.9: asked from 3000 m, so two steps seen sooner; 1.6.8 1300 to 1200): real 1340 m there, estimate (1400+1300)/2 - 8 = 1342",firstEst==1342&&firstAt==1340,"est "+firstEst+" at real "+firstAt);
  ck("speed 2000 cm/s (72 km/h): from the time between two 100 m steps above 1 km, from the distances below",vOk,log);
  ck("below 1 km the estimate is the distance itself",estOk,log);
  // the estimate between steps stays the step's (KorTbt sends it with the step's age; MapRead counts on by the speed)
  t+=20000;idx+=3;String seen="";for(int real=1500;real>=1100;real-=20){up(idx,13,naver(real),"가 방면");if(id()!=0&&x("est")>=0)seen+=x("est")+" ";}
  ck("rough distances: the same estimate until the next step (1342, 1242, then 1142; 1.6.8 from 1242)",seen.trim().matches("(1342 )+(1242 )+(1142 ?)+"),seen);
  // a jump of 200 m (two steps at once): no estimate until two clean steps again
  t+=20000;idx+=3;seen="";int[] seq={1500,1400,1300,1200,1000,1000,1000,1000,1000};for(int i=0;i<seq.length;i++){up(idx,13,seq[i],"가 방면");if(id()!=0)seen+=seq[i]+":"+x("est")+" ";}
  ck("steps of 100 then 200 m: none after the 200 m one",seen.contains("1000:-1")&&!seen.contains("1000:9"),seen);
  // the same turn under a new number at 1000 m: the chain and the step count go on
  t+=20000;idx+=3;int ch1=-1,ch2=-1,s1=-1,s2=-1;for(int real=1500;real>=700;real-=20){int k=real>1000?idx:idx+1;t+=1000;int n=naver(real);KorTbt.seen(n,n+" m");KorTbt.between(real>1000?0:n);KorTbt.trip(-1);KorTbt.turn(70,k,13,0,0,0,n,1,"","가 방면",null,t);ask=null;KorTbt.send(ctx);
   if(id()==0)continue;if(real>1000){ch1=x("chain");s1=x("step");}else if(ch2<0){ch2=x("chain");s2=x("step");}}
  ck("same turn under a new number: same chain, steps go on",ch1>0&&ch1==ch2&&s2>=s1,"chain "+ch1+" -> "+ch2+", step "+s1+" -> "+s2);
  t+=20000;up(idx+=3,13,1200,"나 방면");int chN=x("chain");ck("another turn: a chain of its own, step 0, no estimate",chN!=ch2&&x("step")==0&&x("est")==-1,"chain "+chN+" step "+x("step")+" est "+x("est"));
  System.out.println("-- 29: the lanes as words");
  String lw=KorLanes.text(new int[]{1,2,2},3);ck("lanes 2 and 3 preferred: 진행차로 2,3차로",("\uc9c4\ud589\ucc28\ub85c 2,3\ucc28\ub85c").equals(lw),lw);
  System.out.println("-- 27: start the route (iAP2 11), as 1.6.7");
  t+=20000;up(idx+=3,2,500,"가길");int[] r=up(idx+=3,11,300,"");
  ck("type 11 in the middle of a guidance (a distance came): 8, no side streets, the heading 10, no bar; far 8; busy 2 (no distance)",s(r).equals("8 0 10 0")&&KorTbt.far==8&&KorTbt.busy==2,s(r)+" far "+KorTbt.far+" busy "+KorTbt.busy);
  ck("its frame values as they are (no 255 / 15)",KorTbt.frame(8,0)==0,""+KorTbt.frame(8,0));
  r=up(idx+=3,2,500,"가길");ck("the next turn after it as before (far picture, distance again)",KorTbt.busy==0&&r[3]==0,s(r)+" busy "+KorTbt.busy);
  Field h=KorTbt.class.getDeclaredField("heading");h.setAccessible(true);h.setInt(null,-1);
  r=up(idx+=3,11,300,"");ck("no heading yet: as until 1.6.6 (the DiPO table's picture, here 70 as given)",KorTbt.busy!=2,s(r)+" busy "+KorTbt.busy);
  KorTbt.heading(10);
  System.out.println(bad==0?"V168 ok":"V168 WRONG "+bad);System.exit(bad==0?0:1);
 }}
