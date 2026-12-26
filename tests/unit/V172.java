package epp;
import android.content.*;
/** 1.7.2, approval 72: close turns in a row, the new turn's near picture at once (no far picture between). KorTbt alone with its own clock */
public class V172{static int bad;static long t=9000000;static Intent ask;static boolean pat;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static int icon=70,btw=0,kmh=-1,trip=-1;
 static int[] up(int i,int ty,int j,int e,int m,String road,long dt){t+=dt;KorTbt.seen(m,m+" m");KorTbt.between(btw);KorTbt.trip(trip);
  int[] r=KorTbt.turn(icon,i,ty,0,j,e,m,1,"",road,null,t);ask=null;KorTbt.send(ctx);if(ask!=null&&kmh>=0)KorTbt.car(kmh,t);return r;}
 static String q;static void note(int[] r,int ms){String p=r[0]+(r[3]>0?"b"+r[3]:"")+(KorTbt.fill>0?"("+KorTbt.fill+")":"");if(!q.endsWith(" "+p+"~")){q=q.replaceAll("~$","")+"@"+"";q+="";q=q.replaceAll("@$","");q+=" "+p+"~";}}
 static void first(){KorTbt.end(ctx);KorTbt.heading(10);t+=60000;q="";icon=70;btw=0;trip=-1;kmh=30;for(int m=300;m>=4;m-=8)up(6,1,0,0,m,"가",1000);up(6,1,0,0,4,"가",1000);}
 /** second turn: type, its icon, distance between, held s with the old 4 m at speed v, own distances after */
 static String two(int ty,int ic,int j,int ex,int b,int hold,int v,int own){first();icon=ic;btw=b;kmh=v;for(int s=0;s<hold;s++)note(up(9,ty,j,ex,4,"나",1000),s);if(own>0){kmh=30;for(int m=own;m>=own-32&&m>0;m-=8)note(up(9,ty,j,ex,m,"나",1000),0);}return q.replace("~","").trim();}
 static boolean far(String s,int f){return s.matches("(.* )?"+f+"(\\(\\d+\\))?( .*)?");}
 public static void main(String[] a){pat=true;String s;
  s=two(1,70,0,0,131,1,30,128);ck("left -> left 131 m: no far picture between",far(s,70)!=pat,s);
  s=two(2,67,0,0,66,1,30,60);ck("left -> right 66 m",far(s,67)!=pat,s);
  s=two(28,97,1,60,205,1,30,193);ck("left -> roundabout 205 m",far(s,97)!=pat,s);
  s=two(1,70,0,0,460,1,30,450);ck("next 460 m: far as before",s.startsWith("70(460)"),s);
  s=two(1,70,0,0,360,1,30,352);ck("next 360 m: far as before",s.startsWith("70(360)"),s);
  // until 1.7.4.1 "keep left (may be an underpass): far as before"; 1.7.5 (approval 89): a fork's near picture at once too
  s=two(13,71,0,0,150,1,30,142);ck("keep left 150 m (1.7.5, approval 89): no far picture between",far(s,71)!=pat,s);
  s=two(14,66,0,0,150,1,30,142);ck("keep right 150 m (1.7.5, approval 89): no far picture between",far(s,66)!=pat,s);
  s=two(13,71,0,0,460,1,30,450);ck("keep left 460 m: far as before",s.startsWith("71(460)"),s);
  s=two(12,112,0,0,75,1,30,70);ck("arrival: as before",s.startsWith("112"),s);
  s=two(1,70,0,0,131,8,30,0);System.out.println("  off the route, 30 km/h, no distance: "+s);ck("   9 comes",far(s,9),s);
  {first();icon=70;btw=131;kmh=30;int n=0;for(int i=0;i<8;i++){int[] r=up(9,1,0,0,4,"나",1000);if(r[0]!=9)n++;}ck("   seconds until 9 (4 until 1.7.9; 1.7.9.1, approval 105: 3 s more of going): "+n,n>=6&&n<=7,""+n);}
  s=two(1,70,0,0,131,60,0,128);ck("stands 60 s at a red light: "+(pat?"near":"far")+" all along, no 8/9",!far(s,9)&&!far(s,8)&&far(s,70)!=pat,s);
  // a new route while the new turn stands in: state 5 then another list
  {first();icon=70;btw=131;kmh=30;note(up(9,1,0,0,4,"나",1000),0);t+=1000;KorTbt.seen(4,"4 m");int[] r=KorTbt.turn(icon,9,1,0,0,0,4,5,"","나",null,t);note(r,0);btw=0;note(up(2,2,0,0,600,"다",1000),0);s=q;ck("reroute at that moment: 9 and then the new far picture",far(s.replace("~",""),9)&&s.trim().endsWith("70~"),s);}
  // the way to the destination uses the stretch up (13 m) before the own distance
  {first();icon=67;btw=7;kmh=14;trip=100;note(up(9,2,0,0,4,"나",100),0);trip=91;note(up(9,2,0,0,4,"나",70),0);note(up(9,2,0,0,2,"나",900),0);s=q.replace("~","");ck("7 m between, used up: no far picture",far(s,67)!=pat,s);}
  // 0 m of the old turn beside the new number
  {first();icon=70;btw=131;note(up(9,1,0,0,0,"나",1000),0);note(up(9,1,0,0,128,"나",1000),0);s=q.replace("~","");ck("old turn's 0 m beside the new turn: the distance between the turns, then its own (as 0.0.1 gives it)",s.trim().equals("13b30(131) 13b30"),s);}
  System.out.println(bad==0?"V172 ok":"V172 "+bad+" WRONG");System.exit(bad==0?0:1);}}
