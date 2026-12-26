package epp;import android.content.*;import java.util.*;
/** one trip from start to end through the shipped classes */
public class Drive{static int frames,bad,up,ups,idx=0;static Random R=new Random(Integer.getInteger("seed",7));static String mode;static int near0=-1,nearAt,picAt,pic,farSeen;static boolean log=true;
 static com.hkmc.cluster.NavigationCluster CL=new com.hkmc.cluster.NavigationCluster(){public void updateCluDataNew_14(int a,int b,int x,int d,int e){if(b==65535){if(up==0)no("picture taken down twice");up=0;}else{if(up!=0)no("picture put up twice");up=a;ups++;}}};
 static void no(String s){bad++;System.out.println("    PROBLEM "+s);}
 /** the phone's distance from the turn before to this one (approval 172); 0: it told none */
 static int btw;static boolean after;
 static int[] frame(int icon,int type,int rem,int state,String desc,String road)throws Exception{Sim.last=null;if(rem>=0)KorTbt.seen(rem,rem>0?rem+" m":"");KorTbt.between(btw);int[] r=KorTbt.turn(icon,idx,type,0,0,0,rem,state,desc,road,null);KorTbt.send(Sim.c);KorTbt.junction(CL,false,-1);frames++;
  if(Sim.last!=null)Sim.ask(Sim.last);
  Thread.sleep(Long.getLong("ms",60));return r;}
 static double car=-2000;static void at(double s){car=s;for(MapLib.L l:MapLib.R){double[] a=MapLib.N.get(l.a),b=MapLib.N.get(l.b);if(l.a.startsWith("m")&&l.b.startsWith("m")&&a[1]<=s&&b[1]>s){MapLib.at=l.id;MapLib.dir=1;MapLib.along=s-a[1];}}
  Intent g=new Intent("x");String X="com.hkmc.telematics.gis.extra.";g.putExtra(X+"LAT",Sim.lat(s)).putExtra(X+"LON",127.0);g.putExtra(X+"HEADING",0);MapRead.position(g);}
 static void clear(){MapLib.CODE.clear();MapLib.N.clear();MapLib.R.clear();MapLib.PICS.clear();MapLib.PIC=new long[]{-43,0,0,0,3};MapLib.node("m0",0,-3000);}
 static void cross(){clear();MapLib.node("m1",0,0);MapLib.node("e",200,0);MapLib.node("w",-200,0);MapLib.node("m2",0,400);MapLib.road("m0","m1");MapLib.road("m1","e");MapLib.road("m1","w");MapLib.road("m1","m2");}
 /** fork at 0 with the stock's codes */
 static void fork(int cl,int kl,int cr,int kr,long[] p){clear();MapLib.node("m1",0,-420);MapLib.node("side",150,-420);MapLib.node("m2",0,0);MapLib.node("L",-73,291);MapLib.node("Q",62,293);MapLib.road("m0","m1");MapLib.L in=MapLib.road("m1","m2");MapLib.road("m1","side");MapLib.L x=MapLib.road("m2","L"),y=MapLib.road("m2","Q");if(cl>0)MapLib.code(in,x,cl,kl);if(cr>0)MapLib.code(in,y,cr,kr);if(p!=null)MapLib.PIC=p;}
 /** overpass that only the road's own mark tells; number at the fork before or nowhere */
 static void mark(boolean before){clear();MapLib.node("m1",0,-60);MapLib.node("s1",80,60);MapLib.node("m2",0,0);MapLib.node("u",-130,400);MapLib.node("r",90,180);MapLib.L in=MapLib.road("m0","m1");MapLib.road("m1","s1");MapLib.L a=MapLib.road("m1","m2");MapLib.road("m2","u",1,0,0,0);MapLib.road("m2","r");if(before)MapLib.PICS.put(in.id+">"+a.id,new long[]{0,11,12058,12059,4});}
 static void exit(){clear();MapLib.node("m1",0,-900);MapLib.node("m2",0,0);MapLib.node("L",0,600);MapLib.node("Q",73,291);MapLib.road("m0","m1");MapLib.L in=MapLib.road("m1","m2");MapLib.road("m2","L");MapLib.ecode(in,MapLib.road("m2","Q"),3,11);MapLib.PIC=new long[]{0,11,10114,10115,3};}
 static int noise;
 static void leg(String n,int icon,int type,int from,int road,String desc,String name,int wFar,int wNear,int wAt,int wPic)throws Exception{leg(n,icon,type,from,0,road,desc,name,wFar,wNear,wAt,wPic);}
 static void leg(String n,int icon,int type,int from,int to,int road,String desc,String name,int wFar,int wNear,int wAt,int wPic)throws Exception{MapLib.KIND=road;idx++;btw=from+noise;near0=-1;nearAt=picAt=pic=0;farSeen=0;int lastBar=999,pictures=0;String seq="";int prev=-1,farPrev=-1;
  for(double d=from;d>to+3;d-=R.nextInt(4)+11){at(-d);int rem=(int)d+noise;if(rem<1)rem=1;rem=rem>100?rem/10*10:rem;last=rem;
   for(int k=0;k<2;k++){int[] r=frame(icon,type,rem,1,desc,name);boolean near=r[3]>0;
    if(KorTbt.far!=farPrev){seq+=" "+rem+"m:far"+KorTbt.far;farPrev=KorTbt.far;}
    int s=near?r[0]:0;if(s!=prev){if(s>0)seq+=" "+rem+"m:near"+s;prev=s;}
    if(near){if(nearAt==0)nearAt=rem;near0=r[0];if(r[3]<10||r[3]>100)no("bar "+r[3]);if(r[3]>lastBar)no("bar grows "+lastBar+" -> "+r[3]+" at "+rem);lastBar=after?999:r[3];after=false;}else if(nearAt>0)no("near picture lost at "+rem);
    if(KorTbt.busy!=0)no("distance blank at "+rem);
    if(up>0&&!near)no("enlarged picture without the near one");if(up>0&&pic==0){pic=up;picAt=rem;}if(up==0&&pic>0)no("enlarged picture lost at "+rem);}}
  farSeen=KorTbt.far;boolean map=!mode.equals("nomap");
  if(map){if(farSeen!=wFar)no("far "+farSeen+" not "+wFar);if(near0!=wNear)no("near "+near0+" not "+wNear);int nv=(Integer)Sim.get("nearV");int wGrown=wAt>0?KorTbt.grown(wAt,wAt>=500,nv):0;if(wAt>0&&Math.abs(nearAt-wGrown)>20&&Math.abs(nearAt-KorTbt.grown(wAt,wAt>=500,KMH))>20)no("near from "+nearAt+" not "+wGrown+" ("+wAt+" at "+nv+" km/h)");boolean nc=(Boolean)Sim.get("nearCar");if(near0>0){nears++;if(nc)byCar++;if(nc&&Math.abs(nv-KMH)>8)no("speed "+nv+" not "+KMH);speeds+=" "+nv+(nc?"c":"p");}if(pic!=wPic)no("enlarged "+pic+" not "+wPic);if(pic>0&&picAt!=nearAt)no("enlarged at "+picAt+", near at "+nearAt);}
  System.out.printf("%2d %-34s far %3d  near %3d from %4d m  enlarged %s%n      %s%n",idx,n,farSeen,near0,nearAt,pic==0?"-":pic+" from "+picAt+" m",seq);}
 public static void main(String[] z)throws Exception{mode=z.length>0?z[0]:"map";noise=z.length>1?Integer.parseInt(z[1]):0;MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",Sim.c);
  System.out.println("code from "+KorTbt.class.getProtectionDomain().getCodeSource().getLocation().getPath()+" "+MapRead.class.getProtectionDomain().getCodeSource().getLocation().getPath());
  if(mode.equals("nomap"))MapLib.DEAD=true;
  long[] U={0,11,12163,12165,3};boolean dead=mode.equals("nomap");
  // before the route: the phone has a turn, the car is still in the car park
  cross();at(-500);idx=1;for(int i=0;i<6;i++){int[] r=frame(67,2,0,1,"","");if(r[0]!=0||KorTbt.far!=0)no("a picture before the route");}for(int i=0;i<6;i++){int[] r=frame(67,2,30,6,"","");if(r[0]!=0)no("a picture on the way to the route");}System.out.println(" 0 car park: blank");idx=0;
  cross();leg("right turn",67,2,420,5,"우회전","라온로",67,13,350,0);
  // the next turn comes with the old one's last metres for 5 s
  cross();idx++;btw=noise>0?129+noise:0;int blank=0,filled=0,known=0;for(int i=0;i<40;i++){at(-129-(39-i)*6.25);int[] r=frame(71,1,last,1,"좌회전","여울로");if(KorTbt.fill>0){filled++;if(KorTbt.fill!=btw)no("stand-in "+KorTbt.fill+" not "+btw);}else if(last>30&&i*Long.getLong("ms",60)>2400)known++;else if(r[3]>0)no("near picture with the old distance");if(KorTbt.busy!=0)blank++;if(up>0)no("enlarged");}after=known>0;if(blank+filled+known!=40)no("old distance shown "+(40-blank-filled-known));System.out.println("   old turn's distance repeated: blank "+blank+" of 40"+(filled>0?", the way between the turns in its place "+filled:"")+(known>0?", taken for the new turn's own "+known+" (known limit: more than 30 m, repeated for longer than 3 s)":"")+", far "+KorTbt.far);idx--;
  leg("left turn after it, from 129 m",71,1,129,5,"좌회전","여울로",71,13,0,0);
  fork(1,1,3,12,U);leg("underpass, by the stock's code",71,13,1150,5,"","아라대로",91,46,350,dead?0:12163);
  cross();leg("left turn",71,1,230,5,"좌회전","",71,13,0,0);
  mark(true);leg("overpass by mark, number 60 m before",71,13,900,5,"","나래교",88,44,350,12058);
  mark(false);leg("overpass by mark, no number",71,13,700,5,"","",88,44,350,0);
  cross();leg("right turn on an urban expressway",67,2,900,1,"우회전","",67,13,550,0);
  fork(1,1,3,12,U);leg("underpass on an urban expressway",71,13,1100,1,"","",91,46,550,12163);
  fork(1,18,3,12,U);leg("beside the underpass, keep right",66,14,800,5,"","가람청사",84,46,350,12163);
  cross();leg("U-turn",64,4,600,5,"유턴","",64,31,350,0);
  exit();leg("motorway exit right",66,14,1300,0,"","북가온IC",164,17,1050,10114);
  cross();leg("left turn after the exit",71,1,500,5,"좌회전","",71,13,350,0);
  // rerouting in the middle of an underpass approach
  fork(1,1,3,12,U);leg("underpass, left at 200 m",71,13,700,200,5,"","",91,46,350,12163);
  for(int i=0;i<10;i++){int[] r=frame(71,13,190,3,"","");if(KorTbt.busy!=9)no("not shown as searching");if(up!=0)no("enlarged picture stays while rerouting");}System.out.println("   rerouting: searching shown, enlarged picture away");
  idx--;cross();leg("new route, same number: left turn",71,1,300,5,"좌회전","",71,13,0,0);
  cross();leg("stopover",12,12,500,5,"경유지","",115,-1,0,0);
  cross();leg("destination",112,12,400,5,"목적지","",112,-1,0,0);
  idx++;int[] e=frame(112,12,0,2,"","");System.out.println("   arrived: "+KorTbt.far);KorTbt.end(Sim.c);KorTbt.junction(CL,false,-1);if(up!=0)no("enlarged picture stays after the end");
  System.out.println("sim speed "+KMH+" km/h; near pictures "+nears+", by the car's speed "+byCar+":"+speeds);System.out.println("frames "+frames+" enlarged up "+ups+" PROBLEMS "+bad);System.exit(bad==0?0:1);}
 static int last,nears,byCar;static String speeds="";static final int KMH=(int)Math.min(140,Math.round(12.5*3600/(2*Long.getLong("ms",60))));}
