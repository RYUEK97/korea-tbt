package epp;
import android.content.*;
import com.hkmc.cluster.NavigationCluster;
/** 1.7.2.2, approvals 77 and 78: the picture after a guidance that ends on the last turn before the destination. Scenes as on the K7: the app's end, the phone's late update(s) about the same turn, the app's end again */
public class V1722{static int bad;static long t=9000000;static int hold=-1,holds0,bar=-9;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if(KorTbt.HOLD.equals(i.action)){hold=i.x.get("ms");if(hold==0)holds0++;}if(KorTbt.ACTION.equals(i.action))bar=i.x.get("bar");}};
 static StringBuilder cl=new StringBuilder();
 static NavigationCluster c=new NavigationCluster(){public void updateTBTInfo(int a,int b,float x,float d,int e,int f,int g,int h,int i){cl.append(" tbt "+a+"/"+b+"/"+x+"/"+e+"/"+f+"/"+g+"/"+i);}
  public void updateTPTurnListNew(byte[] b){cl.append(" list "+(b.length>2?b[2]&255:0));}public void updateTPCrossroadName(CrossroadName n){cl.append(" name ["+n.name+"]");}
  public void responseNaviAliveStatus(boolean b){cl.append(" alive "+b);}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int[] up(int idx,int type,int rem,int state,String road,long dt){t+=dt;KorTbt.between(80);KorTbt.trip(rem+10);KorTbt.seen(rem,rem>0?rem+" m":"");
  int[] r=KorTbt.turn(type==12?112:type==2?67:70,idx,type,0,0,0,rem,state,"",road,null,t);KorTbt.send(ctx);return r;}
 static String stop(long dt){t+=dt;cl.setLength(0);hold=-1;KorTbt.end(ctx);KorTbt.arrived(ctx,c,t);return cl.toString().trim();}
 static String s(int[] r){return r[0]+" bar "+r[3]+" far "+KorTbt.far+" busy "+KorTbt.busy+" fill "+KorTbt.fill+" name "+KorTbt.name;}
 /** a guidance up to m metres before turn 14, the destination gap m after it (icon: the app's picture of it) */
 static void drive(int m,int gap,int icon,String name){KorTbt.end(ctx);KorTbt.arrived(ctx,null,t);t+=60000;KorTbt.heading(10);holds0=0;
  for(int d=300;d>=m;d-=8)up(14,1,d,1,"좌회전",1000);up(14,1,m,1,"좌회전",1000);KorTbt.none();KorTbt.ahead(1,icon,12,0,0,0,gap,"",name);}
 static final String THREE="tbt 3/65535/-7.5/-3/15/15/-1",FLAG="tbt 112/65535/0.0/-3/0/15/-1";
 static boolean kept(int[] r){return r[0]==3&&r[3]==0&&KorTbt.far==3&&KorTbt.busy==1&&KorTbt.fill==0&&"집".equals(KorTbt.name)&&KorTbt.frame(3,0)==2;}
 public static void main(String[] a){String e;int[] r;
  drive(16,10,112,"집");e=stop(400);
  ck("78 the end: 3 without a distance, frame as the stock's, list 3, name, on",e.contains(THREE)&&e.contains("list 3")&&e.contains("name [집]")&&e.startsWith("alive true")&&!e.contains("112")&&hold==10000,e+" hold "+hold);
  r=up(14,1,11,1,"좌회전",40);ck("77 the late update 0.04 s after: the 3 stays",kept(r)&&holds0==0&&bar==-1,s(r)+" bar sent "+bar);
  r=up(14,1,11,1,"좌회전",40);ck("77 a second one (K7)",kept(r)&&holds0==0,s(r));
  e=stop(60);ck("77 the app's second end: the same picture again, never let go",e.contains(THREE)&&hold==10000&&holds0==0,e);
  e=stop(10);ck("   a third end with nothing between: none anew (as before)",e.isEmpty(),e);
  drive(16,10,112,"집");stop(400);r=up(14,1,16,1,"좌회전",10);ck("77 the very same metres again (K7)",kept(r),s(r));e=stop(30);ck("   and its end",e.contains(THREE),e);
  // a new trip 27 s later begins with the old turn's number and metres (K7): the compass, as after any end
  KorTbt.flagOver(99999);r=up(14,1,16,1,"좌회전",27000);ck("new trip 27 s later, still the old turn: compass",r[0]==8,s(r));r=up(3,2,28,1,"우회전",200);r=up(3,2,84,1,"우회전",700);ck("   its first turn",r[0]==13||r[0]==67,s(r));
  // what takes the picture down at once
  drive(16,10,112,"집");stop(400);r=up(2,2,250,1,"새길",20);ck("another turn 0.02 s after: at once",r[0]==13&&r[3]>0&&holds0==1,s(r));
  drive(16,10,112,"집");stop(400);r=up(14,2,16,1,"좌회전",20);ck("the same number, another kind: at once",r[0]!=3&&holds0==1,s(r));
  drive(16,10,112,"집");stop(400);r=up(14,1,16,1,"다른길",20);ck("the same number and kind, another road: at once",r[0]!=3&&holds0==1,s(r));
  drive(16,10,112,"집");stop(400);r=up(14,1,240,1,"좌회전",20);ck("the same turn but 240 m ahead (a new route): at once",r[0]==13&&r[3]>0&&holds0==1,s(r));
  drive(16,10,112,"집");stop(400);r=up(14,1,16,5,"좌회전",20);ck("a search (state 5): 9 at once",r[0]==9&&holds0==1,s(r));
  drive(16,10,112,"집");stop(400);up(14,1,12,1,"좌회전",40);r=up(2,2,250,1,"새길",30);ck("another turn after an ignored one: at once, with its name",r[0]==13&&r[3]>0&&holds0==1&&"새길".equals(KorTbt.name),s(r));
  drive(16,10,112,"집");stop(400);up(14,1,12,1,"좌회전",40);r=up(14,1,9,1,"좌회전",990);ck("the same turn still told 1.03 s after the end: the guidance goes on",r[0]==13&&holds0==1,s(r));
  // pictures
  drive(16,10,113,"집");e=stop(400);ck("78 destination on the right (113): 3",e.contains(THREE),e);
  drive(16,30,112,"집");e=stop(400);ck("78 30 m between: 3",e.contains(THREE),e);
  drive(16,31,112,"집");e=stop(400);ck("   31 m: nothing, as before",e.isEmpty(),e);
  drive(16,10,112,"경유지");e=stop(400);ck("78 a stopover keeps its blue flag",e.contains("tbt 115/65535/0.0/-3/0/15/-1")&&e.contains("list 115"),e);
  r=up(14,1,11,1,"좌회전",40);ck("77 the stopover's flag stays too",r[0]==115&&KorTbt.far==115&&KorTbt.frame(115,0)==0&&holds0==0,s(r));
  // no picture at the end: nothing changes
  drive(16,400,112,"집");e=stop(400);r=up(14,1,11,1,"좌회전",40);ck("ended far from the destination: nothing, the late update as before",e.isEmpty()&&r[0]!=3,e+" / "+s(r));
  // the destination ahead as a turn of its own (phone state 1, type 12) and arrived (state 2): as before
  drive(16,10,112,"집");stop(400);KorTbt.end(ctx);t+=60000;for(int d=90;d>40;d-=10)r=up(15,12,d,1,"집",1000);ck("the destination ahead: 112 as before",r[0]==112,s(r));r=up(15,12,20,2,"집",1000);ck("state 2: 3 as before",KorTbt.far==3,s(r));
  System.out.println(bad==0?"V1722 ok":"V1722 "+bad+" WRONG");System.exit(bad==0?0:1);}}
