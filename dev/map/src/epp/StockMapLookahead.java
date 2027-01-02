// From HMG_Phone_Projection_TBT 1.0.12 (ch0iiih, https://github.com/ch0iiih/HMG_Phone_Projection_TBT, AGPL-3.0).
// Changed for this package: what nothing here calls is taken out, and so is the bar (epp/KorTbt works it out as the K7 does).
// 1.7.3: findFrom() added, find()'s walk shared with it (walk()).
package epp;
import java.util.*;
/** Bounded forward walk. Never chooses a fork with an ambiguous continuation. */
final class StockMapLookahead {
 static String lastReason="none";
 // 1.8.1 (approval 116): a road that goes on over a bend of more than 30 degrees is followed too, up to BEND_MAX, when it is
 // clearly the straightest (BEND_CLEAR before the second) and nothing was found up to there: the walk ended there before ("ambiguous-forward-
 // continuation"; K7, a bend of about 60 degrees 69 m before the junction). Not for a roundabout. bend, for the record: the
 // angles of the straightest road and the second at each bend followed, "stop" where the walk ended.
 static final double BEND_MAX=75,BEND_CLEAR=20;
 static String bend="";
 // 0.1.1 (approval 190), for the record: the junctions the last walk came to, " METRES/ROADS" each (metres from the car, all roads that meet
 // there, the one the car comes by too; g: an underpass or overpass begins or ends), and how far it went, -1 when it did not begin
 static String nodes="";
 static double reached=-1;
 /** 1.0.3 (approval 285), for the record: " unread STATUS" when the last walk came to a road that could not be read, else "".
  *  1.0.99 (approval 293): also " unread cycle", " unread zero" and " unread budget", for the three other ways a walk ends before it has read as
  *  far as it looks (cut()). (approval 299) A junction such a walk gives is the nearest one of the part it read: there may be a nearer one beyond */
 static String unread="";
 /** 1.0.99 (approval 293): the walk ends here, short of its end: the junction found before counts, as with a road that cannot be read (approval
  *  285); until 1.0.3 it was thrown away at these three */
 private static long[] cut(String what,String reason,long[] candidate,long[] alternate,double best,double second,int kind,Reader reader){
  if(candidate==null)return fail(reason);
  unread=" unread "+what;return finishCompound(candidate,alternate,best,second,kind,reader);
 }
 /** approval 407, for the record: the two junctions of a "multiple-nearby-target-nodes", the nearer one first; else null */
 static long[][] close;
 /** approval 407: the link type of the road that goes straight from the one junction to the other; -2 none does, -1 not known */
 static int between(long[] one,long[] two){int t=road(one,two);return t>=0?t:Math.max(t,road(two,one));}
 private static int road(long[] from,long[] to){
  List<Row> f=frameRows(from),t=frameRows(to);if(enter==null||f==null||t==null)return -1;Row in=f.get(0),r=t.get(0);int is=-2;
  if(in.parcel==r.parcel&&in.link==r.link)return is;
  for(int d=0;d<2;d++){long[] n=in.points[d==1?in.points.length-1:0];if(!Arrays.equals(n,r.points[0])&&!Arrays.equals(n,r.points[r.points.length-1]))continue;
   long[] a=enter.read(in.parcel,in.link,d);if(a==null||a.length<6||a[0]!=0||a.length!=6+11*a[5]){is=-1;continue;}
   for(int i=6;i<a.length;i+=11)if(a[i]==r.parcel&&a[i+1]==r.link)return (int)a[i+5];}
  return is;
 }
 /** approval 411, for the record: on the way straight on, the junction the phone's distance leads to, when none there has a road to the side of the turn, and the next one within NEXT_M of it
  *  that has one and is too far on to be looked at; else null */
 static final double NEXT_M=35;
 static long[][] wide(long[] initial,int direction,double lon,double lat,float target,int token,int kind,Reader reader){
  List<Row> first=rows(initial);if(first==null||direction<0||direction>1||side==0)return null;
  double distance=remaining(first.get(0),direction,lon,lat),tolerance=Math.max(15,Math.min(40,target*.1)),at=-1;if(distance<0)return null;
  long[] bare=null,current=initial;Set<String> visited=new HashSet<String>();long end=System.nanoTime()+300000000L;
  for(int hop=0;hop<32&&System.nanoTime()<end;hop++){
   List<Row> data=rows(current);if(data==null)return null;Row in=data.get(0);
   if(!visited.add(in.parcel+":"+in.link+":"+direction)||distance>target+tolerance&&(bare==null||distance-at>NEXT_M))return null;
   if(data.size()>=3&&distance>=target-tolerance){
    long[] f=frame(current,distance,token);
    if(fits(f,kind,reader))return bare!=null&&distance>target+tolerance?new long[][]{bare,f}:null;
    if(distance<=target+tolerance){bare=f;at=distance;}
   }
   int[] to=new int[3];Row next=on(data,direction,to);if(next==null||to[1]==2||next.length<=0)return null;
   distance+=next.length;direction=to[0];current=reader.read(next.parcel,next.link,direction);
  }
  return null;
 }
 /** approval 407: the kept directions of bend(), so that a look for the record alone changes nothing */
 static Map<String,double[]> far(){return new LinkedHashMap<String,double[]>(FAR);}
 static void far(Map<String,double[]> was){FAR.clear();FAR.putAll(was);}
 static long[] finish(long[] candidate,double best,double second) {
  if(candidate!=null && second-best>=8){lastReason="matched-nearest-node";return candidate;}
  return fail(candidate==null?"target-distance-not-found":"multiple-nearby-target-nodes");
 }
 static long[] finishCompound(long[] candidate,long[] alternate,double best,double second,int kind,Reader reader){
  if(candidate!=null&&alternate!=null&&second-best<8){
   long[] compound=CompoundRoadGraph.expand(candidate,kind,reader);
   CompoundRoadGraph.Graph graph=CompoundRoadGraph.decode(compound);
   if(graph!=null){
    Set<String> cycle=CompoundRoadGraph.cycle(graph);List<Row> otherRows=frameRows(alternate);
    if(cycle!=null&&otherRows!=null){
     HashSet<String> roots=new HashSet<String>();Row first=otherRows.get(0);
     roots.add(CompoundRoadGraph.node(first.points[0][0],first.points[0][1]));
     long[] end=first.points[first.points.length-1];roots.add(CompoundRoadGraph.node(end[0],end[1]));
     for(Row row:otherRows){HashSet<String> ends=new HashSet<String>();ends.add(CompoundRoadGraph.node(row.points[0][0],row.points[0][1]));long[] ep=row.points[row.points.length-1];ends.add(CompoundRoadGraph.node(ep[0],ep[1]));roots.retainAll(ends);}
     if(roots.size()==1){String root=roots.iterator().next();for(String edge:cycle){CompoundRoadGraph.Edge e=graph.edges.get(edge);if(e.a.equals(root)||e.b.equals(root)){lastReason="matched-same-compound-cycle";return compound;}}}
    }
   }
  }
  if(candidate!=null&&alternate!=null&&second-best<8)close=new long[][]{candidate,alternate};
  return finish(candidate,best,second);
 }
 static List<Row> frameRows(long[] frame){
  if(frame==null||frame.length<7)return null;long[] node=new long[frame.length-2];node[0]=frame[0]==8?7:frame[0]==5?4:2;System.arraycopy(frame,1,node,1,4);System.arraycopy(frame,7,node,5,frame.length-7);return rows(node);
 }
 static long[] fail(String reason){lastReason=reason;return null;}
 interface Reader {long[] read(long parcel,long link,int direction);}
 static final double SCALE=360000.0,R=6371000;
 static final class Row {
  long parcel,link;int over,under;double length;long[][] points;
  Row(long[] a,int at) {
   if(a[0]==4||a[0]==7){over=(int)a[at+13];under=(int)a[at+14];}
   parcel=a[at];link=a[at+1];length=a[at+3];int n=(int)a[at+4];
   ArrayList<long[]> p=new ArrayList<long[]>();
   for(int j=0;j<(n==2?2:4);j++) {
    long[] q={a[at+5+j*2],a[at+6+j*2]};
    if(p.isEmpty()||!Arrays.equals(q,p.get(p.size()-1)))p.add(q);
   }
   points=p.toArray(new long[p.size()][]);
  }
 }
 static List<Row> rows(long[] a) {
  if(a==null||a.length<5||(a[0]!=2&&a[0]!=4&&a[0]!=7)||a[1]!=0||a[2]<1||a[2]>9||a[4]!=1||a.length!=5+(a[0]==7?17:a[0]==4?15:13)*a[2])return null;
  List<Row> out=new ArrayList<Row>();Set<String> seen=new HashSet<String>();
  for(int i=0;i<a[2];i++) {
   int at=5+(a[0]==7?17:a[0]==4?15:13)*i;
   if((a[0]==4||a[0]==7)&&(a[at+13]<0||a[at+13]>1||a[at+14]<0||a[at+14]>1))return null;
   if(a[at+2]!=0||a[at+4]<2||a[at+4]>4096)return null;
   if(seen.add(a[at]+":"+a[at+1]))out.add(new Row(a,at));
  }
  return out.size()==a[3]?out:null;
 }
 static double dx(long a,long b,double lat){return (b-a)/SCALE*Math.PI/180*R*Math.cos(Math.toRadians(lat));}
 static double dy(long a,long b){return (b-a)/SCALE*Math.PI/180*R;}
 static double remaining(Row row,int direction,double lon,double lat) {
  if(row.points.length<2||row.length<=0)return -1;
  double total=0,best=Double.MAX_VALUE,along=0;
  for(int i=1;i<row.points.length;i++) {
   long[] a=row.points[i-1],b=row.points[i];double x=dx(a[0],b[0],lat),y=dy(a[1],b[1]);
   double len=Math.hypot(x,y);if(len==0)continue;
   double vx=(lon-a[0]/SCALE)*Math.PI/180*R*Math.cos(Math.toRadians(lat));
   double vy=(lat-a[1]/SCALE)*Math.PI/180*R;
   double fraction=Math.max(0,Math.min(1,(vx*x+vy*y)/(len*len)));
   double off=Math.hypot(vx-fraction*x,vy-fraction*y);
   if(off<best){best=off;along=total+fraction*len;}
   total+=len;
  }
  if(best>25||total<1)return -1;
  return row.length*(direction==1?1-along/total:along/total);
 }
 static long[] frame(long[] node,double distance,int token) {
  long[] out=new long[node.length+2];out[0]=node[0]==7?8:node[0]==4?5:3;System.arraycopy(node,1,out,1,4);
  out[5]=Math.round(distance);out[6]=token;System.arraycopy(node,5,out,7,node.length-5);return out;
 }
 static long[] find(long[] initial,int direction,double lon,double lat,float target,int token,int kind,Reader reader) {
  lastReason="searching";nodes=unread="";reached=-1;close=null;
  List<Row> first=rows(initial);if(first==null||direction<0||direction>1||target<=0||target>1200)return fail("incomplete-current-node-or-request");
  double distance=remaining(first.get(0),direction,lon,lat);if(distance<0)return fail("vehicle-off-current-polyline");
  return walk(initial,direction,distance,target,token,kind,reader);
 }
 // Added here (K7 package, 1.7.3, approval 82): the same walk from the beginning of a road the car is not on yet (the way the turn
 // ahead takes), target metres from there: the junction of the turn after it.
 static long[] findFrom(long[] initial,int direction,float target,int token,int kind,Reader reader) {
  lastReason="searching";nodes=unread="";reached=-1;close=null;
  List<Row> first=rows(initial);if(first==null||direction<0||direction>1||target<=0||target>1200)return fail("incomplete-current-node-or-request");
  double distance=first.get(0).length;if(distance<=0)return fail("vehicle-off-current-polyline");
  return walk(initial,direction,distance,target,token,kind,reader);
 }
 // 1.2.0 (approval 362): the roads the walk came along, for the way's direction before the junction it found (bend())
 private static ArrayList<Row> way=new ArrayList<Row>();
 private static ArrayList<Integer> wayDir=new ArrayList<Integer>();
 /** the way's direction is taken as far as this before the junction (TurnCheck's stretch ends there too), over this much of it */
 static final double BEFORE_M=60,OVER_M=20;private static final double LEAST_M=25;
 /** {direction, metres of way read} for each turn and road into its junction: the car on the last road has no way before it any more, and the arrow is not to change for that */
 private static final LinkedHashMap<String,double[]> FAR=new LinkedHashMap<String,double[]>(){@Override protected boolean removeEldestEntry(Map.Entry<String,double[]> e){return size()>32;}};
 /**
  * 1.2.0 (approval 362): by how many degrees the way turns just before the junction at x, y, that is entered by this road in the direction approach: right
  * positive, 0 not known. The engine gives a road's first two and last two points: what lies between is a straight line here, and counts only when it is
  * short or the road's length says that it is straight
  */
 static double bend(int token,long parcel,long link,long x,long y,double approach){
  double[] f=far(parcel,link,x,y);String k=token+":"+parcel+":"+link+":"+x+":"+y;double[] was=FAR.get(k);
  if(f!=null&&(was==null||f[1]>was[1]))FAR.put(k,was=f);
  return was==null?0:StockMapJunction.angle(approach-was[0]);
 }
 private static double[] far(long parcel,long link,long x,long y){
  int at=way.size()-1;while(at>=0&&(way.get(at).parcel!=parcel||way.get(at).link!=link))at--;
  ArrayList<double[]> p=new ArrayList<double[]>();ArrayList<Boolean> ok=new ArrayList<Boolean>();double lat=y/SCALE,all=0;long[] end={x,y};p.add(new double[]{0,0});
  for(;at>=0&&all<BEFORE_M;at--){
   Row r=way.get(at);boolean on=wayDir.get(at)==1;int n=r.points.length;double sum=0;
   if(!Arrays.equals(r.points[on?n-1:0],end))break;
   for(int i=1;i<n;i++)sum+=Math.hypot(dx(r.points[i-1][0],r.points[i][0],lat),dy(r.points[i-1][1],r.points[i][1]));
   for(int i=1;i<n&&all<BEFORE_M;i++){
    long[] a=r.points[on?n-i:i-1],b=r.points[on?n-i-1:i];double[] l=p.get(p.size()-1);double ex=dx(a[0],b[0],lat),ey=dy(a[1],b[1]),m=Math.hypot(ex,ey);
    p.add(new double[]{l[0]+ex,l[1]+ey});ok.add(n<4||i!=2||m<=BEFORE_M||sum>=r.length*.98-1);all+=m;
   }
   end=r.points[on?0:n-1];
  }
  double to=Math.min(BEFORE_M,all);if(to<LEAST_M)return null;
  double[] a=on(p,ok,to),b=on(p,ok,to-OVER_M);if(a==null||b==null||Math.hypot(b[0]-a[0],b[1]-a[1])<OVER_M/4)return null;
  return new double[]{Math.toDegrees(Math.atan2(b[0]-a[0],b[1]-a[1])),to};
 }
 /** the point m metres back along these, null where the way is not known */
 private static double[] on(ArrayList<double[]> p,ArrayList<Boolean> ok,double m){
  for(int i=1;i<p.size();i++){double[] a=p.get(i-1),b=p.get(i);double l=Math.hypot(b[0]-a[0],b[1]-a[1]);
   if(m<=l||i==p.size()-1){double u=l==0?0:Math.min(1,m/l);return ok.get(i-1)?new double[]{a[0]+(b[0]-a[0])*u,a[1]+(b[1]-a[1])*u}:null;}m-=l;}
  return null;
 }
 /** 1.3.2 beta (approvals 396, 397): a junction on the way that fits the turn: as find() gives one */
 static final double NEAR_M=20;
 static final class Near{final long[] frame;final String node;Near(long[] f,String n){frame=f;node=n;}}
 /** the junctions on the way straight on that fit the turn by distance and side, in turn (find() gives the nearest alone, or none where two are as near) */
 static List<Near> near(long[] initial,int direction,double lon,double lat,float target,int token,int kind,Reader reader){
  List<Near> out=new ArrayList<Near>();List<Row> first=rows(initial);if(first==null||direction<0||direction>1)return out;
  double distance=remaining(first.get(0),direction,lon,lat);if(distance<0)return out;
  double tolerance=Math.max(15,Math.min(NEAR_M,target*.1));long end=System.nanoTime()+300000000L;long[] current=initial;
  ArrayList<Row> w=new ArrayList<Row>();ArrayList<Integer> wd=new ArrayList<Integer>();Set<String> visited=new HashSet<String>();
  for(int hop=0;hop<32&&System.nanoTime()<end;hop++){
   List<Row> data=rows(current);if(data==null)break;Row in=data.get(0);w.add(in);wd.add(direction);
   if(!visited.add(in.parcel+":"+in.link+":"+direction)||distance>target+tolerance)break;
   if(data.size()>=3&&Math.abs(distance-target)<=tolerance&&fits(frame(current,distance,token),kind,reader)){
    long[] n=in.points[direction==1?in.points.length-1:0];out.add(new Near(frame(current,distance,token),n[0]+":"+n[1]));}
   int[] to=new int[3];Row next=on(data,direction,to);if(next==null||to[1]!=0&&(to[1]!=1||!out.isEmpty()))break;
   distance+=next.length;direction=to[0];current=reader.read(next.parcel,next.link,direction);
  }
  if(out.size()>1){way=w;wayDir=wd;}
  return out;
 }
 /** the road that goes straightest on, its direction in to[0]; to[1]: 0 clearly, 1 over a bend (approval 116), 2 not clear; null: none goes on */
 private static Row on(List<Row> data,int direction,int[] to){
  Row in=data.get(0);int end=direction==1?in.points.length-1:0,before=direction==1?end-1:1;long[] node=in.points[end],b=in.points[before];double lat=node[1]/SCALE;
  double ix=dx(b[0],node[0],lat),iy=dy(b[1],node[1]),il=Math.hypot(ix,iy);if(il==0)return null;Row r=null;double best=999,second=999;
  for(int i=1;i<data.size();i++){Row q=data.get(i);int from,near,dir;
   if(Arrays.equals(q.points[0],node)){from=0;near=1;dir=1;}else if(Arrays.equals(q.points[q.points.length-1],node)){from=q.points.length-1;near=from-1;dir=0;}else continue;
   double ox=dx(q.points[from][0],q.points[near][0],lat),oy=dy(q.points[from][1],q.points[near][1]),ol=Math.hypot(ox,oy);if(ol==0||q.length<=0)continue;
   double a=Math.toDegrees(Math.acos(Math.max(-1,Math.min(1,(ix*ox+iy*oy)/(il*ol)))));
   if(a<best){second=best;best=a;r=q;to[0]=dir;}else if(a<second)second=a;}
  to[1]=best<=30&&second-best>=15?0:best>30&&best<=BEND_MAX&&second-best>=BEND_CLEAR?1:2;
  return best>BEND_MAX?null:r;
 }
 /** 1.3.2 beta (approval 397): is there a junction with a way to that side, metres on from the beginning of this road: 1 yes, 0 no, -1 not known (a road could not be read, or the
  *  way on is not clear) */
 static final double LEAST=12,MOST=30;
 static int reach(long[] initial,int direction,double metres,int to,Reader reader){
  double REACH_M=Math.max(LEAST,Math.min(MOST,metres*.1));long[] current=initial;double distance=0;Set<String> visited=new HashSet<String>();long end=System.nanoTime()+300000000L;int was=side;side=to;
  try{for(int hop=0;hop<48;hop++){
   if(System.nanoTime()>=end)return -1;
   List<Row> data=rows(current);if(data==null)return -1;Row in=data.get(0);distance+=in.length;
   if(distance>metres+REACH_M)return 0;
   if(!visited.add(in.parcel+":"+in.link+":"+direction))return -1;
   if(data.size()>=3&&Math.abs(distance-metres)<=REACH_M&&onSide(data))return 1;
   int[] d=new int[3];Row next=on(data,direction,d);if(next==null)return data.size()<2?0:distance<metres-REACH_M?0:-1;if(d[1]==2)return -1;
   direction=d[0];current=reader.read(next.parcel,next.link,direction);
  }return -1;}finally{side=was;}
 }
 /** a road 30 to 150 degrees to the side asked about (fits() without the compound junction) */
 private static boolean onSide(List<Row> d){
  Row in=d.get(0);
  for(int e=0;e<2;e++){long[] node=in.points[e==0?0:in.points.length-1],before=in.points[e==0?1:in.points.length-2];boolean all=true,yes=false;double lat=node[1]/SCALE;
   for(int i=1;i<d.size();i++){Row q=d.get(i);long[] a=q.points[0],b=q.points[1];if(!Arrays.equals(a,node)){a=q.points[q.points.length-1];b=q.points[q.points.length-2];}if(!Arrays.equals(a,node)){all=false;break;}
    double t=Math.toDegrees(Math.atan2(dx(a[0],b[0],lat),dy(a[1],b[1]))-Math.atan2(dx(before[0],node[0],lat),dy(before[1],node[1])));t%=360;if(t>180)t-=360;if(t<-180)t+=360;t*=side;
    if(t>=30&&t<=150)yes=true;}
   if(all&&yes)return true;}
  return false;
 }
 // 1.1.2 (approval 342): at a fork on the way with nothing found before it, every way on is read; the one junction that fits the turn counts.
 // Approval 344: a junction without a road on the side of the turn is not the one: it does not count, the walk goes on
 static final double BRANCH_MAX=60;static final int BRANCH_READS=40,BRANCH_DEPTH=3;
 /** the side the turn goes to: -1 left, 1 right, 0 not known (then no branches) */
 static int side;
 private static int reads,depth;private static long until;
 /** can the turn be at this junction: a road on its side */
 private static boolean fits(long[] f,int kind,Reader reader){
  List<Row> d=frameRows(f);if(d==null)return true;
  Row in=d.get(0);
  for(int e=0;e<2;e++){long[] node=in.points[e==0?0:in.points.length-1],before=in.points[e==0?1:in.points.length-2];boolean all=true;double lat=node[1]/SCALE;boolean yes=false;Set<String> shut=shutAt(in.parcel,in.link,e);
   for(int i=1;i<d.size();i++){Row q=d.get(i);long[] a=q.points[0],b=q.points[1];if(!Arrays.equals(a,node)){a=q.points[q.points.length-1];b=q.points[q.points.length-2];}if(!Arrays.equals(a,node)){all=false;break;}
    double t=Math.toDegrees(Math.atan2(dx(a[0],b[0],lat),dy(a[1],b[1]))-Math.atan2(dx(before[0],node[0],lat),dy(before[1],node[1])));t%=360;if(t>180)t-=360;if(t<-180)t+=360;t*=side;
    if(t>=30&&t<=150&&!shut.contains(q.parcel+":"+q.link))yes=true;}
   if(all&&yes)return true;}
  return CompoundRoadGraph.expand(f,kind,reader)!=null;
 }
 /** approval 404: the roads at a road's end as MapLib.outs gives them, null: not asked. Where the way parts, a road that may not be entered from here (the other side of a divided road) is no way on */
 static Reader enter;
 /** approval 405: the roads at the end of this one that may not be entered ("parcel:link"); empty when that is not known */
 static Set<String> shutAt(long parcel,long link,int direction){
  Set<String> out=new HashSet<String>();if(enter==null)return out;
  long[] a=enter.read(parcel,link,direction);if(a==null||a.length<6||a[0]!=0||a[5]<1||a.length!=6+11*a[5])return out;
  for(int i=6;i<a.length;i+=11)if(a[i+4]==0)out.add(a[i]+":"+a[i+1]);
  return out;
 }
 /** the roads at the end of this one that may not be entered; empty when that is not known, or when no way ahead would be left */
 private static Set<String> shut(List<Row> data,Row in,int direction,long[] node,double ix,double iy,double il){
  Set<String> none=new HashSet<String>(),out=new HashSet<String>();if(enter==null)return none;
  long[] a=enter.read(in.parcel,in.link,direction);if(a==null||a.length<6||a[0]!=0||a[5]<1||a.length!=6+11*a[5])return none;
  for(int i=6;i<a.length;i+=11)if(a[i+4]==0)out.add(a[i]+":"+a[i+1]);
  for(int i=1;i<data.size();i++){Row r=data.get(i);if(out.contains(r.parcel+":"+r.link)||r.length<=0)continue;int n=r.points.length;long[] p=Arrays.equals(r.points[0],node)?r.points[1]:Arrays.equals(r.points[n-1],node)?r.points[n-2]:null;if(p==null)continue;
   double lat=node[1]/SCALE,ox=dx(node[0],p[0],lat),oy=dy(node[1],p[1]),ol=Math.hypot(ox,oy);if(ol>0&&Math.toDegrees(Math.acos(Math.max(-1,Math.min(1,(ix*ox+iy*oy)/(il*ol)))))<=BRANCH_MAX)return out;}
  return none;
 }
 private static long[] branches(List<Row> data,Row in,long[] node,double ix,double iy,double il,double distance,float target,int token,int kind,Reader reader,Set<String> visited){
  if(depth>=BRANCH_DEPTH)return fail("ambiguous-forward-continuation");
  String n0=nodes,b0=bend;double r0=reached;long[] one=null;String how="";int fit=0;boolean open=false;
  int been=way.size();ArrayList<Row> oneWay=null;ArrayList<Integer> oneDir=null;
  depth++;
  for(int i=1;i<data.size();i++){
   Row r=data.get(i);int from=-1,near=-1,dir=0;
   if(Arrays.equals(r.points[0],node)){from=0;near=1;dir=1;}else if(Arrays.equals(r.points[r.points.length-1],node)){from=r.points.length-1;near=from-1;}
   if(from<0||r.length<=0)continue;double lat=node[1]/SCALE;
   double ox=dx(r.points[from][0],r.points[near][0],lat),oy=dy(r.points[from][1],r.points[near][1]),ol=Math.hypot(ox,oy);if(ol==0)continue;
   double a=Math.toDegrees(Math.acos(Math.max(-1,Math.min(1,(ix*ox+iy*oy)/(il*ol)))));if(a>BRANCH_MAX)continue;
   if(reads++>=BRANCH_READS||System.nanoTime()>until){open=true;how+=" budget";break;}
   nodes=bend=unread="";long[] f=walk(reader.read(r.parcel,r.link,dir),dir,distance+r.length,target,token,kind,reader,new HashSet<String>(visited));
   String why=lastReason;boolean yes=f!=null&&fits(f,kind,reader);
   how+=" "+Math.round(a)+":"+(f==null?why:yes?"fit":"nofit");
   if(yes){fit++;one=f;oneWay=new ArrayList<Row>(way);oneDir=new ArrayList<Integer>(wayDir);}
   else if(f==null&&!why.equals("target-distance-not-found")&&!why.equals("dead-end")&&!why.equals("no-branch"))open=true;
   if(unread.length()>0)open=true;
   while(way.size()>been){way.remove(way.size()-1);wayDir.remove(wayDir.size()-1);}
  }
  depth--;nodes=n0;reached=r0;unread="";bend=b0+" branches"+how;
  if(fit==1&&!open){lastReason="matched-branch";way=oneWay;wayDir=oneDir;return one;}
  return fail(fit==0&&!open?"no-branch":"ambiguous-forward-continuation");
 }
 private static long[] walk(long[] initial,int direction,double distance,float target,int token,int kind,Reader reader) {
  way.clear();wayDir.clear();
  bend="";reads=depth=0;until=System.nanoTime()+800000000L;
  return walk(initial,direction,distance,target,token,kind,reader,new HashSet<String>());
 }
 private static long[] walk(long[] initial,int direction,double distance,float target,int token,int kind,Reader reader,Set<String> visited) {
  long[] current=initial;long deadline=until;
  double tolerance=Math.max(15,Math.min(40,target*.1));
  long[] candidate=null,alternate=null;double candidateError=999,secondError=999;
  for(int hop=0;hop<32 && System.nanoTime()<deadline;hop++) {
   reached=distance;
   List<Row> data=rows(current);if(data==null){
    // 1.0.3 (approval 285): the road beyond cannot be read (its number for the record): the junction found before it counts (until 1.0.2 it was thrown away)
    unread=" unread "+(current==null||current.length<2?"none":""+current[1]);
    return candidate==null?fail("incomplete-forward-node"):finishCompound(candidate,alternate,candidateError,secondError,kind,reader);
   }
   Row in=data.get(0);way.add(in);wayDir.add(direction);
   if(!visited.add(in.parcel+":"+in.link+":"+direction))return cut("cycle","cycle",candidate,alternate,candidateError,secondError,kind,reader);
   boolean gradeBoundary=false;
   for(Row r:data)if(r.over!=in.over||r.under!=in.under)gradeBoundary=true;
   if(data.size()>=3||gradeBoundary)nodes+=" "+Math.round(distance)+"/"+data.size()+(gradeBoundary?"g":"");
   if((data.size()>=3||gradeBoundary) && Math.abs(distance-target)<=tolerance && (kind==1||side==0||fits(frame(current,distance,token),kind,reader))){
    double error=Math.abs(distance-target);
    if(error<2){lastReason="matched-hop-"+hop;return frame(current,distance,token);}
    if(error<candidateError){alternate=candidate;secondError=candidateError;candidateError=error;candidate=frame(current,distance,token);}
    else if(error<secondError){secondError=error;alternate=frame(current,distance,token);}
   }
   if(distance>target+tolerance)return finishCompound(candidate,alternate,candidateError,secondError,kind,reader);
   int end=direction==1?in.points.length-1:0,previous=direction==1?end-1:1;
   long[] node=in.points[end],before=in.points[previous];double nodeLat=node[1]/SCALE;
   double ix=dx(before[0],node[0],nodeLat),iy=dy(before[1],node[1]);
   double il=Math.hypot(ix,iy);if(il==0)return cut("zero","zero-incoming-vector",candidate,alternate,candidateError,secondError,kind,reader);
   Row bestRow=null;int bestDir=0;double best=999,second=999;boolean bent=false;
   for(int pass=0;pass<2;pass++){
   if(pass==1){
    // approval 404: not clear: once more without the roads that may not be entered
    if(bent||bestRow!=null&&best<=30&&second-best>=15||kind==1||side==0||candidate!=null||data.size()<3)break;
    Set<String> shut=shut(data,in,direction,node,ix,iy,il);List<Row> left=new ArrayList<Row>();
    for(Row r:data)if(r==in||!shut.contains(r.parcel+":"+r.link))left.add(r);
    if(left.size()==data.size())break;
    bend+=" shut "+(data.size()-left.size());data=left;bestRow=null;best=second=999;
   }
   for(int i=1;i<data.size();i++) {
    Row r=data.get(i);int from=-1,near=-1,dir=0;
    if(Arrays.equals(r.points[0],node)){from=0;near=1;dir=1;}
    else if(Arrays.equals(r.points[r.points.length-1],node)){from=r.points.length-1;near=from-1;dir=0;}
    if(from<0)continue;
    double ox=dx(r.points[from][0],r.points[near][0],nodeLat),oy=dy(r.points[from][1],r.points[near][1]);
    double ol=Math.hypot(ox,oy);if(ol==0)continue;
    double angle=Math.toDegrees(Math.acos(Math.max(-1,Math.min(1,(ix*ox+iy*oy)/(il*ol)))));
    if(angle<best){second=best;best=angle;bestRow=r;bestDir=dir;}else if(angle<second)second=angle;
   }
   bent=kind!=1&&candidate==null&&bestRow!=null&&best>30&&best<=BEND_MAX&&second-best>=BEND_CLEAR&&bestRow.length>0;
   }
   if(bestRow!=null&&(best>30||second-best<15))bend+=" bend "+Math.round(best)+"/"+(second>360?"-":""+Math.round(second))+(bent?"":" stop");
   if(!bent&&(bestRow==null||best>30||second-best<15||bestRow.length<=0)){
    if(kind!=1&&candidate==null&&side!=0)return bestRow==null||best>BRANCH_MAX?fail(depth>0?"dead-end":"ambiguous-forward-continuation"):branches(data,in,node,ix,iy,il,distance,target,token,kind,reader,visited);
    if(kind==1&&distance>0&&distance<=target+tolerance&&target-distance<=1200){
     long[] ring=CompoundRoadGraph.expand(frame(current,distance,token),kind,reader);
     if(ring!=null){lastReason="rotary-entrance-physical-cycle";return ring;}
    }
    return candidate==null?fail("ambiguous-forward-continuation"):finishCompound(candidate,alternate,candidateError,secondError,kind,reader);
   }
   distance+=bestRow.length;direction=bestDir;
   if(depth>0&&reads++>=BRANCH_READS)return cut("budget","search-budget-or-hop-limit",candidate,alternate,candidateError,secondError,kind,reader);
   current=reader.read(bestRow.parcel,bestRow.link,direction);
  }
  return cut("budget","search-budget-or-hop-limit",candidate,alternate,candidateError,secondError,kind,reader);
 }
}
