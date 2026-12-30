package epp;
import android.content.*;import com.hkmc.cluster.NavigationCluster;import com.hkmc.usm.USMManager;import java.lang.reflect.*;import java.util.*;
/** 1.1.0, KorTbt with a clock of its own; the roads are made up. Approvals 310 (the phone guides and its route does not come: the search picture), 318
 *  (the car's unit once in 5 s; a turn told while it was the next one goes with its question as "known"), 320 (the far picture while the turn is held). */
public class V110{static int bad;static long t=9000000;static Intent ask;static int id;static String out="";static int[] r;static List<Integer> holds=new ArrayList<Integer>();static List<String> sent=new ArrayList<String>();
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static Context held=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.HOLD".equals(i.action))holds.add(i.getIntExtra("ms",-1));}};
 static NavigationCluster cl=new NavigationCluster(){public void responseNaviAliveStatus(boolean b){sent.add("alive "+b);}public void updateTBTInfo(int a,int b,float c,float d,int e,int f,int g,int h,int i){sent.add(a+" "+b+" "+c+" "+d+" "+e+" "+f+" "+g+" "+h+" "+i);}
  public void updateTPTurnListNew(byte[] b){sent.add("hud "+Arrays.toString(b));}};
 static void ck(String what,boolean ok,Object got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int fi(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getInt(null);}
 static void up(int idx,int type,int rem,int nType,int nDist,long dt)throws Exception{t+=dt;KorTbt.seen(rem,rem+" m");KorTbt.between(idx==12?380:0);KorTbt.trip(-1);r=KorTbt.turn(type==2?67:71,idx,type,0,0,0,rem,1,"",idx<9?"가길":"나길",null,t);ask=null;KorTbt.send(ctx);id=ask==null?0:ask.getIntExtra("id",0);
  if(KorTbt.far>=64){KorTbt.none();if(nDist>0)KorTbt.ahead(1,71,nType,0,0,0,nDist,"","나길");}KorTbt.junction(null,false,0);out=r[0]+"/"+r[1]+"/"+r[2]+" bar "+r[3]+" far "+KorTbt.far;}
 /** the phone says that it guides, at t; then its app's timer */
 static void on()throws Exception{sent.clear();holds.clear();KorTbt.asks(t);}
 static void tick(long ms,boolean own){t+=ms;KorTbt.searching(held,cl,own,t);}
 static final String PIC="9 65535 0.0 0.0 -3 15 15 0 -1",NONE="0 0 0.0 0.0 -1 0 0 0 -1";
 static boolean shown(){return sent.contains(PIC);}
 public static void main(String[] a)throws Exception{KorTbt.places=Boolean.FALSE;KorTbt.heading(0);
  System.out.println("-- 310: the phone guides, its route does not come");
  KorTbt.guiding(false,t);on();tick(3000,false);ck("after 3 s: 9 as the stock's search, on the cluster and the HUD, the car's own idle frames held back",sent.equals(Arrays.asList("alive true",PIC,"hud [-14, 1, 9, 0, 0]"))&&holds.equals(Arrays.asList(12000)),sent+" "+holds);
  tick(1000,false);tick(1000,false);ck("it stands: nothing more is sent",sent.size()==3&&holds.size()==1,sent.size()+" "+holds);
  for(int i=0;i<9;i++)tick(1000,false);ck("the hold goes on in time",holds.equals(Arrays.asList(12000,12000)),holds);
  KorTbt.guiding(true,t);ck("the route is here: nothing is taken down (its own pictures come), the hold ends",sent.size()==3&&holds.get(holds.size()-1)==0,sent.size()+" "+holds);
  tick(1000,false);ck("  a late tick changes nothing",sent.size()==3,sent.size());
  KorTbt.guiding(false,t);on();tick(3000,false);KorTbt.guiding(false,t);ck("the phone has stopped: the app clears the cluster itself, the hold ends",shown()&&!sent.contains(NONE)&&holds.get(holds.size()-1)==0,sent+" "+holds);
  tick(1000,false);ck("  and no tick after it",sent.size()==3,sent.size());
  on();tick(3000,false);KorTbt.gone();ck("the link goes: taken down",sent.contains(NONE)&&sent.contains("alive false")&&holds.get(holds.size()-1)==0,sent);
  on();tick(3000,true);ck("the car's own navigation guides: not shown",sent.isEmpty()&&holds.isEmpty(),sent);
  tick(1000,false);ck("  its guidance is over: shown",shown(),sent);int n=sent.size();tick(1000,true);ck("  and it begins again: nothing is sent over its pictures, the hold ends",sent.size()==n&&holds.get(holds.size()-1)==0,holds);KorTbt.gone();
  KorTbt.guiding(true,t);on();tick(5000,false);ck("a guidance that runs already: nothing",sent.isEmpty(),sent);KorTbt.guiding(false,t);
  on();t+=110;KorTbt.guiding(false,t);tick(3000,false);ck("the phone takes the guidance back after 0.11 s (Kakao Navi): nothing",sent.isEmpty(),sent);
  // the app's timer: 3 s, then every second, 180 s at most
  List<Runnable> later=android.os.Handler.later;KorSet.shift=0;later.clear();com.daudio.app.dipo.e.u.cluster=cl;KorTbt.gone();KorTbt.asks();n=later.size();ck("the phone says that it guides: one timer",n==1,n);
  sent.clear();Runnable x=later.remove(0);x.run();ck("  over: the app's cluster has the picture, the timer goes on",shown()&&later.size()==1,sent+" "+later.size());
  KorTbt.asks();ck("  the phone says it once more: the timer before it counts no more",later.size()==2,later.size());n=sent.size();later.remove(0).run();ck("  (nothing sent, not set again)",later.size()==1&&sent.size()==n,later.size());
  Field f=KorTbt.class.getDeclaredField("asksAt");f.setAccessible(true);f.setLong(null,System.nanoTime()/1000000L-KorTbt.WAIT_MOST_MS);later.remove(0).run();
  ck("after 180 s: taken down, no more timer",sent.contains(NONE)&&later.isEmpty(),sent.size()+" "+later.size());com.daudio.app.dipo.e.u.cluster=null;KorTbt.gone();
  System.out.println("-- 318: the car's unit");
  USMManager.asked=0;USMManager.unit=0;int u=0;for(int i=0;i<30;i++)u+=KorTbt.carUnit(ctx,t+i*160);ck("30 times within 4.6 s: asked once",USMManager.asked==1&&u==0,USMManager.asked);
  USMManager.unit=1;ck("changed to miles: 5 s later at most",KorTbt.carUnit(ctx,t+4999)==0&&KorTbt.carUnit(ctx,t+5000)==1&&USMManager.asked==2,USMManager.asked);
  System.out.println("-- 318: a turn the map told while it was the next one");
  for(int k=0;k<2;k++){KorTbt.end(ctx);t+=60000;KorTbt.guiding(true,t);for(int m=290;m>=5;m-=15){up(6,2,m,13,400,900);int q=ask==null?0:ask.getIntExtra("nid",0);if(k==1&&q!=0)KorTbt.next(q,46,36,0,-1,-1,0,t);}
   up(9,13,390,0,0,900);up(9,13,380,0,0,900);boolean w=ask.getBooleanExtra("known",false);ck(k==0?"nothing told: not known":"an underpass told: its question says so",id!=0&&w==(k==1),out+" known "+w);
   if(k==1){up(12,13,370,0,0,900);ck("  also under the turn's new number",id!=0&&ask.getBooleanExtra("known",false),out);KorTbt.guiding(false,t);}}
  System.out.println("-- 320: Kakao Navi's leap with the old number");
  KorTbt.end(ctx);t+=60000;for(int m=600;m>=20;m-=20){up(50,13,m,0,0,900);if(id!=0)KorTbt.answer(id,46,0,36,t);}up(50,13,12,0,0,900);int far=KorTbt.far;
  up(50,13,280,0,0,300);ck("the picture is held, and the map's far one with it (until 1.0.99 the phone's 71)",far==91&&KorTbt.far==91&&r[0]==46,out);up(50,13,279,0,0,200);ck("  as before from the next update on",KorTbt.far==91,out);
  KorTbt.end(ctx);t+=60000;for(int m=600;m>=20;m-=20)up(60,13,m,0,0,900);up(60,13,12,0,0,900);up(60,13,280,0,0,300);ck("without the map's answer: the phone's own, as before",KorTbt.far==71,out);
  System.out.println(bad==0?"V110 ok":"V110 WRONG "+bad);System.exit(bad==0?0:1);}}
