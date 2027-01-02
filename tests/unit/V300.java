package epp;
import android.content.*;import java.lang.reflect.*;import java.util.*;
/** 0.3.0, approvals 195, 200, 201, 203, 204, 205 and 218: CarPlay's updates one by one through epp/KorTbt */
public class V300{static int bad;static long t=9000000;static List<String> ev=new ArrayList<>();static Intent ask;
 static void ck(String what,Object got,Object want){boolean ok=String.valueOf(got).equals(String.valueOf(want));System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+(ok?"":"], not ["+want)+"]");if(!ok)bad++;}
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static com.hkmc.cluster.NavigationCluster cl=new com.hkmc.cluster.NavigationCluster(){public void updateCluDataNew_14(int a,int b,int c,int d,int e){ev.add("BIG "+a+" "+b);}
  public void updateTBTInfo(int a,int b,float c,float d,int e,int f,int g,int h,int i){ev.add("TBT "+a);}};
 static int fi(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getInt(null);}
 static int[] up(int idx,int type,int rem,String desc,String road)throws Exception{t+=1000;ask=null;KorTbt.seen(rem,rem+" m");KorTbt.between(0);KorTbt.trip(-1);
  int[] r=KorTbt.turn(type==2||type==23?67:112,idx,type,0,0,0,rem,1,desc,road,null,t);KorTbt.send(ctx);KorTbt.junction(cl,false,0);return r;}
 /** the map finds a motorway exit with its enlarged picture */
 static int[] exit(int idx,int m)throws Exception{int[] r=up(idx,23,m,"","가길");int id=fi("askId");if(id!=0){KorTbt.answer(id,17,0,12,t);KorTbt.big(id,10114,10115);}return r;}
 static void fresh(){KorTbt.end(ctx);t+=600000;ev.clear();}
 /** the next turn in the HUD list beside a stopover at rem metres */
 static int next(int idx,int type,int rem,int ntype)throws Exception{up(idx,type,rem,"","경유지");KorTbt.none();return KorTbt.ahead(1,112,ntype,0,0,0,900,"","경유지");}
 static int[] more(int raw,int m,int d){KorTbt.shown(m,raw);KorTbt.none();KorTbt.ahead(1,67,2,0,0,0,d,"","나길");return KorTbt.more();}
 static String flag(int type,int last)throws Exception{fresh();for(int m=300;m>10;m-=40)up(9,type,m,"목적지","");up(9,type,last,"목적지","");KorTbt.end(ctx);ev.clear();KorTbt.arrived(ctx,cl);String s=ev.toString();fresh();return s;}
 public static void main(String[] a)throws Exception{KorTbt.places=Boolean.TRUE;
  System.out.println("-- 201, 203: the turn at 0 m for a moment, with its enlarged picture up");
  fresh();for(int m=300;m>=20;m-=70)exit(3,m);String up=ev.toString();ck("the enlarged picture comes up once",up.replaceAll("[^B]",""),"B");ev.clear();
  int[] was=exit(3,15);ev.clear();for(int m:new int[]{0,0,15,0,12})ck("at "+m+" m: the same picture, nothing sent for the enlarged one",Arrays.toString(exit(3,m)).split(",")[0]+" "+ev,Arrays.toString(was).split(",")[0]+" []");
  up(4,2,400,"","나길");ck("the next turn takes it down",ev,"[BIG 0 65535]");
  System.out.println("-- 200: the guidance goes while the car's own is on (e/u.nS returns early): KorTbt.left");
  fresh();for(int m=300;m>5;m-=30)up(1,12,m,"경유지","");for(int m=300;m>100;m-=30)exit(2,m);ev.clear();KorTbt.left(ctx);
  t+=600000;ev.clear();int[] b=up(0,2,0,"","다길");Object first=b[0];
  fresh();for(int m=300;m>5;m-=30)up(1,12,m,"경유지","");for(int m=300;m>100;m-=30)exit(2,m);KorTbt.end(ctx);t+=600000;ev.clear();
  ck("the next guidance begins as after a plain end",first,up(0,2,0,"","다길")[0]);
  fresh();up(1,12,900,"","경유지");int one=KorTbt.far;fresh();for(int m=300;m>5;m-=30)up(1,12,m,"경유지","");up(2,2,500,"","나");KorTbt.left(ctx);t+=600000;up(0,2,900,"","다");up(1,12,900,"","경유지");ck("its first stopover has the first one's picture",KorTbt.far,one);
  System.out.println("-- 204: the destination's last distance is 0 m");
  ck("the flag after 5 m",flag(12,5),"[TBT 3]");ck("and after 0 m",flag(12,0),"[TBT 3]");
  System.out.println("-- 203: a stopover at 0 m, and the one after it");
  fresh();int far=next(1,12,200,12);ck("0 m does not change the next one's number",far+" "+next(1,12,40,12)+" "+next(1,12,10,12)+" "+next(1,12,0,12)+" "+next(1,12,0,12)+" "+next(1,12,5,12),far+" "+far+" "+far+" "+far+" "+far+" "+far);
  System.out.println("-- 205: the turns after it in the unit of the turn ahead");
  // {unit, tenths, whole} of the next turn, then of the one after
  ck("km: 1500 m, 385 m",Arrays.toString(more(2,400,1500))+Arrays.toString(more(2,400,385)),"[1, 5, 1, 15, 15, 65535][0, 0, 400, 15, 15, 65535]");
  ck("miles: 1609 m, 3380 m, 150 m",Arrays.toString(more(1,400,1609))+Arrays.toString(more(1,400,3380))+Arrays.toString(more(3,400,150)),"[2, 0, 1, 15, 15, 65535][2, 1, 2, 15, 15, 65535][3, 0, 490, 15, 15, 65535]");
  System.out.println("-- 218: the kinds of a destination");
  StringBuilder s=new StringBuilder();for(int ty=0;ty<54;ty++){Method m=KorTbt.class.getDeclaredMethod("arrives",int.class);m.setAccessible(true);if((Boolean)m.invoke(null,ty))s.append(ty).append(' ');}ck("arrives",s.toString().trim(),"10 12 24 25 27");
  for(int ty:new int[]{10,24,25,27})ck("type "+ty+" ends with the flag",flag(ty,5),"[TBT 3]");
  ck("a turn does not",flag(2,5).contains("TBT 3"),false);
  System.out.println("-- 195: one line at a start and at an end");
  java.io.PrintStream o=System.out;java.io.ByteArrayOutputStream w=new java.io.ByteArrayOutputStream();System.setOut(new java.io.PrintStream(w,true,"UTF-8"));boolean l=T.log;T.log=true;
  for(boolean on:new boolean[]{true,true,false,false,true,false})KorTbt.guiding(on);T.log=l;System.setOut(o);ck("guidance",w.toString("UTF-8").replace("\n"," ").trim(),"EPP-TBT guidance 1 EPP-TBT guidance 0 EPP-TBT guidance 1 EPP-TBT guidance 0");
  System.out.println("-- 216, 219: with the question only while the recorder is on");
  fresh();up(3,2,300,"","가길");ck("on",ask.getStringExtra("name")+" "+ask.getIntExtra("place",0)+" "+(ask.getIntExtra("route",0)>0),"가길 3 true");
  KorTbt.places=Boolean.FALSE;up(3,2,280,"","가길");ck("off (1.1.3, approval 347: the route goes along all the same, MapRead.passed() goes by it; 1.3.2 beta, approval 396: the name too, MapRead.pair())",ask.getStringExtra("name")+" "+ask.getIntExtra("place",0)+" "+(ask.getIntExtra("route",0)>0),"가길 0 true");
  System.out.println(bad==0?"V300 ok":"V300 PROBLEMS "+bad);System.exit(bad==0?0:1);}}
