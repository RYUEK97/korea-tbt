package epp;
import android.content.*;import java.io.*;import java.lang.reflect.*;import java.util.*;
/** Korea TBT 0.0.2, approval 179: the places of the map's side and of the stock's record where a fault put in on purpose had gone unseen. Roads and
 *  places made up. */
public class M002{static int bad;
 static void ck(String what,Object got,Object want){boolean ok=String.valueOf(got).equals(String.valueOf(want));if(!ok)bad++;System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]"+(ok?"":" not ["+want+"]"));}
 static final double LAT=1.5,LON=2.5;
 /** a point e metres to the east and n to the north, in 1/360000 degree */
 static long[] pt(double e,double n){return new long[]{Math.round((LON+Math.toDegrees(e/(6371000*Math.cos(Math.toRadians(LAT)))))*360000),Math.round((LAT+Math.toDegrees(n/6371000))*360000)};}
 static GuideFork.Road road(double length,double... en){GuideFork.Road r=new GuideFork.Road();r.length=length;r.p=new long[en.length/2][];for(int i=0;i<r.p.length;i++)r.p[i]=pt(en[2*i],en[2*i+1]);return r;}
 static double lon(double e){return LON+Math.toDegrees(e/(6371000*Math.cos(Math.toRadians(LAT))));}static double lat(double n){return LAT+Math.toDegrees(n/6371000);}
 static CompoundGeometry.Edge edge(int id,int[] a,int[] b,int over,int under){double l=Math.hypot(a[0]-b[0],a[1]-b[1]);long[] p=pt(a[0],a[1]),q=pt(b[0],b[1]),na=pt(a[0]+(b[0]-a[0])*.2,a[1]+(b[1]-a[1])*.2),nb=pt(b[0]+(a[0]-b[0])*.2,b[1]+(a[1]-b[1])*.2);
  return new CompoundGeometry.Edge(new long[]{1,id,0,Math.round(l),2,p[0],p[1],na[0],na[1],nb[0],nb[1],q[0],q[1],over,under});}
 /** four nodes 20 m apart, the car on the south side's road between two of them, a road out at each; mark: which edge is an overpass or underpass */
 static String corrected(int mark,int over,int under){int[][] n={{0,0},{20,0},{20,20},{0,20}};int[][] o={{0,-150},{150,0},{20,150},{-150,20}};CompoundGeometry.Graph g=new CompoundGeometry.Graph();List<CompoundGeometry.Edge> e=new ArrayList<>();
  for(int i=0;i<4;i++)e.add(edge(i+1,n[i],n[(i+1)%4],mark==i+1?over:0,mark==i+1?under:0));for(int i=0;i<4;i++)e.add(edge(i+5,o[i],n[i],mark==i+5?over:0,mark==i+5?under:0));
  // the chord from the entry (0,0) across to (20,20): the car's road by the map
  e.add(edge(9,n[0],n[2],mark==9?over:0,mark==9?under:0));for(CompoundGeometry.Edge x:e)g.add(x);
  Set<String> ring=new HashSet<>();for(int i=0;i<4;i++)ring.add(e.get(i).id);for(int i=0;i<4;i++)g.queried.add(e.get(i).a);
  g.incoming=e.get(8).id;g.root=e.get(8).b;long[] r=e.get(8).point(g.root);g.x=r[0];g.y=r[1];g.distance=200;CompoundGeometry.Graph c=CompoundJunction.externalApproach(g,ring,0);return c==null?"none":c.incoming.equals(e.get(4).id)+" "+Math.round(c.distance);}
 static String pos(double la,double lo,int h)throws Exception{Field f=MapRead.class.getDeclaredField("lat"),g=MapRead.class.getDeclaredField("lon");f.setAccessible(true);g.setAccessible(true);f.setDouble(null,77);g.setDouble(null,77);Intent i=new Intent("x");String X="com.hkmc.telematics.gis.extra.";i.putExtra(X+"LAT",la).putExtra(X+"LON",lo);i.putExtra(X+"HEADING",h);MapRead.position(i);return f.getDouble(null)==la&&g.getDouble(null)==lo?"taken":f.getDouble(null)==77?"left out":"?";}
 static String logged(Runnable r)throws Exception{PrintStream real=System.out;ByteArrayOutputStream b=new ByteArrayOutputStream();System.setOut(new PrintStream(b,true));try{r.run();}finally{System.setOut(real);}return b.toString("UTF-8").trim().replaceAll(" *\n *"," | ");}
 public static void main(String[] a)throws Exception{
  System.out.println("-- GuideFork: the metres left on the car's road, by the receiver");
  GuideFork.Road e=road(1000,0,0,1000,0),n=road(1000,0,0,0,1000),bent=road(1000,0,0,500,0,500,500);String s="";
  for(int m:new int[]{100,250,500,900})s+=Math.round(GuideFork.remaining(e,1,lon(m),lat(0)))+"/"+Math.round(GuideFork.remaining(e,0,lon(m),lat(0)))+" ";ck("eastwards, 100 250 500 900 m along, going on / coming back",s,"900/100 750/250 500/500 100/900 ");
  s="";for(int m:new int[]{100,250,500,900})s+=Math.round(GuideFork.remaining(n,1,lon(0),lat(m)))+"/"+Math.round(GuideFork.remaining(n,0,lon(0),lat(m)))+" ";ck("northwards",s,"900/100 750/250 500/500 100/900 ");
  ck("round a corner, before and after it",Math.round(GuideFork.remaining(bent,1,lon(400),lat(5)))+" "+Math.round(GuideFork.remaining(bent,1,lon(505),lat(300))),"600 200");
  ck("39 m beside the road, 41 m beside it",Math.round(GuideFork.remaining(e,1,lon(500),lat(39)))+" "+Math.round(GuideFork.remaining(e,1,lon(500),lat(41))),"500 -1");
  System.out.println("-- GuideFork: near picture and direction of each far picture");s="";
  for(int f:new int[]{91,90,85,84,88,87,82,81,GuideFork.EXIT_LEFT,GuideFork.EXIT_RIGHT}){float[] x=GuideFork.frame(f,300);s+=f+":"+(int)x[0]+"/"+(int)x[2]+" ";}
  ck("frame",s,"91:46/270 90:45/90 85:45/270 84:46/90 88:44/270 87:43/90 82:43/270 81:44/90 "+GuideFork.EXIT_LEFT+":18/270 "+GuideFork.EXIT_RIGHT+":17/90 ");
  System.out.println("-- GuideFork: which way a road leaves the fork: by its first metres there, whichever end that is");
  for(int turned=0;turned<2;turned++){final Map<Long,long[]> R=new HashMap<>();final boolean t=turned==1;
   // road 1 north to the fork (0,0); 2 goes on to the left for 60 m, then to the right; 3 the other way round; the left one has the underpass's code
   R.put(1L,rec(500,new double[]{0,-500,0,0},new long[]{2,3},new int[]{2,1<<10|4<<5,3,3<<10|6<<5}));
   double[] l={0,0,-20,57,240,160},r={0,0,20,57,-240,160};R.put(2L,rec(340,t?back(l):l,new long[0],new int[0]));R.put(3L,rec(340,t?back(r):r,new long[0],new int[0]));
   GuideFork.Reader rd=new GuideFork.Reader(){public long[] read(long p,long k,int d){long[] x=R.get(k);if(x==null)return null;boolean out=k==1?d==1:d==(t?0:1);return out||k==1?x:x;}};
   GuideFork.look(7,1,1,200,500,lon(0),lat(-300),13,GuideFork.NO_EXIT,300,1000000+turned*10000000L,rd);float[] f=GuideFork.look(7,1,1,200,500,lon(0),lat(-300),13,GuideFork.NO_EXIT,300,1000500+turned*10000000L,rd);
   ck("keep left, the ways drawn "+(t?"towards":"away from")+" the fork",f==null?"none "+GuideFork.why:(int)f[0]+"/"+(int)f[2],"46/270");
   f=GuideFork.look(7,1,1,200,500,lon(0),lat(-300),14,GuideFork.NO_EXIT,300,3000000+turned*10000000L,rd);ck("   keep right",f==null?"none "+GuideFork.why:(int)f[0]+"/"+(int)f[2],"46/90");}
  System.out.println("-- StockMapJunction: the engine's side streets for a turn");
  ck("right, left, straight on",Arrays.toString(StockMapJunction.engine(Arrays.asList(90.0,0.0,-90.0),0,90))+Arrays.toString(StockMapJunction.engine(Arrays.asList(90.0,0.0,-90.0),2,-90))+Arrays.toString(StockMapJunction.engine(Arrays.asList(90.0,0.0,-90.0),1,0)),"[2065, 12][2065, 36][2065, 0]");
  System.out.println("-- CompoundJunction: the car's road lies inside the junction");
  ck("no overpass or underpass there: seen from the road before it",corrected(0,0,0),"true "+(200-28));s="";for(int i=1;i<=9;i++)for(int u=0;u<2;u++)s+=corrected(i,1-u,u).equals("none")?"":i+" ";ck("one of its roads, or one that meets it, is an overpass or an underpass: left as it is",s,"");
  System.out.println("-- MapRead: which places are taken");
  ck("the poles and the date line",pos(90,10,0)+", "+pos(-90,10,0)+", "+pos(10,180,0)+", "+pos(10,-180,360),"taken, taken, taken, taken");ck("beyond them, no place, no heading",pos(90.1,10,0)+", "+pos(10,180.1,0)+", "+pos(0,0,0)+", "+pos(10,10,-1)+", "+pos(10,10,361),"left out, left out, left out, left out, left out");
  System.out.println("-- Stock: only its own frames are written down");Field ph=Stock.class.getDeclaredField("phone");ph.setAccessible(true);ph.setBoolean(null,true);
  ck("the distance left",logged(()->Stock.inside(0x17E6,new int[]{3,1,4,1})),"EPP-STOCK remain 3 unit 1 decimal 4 display 1 phone 1");ck("another kind, too few numbers, none",logged(()->{Stock.inside(0x17E5,new int[]{5,1,4,1});Stock.inside(0x17E6,new int[]{6,1,4});Stock.inside(0x17E6,null);}),"");
  ck("the HUD's list, the lanes",logged(()->{Stock.bytes(new byte[]{(byte)0xF2,1,2,3,4,5,6},0);Stock.bytes(new byte[]{(byte)0xF1,1,2,3,4,5,6},0);}),"EPP-STOCK list 1 2 3 4 | EPP-STOCK lanes 1 2 3 4 5 6");ck("another frame",logged(()->Stock.bytes(new byte[]{(byte)0xF0,1,2},0)),"");
  System.out.println(bad==0?"M002 ok":"M002 PROBLEMS "+bad);System.exit(bad==0?0:1);}
 static double[] back(double[] p){double[] q=new double[p.length];for(int i=0;i<p.length;i+=2){q[i]=p[p.length-2-i];q[i+1]=p[p.length-1-i];}return q;}
 /** a road's record as the car's map gives it (dev/map/native/guide_codes.c): the roads it goes on to, and for some the raw code */
 static long[] rec(int length,double[] en,long[] outs,int[] codes){int n=en.length/2;long[] v=new long[11+n+2*outs.length+3*codes.length];long[] h={1,0,length,2,n,0,0,0,outs.length,codes.length/2,2};System.arraycopy(h,0,v,0,11);int j=11;
  for(int i=0;i<n;i++){long[] p=pt(en[2*i],en[2*i+1]);v[j++]=p[0]<<32|p[1]&0xffffffffL;}for(long o:outs){v[j++]=7;v[j++]=o;}
  for(int i=0;i<codes.length;i+=2){long[] c={0xff00ff0000ff0101L,(long)codes[i+1]<<16,codes[i],7,-1,-1};System.arraycopy(c,0,v,j,6);j+=6;}return v;}}
