package epp;
import android.content.*;import java.util.*;
/** 1.0.0: approval 271 (a CarPlay turn without a kind but with an angle), 272 (the phone guides, sends nothing and stops) */
public class V271{static int bad;static long t=9000000;static Intent ask;
 static void ck(String what,Object got,Object want){boolean ok=String.valueOf(got).equals(String.valueOf(want));System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+(ok?"":"], not ["+want)+"]");if(!ok)bad++;}
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static com.hkmc.cluster.NavigationCluster cl=new com.hkmc.cluster.NavigationCluster();
 /** one approach, icon as e/u.aheadIcon gives it for this kind (it asks KorTbt.kind first): pictures, far picture, the question to the map */
 static String drive(int type,int exit,String road,int icon)throws Exception{KorTbt.end(ctx);t+=600000;StringBuilder s=new StringBuilder();
  for(int m=900;m>=10;m-=30){t+=1000;ask=null;KorTbt.seen(m,m+" m");KorTbt.between(0);KorTbt.trip(-1);int[] r=KorTbt.turn(icon,3,type,0,0,exit,m,1,"",road,null,t);KorTbt.send(ctx);KorTbt.junction(cl,false,0);
   s.append(Arrays.toString(r)).append(KorTbt.far).append(ask==null?"":" "+ask.getIntExtra("type",-1)+"/"+ask.getIntExtra("exit",-999)).append('|');}
  KorTbt.none();s.append(KorTbt.ahead(1,icon,type,0,0,exit,300,"",road));return s.toString();}
 static String log(Runnable r)throws Exception{java.io.PrintStream o=System.out;java.io.ByteArrayOutputStream w=new java.io.ByteArrayOutputStream();System.setOut(new java.io.PrintStream(w,true,"UTF-8"));boolean l=T.log;T.log=true;r.run();T.log=l;System.setOut(o);return w.toString("UTF-8").replace("\n"," ").trim();}
 public static void main(String[] a)throws Exception{KorTbt.places=Boolean.TRUE;
  System.out.println("-- 271: the kind that an angle stands for");
  StringBuilder k=new StringBuilder();for(int e:new int[]{0,1,-22,22,-23,23,-90,120,-156,156,-157,157,180,-180,181,-270})k.append(e+":"+KorTbt.kind(0,0,e)+" ");
  ck("at a plain junction",k.toString().trim(),"0:0 1:0 -22:0 22:0 -23:1 23:2 -90:1 120:2 -156:1 156:2 -157:4 157:4 180:4 -180:4 181:0 -270:0");
  ck("a roundabout and another kind stay",KorTbt.kind(0,1,-120)+" "+KorTbt.kind(3,0,-120)+" "+KorTbt.kind(12,0,90)+" "+KorTbt.kind(2,0,-90),"0 3 12 2");
  for(int[] x:new int[][]{{-120,1,69},{-90,1,70},{-45,1,71},{-23,1,71},{45,2,66},{90,2,67},{150,2,68},{-170,4,72},{180,4,72}}){
   String g=drive(0,x[0],"가길",x[2]),w=drive(x[1],x[0],"가길",x[2]);ck("0 and "+x[0]+" is "+x[1]+" and "+x[0]+", all the way in",g.equals(w)&&g.matches("(?s).*\\[(13|31), .*"),true);if(!g.equals(w))System.out.println(g+"\n"+w);}
  String s0=drive(0,0,"가길",65);ck("no angle: no near picture, as it was",s0.matches("(?s).*\\[13, .*"),false);
  ck("22 degrees: as it was",drive(0,22,"가길",65).matches("(?s).*\\[13, .*"),false);
  ck("words of a toll gate: its picture stays",drive(0,-60,"가나톨게이트",71).contains("[178, "),true);
  System.out.println("-- 272: the phone says that it guides (asks), sends nothing, stops");
  ck("56 s: said once",log(()->{KorTbt.guiding(false,0);KorTbt.asks(1000);KorTbt.guiding(false,57000);KorTbt.guiding(false,58000);}),"EPP-TBT guidance 0 EPP-TBT no guidance came");
  ck("asked again meanwhile: from the first",log(()->{KorTbt.asks(100000);KorTbt.asks(109000);KorTbt.guiding(false,111000);}),"EPP-TBT no guidance came");
  ck("9 s: not",log(()->{KorTbt.asks(200000);KorTbt.guiding(false,209000);}),"");
  ck("the guidance came: its own end alone, also when the phone stops after it",log(()->{KorTbt.asks(300000);KorTbt.guiding(true,304000);KorTbt.guiding(false,400000);KorTbt.guiding(false,400200);}),"EPP-TBT guidance 1 EPP-TBT guidance 0");
  ck("asked again while it guides: as before",log(()->{KorTbt.guiding(true,500000);KorTbt.asks(501000);KorTbt.guiding(false,600000);KorTbt.guiding(false,600300);}),"EPP-TBT guidance 1 EPP-TBT guidance 0");
  ck("the link goes: not",log(()->{KorTbt.asks();KorTbt.gone();KorTbt.guiding(false);}),"");
  System.out.println(bad==0?"V271 ok":"V271 PROBLEMS "+bad);System.exit(bad==0?0:1);}}
