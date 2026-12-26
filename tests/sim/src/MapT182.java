package epp;import android.content.*;
/** 1.8.2, approval 121, the map's side (MapRead): asked by the last metres of the turn before ("wait"), the road into that turn (an urban
 *  expressway's end) is neither told as the road into the next turn nor kept for it when that turn's own distance comes, 280 m. */
public class MapT182{static int bad;static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 /** a question of the road alone for turn id at m metres, the car at north s: road type and link type told as the road into the turn */
 static String ask(int id,int m,int s,boolean wait)throws Exception{MapT168.at(s);Intent i=new Intent("epp.tbt.MAP");i.putExtra("id",id).putExtra("type",MapRead.ROAD_ONLY).putExtra("m",m).putExtra("limit",700);i.putExtra("wait",wait);MapRead.onAsk(i);
  java.lang.reflect.Field f=MapRead.class.getDeclaredField("ask");f.setAccessible(true);MapRead.Ask a=(MapRead.Ask)f.get(null);f.set(null,null);float[] r=MapRead.look(a);
  java.lang.reflect.Method n=MapRead.class.getDeclaredMethod("answer",MapRead.Ask.class,float[].class);n.setAccessible(true);MapT168.lastAnswer=null;n.invoke(null,a,r);
  Intent o=MapT168.lastAnswer;return o==null?"none":"car "+o.getIntExtra("road",-9)+" into "+o.getIntExtra("troad",-9)+"/"+o.getIntExtra("tlink",-9);}
 /** m0 to m1 an urban expressway (type 1 link 0), m1 to m2 300 m of a plain road (type 5), a crossroad at each */
 static void lay()throws Exception{MapT168.clear();MapLib.node("m1",0,0);MapLib.node("m2",0,300);MapLib.node("m3",0,600);MapLib.node("a",200,0);MapLib.node("b",200,300);
  MapLib.kind(MapLib.road("m0","m1"),1,0);MapLib.kind(MapLib.road("m1","m2"),5,0);MapLib.road("m2","m3");MapLib.road("m1","a");MapLib.road("m2","b");}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);String s;
  lay();s=ask(11,20,-20,false);ck("without the mark (as 1.8.1 asked): the road into the turn just passed is told",s.equals("car 1 into 1/0"),s);
  s=ask(11,280,20,false);ck("... and kept with the turn's own 280 m: why the mark is needed",s.endsWith("into 1/0"),s);
  lay();s=ask(21,20,-20,true);ck("with it: the car's road alone",s.equals("car 1 into -1/-1"),s);
  s=ask(21,280,20,false);ck("then the turn's own distance: the road into it",s.equals("car 5 into 5/0"),s);
  s=ask(21,270,30,false);ck("and it stays",s.equals("car 5 into 5/0"),s);
  System.out.println(bad==0?"MapT182 ok":"MapT182 "+bad+" WRONG");System.exit(bad==0?0:1);}}
