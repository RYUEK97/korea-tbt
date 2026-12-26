package epp;
/** 1.7.7, approval 99: epp/MapJunctionDisplay alone, with scripted lookups (the node found or none, the time, the phone's distance).
 *  A and B are two forks 38 m apart, the car 300 m before A. */
public class M177{static int bad;static final String A="7:45720000:13320000:60",B="7:45720000:13320124:60";static final double LO=127.0,LA=37.0-300/111194.9;
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok    ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static MapJunctionDisplay d;static long t;static StringBuilder s;
 /** one lookup ms after the last: n the node found (null: none), m the phone's distance; F confirmed (its picture), c being confirmed, h held, - nothing */
 static void go(String turn,String n,long ms,float m){t+=ms;float[] f=d.apply(turn,n,n==null?null:new float[]{n==A?91:88,0,0,m,0,0,0,0,0},t,m,650,LO,LA);
  s.append(f!=null?(d.state.equals("confirmed-target-hold")?"h":"F")+(int)f[0]+(d.over?"k":""):d.state.equals("confirming-node")?"c":"-").append(' ');}
 static void begin(){d=new MapJunctionDisplay();t=1000000;s=new StringBuilder();}
 static String run(Object... x){begin();float m=300;for(Object o:x){if(o instanceof Integer){t+=(Integer)o;continue;}go("5",(String)o,420,m);m-=5;}return s.toString().trim();}
 public static void main(String[] z){String N=null,r;
  r=run(A,A);ck("found twice in a row: confirmed, as before",r.equals("c F91"),r);
  r=run(A,N,A);ck("found, missed, found: confirmed at the second find (1.7.6: at a third)",r.equals("c - F91k"),r);
  r=run(A,N,N,N,N,N,N,A);ck("six misses, 2.9 s: still remembered",r.endsWith("- F91k"),r);
  r=run(A,N,N,N,N,N,N,N,A,A);ck("seven misses, 3.4 s: forgotten, confirmed anew by two finds",r.endsWith("- c F91"),r);
  r=run(A,N,3000,A,A);ck("a miss and a pause of 3 s: forgotten",r.equals("c - c F91"),r);
  r=run(A,B,A,B,A,B);ck("two forks in turn: never confirmed",r.equals("c c c c c c"),r);
  r=run(A,N,B,N,A,N,B);ck("two forks in turn with misses between: never confirmed (the other fork begins anew each time)",r.equals("c - c - c - c"),r);
  r=run(A,N,B,B);ck("the one, a miss, the other twice: the other, by its own two finds",r.equals("c - c F88"),r);
  r=run(A,N,B,N,B);ck("the one, a miss, the other, a miss, the other: the other, over its own miss",r.equals("c - c - F88k"),r);
  r=run(A,N,A,B,N,B,A);ck("confirmed over a miss, then the other fork and misses: the confirmed one is held, as before",r.equals("c - F91k h91k h91k h91k F91k"),r);
  begin();go("5",A,420,300);go("5",N,420,295);go("6",A,420,290);go("6",A,420,285);r=s.toString().trim();ck("another turn after the miss: nothing carried over",r.equals("c - c F91"),r);
  begin();go("5",A,420,300);go("5",N,420,250);go("5",A,420,295);go("5",A,420,290);r=s.toString().trim();ck("the phone's distance 45 m up after the miss (a new route): nothing carried over",r.equals("c - c F91"),r);
  begin();go("5",A,420,300);go("5",N,420,295);t-=5000;go("5",A,420,290);r=s.toString().trim();ck("the clock set back: not confirmed by the old find",r.equals("c - c"),r);
  begin();go("5",A,100,300);go("5",N,100,298);go("5",A,100,296);go("5",A,100,294);go("5",A,100,292);r=s.toString().trim();ck("found again within 350 ms of the first find: not yet, as before; then confirmed",r.equals("c - c c F91k"),r);
  begin();go("5",A,420,300);go("5",A,420,295);go("5",N,420,200);go("5",N,420,400);go("5",A,420,300);r=s.toString().trim();
  ck("a confirmed fork let go (the phone's distance no longer reaches it): not remembered, begins anew",r.equals("c F91 - - c"),r);
  begin();go("5",A,420,300);go("5",N,420,295);ck("remembers() while the miss is young, not 3 s on",d.remembers(t)&&d.remembers(t+2500)&&!d.remembers(t+2600)&&A.equals(d.node()),d.node());
  System.out.println(bad==0?"M177 ok":"M177 WRONG "+bad);System.exit(bad==0?0:1);}}
