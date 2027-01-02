package epp;
import android.content.*;
import com.hkmc.cluster.NavigationCluster;
/** 1.7.3, approvals 79, 81 and 82 (the CarPlay app's side; the map's side of 82: tests/sim MapT173). KorTbt and KorLanes alone, own clock.
 *  79: the guidance ends with the destination's flag up, 30 m or less left by its own distance: the 3 for 10 s (K7: 8 such ends at 23 to 30 m).
 *  81: the lanes of a crossroad passed straight before the turn shown: "전방교차로 2,3차로" in turn with the road's name; the switch.
 *  82: a plain turn's junction read ahead (KorTbt.next with 13 and side streets): its near picture has that shape from the start, until its own answer. */
public class V173{static int bad;static long t=9000000;static int hold=-1;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if(KorTbt.HOLD.equals(i.action))hold=i.x.get("ms");if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static StringBuilder cl=new StringBuilder();
 static NavigationCluster c=new NavigationCluster(){public void updateTBTInfo(int a,int b,float x,float d,int e,int f,int g,int h,int i){cl.append(" tbt "+a+"/"+b+"/"+x+"/"+e+"/"+f+"/"+g+"/"+i);}
  public void updateTPTurnListNew(byte[] b){cl.append(" list "+(b.length>2?b[2]&255:0));}public void updateTPCrossroadName(CrossroadName n){cl.append(" name ["+n.name+"]");}
  public void responseNaviAliveStatus(boolean b){cl.append(" alive "+b);}public void updateCluDataNew_14(int a,int b,int x,int d,int e){}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int btw=80;
 static int[] up(int idx,int type,int rem,int state,String road,long dt){t+=dt;KorTbt.between(btw);KorTbt.trip(-1);KorTbt.seen(rem,rem>0?rem+" m":"");ask=null;
  int[] r=KorTbt.turn(type==12?icon12:type==2?67:70,idx,type,0,0,0,rem,state,"",road,null,t);KorTbt.send(ctx);return r;}
 static int icon12=112;
 static String stop(long dt){t+=dt;cl.setLength(0);hold=-1;KorTbt.end(ctx);KorTbt.arrived(ctx,c,t);return cl.toString().trim();}
 static String s(int[] r){return r[0]+" streets "+r[1]+" dir "+r[2]+" bar "+r[3]+" far "+KorTbt.far+" busy "+KorTbt.busy+" fill "+KorTbt.fill;}
 static void fresh(){KorTbt.end(ctx);KorTbt.arrived(ctx,null,t);KorTbt.flagOver(99999);t+=60000;KorTbt.heading(10);}
 /** a guidance: a left turn (14) down to 3 m, then the destination (15) from 110 m down to m metres */
 static int[] dest(int m,String name){fresh();btw=0;int[] r=null;for(int d=200;d>3;d-=9)up(14,1,d,1,"좌회전",1000);up(14,1,3,1,"좌회전",1000);btw=115;
  for(int d=110;d>m;d-=7)r=up(15,12,d,1,name,1000);return up(15,12,m,1,name,1000);}
 static final String THREE="tbt 3/65535/-7.5/-3/15/15/-1";
 // ---- 82
 static int nid(){return ask==null?0:ask.getIntExtra("nid",0);}
 /** one update of turn idx (type) with the list's next turn (nType, nDist m after it, 0: none) */
 static int[] upN(int idx,int type,int rem,String road,int nType,int nDist,String nRoad,long dt){int[] r=up(idx,type,rem,1,road,dt);
  if(KorTbt.far>=64){KorTbt.none();if(nDist>0)KorTbt.ahead(1,nType==1?71:66,nType,0,0,0,nDist,nDist+"m",nRoad);}return r;}
 static int id()throws Exception{java.lang.reflect.Field f=KorTbt.class.getDeclaredField("askId");f.setAccessible(true);return f.getInt(null);}
 /** the right turn 6 from 300 m, the left turn after it nDist on; the map's answer about the next turn with each update from 200 m on: near, dir, far, roads */
 static int nidSeen;
 static void first(int nDist,int near,int dir,int far,int roads){fresh();btw=0;nidSeen=0;for(int m=300;m>=3;m-=9){upN(6,2,m,"가길",1,nDist,"나길",1000);if(nid()!=0){nidSeen=nid();if(m<=200&&(near!=0||far!=0))KorTbt.next(nid(),near,dir,far,-1,-1,roads,t);}}
  upN(6,2,3,"가길",1,nDist,"나길",1000);if(nid()!=0&&(near!=0||far!=0))KorTbt.next(nid(),near,dir,far,-1,-1,roads,t);}
 public static void main(String[] a)throws Exception{String e;int[] r;
  System.out.println("-- 79 the guidance ends with the destination's flag up");
  r=dest(24,"집");ck("the destination ahead at 24 m: its flag 112, as before",r[0]==112&&KorTbt.far==112&&KorTbt.busy==0,s(r));
  e=stop(400);ck("79 the end there: 3 for 10 s, the stock's frame, the list's 3, the name",e.contains(THREE)&&e.contains("list 3")&&e.contains("name [집]")&&e.startsWith("alive true")&&!e.contains("112")&&hold==10000,e+" hold "+hold);
  r=up(15,12,24,1,"집",40);ck("77 with it: the late update of the same turn 0.04 s after leaves the 3",r[0]==3&&KorTbt.far==3,s(r));
  e=stop(60);ck("   and the app's second end: the 3 again",e.contains(THREE),e);
  dest(30,"집");e=stop(400);ck("79 at 30 m: 3",e.contains(THREE),e);
  dest(31,"집");e=stop(400);ck("   at 31 m: nothing, as before",e.isEmpty(),e);
  dest(45,"집");e=stop(400);ck("   at 45 m (ended on the way): nothing",e.isEmpty(),e);
  icon12=113;dest(20,"집");e=stop(400);icon12=112;ck("79 the destination on the right (113): 3",e.contains(THREE),e);
  r=dest(20,"경유지");e=stop(400);ck("   a stopover (its blue flag 115): nothing after the end, as before",r[0]==115&&e.isEmpty(),s(r)+" / "+e);
  // the destination came up with the old turn's last metres and no distance of its own came (K7)
  fresh();btw=0;for(int d=200;d>3;d-=9)up(14,1,d,1,"좌회전",1000);up(14,1,3,1,"좌회전",1000);btw=113;r=up(15,12,3,1,"집",1000);r=up(15,12,3,1,"집",1000);e=stop(400);
  ck("   the destination up with the old turn's 3 m only (not its own distance): nothing, as before",e.isEmpty()&&KorTbt.busy==0,s(r)+" / "+e);
  dest(24,"집");r=up(15,12,24,5,"집",500);e=stop(400);ck("   a search (state 5) before the end: nothing",e.isEmpty(),e);
  dest(24,"집");stop(400);r=up(3,2,250,1,"새길",20);ck("   another guidance 0.02 s after the 3: its turn at once",r[0]!=3&&KorTbt.far!=3,s(r));

  System.out.println("-- 81 the lanes of a crossroad passed straight before the turn");
  KorLanes.wordsOn=Boolean.TRUE;fresh();btw=0;for(int d=300;d>=200;d-=10)r=up(20,2,d,1,"가운대로",1000);
  ck("a right turn, near picture up",r[3]>0&&KorTbt.on,s(r));
  // lane set 5: left-turn lane, two straight lanes to take, a right-turn lane
  KorLanes.begin();KorLanes.one(0,new int[]{-90},null);KorLanes.one(2,new int[]{0},null);KorLanes.one(2,new int[]{0},null);KorLanes.one(0,new int[]{90},null);KorLanes.end(5);
  ck("the set is not the right turn's, and its lanes to take lead straight on only",!KorLanes.fits(2,5)&&KorLanes.through(5),"fits "+KorLanes.fits(2,5)+" through "+KorLanes.through(5));
  KorTbt.junction(c,true,5);long t0=t;String n0=KorLanes.say("가운대로",t0),n1=KorLanes.say("가운대로",t0+3900),n2=KorLanes.say("가운대로",t0+4100),n3=KorLanes.say("가운대로",t0+6900),n4=KorLanes.say("가운대로",t0+7100);
  ck("81 the name 4 s, then \"전방교차로 2,3차로\" 3 s, then the name",n0.equals("가운대로")&&n1.equals("가운대로")&&n2.equals("전방교차로 2,3차로")&&n3.equals("전방교차로 2,3차로")&&n4.equals("가운대로"),n0+" | "+n1+" | "+n2+" | "+n3+" | "+n4);
  // the turn's own lanes: as since 1.7.1
  KorLanes.begin();KorLanes.one(0,new int[]{0},null);KorLanes.one(0,new int[]{0},null);KorLanes.one(2,new int[]{90},null);KorLanes.end(6);KorTbt.junction(c,true,6);
  n2=KorLanes.say("가운대로",t0+11200);ck("   the turn's own lanes: \"우회전 3차로\" as before",KorLanes.fits(2,6)&&!KorLanes.through(6)&&n2.equals("우회전 3차로"),n2);
  // a set whose lane to take turns left at a right turn: refused as before
  KorLanes.begin();KorLanes.one(2,new int[]{-90},null);KorLanes.one(0,new int[]{0},null);KorLanes.end(7);KorTbt.junction(c,true,7);
  n2=KorLanes.say("가운대로",t0+18200);ck("   a lane to take that turns left, at a right turn: no lane words, as before",!KorLanes.fits(2,7)&&!KorLanes.through(7)&&n2.equals("가운대로"),n2);
  // straight on and a turn in one lane to take: not "straight on only"
  KorLanes.begin();KorLanes.one(2,new int[]{0,-90},null);KorLanes.one(0,new int[]{90},null);KorLanes.end(8);
  ck("   a lane to take that leads straight on and left: not taken as the junction ahead",!KorLanes.through(8),"through "+KorLanes.through(8));
  // every lane good: no words (as for the turn's own lanes)
  KorLanes.begin();KorLanes.one(2,new int[]{0},null);KorLanes.one(2,new int[]{0},null);KorLanes.end(9);KorTbt.junction(c,true,9);
  n2=KorLanes.say("가운대로",t0+25200);ck("   all lanes to take: no words",n2.equals("가운대로"),n2);
  // the switches
  KorLanes.aheadOn=Boolean.FALSE;KorTbt.junction(c,true,5);n2=KorLanes.say("가운대로",t0+32200);ck("399 the junction ahead switched off: the name alone",n2.equals("가운대로"),n2);
  KorTbt.junction(c,true,6);n2=KorLanes.say("가운대로",t0+39200);ck("   the turn's own lanes as before",n2.equals("우회전 3차로"),n2);KorLanes.aheadOn=Boolean.TRUE;t0+=14000;
  KorLanes.wordsOn=Boolean.FALSE;KorTbt.junction(c,true,5);n2=KorLanes.say("가운대로",t0+32200);ck("247 lane words off: none for the junction ahead",n2.equals("가운대로"),n2);
  KorTbt.junction(c,true,6);n2=KorLanes.say("가운대로",t0+39200);ck("   nor for the turn's own",n2.equals("가운대로"),n2);
  KorLanes.wordsOn=Boolean.TRUE;
  // a keep right (14) with the leftmost lane straight on to take (K7): the junction ahead
  KorLanes.begin();KorLanes.one(2,new int[]{0},null);KorLanes.one(0,new int[]{90},null);KorLanes.end(10);
  ck("   keep right, the left lane straight on to take: the junction ahead",!KorLanes.fits(14,10)&&KorLanes.through(10),"fits "+KorLanes.fits(14,10));
  ck("   four lanes: 15 characters",(KorLanes.lead(KorLanes.THROUGH)+"2,3,4,5차로").length()==15,KorLanes.lead(KorLanes.THROUGH)+"2,3,4,5차로");

  System.out.println("-- 82 a plain turn's junction read ahead");
  final int ROADS=2065,DIR=36;
  // A: the shape ahead, then the turn comes up
  first(250,13,DIR,0,ROADS);ck("the next turn is asked about with the turn ahead",nidSeen!=0,"nid "+nidSeen);
  btw=250;r=up(9,1,3,1,"나길",1000);
  ck("82 the next turn comes up with the old 3 m: its near picture at once (approval 72) with the map's shape",r[0]==13&&r[1]==ROADS&&r[2]==DIR&&r[3]>0,s(r));
  r=up(9,1,240,1,"나길",1000);ck("82 its own distance: the same shape, no plain shape between",r[0]==13&&r[1]==ROADS&&r[2]==DIR&&r[3]>0,s(r));
  for(int m=232;m>=176;m-=8)r=up(9,1,m,1,"나길",1000);ck("82 8 s on without an answer of its own: the shape stays (not 5 s only)",r[0]==13&&r[1]==ROADS&&r[2]==DIR,s(r));
  KorTbt.answer(id(),13,2049,DIR,t);r=up(9,1,168,1,"나길",1000);ck("82 its own answer (other side streets) takes its place",r[1]==2049&&r[2]==DIR,s(r));
  for(int m=160;m>=110;m-=8)r=up(9,1,m,1,"나길",1000);ck("102 (1.7.8) and that one stands to the turn, not 5 s only",r[0]==13&&r[1]==2049&&r[2]==DIR,s(r));
  // B: without the shape: as until 1.7.2.2
  first(250,0,0,0,0);btw=250;r=up(9,1,3,1,"나길",1000);int plain=r[1];int[] r2=up(9,1,240,1,"나길",1000);
  ck("no answer ahead: the phone's plain shape, as before",r[0]==13&&plain!=ROADS&&r2[1]==plain,s(r)+" / "+s(r2));
  // C: Naver Map gives the turn a new number on the way
  first(250,13,DIR,0,ROADS);btw=250;up(9,1,3,1,"나길",1000);for(int m=240;m>=150;m-=10)r=up(9,1,m,1,"나길",1000);
  btw=250;r=up(11,1,142,1,"나길",1000);ck("82 the turn under a new number (the same turn): the shape goes with it",r[0]==13&&r[1]==ROADS&&r[2]==DIR,s(r));
  for(int m=134;m>=70;m-=8)r=up(11,1,m,1,"나길",1000);ck("82 8 s after the new number, still no own answer: still the shape",r[0]==13&&r[1]==ROADS,s(r));
  KorTbt.answer(id(),13,2049,DIR,t);r=up(11,1,60,1,"나길",1000);ck("   the own answer to the new number takes its place",r[1]==2049,s(r));
  // D: 700 m between the turns: not taken
  first(700,13,DIR,0,ROADS);btw=700;r=up(9,1,3,1,"나길",1000);r=up(9,1,690,1,"나길",1000);for(int m=640;m>=300;m-=20)r=up(9,1,m,1,"나길",1000);
  ck("82 700 m between the two turns: the shape ahead is not taken",r[3]>0&&r[1]!=ROADS,s(r));
  // E: the way onto a motorway found for the same turn stands (160 to 162); the shape does not take its place
  fresh();btw=0;int f1=0,f2=0;for(int m=300;m>=3;m-=9){upN(6,2,m,"가길",2,250,"나길",1000);if(nid()!=0&&m<=200){KorTbt.next(nid(),0,12,161,-1,-1,0,t);KorTbt.next(nid(),13,12,0,-1,-1,ROADS,t);}}
  KorTbt.none();f1=KorTbt.ahead(1,66,2,0,0,0,250,"250m","나길");
  ck("82 a way onto a motorway (161) and then a shape for the same next turn: the 161 stays in the list",f1==161,"next far "+f1);
  btw=250;up(9,2,3,1,"나길",1000);r=up(9,2,240,1,"나길",1000);ck("   the turn comes up: far 161 as before, the near picture the phone's plain one",KorTbt.far==161&&r[1]!=ROADS,s(r));
  // F: the shape first, the way in found later: the way in takes its place
  fresh();btw=0;for(int m=300;m>=3;m-=9){upN(6,2,m,"가길",2,250,"나길",1000);if(nid()!=0&&m<=200&&m>100)KorTbt.next(nid(),13,12,0,-1,-1,ROADS,t);if(nid()!=0&&m<=100)KorTbt.next(nid(),0,12,161,-1,-1,0,t);}
  KorTbt.none();f1=KorTbt.ahead(1,66,2,0,0,0,250,"250m","나길");ck("82 the shape first, a way in found after it: 161",f1==161,"next far "+f1);
  // G: a shape for a turn that is no plain left or right turn (keep left 13): not taken
  fresh();btw=0;for(int m=300;m>=3;m-=9){up(6,2,m,1,"가길",1000);KorTbt.none();KorTbt.ahead(1,71,13,0,0,0,250,"250m","나길");if(nid()!=0&&m<=200)KorTbt.next(nid(),13,DIR,0,-1,-1,ROADS,t);}
  btw=250;up(9,13,3,1,"나길",1000);r=up(9,13,240,1,"나길",1000);ck("   a shape for a keep left: not taken",r[1]!=ROADS,s(r));
  // H: the guidance ends while a shape is held: nothing of it in the next guidance
  first(250,13,DIR,0,ROADS);btw=250;up(9,1,3,1,"나길",1000);up(9,1,240,1,"나길",1000);fresh();btw=0;for(int m=300;m>=200;m-=10)r=up(9,1,m,1,"나길",1000);
  ck("   after the guidance ended: the same turn number in a new guidance has no shape",r[1]!=ROADS,s(r));
  System.out.println(bad==0?"V173 ok":"V173 "+bad+" WRONG");System.exit(bad==0?0:1);}}
