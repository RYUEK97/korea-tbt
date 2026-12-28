package epp;
import android.content.*;import com.hkmc.cluster.NavigationCluster;import java.nio.file.*;import java.util.*;import java.util.regex.*;
/** 1.6.0001: the recorded drive and the map's road kinds as recorded (the car's road, the road into the turn: EPP-MAP "road ..." lines, which the
 *  car logs only when they change; kept per question) and the car's speed (EPP-TBT "kmh N car"), so that the near picture's distance
 *  by the road into the turn runs on recorded drives too (the records before 1.6 have no link type: nothing of it fires there).
 *  Every update of a recorded drive through the delivered package's own classes, with the map answers the car gave then. mode: real (answers as recorded,
 *  a picture for each underpass, overpass and exit), none (no map), reroute (every 40th update the phone looks for a new route) */
public class Fin16{
 static Map<Integer,int[]> into=new HashMap<>();
 /** the last "road into the turn" line: the car logs it only when it changes; a question with a "lanes before turn" line had that walk, so without a
  *  line of its own it takes the last one */
 static int[] lastInto;static int carRoad=-1,carLink=-1,roads;
 static String hh="";static int bad,up,ups,downs,turns,nears,ends,blanks,answers,lanesOff,worstUs;static List<String> pics=new ArrayList<>();static Map<String,Integer> kinds=new TreeMap<>();static Set<Integer> NEAR=new HashSet<>(Arrays.asList(13,17,18,19,20,31,32,43,44,45,46,178,183));
 /** the road pictures KorFork has for a keep */
 static final java.util.List<Integer> KEEPS=java.util.Arrays.asList(10001,10016,10046,10193,10320);
 static void no(String s){bad++;if(bad<8)System.out.println("   PROBLEM "+hh+" "+s);}
 static NavigationCluster c=new NavigationCluster(){public void updateCluDataNew_14(int a,int b,int x,int d,int e){if(b==65535){if(up==0)no("a clear with nothing up");up=0;downs++;pics.add(hh+" off");}else{if(up==a)no("sent twice");up=a;ups++;pics.add(hh+" on "+a+"/"+b);}}};
 static Context ctx=new Context(){public void sendBroadcast(Intent i){}};
 static int zBusy,realCur,zeros,zeroBad,zeroPic,zUp;static int[] zPrev;static int oldReal=-1,oldCur=-1,oldM=-1,lastM=-1,staleShown;static boolean stale;static boolean near0(int[] o){return o[3]>0;}
 /** 0.4.0 (approval 131): the car's place and the junctions found for certain, as recorded (the versions before have neither) */
 static Map<Integer,double[]> CAND=new HashMap<>(),SURE=new HashMap<>();static java.lang.reflect.Method NAV,NODE,LIST;static{try{NAV=KorTbt.class.getDeclaredMethod("nav",double.class,double.class,int.class,long.class);NODE=KorTbt.class.getDeclaredMethod("node",int.class,double.class,double.class);LIST=KorTbt.class.getDeclaredMethod("list",int.class);}catch(Exception e){}}
 static void node(int id,int cur,int ty,int j,int e)throws Exception{if(NODE==null)return;for(int rn=0;rn<200;rn++){double[] n=SURE.get((((cur*64+ty)*31+j)*31+e+rn*1000003)*2+1);if(n!=null){NODE.invoke(null,id,n[0],n[1]);return;}}}
 /** the answers read ahead ("next ... ->"), with -Dpre=true (237: without them a plain arrow came before an overpass that the car had right) */
 static int PRE;static int ask()throws Exception{java.lang.reflect.Field f=KorTbt.class.getDeclaredField("askId");f.setAccessible(true);return f.getInt(null);}
 static Matcher m(String p,String l){Matcher m=P.computeIfAbsent(p,Pattern::compile).matcher(l);return m.find()?m:null;}static Map<String,Pattern> P=new HashMap<>();
 static java.io.PrintStream TR;static{try{String f=System.getProperty("tr");if(f!=null)TR=new java.io.PrintStream(f);}catch(Exception e){}}static boolean TRIP=Integer.getInteger("trip",0)>0;static int TRIPMODE=Integer.getInteger("trip",0);static long t00=-1;static int realTrip;static int tripOf(long t){if(TRIPMODE==3)return realTrip;if(t00<0)t00=t;return TRIPMODE==2?20000:(int)(3000017-(t-t00)/100);}static int compassLate,btw,fills,compass,nearsHere;static boolean OLD=Boolean.getBoolean("old");static int cnt,hudCalls,rows1,rows2,asks,flags;static int pIdOf(){try{java.lang.reflect.Field f=KorTbt.class.getDeclaredField("pId");f.setAccessible(true);return f.getInt(null);}catch(Exception e){return 0;}}static int icon(int t){return t==12?112:t==10?112:t==11?112:70;}static int nextAt(Map<Integer,Object[]> mv,int cur,int n,int count){int i=cur+n;if(cur<0||i>=count)return 0;Object[] w=mv.get(i);if(w==null)return 0;int d=w.length>6?(Integer)w[6]:0;if(d<=0)return 0;int nt=(Integer)w[0];return KorTbt.ahead(n,icon(nt),nt,(Integer)w[1],(Integer)w[2],(Integer)w[5],d,(String)w[3],(String)w[4]);}static long fillAt=-1,fillLong;
 static long tNow;static java.lang.reflect.Method ARR;static{try{ARR=KorTbt.class.getDeclaredMethod("arrived",Context.class,NavigationCluster.class,long.class);ARR.setAccessible(true);}catch(Exception e){}}
 /** 1.7.2.2: with the record's own clock (approval 77); older code has no clock there */
 static void arrive(long t)throws Exception{if(ARR!=null)ARR.invoke(null,ctx,c,t);else KorTbt.arrived(ctx,c);}
 /** 1.7.2.2 (approval 77): the app's first end (CarPlay's navigation mode off) is in the record only as our "arrived: flag" line with "flag gives way" at most 100 ms after it:
  *  put before the update that took the flag down (the two run on threads of their own, so its first lines can stand before the flag's) */
 static List<String> early(List<String> ls){List<String> o=new ArrayList<>(ls);for(int j=0;j<o.size();j++){if(!o.get(j).contains("arrived: flag gives way"))continue;int f=j-1;while(f>=0&&j-f<60&&!o.get(f).contains("arrived: flag 1"))f--;if(f<0||j-f>=60)continue;int u=j-1;while(u>=0&&j-u<80&&!o.get(u).contains("updateTBTInfo mManeuverType["))u--;if(u<0||j-u>=80)continue;o.add(u,o.get(u).substring(0,18)+" REPLAY early end");j++;}return o;}
 /** 0.0.2 (approval 150): the lanes' arrows as the record has them ("way", a bit for each of KorLane's arrows from straight on), so that the picture
  *  by the lanes (KorFork) runs in the replay too; which of a lane's arrows is on the route the old records do not tell: all count */
 static int[] ways(String hex){int w=Integer.parseInt(hex,16),n=0;int[] r=new int[Integer.bitCount(w)];for(int k=0;k<8;k++)if((w>>k&1)!=0)for(int d=-180;d<=180;d+=45)if(KorLane.icon(d)==k+1){r[n++]=d;break;}return n==r.length?r:Arrays.copyOf(r,n);}
 public static void main(String[] a)throws Exception{String mode=a[1];KorTbt.heading(15);
  int st=0,ba=0,cur=-1,li=0,n=0;String str="";boolean app=false;Map<Integer,Object[]> mv=new HashMap<>();String desc="",road="";int type=0,side=0,jn=0,ex=0;Map<Integer,int[]> ans=new HashMap<>();long t0=System.nanoTime();
  for(String l:early(Files.readAllLines(Paths.get(a[0])))){Matcher m=m("^[01]\\d-[0-3]\\d (\\d\\d):(\\d\\d):(\\d\\d)\\.(\\d+)",l);if(m==null)continue;long t=((Integer.parseInt(m.group(1))*60+Integer.parseInt(m.group(2)))*60+Integer.parseInt(m.group(3)))*1000L+Integer.parseInt(m.group(4));hh=l.substring(6,18);tNow=t;Matcher q;
  try{
   if(l.endsWith("REPLAY early end")){KorTbt.end(ctx);int z0=com.hkmc.cluster.NavigationCluster.calls.size();arrive(t);System.out.println("EARLY END "+hh+" "+com.hkmc.cluster.NavigationCluster.calls.subList(z0,com.hkmc.cluster.NavigationCluster.calls.size()));if(up!=0)no("a picture left after guidance ended");}
   else if((q=m("onRouteGuidanceUpdate => mRouteGuidanceState (\\d+)",l))!=null){st=Integer.parseInt(q.group(1));if(st==0){nearsHere=0;KorTbt.end(ctx);int z0=com.hkmc.cluster.NavigationCluster.calls.size();arrive(tNow);if(com.hkmc.cluster.NavigationCluster.calls.size()>z0){flags++;System.out.println("FLAG "+hh+" "+com.hkmc.cluster.NavigationCluster.calls.subList(z0,com.hkmc.cluster.NavigationCluster.calls.size()));}KorTbt.none();ends++;if(up!=0)no("a picture left after guidance ended");}}
   else if((q=m("onRouteGuidanceUpdate => mDistanceRemaing (\\d+)",l))!=null)realTrip=Integer.parseInt(q.group(1));
   else if((q=m("onRouteGuidanceUpdate => mDistanceToNextManeuver (\\d+)",l))!=null)ba=Integer.parseInt(q.group(1));
   else if((q=m("onRouteGuidanceUpdate => mDistanceToNextManeuverDisplayStr (.*)",l))!=null)str=q.group(1).trim();
   else if((q=m("onRouteGuidanceUpdate => mRouteGuidanceManeuverCurrentList\\[0\\] (\\d+)",l))!=null)cur=Integer.parseInt(q.group(1));
   else if((q=m("onRouteGuidanceUpdate => mRouteGuidanceManeuverCount (\\d+)",l))!=null)cnt=Integer.parseInt(q.group(1));
   else if((q=m("onRouteGuidanceUpdate => mLaneGuidanceCurrentIndex (\\d+)",l))!=null)li=Integer.parseInt(q.group(1));
   else if((q=m("onRouteGuidanceUpdate => mLaneGuidanceBeingShownInApp (\\w+)",l))!=null)app=q.group(1).equals("true");
   else if((q=m("mManeuverDescription (.*), itemCount",l))!=null)desc=q.group(1);
   else if((q=m("ManeuverUpdate => mManeuverType (\\d+)",l))!=null)type=Integer.parseInt(q.group(1));
   else if((q=m("mJunctionElementExitAngle (-?\\d+)",l))!=null)ex=Integer.parseInt(q.group(1));
   else if((q=m("mAfterManeuverRoadName (.*), itemCount",l))!=null)road=q.group(1);
   else if((q=m("ManeuverUpdate => mDrivingSide (\\d+)",l))!=null)side=Integer.parseInt(q.group(1));
   else if((q=m("ManeuverUpdate => mJunctionType (\\d+)",l))!=null)jn=Integer.parseInt(q.group(1));
   else if((q=m("mDistanceBetweenManeuver (\\d+), itemCount",l))!=null)btw=Integer.parseInt(q.group(1));
   else if((q=m("mRouteGuidanceIndex (\\d+)",l))!=null){mv.put(Integer.parseInt(q.group(1)),new Object[]{type,side,jn,desc,road,ex,btw});btw=0;road="";desc="";jn=side=ex=0;}
   else if((q=m("lanes index (\\d+) count (\\d+) status ([\\d,]+)(?: way ([0-9a-f,]+))?",l))!=null){KorLanes.begin();String[] w=q.group(4)==null?new String[0]:q.group(4).split(",");int wi=0;for(String s:q.group(3).split(",")){KorLanes.one(Integer.parseInt(s),wi<w.length?ways(w[wi]):null,null);wi++;}KorLanes.end(Integer.parseInt(q.group(1)));}
   else if((q=m("EPP-MAP.*: lanes before turn (-?\\d+) m \\d+(?: map -?\\d+)? roads \\d+ (none|[ 0-9:/a-f-]+?)( rule -?\\d+)?$",l))!=null){int lid=Integer.parseInt(q.group(1));if(!into.containsKey(lid)&&lastInto!=null)into.put(lid,lastInto);}
   else if((q=m("EPP-MAP.*: road into the turn type (\\d+) link (-?\\d+) .* turn (-?\\d+) m",l))!=null)into.put(Integer.parseInt(q.group(3)),lastInto=new int[]{Integer.parseInt(q.group(1)),Integer.parseInt(q.group(2))});
   else if((q=m("EPP-MAP.*: road type (\\d+) link (-?\\d+) ",l))!=null){carRoad=Integer.parseInt(q.group(1));carLink=Integer.parseInt(q.group(2));}
   else if((q=m("EPP-TBT.* kmh (\\d+) car",l))!=null)KorTbt.car(Integer.parseInt(q.group(1)),t);
   else if((q=m("EPP-MAP.*: turn (-?\\d+) type \\d+ -> (none|\\d+ streets (\\d+) dir ([\\d.]+))",l))!=null)ans.put(Integer.parseInt(q.group(1)),q.group(2).equals("none")?new int[3]:new int[]{Integer.parseInt(q.group(2).split(" ")[0]),Integer.parseInt(q.group(3)),Math.round(Float.parseFloat(q.group(4))/7.5f)});
   else if((q=m("EPP-MAP.*: track (-?[\\d.]+) (-?[\\d.]+) h (\\d+) kmh (\\d+)",l))!=null){KorTbt.car(Integer.parseInt(q.group(4)),t);if(NAV!=null)NAV.invoke(null,Double.parseDouble(q.group(1)),Double.parseDouble(q.group(2)),Integer.parseInt(q.group(3)),t);}
   else if((q=m("EPP-MAP.*: point turn (-?\\d+) node (-?[\\d.]+) (-?[\\d.]+)",l))!=null)CAND.put(Integer.parseInt(q.group(1)),new double[]{Double.parseDouble(q.group(2)),Double.parseDouble(q.group(3))});
   else if((q=m("EPP-MAP.*: point turn (-?\\d+) map \\d.*matched-stable",l))!=null){double[] nd=CAND.get(Integer.parseInt(q.group(1)));if(nd!=null&&!l.endsWith(" other"))SURE.put(Integer.parseInt(q.group(1)),nd);}
   else if(Boolean.getBoolean("pre")&&(q=m("EPP-MAP.*: next (-?\\d+) type (\\d+) -> (?:shape )?(\\d+)(?: streets (\\d+))? dir ([\\d.]+) .*turn -?\\d+ m",l))!=null){int pi=pIdOf();java.lang.reflect.Field pf=KorTbt.class.getDeclaredField("pType");pf.setAccessible(true);if(pi!=0&&pf.getInt(null)==Integer.parseInt(q.group(2))){boolean sh=q.group(4)!=null;int nd=sh?Math.round(Float.parseFloat(q.group(5))):Math.round(Float.parseFloat(q.group(5))/7.5f);KorTbt.next(pi,Integer.parseInt(q.group(3)),nd,0,Integer.getInteger("pr",-1),Integer.getInteger("pl",-1),sh?Integer.parseInt(q.group(4)):0,t);PRE++;}}
   else if(l.contains("updateTBTInfo mManeuverType[")){Object[] v=mv.get(cur);if(v==null)continue;String r=(String)v[4];int s=st;n++;if(mode.equals("reroute")&&n%40>=38)s=5;
     int ty=(Integer)v[0],j=(Integer)v[2],e=(Integer)v[5];String shown=r.length()>0?KorLanes.say(r,t):null;
     long x=System.nanoTime();KorTbt.seen(ba,str);KorTbt.between(v.length>6?(Integer)v[6]:0);if(TRIP&&LIST!=null)LIST.invoke(null,cnt);if(TRIP)KorTbt.trip(tripOf(t));int[] o=KorTbt.turn(ty==12?112:70/* 1.7.3: the destination's flag as the app's table gives it (approval 79 looks at it) */,cur,ty,(Integer)v[1],j,e,ba,s,(String)v[3],r,null,t);if(KorTbt.far>=64){KorTbt.none();hudCalls++;int f1=OLD?0:nextAt(mv,cur,1,cnt);if(f1!=0){rows1++;int f2=nextAt(mv,cur,2,cnt);if(f2!=0)rows2++;}}if(pIdOf()!=0)asks++;if(TR!=null)TR.println(hh+" turn "+cur+" type "+ty+" remain "+ba+" -> "+o[0]+" "+o[1]+" "+o[2]+" "+o[3]+" far "+KorTbt.far+" busy "+KorTbt.busy+" fill "+KorTbt.fill+" up "+up);{int fl=KorTbt.fill;if(fl>0){if(fillAt<0)fillAt=t;fills++;fillLong=Math.max(fillLong,t-fillAt);if(cur!=0&&(TRIP?fl>(Integer)v[6]||fl<=0:fl!=(Integer)v[6]))no("fill "+fl+" not the between "+v[6]);if(o[3]!=0&&fl>350)no("fill beside a near picture beyond 350 m");/* 1.7.2 (approval 72): within 350 m the new turn's near picture stands by the fill */if(KorTbt.busy>1)no("fill in busy "+KorTbt.busy);}else fillAt=-1;if(o[0]==KorTbt.COMPASS){compass++;if(nearsHere>0){compassLate++;if(!(stale&&ba==oldM)&&!(ba==0))no("compass beside the turn's own distance "+ba);}if(s!=1&&s!=6)no("compass in state "+s);}if(o[3]>0)nearsHere++;}KorTbt.junction(c,app,li);KorTbt.send(ctx);{int[] z={KorTbt.far,o[0],o[1],o[2],o[3]>0?1:0};if(cur==0&&realCur>0&&s==1&&zPrev!=null){zeros++;if(!java.util.Arrays.equals(z,zPrev)){zeroBad++;System.out.println("  SHOWN "+hh+" busyBefore "+zBusy+" "+java.util.Arrays.toString(zPrev)+" -> "+java.util.Arrays.toString(z));}if(up!=zUp)zeroPic++;}if(cur!=0){realCur=cur;zPrev=z;zUp=up;zBusy=s;}}int us=(int)((System.nanoTime()-x)/1000);if(n>200)worstUs=Math.max(worstUs,us);turns++;
     if(KorTbt.name!=null)shown=KorTbt.name;
     if(cur!=oldCur){if(cur!=0){if(cur!=oldReal){oldM=lastM;stale=true;}oldReal=cur;}oldCur=cur;}if(ba!=oldM)stale=false;lastM=ba;if(stale&&oldM<=30&&oldM>0&&near0(o)&&s==1&&KorTbt.fill==0)no("near picture with the old turn's "+ba+" m");if(stale&&oldM<=30&&oldM>0&&s==1&&KorTbt.busy==0&&o[3]==0&&ty!=12)staleShown++;if(o.length!=4)no("answer of "+o.length);boolean near=o[3]>0;
     if(o[3]<0||o[3]>100||o[3]%10!=0)no("bar "+o[3]);if(near&&!NEAR.contains(o[0]))no("near picture "+o[0]);if(o[2]<0||o[2]>48)no("direction "+o[2]);if(near)nears++;
     if(near)kinds.merge(o[0]+"",1,Integer::sum);if(o[0]==0)blanks++;
     boolean keep=(ty==13||ty==14)&&o[0]==13&&KEEPS.contains(up); // approval 150: a keep on a motorway, by the lanes
     if(up!=0&&!(near&&(o[0]>=43&&o[0]<=46||o[0]>=17&&o[0]<=20||keep)))no("enlarged picture "+up+" beside "+o[0]+" bar "+o[3]);
     if(s!=1&&up!=0)no("enlarged picture in state "+s);if(up!=0&&shown!=null&&(shown.contains("진행차로")||shown.contains("추천차로")||shown.matches(".*[0-9]차로$")))no("lane words beside the enlarged picture");
     if(str.length()==0&&ba==0&&near)no("near picture without a distance");
     int id=ask();if(id!=0&&!mode.equals("none")){node(id,cur,ty,j,e);int old=(((cur*64+ty)*31+j)*31+e)*2+1;int[] w=ans.get(old);for(int rn=1;rn<200&&w==null;rn++)w=ans.get((((cur*64+ty)*31+j)*31+e+rn*1000003)*2+1);int[] tr=null;for(int rn=0;rn<200&&tr==null;rn++)tr=into.get((((cur*64+ty)*31+j)*31+e+rn*1000003)*2+1);if(tr!=null||carRoad>=0){KorTbt.road(id,carRoad,carLink,tr==null?-1:tr[0],tr==null?-1:tr[1],t);roads++;}if(w!=null){KorTbt.answer(id,w[0],w[1],w[2],t);int b=w[0]==46||w[0]==45?12163:w[0]==44||w[0]==43?12058:w[0]==17||w[0]==18?10114:0;KorTbt.big(id,b,b==0?0:b+1);answers++;}}
   }}catch(Throwable e){no("stopped: "+e);}
  }
  KorTbt.end(ctx);{int z1=com.hkmc.cluster.NavigationCluster.calls.size();arrive(tNow);if(com.hkmc.cluster.NavigationCluster.calls.size()>z1){flags++;System.out.println("FLAG "+hh+" "+com.hkmc.cluster.NavigationCluster.calls.subList(z1,com.hkmc.cluster.NavigationCluster.calls.size()));}}if(up!=0)no("a picture left at the end");
  System.out.println("   read ahead "+PRE);System.out.println("   road answers "+roads+" roads into turns recorded "+into.size());System.out.println("   hud "+hudCalls+" next "+rows1+" third "+rows2+" asksNext "+asks+" flags "+flags);
  System.out.println("   "+mode+": fill updates "+fills+" longest "+fillLong+" ms, compass "+compass+" (after a route start "+compassLate+")");
  System.out.println("   "+mode+": turns "+turns+" near "+nears+" "+kinds+" blank "+blanks+" guidance ends "+ends+" map answers "+answers+" enlarged on/off "+ups+"/"+downs+" slowest "+worstUs+" us, false turns "+zeros+" shown "+zeroBad+" took the enlarged picture down "+zeroPic+", old distance shown "+staleShown+" PROBLEMS "+bad);
  if(mode.equals("real"))System.out.println("   "+pics);
  // approval 166: a record with no turn in it (none driven, or lines this reader does not know) is no "PROBLEMS 0"
  if(turns==0){System.out.println("EMPTY REPLAY: no turn in "+a[0]);System.exit(3);}System.exit(bad==0?0:1);
 }}
