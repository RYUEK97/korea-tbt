package epp;
import android.content.*;import java.util.*;
/** Korea TBT 0.1.0, approval 181: in the update that brings an enlarged picture up the road's name goes out alone, also when the lanes' words had
 *  gone out just before it (KorLanes.say comes first, the picture is decided in KorTbt.junction). A clock of its own, no map. */
public class V010{static int bad;static long t=9000000;static final String ROAD="가길";
 static Context ctx=new Context(){public void sendBroadcast(Intent i){}};static List<String> pics=new ArrayList<>();
 static com.hkmc.cluster.NavigationCluster cl=new com.hkmc.cluster.NavigationCluster(){public void updateCluDataNew_14(int a,int b,int c,int d,int e){pics.add(a+" "+b);}};
 static void ck(String what,Object got,Object want){boolean ok=String.valueOf(got).equals(String.valueOf(want));if(!ok)bad++;System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]"+(ok?"":" not ["+want+"]"));}
 /** as the glue does: the name, the turn, the picture, the name again when there is another. What stands in the name field at the end, and what went out before it */
 static String up(int idx,int type,int rem,int set){t+=1000;String s=KorLanes.say(ROAD,t),first=s;KorTbt.seen(rem,rem+" m");KorTbt.between(0);KorTbt.trip(-1);KorTbt.turn(67,idx,type,0,0,0,rem,1,"",ROAD,null,t);KorTbt.send(ctx);
  KorTbt.junction(cl,true,set);if(KorTbt.name!=null)s=KorTbt.name;return s+(first.equals(s)?"":" after "+first);}
 static void lanes(int set,boolean leaves){KorLanes.begin();KorLanes.one(0,new int[]{0},null);KorLanes.one(leaves?0:2,new int[]{0},leaves?null:new int[]{0});KorLanes.one(2,new int[]{45},new int[]{45});KorLanes.end(set);}
 public static void main(String[] a)throws Exception{KorTbt.end(ctx);KorTbt.heading(10);KorLanes.wordsOn=true;
  // a right exit: first lanes that give no picture (one goes on and is to be taken too), as words in turn with the name; then those that do
  lanes(5,false);lanes(6,true);String s="",last="";int n=0;
  up(3,23,2000,5);for(int m=500;m>400;m-=10){last=up(3,23,m,5);s+=last+",";if(last.contains("차로"))n++;}
  ck("before: the lanes' words in turn with the name",n>0,true);ck("   no picture yet",pics,"[]");
  int m=400;while(!last.contains("차로")&&m>300)last=up(3,23,m-=5,5);while(last.contains("차로")&&m>250)last=up(3,23,m-=5,5);
  // four updates with the name, then the words: change the lanes in the very update the words go out in
  for(int i=0;i<3;i++)last=up(3,23,m-=5,5);ck("the name stands",last,ROAD);
  last=up(3,23,m-=5,6);ck("the picture comes up",pics,"[10193 10194]");ck("   the words had gone out, the name after them",last,ROAD+" after 오른쪽 방향 2,3차로");
  s="";for(int i=0;i<9;i++)s+=up(3,23,m-=5,6)+",";ck("while it is up: the name",s.replace(ROAD+",",""),"");ck("   the same picture",pics,"[10193 10194]");
  s="";for(int i=0;i<12;i++)s+=up(3,23,m-=5,5)+",";ck("the picture gone: the words again",pics.size()==2&&s.contains("오른쪽 방향 2,3차로"),true);
  ck("without words nothing is sent twice",KorLanes.alone()==null||!KorLanes.sent().contains("차로"),true);
  System.out.println(bad==0?"V010 ok":"V010 PROBLEMS "+bad);System.exit(bad==0?0:1);}}
