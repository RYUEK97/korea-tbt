package epp;import android.content.*;
/** 1.7.8, KorTbt alone with its own clock. Approval 102: a plain junction's shape from the map stands until its next answer or the turn's end
 *  (K7: 225 degrees was the phone's plain 270 for 5 and 11 s at a red light). Approval 103: the next turn's near
 *  picture at once with up to 60 m left to the turn before (K7: the far one for 0.7 and 0.9 s with 44 and 49 m). */
public class V178{static int bad,btw=0;static long t=9000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok    ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static int[] up(int icon,int idx,int type,int rem,long dt){t+=dt;KorTbt.seen(rem,rem+" m");KorTbt.between(btw);KorTbt.trip(-1);int[] r=KorTbt.turn(icon,idx,type,0,0,0,rem,1,"","길",null,t);ask=null;KorTbt.send(ctx);return r;}
 static int id(){return ask==null?0:ask.getIntExtra("id",0);}
 static String s(int[] r){return r[3]>0?"near "+r[0]+"/"+r[1]+"/"+r[2]:"FAR "+KorTbt.far;}
 static void fresh(){KorTbt.end(ctx);KorTbt.arrived(ctx,null,t);t+=60000;btw=0;KorTbt.heading(75);}
 /** left turn 3 from 320 m to 195 m, the map answering this */
 static int[] left(int near,int roads,int dir){for(int m=320;m>=200;m-=20){up(70,3,1,m,1000);if(id()!=0)KorTbt.answer(id(),near,roads,dir,t+200);}return up(70,3,1,195,300);}
 static final String MAP="near 13/513/30",PLAIN="near 13/2048/36";
 /** turn 3 left with l m to go, then turn 6 (right) comes up n m after it with the old l m */
 static String on(int l,int n){fresh();left(13,513,30);up(70,3,1,l,8000);btw=n;return s(up(67,6,2,l,500));}
 public static void main(String[] a){int[] r;String w="";
  fresh();r=left(13,513,30);for(long g:new long[]{4000,4000,4000,30000,120000})w+=s(up(70,3,1,190,g))+" ";
  ck("102 no answer for 162 s: the map's shape all along",w.equals((MAP+" "+MAP+" "+MAP+" "+MAP+" "+MAP+" ")),s(r)+" then "+w);
  fresh();left(13,8,12);up(70,3,1,180,1000);KorTbt.answer(id(),13,513,30,t+100);r=up(70,3,1,175,900);ck("102 another answer takes its place at the next update",s(r).equals(MAP),s(r));
  fresh();left(13,8,12);for(int m=190;m>=10;m-=10)r=up(70,3,1,m,1000);btw=600;w=s(up(67,6,2,10,1000));up(67,6,2,590,1000);r=up(67,6,2,200,30000);
  ck("102 nothing of it on the turn after",w.equals("FAR 67")&&s(r).equals("near 13/16/12"),w+" | "+s(r));
  fresh();left(13,513,30);KorTbt.end(ctx);t+=3000;up(70,3,1,150,1000);r=up(70,3,1,140,1000);ck("102 a new route, the same number and kind: the old shape is gone",s(r).equals(PLAIN),s(r));
  fresh();left(17,0,12);r=up(70,3,1,180,8000);ck("102 a motorway exit's answer runs out after 5 s as before",s(r).equals(PLAIN),s(r));
  w="";for(int l:new int[]{10,30,31,44,49,60})w+=on(l,100)+" ";ck("103 10 to 60 m left, the next turn 100 m on: near at once",w.replace("near 13/16/12 ","").isEmpty(),w);
  w=on(61,100)+" "+on(80,100);ck("103 61 and 80 m left: far as before",w.equals("FAR 67 FAR 67"),w);
  w=on(49,500);ck("103 the next turn 500 m on: far as before",w.equals("FAR 67"),w);
  fresh();left(13,513,30);up(70,3,1,49,8000);btw=60;r=up(112,6,12,49,500);ck("103 the destination is not one of them",r[3]==0,s(r));
  System.out.println(bad==0?"V178 ok":"V178 "+bad+" WRONG");System.exit(bad==0?0:1);}}
