package epp;
import java.io.*;import java.nio.ByteBuffer;import java.util.*;import java.util.zip.*;
/** 1.0.99 (approval 304): a fork with an underpass code that the car's own map leaves out on purpose (approval 165: over 60 m beyond the phone's
 *  distance; approval 36: two of them beyond 1,200 m) is an answer: the package's map (OsmFork, approval 245) is not asked for that turn. Until
 *  1.0.3 it was, 3 s later, and showed the fork after all. A fork the car's map has no code for is asked there as before. Made-up roads, both maps. */
public class MapT304{
 static int bad;static void ck(String what,boolean ok,String got){System.out.println((ok?"  ok   ":"  WRONG ")+what+"  ["+got+"]");if(!ok)bad++;}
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
 /** the car's map: a plain fork gap m before the fork into the underpass (codes: with its guidance codes) */
 static void f5(double gap,boolean codes)throws Exception{MapT168.rest();MapT168.clear();MapLib.node("mp",0,-gap);MapLib.node("m1",0,0);MapLib.road("m0","mp");MapLib.L mid=MapLib.road("mp","m1");MapLib.node("P",-80,300-gap);MapLib.road("mp","P");
  MapLib.node("L",-80,300);MapLib.node("U",0,400);MapLib.node("R",88,287);MapLib.L l=MapLib.road("m1","L"),u=MapLib.road("m1","U");MapLib.road("m1","R");if(codes){MapLib.code(mid,l,1,1);MapLib.code(mid,u,3,12);}}
 static void osm(String p)throws Exception{file(p);java.lang.reflect.Field of=MapRead.class.getDeclaredField("osm");of.setAccessible(true);of.set(null,new OsmFork(p));}
 public static void main(String[] z)throws Exception{MapRead.Guard g=MapRead.Guard.open(Sim.c);g.begin();g.active();Sim.set("guard",g);Sim.set("ctx",MapT168.c);Sim.set("started",true);KorTbt.heading(0);MapT168.gap=420;
  int T=1,ONE=64,TUN=32;double gap=70;
  // the package's map of the same place: the plain fork at -70, the one into the underpass at 0
  road(T|ONE,7,0,-3500,0,-gap);road(T|ONE,7,0,-gap,0,0);road(T+5|ONE,0,0,-gap,-80,300-gap);road(T|ONE,7,0,0,0,400,0,900);road(T|ONE|TUN,8,0,0,-80,300,-90,700);road(T+5|ONE,0,0,0,88,287);
  String p=System.getProperty("eppdir")+"/x.map";new File(System.getProperty("eppdir")).mkdirs();file(p);MapRead.osmPath=p;System.setProperty("withosm","true");
  int idx=40;f5(gap,true);String s=MapT168.drive(idx,13,1190,100,r->r-70);ck("165: the phone means the plain fork, the coded one lies 70 m beyond: left out by the car's map, and the package's map is not asked",!s.contains("91@")&&s.startsWith("71@1190"),s);
  idx+=3;f5(gap,true);s=MapT168.drive(idx,13,2800,100,r->r-70);ck("  the same from 2,800 m",!s.contains("91@")&&s.startsWith("71@2800"),s);
  idx+=3;f5(gap,false);s=MapT168.drive(idx,13,1190,100,r->r-70);ck("the car's map has no code at either fork: no answer, the package's map shows its fork as before",s.contains(" 91@"),s);
  // two coded underpass forks 60 m apart: the car's map gives none beyond 1,200 m (approval 36)
  ROADS.clear();road(T|ONE,7,0,-3500,0,-60);road(T|ONE,7,0,-60,0,0);road(T+5|ONE,0,0,-60,-40,90);road(T|ONE|TUN,0,-40,90,-80,240,-90,700);road(T|ONE,7,0,0,0,400,0,900);road(T|ONE,8,0,0,-40,150);road(T|ONE|TUN,8,-40,150,-80,300,-90,700);road(T+5|ONE,0,0,0,88,287);osm(p);
  MapT168.rest();MapT169.coded();MapLib.node("ma",0,-60);MapLib.R.clear();MapLib.road("m0","ma");MapLib.road("ma","m1");MapLib.node("La",-80,240);
  MapLib.L inA=MapLib.R.get(0),inB=MapLib.R.get(1);MapLib.L la=MapLib.road("ma","La");MapLib.code(inA,la,1,1);MapLib.code(inA,inB,3,12);MapLib.L l=MapLib.road("m1","L"),u=MapLib.road("m1","U");MapLib.road("m1","R");MapLib.code(inB,l,1,1);MapLib.code(inB,u,3,12);
  idx+=3;s=MapT168.drive(idx,13,2800,300,MapT168::naver);int f=s.indexOf(" 91@");f=f<0?-1:Integer.parseInt(s.substring(f+4).split(" ")[0]);
  ck("36: two coded forks 60 m apart: nothing beyond 1,200 m from either map, the car's own within it",f>0&&f<=1250,s);
  System.out.println(bad==0?"MapT304 ok":"PROBLEMS "+bad);System.exit(bad==0?0:1);}
}
