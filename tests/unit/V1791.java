package epp;
import android.content.*;
/** 1.7.9.1, approval 105: the search picture 9 only once the car is seen going for 3 s on end while the old turn's last metres stand still.
 *  K7: the phone went on to the next right turn 4 m before the old one, the car came to a stop, and its speed (from its last
 *  places, 1 to 2 s late) still said 9 km/h: 9 for 2.1 s between two equal arrows. */
public class V1791{static int bad;static long t=9000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int icon,btw;static String seq;
 static void up(int idx,int rem,int kmh,int s){t+=1000;KorTbt.seen(rem,rem+" m");KorTbt.between(btw);KorTbt.trip(-1);
  int[] r=KorTbt.turn(icon,idx,2,0,0,0,rem,1,"","가",null,t);ask=null;KorTbt.send(ctx);if(ask!=null&&kmh>=0)KorTbt.car(kmh,t);
  if(s<0)return;String p=r[0]==9?"9":"turn",last=seq.isEmpty()?"":seq.substring(seq.lastIndexOf(' ')+1);if(!last.startsWith(p+"@"))seq+=" "+p+"@"+s;}
 /** a right turn to 4 m, then the next right turn (234 m on) with the old 4 m; kmh: the car's speed each second of it; then its own distance */
 static String run(int... kmh){icon=67;btw=0;seq="";for(int m=100;m>=4;m-=8)up(6,m,30,-1);up(6,4,kmh[0],-1);
  btw=234;int s=0;for(int v:kmh)up(9,4,v,s++);for(int m=220;m>=196;m-=8)up(9,m,30,s++);return seq.trim();}
 static String fresh(int... kmh){KorTbt.end(ctx);KorTbt.heading(10);t+=60000;return run(kmh);}
 static int[] of(int... pairs){int n=0;for(int i=0;i<pairs.length;i+=2)n+=pairs[i];int[] r=new int[n];n=0;for(int i=0;i<pairs.length;i+=2)for(int j=0;j<pairs[i];j++)r[n++]=pairs[i+1];return r;}
 public static void main(String[] a){String g;
  g=fresh(of(5,9,30,0));ck("the car stops, its speed 2 s late (K7): no 9",g.equals("turn@0"),g);
  g=fresh(of(30,0));ck("the car stands: no 9",g.equals("turn@0"),g);
  g=fresh(of(20,-1));ck("no speed: no 9",g.equals("turn@0"),g);
  g=fresh(of(20,25));ck("the car goes on and no distance comes: 9 after 6 or 7 s, the turn again with its own distance",g.matches("turn@0 9@[67] turn@20"),g);
  g=fresh(of(6,25,2,0,20,25));ck("a stop in between: counted anew",g.matches("turn@0 9@1[12] turn@28"),g);
  g=fresh(of(15,0,15,25));ck("stands 15 s, then goes on: 9 within 3 or 4 s of going",g.matches("turn@0 9@1[89] turn@30"),g);
  g=fresh(of(6,25));String h=fresh(of(6,25));ck("the same turn number in a new guidance: counted anew, no 9",g.equals("turn@0")&&h.equals("turn@0"),g+" | "+h);
  System.out.println(bad==0?"V1791 ok":"V1791 WRONG "+bad);System.exit(bad==0?0:1);}}
