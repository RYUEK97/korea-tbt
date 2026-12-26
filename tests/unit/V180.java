package epp;
import android.content.*;import java.util.*;
/** 1.8.0, KorTbt and KorLanes alone with a clock of their own. Approval 106: an empty name with every far picture, the road's name with the near one from its
 *  first frame. Approvals 110 and 113: the quick near picture's bar counts from one distance, by the road. */
public class V180{static int bad,btw=0;static long t=9000000;static Intent ask;static String road="길";
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok    ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static List<String> sent=new ArrayList<String>();
 /** as the glue does it: the road's name through say() when there is one, turn(), then KorTbt.name when there is one */
 static int[] up(int icon,int idx,int type,int exit,int rem,int state,long dt){t+=dt;sent.clear();if(road.length()>0)sent.add(KorLanes.say(road,t));
  KorTbt.seen(rem,rem+" m");KorTbt.between(btw);KorTbt.trip(-1);int[] r=KorTbt.turn(icon,idx,type,0,0,exit,rem,state,road.length()>0?"":"우회전",road,null,t);ask=null;KorTbt.send(ctx);if(KorTbt.name!=null)sent.add(KorTbt.name);return r;}
 static int[] up(int icon,int idx,int type,int rem,long dt){return up(icon,idx,type,0,rem,1,dt);}
 static String nm(){return sent.toString();}
 static int id(){return ask==null?0:ask.getIntExtra("id",0);}
 static String s(int[] r){return r[3]>0?"near "+r[0]+"/"+r[1]+"/"+r[2]:"FAR "+KorTbt.far;}
 static void fresh(){KorTbt.end(ctx);KorTbt.arrived(ctx,null,t);t+=60000;btw=0;KorTbt.heading(75);road="길";}
 public static void main(String[] a)throws Exception{int[] r;String w="";
  // ---- 106
  fresh();up(67,6,2,900,1000);w=nm();up(67,6,2,800,1000);w+=nm();up(67,6,2,700,1000);w+=nm();ck("106 far: an empty name each time, once an update",w.equals("[길, ][][]")||w.equals("[, ][][]"),w);
  r=up(67,6,2,340,1000);ck("106 the first near picture brings the road's name with it",r[3]>0&&sent.get(sent.size()-1).equals("길"),nm());
  up(67,6,2,320,1000);ck("106 then as before, once",nm().equals("[길]"),nm());
  road="새길";btw=900;r=up(67,7,2,880,3000);ck("106 the next turn far: the name that went out before it is taken back",r[3]==0&&sent.get(sent.size()-1).isEmpty(),nm());
  road="";up(67,7,2,800,1000);w=nm();r=up(67,7,2,330,9000);ck("106 no road, the phone's words: empty far, the words near",w.equals("[]".replace("]","]"))||w.equals("[]"),w+nm());
  ck("106 the words with the near picture",r[3]>0&&nm().equals("[우회전]"),nm());
  fresh();up(67,6,2,900,1000);up(67,6,2,800,1000);r=up(67,6,2,0,800,3,1000);ck("106 the phone looks for a route: the name as before",r[0]==9&&nm().equals("[, 길]"),r[0]+nm());
  fresh();KorLanes.begin();KorLanes.one(1,null,null);KorLanes.one(0,null,null);KorLanes.end(6);up(67,6,2,900,1000);KorLanes.now(true,6,2);up(67,6,2,340,9000);w=nm();for(int i=0;i<8;i++){KorLanes.now(true,6,2);up(67,6,2,330-i*10,1000);w+=nm();}
  ck("106 near: the name first, then in turn with the lanes as before",w.startsWith("[, 길][길][길]")&&w.contains("1차로"),w);
  KorLanes.clear();
  // ---- 110, 113: the quick near picture (30 m left to turn 6, turn 7 230 m after it), the car on an urban expressway (type 1 link 0) or not
  for(int k=0;k<2;k++){fresh();up(67,6,2,300,1000);up(67,6,2,150,8000);if(k==1)KorTbt.road(0,1,0,-1,-1,t);KorTbt.car(80,t);up(67,6,2,20,8000);if(k==1)KorTbt.road(0,1,0,-1,-1,t);KorTbt.car(80,t);btw=230;StringBuilder b=new StringBuilder();
   for(int v=80;v>=20;v-=20){KorTbt.car(v,t);r=up(67,7,2,20,400);b.append(r[3]).append(' ');}
   KorTbt.car(20,t);if(k==1)KorTbt.road(id(),1,0,-1,-1,t);r=up(67,7,2,225,400);b.append("own ").append(r[3]);
   ck(k==0?"110 the car slows down: the bar stays, then the turn's own":"113 on an urban expressway: by 550 m from the start (own: 225 m of 550, not of 350)",b.toString().equals(k==0?"50 50 50 50 own 60":"30 30 30 30 own 40"),b.toString());}
  System.out.println(bad==0?"V180 ok":"V180 "+bad+" WRONG");System.exit(bad==0?0:1);}}
