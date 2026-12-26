package epp;
import android.content.*;
/** 1.7.1 (approval 59; from a test version, VR3): KorTbt alone with its own clock. K7 (가온체육관): the phone went on to the next turn
 *  (a roundabout U-turn 460 m on) but sent the old turn's 2 m for 65 s; 1.7.0 showed the compass 8 (nothing on the HUD) for 61 s.
 *  Asked: the car stands -> the new turn's picture stays; the car goes on and no distance comes -> the search picture 9. */
public class V171S{static int bad;static long t=9000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int icon=67,btw=0;
 static int kmh=-1; // the car's speed the map's answers bring; -1: no answer comes
 static int asks;
 static int[] up(int idx,int type,int junction,int exit,int rem,String road,long dt){t+=dt;KorTbt.seen(rem,rem+" m");KorTbt.between(btw);KorTbt.trip(-1);
  int[] r=KorTbt.turn(icon,idx,type,0,junction,exit,rem,1,"",road,null,t);ask=null;KorTbt.send(ctx);
  if(ask!=null){asks++;if(kmh>=0)KorTbt.car(kmh,t);}return r;}
 static String seq;static void note(int[] r,int s){String p=r[0]+(r[3]>0?"b":"")+(KorTbt.fill>0?"("+KorTbt.fill+")":"");String last=seq.isEmpty()?"":seq.substring(seq.lastIndexOf(' ')+1);
  if(!last.startsWith(p+"@"))seq+=" "+p+"@"+s+"s";}
 /** the right turn (idx 6) from 300 m to 2 m, then the roundabout U-turn (idx 9, junction 1, exit 180) with the old 2 m for hold s, then
  *  its own 442 m. Speed while the old 2 m stand: wait (-1 none); before: 30 km/h */
 static String scene(int hold,int wait,int ownAfter){KorTbt.end(ctx);KorTbt.heading(10);seq="";asks=0;t+=60000;
  icon=67;btw=0;kmh=30;for(int m=300;m>=2;m-=9)up(6,2,0,0,m,"가온체육관",1000);up(6,2,0,0,2,"가온체육관",1000);
  icon=102;btw=460;kmh=wait;int[] r=null;int s=0;
  for(s=0;s<hold;s++){r=up(9,19,1,180,2,"회전교차로에서 U턴",1000);note(r,s);}
  kmh=30;for(int m=442;m>=400;m-=8){r=up(9,19,1,180,m,"회전교차로에서 U턴",1000);note(r,s++);}
  return seq.trim();}
 public static void main(String[] a)throws Exception{
  String v=a.length>0?a[0]:"pat";
  System.out.println("-- "+v+" the scene of 59: the old 2 m stand 65 s after the phone went on to the roundabout U-turn (460 m)");
  String s1=scene(65,0,0);System.out.println("  car stands (0 km/h):        "+s1);
  String s2=scene(65,30,0);System.out.println("  car goes on (30 km/h):       "+s2);
  String s3=scene(65,-1,0);System.out.println("  no speed comes:              "+s3);
  String s5=scene(30,0,0);
  // stands 20 s then goes on at 20 km/h with no distance for 20 s
  KorTbt.end(ctx);KorTbt.heading(10);seq="";t+=60000;icon=67;btw=0;kmh=30;for(int m=300;m>=2;m-=9)up(6,2,0,0,m,"가온체육관",1000);up(6,2,0,0,2,"가온체육관",1000);
  icon=102;btw=460;int s=0;int[] r;kmh=0;for(;s<20;s++){r=up(9,19,1,180,2,"U턴",1000);note(r,s);}kmh=20;for(;s<40;s++){r=up(9,19,1,180,2,"U턴",1000);note(r,s);}
  kmh=30;for(int m=420;m>=400;m-=8){r=up(9,19,1,180,m,"U턴",1000);note(r,s++);}
  String s4=seq.trim();System.out.println("  stands 20 s, then 20 km/h:   "+s4);
  // an ordinary next turn: its own distance 1 s after
  KorTbt.end(ctx);KorTbt.heading(10);seq="";t+=60000;icon=67;btw=0;kmh=30;for(int m=300;m>=2;m-=9)up(6,2,0,0,m,"가",1000);up(6,2,0,0,2,"가",1000);
  icon=70;btw=300;kmh=30;r=up(9,1,0,0,2,"나",1000);note(r,0);for(int m=298,i=1;m>=250;m-=8,i++){r=up(9,1,0,0,m,"나",1000);note(r,i);}
  String s6=seq.trim();System.out.println("  ordinary next turn:          "+s6);
  // the speed-only answer with a picture in it does not change this turn's picture
  KorTbt.end(ctx);KorTbt.heading(10);seq="";t+=60000;icon=67;btw=0;kmh=30;for(int m=300;m>=2;m-=9)up(6,2,0,0,m,"가온체육관",1000);up(6,2,0,0,2,"가온체육관",1000);
  icon=102;btw=460;kmh=0;int askedId=0;int far0=0;for(s=0;s<10;s++){r=up(9,19,1,180,2,"U턴",1000);if(ask!=null)askedId=ask.getIntExtra("id",0);}
  far0=KorTbt.far;if(askedId!=0)KorTbt.answer(askedId,13,2065,12,t);r=up(9,19,1,180,2,"U턴",1000);
  String s7="asked "+(askedId!=0)+" far "+far0+" -> "+KorTbt.far+" near "+r[0]+" bar "+r[3];System.out.println("  speed-only answer (13):      "+s7);
  if(v.equals("pat")){
   ck("stands: 102 with its distance all the 65 s, no 8 or 9",s1.startsWith("102")&&!s1.contains(" 8@")&&!s1.contains(" 9@"),s1);
   ck("goes on without a distance: 9 after 3 s and 3 s more of going (105, 1.7.9.1), 102 again with its own distance",s2.matches("102\\(460\\)@0s 9@[67]s 102@65s.*"),s2);
   ck("no speed (): 102 kept as standing, no 8 or 9",s3.startsWith("102")&&!s3.contains(" 8@")&&!s3.contains(" 9@"),s3);
   ck("stands then goes on: 102 while standing, 9 within 4 s of going",s4.matches("102\\(460\\)@0s 9@2[0-4]s 102@40s.*"),s4);
   ck("ordinary next turn: as before (no 8, no 9)",!s6.contains(" 8@")&&!s6.contains(" 9@"),s6);
   ck("the speed-only answer leaves the picture as it was",s7.contains("asked true")&&s7.contains("far 102 -> 102"),s7);
  }else{
   ck("1.7.0: the compass after 3 s in all three",s1.contains(" 8@")&&s2.contains(" 8@")&&s3.contains(" 8@"),s1+" | "+s2+" | "+s3);
  }
  System.out.println(bad==0?"V171S ok":"V171S WRONG "+bad);System.exit(bad==0?0:1);}}
