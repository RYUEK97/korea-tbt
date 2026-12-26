package epp;
import android.content.*;import com.hkmc.cluster.NavigationCluster;
/** 1.8.1, approval 117: KorTbt alone with a clock of its own, the phone's late update between end() and arrived() (K7). */
public class V181{static int bad;static long t=9000000;static Context ctx=new Context(){public void sendBroadcast(Intent i){}};
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok    ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static int[] up(int icon,int idx,int type,int rem,long dt){t+=dt;KorTbt.seen(rem,rem+" m");KorTbt.between(0);KorTbt.trip(-1);int[] r=KorTbt.turn(icon,idx,type,0,0,0,rem,1,"","길",null,t);KorTbt.send(ctx);return r;}
 static String s(int[] r){return "far "+KorTbt.far+(r[3]>0?" near "+r[0]+"/"+r[1]+"/"+r[2]:"");}
 static void fresh(){KorTbt.end(ctx,t);KorTbt.arrived(ctx,null,t);t+=60000;KorTbt.heading(75);}
 static StringBuilder cl=new StringBuilder();
 static NavigationCluster c=new NavigationCluster(){public void updateTBTInfo(int a,int b,float x,float d,int e,int f,int g,int h,int i){cl.append(" tbt "+a);}public void updateTPTurnListNew(byte[] b){}public void updateTPCrossroadName(CrossroadName n){}public void responseNaviAliveStatus(boolean b){}};
 public static void main(String[] a)throws Exception{String w;int[] r;
  // ---- 117: the end settles the flag, the late update comes before the app shows it (K7)
  for(int o=0;o<3;o++){fresh();for(int m=300;m>=35;m-=9)up(70,14,1,m,1000);up(70,14,1,35,1000);KorTbt.none();KorTbt.ahead(1,112,12,0,0,0,7,"","집");t+=980;cl.setLength(0);KorTbt.end(ctx,t);
   t+=o==2?1100:10;KorTbt.seen(35,"35 m");r=KorTbt.turn(70,14,1,0,0,0,35,1,"",o==1?"다른길":"길",null,t);w=s(r);t+=5;KorTbt.arrived(ctx,c,t);w+=" |"+cl;
   if(o==0)ck("117 the late update shows the flag, then the app",w.equals("far 3 | tbt 3"),w);else ck(o==1?"117 another road: the flag gives way at once":"117 more than a second later: a guidance again",!w.contains("tbt 3")&&!w.startsWith("far 3 "),w);
   if(o==0){t+=60;r=up(70,14,1,28,1);ck("117   the second late one too",KorTbt.far==3&&r[0]==3,s(r));}}
  System.out.println(bad==0?"V181 ok":"V181 "+bad+" WRONG");System.exit(bad==0?0:1);}}
