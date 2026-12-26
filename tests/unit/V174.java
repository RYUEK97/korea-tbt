package epp;
/** 1.7.4, approval 85: the phone gives a movement in place of a road and it is the word before the lanes: "좌회전 1차로" alone, not in turn
 *  with "좌회전" (K7). A road's name, another word and the junction ahead (81) stay in turn with it. KorLanes alone, own clock. */
public class V174{static int bad;
 static void ck(String what,String want,String got){boolean ok=want.equals(got);System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]"+(ok?"":" want ["+want+"]"));if(!ok)bad++;}
 /** two lanes, the first one to take, leading by angle a: set i */
 static void set(int i,int a){KorLanes.begin();KorLanes.one(2,new int[]{a},null);KorLanes.one(0,new int[]{a},null);KorLanes.end(i);}
 /** what the name field says over 15 s, a change at a time: "0 x|4 y|..."; the lanes go at s "off" (-1: they stay) */
 static String run(String name,int type,int set,int off){KorTbt.blank=false;KorTbt.away=false;KorTbt.on=true;KorLanes.now(false,-1);KorLanes.say("앞길",1000);KorLanes.now(true,set,type);
  StringBuilder b=new StringBuilder();String p=null;for(int s=0;s<15;s++){if(s==off)KorLanes.now(false,-1,type);String o=KorLanes.say(name,100000+s*1000);if(!o.equals(p))b.append(b.length()>0?"|":"").append(s+" "+o);p=o;}return b.toString();}
 public static void main(String[] x){set(1,-90);set(2,90);set(3,0);set(4,180);
  ck("85 left turn, the name says left turn: the lanes alone","0 좌회전 1차로",run("좌회전",1,1,-1));
  ck("85 right turn; the lanes go at 10 s: the name again","0 우회전 1차로|10 우회전",run("우회전",2,2,10));
  ck("85 U-turn, the phone writes U턴","0 유턴 1차로",run("U턴",4,4,-1));
  ck("85 keep left / exit left","0 왼쪽 방향 1차로",run("왼쪽 방향",13,3,-1));
  ck("85 keep right","0 오른쪽 방향 1차로",run("오른쪽 방향",14,3,-1));
  ck("a road's name: in turn, 4 s and 3 s, as before","0 나래대학교|4 좌회전 1차로|7 나래대학교|11 좌회전 1차로|14 나래대학교",run("나래대학교",1,1,-1));
  ck("a name that begins with the word is a name","0 좌회전길|4 좌회전 1차로|7 좌회전길|11 좌회전 1차로|14 좌회전길",run("좌회전길",1,1,-1));
  ck("the junction ahead (81) before a left turn: in turn, as before","0 좌회전|4 전방교차로 1차로|7 좌회전|11 전방교차로 1차로|14 좌회전",run("좌회전",KorLanes.THROUGH,3,-1));
  ck("another movement than the lanes' word: in turn","0 좌회전|4 우회전 1차로|7 좌회전|11 우회전 1차로|14 좌회전",run("좌회전",2,2,-1));
  ck("a roundabout (no word of its own): in turn","0 좌회전|4 진행차로 1차로|7 좌회전|11 진행차로 1차로|14 좌회전",run("좌회전",28,1,-1));
  // the junction ahead first, then the turn's own lanes on the same turn
  KorTbt.on=true;KorLanes.now(false,-1);KorLanes.say("앞길",1000);KorLanes.now(true,3,KorLanes.THROUGH);String a=KorLanes.say("좌회전",200000),b=KorLanes.say("좌회전",205000);KorLanes.now(true,1,1);String c=KorLanes.say("좌회전",206000),d=KorLanes.say("좌회전",214000);
  ck("85 the junction ahead, then the turn's own lanes","좌회전/전방교차로 1차로/좌회전 1차로/좌회전 1차로",a+"/"+b+"/"+c+"/"+d);
  KorTbt.on=false;ck("the far picture: the name alone, as before","좌회전",KorLanes.say("좌회전",215000));
  System.out.println(bad==0?"V174 ok":"V174 "+bad+" WRONG");System.exit(bad==0?0:1);}}
