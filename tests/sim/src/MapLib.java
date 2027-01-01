package epp;
import java.util.*;
final class MapLib{
 static final class L{long id;String a,b;int over,under,car,con;long[][] p;L(long i,String a,String b,int o,int u,int c,int k){id=i;this.a=a;this.b=b;over=o;under=u;car=c;con=k;}}
 static Map<String,double[]> N=new LinkedHashMap<>();static List<L> R=new ArrayList<>();static long at=1;static int dir=1;static int calls;
 static void node(String n,double e,double north){N.put(n,new double[]{e,north});}
 static long id=10;static L road(String a,String b,int o,int u,int c,int k){L l=new L(id++,a,b,o,u,c,k);R.add(l);return l;}
 static L road(String a,String b){return road(a,b,0,0,0,0);}
 static long[] pt(String n){return pt(N.get(n));}static long[] pt(double[] d){double lat=37+d[1]/6371000*180/Math.PI;return new long[]{Math.round((127+d[0]/(6371000*Math.cos(Math.toRadians(37)))*180/Math.PI)*360000),Math.round(lat*360000)};}
 /** 1.2.0 (approval 362): the points of a road between its ends, {east, north} each, from a to b; none: straight */
 static Map<Long,double[][]> MID=new HashMap<>();
 static double len(L l){double[] a=N.get(l.a),b=N.get(l.b);double s=0;if(MID.containsKey(l.id))for(double[] m:MID.get(l.id)){s+=Math.hypot(a[0]-m[0],a[1]-m[1]);a=m;}return s+Math.hypot(a[0]-b[0],a[1]-b[1]);}
 /** 1.7.2 test (MapT172): the car's road is an overpass, an underpass; 0 unless a test sets it */
 static long OVER,UNDER;static int queries;
 static boolean DEAD;static long[] query(long[] r){calls++;queries++;if(DEAD)return new long[]{-1,0,0,0,0,0,0};return new long[]{0,7,at,dir,OVER,UNDER,0};}
 static String resolutionDiagnostic(){return"";}
 static void put(long[] v,int i,L l){long[] a=pt(l.a),b=pt(l.b);long[] x={7,l.id,0,Math.round(len(l)),2,a[0],a[1],b[0],b[1],a[0],a[1],b[0],b[1],l.over,l.under,l.car,l.con};double[][] m=MID.get(l.id);if(m!=null){long[] p=pt(m[0]),q=pt(m[m.length-1]);x[4]=2+m.length;x[7]=p[0];x[8]=p[1];x[9]=q[0];x[10]=q[1];}System.arraycopy(x,0,v,i,17);}
 /** 1.7.3 test (MapT173): a geometry read of this road throws; 0 none */
 static long GTHROW;
 static long[] queryGeometry(long[] q){calls++;slow();if(GTHROW!=0&&q[2]==GTHROW)throw new IllegalStateException("test");L me=null;for(L l:R)if(l.id==q[2])me=l;String n=q[3]==1?me.b:me.a;List<L> m=new ArrayList<>();for(L l:R)if(l.a.equals(n)||l.b.equals(n))m.add(l);
  if(m.size()>8)return new long[]{7,-37,0,0,0};long[] v=new long[5+17*(m.size()+1)];v[0]=7;v[2]=m.size()+1;v[3]=m.size();v[4]=1;put(v,5,me);for(int i=0;i<m.size();i++)put(v,5+17*(i+1),m.get(i));return v;}
 static Map<String,int[]> CODE=new HashMap<>();
 /** raw stock code of going from road l to road o: facility 1..4, clock */
 static void code(L from,L to,int fac,int clock){CODE.put(from.id+">"+to.id,new int[]{fac==0?1<<10:(fac+3)<<5|clock<<10|1});}
 /** 1.7.0 tests (MapT170): each road or geometry read takes SLOW ms; the next THROW road reads throw */
 static long SLOW;static int THROW;
 static void slow(){if(SLOW>0)try{Thread.sleep(SLOW);}catch(InterruptedException e){}}
 static long[] road(long p,long link,int d){calls++;slow();if(THROW>0){THROW--;throw new IllegalStateException("test");}L me=null;for(L l:R)if(l.id==link)me=l;if(me==null)return new long[]{1,-5,0,0,0,0,0,0,0,0,0};String n=d==1?me.b:me.a;List<L> o=new ArrayList<>();for(L l:R)if(l!=me&&(l.a.equals(n)||l.b.equals(n)))o.add(l);
  List<long[]> c=new ArrayList<>();for(L l:o){int[] r=CODE.get(me.id+">"+l.id);if(r!=null)c.add(new long[]{0xff00ff0000ff0101L,(long)r[0]<<16,l.id,7,-1,-1});}
  double[][] mid=MID.getOrDefault(me.id,new double[0][]);int w=mid.length;long[] v=new long[11+2+w+2*o.size()+6*c.size()];long[] h={1,0,Math.round(len(me)),2,2+w,me.over,me.under,0,o.size(),c.size(),2};System.arraycopy(h,0,v,0,11);long[] a=pt(me.a),b=pt(me.b);v[11]=a[0]<<32|a[1]&0xffffffffL;for(int j=0;j<w;j++){long[] y=pt(mid[j]);v[12+j]=y[0]<<32|y[1]&0xffffffffL;}v[12+w]=b[0]<<32|b[1]&0xffffffffL;int i=13+w;for(L l:o){v[i++]=7;v[i++]=l.id;}for(long[] x:c){System.arraycopy(x,0,v,i,6);i+=6;}return v;}
 static double along=-1;static long[] place(){calls++;if(DEAD)return new long[]{-4};for(L l:R)if(l.id==at)return along<0?new long[]{-3}:new long[]{0,7,at,dir,Math.round(along),Math.round(len(l))};return new long[]{-4};}
 /** 1.7.1 (approvals 60, 62): the engine's place and speed for the record; none unless a test sets it */
 static long[] WHERE={-40};static long[] where(){return WHERE.clone();}
 static long[] PIC={0,11,12163,12165,3};static Map<String,long[]> PICS=new HashMap<>();static int KIND=5;static int pics;static String asked="";
 /** 1.6.3 test read: {status, lanes, records, of type 1..4} of going from road l onto road m, and the reads */
 static long[] LANES={0,-1,0,0,0,0,0};static int laneReads;static String laneAsked="";static long[] lanes(long p,long l,int d,long q,long m){laneReads++;laneAsked=l+":"+d+">"+m;return LANES.clone();}
 static long[] COLOUR={0,0,-1,0,0,0};static long[] picture(long p,long l,int d,long q,long m){calls++;pics++;asked=l+":"+d+">"+m;long[] x=PICS.containsKey(l+">"+m)?PICS.get(l+">"+m):PIC;return x.clone();}
 /** raw code of a motorway exit: kind 2, road 2 (urban expressway) or 3 (motorway) */
 static void ecode(L f,L t,int road,int clock){CODE.put(f.id+">"+t.id,new int[]{2|road<<5|clock<<10});}
 /** raw code of the way onto a motorway: kind 1, road 2 or 3 */
 static void ncode(L f,L t,int road,int clock){CODE.put(f.id+">"+t.id,new int[]{1|road<<5|clock<<10});}
 static int kinds;static int LINK=0;static Map<Long,int[]> KINDS=new HashMap<>();
 /** road type and link type of one road; the others have KIND and LINK */
 static void kind(L l,int type,int link){KINDS.put(l.id,new int[]{type,link});}
 static long[] kind(long p,long l){kinds++;calls++;int[] k=KINDS.get(l);return new long[]{0,k!=null?k[0]:KIND,7,3,4,5,k!=null?k[1]:LINK};}
 /** 1.8.0 (approval 112): as the engine's Spawn gives them, link type 0 unless TYPE has one, every road may be entered; OUTS: the status, -40 (not there) unless a test sets 0 */
 /** 1.1.1 (approval 328): roads of one way, from a to b */
 static Set<Long> ONE=new HashSet<>();static long OSLOW,OUTS=-40;static int outs;static Map<Long,Integer> TYPE=new HashMap<>();
 static long[] outs(long p,long link,int d){calls++;outs++;if(OSLOW>0)try{Thread.sleep(OSLOW);}catch(InterruptedException e){}if(OUTS!=0)return new long[]{OUTS};L me=null;for(L l:R)if(l.id==link)me=l;if(me==null)return new long[]{-5};String n=d==1?me.b:me.a;List<L> m=new ArrayList<>();for(L l:R)if(l.a.equals(n)||l.b.equals(n))m.add(l);
  long[] v=new long[6+11*m.size()];v[1]=me.id;v[2]=type(me);v[3]=me.under;v[5]=m.size();int i=6;for(L l:m){boolean s=l.a.equals(n);long[] a=pt(n),b=pt(s?l.b:l.a);long[] x={7,l.id,l.id,s?1:0,s||!ONE.contains(l.id)?1:0,type(l),0,a[0],a[1],b[0],b[1]};System.arraycopy(x,0,v,i,11);i+=11;}return v;}
 /** 0.3.0 (approval 219): {status, language, letters} of a road's name; none (-50) unless a test sets one */
 static Map<Long,String> NAMES=new HashMap<>();static int names;static long[] name(long p,long link){names++;String s=NAMES.get(link);if(s==null)return new long[]{-50};long[] v=new long[2+s.length()];v[1]=3;for(int i=0;i<s.length();i++)v[i+2]=s.charAt(i);return v;}
 private static int type(L l){Integer t=TYPE.get(l.id);return t==null?0:t;}
 /** trial (357) */
 static long[] BEGIN={0,1,1},CHECKS={5,0,0,0,0,0};static long[] begin(long[] r){return BEGIN.clone();}static long[] checks(){return CHECKS.clone();}
}
