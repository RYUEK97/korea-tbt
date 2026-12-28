package epp;
import android.content.*;import java.io.*;import java.lang.reflect.*;import java.util.*;
/** 1.7.1, KorTbt and KorLanes alone with a clock of their own: approval items 52 (the word before the lanes by the phone's kind of the turn),
 *  55 (the same turn at 0 m keeps the picture before), 57 (the "jump" lines), 62 (the car's place on the lines of a scene). 51, 56 and 59:
 *  V170, V169, V171S, V171R. The places here are made up (no drive's). */
public class V171{static int bad;static long t=9000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static void sb(Class<?> c,String n,boolean v)throws Exception{Field f=c.getDeclaredField(n);f.setAccessible(true);f.setBoolean(null,v);}
 static void si(Class<?> c,String n,int v)throws Exception{Field f=c.getDeclaredField(n);f.setAccessible(true);f.setInt(null,v);}
 static int icon=70,btw=0;
 static int[] up(int idx,int type,int rem,String road,long dt){t+=dt;KorTbt.seen(rem,rem+" m");KorTbt.between(btw);KorTbt.trip(-1);int[] r=KorTbt.turn(icon,idx,type,0,0,0,rem,1,"",road,null,t);ask=null;KorTbt.send(ctx);return r;}
 /** the lines KorTbt logs while r runs */
 static PrintStream real=System.out;static ByteArrayOutputStream got;
 static void catchLog(){got=new ByteArrayOutputStream();T.log=true;System.setOut(new PrintStream(got,true));}
 static String logged(){System.setOut(real);T.log=false;try{return got.toString("UTF-8");}catch(Exception e){return "";}}
 public static void main(String[] a)throws Exception{KorTbt.places=Boolean.TRUE;
  KorTbt.end(ctx);KorTbt.heading(10);int idx;int[] r;String s;

  System.out.println("-- 52: the word before the lanes by the phone's kind of the turn");
  int[][] kinds={{1,20,47},{2,21,48},{4,18,26},{0,3,5},{13,22,49,52},{14,23,50,53},{19,6,12,-1}};
  String[] words={"좌회전 ","우회전 ","유턴 ","직진 ","왼쪽 방향 ","오른쪽 방향 ","진행차로 "};
  for(int k=0;k<kinds.length;k++){boolean ok=true;String w="";for(int ty:kinds[k]){w=KorLanes.lead(ty);if(!w.equals(words[k]))ok=false;}
   ck("types "+Arrays.toString(kinds[k])+": '"+words[k].trim()+"'",ok,w);}
  Field tf=KorLanes.class.getDeclaredField("TEXT");tf.setAccessible(true);@SuppressWarnings("unchecked") HashMap<Integer,String> text=(HashMap<Integer,String>)tf.get(null);
  sb(KorTbt.class,"blank",false);sb(KorTbt.class,"away",false);sb(KorTbt.class,"on",true);
  int[] ty={1,14,49,8};String[] want={"좌회전 2,3차로","오른쪽 방향 2,3차로","왼쪽 방향 2,3차로","진행차로 2,3차로"};
  for(int k=0;k<ty.length;k++){text.clear();text.put(7+k,"진행차로 2,3차로");KorLanes.now(true,7+k,ty[k]);String lane="";long n0=60000000+k*100000L;
   for(int i=0;i<8;i++){String x=KorLanes.say("가길"+k,n0+i*1000L);if(!x.startsWith("가길"))lane=x;}
   ck("type "+ty[k]+": the lanes show as '"+want[k]+"'",lane.equals(want[k]),lane);}
  text.clear();text.put(20,"진행차로 1차로");KorLanes.now(true,20);s="";for(int i=0;i<8;i++){String x=KorLanes.say("나길",70000000+i*1000L);if(!x.startsWith("나길"))s=x;}
  ck("no kind given (the old call): '진행차로 1차로' as until 1.7.0",s.equals("진행차로 1차로"),s);
  KorLanes.now(false,-1);text.clear();KorTbt.end(ctx);

  System.out.println("-- 55: the same turn at 0 m keeps the picture before (K7 1.7.0, 46 -> 71 for 1.1 s -> 91)");
  t+=20000;idx=31;icon=70;for(int m=300;m>=10;m-=10)r=up(idx,2,m,"가길",1000);r=up(idx,2,10,"가길",1000);int[] before=r.clone();
  catchLog();int[] z=up(idx,2,0,"가길",1000);int[] z2=up(idx,2,0,"가길",300);s=logged();
  ck("near picture "+before[0]+" bar "+before[3]+" at 10 m, then the same turn at 0 m: the same picture and bar",z[0]==before[0]&&z[3]==before[3]&&z2[0]==before[0],z[0]+" bar "+z[3]+", "+z2[0]);
  ck("one jump line for it: 'jump same 0 m "+before[0]+" turn "+idx+"'",s.split("jump same 0 m "+before[0]+" turn "+idx,-1).length==2,s.trim());
  icon=71;r=up(idx+1,13,0,"나길",500);r=up(idx+1,13,800,"나길",500);
  ck("the next turn number goes on as before (its far picture)",r[0]==71,""+r[0]);
  KorTbt.end(ctx);

  System.out.println("-- 57: the jump lines (log only)");
  Method w=KorTbt.class.getDeclaredMethod("watch",int.class,int.class,long.class);w.setAccessible(true);si(KorTbt.class,"routeState",1);
  long n=80000000;catchLog();
  w.invoke(null,71,5,n);w.invoke(null,91,5,n+30000);w.invoke(null,71,5,n+31100);w.invoke(null,91,5,n+40000); // back within 3 s
  w.invoke(null,46,6,n+50000);w.invoke(null,71,6,n+60000);w.invoke(null,91,6,n+60900);                    // 71 for 0.9 s
  w.invoke(null,13,7,n+70000);w.invoke(null,0,7,n+80000);w.invoke(null,13,7,n+82000);                     // nothing for 2 s, back
  w.invoke(null,66,8,n+90000);w.invoke(null,67,8,n+93500);w.invoke(null,66,8,n+97000);w.invoke(null,70,8,n+98500); // 67 3.5 s, 66 1.5 s: none
  w.invoke(null,8,9,n+100000);w.invoke(null,8,9,n+105000);w.invoke(null,8,9,n+110500);w.invoke(null,8,9,n+115000);w.invoke(null,13,9,n+116000);
  s=logged();
  ck("71 -> 91 -> 71 within 1.1 s: 'jump back 71 91 1100 ms'",s.contains("jump back 71 91 1100 ms turn 5"),s.trim().replace("\n"," | "));
  ck("46 -> 71 (0.9 s) -> 91: 'jump short 46 71 91 900 ms'",s.contains("jump short 46 71 91 900 ms turn 6"),"");
  ck("13 -> nothing (2 s) -> 13: 'jump back 13 0 2000 ms'",s.contains("jump back 13 0 2000 ms turn 7"),"");
  ck("66 -> 67 (3.5 s) -> 66 (1.5 s, not less) -> 70: no jump for turn 8",!s.contains("turn 8"),"");
  ck("the compass more than 10 s while guided: one 'jump compass 10 s', then 'compass 16000 ms' when it goes",
     s.split("jump compass",-1).length==2&&s.contains("jump compass 10 s turn 9")&&s.contains("compass 16000 ms"),"");
  int jumps=KorTbt.jumps;ck("jumps counted",jumps>=5,""+jumps);
  KorTbt.end(ctx);

  System.out.println("-- 62: the car's place on the lines of a scene");
  ck("deg: six decimals",KorTbt.deg(1.2345678).equals("1.234568")&&KorTbt.deg(2.3).equals("2.300000")&&KorTbt.deg(-0.5).equals("-0.500000")&&KorTbt.deg(0.0000004).equals("0.000000"),
     KorTbt.deg(1.2345678)+" "+KorTbt.deg(2.3)+" "+KorTbt.deg(-0.5)+" "+KorTbt.deg(0.0000004));
  t+=20000;ck("no place known: nothing",KorTbt.at(t).equals(""),"'"+KorTbt.at(t)+"'");
  BroadcastReceiver gps=Context.all.get(KorTbt.GPS),pos=Context.all.get(KorTbt.POS);
  ck("send() listens to the navigation's position and to MapRead's place on the road",gps!=null&&pos!=null,gps+" "+pos);
  Intent g=new Intent(KorTbt.GPS);g.putExtra("com.hkmc.telematics.gis.extra.LAT",1.2345678).putExtra("com.hkmc.telematics.gis.extra.LON",2.3456789);
  Intent p=new Intent(KorTbt.POS);p.putExtra("lat",1.2345001).putExtra("lon",2.3456999);
  if(gps!=null)gps.onReceive(ctx,g);if(pos!=null)pos.onReceive(ctx,p);long now=System.nanoTime()/1000000L;
  ck("both: ' at 1.234568 2.345679 on 1.234500 2.345700'",KorTbt.at(now).equals(" at 1.234568 2.345679 on 1.234500 2.345700"),KorTbt.at(now));
  ck("older than 3 s: nothing",KorTbt.at(now+3500).equals(""),KorTbt.at(now+3500));
  KorTbt.nav(1.5,2.5,-1,t);KorTbt.onRoad(0,0,t);ck("0,0 is no place",KorTbt.at(t).equals(" at 1.500000 2.500000"),KorTbt.at(t));
  idx=51;icon=70;catchLog();t+=1000;KorTbt.nav(1.5,2.5,-1,t);r=up(idx,2,600,"다길",0);for(int m=590;m>=200;m-=10){KorTbt.nav(1.5,2.5,-1,t+1000);r=up(idx,2,m,"다길",1000);}s=logged();
  String[] ls=s.split("\n");int scenes=0,plain=0;for(String l:ls){if(!l.startsWith("EPP-TBT turn "))continue;if(l.contains(" at 1.500000 2.500000"))scenes++;else plain++;}
  ck("a new turn and its near picture coming up: 2 lines with the place, the others without",scenes==2&&plain>=1,scenes+" with, "+plain+" without");
  KorTbt.end(ctx);
  System.out.println(bad==0?"V171 ok":"V171 WRONG "+bad);System.exit(bad==0?0:1);}}
