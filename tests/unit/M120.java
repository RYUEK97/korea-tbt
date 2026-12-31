package epp;
import java.util.*;
/** 1.2.0. 361: MapJunctionDisplay with junctions picked where the way parts: drawn at once, provisional, another one takes the place after two finds in a
 *  row. 362: when the bend before the junction is added (StockMapJunction.bend, bent). Nothing of a real place. */
public class M120{static int bad;static MapJunctionDisplay d=new MapJunctionDisplay();static long t;
 static void ck(String w,Object got,Object want){boolean ok=String.valueOf(got).equals(String.valueOf(want));System.out.println((ok?"  ok   ":"  WRONG ")+w+"  ["+got+(ok?"":"], not ["+want)+"]");if(!ok)bad++;}
 /** the lookups in turn, 700 ms apart: A, B, C junctions of a whole walk, a, b, c picked at a parting, 1, 2 of a walk cut short, - none; what is shown after each, ? provisional */
 static String run(String s){d.clear();StringBuilder o=new StringBuilder();
  for(char c:s.toCharArray()){t+=700;String n="ABCabc".indexOf(c)>=0?""+Character.toUpperCase(c):c=='1'?"A":c=='2'?"B":null;boolean branch=Character.isLowerCase(c),cut=c=='1'||c=='2';
   float[] f=n==null?null:new float[]{13,n.charAt(0),0,200};f=d.apply("9",n==null?null:"7:"+Math.round(127*360000.+(n.charAt(0)-'A')*20)+":"+37*360000,f,t,200,1200,127,37,cut,n!=null&&!cut,branch);
   o.append(f==null?"-":""+(char)(int)f[1]).append(f!=null&&d.provisional()?"?":"").append(' ');}
  return o.toString().trim();}
 public static void main(String[] a)throws Exception{
  ck("361 whole walks as before: the first one drawn at once, certain, held",run("AABBB"),"A A A A A");
  ck("  cut ones as before (299): not at once, a whole walk puts another in their place",run("11BBA"),"- A? A? B B");
  ck("  cut ones never do",run("11222"),"- A? A? A? A?");
  ck("a branch: at once, provisional however often",run("aaaa"),"A A? A? A?");
  ck("  another branch twice in a row takes its place",run("aabbb"),"A A? A? B? B?");
  ck("  with none between as well",run("aab-b"),"A A? A? A? B?");
  ck("  not when the old one comes between: no to and fro",run("aabababa"),"A A? A? A? A? A? A? A?");
  ck("  a third one between: counted anew",run("aabcbcc"),"A A? A? A? A? A? C?");
  ck("  a whole walk that finds the same one makes it certain",run("aaAbb"),"A A? A A A");
  ck("  one that finds another, twice, puts it there, certain",run("aaBBaa"),"A A? A? B B B");
  ck("  a cut one does not",run("aa222"),"A A? A? A? A?");
  ck("  one found first by a cut walk, then at a parting: provisional",run("1abb"),"- A? A? B?");
  ck("362 the way bends to the turn's side and the arrow comes nearer to the phone's turn",StockMapJunction.bend(-76,-32,-90),-76.0);
  ck("  to the right",StockMapJunction.bend(50,45,90),50.0);
  ck("  the junction alone fits better: not",StockMapJunction.bend(-60,-85,-90),0.0);
  ck("  a bend to the other side: not",StockMapJunction.bend(40,-120,-90),0.0);
  ck("  a slight one: not",StockMapJunction.bend(-19,-60,-90),0.0);
  ck("  straight on: not",StockMapJunction.bend(-40,-3,0),0.0);
  ck("  the phone tells a slight angle itself: not",StockMapJunction.bend(-76,-32,-35),0.0);
  ck("  not past 157 degrees",StockMapJunction.bend(-120,-40,-150),0.0);
  List<Double> two=Arrays.asList(149.0,-32.0);ck("the side street and the way with it",StockMapJunction.bent(two,-76,false),PhoneJunction.roadBit(73)|PhoneJunction.roadBit(-108));
  ck("  one that would lie on the way in: no bend at all",StockMapJunction.bent(Arrays.asList(-105.0,-32.0),-76,false),0);
  ck("  two in one sector: no at a plain junction, yes at a merged one",StockMapJunction.bent(Arrays.asList(5.0,4.0),-60,false)+" "+(StockMapJunction.bent(Arrays.asList(5.0,-1.0),-60,true)!=0),"0 true");
  System.out.println(bad==0?"M120 ok":"M120: "+bad+" WRONG");System.exit(bad==0?0:1);}}
