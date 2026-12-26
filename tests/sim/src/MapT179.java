package epp;
/** 1.7.9, approval 104, the map's side and the CarPlay side together (real time): K7 (동가온역), a slight left (49) 270 m ahead, the
 *  phone without a word of an overpass, the car's map with three ways: -9 degrees (no code), +1 (onto the overpass, left), +11 (beside it, right). */
public class MapT179{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 /** three ways at north 0: the left one at a degrees; coded: as the car's map gave them, else no codes at all */
 static void shape(int a,boolean coded)throws Exception{MapT168.clear();MapLib.node("mA",0,0);MapLib.L in=MapLib.road("m0","mA");int[] w={a,1,11};MapLib.L[] r=new MapLib.L[3];
  for(int i=0;i<3;i++){double t=Math.toRadians(w[i]);MapLib.node("A"+i,300*Math.sin(t),300*Math.cos(t));r[i]=i==1&&coded?MapLib.road("mA","A1",1,0,0,0):MapLib.road("mA","A"+i);}
  if(coded){MapLib.code(in,r[1],2,1);MapLib.code(in,r[2],4,3);}}
 /** the car from 400 to 10 m before the fork: every change of what is shown, and at how many metres */
 static String run(int k,int type,int icon)throws Exception{StringBuilder q=new StringBuilder();String p="";
  for(int m=400;m>=10;m-=15){MapT168.at(-m);MapT168.ask=null;KorTbt.seen(m,m+" m");KorTbt.between(0);KorTbt.trip(-1);int[] r=KorTbt.turn(icon,k,type,0,0,0,m,1,"","동가온역",null);
   KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);String x=r[3]>0?"near "+r[0]+"/"+r[2]:"FAR "+KorTbt.far;if(!x.equals(p)){q.append(" {"+m+"m} "+x);p=x;}
   if(MapT168.ask!=null){MapRead.onAsk(MapT168.ask);java.lang.reflect.Field af=MapRead.class.getDeclaredField("ask");af.setAccessible(true);MapRead.Ask a=(MapRead.Ask)af.get(null);af.set(null,null);
    if(a!=null){float[] f=MapRead.look(a);java.lang.reflect.Method n=MapRead.class.getDeclaredMethod("answer",MapRead.Ask.class,float[].class);n.setAccessible(true);n.invoke(null,a,f);}}
   Thread.sleep(MapT168.gap);}return q.toString().trim();}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT168.gap=Long.getLong("gap",420);
  System.out.println("code from "+KorTbt.class.getProtectionDomain().getCodeSource().getLocation().getPath());String s;
  shape(-9,true);s=run(10,49,71);ck("K7 slight left: the overpass picture, then 44 to the fork",s.contains("near 44/36")&&s.endsWith("near 44/36"),s);
  MapT168.rest();shape(-9,true);s=run(20,13,71);ck("the same, keep left",s.endsWith("near 44/36"),s);
  MapT168.rest();shape(-9,true);s=run(30,14,66);ck("the same, keep right: beside the overpass, as before",s.endsWith("near 44/12"),s);
  MapT168.rest();shape(-30,true);s=run(40,49,71);ck("the uncoded left way 31 degrees off: beside the overpass by the roads' marks, as before",s.endsWith("near 43/36"),s);
  MapT168.rest();shape(-9,false);s=run(50,49,71);ck("no codes at all: the plain arrow, as before",!s.contains("44/"),s);
  System.out.println(bad==0?"MapT179 ok":"MapT179 "+bad+" WRONG");System.exit(bad==0?0:1);}}
