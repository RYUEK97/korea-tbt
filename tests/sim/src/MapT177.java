package epp;import java.util.*;
/** 1.7.7, approval 99: a fork the map found once is remembered 3 s over lookups that miss it (epp/MapJunctionDisplay) and confirmed when the
 *  same one is found again; another fork begins anew, as does another turn. Real time, MapT168's helpers: the phone's distance is given
 *  beside the car's real one, so a lookup misses when the two are more than the tolerance apart (15 % of the phone's distance, 45 to 100 m;
 *  a miss here: 70 m less at about 420 m). The phone's distance never rises by more than 40 m (that alone would begin anew).
 *  1.1.2 (approval 350): a coded fork on the straight way is shown with its first find already; the second still confirms it, and while it is
 *  missed the picture stays (5 s at most).
 *  Each line: what every update's lookup gave (F the map's picture, c being confirmed, - nothing) and the far picture shown. */
public class MapT177{static int bad;
 static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static Object disp()throws Exception{java.lang.reflect.Field f=MapRead.class.getDeclaredField("DISPLAY");f.setAccessible(true);return f.get(null);}
 static String state()throws Exception{java.lang.reflect.Field f=MapJunctionDisplay.class.getDeclaredField("state");f.setAccessible(true);return(String)f.get(disp());}
 /** one update, the car real metres before fork A, the phone saying shown: F / c / - / . (not asked) and the far picture */
 static String frame(int k,int real,int shown)throws Exception{MapT168.at(-real);MapT168.ask=null;KorTbt.seen(shown,shown+" m");KorTbt.between(0);KorTbt.trip(-1);
  KorTbt.turn(71,k,13,0,0,0,shown,1,"","가 방면",null);KorTbt.send(MapT168.c);KorTbt.junction(MapT168.CL,false,-1);String r=".";
  if(MapT168.ask!=null){Sim.ask(MapT168.ask);
   if(Sim.looked){float[] f=Sim.found;
    r=f!=null?"F"+(int)f[0]:state().equals("confirming-node")?"c":"-";}}
  Thread.sleep(MapT168.gap);return r+"/"+KorTbt.far;}
 /** fork A at north 0: ways to the left (code 1), straight on (the underpass code) and to the right; two: fork B of the same kind 38 m on */
 static void shape(boolean two)throws Exception{MapT168.clear();MapLib.node("mA",0,0);MapLib.L in=MapLib.road("m0","mA");
  MapLib.node("AL",-80,300);MapLib.node("AR",88,287);MapLib.L l=MapLib.road("mA","AL");MapLib.road("mA","AR");
  if(!two){MapLib.node("AU",0,400);MapLib.L u=MapLib.road("mA","AU");MapLib.code(in,l,1,1);MapLib.code(in,u,3,12);return;}
  MapLib.node("mB",0,38);MapLib.L ab=MapLib.road("mA","mB");MapLib.code(in,l,1,1);MapLib.code(in,ab,3,12);
  MapLib.node("BL",-80,338);MapLib.node("BU",0,438);MapLib.node("BR",88,325);MapLib.L bl=MapLib.road("mB","BL"),bu=MapLib.road("mB","BU");MapLib.road("mB","BR");MapLib.code(ab,bl,1,1);MapLib.code(ab,bu,3,12);}
 /** the car comes on 10 m an update from 500 m; off[i]: what the phone's distance is less than the real one at update i (70: a miss, 40: found) */
 static String run(int k,int[] off,int n)throws Exception{StringBuilder s=new StringBuilder();for(int i=0;i<n;i++){int real=500-10*i;s.append(frame(k,real,real-(i<off.length?off[i]:0))).append(' ');}return s.toString().trim();}
 static int first(String s){String[] t=s.split(" ");for(int i=0;i<t.length;i++)if(t[i].startsWith("F"))return i;return -1;}
 /** the second time the lookup gives the picture; whether the display never goes back to the phone's arrow */
 static int second(String s){String[] t=s.split(" ");for(int i=first(s)+1;i<t.length;i++)if(t[i].startsWith("F"))return i;return -1;}
 static boolean stays(String s){return s.indexOf("/71",s.indexOf("/91"))<0;}
 public static void main(String[] z)throws Exception{MapRead.places=Boolean.TRUE;MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT168.gap=Long.getLong("gap",420);
  System.out.println("code from "+KorTbt.class.getProtectionDomain().getCodeSource().getLocation().getPath());String s;
  System.out.println("-- R0 found in every lookup: shown from the first");
  shape(false);s=run(10,new int[0],8);ck("R0 the picture from the first lookup, and it stays",first(s)==0&&stays(s),s);
  MapT168.rest();System.out.println("-- R1 found, not found, found (until 1.7.6: the picture one lookup later, at the fourth)");
  shape(false);s=run(20,new int[]{0,70,40,40,40,40,40,40},8);ck("R1 the picture at the first find, confirmed at the second",first(s)==0&&second(s)==2&&stays(s),s);
  MapT168.rest();System.out.println("-- R2 found, three misses (1.3 s), found");
  shape(false);s=run(30,new int[]{0,70,70,70,40,40,40,40,40},9);ck("R2 the picture at the first find, confirmed at the second",first(s)==0&&second(s)==4&&stays(s),s);
  MapT168.rest();System.out.println("-- R3 found, nine misses (3.8 s, longer than it is remembered), found, found");
  shape(false);s=run(40,new int[]{0,70,70,70,70,70,70,70,70,70,40,40,40,40},14);ck("R3 forgotten: confirmed anew at the third find, the picture stays",first(s)==0&&second(s)==11&&stays(s),s);
  MapT168.rest();System.out.println("-- R4 found, a miss, then the same place under another turn's number: nothing carried over");
  shape(false);s=frame(50,500,500)+" "+frame(50,490,420)+" "+frame(51,480,440)+" "+frame(51,470,430);ck("R4 the new number is confirmed by its own two finds",s.split(" ")[2].startsWith("c")&&s.split(" ")[3].startsWith("F"),s);
  MapT168.rest();System.out.println("-- R5 two forks 38 m apart, the phone's distance at the one, then at the other, in turn (the car stands 370 m before the first)");
  shape(true);StringBuilder b=new StringBuilder();for(int i=0;i<16;i++)b.append(frame(60,370,i%2==0?370:408)).append(' ');s=b.toString().trim();
  ck("R5 the first find's picture, 5 s at most, then the phone's: neither fork is found twice with nothing else between (two forks in turn with a miss between them: tests/unit/M177, the phone's distance cannot do that here)",first(s)==0&&second(s)<0&&s.lastIndexOf("/91")<s.indexOf("/71",7)&&s.indexOf("/71",7)<=13*5+4,s);
  s=frame(60,370,370)+" "+frame(60,370,370);ck("R5 then the first fork twice in a row: confirmed as before",s.contains("F"),s);
  // approval 100: the record's lines of the turn's point (the map's place here is 37 N 127 E, made up)
  MapT168.rest();System.out.println("-- P1 the record of R1's four lookups (approval 100)");
  shape(false);java.io.ByteArrayOutputStream log=new java.io.ByteArrayOutputStream();java.io.PrintStream was=android.util.Log.out;android.util.Log.out=new java.io.PrintStream(log,true);
  s=run(80,new int[]{0,70,40,40},4);android.util.Log.out=was;StringBuilder p=new StringBuilder();for(String l:log.toString().split("\n"))if(l.contains(" point turn "))p.append(l.trim().replaceFirst("^.*EPP-MAP ","").replaceFirst("point turn \\d+ ","point turn N ")).append("; ");String q=p.toString();System.out.println("   "+q);
  ck("P1 the node's place once, with its reach",q.split("point turn N node 37\\.000000 127\\.000000 r 60;",-1).length==2,"");
  ck("P1 the map's distance beside the phone's at the first find (500 and 500), none at the miss, 480 beside 440 at the second find, marked kept",
    q.contains("point turn N map 500 m 500 confirming-node;")&&q.contains("point turn N map - m 420 no-match;")&&q.contains("point turn N map 480 m 440 matched-stable kept;"),s);
  System.out.println(bad==0?"MapT177 ok":"MapT177 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
