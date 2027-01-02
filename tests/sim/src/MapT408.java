package epp;import java.util.*;
/** approval 408, made-up roads: at a fork the other side of a divided road, which may not be entered, is no way out */
public class MapT408{static int bad;
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 /** keep left: the other side at so many degrees to the left, the way into the underpass straight on with the stock's code, the way beside it to the right, or not */
 static void fork(int deg,boolean beside,boolean one)throws Exception{MapT168.clear();MapLib.ONE.clear();MapLib.node("m1",0,0);MapLib.L in=MapLib.road("m0","m1");double a=Math.toRadians(deg);MapLib.node("O",(int)(-300*Math.sin(a)),(int)(300*Math.cos(a)));MapLib.node("U",5,300);
  MapLib.L o=MapLib.road("O","m1"),u=MapLib.road("m1","U",0,mark,0,0);MapLib.code(in,u,into,1);if(one)MapLib.ONE.add(o.id);if(beside){MapLib.node("R",80,290);MapLib.code(in,MapLib.road("m1","R"),into+2,12);}}
 static int mark=0,into=1,k=3;static String drive(int type)throws Exception{k+=10;String s=MapT168.drive(k,type,800,300,MapT168::naver);MapT168.rest();return s;}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT168.gap=420;String s,t;
  MapLib.OUTS=0;
  fork(25,true,false);s=drive(13);fork(25,true,true);t=drive(13);ck("408 three ways, the left one may not be entered: the underpass",t.contains("91@")&&!s.contains("91@"),s+" | "+t);
  fork(12,true,false);s=drive(13);fork(12,true,true);t=drive(13);ck("408 the left one 12 degrees off: the underpass both ways (approval 104)",t.contains("91@")&&s.contains("91@"),s+" | "+t);
  fork(12,false,false);s=drive(13);fork(12,false,true);t=drive(13);ck("408 no other way but the underpass: not the picture beside it (85), as where both may be entered",s.contains("85@")&&!t.matches(".*(8[1-9]|9[01])@.*"),s+" | "+t);
  fork(25,true,false);s=drive(14);fork(25,true,true);t=drive(14);ck("408 keep right: beside the underpass both ways",s.equals(t)&&t.contains("84@"),s+" | "+t);
  into=2;fork(25,true,false);s=drive(13);fork(25,true,true);t=drive(13);ck("408 the same with an overpass: onto it",t.contains("88@")&&!s.contains("88@"),s+" | "+t);
  fork(12,false,false);s=drive(13);fork(12,false,true);t=drive(13);ck("408 no other way but the overpass: not the picture beside it (82)",s.contains("82@")&&!t.matches(".*(8[1-9]|9[01])@.*"),s+" | "+t);into=1;
  MapLib.OUTS=-5;fork(25,true,true);t=drive(13);ck("408 not known: as before",!t.contains("91@"),t);MapLib.OUTS=0;
  MapLib.ONE.clear();System.out.println(bad==0?"MapT408 ok":"MapT408 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
