package epp;
import android.content.*;import java.io.*;import java.lang.reflect.*;import java.nio.charset.StandardCharsets;import java.util.*;
/** 0.3.0, approval 208: long made-up drives through epp/KorTbt and epp/KorLanes for the parts where a third and more of the faults put in had gone unseen:
 *  the lanes' words, the distance worked out and carried on, a map answer handed on to the next number, what comes in from the car and the settings
 *  file. Everything that goes out is written down; one line a drive (its number, updates, a check sum) is compared with tests/sim/gold.txt, which was
 *  made with 0.3.0 after its other lines had been compared with 0.1.1's. The whole text is beside the results (Gold.txt): to see what changed, compare
 *  it with the version's before. After a change that is meant: copy Gold.sums to tests/sim/gold.txt. */
public class Gold{static StringBuilder out;static List<Intent> asks=new ArrayList<>();static Random r;
 static Context c=new Context(){@Override public void sendBroadcast(Intent i){if(i.action.equals("epp.tbt.MAP"))asks.add(i);else say(i.action+x(i));}};
 static com.hkmc.cluster.NavigationCluster cl=new com.hkmc.cluster.NavigationCluster(){@Override public void updateCluDataNew_14(int a,int b,int c,int d,int e){say("big "+a+" "+b+" "+c+" "+d+" "+e);}
  @Override public void updateTBTInfo(int a,int b,float c,float d,int e,int f,int g,int h,int i){say("tbt "+a+" "+b+" "+c+" "+d+" "+e+" "+f+" "+g+" "+h+" "+i);}
  @Override public void updateTPCrossroadName(CrossroadName n){say("name "+n.name);}};
 static void say(String s){out.append(s).append('\n');}
 static String x(Intent i){return " "+i.x+i.y+i.z;}
 static int n(int k){return r.nextInt(k);}
 static <T> T one(T... a){return a[n(a.length)];}
 static void set(Class<?> k,String f,Object v)throws Exception{Field x=k.getDeclaredField(f);x.setAccessible(true);x.set(null,v);}
 static final String[] ROADS={"가나대로","다라로","마바사거리","가나지하차도 진입","다라고가차도 옆길","사아IC","자차 방면","좌회전","U턴","우회전","경유지",""};
 static final int[] TYPES={1,2,1,2,13,14,13,14,3,5,4,20,21,22,23,23,49,50,8,30,12};
 static class T{int idx,type,exit,side,dist;String road,desc;int[] angles;}
 static T turn(int idx){T t=new T();t.idx=idx;t.type=TYPES[n(TYPES.length)];t.exit=n(3)==0?n(360)-180:0;t.side=0;t.dist=one(60,150,300,450,700,1200,2500,3800);t.road=ROADS[n(ROADS.length)];t.desc=t.type==12?"경유지":n(4)==0?"지하차도 진입":"";t.angles=n(5)==0?new int[]{0,90,-90}:null;return t;}
 static int icon(int t){switch(t){case 1:case 20:case 47:return 70;case 2:case 21:return 67;case 13:case 22:case 49:return 71;case 14:case 23:case 50:return 66;case 4:return 64;case 12:return 112;case 8:case 30:return 96;default:return 65;}}
 static void lanes(int index){KorLanes.begin();int k=1+n(9);StringBuilder s=new StringBuilder("lanes "+index);for(int i=0;i<k;i++){int[] a=one(new int[]{0},new int[]{-90},new int[]{90},new int[]{0,90},new int[]{-90,0},new int[]{-45},new int[]{45},new int[]{180},new int[]{-135},null,new int[]{1000}),h=n(3)==0?a:n(2)==0?null:new int[]{a==null?0:a[0]};s.append(Arrays.toString(KorLanes.one(n(3),a,h)));}KorLanes.end(index);
  for(int ty:TYPES)s.append(KorLanes.fits(ty,index)?1:0);say(s.append(KorLanes.through(index)).toString());}
 static void answer(Intent q)throws Exception{Intent i=new Intent("epp.tbt.MAPR");boolean same=n(8)>0;i.putExtra("id",same?q.getIntExtra("id",0):q.getIntExtra("id",0)+1922);
  int ty=one(0,0,13,13,13,17,18,32,43,44,45,46,42,47);i.putExtra("type",ty);i.putExtra("roads",n(12)==0?0x8000:n(0x8000)&(1|1<<11|1<<4|1<<10|1<<13));i.putExtra("dir",one(0,6,12,36,42,47,48,-1));
  i.putExtra("far",one(0,0,0,160,161,162,163));i.putExtra("big",one(0,0,-1,10114,19999,20000));i.putExtra("arrow",one(10115,65534,65535,0));
  i.putExtra("road",one(-1,0,1,5));i.putExtra("link",one(-1,0,1,3,5,7,14));i.putExtra("troad",one(-1,0,1,5));i.putExtra("tlink",one(-1,0,1,3,4,14));i.putExtra("kmh",one(-1,0,38,40,55,80,120,250,251));
  int nid=q.getIntExtra("nid",0),tid=q.getIntExtra("tid",0);i.putExtra("nid",nid);if(nid!=0){i.putExtra("ntype",one(0,13,13,17,18,43,44,45,46));i.putExtra("ndir",one(0,12,36));i.putExtra("nroads",one(0,16,2065));i.putExtra("nfar",one(0,0,161,82,85,91));i.putExtra("nroad",one(-1,0,1,5));i.putExtra("nlink",one(-1,0,5));}
  i.putExtra("tid",tid);if(tid!=0){i.putExtra("ttype",one(0,17,18,46));i.putExtra("tdir",one(0,12,36));i.putExtra("tfar",one(0,162,91,164));}
  BroadcastReceiver b=Context.all.get("epp.tbt.MAPR");if(b!=null){say("answer"+x(i));b.onReceive(c,i);}}
 static void drive(int no)throws Exception{r=new Random(7700+no);
  // the settings as a file, each read anew
  File f=new File(System.getProperty("eppdir"),"settings");f.getParentFile().mkdirs();String s="other=1\n";if(n(3)>0)s+="tbt_record=1\n";if(n(3)==0)s+="tbt_offset="+n(7)+"\n";if(n(4)==0)s+="tbt_angle="+n(2)+"\n";if(n(4)==0)s+="tbt_lane_words="+n(2)+"\n";if(n(3)==0)n(2);
  s+="tbt_offset=1\ntbt_record=0\n";java.nio.file.Files.write(f.toPath(),s.getBytes(StandardCharsets.UTF_8));say(s);
  set(KorSet.class,"shift",null);set(KorSet.class,"angle",null);set(KorTbt.class,"places",null);set(KorLanes.class,"wordsOn",null);say("angle "+KorSet.angle()+" shift "+KorSet.shift(100)+" "+KorSet.shift(5)+" "+KorSet.shift(0)+" ahead "+KorLanes.wordsOn());
  KorTbt.end(c);KorLanes.clear();SimClock.sleep(n(2)==0?1500:30000);if(n(2)==0)KorTbt.heading(n(50)-1);else set(KorTbt.class,"heading",-1);
  List<T> list=new ArrayList<>();int idx=n(3);for(int i=0;i<7;i++){list.add(turn(idx));idx+=1+n(3);}
  double m=list.get(0).dist,v=one(30,50,70,100)/3.6;int unit=one(2,2,2,0,1,3,4),lane=-1,quiet=0;double sum=0;for(T t:list)sum+=t.dist;Intent due=null;int wait=0;
  for(int up=0;up<260&&!list.isEmpty();up++){T t=list.get(0);long dt=one(400,900,1000,1000,1000,1100,2000);SimClock.sleep(dt);if(n(25)==0)v=one(0,20,40,60,90,130)/3.6;double go=v*dt/1000;m-=go;sum=Math.max(0,sum-go);
   if(m<-15&&list.size()>1){list.remove(0);t=list.get(0);m=Math.max(8,t.dist+m);if(n(3)==0)quiet=1+n(5);}
   else if(m<-15)break;
   if(n(30)==0&&m>25)for(T q:list)q.idx+=one(1,2,-1,3); // the list sent again under other numbers
   int rem=(int)Math.max(0,quiet>0?(n(2)==0?0:9):m);if(quiet>0)quiet--;if(rem>=1000)rem=(rem+50)/100*100;if(n(60)==0)rem+=70;
   if(n(12)==0)lanes(lane=n(70));boolean on=lane>=0&&n(5)>0;
   KorTbt.seen(rem,rem==0?(n(2)==0?null:""):rem+" m");KorTbt.between(t.dist);KorTbt.trip(n(6)==0?-1:(int)sum);KorLanes.now(on,lane,on&&n(4)==0?KorLanes.THROUGH:t.type);
   // the app's order (e/u.a): the road's name is asked for first, then the turn is told, and the name it gives goes out after that one
   String said=KorLanes.say(t.road);int[] a=KorTbt.turn(icon(t.type),t.idx,t.type,t.side,t.type==8||t.type==30?1:0,t.exit,rem,n(40)==0?5:1,t.desc,t.road,t.angles);String name=KorTbt.name!=null?said+">"+KorTbt.name:said;
   StringBuilder o=new StringBuilder();o.append(up).append(' ').append(t.idx).append('/').append(t.type).append(' ').append(rem).append(" -> ").append(Arrays.toString(a)).append(" far ").append(KorTbt.far).append(" fill ").append(KorTbt.fill).append(" busy ").append(KorTbt.busy).append(" [").append(name).append("] ").append(KorTbt.shown(rem,unit)).append(' ').append(KorTbt.compass()).append(' ').append(KorTbt.compassError());
   say(o.toString());KorTbt.none();for(int k=1;k<=2&&k<list.size();k++){T q=list.get(k);int h=KorTbt.ahead(k,icon(q.type),q.type,q.side,0,q.exit,q.dist,q.desc,q.road);if(h==0)break;}say("list "+Arrays.toString(KorTbt.more())+" "+KorTbt.third);
   asks.clear();KorTbt.send(c);KorTbt.junction(cl,on,lane);for(Intent i:asks)say("ask"+x(i));
   if(!asks.isEmpty()&&due==null&&n(3)>0){due=asks.get(asks.size()-1);wait=n(3);}
   if(due!=null&&wait--<=0){answer(due);due=null;}
   if(n(15)==0){Intent i=new Intent("x");i.putExtra("dir",n(52)-2);BroadcastReceiver b=Context.all.get("epp.tbt.DIR");if(b!=null)b.onReceive(c,i);say("heading "+KorTbt.heading);}
   if(n(9)==0){Intent i=new Intent("x");i.putExtra("lat",37.0+n(100)/1e4);i.putExtra("lon",127.0+n(100)/1e4);BroadcastReceiver b=Context.all.get("epp.tbt.POS");if(b!=null)b.onReceive(c,i);}
   if(n(150)==0){KorTbt.end(c);KorTbt.arrived(c,cl);SimClock.sleep(one(500,4000,11000));say("ended in between");}}
  KorTbt.end(c);KorTbt.arrived(c,cl);SimClock.sleep(12000);}
 public static void main(String[] z)throws Exception{StringBuilder sums=new StringBuilder();ByteArrayOutputStream log=new ByteArrayOutputStream();android.util.Log.out=new PrintStream(log,true,"UTF-8");
  try(Writer w=new OutputStreamWriter(new FileOutputStream("Gold.txt"),StandardCharsets.UTF_8)){
   for(int no=1;no<=120;no++){out=new StringBuilder();log.reset();drive(no);String s="== "+no+"\n"+out+new String(log.toByteArray(),StandardCharsets.UTF_8);w.write(s);
    StringBuilder h=new StringBuilder();for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)))h.append(String.format("%02x",b));
    sums.append(no).append(' ').append(s.split("\n").length).append(' ').append(h.substring(0,16)).append('\n');}}
  java.nio.file.Files.write(new File("Gold.sums").toPath(),sums.toString().getBytes(StandardCharsets.UTF_8));
  String want=new String(java.nio.file.Files.readAllBytes(new File(System.getProperty("gold")).toPath()),StandardCharsets.UTF_8);String[] a=sums.toString().split("\n"),b=want.split("\n");int bad=0;
  for(int i=0;i<Math.max(a.length,b.length);i++)if(i>=a.length||i>=b.length||!a[i].equals(b[i])){if(bad++<5)System.out.println("  WRONG drive "+(i<a.length?a[i]:"-")+", not "+(i<b.length?b[i]:"-"));}
  System.out.println(bad==0?"Gold ok, "+a.length+" drives as written down":"Gold: "+bad+" WRONG");System.exit(bad==0?0:1);}}
