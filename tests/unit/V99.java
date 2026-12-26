package epp;
import android.content.*;import java.lang.reflect.*;
/** 1.5.9.9: the car's speed with the map's answers (KorTbt.car) before the one from the phone's distances; a clock of its own */
public class V99{static int bad;static long t=9000000;static Intent ask;
 static Context ctx=new Context(){public void sendBroadcast(Intent i){if("epp.tbt.MAP".equals(i.action))ask=i;}};
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static int fi(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getInt(null);}
 static boolean fb(String n)throws Exception{Field f=KorTbt.class.getDeclaredField(n);f.setAccessible(true);return f.getBoolean(null);}
 static int[] up(int idx,int type,int rem,String road,long dt){t+=dt;KorTbt.seen(rem,rem+" m");KorTbt.between(0);KorTbt.trip(-1);int[] r=KorTbt.turn(70,idx,type,0,0,0,rem,1,"",road,null,t);ask=null;KorTbt.send(ctx);return r;}
 /** towards a right turn, one distance a second at phone km/h; the car's speed with it when car >= -1 (-2: none sent); the first distance with the near picture */
 static int run(int idx,double from,double phone,int car,int carUntil)throws Exception{double m=from;int first=-1,n=0;while(m>=20){if(car>-2&&n<carUntil)KorTbt.car(car,t+1000);int[] r=up(idx,2,(int)m,"r",1000);if(r[3]>0&&first<0)first=(int)m;m-=phone/3.6;n++;}return first;}
 public static void main(String[] a)throws Exception{
  KorTbt.end(ctx);KorTbt.heading(10);int idx=3,f;
  f=run(idx+=3,700,60,100,999);ck("the phone's distances say 60 km/h, the car 100: the car's goes first (near picture from 412 m)",fi("nearD")==KorTbt.grown(350,false,100)&&fi("nearD")==412&&fi("nearV")==100&&fb("nearCar")&&f<=412&&f>412-18,"from "+f+" m, counts from "+fi("nearD")+", speed "+fi("nearV")+" car "+fb("nearCar"));
  t+=20000;f=run(idx+=3,700,60,-2,0);ck("no speed from the car: by the phone's distances as before (370 m at 60 km/h)",Math.abs(fi("nearD")-370)<=3&&!fb("nearCar"),"from "+f+" m, counts from "+fi("nearD")+", speed "+fi("nearV")+" car "+fb("nearCar"));
  t+=20000;f=run(idx+=3,700,60,100,3);ck("the car's speed came only for the first 3 s: older than 4 s it is not used (370 m again)",Math.abs(fi("nearD")-370)<=3&&!fb("nearCar"),"from "+f+" m, counts from "+fi("nearD")+", speed "+fi("nearV")+" car "+fb("nearCar"));
  t+=20000;f=run(idx+=3,700,60,-1,999);ck("the map does not know the speed (-1): the phone's distances",Math.abs(fi("nearD")-370)<=3&&!fb("nearCar"),"counts from "+fi("nearD")+" car "+fb("nearCar"));
  t+=20000;f=run(idx+=3,700,60,300,999);ck("a speed no car has (300): not taken",Math.abs(fi("nearD")-370)<=3&&!fb("nearCar"),"counts from "+fi("nearD")+" car "+fb("nearCar"));
  t+=20000;f=run(idx+=3,700,60,200,999);ck("200 km/h from the car: counted as 140 at most",fi("nearD")==KorTbt.grown(350,false,140)&&fi("nearV")==140,"counts from "+fi("nearD")+", speed "+fi("nearV"));
  t+=20000;f=run(idx+=3,700,60,0,999);ck("the car's speed 0 (standing or slow positions): the stock's 350 m",fi("nearD")==350&&fb("nearCar"),"from "+f+" m, counts from "+fi("nearD"));
  // a jump of the phone's distance (a new route's first distance, 300 m in a second) while the car goes 50
  t+=20000;idx+=3;for(int m=900;m>=700;m-=14){KorTbt.car(50,t+1000);up(idx,2,m,"r",1000);}KorTbt.car(50,t+1000);int[] r=up(idx,2,400,"r",1000);
  ck("the phone's distance jumps from 700 to 400 m, the car goes 50: no near picture at 400 m (360 m at 50 km/h)",r[3]==0,"bar "+r[3]);
  KorTbt.car(50,t+1000);r=up(idx,2,386,"r",1000);KorTbt.car(50,t+1000);r=up(idx,2,372,"r",1000);KorTbt.car(50,t+1000);ck("... still none at 372 m",r[3]==0,"bar "+r[3]);r=up(idx,2,362,"r",1000);ck("... nor at 362 m",r[3]==0,"bar "+r[3]);
  KorTbt.car(50,t+1000);r=up(idx,2,357,"r",1000);ck("... from 357 m",r[3]>0&&fi("nearD")==360,"bar "+r[3]+" counts from "+fi("nearD"));
  // a motorway exit above 1 km: the phone's distances in steps of 100 m, one step every 4.5 s (80 km/h); the map answers "exit right" from 1200 m
  for(int car=0;car<2;car++){t+=20000;idx+=3;int first=-1;String seq="";
   for(int m=1500;m>=800;m-=100){for(int k=0;k<4;k++){t+=1125;KorTbt.seen(m,(m/100)/10.0+" km");KorTbt.between(0);KorTbt.trip(-1);int[] q=KorTbt.turn(66,idx,14,0,0,0,m,1,"","북가온IC",null,t);ask=null;KorTbt.send(ctx);
     if(ask!=null&&m<=1200){int id=ask.getIntExtra("id",0);KorTbt.answer(id,17,0,6,t);if(car==1)KorTbt.car(80,t);}
     if(q[3]>0&&first<0){first=m;seq=" counts from "+fi("nearD")+", speed "+fi("nearV")+(fb("nearCar")?" car":"");}}}
   if(car==1)ck("motorway exit, the car's speed 80: the near picture from the 1.1 km reading (1126 m)",first==1100&&fi("nearD")==1126,"first at "+first+" m,"+seq);
   else System.out.println("  note  the same without the car's speed (as 1.5.9.8): first at "+first+" m,"+seq);}
  KorTbt.end(ctx);
  System.out.println(bad==0?"V99 ok":"V99 PROBLEMS "+bad);System.exit(bad==0?0:1);}}
