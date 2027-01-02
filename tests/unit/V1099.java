package epp;
import android.content.*;import java.io.*;import java.lang.reflect.*;import java.util.*;
/** 1.0.99, KorTbt and KorLanes with a clock of their own; the roads are made up, metres around 37 N 127 E. Approvals 290 (the next turn's distance
 *  before its number), 291 (a turn read ahead whose words were only metres), 296 (the 65th lane set; the "picture kept" line), 297 (lanes that are the
 *  turn's own by the car's lanes; none between a leap and the number), 300 (the name while a picture may stay), 303 (drawn with the map's answer). */
public class V1099{static int bad;static long t=9000000;static Intent ask;static int id;static double x,y;static int head;static String out="",name,said;static int[] r;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static double la(double n){return 37+n/110950;}static double lo(double e){return 127+e/(111320*Math.cos(Math.toRadians(37)));}
 static int fi(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getInt(null);}
 static Object fb(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.get(null);}
 static int nid(){return ask==null?0:ask.getIntExtra("nid",0);}
 static boolean lanesOn;static int laneIdx;
 /** one update of the phone's in the glue's order: the name asked first, then the turn, the row after it, the lanes; dt ms after the last */
 static void up(int idx,int type,int rem,int between,String road,int nType,int nDist,String nWords,String nRoad,long dt)throws Exception{t+=dt;KorTbt.nav(la(y),lo(x),head,t);said=KorLanes.say(road,t);
  KorTbt.seen(rem,rem+" m");KorTbt.between(between);KorTbt.trip(-1);r=KorTbt.turn(type==2?67:70,idx,type,0,0,0,rem,1,"",road,null,t);ask=null;KorTbt.send(ctx);id=ask==null?0:ask.getIntExtra("id",0);
  if(KorTbt.far>=64){KorTbt.none();if(nDist>0)KorTbt.ahead(1,nType==1?71:66,nType,0,0,0,nDist,nWords,nRoad);}name=KorTbt.name!=null?KorTbt.name:said;KorTbt.junction(null,lanesOn,laneIdx);
  out=r[0]+"/"+r[1]+"/"+r[2]+" bar "+r[3]+" far "+KorTbt.far+" fill "+KorTbt.fill+" busy "+KorTbt.busy+" first "+said+" then "+KorTbt.name;}
 static void up(int idx,int type,int rem,int between,String road,long dt)throws Exception{up(idx,type,rem,between,road,1,500,"500m","다음길",dt);}
 static void fresh()throws Exception{KorTbt.end(ctx);t+=60000;KorTbt.guiding(true);head=0;x=0;y=-300;lanesOn=false;laneIdx=0;KorLanes.clear();KorTbt.carLanes(0,-1,t);com.daudio.app.dipo.e.u.redrawn.clear();}
 /** the right turn idx at 0,0 from the south, from 300 m to 12 m; the map's shape for it, and its junction for certain when node */
 static void come(int idx,boolean node)throws Exception{fresh();for(int m=300;m>=20;m-=20){y=-m-3;up(idx,2,m,0,"가길",900);if(id!=0){KorTbt.answer(id,13,2065,12,t);if(node)KorTbt.node(id,la(0),lo(0));}}y=-15;up(idx,2,12,0,"가길",900);}
 /** a set of n lanes under the phone's number i, lane take (from 0) the one to take, its arrow way degrees on the route */
 static void lanes(int i,int n,int take,int way){KorLanes.begin();for(int j=0;j<n;j++)KorLanes.one(j==take?1:0,new int[]{0,way},j==take?new int[]{way}:null);KorLanes.end(i);laneIdx=i;lanesOn=true;}
 /** the lanes' words that go out for this turn within 8 s (name 4 s, lanes 3 s in turn), "" none; the turn 1 m nearer each second */
 static String words(int idx,int type,int rem,String road)throws Exception{for(int k=0;k<8;k++){up(idx,type,rem-k,0,road,1000);if(said.contains("차로"))return said;}return "";}
 static ByteArrayOutputStream got;static PrintStream real=System.out;
 static void catchLog(){got=new ByteArrayOutputStream();T.log=true;System.setOut(new PrintStream(got,true));}
 static String logged(){System.setOut(real);T.log=false;try{return got.toString("UTF-8");}catch(Exception e){return "";}}
 static int count(String s,String w){int n=0;for(int i=s.indexOf(w);i>=0;i=s.indexOf(w,i+1))n++;return n;}
 public static void main(String[] a)throws Exception{KorTbt.places=Boolean.FALSE;KorTbt.heading(0);KorLanes.wordsOn=Boolean.TRUE;String s;boolean ok;
  System.out.println("-- 290: the next turn's distance comes before its number");
  come(10,false);up(10,2,280,0,"가길",300);ck("the distance leaps with the old number: the picture as it was, once",out.startsWith("13/2065/12 bar 10 "),out);
  up(10,2,279,0,"가길",200);s=out;up(13,1,279,280,"나길",200);ck("the new number 0.4 s later with that distance: its own at once, the near picture and no far one before it",out.contains(" fill 0 busy 0 ")&&r[0]==13&&r[3]>0,s+" | "+out);
  come(20,false);up(20,2,280,0,"가길",300);up(20,2,279,0,"가길",200);up(20,2,270,0,"가길",1700);up(23,1,270,280,"나길",200);ck("the number only 1.9 s after the leap: the distance counts as the old turn's still, as before",(KorTbt.fill!=0||KorTbt.busy!=0)&&r[3]==0,out);
  come(30,false);up(33,1,12,280,"나길",300);ck("the number first, with the old turn's last metres (Naver Map): as before, the distance between the turns stands in",out.contains(" fill 280 busy 1 "),out);
  up(33,1,278,280,"나길",900);ck("  then its own",out.contains(" fill 0 busy 0 "),out);
  System.out.println("-- 291: the turn read ahead, its words only metres");
  for(int k=0;k<3;k++){fresh();for(int m=300;m>=3;m-=9){up(6,2,m,0,"가길",2,250,"","250m",1000);if(nid()!=0&&m<=200)KorTbt.next(nid(),13,24,0,-1,-1,4129,t);}
   int d=k==0?240:k==1?262:400;up(6,2,d,0,"가길",300);up(6,2,d-1,0,"가길",200);up(9,2,d-1,250,"나길",200);
   if(k==0)ck("the shape read ahead for \"250m\" is there at once when the turn comes up 239 m ahead under its road's name",r[0]==13&&r[1]==4129&&r[2]==24,out);
   if(k==1)ck("  261 m ahead (11 m more than read): too",r[1]==4129,out);
   if(k==2)ck("  399 m ahead: not this turn, the phone's plain picture",r[1]!=4129,out);}
  fresh();for(int m=300;m>=3;m-=9){up(6,2,m,0,"가길",2,250,"250m","나길",1000);if(nid()!=0&&m<=200)KorTbt.next(nid(),13,24,0,-1,-1,4129,t);}
  up(6,2,240,0,"가길",300);up(6,2,239,0,"가길",200);up(9,2,239,250,"다길",200);ck("  read ahead under a road's name and another name comes up: not taken, as before",r[1]!=4129,out);
  System.out.println("-- 300: the name while the old turn's picture may stay");
  come(40,true);ok=true;s="";for(int k=0;k<5;k++){up(43,1,12,800,"나길",900);s+=" "+said+">"+KorTbt.name;if(!"가길".equals(said)||!"가길".equals(KorTbt.name)||r[0]!=13)ok=false;}ck("the picture stays (131): the old turn's name from the first update on, never the next turn's",ok,s);
  lanes(7,3,0,-90);up(43,1,12,800,"나길",900);up(43,1,12,800,"나길",5000-900);up(43,1,12,800,"나길",900);ck("  nor the next turn's lanes as words meanwhile",said.equals("가길")&&"가길".equals(KorTbt.name),out);
  y=3;up(43,1,12,800,"나길",900);ck("  the car has passed the junction: the next turn's name (none beside its far picture) right after the old one",said.equals("가길")&&KorTbt.name!=null&&!KorTbt.name.equals("가길"),out);
  up(43,1,790,800,"나길",900);ck("  and from then on asked as ever",said.equals("")||said.equals("나길"),out);
  come(50,false);up(53,1,12,800,"나길",900);ck("no junction for certain, so nothing stays: the old name for this one update, the new turn's right after it",said.equals("가길")&&KorTbt.name!=null&&!KorTbt.name.equals("가길")&&r[0]!=13,out);
  come(60,true);up(60,2,11,0,"가길",900);ck("the same turn goes on: its name as ever",said.equals("가길")&&KorTbt.staying!=null,out);
  come(64,false);t+=900;KorTbt.nav(la(y),lo(x),head,t);said=KorLanes.say("",t);KorTbt.seen(150,"150 m");KorTbt.between(0);KorTbt.trip(-1);r=KorTbt.turn(70,67,1,0,0,0,150,1,"다길 방면","",null,t);
  ck("the next turn has words in place of a road: the old name for this one update, then those words, not the old name once more",said.equals("가길")&&"다길 방면".equals(KorTbt.name),said+">"+KorTbt.name);
  KorTbt.end(ctx);ck("the guidance ends: nothing stays",KorTbt.staying==null,"");
  System.out.println("-- 303: drawn with the map's answer");
  Method news=KorTbt.class.getDeclaredMethod("news");news.setAccessible(true);List<Integer> drawn=com.daudio.app.dipo.e.u.redrawn;
  fresh();for(int m=300;m>=100;m-=20){y=-m-3;up(70,2,m,0,"가길",900);}int q=id;ck("a near picture without the map's shape",r[3]>0&&r[1]!=2065&&q!=0,out);
  ck("nothing new",(Integer)news.invoke(null)==-1,"");
  android.os.Looper.mine=new android.os.Looper();KorTbt.thread();up(70,2,95,0,"가길",900);KorTbt.answer(q,13,2065,12,t);
  Method rd=KorTbt.class.getDeclaredMethod("redraw");rd.setAccessible(true);rd.invoke(null);
  ck("the map answers with another shape: the app is asked to draw turn 70 again, on the phone's thread",drawn.toString().equals("[70]"),drawn.toString());
  rd.invoke(null);ck("  once for that answer",drawn.size()==1,"");
  up(70,2,95,0,"가길",50);ck("  and the turn told again shows it, with the same distance",r[0]==13&&r[1]==2065&&r[2]==12,out);
  rd.invoke(null);KorTbt.answer(q,13,2065,12,t);rd.invoke(null);ck("  the same answer again: nothing",drawn.size()==1,"");
  KorTbt.answer(q,13,4129,12,t);rd.invoke(null);ck("  another shape: once more",drawn.toString().equals("[70, 70]"),drawn.toString());
  fresh();for(int m=900;m>=700;m-=20)up(80,2,m,0,"가길",900);q=id;if(q!=0)KorTbt.answer(q,13,2065,12,t);rd.invoke(null);ck("a far picture is up: not drawn again, the answer waits for the near one as before",drawn.isEmpty(),out);
  come(90,true);up(93,1,12,800,"나길",900);q=id;if(q!=0)KorTbt.answer(q,13,4129,36,t);rd.invoke(null);ck("another turn's picture stays: not drawn again",drawn.isEmpty(),out+" id "+q);
  android.os.Looper.mine=null;
  System.out.println("-- 297: lanes that lead straight on, on a turn");
  fresh();for(int m=300;m>=200;m-=20){y=-m-3;up(100,2,m,0,"가길",900);}lanes(3,4,3,0);s=words(100,2,199,"가길");
  ck("no word from the car: the lanes of a crossroad ahead, as before",s.equals("전방교차로 4차로"),s);
  KorTbt.carLanes(4,170,t);up(100,2,175,0,"가길",500);up(100,2,170,0,"가길",500);KorTbt.carLanes(4,160,t);up(100,2,165,0,"가길",400);ck("  the car's four lanes as far as the turn, in three updates over 0.9 s: not yet",fi("ownCount")==3&&!(Boolean)fb("ownSure"),fi("ownCount")+"");
  up(100,2,160,0,"가길",700);ck("  for 1.6 s: the turn's own",(Boolean)fb("ownSure"),"");s=words(100,2,159,"가길");ck("  \"우회전 4차로\"",s.equals("우회전 4차로"),s);
  KorTbt.carLanes(0,-1,t);s=words(100,2,150,"가길");ck("  and they stay so when the car's lanes end",s.equals("우회전 4차로"),s);
  KorTbt.carLanes(4,90,t);s=words(100,2,140,"가길");ck("  or are another crossroad's",s.equals("우회전 4차로"),s);
  KorLanes.aheadOn=Boolean.FALSE;s=words(100,2,135,"가길");ck("  399: with the junction ahead switched off the turn's own stay",s.equals("우회전 4차로"),s);
  lanes(4,4,3,0);up(100,2,134,0,"가길",1000);s=words(100,2,133,"가길");ck("  and another set's junction ahead is not shown",s.equals(""),s);KorLanes.aheadOn=Boolean.TRUE;
  lanes(7,4,3,0);s=words(100,2,130,"가길");ck("  another set from the phone: decided anew",s.equals("전방교차로 4차로"),s);
  fresh();for(int m=300;m>=200;m-=20){y=-m-3;up(110,2,m,0,"가길",900);}lanes(5,4,3,0);KorTbt.carLanes(5,190,t);s=words(110,2,195,"가길");
  ck("the car tells five lanes for the phone's four: a crossroad ahead",s.equals("전방교차로 4차로")&&!(Boolean)fb("ownSure"),s);
  fresh();for(int m=300;m>=200;m-=20){y=-m-3;up(120,2,m,0,"가길",900);}lanes(6,4,3,0);KorTbt.carLanes(4,90,t);s=words(120,2,195,"가길");
  ck("the car's lanes 90 m ahead, the turn 190: a crossroad ahead",s.equals("전방교차로 4차로")&&!(Boolean)fb("ownSure"),s);
  fresh();for(int m=300;m>=200;m-=20){y=-m-3;up(130,2,m,0,"가길",900);}lanes(8,3,1,0);for(int k=0;k<8;k++){KorTbt.carLanes(3,k%2==0?170:150,t);up(130,2,190-2*k,0,"가길",600);up(130,2,189-2*k,0,"가길",300);}
  ck("the two distances cross 20 m back and forth (within and beyond in turn, 0.9 s each): never the turn's own",fi("ownCount")<3&&!((Boolean)fb("ownSure")),fi("ownCount")+"");
  fresh();for(int m=300;m>=200;m-=20){y=-m-3;up(135,2,m,0,"가길",900);}lanes(11,4,3,90);KorTbt.carLanes(4,190,t);s=words(135,2,195,"가길");
  ck("lanes that turn right at a right turn are its own anyway",s.equals("우회전 4차로")&&!(Boolean)fb("ownSure"),s);
  System.out.println("-- 297: no lanes' words between a leap of the distance and the turn's number");
  come(140,false);lanes(9,3,2,0);for(int k=0;k<8&&!said.contains("차로");k++)up(140,2,11,0,"가길",1000);s=said;up(140,2,280,0,"가길",300);
  ck("the next lanes' words are due and the distance leaps: the road's name right after them in that very update",s.contains("차로")&&(!said.contains("차로")||"가길".equals(KorTbt.name)),s+" | "+out);
  up(140,2,279,0,"가길",300);ck("  none in the next update",!said.contains("차로"),out);up(140,2,278,0,"가길",300);ck("  nor the one after",!said.contains("차로"),out);
  up(143,1,277,280,"나길",300);s=words(143,1,276,"나길");ck("  the number has come: the lanes' words in their turn again",s.contains("차로"),s);
  come(150,false);lanes(10,3,2,0);up(150,2,280,0,"가길",300);up(150,2,279,0,"가길",300);s=words(150,2,278,"가길");ck("  no number comes: the words are back after 1.5 s",s.contains("차로"),s);
  System.out.println("-- 296: the 65th set of lanes, and the \"picture kept\" line");
  KorLanes.clear();ok=true;for(int i=0;i<=200;i++){lanes(i,3,1,90);if(i>0&&KorLanes.get(i-1)==null)ok=false;if(i>=64&&KorLanes.get(i-64)!=null)ok=false;if(i>=63&&KorLanes.get(i-63)==null)ok=false;}
  ck("201 sets in a row: the one before is always there, 64 are kept, the oldest goes",ok,"");
  catchLog();for(int k=0;k<2;k++){come(160+10*k,false);for(int j=0;j<12;j++)up(163+10*k,1,12,800,"나길",1000);up(163+10*k,1,790,800,"나길",1000);}s=logged();
  ck("the old turn's last metres stand at two turns in a row: \"picture kept\" for each (until 1.0.3 for the first alone)",count(s,": picture kept")==2,count(s,": picture kept")+"");
  System.out.println(bad==0?"V1099 ok":"V1099 WRONG "+bad);System.exit(bad==0?0:1);}}
