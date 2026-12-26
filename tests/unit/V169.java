package epp;
import android.content.*;import java.lang.reflect.*;import java.util.*;
/** 1.6.9, KorTbt and KorLanes alone with a clock of their own: approval items 33 and 38 (the map's underpass or overpass picture carried over
 *  a same-turn renumber stands until a real answer for the new number or the turn's end, others ANSWER_MS; 1.7.4.1, approval 86: a plain junction's shape too), 39 (no lane words, replaces 34; reversed in 1.7.0 by 50, see V170), 35 (the map's answer from
 *  before also while the old turn's distance stands in), 36 (a fork that can be an underpass or overpass asked from 3000 m), 37 (the
 *  next turn asked when this one is within 200 m and the next alone within 1200 m). */
public class V169{static int bad;static long t=9000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int fi(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getInt(null);}
 static boolean fb(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getBoolean(null);}
 static void sb(Class<?> c,String n,boolean v)throws Exception{Field f=c.getDeclaredField(n);f.setAccessible(true);f.setBoolean(null,v);}
 static int icon=71,btw=0;static String desc="";
 static int[] up(int idx,int type,int rem,String road,long dt){t+=dt;KorTbt.seen(rem,rem+" m");KorTbt.between(btw);KorTbt.trip(-1);int[] r=KorTbt.turn(icon,idx,type,0,0,0,rem,1,desc,road,null,t);ask=null;KorTbt.send(ctx);return r;}
 static int id(){return ask==null?0:ask.getIntExtra("id",0);}
 static int x(String k){return ask==null?-99:ask.getIntExtra(k,-99);}
 static void list(int nIcon,int nType,int nDist,String nRoad){KorTbt.none();KorTbt.ahead(1,nIcon,nType,0,0,0,nDist,nDist+"m",nRoad);}
 public static void main(String[] a)throws Exception{
  KorTbt.end(ctx);KorTbt.heading(10);int idx=3;int[] r;String seen;
  System.out.println("-- 33: the map's answer carried over a same-turn renumber");
  // K7 (서가온IC keep left): the map's 46 to the left (into the underpass, far 91), renumbered at 238 m, then no real answer
  desc="서가온IC, 가온국제사격장";btw=1500;
  for(int m=1100;m>=250;m-=12){up(idx,13,m,"아라대로",1000);if(id()!=0){KorTbt.answer(id(),46,0,36,t);KorTbt.road(id(),5,0,5,0,t);}}
  r=up(idx,13,250,"아라대로",1000);int d0=r[0],f0=KorTbt.far;
  btw=1200;r=up(idx+3,13,238,"아라대로",300);int newId=id();
  ck("renumbered at 238 m (the same turn): 46 and 91 stay at once",d0==46&&f0==91&&r[0]==46&&KorTbt.far==91&&r[3]>0,"before "+d0+"/"+f0+" after "+r[0]+"/"+KorTbt.far+" bar "+r[3]);
  seen="";boolean all=true;int at13=-1;
  for(int m=226;m>=40;m-=12){r=up(idx+3,13,m,"아라대로",1000);if(id()!=0)KorTbt.big(id(),0,0);seen+=r[0]+" ";if(r[0]!=46||KorTbt.far!=91){all=false;if(at13<0)at13=m;}}
  ck("no real answer for the new number for 16 s (lookups 'no fork', big 0): 46 and 91 to the end (1.6.8: 13 from 143 m)",all,"from "+(at13<0?"-":at13+" m")+": "+seen.trim().substring(Math.max(0,seen.trim().length()-60)));
  // a real answer for the new number takes over
  t+=20000;KorTbt.end(ctx);idx=21;btw=1500;
  for(int m=1100;m>=250;m-=12){up(idx,13,m,"아라대로",1000);if(id()!=0){KorTbt.answer(id(),46,0,36,t);KorTbt.road(id(),5,0,5,0,t);}}
  btw=1200;up(idx+3,13,238,"아라대로",300);for(int m=226;m>=190;m-=12)up(idx+3,13,m,"아라대로",1000);
  KorTbt.answer(id(),45,0,36,t);r=up(idx+3,13,178,"아라대로",1000);
  ck("then the map's real answer for the new number (45, beside): it shows",r[0]==45,"display "+r[0]+" far "+KorTbt.far);
  // carried twice: a second renumber more than 5 s after the first
  t+=20000;KorTbt.end(ctx);idx=41;btw=1500;
  for(int m=1100;m>=400;m-=12){up(idx,13,m,"아라대로",1000);if(id()!=0){KorTbt.answer(id(),46,0,36,t);KorTbt.road(id(),5,0,5,0,t);}}
  btw=1200;up(idx+3,13,390,"아라대로",300);for(int m=378;m>=250;m-=12)up(idx+3,13,m,"아라대로",1000);
  r=up(idx+6,13,240,"아라대로",300);int r1=r[0];for(int m=228;m>=120;m-=12)r=up(idx+6,13,m,"아라대로",1000);
  ck("renumbered again 11 s later, still no answer: 46 stays",r1==46&&r[0]==46,"at 240 m "+r1+", at 120 m "+r[0]);
  // 38, taken back for a plain junction in 1.7.4.1 (approval 86): its shape carried stands like an underpass's, not ANSWER_MS only (K7)
  t+=20000;KorTbt.end(ctx);idx=51;btw=1500;desc="가 방면";icon=67;
  for(int m=700;m>=370;m-=12){up(idx,2,m,"가 방면",1000);if(id()!=0){KorTbt.answer(id(),13,2065,12,t);KorTbt.road(id(),5,0,5,0,t);}}
  btw=1200;r=up(idx+3,2,360,"가 방면",300);int e0=r[1];for(int m=348;m>=260;m-=12)r=up(idx+3,2,m,"가 방면",1000);
  ck("86 (was 38): a junction's streets (2065) carried, no answer for the new number: at once and still after 9 s",e0==2065&&r[1]==2065&&r[2]==12&&fb("mapCarry"),"streets at 360 m "+e0+", at 260 m "+r[1]+" dir "+r[2]);
  for(int m=248;m>=150;m-=12){r=up(idx+3,2,m,"가 방면",1000);if(id()!=0)KorTbt.big(id(),0,0);}
  ck("86: 'no junction' lookups for the new number do not take it back",r[1]==2065&&r[2]==12,"streets at 152 m "+r[1]+" dir "+r[2]);
  KorTbt.answer(id(),13,521,18,t);r=up(idx+3,2,140,"가 방면",1000);
  ck("86: the map's real answer for the new number (streets 521) takes over",r[1]==521&&r[2]==18&&!fb("mapCarry"),"streets "+r[1]+" dir "+r[2]);
  // 86: the car standing (the same distance for 24 s), K7
  t+=20000;KorTbt.end(ctx);idx=161;btw=400;desc="나래대학교 방면";icon=67;
  for(int m=300;m>=69;m-=11){up(idx,1,m,"나래대학교",1000);if(id()!=0){KorTbt.answer(id(),13,521,30,t);KorTbt.road(id(),5,0,5,0,t);}}
  btw=300;r=up(idx+3,1,69,"나래대학교",300);boolean st=r[1]==521&&r[2]==30;String w="";for(int s2=0;s2<24;s2++){r=up(idx+3,1,69,"나래대학교",1000);if(r[1]!=521||r[2]!=30){st=false;w+=s2+"s:"+r[1]+"/"+r[2]+" ";}}
  ck("86: renumbered while standing 69 m before a left turn, no answer for 24 s: streets 521 and direction 30 all the time",st,w.isEmpty()?"521/30":w.trim());
  // 86 leaves the other kinds alone: a motorway way-in picture (17) carried runs out after ANSWER_MS
  t+=20000;KorTbt.end(ctx);idx=181;btw=1500;desc="가 방면";icon=67;
  for(int m=700;m>=370;m-=12){up(idx,2,m,"가 방면",1000);if(id()!=0){KorTbt.answer(id(),17,0,12,t);KorTbt.road(id(),5,0,5,0,t);}}
  btw=1200;up(idx+3,2,360,"가 방면",300);boolean c17=fb("mapCarry");
  ck("86: a way-in picture (17) is not held past ANSWER_MS, as before",!c17,"mapCarry "+c17);
  desc="가 방면";
  icon=71;
  // the turn ends: nothing carried into the next guidance
  KorTbt.end(ctx);t+=2000;btw=0;r=up(61,13,200,"아라대로",1000);
  ck("the guidance ends, a new one: the carried answer is gone",r[0]!=46&&!fb("mapCarry"),"display "+r[0]);
  desc="";btw=0;

  System.out.println("-- 39: reversed in 1.7.0 (approval 50: the lane words again, road 4 s, lanes 2 s), tested in V170");

  System.out.println("-- 35: the map's answer from before while the old turn's distance stands in");
  // K7 (나래교): the next turn, keep left 500 m on, answered ahead (46 to the left -> 91); it comes up with the old distance first
  t+=20000;idx=81;int nid=0,lastM=0;icon=70;
  for(double m=300;m>=20;m-=8.3){up(idx,2,lastM=(int)m,"q",1000);list(71,13,500,"나래교");if(id()!=0){KorTbt.road(id(),5,0,5,0,t);int n=ask.getIntExtra("nid",0);if(n!=0){nid=n;KorTbt.next(n,46,36,0,5,0,t);}}}
  ck("the next keep left is asked about ahead",nid!=0,"nid "+nid);
  idx+=3;icon=71;r=up(idx,13,lastM,"나래교",1000);int fw=KorTbt.far,rw=r[3];r=up(idx,13,495,"나래교",1000);
  ck("it comes up with the old turn's distance (fill): 91 at once (1.6.8: the phone's 71 until its own distance)",rw==0&&fw==91,"far "+fw+" bar "+rw);
  ck("and with its own distance: 91",KorTbt.far==91,"far "+KorTbt.far);
  // no answer ahead: the phone's picture during the fill, as before
  t+=20000;KorTbt.end(ctx);idx=101;icon=70;
  for(double m=300;m>=20;m-=8.3){up(idx,2,lastM=(int)m,"q",1000);list(71,13,500,"나래교");if(id()!=0)KorTbt.road(id(),5,0,5,0,t);}
  idx+=3;icon=71;up(idx,13,lastM,"나래교",1000);ck("no answer ahead: the phone's 71 during the fill, as before",KorTbt.far==71,"far "+KorTbt.far);
  // the phone's own words (an underpass named) stay
  t+=20000;KorTbt.end(ctx);idx=121;icon=70;
  for(double m=300;m>=20;m-=8.3){up(idx,2,lastM=(int)m,"q",1000);list(71,13,500,"나래교");if(id()!=0){KorTbt.road(id(),5,0,5,0,t);int n=ask.getIntExtra("nid",0);if(n!=0)KorTbt.next(n,46,36,0,5,0,t);}}
  idx+=3;icon=71;desc="";r=up(idx,1,lastM,"나래교",1000);
  ck("the turn that comes up is another (a left turn, not the keep left asked about): its own picture",KorTbt.far!=91,"far "+KorTbt.far);
  KorTbt.end(ctx);

  System.out.println("-- 36: forks that can be an underpass or overpass asked from 3000 m");
  t+=20000;idx=141;icon=71;up(idx,13,2900,"가 방면",1000);ck("(each turn its own first distance: the old turn's same distance would be the fill) keep left (13) at 2900 m: asked, limit 5000 (1.7.1, approval 56; until 1.7.0 3000)",id()!=0&&x("limit")==5000,"id "+id()+" limit "+x("limit")+" m "+x("m"));
  up(idx,13,3100,"가 방면",1000);ck("at 3100 m: not asked",id()==0,"id "+id());
  t+=20000;idx+=3;up(idx,14,2500,"나 방면",1000);ck("keep right (14) at 2500 m: asked, limit 5000 (1.7.1, approval 56; until 1.7.0 3000)",id()!=0&&x("limit")==5000,"limit "+x("limit"));
  t+=20000;idx+=3;up(idx,23,2450,"다 방면",1000);ck("a motorway exit (23) at 2450 m: not asked (from 1200 m as before)",id()==0,"id "+id());
  up(idx,23,1150,"다 방면",1000);ck("the exit at 1150 m: asked, limit 1200",id()!=0&&x("limit")==1200,"limit "+x("limit"));
  t+=20000;idx+=3;up(idx,3,2400,"서가온TG",1000);ck("straight on to a toll gate (by its name) at 2400 m: not asked",id()==0,"id "+id());
  up(idx,3,1150,"서가온TG",1000);ck("the toll gate at 1150 m: asked, limit 1200 as before",id()!=0&&x("limit")==1200,"limit "+x("limit"));
  t+=20000;idx+=3;up(idx,3,2350,"다온휴게소",1000);ck("straight on to a rest area (by its name) at 2350 m: not asked",id()==0,"id "+id());
  t+=20000;idx+=3;up(idx,3,2300,"라마",1000);ck("a plain straight on (3) at 2300 m: asked, limit 5000 (Naver's 3 can be an underpass fork; 1.7.1, approval 56)",id()!=0&&x("limit")==5000,"limit "+x("limit"));
  t+=20000;idx+=3;icon=70;up(idx,2,2250,"라길",1000);ck("a right turn (2) at 2250 m: not asked",id()==0,"id "+id());
  t+=20000;idx+=3;icon=71;up(idx,5,2200,"마길",1000);ck("straight on (5, can be an underpass by the phone's kinds but not a fork) at 2200 m: not asked",id()==0,"id "+id());
  KorTbt.end(ctx);

  System.out.println("-- 37: the next turn asked earlier");
  // K7 (해솔·한결): the next keep left 1200 m after a turn, not asked before
  t+=20000;idx=181;icon=70;int nAt=-1;
  for(int m=400;m>=20;m-=10){up(idx,2,m,"q",1000);list(71,13,1000,"해솔");if(id()!=0&&ask.getIntExtra("nid",0)!=0&&nAt<0)nAt=m;}
  ck("this turn 400 m, the next keep left 1000 m after it: asked from 200 m on (1.6.8: 200 m too, 200+1000 = 1200)",nAt==200,"from "+nAt);
  t+=20000;KorTbt.end(ctx);idx=201;nAt=-1;
  for(int m=400;m>=20;m-=10){up(idx,2,m,"q",1000);list(71,13,1150,"해솔");if(id()!=0&&ask.getIntExtra("nid",0)!=0&&nAt<0)nAt=m;}
  ck("the next 1150 m after it: asked from 200 m (1.6.8: from 50 m)",nAt==200,"from "+nAt);
  t+=20000;KorTbt.end(ctx);idx=221;nAt=-1;
  for(int m=400;m>=20;m-=10){up(idx,2,m,"q",1000);list(71,13,1300,"해솔");if(id()!=0&&ask.getIntExtra("nid",0)!=0&&nAt<0)nAt=m;}
  ck("the next keep left 1300 m after it: 1.7.0 (approval 45) asked from 200 m as it can be an underpass fork (1.6.9: not asked, more than 1200 m alone)",nAt==200,"from "+nAt);
  t+=20000;KorTbt.end(ctx);idx=231;nAt=-1;
  for(int m=400;m>=20;m-=10){up(idx,2,m,"q",1000);list(70,2,1300,"해솔");if(id()!=0&&ask.getIntExtra("nid",0)!=0&&nAt<0)nAt=m;}
  ck("the next a right turn 1300 m after it (more than 1200 m alone): not asked",nAt<0,"from "+nAt);
  t+=20000;KorTbt.end(ctx);idx=241;nAt=-1;
  for(int m=400;m>=20;m-=10){up(idx,2,m,"q",1000);list(64,4,1100,"바길");if(id()!=0&&ask.getIntExtra("nid",0)!=0&&nAt<0)nAt=m;}
  ck("the next a U-turn (the map is not asked about one): not asked, as before",nAt<0,"from "+nAt);
  KorTbt.end(ctx);
  System.out.println(bad==0?"V169 ok":"V169 WRONG "+bad);System.exit(bad==0?0:1);}
}
