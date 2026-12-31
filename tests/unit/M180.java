package epp;
import java.io.*;import java.lang.reflect.*;import java.util.*;
/** 1.8.0, the map side alone. Approval 112: StockStreets on made-up layouts (no real place, metres around 37 N 127 E). Approvals 107, 108: the notes of a junction drawn or
 *  refused. Approval 111: the stock's distance at every change and how often it sends a name again. The new guard flag alone. */
public class M180{static int bad;static PrintStream real=System.out;
 static void ck(String w,boolean ok,String g){real.println((ok?"  ok    ":"  WRONG ")+w+"  ["+g.trim()+"]");if(!ok)bad++;}
 // ---- a road net: nodes in metres, roads from a to b; both ways unless one way
 static final class L{long id;String a,b;int type;boolean one,cx,under;}
 static Map<String,double[]> N=new HashMap<>();static List<L> R=new ArrayList<>();static Set<String> ban=new HashSet<>();static int nation,reads;static long fails;
 static void clear(){N.clear();R.clear();ban.clear();nation=0;reads=0;fails=0;}
 static void n(String k,double e,double no){N.put(k,new double[]{e,no});}
 static L r(String a,String b,int type){L l=new L();l.id=100+R.size();l.a=a;l.b=b;l.type=type;R.add(l);return l;}
 static L one(String a,String b,int type){L l=r(a,b,type);l.one=true;return l;}
 static long[] pt(String k){double[] d=N.get(k);return new long[]{Math.round((127+Math.toDegrees(d[0]/(6371000*Math.cos(Math.toRadians(37)))))*360000),Math.round((37+Math.toDegrees(d[1]/6371000))*360000)};}
 /** as MapLib.outs: all roads at the end, the road itself too */
 static final StockStreets.Reader RD=new StockStreets.Reader(){public long[] read(long p,long link,int dir){reads++;L me=null;for(L l:R)if(l.id==link)me=l;if(me==null||link==fails)return new long[]{-5};String at=dir==1?me.b:me.a;
  List<L> m=new ArrayList<>();for(L l:R)if(l.a.equals(at)||l.b.equals(at))m.add(l);long[] o=new long[6+11*m.size()];o[1]=me.id+1000;o[2]=me.type;o[3]=me.under?1:0;o[4]=nation;o[5]=m.size();int i=6;
  for(L l:m){boolean s=l.a.equals(at);long[] q=pt(at),w=pt(s?l.b:l.a);long[] x={7,l.id,l.id+1000,s?1:0,(s||!l.one)&&!ban.contains(me.id+">"+l.id)?1:0,l.type,l.cx?1:0,q[0],q[1],w[0],w[1]};System.arraycopy(x,0,o,i,11);i+=11;}return o;}};
 static CompoundJunction.Plain p(L in,double approach,double asked,double chosen){CompoundJunction.Plain p=new CompoundJunction.Plain();p.parcel=7;p.link=in.id;p.direction=1;p.approach=approach;p.requested=asked;p.chosen=chosen;p.left=asked<0;p.right=asked>0;return p;}
 static String go(CompoundJunction.Plain p){StockStreets s=StockStreets.of(p,RD);return s.roads==0?"none "+s.why:s.roads+"/"+Math.round(s.direction/7.5)+" "+s.path+" "+s.engineRoads+"/"+s.engineDir;}
 // the car comes from the south to A
 static L in(){clear();n("S",0,-100);n("A",0,0);return r("S","A",0);}
 static PrintStream cap(ByteArrayOutputStream b)throws Exception{return new PrintStream(b,true,"UTF-8");}
 static String stock(int type,int[] w,String[] s)throws Exception{ByteArrayOutputStream b=new ByteArrayOutputStream();System.setOut(cap(b));Stock.data(type,w,null,s,null);System.setOut(real);return b.toString("UTF-8");}
 static int[] frame(int pic,int bar,int dist){return new int[]{pic,9,12,dist,0,0,bar,0};}
 public static void main(String[] a)throws Exception{L i;String g;
  // the shape supposed at re-audit item 4: at the node itself straight on and a road 67 degrees to the right, a third road at another corner of the loop
  i=in();n("W",0,80);n("E",92,38);n("C",-20,15);n("X",-60,60);r("A","W",0);r("A","E",0);r("W","C",0);r("C","X",0);
  g=go(p(i,0,90,67));ck("112 no road inside the junction: that one node only (item 4: 9 / 9)",g.equals("9/9 one node 9/9"),g);
  ck("112   one read",reads==1,""+reads);
  // a divided road: right at A, left and straight at B 20 m on, an inside road between; the way in from the right at B is one way
  i=in();n("B",0,20);n("E",100,0);n("E2",100,20);n("W",-100,20);n("M",0,120);r("A","E",0);r("A","B",8);r("B","W",0);r("B","M",0);one("E2","B",0);n("U",-100,0);one("U","A",0);
  g=go(p(i,0,-90,-90));ck("112 a divided road, left: over the inside road, the roads that may not be entered left out (2065 / 36)",g.equals("2065/36 merged 2065/36"),g);
  g=go(p(i,0,90,90));ck("112   the same to the right",g.equals("2065/12 merged 2065/12"),g);
  R.get(2).one=true;String t=R.get(2).a;R.get(2).a=R.get(2).b;R.get(2).b=t;g=go(p(i,0,-90,-90));ck("112 the inside road is one way toward the car: not walked, today's stays",g.equals("none fewer than two roads"),g);
  // one inside road and three roads in all: the node alone, also what may not be entered
  i=in();n("B",0,20);n("E",100,0);r("A","B",8);one("E","A",0);g=go(p(i,0,90,90));ck("112 one inside road of three: the node alone, a one way road toward it too",g.equals("17/12 one node 17/12"),g);
  // inside roads in a row: two are walked, not a third
  i=in();n("B",0,20);n("C",0,40);n("D",0,60);n("E",100,0);n("F",-100,40);n("G",-100,60);n("Q",40,-40);r("A","E",0);r("A","Q",0);r("A","B",8);r("B","C",8);r("C","D",8);r("C","F",0);r("D","G",0);
  StockStreets s=StockStreets.of(p(i,0,-90,-90),RD);g=s.note(1,0);ck("112 two inside roads in a row: the road after the second counts, after the third not",s.roads!=0&&s.arms.size()==3&&g.contains(" -90:0:1:2")&&g.contains("path merged used stock"),g);
  // a ring of inside roads ends
  i=in();n("B",0,20);n("C",20,20);n("D",20,0);n("W",-100,20);n("E",100,20);n("E1",100,0);r("A","B",8);r("B","C",8);r("C","D",8);r("D","A",8);r("B","W",0);r("C","E",0);r("D","E1",0);g=go(p(i,0,-90,-90));ck("112 a ring of inside roads: it ends, each road once",g.startsWith("2064/36 merged"),g);
  i=in();n("W",-100,0);n("E",100,0);r("A","W",0);r("A","E",0).cx=true;g=go(p(i,0,-90,-90));ck("112 a complex road: none, today's stays",g.equals("none a complex road"),g);
  i=in();n("W",-100,0);n("E",100,0);n("M",0,100);r("A","W",0);r("A","E",0xb);r("A","M",0);g=go(p(i,0,-90,-90));ck("112 link type 11 is left out",g.startsWith("2049/36 one node"),g);
  nation=8;g=go(p(i,0,-90,-90));ck("112   for nation 8 it is an inside road",g.contains("merged")||g.startsWith("none"),g);
  i=in();i.under=true;n("W",-100,0);n("E",100,0);n("M",0,100);r("A","W",0);one("E","A",0);r("A","M",0);g=go(p(i,0,-90,-90));ck("112 out of an underpass: what may not be entered is left out",g.startsWith("2049/36"),g);
  i=in();n("W",-100,0);n("M",0,100);r("A","W",0);r("A","M",0);g=go(p(i,0,-90,-30));ck("112 another way out than today's (60 degrees): none",g.equals("none another way out"),g);
  g=go(p(i,0,90,90));ck("112 no road to the turn's side: none",g.equals("none no way out"),g);
  n("W2",-80,-60);r("A","W2",0);g=go(p(i,0,-90,-90));ck("112 two roads to the turn's side: none, as today's rule",g.equals("none no way out"),g);
  i=in();n("W",-100,0);r("A","W",0);g=go(p(i,0,-90,-90));ck("112 one road: none",g.equals("none fewer than two roads"),g);
  i=in();n("B",0,20);n("E",100,0);n("Z",50,-50);n("W",-100,20);L k=r("A","B",8);r("A","E",0);r("A","Z",0);r("B","W",0);fails=k.id;g=go(p(i,0,-90,-90));ck("112 the inside road cannot be read: none",g.equals("none not read inside -5"),g);
  fails=i.id;g=go(p(i,0,-90,-90));ck("112 the road in cannot be read: none",g.equals("none not read -5"),g);
  // ---- 107, 108: the notes, from a snapshot of one node (rows of form 2: {parcel, link, status, length, points, x y of the first, second, last but one, last})
  double[][] w={{0,-300},{100,0},{0,100},{-100,0}};g=snap(w,2);ck("107 a crossroad, right turn: ours and the engine's the same",g.equals("true | ours 2065/12 engine 2065/12 arms *90,0,-90 | null"),g);
  g=snap(new double[][]{{0,-300},{100,0},{0,100},{12,99}},2);ck("107 two roads in one sector: refused with overlap (as before), its roads told",g.startsWith("false | null |  overlap")&&g.contains("roads 4 asked 90")&&g.contains("arms *90,0,7"),g);
  g=snap(new double[][]{{0,-300},{100,0},{70,-70},{0,100}},2);ck("343 two roads to the right, 45 degrees apart: the one at 90",g.startsWith("true | ours ")&&g.contains("/12 ")&&g.contains("arms *90,135,0"),g);
  g=snap(new double[][]{{0,-300},{99,14},{98,-20},{0,100}},2);ck("108 two roads to the right, about as near to 90: refused, sides 2",g.startsWith("false")&&g.contains(" sides 2 roads 4 asked 90 "),g);
  g=snap(new double[][]{{0,-300},{0,100},{-100,0}},2);ck("108 none to the right: refused, far",g.contains(" far")&&g.contains(" sides 0 "),g);
  // ---- 111
  Field f=Stock.class.getDeclaredField("phone");f.setAccessible(true);f.setBoolean(null,false);
  g=stock(0,frame(13,3,120),null);ck("111 a turn frame",g.contains("turn display 13 streets 9 dir 12 combi 0 unit 0 bar 3 dist 120.0"),g);
  g=stock(0,frame(13,3,110),null);ck("111 only the distance changed: a line",g.contains("bar 3 dist 110.0"),g);g=stock(0,frame(13,3,110),null);ck("111 nothing changed: none",g.isEmpty(),g);
  g=stock(0x64,null,new String[]{"가길"});ck("111 a name",g.contains("name \"가길\"")&&!g.contains("again"),g);
  g="";for(int j=0;j<12;j++){g+=stock(0x64,null,new String[]{"가길"});Thread.sleep(100);}ck("111 the same name about ten times a second: one line a second with the count",g.trim().split("\n").length==1&&g.matches("(?s).*name again (9|10|11) in 1\\d\\d\\d ms \"가길\".*"),g);
  g=stock(0x64,null,new String[]{"나길"});ck("111 another name: what was left, then the name",g.contains("name again")&&g.contains("name \"나길\""),g);
  f.setBoolean(null,true);g="";for(int j=0;j<12;j++){g+=stock(0x64,null,new String[]{"나길"});Thread.sleep(100);}ck("111 while the phone guides: not counted",g.isEmpty(),g);f.setBoolean(null,false);
  // ---- the guard: dying in the new read turns only that off
  File st=File.createTempFile("guard","");MapRead.Guard d=MapRead.Guard.open(st,5,1);d.begin();d.active();d.streets(true);d=MapRead.Guard.open(st,5,2);g=""+d.begin()+" "+d.streetsOff()+" "+d.whereOff()+" "+d.lanesOff()+" "+d.kindsOff()+" "+d.picturesOff();
  ck("112 the app died in the new read: that alone is off",g.equals("null true false false false false"),g);
  d.active();d=MapRead.Guard.open(st,6,3);g=""+d.begin()+" "+d.streetsOff();ck("112 also after the next start",g.equals("null true"),g);
  System.out.println(bad==0?"M180 ok":"M180 WRONG "+bad);System.exit(bad==0?0:1);}
 static String snap(double[][] q,int type){clear();n("A",0,0);long[] at=pt("A");StringBuilder b=new StringBuilder("1000,2,0,"+q.length+","+q.length+",1");for(int j=0;j<q.length;j++){n("q"+j,q[j][0],q[j][1]);long[] e=pt("q"+j);
   for(long v:new long[]{7,200+j,0,100,2,at[0],at[1],e[0],e[1],at[0],at[1],e[0],e[1]})b.append(',').append(v);}
  double[] c={0,-200};n("car",c[0],c[1]);long[] m=pt("car");float[] r=StockMapJunction.drawTarget(b.toString(),1000,m[0]/360000.0,m[1]/360000.0,0,"",type,0,false,0,200,650,0);
  return (r!=null)+" | "+StockMapJunction.streets()+" | "+StockMapJunction.refused()+(r==null?" | "+StockMapJunction.diagnostic():"");}
}
