package epp;import java.util.*;
/** approvals 396 and 397: two junctions close together on the way, each with a road to the side of the turn. Made-up roads */
public class MapT396{static int bad,k=100;
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static MapLib.L ra,rb;
 /** the way comes from the south; A at y 0, B gap metres on; ways out at aa and ab degrees (right positive), roads on to the same side at na, nb metres of them (0 none) */
 static void world(double gap,double aa,double ab,double na,double nb)throws Exception{MapT168.clear();MapLib.NAMES.clear();MapLib.node("m1",0,0);MapLib.road("m0","m1");MapLib.node("B",0,gap);MapLib.road("m1","B");MapLib.node("n",-5,gap+400);MapLib.road("B","n");
  ra=out("m1",0,0,aa,na,"a");rb=out("B",0,gap,ab,nb,"b");}
 static MapLib.L out(String f,double x,double y,double d,double n,String p)throws Exception{double r=Math.toRadians(d),s=Math.sin(r),c=Math.cos(r);if(n<=0){MapLib.node(p+"1",x+1300*s,y+1300*c);return MapLib.road(f,p+"1");}
  MapLib.node(p+"1",x+n*s,y+n*c);MapLib.node(p+"2",x+(n+600)*s,y+(n+600)*c);double q=Math.toRadians(d+90);MapLib.node(p+"3",x+n*s+200*Math.sin(q),y+n*c+200*Math.cos(q));MapLib.L l=MapLib.road(f,p+"1");MapLib.road(p+"1",p+"2");MapLib.road(p+"1",p+"3");return l;}
 /** a turn from 640 m; off: the phone's distance is for the point so far beyond A; jit: to and fro; next: {type, metres} of the phone's next guidance or null */
 static String drive(int type,String road,double off,double jit,int[] next,int from)throws Exception{k+=10;String o="",was="";Random r=new Random(5);
  for(int m=from;m>=30;m-=10){int s=(int)Math.round(m+off+(jit>0?r.nextGaussian()*jit:0));if(s<5)s=5;
   MapT168.at(-m);MapT168.ask=null;MapT168.lastAnswer=null;KorTbt.seen(s,s+" m");KorTbt.between(0);KorTbt.trip(-1);
   KorTbt.turn(type==1?71:67,k,type,0,0,0,s,1,"",road,null);KorTbt.none();if(next!=null)KorTbt.ahead(1,next[0]==1?71:67,next[0],0,0,0,next[1],"","우회전");KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);
   MapT173.answer();Thread.sleep(700);int[] q=KorTbt.turn(type==1?71:67,k,type,0,0,0,s,1,"",road,null);String c=q[3]>0?q[0]+"/"+q[1]+"/"+q[2]:"far";if(!c.equals(was))o+=" "+c+"@"+m;was=c;}
  MapT168.rest();return o.trim();}
 static List<Integer> dirs(String s){List<Integer> r=new ArrayList<>();for(String x:s.split(" "))if(x.startsWith("13/")){int b=Integer.bitCount(Integer.parseInt(x.split("/")[1]));if(b>1)r.add(Integer.parseInt(x.split("@")[0].split("/")[2]));}return r;}
 static boolean all(String s,int d){List<Integer> l=dirs(s);if(l.isEmpty())return false;for(int x:l)if(x!=d)return false;return true;}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT173.gap=MapT168.gap=420;String s;
  // A is the right one (121 degrees), B 15 m on the wrong one (71); the phone's point is nearer to B
  world(15,121,71,870,600);
  s=drive(2,"가나사거리",15,0,new int[]{2,887},640);ck("397: the next guidance 887 m on is beyond A alone",all(s,15),s);
  s=drive(2,"가나사거리",15,6,new int[]{2,887},640);ck("  the phone's distance to and fro: the same",all(s,15),s);
  s=drive(2,"가나사거리",15,0,new int[]{2,600},640);ck("  the next one 600 m on: B",all(s,9),s);
  s=drive(2,"가나사거리",15,0,new int[]{2,300},640);ck("  300 m on, beyond neither: the nearer one by the distance",all(s,9),s);
  world(15,121,71,870,880);s=drive(2,"가나사거리",15,0,new int[]{2,887},640);ck("  beyond both: the nearer one",all(s,9),s);
  world(15,121,71,870,600);MapLib.NAMES.put(ra.id,"나다로");MapLib.NAMES.put(rb.id,"라마로");
  s=drive(2,"나다로",15,0,null,640);ck("396: the phone names A's road",all(s,15),s);s=drive(2,"라 마로",0,0,null,640);ck("  B's road, a blank in it, the point nearer to A",all(s,9),s);
  s=drive(2,"가나사거리",15,0,null,640);ck("  the junction's name: the nearer one",all(s,9),s);
  MapLib.NAMES.put(rb.id,"나다로");s=drive(2,"나다로",15,0,null,640);ck("  both have the name: the nearer one",all(s,9),s);
  // B stands already when the next guidance comes: A takes its place
  MapLib.NAMES.clear();world(15,121,71,870,600);k+=10;String o="",was="";for(int m=600;m>=300;m-=15){next=m<=450?new int[]{2,887}:null;o+=step(2,"가나사거리",m,m+15,was);was=LAST;}MapT168.rest();ck("the next guidance comes late: A takes B's place",all(o,15),o);
  System.out.println(bad==0?"MapT396 ok":"MapT396 PROBLEMS "+bad);System.exit(bad==0?0:1);}
 static int[] next;static String LAST="";static String step(int type,String road,int m,int s,String was)throws Exception{MapT168.at(-m);MapT168.ask=null;MapT168.lastAnswer=null;KorTbt.seen(s,s+" m");KorTbt.between(0);KorTbt.trip(-1);KorTbt.turn(type==1?71:67,k,type,0,0,0,s,1,"",road,null);KorTbt.none();if(next!=null)KorTbt.ahead(1,67,next[0],0,0,0,next[1],"","우회전");KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);MapT173.answer();Thread.sleep(700);int[] q=KorTbt.turn(type==1?71:67,k,type,0,0,0,s,1,"",road,null);LAST=q[3]>0?q[0]+"/"+q[1]+"/"+q[2]:"far";return LAST.equals(was)?"":" "+LAST+"@"+m;}
}
