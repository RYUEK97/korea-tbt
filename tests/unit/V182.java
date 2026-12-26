package epp;
import android.content.*;
/** 1.8.2, KorTbt alone with a clock of its own. Approval 121: the road into the turn just passed, told while its last metres stand in, is not the next
 *  turn's (its bar counted from 550 or 1050 m). Approval 122: a junction's shape older than 5 s goes on over a new number of the phone's. */
public class V182{static int bad,btw=0;static long t=9000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok    ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static int[] up(int idx,int type,int rem,String road,long dt){t+=dt;KorTbt.seen(rem,rem+" m");KorTbt.between(btw);KorTbt.trip(-1);int[] r=KorTbt.turn(type==1?70:67,idx,type,0,0,0,rem,1,"",road,null,t);ask=null;KorTbt.send(ctx);return r;}
 static int id(){return ask==null?0:ask.getIntExtra("id",0);}static boolean wait_(){return ask!=null&&ask.getBooleanExtra("wait",false);}
 static String s(int[] r){return r[3]>0?r[0]+"/"+r[1]+"/"+r[2]+" bar "+r[3]:"FAR "+KorTbt.far;}
 static void fresh(){KorTbt.end(ctx);KorTbt.arrived(ctx,null,t);t+=60000;btw=0;KorTbt.heading(75);}
 /** turn 6 passed, its last 20 m stand beside turn 7 (between: metres between them), the map tells road/link as the road into it then; turn 7's own 280 m */
 static String next(int road,int link,boolean late){fresh();up(6,2,300,"가길",1000);up(6,2,150,"가길",8000);up(6,2,20,"가길",8000);btw=600;up(7,2,20,"나길",500);
  String q=(ask==null?"-":ask.getIntExtra("type",0)+(wait_()?" wait":""));int i=id();if(!late)KorTbt.road(i,5,0,road,link,t+50);
  int[] r=up(7,2,280,"나길",1000);boolean w=wait_();return q+" "+(id()==i)+(w?" wait":"")+" "+s(r).replaceAll(".*bar","bar");}
 public static void main(String[] a)throws Exception{String w;int[] r;
  // ---- 121
  String plain=next(-1,-1,false);ck("121 nothing told: 280 m on a plain road",plain.equals("63 wait true bar 70"),plain);
  w=next(1,0,false);ck("121 the turn before lay on an urban expressway: the same bar (1.8.1: 40)",w.equals(plain),w);
  w=next(0,0,false);ck("121 ... on a motorway: the same bar (1.8.1: 20)",w.equals(plain),w);
  KorTbt.road(id(),5,0,1,0,t+10);r=up(7,2,270,"나길",900);ck("121 the road into this turn, asked with its own distance, counts",r[3]==40||r[3]==50,s(r));
  // ---- 122
  for(int k=0;k<3;k++){fresh();up(6,1,400,"다길",1000);up(6,1,200,"다길",9000);KorTbt.answer(id(),k==2?17:13,k==2?0:2065,30,t+10);r=up(6,1,190,"다길",500);String had=s(r);
   if(k==1)up(6,1,185,"다길",7000);else up(6,1,185,"다길",500);t+=k==1?0:7000;btw=180;r=up(8,1,180,"다길",k==1?500:100);w=s(r);
   if(k<2)ck(k==0?"122 a shape 7 s old, then a new number: it stays":"122 the same after a silent stretch",had.startsWith("13/2065/30")&&w.startsWith("13/2065/30"),had+" | "+w);
   else ck("122 a motorway exit's picture as before: gone after 5 s",had.startsWith("17/")&&!w.startsWith("17/"),had+" | "+w);
   if(k==0){KorTbt.answer(id(),13,521,15,t+10);w=s(up(8,1,170,"다길",500));ck("122   until the map's own answer",w.startsWith("13/521/15"),w);
    KorTbt.answer(id(),13,2065,30,t+10);up(8,1,20,"다길",9000);btw=500;w=s(up(9,1,480,"라길",3000));ck("122   and not beyond the turn",!w.startsWith("13/2065"),w);}}
  System.out.println(bad==0?"V182 ok":"V182 "+bad+" WRONG");System.exit(bad==0?0:1);}}
