package epp;
import android.content.*;import java.lang.reflect.*;
/** 1.6.5, KorTbt alone with a clock of its own: approval items 14 (D1: the compass as display 8), 15 (N1: a rest area's near picture
 *  13 with a direction and side streets), 16 (N2/N3: the motorway exit with the next turn close after it, 19 and 20) */
public class V165{static int bad;static long t=9000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int fi(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getInt(null);}
 static int id(){return ask==null?0:ask.getIntExtra("id",0);}
 static String s(int[] r){return r[0]+" "+r[1]+" "+r[2]+" "+r[3];}
 /** one update a second; nt >= 0: the next turn (kind nt, nside) nd metres after this one, read for the HUD after each update (reads false: never) */
 static int[] up(int idx,int type,int side,int exit,int rem,String road,int nt,int nside,int nd,boolean reads){t+=1000;KorTbt.seen(rem,rem+" m");KorTbt.between(0);KorTbt.trip(-1);
  int[] r=KorTbt.turn(70,idx,type,side,0,exit,rem,1,"",road,null,t);ask=null;KorTbt.send(ctx);
  if(KorTbt.far>=64&&reads){KorTbt.none();if(nt>=0)KorTbt.ahead(1,70,nt,nside,0,0,nd,"","r");}return r;}
 /** from 1400 m down to 40 m by 20 m; the near pictures seen, as "picture/direction" once each in order */
 static String run(int idx,int type,int side,int exit,String road,int nt,int nside,int nd)throws Exception{StringBuilder b=new StringBuilder();String last="";
  for(int m=1400;m>=40;m-=20){int[] r=up(idx,type,side,exit,m,road,nt,nside,nd,true);String x=r[3]>0?r[0]+"/"+r[2]:"far";if(!x.equals(last)){b.append(x).append(' ');last=x;}}
  return b.toString().trim();}
 public static void main(String[] a)throws Exception{
  KorTbt.end(ctx);KorTbt.heading(10);int idx=3;String w;
  System.out.println("-- 14 (D1): the compass");
  ck("the compass is display 8 (1.6.4: 2), busy 2 as before",KorTbt.COMPASS==8&&KorTbt.COMPASS_BUSY==2,KorTbt.COMPASS+" "+KorTbt.COMPASS_BUSY);
  t+=20000;int[] r=KorTbt.turn(70,0,0,0,0,0,0,6,"","",null,t);ck("before the route (state 6) with a heading: 8, no side streets, the heading, no bar; far 8; busy 2",s(r).equals("8 0 10 0")&&KorTbt.far==8&&KorTbt.busy==2,s(r)+" far "+KorTbt.far+" busy "+KorTbt.busy);
  ck("its frame values as they are (no 255 / 15)",KorTbt.frame(8,0)==0,""+KorTbt.frame(8,0));
  System.out.println("-- 16 (N2/N3): motorway exit and the next turn");
  t+=20000;w=run(idx+=3,23,0,0,"가 방면",-1,0,0);ck("exit right (23), no next turn read: 17 direction 12 as until now",w.equals("far 17/12"),w);
  t+=20000;w=run(idx+=3,23,0,0,"가 방면",2,0,200);ck("exit right, next a right turn 200 m after: 19 direction 12",w.equals("far 19/12"),w);
  t+=20000;w=run(idx+=3,23,0,0,"가 방면",1,0,300);ck("exit right, next a left turn 300 m after: 19 direction 0",w.equals("far 19/0"),w);
  t+=20000;w=run(idx+=3,23,0,0,"가 방면",1,0,301);ck("exit right, next a left turn 301 m after: 17 direction 12 (engine: 300 m at most)",w.equals("far 17/12"),w);
  t+=20000;w=run(idx+=3,22,0,0,"가 방면",1,0,150);ck("exit left (22), next left 150 m after: 20 direction 36",w.equals("far 20/36"),w);
  t+=20000;w=run(idx+=3,22,0,0,"가 방면",2,0,150);ck("exit left, next right 150 m after: 20 direction 0",w.equals("far 20/0"),w);
  t+=20000;w=run(idx+=3,23,0,0,"가 방면",4,0,100);ck("exit right, next a U-turn (left) 100 m after: 19 direction 0",w.equals("far 19/0"),w);
  t+=20000;w=run(idx+=3,23,0,0,"가 방면",50,0,100);ck("exit right, next 45 degrees right (50): 19 direction 12",w.equals("far 19/12"),w);
  for(int nt:new int[]{0,3,12,10,13,14,8,9,23,52,6}){t+=20000;w=run(idx+=3,23,0,0,"가 방면",nt,0,100);ck("exit right, next of kind "+nt+" 100 m after: no combination, 17 direction 12",w.equals("far 17/12"),w);}
  t+=20000;w=run(idx+=3,8,0,-1,"가 방면",1,0,100);ck("motorway exit 8 to the left (exit -1), next left: 20 direction 36",w.equals("far 20/36"),w);
  // the next turn read while the far picture was up, then no more reads: the combination stays (in the car the HUD list may come only with far pictures)
  t+=20000;idx+=3;String seen="";for(int m=1400;m>=40;m-=20){int[] q=up(idx,23,0,0,m,"가 방면",2,0,200,m>1100);if(q[3]>0)seen+=q[0]+" ";}
  ck("next turn read only until 1100 m (far picture): 19 all along the near picture",seen.trim().matches("(19 )*19"),seen.length()>60?seen.substring(0,60)+"...":seen);
  // the next turn's read emptied (none) and not read again within the same update: the combination stays
  t+=20000;idx+=3;seen="";for(int m=1400;m>=40;m-=20){int[] q=up(idx,23,0,0,m,"가 방면",2,0,200,true);if(q[3]>0)seen+=q[0]+" ";KorTbt.none();}
  ck("emptied after every read: 19 all along",seen.trim().matches("(19 )*19"),seen.length()>60?seen.substring(0,60)+"...":seen);
  // the same exit under a new number (the phone's list sent again) while its near picture is up, the HUD list not read again: stays 19
  t+=20000;idx+=3;seen="";for(int m=1400;m>=600;m-=20){int[] q=up(idx,23,0,0,m,"가 방면",2,0,200,true);if(q[3]>0)seen+=q[0]+" ";}
  for(int m=580;m>=40;m-=20){t+=1000;KorTbt.seen(m,m+" m");KorTbt.between(m);KorTbt.trip(-1);int[] q=KorTbt.turn(70,idx+1,23,0,0,0,m,1,"","가 방면",null,t);KorTbt.send(ctx);if(q[3]>0)seen+=q[0]+" ";}
  ck("the same exit under a new number at 580 m, its next turn not read again: 19 all along",seen.trim().matches("(19 )*19"),seen.length()>60?seen.substring(seen.length()-60):seen);
  idx+=3;
  // a plain keep right that the map makes a motorway exit (17): combined as well
  t+=20000;idx+=3;seen="";for(int m=1400;m>=40;m-=20){int[] q=up(idx,14,0,0,m,"가 방면",2,0,200,true);if(id()!=0){KorTbt.answer(id(),17,0,12,t);KorTbt.road(id(),0,2,0,2,t);}if(q[3]>0&&!seen.endsWith(q[0]+"/"+q[2]+" "))seen+=q[0]+"/"+q[2]+" ";}
  ck("keep right (14) the map answers as a motorway exit 17, next right 200 m after: 19 direction 12",seen.trim().equals("19/12"),seen);
  System.out.println("-- 15 (N1): rest areas");
  t+=20000;idx+=3;String rs="";for(int m=1400;m>=40;m-=20){int[] q=up(idx,14,0,0,m,"가나휴게소",-1,0,0,true);if(id()!=0)KorTbt.road(id(),0,2,0,2,t);if(q[3]>0&&!rs.endsWith(s(q).replaceAll(" [0-9]+$","")+" | "))rs+=s(q).replaceAll(" [0-9]+$","")+" | ";}
  ck("rest area, keep right (14): far 183, near 13 with side streets 3 (straight, 22.5 degrees right) direction 6 (1.6.4: 183 0 0)",rs.equals("13 3 6 | ")&&KorTbt.far==183,rs+"far "+KorTbt.far);
  t+=20000;idx+=3;rs="";for(int m=1400;m>=40;m-=20){int[] q=up(idx,13,0,0,m,"가나휴게소",-1,0,0,true);if(id()!=0)KorTbt.road(id(),0,2,0,2,t);if(q[3]>0&&!rs.endsWith(s(q).replaceAll(" [0-9]+$","")+" | "))rs+=s(q).replaceAll(" [0-9]+$","")+" | ";}
  ck("rest area, keep left (13): near 13 side streets 16386 direction 42",rs.equals("13 16386 42 | ")&&KorTbt.far==183,rs+"far "+KorTbt.far);
  t+=20000;idx+=3;rs="";int first=-1;for(int m=1400;m>=40;m-=20){int[] q=up(idx,3,0,0,m,"가나휴게소",-1,0,0,true);if(id()!=0)KorTbt.road(id(),0,2,0,2,t);if(q[3]>0&&first<0)first=m;if(q[3]>0&&!rs.endsWith(s(q).replaceAll(" [0-9]+$","")+" | "))rs+=s(q).replaceAll(" [0-9]+$","")+" | ";}
  ck("rest area passed by (3), car on a motorway: near 13 side streets 3 direction 0, from 1050 m and what 72 km/h adds (1110 m) as in 1.6.4",rs.equals("13 3 0 | ")&&first<=1110&&first>1090,rs+"from "+first);
  ck("a near 13 frame (rest area) keeps its values (no 255 / 15)",KorTbt.frame(13,50)==0,""+KorTbt.frame(13,50));
  System.out.println(bad==0?"V165 ok":"V165 WRONG "+bad);System.exit(bad==0?0:1);
 }}
