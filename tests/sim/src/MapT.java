package epp;import android.content.*;import java.util.*;
/** 1.5.9.8, the map's side through the package's own classes: the way onto a motorway at a plain turn, and the turn after the one ahead */
public class MapT{static int bad,idx=0;static double car;static Intent lastAnswer;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static Context c=new Context(){@Override public void sendBroadcast(Intent i){if(i.action.equals("epp.tbt.MAP")){ask=i;return;}if(i.action.equals("epp.tbt.MAPR"))lastAnswer=i;BroadcastReceiver b=all.get(i.action);if(b!=null)b.onReceive(this,i);}};
 static Intent ask;static com.hkmc.cluster.NavigationCluster CL=new com.hkmc.cluster.NavigationCluster();
 static void at(double s){car=s;for(MapLib.L l:MapLib.R){double[] a=MapLib.N.get(l.a),b=MapLib.N.get(l.b);if(l.a.startsWith("m")&&l.b.startsWith("m")&&a[1]<=s&&b[1]>s){MapLib.at=l.id;MapLib.dir=1;MapLib.along=s-a[1];}}
  Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",Sim.lat(s)).putExtra(X+"LON",127.0);g.putExtra(X+"HEADING",0);MapRead.position(g);}
 /** one update of the phone at rem metres before the turn at north 0, with the list's next turn; the map answers */
 static int[] frame(int icon,int type,int rem,String road,int nIcon,int nType,int nDist,String nRoad)throws Exception{at(-rem);ask=null;lastAnswer=null;KorTbt.seen(rem,rem+" m");KorTbt.between(0);KorTbt.trip(-1);
  int[] r=KorTbt.turn(icon,idx,type,0,0,0,rem,1,"",road,null);KorTbt.send(c);KorTbt.junction(CL,false,-1);
  if(KorTbt.far>=64){KorTbt.none();if(nType>=0)KorTbt.ahead(1,nIcon,nType,0,0,0,nDist,nDist+"m",nRoad);}
  if(ask!=null)Sim.ask(ask);
  Thread.sleep(420);return r;}
 static void clear(){Sim.wipe();MapLib.CODE.clear();MapLib.N.clear();MapLib.R.clear();MapLib.PICS.clear();MapLib.PIC=new long[]{-43,0,0,0,3};MapLib.node("m0",0,-3000);MapLib.node("m1",0,0);MapLib.road("m0","m1");}
 static MapLib.L in(){return MapLib.R.get(0);}
 static int x(String k){return lastAnswer==null?-99:lastAnswer.getIntExtra(k,0);}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",c);KorTbt.heading(0);
  System.out.println("code from "+KorTbt.class.getProtectionDomain().getCodeSource().getLocation().getPath());
  // ---- A. right turn onto a slip road that the stock's map marks as the way onto an urban expressway
  clear();MapLib.node("m2",0,500);MapLib.node("R",300,40);MapLib.node("W",-300,0);MapLib.road("m1","m2");MapLib.L ramp=MapLib.road("m1","R");MapLib.road("m1","W");MapLib.ncode(in(),ramp,3,13);
  idx=3;int[] r=null;String seq="";int prev=-1;for(int m=640;m>=30;m-=30){r=frame(70,2,m,"다솜순환로",-1,-1,0,"");if(KorTbt.far!=prev){seq+=" "+m+"m:far"+KorTbt.far;prev=KorTbt.far;}}
  ck("A right turn, the map's code says way onto an expressway to the right: far 161 after two lookups (640, 610 m), to the end",seq.equals(" 640m:far70 580m:far161"),seq.trim());
  ck("A the near picture stays the junction's (13 with its side streets)",r[0]==13&&r[1]!=0&&r[3]>0,"display "+r[0]+" streets "+Integer.toBinaryString(r[1])+" bar "+r[3]);
  // ---- B. the same turn without the code, and with a code to the other side
  clear();MapLib.node("m2",0,500);MapLib.node("R",300,40);MapLib.node("W",-300,0);MapLib.road("m1","m2");ramp=MapLib.road("m1","R");MapLib.road("m1","W");
  idx=6;seq="";prev=-1;for(int m=640;m>=300;m-=30){r=frame(70,2,m,"r",-1,-1,0,"");if(KorTbt.far!=prev){seq+=" "+m+"m:far"+KorTbt.far;prev=KorTbt.far;}}
  ck("B no code: the phone's picture",seq.equals(" 640m:far70"),seq.trim());
  clear();MapLib.node("m2",0,500);MapLib.node("R",300,40);MapLib.node("W",-300,0);MapLib.road("m1","m2");ramp=MapLib.road("m1","R");MapLib.road("m1","W");MapLib.ncode(in(),ramp,3,9);
  idx=9;seq="";prev=-1;for(int m=640;m>=300;m-=30){r=frame(70,2,m,"r",-1,-1,0,"");if(KorTbt.far!=prev){seq+=" "+m+"m:far"+KorTbt.far;prev=KorTbt.far;}}
  ck("B the code points left at a right turn: not taken",seq.equals(" 640m:far70"),seq.trim());
  clear();MapLib.node("m2",0,500);MapLib.node("R",300,40);MapLib.node("R2",300,-40);MapLib.road("m1","m2");ramp=MapLib.road("m1","R");MapLib.L r2=MapLib.road("m1","R2");MapLib.ncode(in(),ramp,3,13);MapLib.ncode(in(),r2,3,13);
  idx=12;seq="";prev=-1;for(int m=640;m>=300;m-=30){r=frame(70,2,m,"r",-1,-1,0,"");if(KorTbt.far!=prev){seq+=" "+m+"m:far"+KorTbt.far;prev=KorTbt.far;}}
  ck("B two ways to the right with such a code: not taken",seq.equals(" 640m:far70"),seq.trim());
  clear();MapLib.node("m2",0,500);MapLib.node("R",300,40);MapLib.node("W",-300,0);MapLib.road("m1","m2");ramp=MapLib.road("m1","R");MapLib.L lw=MapLib.road("m1","W");MapLib.ncode(in(),lw,2,9);
  idx=15;seq="";prev=-1;for(int m=640;m>=300;m-=30){r=frame(71,1,m,"r",-1,-1,0,"");if(KorTbt.far!=prev){seq+=" "+m+"m:far"+KorTbt.far;prev=KorTbt.far;}}
  ck("B left turn, way onto a motorway to the left: 162",seq.contains("far162"),seq.trim());
  // ---- C. after that right turn, 362 m on: the road beside an underpass (the stock's HUD list there: 161, 84)
  clear();MapLib.node("m2",0,500);MapLib.node("R",362,0);MapLib.node("W",-300,0);MapLib.node("U",700,20);MapLib.node("S",690,-40);MapLib.road("m1","m2");ramp=MapLib.road("m1","R");MapLib.road("m1","W");MapLib.ncode(in(),ramp,3,13);
  MapLib.L under=MapLib.road("R","U"),side=MapLib.road("R","S");MapLib.code(ramp,under,1,1);MapLib.code(ramp,side,3,12);
  idx=18;seq="";prev=-1;int nprev=-1;String nseq="";for(int m=640;m>=40;m-=30){r=frame(70,2,m,"우회전",66,14,362,"라온청, 가온종합유통단지");int nf=KorTbt.far<64?0:KorTbt.ahead(1,66,14,0,0,0,362,"362m","라온청, 가온종합유통단지");if(KorTbt.far!=prev){seq+=" "+m+"m:far"+KorTbt.far;prev=KorTbt.far;}if(nf!=nprev){nseq+=" "+m+"m:next"+nf;nprev=nf;}}
  ck("C this turn: 161",seq.contains("far161"),seq.trim());
  ck("C the turn after it, asked ahead from the slip road: the list's next picture becomes 84 (road beside the underpass)",nseq.endsWith("next84")&&nseq.startsWith(" 640m:next66"),nseq.trim());
  ck("C the answer carried it: near 46 to the right",x("ntype")==46&&x("ndir")==12&&x("nid")!=0,"ntype "+x("ntype")+" ndir "+x("ndir"));
  // the car takes the turn: the next turn comes up on the slip road, 340 m before the fork
  int last=40;idx=21;MapLib.N.put("mR0",new double[]{0,0});
  r=frame2(66,14,last,362);ck("C the turn comes up with the old 40 m: far picture only",r[3]==0,"bar "+r[3]);
  r=frame2(66,14,340,362);ck("C its own distance: 84 at once, before any answer of its own",KorTbt.far==84&&r[0]==46&&r[2]==12&&r[3]>0,"far "+KorTbt.far+" display "+r[0]+" dir "+r[2]+" bar "+r[3]);
  // ---- D. the turn ahead is a fork by the stock's code; the turn after it is another such fork on the way taken
  clear();MapLib.node("m2",0,400);MapLib.node("L",-80,300);MapLib.node("L2",-160,600);MapLib.node("LL",-300,900);MapLib.node("LR",-140,900);MapLib.L m12=MapLib.road("m1","m2"),l=MapLib.road("m1","L");MapLib.code(in(),l,1,1);MapLib.code(in(),m12,3,12);
  MapLib.L l2=MapLib.road("L","L2"),ll=MapLib.road("L2","LL"),lr=MapLib.road("L2","LR");MapLib.code(l2,ll,2,1);MapLib.code(l2,lr,4,12);
  double d1=Math.hypot(80,300)+Math.hypot(80,300);idx=30;nseq="";nprev=-1;for(int m=900;m>=40;m-=30){r=frame(71,13,m,"다솜순환로",71,13,(int)d1,"나래교");int nf=KorTbt.far<64?0:KorTbt.ahead(1,71,13,0,0,0,(int)d1,(int)d1+"m","나래교");if(nf!=nprev){nseq+=" "+m+"m:next"+nf;nprev=nf;}}
  ck("D underpass fork (91), and 620 m after it on the left branch an overpass fork: the list's next becomes 88 once both are within 1200 m",KorTbt.far==91&&nseq.contains("next88")&&nseq.startsWith(" 900m:next71"),"far "+KorTbt.far+" | "+nseq.trim());
  // ---- E. the turn ahead is a plain fork without a code: until 1.6.8 nothing was asked of it for the next. 1.6.9 (approval 40): a plain
  // fork of two ways, the same in two lookups, gives the way on the phone's side (right, to Q), and an underpass's or overpass's answer
  // for the next turn is taken from there: 84, the road beside the underpass to the right, as the phone says keep right again
  clear();MapLib.node("m2",0,400);MapLib.node("Q",70,300);MapLib.node("Q2",140,600);MapLib.node("QL",0,900);MapLib.node("QR",280,900);MapLib.road("m1","m2");MapLib.L q=MapLib.road("m1","Q"),q2=MapLib.road("Q","Q2"),ql=MapLib.road("Q2","QL"),qr=MapLib.road("Q2","QR");MapLib.code(q2,ql,1,1);MapLib.code(q2,qr,3,12);
  idx=33;nseq="";nprev=-1;for(int m=600;m>=40;m-=40){r=frame(66,14,m,"가람청사",66,14,(int)d1,"다음");int nf=KorTbt.far<64?0:KorTbt.ahead(1,66,14,0,0,0,(int)d1,(int)d1+"m","다음");if(nf!=nprev){nseq+=" "+m+"m:next"+nf;nprev=nf;}}
  ck("E keep right at a fork without a code, an underpass fork after it: the next picture becomes 84 from the plain fork's right way (approval 40; until 1.6.8 it stayed the phone's)",nseq.startsWith(" 600m:next66")&&nseq.endsWith("next84"),nseq.trim());
  System.out.println(bad==0?"MapT ok":"MapT PROBLEMS "+bad);System.exit(bad==0?0:1);}
 /** on the slip road east of the junction: rem metres before its end at R (362 m east) */
 static int[] frame2(int icon,int type,int rem,int len)throws Exception{double e=len-rem;for(MapLib.L l:MapLib.R)if(l.a.equals("m1")&&l.b.equals("R")){MapLib.at=l.id;MapLib.dir=1;MapLib.along=Math.max(0,e);}
  Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",Sim.lat(0)).putExtra(X+"LON",127.0+Math.max(0,e)/(6371000*Math.cos(Math.toRadians(37)))*180/Math.PI);g.putExtra(X+"HEADING",90);MapRead.position(g);
  ask=null;lastAnswer=null;KorTbt.seen(rem,rem+" m");KorTbt.between(len);KorTbt.trip(-1);int[] r=KorTbt.turn(icon,idx,type,0,0,0,rem,1,"","라온청, 가온종합유통단지",null);KorTbt.send(c);KorTbt.junction(CL,false,-1);return r;}
}
