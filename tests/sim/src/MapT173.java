package epp;import android.content.*;import java.io.*;import java.util.*;
/** 1.7.3, approval 82: a plain left or right turn that follows the turn ahead within 600 m: its junction is read ahead from the way the turn
 *  ahead takes (MapRead.shape), sent with the answers (ntype 13, nroads, ndir), and the turn's near picture has that shape from the start
 *  (KorTbt.next, preHold). The map's side and the CarPlay side together, real time, MapT168's helpers. Also where it must NOT come: a way
 *  onto a motorway at that turn (160 to 162, approval 42) stays, more than 600 m between the turns, two junctions the walk cannot tell apart. */
public class MapT173{static int bad;static long gap=420;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static ByteArrayOutputStream got;static void catchLog(){got=new ByteArrayOutputStream();android.util.Log.out=new PrintStream(got,true);}
 static String logged()throws Exception{android.util.Log.out=null;return got.toString("UTF-8");}
 static int x(String k){return MapT168.lastAnswer==null?-99:MapT168.lastAnswer.getIntExtra(k,0);}
 static void answer()throws Exception{Intent q=MapT168.ask;if(q==null)return;Sim.ask(q);}
 /** the car real metres before the turn at north 0 (turn k, type), the list's next turn nType nDist m after it */
 static int[] frame(int k,int type,int real,String road,int nType,int nDist,String nRoad)throws Exception{MapT168.at(-real);MapT168.ask=null;MapT168.lastAnswer=null;KorTbt.seen(real,real+" m");KorTbt.between(0);KorTbt.trip(-1);
  int[] r=KorTbt.turn(type==1?71:66,k,type,0,0,0,real,1,"",road,null);KorTbt.none();if(nType>=0)KorTbt.ahead(1,nType==1?71:66,nType,0,0,0,nDist,nDist+"m",nRoad);KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);
  answer();Thread.sleep(gap);return r;}
 /** after the right turn, on the road east from m1 to R (len m): east metres along it, the phone saying shown for the turn k at R */
 static int[] frameE(int k,int type,double east,int shown,int len,String road)throws Exception{for(MapLib.L l:MapLib.R)if(l.a.equals("m1")&&l.b.equals("R")){MapLib.at=l.id;MapLib.dir=1;MapLib.along=Math.max(0,east);}
  Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",Sim.lat(0)).putExtra(X+"LON",127.0+Math.max(0,east)/(6371000*Math.cos(Math.toRadians(37)))*180/Math.PI);g.putExtra(X+"HEADING",90);MapRead.position(g);
  MapT168.ask=null;MapT168.lastAnswer=null;KorTbt.seen(shown,shown+" m");KorTbt.between(len);KorTbt.trip(-1);int[] r=KorTbt.turn(type==1?71:66,k,type,0,0,0,shown,1,"",road,null);KorTbt.none();KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);
  answer();Thread.sleep(gap);return r;}
 /** a crossroads at m1 (north 0): on north to m2, west W, east to R len m on; at R: north RN, south RS, on east RE */
 static MapLib.L world(int len)throws Exception{MapT168.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");MapLib.node("m2",0,500);MapLib.node("W",-300,0);MapLib.node("R",len,0);MapLib.road("m1","m2");MapLib.road("m1","W");MapLib.L e=MapLib.road("m1","R");
  MapLib.node("RN",len,300);MapLib.node("RS",len,-300);MapLib.node("RE",len+300,0);MapLib.road("R","RN");MapLib.road("R","RS");MapLib.road("R","RE");return e;}
 static String s(int[] r){return r[0]+" streets "+r[1]+" dir "+r[2]+" bar "+r[3]+" far "+KorTbt.far;}
 static int count(String log,String what){int n=0;for(int i=log.indexOf(what);i>=0;i=log.indexOf(what,i+1))n++;return n;}
 /** towards the right turn at m1 from 640 m by 30 m, the next turn nType nDist on: the answers' ntype / nroads / ndir / nfar at the end, the list's next far picture */
 static int nextFar;
 static String approach(int k,int nType,int nDist)throws Exception{int[] r=null;for(int m=640;m>=40;m-=30){r=frame(k,2,m,"가길",nType,nDist,"나길");}
  nextFar=KorTbt.ahead(1,nType==1?71:66,nType,0,0,0,nDist,nDist+"m","나길");return "ntype "+x("ntype")+" nroads "+x("nroads")+" ndir "+x("ndir")+" nfar "+x("nfar");}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);gap=Long.getLong("gap",420);MapT168.gap=gap;
  System.out.println("code from "+KorTbt.class.getProtectionDomain().getCodeSource().getLocation().getPath());String w,log;int[] r;
  System.out.println("-- A right turn, 300 m on a left turn at a crossroads");
  world(300);catchLog();w=approach(10,1,300);log=logged();
  ck("A the answers carry the next turn's junction: 13, side streets, to the left (36)",x("ntype")==13&&x("nroads")>0&&x("ndir")==36&&x("nfar")==0,w);
  ck("A read once (1.1.2, approval 353; twice until 1.1.1), taken, then no more readings (one line each, with the time)",count(log,"-> shape 13 streets")==1&&count(log," taken took ")==1&&log.contains("ms turn"),""+count(log,"-> shape 13 streets")+" lines, taken "+count(log," taken took "));
  ck("A the CarPlay side has it for the next turn",log.contains("EPP-TBT next turn 1+300: shape ahead 13 streets "+x("nroads")+" dir 36"),"");
  int roads=x("nroads");
  catchLog();r=frameE(13,1,5,40,300,"나길");ck("A the left turn comes up with the old 40 m: its near picture with the map's shape at once (1.7.8, approval 103)",r[0]==13&&r[1]==roads&&r[2]==36&&r[3]>0,s(r));
  r=frameE(13,1,10,290,300,"나길");String first=s(r);log=logged();
  ck("A its own distance: the near picture with the map's shape at once, before any answer of its own",r[0]==13&&r[1]==roads&&r[2]==36&&r[3]>0&&log.contains("the map's answer from before, 13 streets "+roads+" dir 36"),first);
  /* 1.1.1 (approval 329): its own answer comes with the first lookup, so the line may stand in the log before */ catchLog();for(int e=30;e<=150;e+=20)r=frameE(13,1,e,300-e,300,"나길");log+=logged();
  ck("A the turn's own answer: the same junction, the same shape, no change on the display",r[0]==13&&r[1]==roads&&r[2]==36&&log.contains("ahead shape 13 streets "+roads+" dir 36, own 13 streets "+roads+" dir 36, same 1"),s(r)+" | "+(log.contains("ahead shape")?log.substring(log.indexOf("ahead shape"),Math.min(log.length(),log.indexOf("ahead shape")+90)).replace("\n"," "):"no line"));

  MapT168.rest();System.out.println("-- B the same, the next turn's left way is the way onto a motorway (the stock's code: 162): approval 42 stays");
  MapLib.L e=world(300);MapLib.L rn=null;for(MapLib.L l:MapLib.R)if(l.a.equals("R")&&l.b.equals("RN"))rn=l;MapLib.ncode(e,rn,2,9);
  catchLog();w=approach(20,1,300);log=logged();
  ck("B the way in is answered (162), no shape in its place",x("nfar")==162&&x("ntype")==0&&x("nroads")==0&&nextFar==162,w+" list "+nextFar);
  ck("B no shape taken for it",count(log," taken took ")==0&&!log.contains("shape ahead 13"),"shape lines "+count(log,"-> shape 13 streets")+" / "+count(log,"-> no shape"));
  r=frameE(23,1,5,40,300,"나길");r=frameE(23,1,10,290,300,"나길");ck("B the turn comes up: far 162 as until 1.7.2.2",KorTbt.far==162,s(r));

  MapT168.rest();System.out.println("-- C 700 m between the two turns: nothing read ahead");
  world(700);catchLog();w=approach(30,1,700);log=logged();
  ck("C no shape lookups, nothing in the answers",x("ntype")==0&&x("nroads")==0&&count(log,"shape")==0,w+" shape lines "+count(log,"shape"));

  MapT168.rest();System.out.println("-- D two crossroads 18 m apart where the phone says 300 m: the walk cannot tell which");
  world(291);MapLib.node("R2",309,0);MapLib.node("R2N",309,300);MapLib.node("R2S",309,-300);MapLib.node("R2E",700,0);
  {MapLib.L re=null;for(MapLib.L l:MapLib.R)if(l.a.equals("R")&&l.b.equals("RE"))re=l;MapLib.R.remove(re);MapLib.road("R","R2");MapLib.road("R2","R2N");MapLib.road("R2","R2S");MapLib.road("R2","R2E");}
  catchLog();w=approach(40,1,300);for(int i=0;i<40&&count(logged0()," given up took ")==0;i++)frame(40,2,40,"가길",1,300,"나길");log=logged();
  ck("D no shape in the answers",x("ntype")==0&&x("nroads")==0,w);
  ck("D given up after 8 lookups, no more after that",count(log," given up took ")==1&&count(log," taken took ")==0,"given up "+count(log," given up took ")+(log.contains("no shape")?" | "+log.substring(log.indexOf("-> no shape"),Math.min(log.length(),log.indexOf("-> no shape")+80)).replace("\n"," "):""));
  r=frameE(43,1,5,40,291,"나길");r=frameE(43,1,10,281,291,"나길");ck("D the turn comes up with the phone's plain shape, as until 1.7.2.2",r[0]==13&&r[3]>0&&!log.contains("shape ahead 13"),s(r));

  MapT168.rest();System.out.println("-- E the next turn is a right turn 250 m on, two ways to the right at its junction, 90 and 70 degrees: the nearest to the right angle (1.1.2, approval 343)");
  world(250);MapLib.node("RS2",350,-280);MapLib.road("R","RS2");catchLog();w=approach(50,2,250);log=logged();
  ck("E two ways to the turn's side, 20 degrees apart: the one at 90",x("ntype")==13&&x("ndir")==12&&x("nroads")>0&&count(log," taken took ")==1,w);
  MapT168.rest();world(250);MapLib.node("RS2",300,-284);MapLib.road("R","RS2");catchLog();w=approach(55,2,250);log=logged();
  ck("E two ways to the turn's side, 10 degrees apart: no shape",x("ntype")==0&&count(log," taken took ")==0,w);

  MapT168.rest();System.out.println("-- F the turn ahead is itself the way onto a motorway (161), a plain left turn 300 m after it");
  e=world(300);{MapLib.L in=MapLib.R.get(0);MapLib.ncode(in,e,3,13);}
  catchLog();w=approach(60,1,300);log=logged();
  ck("F this turn's 161 as before, and the next turn's shape with it",KorTbt.far==161&&x("far")==161&&x("ntype")==13&&x("nroads")>0,"far "+KorTbt.far+" answer far "+x("far")+" "+w);

  MapT168.rest();System.out.println("-- G a geometry read that throws in the reading ahead: the turn ahead's answer still comes");
  e=world(300);MapLib.GTHROW=e.id;catchLog();w=approach(70,1,300);MapLib.GTHROW=0;log=logged();
  ck("G the reading ahead gives up for this turn, once, and the lookups go on",count(log,"shape error IllegalStateException, given up")==1&&!log.contains("lookup error")&&!log.contains("stopped"),"errors "+count(log,"shape error")+" lookup errors "+count(log,"lookup error"));
  ck("G the turn ahead's own junction is still answered",x("type")==13&&x("roads")>0&&x("ntype")==0,"type "+x("type")+" roads "+x("roads")+" "+w);
  System.out.println(bad==0?"MapT173 ok":"MapT173 PROBLEMS "+bad);System.exit(bad==0?0:1);}
 static String logged0()throws Exception{return got.toString("UTF-8");}
}
