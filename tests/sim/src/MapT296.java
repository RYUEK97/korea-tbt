package epp;
import android.content.Context;
import java.io.*;
/** 1.0.99 (approval 296): the car's position is listened for only when something reads it: the map (tbt_map not 0) or the drive recorder
 *  (tbt_record=1, the track lines). Until 1.0.3 always. */
public class MapT296{
 static int bad;static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
 static String on(String settings,Boolean places)throws Exception{File d=new File(System.getProperty("eppdir"));d.mkdirs();File f=new File(d,"settings");
  if(settings==null)f.delete();else try(FileOutputStream o=new FileOutputStream(f)){o.write(settings.getBytes("UTF-8"));}
  Context.all.clear();MapRead.places=places;MapRead.listen(new Context());java.util.TreeSet<String> s=new java.util.TreeSet<String>();for(String a:Context.all.keySet())s.add(a.startsWith("com.hkmc.telematics.gis.")?"position":a.equals(MapRead.ASK)?"questions":a);return s.toString();}
 public static void main(String[] z)throws Exception{
  ck("no settings file: the map is on, both are listened for, as ever",on(null,null).equals("[position, questions]"),on(null,null));
  ck("the map on, the recorder off: both",on("tbt=1\ntbt_map=1\n",null).equals("[position, questions]"),on("tbt=1\ntbt_map=1\n",null));
  ck("the map off, the recorder on: the position alone, for the track lines",on("tbt_map=0\ntbt_record=1\n",null).equals("[position]"),on("tbt_map=0\ntbt_record=1\n",null));
  ck("the map off, the recorder off by its line: nothing is listened for",on("tbt_map=0\ntbt_record=0\n",null).equals("[]"),on("tbt_map=0\ntbt_record=0\n",null));
  ck("the map off, no line of the recorder (off): nothing",on("tbt_map=0\n",null).equals("[]"),on("tbt_map=0\n",null));
  System.out.println(bad==0?"MapT296 ok":"PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
