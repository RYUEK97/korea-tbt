package epp;import android.content.*;import java.io.*;import java.nio.ByteBuffer;import java.util.*;import java.util.zip.*;
/** 1.1.2, approval 337: on a car whose own map is not read, whether the road ahead to the turn is a motorway, by the package's map (OsmFork.motorway). Made-up
 *  roads: only the main road, no slip road, no other class, no road the car is not on. */
public class MapT337{static int bad;static OsmFork o;static final int ONE=64,MW=0,SLIP=5,TRUNK=1;
 static void ck(String w,boolean got,boolean want){System.out.println((got==want?"  ok   ":"  WRONG ")+w+"  ["+got+"]");if(got!=want)bad++;}
 static final List<int[]> ROADS=new ArrayList<>();
 static int la(double n){return (int)Math.round((37+n/6371000*180/Math.PI)*1e5);}static int lo(double e){return (int)Math.round((127+e/(6371000*Math.cos(Math.toRadians(37)))*180/Math.PI)*1e5);}
 static void road(int fl,int name,double... at){int[] r=new int[at.length+2];r[0]=fl;r[1]=name;for(int i=0;i<at.length;i+=2){r[i+2]=la(at[i+1]);r[i+3]=lo(at[i]);}ROADS.add(r);}
 static void varint(ByteArrayOutputStream b,int v){int x=v<<1^v>>31;while((x&~127)!=0){b.write(x&127|128);x>>>=7;}b.write(x);}
 static void file(String path)throws Exception{TreeMap<Integer,ByteArrayOutputStream> tiles=new TreeMap<>();
  for(int[] r:ROADS){TreeSet<Integer> in=new TreeSet<>();for(int i=2;i<r.length;i+=2)in.add(r[i]/5000*10000+r[i+1]/5000);
   for(int k:in){ByteArrayOutputStream b=tiles.computeIfAbsent(k,q->new ByteArrayOutputStream());b.write(r[0]);b.write(r[1]>>8);b.write(r[1]);varint(b,r.length/2-1);int a=k/10000*5000,o=k%10000*5000;
    for(int i=2;i<r.length;i+=2){varint(b,r[i]-a);varint(b,r[i+1]-o);a=r[i];o=r[i+1];}}}
  int n=tiles.size(),at=16+12*n+4;ByteBuffer h=ByteBuffer.allocate(at);h.put("KTBTOSM1".getBytes("US-ASCII")).putInt(20260101).putInt(n);ByteArrayOutputStream all=new ByteArrayOutputStream();
  for(Map.Entry<Integer,ByteArrayOutputStream> t:tiles.entrySet()){Deflater d=new Deflater(9);d.setInput(t.getValue().toByteArray());d.finish();byte[] z=new byte[65536];int l=d.deflate(z);
   h.putShort((short)(t.getKey()/10000)).putShort((short)(t.getKey()%10000)).putInt(at+all.size()).putInt(l);all.write(z,0,l);}
  CRC32 c=new CRC32();c.update(h.array(),0,16+12*n);h.putInt((int)c.getValue());try(FileOutputStream o=new FileOutputStream(path)){o.write(h.array());o.write(all.toByteArray());}}
 static boolean at(double north,double east,int heading,double metres)throws Exception{return o.motorway(37+north/6371000*180/Math.PI,127+east/(6371000*Math.cos(Math.toRadians(37)))*180/Math.PI,heading,metres);}
 static void file()throws Exception{String p=System.getProperty("eppdir")+"/m.map";new File(System.getProperty("eppdir")).mkdirs();file(p);o=new OsmFork(p);}
 public static void main(String[] z)throws Exception{
  ROADS.clear();road(MW|ONE,7,0,-1500,0,0);road(MW|ONE,7,0,0,0,1500);road(SLIP|ONE,0,0,0,80,300,300,500);road(TRUNK|ONE,8,400,-1500,400,1500);file();
  ck("a motorway, an exit 1,200 m on",at(-1200,0,0,1200),true);ck("  500 m on",at(-500,0,0,500),true);ck("  5 m beside the road, 10 degrees off",at(-500,5,10,500),true);
  ck("on a trunk road beside it",at(-1000,400,0,1000),false);ck("on the slip road",at(150,40,15,200),false);ck("against the way",at(-500,0,180,300),false);ck("on no road",at(-500,150,0,500),false);
  ck("a turn far beyond the end of the road",at(1000,0,0,1200),false);
  ROADS.clear();road(MW|ONE,7,0,-1500,0,-700);road(TRUNK|ONE,8,0,-700,0,1500);file();ck("the motorway ends 700 m before the turn",at(-1200,0,0,1200),false);
  ROADS.clear();road(TRUNK|ONE,8,0,-1500,0,-700);road(MW|ONE,7,0,-700,0,1500);file();ck("the motorway begins 500 m on",at(-1200,0,0,1200),false);
  System.out.println(bad==0?"MapT337 ok":"MapT337 PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
