package epp;
import java.nio.file.*;import java.util.*;
/** GuideFork.code against the engine's own ConvertingRGCode + GetTurnIconIdByCode, run in an emulator for every kind, road and direction */
public class CodeT{public static void main(String[] a)throws Exception{
 int n=0,bad=0,enter=0,exit=0,grade=0,passDiff=0;Map<String,Integer> miss=new TreeMap<>();
 for(String l:Files.readAllLines(Paths.get(a[0]))){String[] f=l.split(" ");int raw=Integer.parseInt(f[0]),icon=Integer.parseInt(f[5]),pass=Integer.parseInt(f[6]);n++;
  GuideFork.Record c=GuideFork.code(0xff00000000000000L,(long)raw<<16,0);
  int eFar=icon==23?160:icon==25?161:icon==24?162:0;
  int eExit=icon==27?-1:icon==28?1:0;
  int eGrade=icon==34||icon==35?88:icon==36?87:icon==37?82:icon==38?81:icon==39||icon==40?91:icon==41?90:icon==42?85:icon==43?84:0;
  int jGrade=GuideFork.picture(c.code,c.clock);
  boolean ok=c.enter==eFar&&c.exit==eExit&&jGrade==eGrade;
  if(eFar!=0)enter++;if(eExit!=0)exit++;if(eGrade!=0)grade++;
  if(!ok){bad++;String k="icon "+icon+" java enter "+c.enter+" exit "+c.exit+" grade "+jGrade+" (kind "+(raw&31)+" road "+(raw>>5&31)+")";miss.merge(k,1,Integer::sum);}
 }
 System.out.println(n+" codes: engine says way in "+enter+", exit to a side "+exit+", underpass or overpass "+grade+"; differences "+bad);
 int i=0;for(Map.Entry<String,Integer> e:miss.entrySet()){if(i++<30)System.out.println("   "+e.getValue()+" x "+e.getKey());}
 System.exit(n==16384&&bad==0?0:1);
}}
