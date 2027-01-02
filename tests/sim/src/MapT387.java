package epp;import java.util.*;
/** trial 387: every plain junction by the stock's own way of working it out. Made-up roads */
public class MapT387 extends MapT384{
 static String five2(boolean reads,int type,double... w)throws Exception{MapLib.OUTS=reads?0:-40;String r=five(type,w);MapLib.OUTS=-40;return r;}
 static String eng(int asked,int c,double... w){ArrayList<Double> a=new ArrayList<Double>();for(double d:w)a.add(d);int[] e=StockMapJunction.engine(a,c,asked);return "13/"+e[0]+"/"+e[1];}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);gap=420;MapT168.gap=gap;
  e("one node, four roads: as it was",eng(90,0,90,-90,0),five2(true,2,90,-90,0));
  e("two side roads in one sector: the engine moves one aside",eng(90,0,90,-88,-95,0),five2(true,2,90,-88,-95,0));
  e("the same to the left",eng(-90,0,-90,88,95,0),five2(true,1,-90,88,95,0));
  e("the same without the stock's reads",eng(90,0,90,-88,-95,0),five2(false,2,90,-88,-95,0));
  e("five roads (343)","13/2073/12",five2(true,2,98,-92,-1,60));
  e("383's slip road still the stock's","13/16389/6",slip(2,1,0));
  System.out.println(bad==0?"MapT387 ok":"MapT387: "+bad+" WRONG");System.exit(bad==0?0:1);}}
