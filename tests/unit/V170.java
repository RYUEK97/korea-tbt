package epp;
import android.content.*;import java.lang.reflect.*;import java.util.*;
/** 1.7.0, KorTbt and KorLanes alone with a clock of their own: approval items 43 (a late answer about the turn before is not taken; test 2 of
 *  approval 47), 44 (the answer from before about an underpass or overpass kept: the next row while it is the same turn, its far picture
 *  after the turn comes up until the map's own answer), 45 (the next turn that can be an underpass or overpass fork asked up to 3000 m),
 *  42 (a plain turn asked from 3000 m when the turn after it is a motorway's), 50 (the lanes as words again, road 4 s, lanes 2 s). */
public class V170{static int bad;static long t=9000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static void sb(Class<?> c,String n,boolean v)throws Exception{Field f=c.getDeclaredField(n);f.setAccessible(true);f.setBoolean(null,v);}
 static int icon=71,btw=0;static String desc="";
 static int[] up(int idx,int type,int rem,String road,long dt){t+=dt;KorTbt.seen(rem,rem+" m");KorTbt.between(btw);KorTbt.trip(-1);int[] r=KorTbt.turn(icon,idx,type,0,0,0,rem,1,desc,road,null,t);ask=null;KorTbt.send(ctx);return r;}
 static int id(){return ask==null?0:ask.getIntExtra("id",0);}
 static int x(String k){return ask==null?-99:ask.getIntExtra(k,-99);}
 /** the HUD list's next turn; its far picture as the list shows it */
 static int list(int nIcon,int nType,int nDist,String nRoad){KorTbt.none();return KorTbt.ahead(1,nIcon,nType,0,0,0,nDist,nDist+"m",nRoad);}
 /** a right turn (idx) from 300 m to 20 m, the next turn keep left 500 m on, answered ahead once (46 to the left: far 91) or each time */
 static int[] before(int idx,boolean each,long dt){int nid=0,last=0,old=0,row=0;boolean all=true;icon=70;
  for(double m=300;m>=20;m-=8.3){up(idx,2,last=(int)m,"q",dt);row=list(71,13,500,"나래교");if(nid!=0&&row!=91)all=false;
   if(id()!=0){old=id();KorTbt.road(id(),5,0,5,0,t);int n=ask.getIntExtra("nid",0);if(n!=0&&(nid==0||each)){nid=n;KorTbt.next(n,46,36,0,5,0,t);}}}
  return new int[]{nid,last,old,all?1:0};}
 public static void main(String[] a)throws Exception{
  KorTbt.end(ctx);KorTbt.heading(10);int idx;int[] r,b;String seen;

  System.out.println("-- 43 (47 test 2): a late answer about the turn before does not take the answer from before away");
  // K7 (가온역 keep right): the answer from before (84) put in, 0.05 s later the turn before's own late answer -> 66 for 27 s
  t+=20000;idx=11;b=before(idx,true,1000);
  ck("the next keep left was asked about ahead",b[0]!=0,"nid "+b[0]);
  idx+=3;icon=71;up(idx,13,b[1],"나래교",1000);up(idx,13,495,"나래교",1000);int f0=KorTbt.far,newId=id();
  KorTbt.answer(b[2],13,2065,12,t+50);r=up(idx,13,490,"나래교",50);
  ck("the turn's own distance: 91 from the answer from before; the turn before's late answer (a junction) 0.05 s later: 91 stays (1.6.9: 71)",f0==91&&KorTbt.far==91,"before "+f0+" after "+KorTbt.far);
  KorTbt.answer(newId,46,0,36,t);r=up(idx,13,480,"나래교",1000);
  ck("an answer about this turn is still taken",KorTbt.far==91&&newId!=0&&newId!=b[2],"far "+KorTbt.far+" id "+newId);
  KorTbt.end(ctx);

  System.out.println("-- 44 after the turn comes up: the answer from before's far picture until the map's own answer");
  // K7 (해솔·한결): 91 from before, the car's lookups failed for 40 s, the phone's 71 for 34 s
  t+=20000;idx=31;b=before(idx,true,1000);idx+=3;icon=71;up(idx,13,b[1],"나래교",1000);
  seen="";boolean all=true,near46=false;int at=-1;
  for(int m=495;m>=200;m-=8){r=up(idx,13,m,"나래교",1000);if(r[3]==0&&KorTbt.far!=91){all=false;if(at<0)at=m;}if(r[3]>0&&r[0]==46&&m<480)near46=true;}
  ck("37 s without an answer of the map's own: far 91 all the way (1.6.9: the phone's 71 after 5 s)",all,"71 from "+at);
  ck("the near picture 46 only from the map's own answer: not after the answer from before ran out (5 s)",!near46,"46 "+near46);
  KorTbt.answer(id(),46,0,36,t);r=up(idx,13,190,"나래교",1000);
  ck("the map's own answer (46): the near picture 46",r[0]==46,"near "+r[0]+" bar "+r[3]);
  KorTbt.end(ctx);
  t+=20000;idx=51;b=before(idx,true,1000);idx+=3;icon=71;up(idx,13,b[1],"나래교",1000);up(idx,13,495,"나래교",1000);
  for(int m=490;m>=440;m-=8)up(idx,13,m,"나래교",1000);int fk=KorTbt.far;
  KorTbt.answer(id(),13,2065,12,t);for(int m=430;m>=400;m-=8)up(idx,13,m,"나래교",1000);
  ck("the map's own answer is a plain fork (no underpass): the phone's 71 from then on",fk==91&&KorTbt.far==71,"before "+fk+" after "+KorTbt.far);
  KorTbt.end(ctx);
  t+=20000;idx=71;b=before(idx,true,1000);idx+=3;icon=71;up(idx,13,b[1],"나래교",1000);up(idx,13,495,"나래교",1000);
  for(int m=490;m>=440;m-=8)up(idx,13,m,"나래교",1000);fk=KorTbt.far;icon=70;up(idx+3,2,300,"라길",1000);
  ck("the turn ends (another turn comes up): not kept",fk==91&&KorTbt.far!=91,"before "+fk+" after "+KorTbt.far);
  KorTbt.end(ctx);

  System.out.println("-- 44 before the turn comes up: kept while the HUD list's next row is the same turn");
  t+=20000;idx=91;b=before(idx,false,2000);
  ck("answered once, 70 s on the turn before: the next row's 91 all the time (1.6.9: 71 after 5 s)",b[3]==1,"all "+b[3]);
  idx+=3;icon=71;up(idx,13,b[1],"나래교",1000);int ff=KorTbt.far;up(idx,13,495,"나래교",1000);
  ck("the turn comes up 70 s after the answer: 91 in the fill and with its own distance",ff==91&&KorTbt.far==91,"fill "+ff+" own "+KorTbt.far);
  KorTbt.end(ctx);
  t+=20000;idx=111;int nid=0,row0=0,row1=0,row2=0;icon=70;
  for(double m=300;m>=150;m-=8.3){up(idx,2,(int)m,"q",1000);row0=list(71,13,500,"나래교");if(id()!=0){int n=ask.getIntExtra("nid",0);if(n!=0&&nid==0){nid=n;KorTbt.next(n,46,36,0,5,0,t);}}}
  up(idx,2,140,"q",1000);row1=list(71,13,520,"나래교");for(int m=130;m>=60;m-=10){up(idx,2,m,"q",1000);row2=list(71,13,500,"나래교");}
  ck("the next row changes (520 m): not that turn any more; back to 500 m after 9 s: not kept",row0==91&&row1==71&&row2==71,row0+" "+row1+" "+row2);
  KorTbt.end(ctx);

  System.out.println("-- 45: the next turn that can be an underpass or overpass fork asked up to 3000 m (1.7.1, approval 56: 5000 m)");
  // K7 (가온국제공항): the next keep left 1,900 m on, the phone's 71 for 2.8 s
  int[][] cases={{13,1900,1},{13,2900,1},{13,3100,1},{13,4900,1},{13,5100,0},{14,2500,1},{3,2000,1},{2,1900,0},{22,1900,0}};
  for(int[] c:cases){t+=20000;KorTbt.end(ctx);idx+=3;int nAt=-1;icon=70;
   for(int m=400;m>=20;m-=10){up(idx,2,m,"q",1000);list(c[0]==2?70:71,c[0],c[1],"해솔");if(id()!=0&&ask.getIntExtra("nid",0)!=0&&nAt<0)nAt=m;}
   ck("next type "+c[0]+" "+c[1]+" m on: "+(c[2]==1?"asked from 200 m":"not asked"),c[2]==1?nAt==200:nAt<0,"from "+nAt);}
  KorTbt.end(ctx);

  System.out.println("-- 42: a plain turn asked from 5000 m when the turn after it is a motorway's (1.7.1.1, approval 63; until 1.7.1 3000 m)");
  Object[][] nx={{52,"가나고속도로",1,"a motorway fork (52)"},{2,"아라도시고속도로",1,"a road named 도시고속"},{2,"가나다라고속국도",1,"a road named 고속국도"},{3,"서가온TG",1,"a toll gate (178)"},
   {23,"",1,"a motorway exit (23)"},{2,"가길",0,"a plain right turn"},{13,"나래교",0,"a keep left"}};
  for(Object[] n:nx){t+=20000;KorTbt.end(ctx);idx+=3;icon=70;
   up(idx,2,2000,"라길",1000);list((Integer)n[0]==3?71:70,(Integer)n[0],800,(String)n[1]);r=up(idx,2,1990,"라길",1000);int id0=id(),lim=x("limit");list((Integer)n[0]==3?71:70,(Integer)n[0],800,(String)n[1]);
   for(int m=1980;m>=640;m-=20){up(idx,2,m,"라길",1000);list((Integer)n[0]==3?71:70,(Integer)n[0],800,(String)n[1]);}
   int id1=id(),lim1=x("limit");
   boolean ok=(Integer)n[2]==1?id0!=0&&lim==5000&&id1!=0&&lim1==650:id0==0&&id1!=0&&lim1==650;
   ck("right turn at 1990 m, the next "+n[3]+": "+((Integer)n[2]==1?"asked, limit 5000; at 640 m limit 650 as before":"not asked; at 640 m asked, limit 650 as before"),ok,"1990 m: id "+(id0!=0)+" limit "+lim+", 640 m: id "+(id1!=0)+" limit "+lim1);}
  KorTbt.end(ctx);

  System.out.println("-- 50: the lanes' words again, road 4 s then lanes 2 s (39 reversed)");
  Field tf=KorLanes.class.getDeclaredField("TEXT");tf.setAccessible(true);@SuppressWarnings("unchecked") HashMap<Integer,String> text=(HashMap<Integer,String>)tf.get(null);
  sb(KorTbt.class,"blank",false);sb(KorTbt.class,"away",false);sb(KorTbt.class,"on",true);text.put(7,"\uc9c4\ud589\ucc28\ub85c 2,3\ucc28\ub85c");KorLanes.now(true,7);
  long n0=50000000;seen="";for(int i=0;i<13;i++){String s=KorLanes.say("가길",n0+i*1000L);seen+=s.equals("가길")?"N":"L";}
  ck("one update a second: road 4, lanes 3, again (1.7.1, approval 51; 1.7.0: 4 and 2, 1.6.8: 5 and 5)",seen.equals("NNNNLLLNNNNLL"),seen);
  KorLanes.now(false,-1);text.clear();KorTbt.end(ctx);
  t+=20000;idx=771;seen="";boolean words=false;icon=70;
  for(int m=600;m>=100;m-=20){t+=1000;KorTbt.seen(m,m+" m");KorTbt.between(0);KorTbt.trip(-1);
   KorLanes.begin();KorLanes.one(0,new int[]{0},null);KorLanes.one(2,new int[]{90},new int[]{90});KorLanes.one(2,new int[]{90},new int[]{90});KorLanes.end(9);
   KorTbt.turn(70,idx,2,0,0,0,m,1,"","가길",null,t);ask=null;KorTbt.send(ctx);KorTbt.junction(null,true,9);
   String n=KorLanes.say("가길",t);if(n!=null&&n.equals("\uc6b0\ud68c\uc804 2,3\ucc28\ub85c"))words=true;}
  ck("lanes 2,3 marked to the right, 25 s with the near picture of a right turn (2): '우회전 2,3차로' shows in turn with 가길 (1.7.1, approval 52; 1.7.0 '진행차로 2,3차로', 1.6.9 never)",words,"words "+words);
  KorTbt.end(ctx);
  System.out.println(bad==0?"V170 ok":"V170 WRONG "+bad);System.exit(bad==0?0:1);}
}
