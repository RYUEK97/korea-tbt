package epp;import android.content.*;
/** 1.7.5, approval 87: a guidance without its first distance: the compass 8 for 3 s, then the search picture 9 until a distance comes
 *  (K7: 90 s, the HUD does not draw 8). KorTbt alone with its own clock; picture/busy per second */
public class V175{static int bad;static long t=9000000;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){}};
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok    ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static int[] up(int idx,int rem,long dt){t+=dt;KorTbt.seen(rem,rem>0?rem+" m":"");KorTbt.between(0);KorTbt.trip(668);return KorTbt.turn(67,idx,2,0,0,0,rem,1,"","우회전",null,t);}
 static void fresh(){KorTbt.end(ctx);KorTbt.arrived(ctx,null,t);t+=60000;}
 static String wait(int s){StringBuilder b=new StringBuilder();for(int i=0;i<=s;i++){int[] r=up(3,0,i==0?0:1000);b.append(r[0]).append('/').append(KorTbt.busy).append(' ');}return b.toString().trim();}
 public static void main(String[] a){String w;int[] r;
  KorTbt.heading(10);fresh();w=wait(0);r=up(3,213,800);ck("0.8 s start: compass, then the turn, no 9",w.equals("8/2")&&r[0]!=9&&r[0]!=8,w+" then "+r[0]);
  fresh();w=wait(90);ck("90 s start: 8 for the first 3 s, then 9 all along",w.startsWith("8/2 8/2 8/2 9/9 9/9")&&!w.substring(12).contains("8/2"),w.substring(0,40)+"...");
  r=up(9,369,1000);ck("the first distance: the turn's picture at once, a far one, so its name empty (1.8.0, approval 106)",r[0]!=9&&r[0]!=8&&KorTbt.busy==0&&r[3]==0&&"".equals(KorTbt.name),r[0]+" busy "+KorTbt.busy+" name "+KorTbt.name);
  fresh();w=wait(2);ck("the next guidance waits its own 3 s anew",w.equals("8/2 8/2 8/2"),w);
  fresh();w=wait(8);fresh();w=wait(4);ck("ended while 9 stood, then a new start: 8 first again",w.startsWith("8/2 8/2 8/2 9/9"),w);
  fresh();wait(8);up(3,200,1000);r=up(3,0,1000);ck("0 m on the way with a distance known before: no 9",r[0]!=9&&r[0]!=8,""+r[0]);
  System.out.println(bad==0?"V175 ok":"V175 "+bad+" WRONG");System.exit(bad==0?0:1);}}
