package epp;
import android.content.*;import java.util.*;
public class Sim{ static void wipe(){try{java.lang.reflect.Field x=GuideFork.class.getDeclaredField("CACHE");x.setAccessible(true);((Map)x.get(null)).clear();}catch(Exception e){throw new RuntimeException(e);}}
 static Context c=new Context(){@Override public void sendBroadcast(Intent i){BroadcastReceiver b=all.get(i.action);if(b!=null&&!i.action.equals("epp.tbt.MAP"))b.onReceive(this,i);if(i.action.equals("epp.tbt.MAP"))last=i;}};
 static{OsmFork.atOnce=true;}
 static Intent last;static com.hkmc.cluster.NavigationCluster CL=new com.hkmc.cluster.NavigationCluster();static double FROM=700,EAST=0;static boolean OWN=true;
 static Object get(String f)throws Exception{java.lang.reflect.Field x=KorTbt.class.getDeclaredField(f);x.setAccessible(true);return x.get(null);}
 static void set(String f,Object v)throws Exception{java.lang.reflect.Field x=MapRead.class.getDeclaredField(f);x.setAccessible(true);x.set(null,v);}
 /** a question to the map as the app takes it: MapRead.onAsk's own checks, then the lookup and its answer (approval 168; until 0.0.1 the
  *  older drives held a copy of the checks, without approvals 37 and 45) */
 static void ask(Intent q)throws Exception{set("started",true);MapRead.onAsk(q);if(!busy)work();}
 /** approval 215: the lookup's answer LATE ms after the question (-Dlate=400: the car's average is 390 ms, its longest 1,704), as in the app: while
  *  one lookup runs a new question waits, the last one alone, and is taken up when that lookup's answer is out. 0: at once, as until 0.1.1 */
 static final long LATE=Long.getLong("late",0);private static boolean busy;
 /** the last lookup: whether one was made, and what it found */
 static boolean looked;static float[] found;
 private static void work()throws Exception{looked=false;found=null;java.lang.reflect.Field f=MapRead.class.getDeclaredField("ask");f.setAccessible(true);final MapRead.Ask a=(MapRead.Ask)f.get(null);f.set(null,null);if(a==null)return;
  // withosm: with the package's map where the car's own has no answer (MapRead.both), as in the car; else the car's own alone, as ever
  float[] r0=Boolean.getBoolean("withosm")?MapRead.both(a):MapRead.look(a);final float[] r=r0;looked=true;found=r;if(LATE<=0){answer(a,r);return;}
  busy=true;SimClock.later(LATE,a,new Runnable(){public void run(){busy=false;try{answer(a,r);work();}catch(Exception e){throw new RuntimeException(e);}}});}
 private static void answer(MapRead.Ask a,float[] r)throws Exception{java.lang.reflect.Method m=MapRead.class.getDeclaredMethod("answer",MapRead.Ask.class,float[].class);m.setAccessible(true);m.invoke(null,a,r);}
 static double lat(double n){return 37+n/6371000*180/Math.PI;}
 static void drive(String name,int icon,int idx,int type,int junction,int exit,String desc,String road,int[] angles,double target,int phoneError)throws Exception{
  System.out.println("== "+name+": type "+type+" '"+desc+"' '"+road+"'");String prev="";MapLib.calls=0;int n=0;
  for(double s=target-FROM;s<target-5;s+=14){
   // which link of the straight road north holds the car
   for(MapLib.L l:MapLib.R){double[] a=MapLib.N.get(l.a),b=MapLib.N.get(l.b);if(l.a.startsWith("m")&&l.b.startsWith("m")&&a[1]<=s&&b[1]>s){MapLib.at=l.id;MapLib.dir=1;MapLib.along=OWN?s-a[1]:-1;}}
   Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",lat(s)).putExtra(X+"LON",127.0+EAST/(6371000*Math.cos(Math.toRadians(37)))*180/Math.PI);g.putExtra(X+"HEADING",0);MapRead.position(g);
   last=null;int rem=(int)(target-s)+phoneError;rem=rem>100?rem/10*10:rem;
   KorTbt.seen(rem,rem+" m");int[] r=KorTbt.turn(icon,idx,type,0,junction,exit,rem,1,desc,road,angles);KorTbt.send(c);KorTbt.junction(CL,false,-1);
   if(last!=null){n++;ask(last);Thread.sleep(120);}
   String k=r[0]+" streets "+Integer.toBinaryString(r[1])+" dir "+r[2]*7.5+" far "+KorTbt.far;if(!k.equals(prev)){System.out.println("  >> at "+rem+" m: near "+k+" bar "+r[3]);prev=k;}
  }
  KorTbt.end(c);System.out.println("  picture calls "+MapLib.pics+" "+MapLib.asked);MapLib.pics=0;System.out.println("  asked "+n+" engine calls "+MapLib.calls);KorTbt.end(c);
 }
 static void fork(double l,double r,int cl,int kl,int cr,int kr){wipe();MapLib.CODE.clear();world();MapLib.node("m00",0,-2500);MapLib.node("m1",0,-420);MapLib.node("m2",0,0);MapLib.node("side",150,-420);
  double a=Math.toRadians(l),b=Math.toRadians(r);MapLib.node("L",300*Math.sin(a),300*Math.cos(a));MapLib.node("Q",300*Math.sin(b),300*Math.cos(b));
  MapLib.road("m00","m0");MapLib.road("m0","m1");MapLib.L in=MapLib.road("m1","m2");MapLib.road("m1","side");MapLib.L x=MapLib.road("m2","L"),y=MapLib.road("m2","Q");if(cl>0||kl>0)MapLib.code(in,x,cl,kl);if(cr>0||kr>0)MapLib.code(in,y,cr,kr);}
 static void world(){MapLib.N.clear();MapLib.R.clear();MapLib.node("m0",0,-900);}
 public static void main(String[] z)throws Exception{
  MapRead.Guard g=MapRead.Guard.open(c);g.begin();g.active();set("guard",g);set("ctx",c);
  boolean old=z.length>0&&z[0].equals("old");
  if(!old){FROM=1300;
   // keep left, into the underpass; no road attribute, as the car's log says
   fork(-14,4,1,1,3,12);drive("into the underpass, left branch",71,84,13,0,0,"1.2km","해솔, 한결, 다솜순환로",null,0,0);
   fork(-14,4,1,18,3,12);drive("phone 60 m off",71,87,13,0,0,"700m","다솜순환로, 나래교",null,0,60);
   fork(0,12,1,18,3,12);drive("beside the underpass, right",66,93,14,0,0,"2.2km","가람청사",null,0,0);
   fork(0,12,1,18,0,0);drive("only the underpass has a code, keep right",66,94,14,0,0,"","가람청사",null,0,0);
   fork(0,12,2,18,4,12);drive("beside an overpass",66,95,14,0,0,"","단비시장",null,0,0);
   fork(-2,12,2,18,4,12);drive("onto an overpass, keep left",71,96,13,0,0,"","",null,0,0);
   fork(0,12,0,0,0,0);drive("plain fork (stock drew 13 streets 3 there)",66,36,14,0,0,"3.9km","바사, 북가온IC",null,0,0);
   fork(-14,4,3,9,1,18);drive("beside the underpass, left",71,97,13,0,0,"","",null,0,0);
   fork(-14,4,0,0,3,12);drive("only the other way has a code",71,98,13,0,0,"","",null,0,0);
   fork(0,12,1,18,3,12);drive("no maneuver side: straight into it",65,99,3,0,0,"","",null,0,0);
   fork(0,12,1,18,3,12);drive("right turn here: never an underpass",67,100,2,0,0,"","",null,0,0);
   // the turn before: fork A at 0 m, the next fork B without a code 700 m on; the old distance comes first
   EAST=55;fork(-14,4,1,18,3,12);drive("position broadcast 55 m beside the road, engine place",71,110,13,0,0,"","",null,0,0);
   OWN=false;fork(-14,4,1,18,3,12);drive("the same without the engine place (1.3.4.1)",71,111,13,0,0,"","",null,0,0);
   EAST=0;fork(-14,4,1,18,3,12);drive("no engine place, good position",71,112,13,0,0,"","",null,0,0);OWN=true;return;}
  wipe();MapLib.CODE.clear();world();MapLib.node("m1",0,-300);MapLib.node("m2",0,-100);MapLib.node("m3",0,0);MapLib.node("m4",0,300);MapLib.node("w",-200,0);MapLib.node("e",200,20);MapLib.node("s1",80,-300);MapLib.node("s2",-80,-100);
  MapLib.road("m0","m1");MapLib.road("m1","m2");MapLib.road("m2","m3");MapLib.road("m3","m4");MapLib.road("m3","w");MapLib.road("m3","e");MapLib.road("m1","s1");MapLib.road("m2","s2");
  drive("left at a crossroads",71,1,1,0,0,"좌회전","가운대로",null,0,0);
  drive("right, phone gives angles",66,2,2,0,90,"우회전","가운대로",new int[]{90,0},0,0);
  drive("left, phone 60 m off",71,3,1,0,0,"좌회전","",null,0,60);
  wipe();MapLib.CODE.clear();world();MapLib.node("m1",0,0);MapLib.node("m2",0,400);MapLib.node("r",60,180);
  MapLib.road("m0","m1");MapLib.road("m1","m2",0,1,0,0);MapLib.road("m1","r");
  drive("road beside an underpass, no word",66,4,14,0,0,"오른쪽 방향","마루네거리",null,0,0);
  drive("into the underpass, no word",65,5,3,0,0,"직진","마루네거리",null,0,0);
  drive("into the underpass, word",65,6,3,0,0,"지하차도 진입","",null,0,0);
  wipe();MapLib.CODE.clear();world();MapLib.node("m1",0,0);MapLib.node("m2",0,400);MapLib.node("r",60,180);MapLib.road("m0","m1");MapLib.road("m1","m2",1,0,0,0);MapLib.road("m1","r");
  drive("road beside an overpass",66,7,50,0,0,"오른쪽 방향","",null,0,0);
  wipe();MapLib.CODE.clear();world();MapLib.node("m1",0,0);MapLib.node("m2",0,400);MapLib.node("r",70,180);MapLib.road("m0","m1",0,0,1,0);MapLib.road("m1","m2",0,0,1,0);MapLib.road("m1","r",0,0,0,1);
  drive("plain fork, keep right",66,8,14,0,0,"오른쪽 방향","",null,0,0);
  drive("motorway exit sent as a right turn",66,9,2,0,0,"우회전","",null,0,0);
  drive("rest area",65,10,3,0,0,"직진","다온휴게소",null,0,0);
  wipe();MapLib.CODE.clear();world();MapLib.node("m1",0,0);MapLib.node("e1",20,20);MapLib.node("n1",0,40);MapLib.node("w1",-20,20);MapLib.node("E",150,20);MapLib.node("NN",0,200);MapLib.node("WW",-150,20);
  MapLib.road("m0","m1");MapLib.road("m1","e1");MapLib.road("e1","n1");MapLib.road("n1","w1");MapLib.road("w1","m1");MapLib.road("e1","E");MapLib.road("n1","NN");MapLib.road("w1","WW");
  drive("roundabout, left exit",96,11,30,1,-90,"회전교차로 3시","",null,0,0);
  drive("roundabout, straight (type 0)",96,12,0,1,0,"회전교차로 직진","",null,0,0);
 }}
