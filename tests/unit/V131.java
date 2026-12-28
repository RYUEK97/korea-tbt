package epp;
import android.content.*;import java.io.*;import java.lang.reflect.*;import java.util.*;
/** 0.4.0, approval 131: a turn's picture stays until the car has passed its junction (KorTbt.hold), with the road's name, the distance and the rows
 *  after it, though the phone has gone on to the next turn. A clock of its own; the places are made up, metres around 37 N 127 E. */
public class V131{static int bad;static long t=9000000;static Intent ask;static int id;static double x,y;static int head;static String out="",name;static int[] rows=new int[2];static int[] more;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static double la(double n){return 37+n/110950;}static double lo(double e){return 127+e/(111320*Math.cos(Math.toRadians(37)));}
 static int fi(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getInt(null);}
 static void at(double e,double n,int h){x=e;y=n;head=h;KorTbt.nav(la(n),lo(e),h,t);}
 static int[] r;static int next;
 /** one update of the phone's: the glue's order; the car's place with it */
 static void up(int idx,int type,int rem,int between,String road,int nextType)throws Exception{t+=900;at(x,y,head);String said=KorLanes.say(road,t);KorTbt.seen(rem,rem+" m");KorTbt.between(between);KorTbt.trip(-1);
  r=KorTbt.turn(70,idx,type,0,0,0,rem,1,"",road,null,t);ask=null;KorTbt.send(ctx);id=ask==null?0:ask.getIntExtra("id",0);
  KorTbt.none();rows[0]=KorTbt.ahead(1,70,nextType,0,0,0,nextType==1?500:300,"","다음"+idx);more=KorTbt.more();name=KorTbt.name!=null?KorTbt.name:said;KorTbt.junction(null,false,0);
  out=r[0]+"/"+r[2]+" bar "+r[3]+" fill "+KorTbt.fill+" busy "+KorTbt.busy+" "+name+" row "+rows[0]+" "+more[2];}
 /** a right turn at 0,0 from the south, the map's answer and the junction; the car then 15 m before it, 12 m left by the phone */
 static int idx=10;static String was;
 static void come(boolean node)throws Exception{KorTbt.end(ctx);t+=60000;idx+=10;KorTbt.guiding(true);head=0;x=0;y=-300;for(int m=300;m>=20;m-=20){y=-m-3;up(idx,2,m,0,"가길",1);if(id!=0){KorTbt.answer(id,13,2065,12,t);if(node)KorTbt.node(id,la(0),lo(0));}}
  y=-15;up(idx,2,12,0,"가길",1);was=out;}
 static void next(int rem,int between)throws Exception{up(idx+3,1,rem,between,"나길",2);}
 static boolean stays(String m){return out.startsWith("13/12 bar 10 fill "+m+" busy 0 가길 row ")&&out.substring(out.indexOf(" row ")).equals(was.substring(was.indexOf(" row ")));}
 static boolean gone(){return name.equals("나길")||name.length()==0;}
 public static void main(String[] a)throws Exception{KorTbt.places=Boolean.FALSE;KorTbt.heading(0);
  come(true);ck("in its last metres the turn as before",was.startsWith("13/12 bar 10 fill 0 busy 0 가길"),was);
  boolean ok=true;String s="";for(int i=0;i<40;i++){next(12,800);if(!stays("12")){ok=false;s=out;}}ck("the phone goes on to the next turn, the car stands 15 m before the junction for 36 s: picture, name, distance and row stay",ok,s+out);
  y=-7;next(12,800);ck("7 m before it: the distance goes down to that",stays("7"),out);
  y=-11;next(12,800);ck("4 m back by the position: not up again",stays("7"),out);
  y=1;next(12,800);ck("past the junction: the next turn, by the distance between the two",gone()&&out.contains("fill 800 busy 1")&&r[0]==70,out);
  y=5;next(12,800);ck("and it does not come back",gone()&&r[0]==70,out);
  next(790,800);ck("its own distance",gone()&&out.contains("fill 0 busy 0"),out);
  come(true);next(12,800);ck("again, another drive",stays("12"),out);y=-5;next(780,800);ck("the next turn's own distance ends it at once",gone()&&out.contains("fill 0 busy 0")&&r[0]==70,out);
  come(true);next(12,800);head=20;y=-8;next(12,800);ck("20 degrees of turning: still",stays("8"),out);head=40;x=2;y=-4;next(12,800);ck("40 degrees, close to it: passed",gone(),out);
  come(true);next(12,800);y=-17;next(12,800);boolean b=stays("12");y=-25;next(12,800);ck("going away from it by 10 m",b&&gone(),out);
  come(true);next(12,800);t+=2600;KorLanes.say("나길",t);KorTbt.seen(12,"12 m");KorTbt.between(800);KorTbt.trip(-1);r=KorTbt.turn(70,idx+3,1,0,0,0,12,1,"","나길",null,t);ck("the car's place 2.6 s old",r[0]==70&&KorTbt.fill==800,r[0]+" "+KorTbt.fill);
  come(true);next(12,60);ck("the next turn 60 m on: at once",gone(),out);
  come(true);next(12,61);ck("61 m on: stays",stays("12"),out);
  come(false);next(12,800);ck("no junction found for certain: at once, as before",gone(),out);
  come(true);head=-1;next(12,800);ck("no heading: at once",gone(),out);
  come(true);y=2;next(12,800);ck("already past the junction when the phone goes on: at once",gone(),out);
  come(true);y=-230;next(12,800);ck("the junction 230 m off is not this turn's: at once",gone(),out);
  come(true);next(12,800);t+=900;KorTbt.trip(5000);KorTbt.trip(6000);next(12,800);ck("the phone finds another way",gone(),out);
  come(true);next(12,800);KorTbt.turn(70,idx+3,1,0,0,0,12,5,"","나길",null,t+=500);ck("it looks for a new route: the search picture",KorTbt.busy>1||KorTbt.far==9,KorTbt.busy+" "+KorTbt.far);next(12,800);ck("  and after it nothing of the old turn",gone(),out);
  come(true);next(12,800);KorTbt.end(ctx);KorTbt.guiding(true);t+=5000;up(1,2,700,0,"다길",1);ck("the guidance ends meanwhile: nothing left of it",name.equals("다길")||name.length()==0,out);
  // the new turn's answer comes while the picture stays: it has its own junction
  come(true);next(12,800);if(id!=0)KorTbt.node(id,la(500),lo(500));next(12,800);ck("the next turn's own junction told meanwhile",stays("12"),out);y=2;next(12,800);ck("  and the old one still ends it",gone(),out);
  // the enlarged picture's turns are not held
  come(true);Field f=KorTbt.class.getDeclaredField("upRoad");f.setAccessible(true);f.setInt(null,12058);up(idx,2,10,0,"가길",1);f.setInt(null,12058);up(idx,2,9,0,"가길",1);f.setInt(null,0);next(9,800);ck("with an enlarged picture beside it: as before",gone(),out);
  KorTbt.places=Boolean.TRUE;ck("the place itself goes into the log only with the recorder",KorTbt.at(t).length()>0,"");KorTbt.places=Boolean.FALSE;ck("  not without it",KorTbt.at(t).length()==0,KorTbt.at(t));
  System.out.println(bad==0?"V131 ok":"V131 WRONG "+bad);System.exit(bad==0?0:1);}}
