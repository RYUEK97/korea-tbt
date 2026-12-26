package epp;
import android.content.*;import java.lang.reflect.*;import java.util.*;
/** 1.7.1.1, KorTbt alone with a clock of its own: approval 63 (a plain turn's way onto a motorway, approval 42, asked from 5000 m when the
 *  turn after it is a motorway's; until 1.7.1 3000 m). */
public class V1711{static int bad;static long t=9000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static void sb(Class<?> c,String n,boolean v)throws Exception{Field f=c.getDeclaredField(n);f.setAccessible(true);f.setBoolean(null,v);}
 static int icon=71,btw=0;static String desc="";
 static int[] up(int idx,int type,int rem,String road,long dt){t+=dt;KorTbt.seen(rem,rem+" m");KorTbt.between(btw);KorTbt.trip(-1);int[] r=KorTbt.turn(icon,idx,type,0,0,0,rem,1,desc,road,null,t);ask=null;KorTbt.send(ctx);return r;}
 static int id(){return ask==null?0:ask.getIntExtra("id",0);}
 static int x(String k){return ask==null?-99:ask.getIntExtra(k,-99);}
 /** the HUD list's next turn; its far picture as the list shows it */
 static int list(int nIcon,int nType,int nDist,String nRoad){KorTbt.none();return KorTbt.ahead(1,nIcon,nType,0,0,0,nDist,nDist+"m",nRoad);}
 /** a right turn (idx) from 300 m to 20 m, the next turn keep left 500 m on, answered ahead once (46 to the left: far 91) or each time */
 static int[] before(int idx,boolean each,long dt){int nid=0,last=0,old=0,row=0;boolean all=true;icon=70;
  for(double m=300;m>=20;m-=8.3){up(idx,2,last=(int)m,"q",dt);row=list(71,13,500,"나래교");if(nid!=0&&row!=91)all=false;
   if(id()!=0){old=id();KorTbt.road(id(),5,0,5,0,t);int n=ask.getIntExtra("nid",0);if(n!=0&&(nid==0||each)){nid=n;KorTbt.next(n,46,36,0,5,0,t);}}}
  return new int[]{nid,last,old,all?1:0};}
 public static void main(String[] a)throws Exception{
  KorTbt.end(ctx);KorTbt.heading(10);int idx=11;
  System.out.println("-- 63: a right turn, the next turn a motorway fork (52): asked from 5000 m (1.7.1: 3000 m)");
  int[][] cases={{4900,52,1},{4500,52,1},{3500,52,1},{5100,52,0},{4500,2,0}};
  for(int[] c:cases){t+=20000;KorTbt.end(ctx);idx+=3;icon=70;String road=c[1]==52?"가나고속도로":"가길";
   up(idx,2,c[0]+10,"라길",1000);list(70,c[1],800,road);up(idx,2,c[0],"라길",1000);int id0=id(),lim=x("limit");
   ck("right turn at "+c[0]+" m, the next "+(c[1]==52?"a motorway fork":"a plain right turn")+": "+(c[2]==1?"asked, limit 5000":"not asked"),
      c[2]==1?id0!=0&&lim==5000:id0==0,"id "+(id0!=0)+" limit "+lim);}
  KorTbt.end(ctx);
  System.out.println(bad==0?"V1711 ok":"V1711 WRONG "+bad);System.exit(bad==0?0:1);}}
