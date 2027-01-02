// From HMG_Phone_Projection_TBT 1.0.12 (ch0iiih, https://github.com/ch0iiih/HMG_Phone_Projection_TBT, AGPL-3.0).
// Changed for this package: what nothing here calls is taken out, and so is the bar (epp/KorTbt works it out as the K7 does).
package epp;

import java.util.ArrayList;
import java.util.HashSet;

/** Phone/stock target agreement. Single-node or verified compound-cycle junction, no invented road branches. */
public final class StockMapJunction {
 private static final double SCALE=360000.0, EARTH=6371000.0;
 private StockMapJunction() {}
 // 1.1.2 (approval 343): several roads on the turn's side: the one nearest the asked angle, by 15 degrees at least
 static boolean one(int choices,double best,double second){return choices==1||choices>1&&second-best>=15;}
 private static final ThreadLocal<String> DIAGNOSTIC=new ThreadLocal<String>();
 private static final ThreadLocal<String> NODE=new ThreadLocal<String>();
 // Added here (K7 package): the road the matched turn takes, {parcel, link, node x, node y}, for the lookup of the turn after it.
 private static final ThreadLocal<long[]> OUT=new ThreadLocal<long[]>();
 public static long[] out(){return OUT.get();}
 // 1.3.0 beta (trial 387): the plain junction just drawn, for the stock's own order of side streets (StockStreets)
 static CompoundJunction.Plain plain;
 /** approval 407: what the last junction left behind, to be put back after a look for the record alone */
 static Object[] keep(){return new Object[]{DIAGNOSTIC.get(),NODE.get(),OUT.get(),STREETS.get(),REFUSED.get(),BEND.get(),ARMS.get(),plain,two,CompoundJunction.plain,CompoundJunction.reason,StockMapLookahead.far()};}
 @SuppressWarnings("unchecked") static void back(Object[] k){DIAGNOSTIC.set((String)k[0]);NODE.set((String)k[1]);OUT.set((long[])k[2]);STREETS.set((String)k[3]);REFUSED.set((String)k[4]);BEND.set((String)k[5]);ARMS.set((long[][])k[6]);
  plain=(CompoundJunction.Plain)k[7];two=(Boolean)k[8];CompoundJunction.plain=(CompoundJunction.Plain)k[9];CompoundJunction.reason=(String)k[10];StockMapLookahead.far((java.util.Map<String,double[]>)k[11]);}
 // two of its roads in one sector: no picture of the map before the 1.3.0 beta (trial 387)
 static boolean two;
 public static String diagnostic(){return DIAGNOSTIC.get();}
 // 1.8.0 (approvals 107, 108), for the record only: the roads of a plain junction drawn, with the engine's maths for them; or why one that
 // was found was not drawn, with its roads. (approval 109): {node x, node y, direction of the road into it} of the one drawn.
 private static final ThreadLocal<String> STREETS=new ThreadLocal<String>(),REFUSED=new ThreadLocal<String>();
 static String streets(){return STREETS.get();}
 static String refused(){return REFUSED.get();}
 /**
  * 1.2.0 (approval 362): the way turns just before the junction (StockMapLookahead.bend) to the side of the turn: with it the arrow is nearer to what the
  * phone asks for, by the junction's own angle alone it was too slight (K7: 32 degrees for a turn of 111, most of it on the last metres before the
  * junction). To be added to the arrow and to every side street alike, after the way out is chosen by the junction's angles (approvals 343, 344); else 0
  */
 static final double BEND_LEAST=20;
 static double bend(double before,double chosen,double requested){
  if(Math.abs(before)<BEND_LEAST||requested==0||before*requested<0||chosen*requested<=0)return 0;
  double with=chosen+before;return Math.abs(with)<=157.5&&Math.abs(with-requested)<Math.abs(chosen-requested)?before:0;
 }
 /** the sectors of these angles with the bend added; 0: one has none of its own there, so no bend */
 static int bent(java.util.List<Double> angles,double bend,boolean shared){
  int roads=0;for(double a:angles){int bit=PhoneJunction.roadBit((int)Math.round(angle(a+bend)));if(bit==0||!shared&&(roads&bit)!=0)return 0;roads|=bit;}
  return roads;
 }
 /** for the record: the line about the bend, null none */
 private static final ThreadLocal<String> BEND=new ThreadLocal<String>();
 static String bend(){return BEND.get();}
 static String bendLine(double bend,double before,double chosen){
  return Math.abs(before)<BEND_LEAST?null:"way turns "+Math.round(before)+" before the junction, "+Math.round(chosen)+" at it, "+(bend==0?"not added":"arrow "+Math.round(chosen+bend));
 }
 // 0.3.0 (approval 219), for the record only: {parcel, link, angle} of the ways out of a junction where none could be picked, or null
 private static final ThreadLocal<long[][]> ARMS=new ThreadLocal<long[][]>();
 static long[][] arms(){return ARMS.get();}
 /** relative angles (0 straight on, right positive); chosen: the place of the way taken in them; {side streets, direction} by the engine's maths */
 static int[] engine(java.util.List<Double> angles,int chosen,double requested){
  int[] a=new int[angles.size()+1];a[0]=180;int n=2;
  for(int i=0;i<angles.size();i++){int v=((int)Math.round(angles.get(i))%360+360)%360;if(i==chosen)a[1]=v;else a[n++]=v;}
  // the direction code: 0 straight on; keep right 6 and keep left 42 have rules of their own, a turn has none
  return GuideFork.engine(a,requested==0?0:requested<0?36:12,0);
 }
 static String arms(java.util.List<Double> angles,int chosen){
  StringBuilder s=new StringBuilder();
  for(int i=0;i<angles.size();i++)s.append(i==0?"":",").append(i==chosen?"*":"").append(Math.round(angles.get(i)));
  return s.toString();
 }
 static String streets(int roads,double direction,java.util.List<Double> angles,int chosen,double requested){
  int[] e=engine(angles,chosen,requested);
  return "ours "+roads+"/"+Math.round(((direction%360)+360)%360/7.5)+" engine "+e[0]+"/"+e[1]+" arms "+arms(angles,chosen);
 }
 public static String node(){return NODE.get();}
 private static float[] reject(String reason){DIAGNOSTIC.set(reason);return null;}
 static boolean allowedApp(String app){
  return true; // All projection apps; geometry and maneuver validation still apply.
 }
 static double angle(double a){a%=360;if(a>180)a-=360;if(a< -180)a+=360;return a;}
 static double distance(double lon1,double lat1,double lon2,double lat2) {
  double x=Math.toRadians(lon2-lon1)*Math.cos(Math.toRadians((lat1+lat2)/2));
  double y=Math.toRadians(lat2-lat1);return Math.hypot(x,y)*EARTH;
 }
 static double bearing(double dx,double dy,double latitude){return Math.toDegrees(Math.atan2(dx*Math.cos(Math.toRadians(latitude)),dy));}
 static boolean same(long ax,long ay,long bx,long by){return ax==bx&&ay==by;}
 public static float[] drawTarget(String encoded,long now,double lon,double lat,double heading,
         String app,int type,int junction,boolean hasExit,int exit,float meters,int threshold,int targetId) {
  DIAGNOSTIC.set("no-node-match");plain=null;NODE.remove();OUT.remove();STREETS.remove();REFUSED.remove();ARMS.remove();BEND.remove();
  if(!allowedApp(app)|| threshold<=0 || (Float.isNaN(meters)||Float.isInfinite(meters)) || meters<0 || meters>threshold
      || (Double.isNaN(lon)||Double.isInfinite(lon))||(Double.isNaN(lat)||Double.isInfinite(lat))||(Double.isNaN(heading)||Double.isInfinite(heading))
      || Math.abs(lon)>180 || Math.abs(lat)>90 || heading<0 || heading>=360
      || encoded==null || encoded.length()>30000)return reject("input-app-distance-or-missing-geometry");
  if(encoded!=null&&encoded.startsWith("6,0,",encoded.indexOf(',')+1)){
   try{
    String[] f=encoded.split(",");long age=now-Long.parseLong(f[0]);
    if(age<0||age>2500)return reject("snapshot-stale");
    long[] a=new long[f.length-1];for(int i=0;i<a.length;i++)a[i]=Long.parseLong(f[i+1]);
    float[] frame=CompoundJunction.draw(a,targetId,lon,lat,type,junction,hasExit,exit,meters,threshold,heading);
    DIAGNOSTIC.set(CompoundJunction.reason);if(frame!=null){NODE.set(CompoundJunction.node);if(CompoundJunction.out!=null)OUT.set(CompoundJunction.out);}STREETS.set(CompoundJunction.streets);BEND.set(CompoundJunction.bend);REFUSED.set(CompoundJunction.refused);if(CompoundJunction.ways!=null)ARMS.set(CompoundJunction.ways);return frame; // 1.7.0 (approval 46): the chosen arm is the way out (K7)
   }catch(IllegalArgumentException error){return reject("malformed-compound-snapshot");}
  }
  if(junction!=0)return reject("rotary-physical-graph-unavailable");
  // Normal intersection maneuvers only. Grade changes, ramps and roundabouts retain their own icons.
  boolean ramp=type==8||type==9||type==22||type==23||type==52||type==53;
  boolean left=type==1||type==20||type==47||type==22||type==52||(ramp&&hasExit&&exit<0);
  boolean right=type==2||type==21||type==48||type==23||type==53||(ramp&&hasExit&&exit>0);
  // Changed here (K7 package): keep left/right and slight turns too, but only an underpass or overpass may come of them.
  // K7 stock drives announce the road beside an underpass that way (5 of 5 to the right).
  boolean keep=type==13||type==14||type==49||type==50;
  if(type==13||type==49)left=true;
  if(type==14||type==50)right=true;
  if(!left&&!right&&type!=3)return reject("maneuver-type");
  double requested=hasExit?exit:keep?(left?-30:30):left?(ramp?-45:-90):right?(ramp?45:90):0;
  if(requested< -180 || requested>180 || (left&&requested>=0)||(right&&requested<=0)||(type==3&&Math.abs(requested)>22))return reject("phone-angle-conflict");
  try {
   String[] fields=encoded.split(",");if(fields.length<4)return reject("snapshot-format");
   long age=now-Long.parseLong(fields[0]);if(age<0||age>2500)return reject("snapshot-stale");
   long[] a=new long[fields.length-1];for(int i=0;i<a.length;i++)a[i]=Long.parseLong(fields[i+1]);
   if(a.length<3||(a[0]<1||a[0]>8||a[0]==6)||a[1]!=0||a[2]<1||a[2]>9)return reject("snapshot-format");
   int header=a[0]==1?3:a[0]==2||a[0]==4||a[0]==7?5:7;
   int stride=a[0]>=7?17:a[0]>=4?15:13;
   boolean forward=a[0]==3||a[0]==5||a[0]==8;
   if(a.length!=header+stride*a[2])return reject("snapshot-format");
   if(a[0]>=2 && a[4]!=1)return reject("incomplete-physical-node");
   if(targetId!=0 && !forward)return reject("forward-node-unavailable");
   if(forward && a[6]!=targetId)return reject("previous-maneuver-snapshot");
   ArrayList<long[]> rows=new ArrayList<long[]>();HashSet<String> seen=new HashSet<String>();
   for(int i=0;i<a[2];i++) {
    int at=header+i*stride;if(a[at+2]!=0)continue;
    if(a[at+4]<2||a[at+4]>4096)return null;
    long[] row=new long[stride];System.arraycopy(a,at,row,0,stride);
    if(stride>=15&&(row[13]<0||row[13]>1||row[14]<0||row[14]>1))return reject("invalid-grade-attributes");
    for(int j=5;j<13;j++)if(row[j]<Integer.MIN_VALUE||row[j]>Integer.MAX_VALUE)return null;
    if(seen.add(row[0]+":"+row[1]))rows.add(row);
   }
   if(a[header+2]!=0||rows.size()<2||(a[0]>=2 && rows.size()!=a[3]))return reject("fewer-than-three-roads");
   long[] current=rows.get(0);float[] result=null;
   for(int end=0;end<2;end++) {
    int p=end==0?5:11;long x=current[p],y=current[p+1];
    double nodeLon=x/SCALE,nodeLat=y/SCALE;
    if(Math.abs(nodeLon)>180||Math.abs(nodeLat)>90)continue;
    double d=distance(lon,lat,nodeLon,nodeLat);
    if(d>threshold+50||Math.abs((forward?a[5]:d)-meters)>Math.max(15,Math.min(40,meters*.10))) {
     DIAGNOSTIC.set("node-distance-mismatch");continue;
    }
    double towards=bearing(nodeLon-lon,nodeLat-lat,lat);
    if(!forward && d>10 && Math.abs(angle(towards-heading))>65){DIAGNOSTIC.set("node-behind-heading");continue;}
    int approachPoint=end==0?7:9;
    if(same(current[approachPoint],current[approachPoint+1],x,y))continue;
    double approach=bearing(x-current[approachPoint],y-current[approachPoint+1],nodeLat);
    if(!forward && Math.abs(angle(heading-approach))>75){DIAGNOSTIC.set("incoming-road-heading-mismatch");continue;}
    float[] grade=gradeFrame(rows,current,x,y,approach,requested,hasExit,left,right,meters,threshold);
    if(grade!=null){
     OUT.remove();
     if(result!=null)return reject("ambiguous-endpoints");
     result=grade;NODE.set(current[0]+":"+x+":"+y);continue;
    }
    if(keep){DIAGNOSTIC.set("keep-side-without-grade");continue;}
    if(rows.size()<3){DIAGNOSTIC.set("no-grade-boundary-or-junction");continue;}
    long[] selectedRoad=null;
    ArrayList<Double> angles=new ArrayList<Double>();ArrayList<long[]> ways=new ArrayList<long[]>();int chosen=-1;
    int roads=0,count=0;boolean overlapping=false,shared=false;double best=999,second=999,selected=0;int coarseChoices=0;
    java.util.Set<String> shut=!ramp&&(left||right)?StockMapLookahead.shutAt(current[0],current[1],end):new HashSet<String>();
    for(long[] r:rows) {
     int near=-1;
     if(same(r[5],r[6],x,y))near=7;
     else if(same(r[11],r[12],x,y))near=9;
     if(near<0 || same(r[near],r[near+1],x,y))continue;
     double relative=angle(bearing(r[near]-x,r[near+1]-y,nodeLat)-approach);
     count++;
     // Current road is the incoming arm, already implied by the cluster layout.
     if(r==current)continue;
     angles.add(relative);ways.add(new long[]{r[0],r[1],Math.round(relative)});
     int bit=PhoneJunction.roadBit((int)Math.round(relative));
     if(bit==0){overlapping=true;continue;}
     // 1.3.0 beta (trial 387): two roads in one sector: the engine moves one of them aside
     if((roads&bit)!=0)shared=true;
     roads|=bit;
     if(shut.contains(r[0]+":"+r[1]))continue; // approval 405: a side street, but not the way out
     if(!hasExit && ((left&&relative< -12&&relative>=-157.5)||(right&&relative>12&&relative<=157.5)))coarseChoices++;
     double error=ramp&&!hasExit?((left&&relative< -12)||(right&&relative>12)?0:999):Math.abs(angle(relative-requested));
     if(error<best){second=best;best=error;selected=PhoneJunction.displayAngle(bit);selectedRoad=r;chosen=angles.size()-1;}else if(error<second)second=error;
    }
    if(overlapping||count<3||roads==0||best>(hasExit?30:60)||second-best<15||(!hasExit&&(left||right)&&!one(coarseChoices,best,second)))
     REFUSED.set((overlapping?" overlap":"")+(count<3?" few":"")+(best>(hasExit?30:60)?" far":"")+(second-best<15?" close":"")
       +(!hasExit&&(left||right)&&coarseChoices!=1?" sides "+coarseChoices:"")+" roads "+count+" asked "+Math.round(requested)
       +" best "+Math.round(best)+" second "+Math.round(second)+" arms "+arms(angles,chosen));
    if(overlapping){DIAGNOSTIC.set("road-arms-overlap-display-sector");continue;}
    if(count<3||roads==0||best>(hasExit?30:60)||second-best<15||(!hasExit&&(left||right)&&!one(coarseChoices,best,second))){
     DIAGNOSTIC.set("no-unambiguous-turn-branch");if(!ways.isEmpty())ARMS.set(ways.toArray(new long[0][]));continue;
    }
    String bendLine=null;
    if((left||right)&&!ramp&&!keep&&forward){
     double turned=angles.get(chosen),before=StockMapLookahead.bend(targetId,current[0],current[1],x,y,approach),bend=bend(before,turned,requested);
     int bent=bend==0?0:bent(angles,bend,false);if(bent==0)bend=0;
     else{roads=bent;selected=PhoneJunction.displayAngle(PhoneJunction.roadBit((int)Math.round(turned+bend)));}
     bendLine=bendLine(bend,before,turned);
    }
    float[] candidate={13,roads,(float)((selected+360)%360),meters,0,0,0,0,0};
    float[] mapExit=forward?MapRoadAttributes.exit(rows,current,selectedRoad,x,y,approach,selected,meters,threshold):null;
    if(mapExit!=null)candidate=mapExit;
    else if(shared){int[] e=engine(angles,chosen,requested);if(bendLine!=null&&bent(angles,bend(StockMapLookahead.bend(targetId,current[0],current[1],x,y,approach),angles.get(chosen),requested),true)!=0){DIAGNOSTIC.set("road-arms-overlap-display-sector");continue;}roads=e[0];selected=e[1]*7.5;candidate[1]=roads;candidate[2]=(float)selected;}
    if(result!=null){OUT.remove();return reject("ambiguous-endpoints");} // Ambiguous endpoints must not draw a guessed junction.
    result=candidate;NODE.set(current[0]+":"+x+":"+y);OUT.set(new long[]{selectedRoad[0],selectedRoad[1],x,y});
    if(mapExit==null&&!ramp&&!keep){
     plain=new CompoundJunction.Plain();plain.parcel=current[0];plain.link=current[1];plain.direction=end;plain.approach=approach;plain.requested=requested;plain.chosen=angles.get(chosen);
     two=shared;plain.bend=bendLine==null?0:bend(StockMapLookahead.bend(targetId,current[0],current[1],x,y,approach),plain.chosen,requested);
     plain.left=left;plain.right=right;plain.hasExit=hasExit;plain.outParcel=selectedRoad[0];plain.outLink=selectedRoad[1];plain.loop=new HashSet<String>();
    }
    if(mapExit==null){BEND.set(bendLine);STREETS.set(streets(roads,selected,angles,chosen,requested));}
   }
   if(result!=null)DIAGNOSTIC.set("matched");
   return result;
  } catch(IllegalArgumentException e){return reject("malformed-snapshot");}
 }
 /** Only a matched future node may classify a grade. Current-position flags are never borrowed. */
 private static float[] gradeFrame(ArrayList<long[]> rows,long[] incoming,long x,long y,double approach,
         double requested,boolean exact,boolean left,boolean right,float meters,int threshold) {
  if(incoming.length<15||incoming[13]!=0||incoming[14]!=0)return null;
  long[] selected=null,structure=null;double selectedAngle=0,best=999,second=999;
  int structures=0,choices=0;
  for(long[] r:rows){
   if(r==incoming||r.length<15)continue;
   int near=same(r[5],r[6],x,y)?7:same(r[11],r[12],x,y)?9:-1;
   if(near<0||same(r[near],r[near+1],x,y))continue;
   double relative=angle(bearing(r[near]-x,r[near+1]-y,y/SCALE)-approach);
   if(!exact&&((left&&relative< -12&&relative>=-157.5)||(right&&relative>12&&relative<=157.5)))choices++;
   double error=Math.abs(angle(relative-requested));
   if(error<best){second=best;best=error;selected=r;selectedAngle=relative;}else if(error<second)second=error;
   if(r[13]+r[14]==1&&Math.abs(relative)<=45){structures++;structure=r;}
  }
  if(selected==null||best>(exact?30:60)||second-best<15||(!exact&&(left||right)&&choices!=1))return null;
  boolean enter=selected[13]+selected[14]==1;
  int icon;
  if(enter){
   if(Math.abs(selectedAngle)>45)return null;
   icon=selected[14]==1?(selectedAngle>12?90:91):(selectedAngle>12?87:88);
  }else{
   if(selected[13]!=0||selected[14]!=0||structures!=1||Math.abs(selectedAngle)<12||Math.abs(selectedAngle)>60)return null;
   icon=structure[14]==1?(selectedAngle<0?85:84):(selectedAngle<0?82:81);
  }
  return GradeEnlargement.draw(icon,meters,threshold);
 }

}
