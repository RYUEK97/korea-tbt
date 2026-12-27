package epp;
import java.util.*;
/** 1.8.1, approval 116: the map's walk to the junction ahead over a bend at a fork (StockMapLookahead). Roads made up, metres around 37 N 127 E. */
public class M181{static int bad;static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok    ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static Map<String,double[]> N=new HashMap<>();static List<String[]> R=new ArrayList<>();
 static void n(String k,double e,double no){N.put(k,new double[]{e,no});}static void r(String a,String b){R.add(new String[]{a,b});}
 static long[] pt(String k){double[] d=N.get(k);return new long[]{Math.round((127+Math.toDegrees(d[0]/(6371000*Math.cos(Math.toRadians(37)))))*360000),Math.round((37+Math.toDegrees(d[1]/6371000))*360000)};}
 static final StockMapLookahead.Reader RD=new StockMapLookahead.Reader(){public long[] read(long p,long link,int dir){String at=R.get((int)link-1)[dir==1?1:0];List<Integer> m=new ArrayList<>();m.add((int)link-1);for(int i=0;i<R.size();i++)if(i!=link-1&&(R.get(i)[0].equals(at)||R.get(i)[1].equals(at)))m.add(i);
  long[] o=new long[5+13*m.size()];o[0]=2;o[2]=o[3]=m.size();o[4]=1;int j=5;for(int i:m){long[] a=pt(R.get(i)[0]),b=pt(R.get(i)[1]);double[] x=N.get(R.get(i)[0]),y=N.get(R.get(i)[1]);long[] v={7,i+1,0,Math.round(Math.hypot(x[0]-y[0],x[1]-y[1])),2,a[0],a[1],b[0],b[1],a[0],a[1],b[0],b[1]};System.arraycopy(v,0,o,j,13);j+=13;}return o;}};
 /** the car 300 m before F, target from the car; kind 1 a roundabout */
 static String go(float target,int kind){double[] c={0,-300};n("car",c[0],c[1]);long[] m=pt("car");long[] g=StockMapLookahead.find(RD.read(7,1,1),1,m[0]/360000.0,m[1]/360000.0,target,1,kind,RD);return (g==null?"none":"at "+g[5])+" "+StockMapLookahead.lastReason+StockMapLookahead.bend;}
 /** road 1 north to F; there one way bends by b degrees, 70 m on is the junction J; the other leaves at s degrees */
 static void lay(double b,double s){N.clear();R.clear();n("S",0,-500);n("F",0,0);double x=Math.toRadians(b),y=Math.toRadians(s);n("J",70*Math.sin(x),70*Math.cos(x));n("O",200*Math.sin(y),200*Math.cos(y));n("A",70*Math.sin(x)+200,70*Math.cos(x));n("B",70*Math.sin(x)-200,70*Math.cos(x)-20);r("S","F");r("F","J");r("F","O");r("J","A");r("J","B");}
 public static void main(String[] a){String g;
  lay(60,-90);g=go(370,0);ck("116 a bend of 60 degrees, the other way at 90: the junction after it",g.equals("at 370 matched-hop-1 bend 60/90"),g);
  lay(60,-79);g=go(370,0);ck("116 the second only 19 degrees worse: ended, as before",g.equals("none ambiguous-forward-continuation bend 60/79 stop"),g);
  lay(76,-120);g=go(370,0);ck("116 a bend of 76 degrees: ended, as before",g.equals("none ambiguous-forward-continuation bend 76/120 stop"),g);
  lay(60,-90);g=go(370,1);ck("116 a roundabout asked for: ended, as before",g.startsWith("none ambiguous-forward-continuation")&&g.endsWith("stop"),g);
  lay(60,-90);g=go(300,0);ck("116 the junction asked for is the fork itself: as before",g.startsWith("at 300 matched-hop-0"),g);
  lay(60,-90);g=go(320,0);ck("116 the fork found, 20 m off, comes first: no walk over the bend, as before",g.startsWith("at 300 matched-nearest-node")&&g.endsWith("stop"),g);
  lay(60,-90);g=go(440,0);ck("116 no junction at that distance after the bend: none",g.startsWith("none"),g);
  lay(20,-90);g=go(370,0);ck("116 up to 30 degrees: as before, nothing told",g.equals("at 370 matched-hop-1"),g);
  lay(20,-30);g=go(370,0);ck("116 two alike: ended, as before",g.equals("none ambiguous-forward-continuation bend 20/30 stop"),g);
  // 0.1.1, approval 190: the junctions a walk came to, metres from the car and roads there
  lay(60,-90);go(440,0);g=StockMapLookahead.nodes+" to "+Math.round(StockMapLookahead.reached);ck("190 none at that distance: the fork and the junction it came to, and how far",g.equals(" 300/3 370/3 to 570"),g);
  lay(60,-79);go(370,0);g=StockMapLookahead.nodes+" to "+Math.round(StockMapLookahead.reached);ck("190 ended at the fork: that one",g.equals(" 300/3 to 300"),g);
  StockMapLookahead.find(null,1,127,37,100,1,0,RD);g=StockMapLookahead.nodes+" to "+Math.round(StockMapLookahead.reached);ck("190 not begun: nothing of the walk before",g.equals(" to -1"),g);
  System.out.println(bad==0?"M181 ok":"M181 "+bad+" WRONG");System.exit(bad==0?0:1);}}
