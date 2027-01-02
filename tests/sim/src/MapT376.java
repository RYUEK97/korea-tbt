package epp;import java.util.*;
/** 1.2.2 (approval 376): a keep left at a plain fork: the way passed by straight on (16385) only where the map has it so. Made-up roads, as MapT370 */
public class MapT376 extends MapT175{static int no=40;
 static String go(int t,double[] l,double[] r,double[] third,int cross)throws Exception{KorTbt.end(MapT168.c);Thread.sleep(2200);MapT168.rest();MapT168.clear();MapLib.KINDS.clear();
  MapLib.node("m1",0,0);MapLib.L in=MapLib.road("m0","m1");MapLib.node("a",l[0],l[1]);MapLib.road("m1","a");MapLib.node("b",r[0],r[1]);MapLib.road("m1","b");if(third!=null){MapLib.node("c",third[0],third[1]);MapLib.road("m1","c");}
  StringBuilder q=new StringBuilder();String p="";int k=++no*10;for(int m=1400;m>=20;m-=30){pos(in,3000-m);String x=s(frame(k,t,m,0,"가길",0,0,""));if(!x.equals(p)){q.append(" {"+m+"m} "+x+";");p=x;}}return q.toString();}
 static void t(String w,String want,String got){ck(w,got.endsWith(want+";")&&(got.split("near 13/").length==2),got);}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);gap=420;MapT168.gap=gap;
  t("left 33, straight on","near 13/16385/45",go(13,new double[]{-165,250},new double[]{0,300},null,0));
  t("left 20, 2 to the right","near 13/16385/45",go(13,new double[]{-102,280},new double[]{10,300},null,0));
  t("straight on, 20 to the right: as it was","near 13/16386/45",go(13,new double[]{0,300},new double[]{102,280},null,0));
  t("left 16, right 18: as it was","near 13/16386/45",go(13,new double[]{-83,288},new double[]{93,285},null,0));
  t("three ways: as it was","near 13/16386/45",go(13,new double[]{-165,250},new double[]{0,300},new double[]{150,260},0));
  t("a crossing, no fork: as it was","near 13/16386/45",go(13,new double[]{-300,10},new double[]{0,300},null,0));
  t("keep right: as it was","near 13/3/3",go(14,new double[]{0,300},new double[]{102,280},null,0));
  System.out.println(bad==0?"MapT376 ok":"MapT376: "+bad+" WRONG");System.exit(bad==0?0:1);}}
