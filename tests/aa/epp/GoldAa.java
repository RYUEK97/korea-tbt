package epp;
import com.hkmc.cluster.NavigationCluster;import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;
/** 0.3.0, approval 208: as tests/sim/src/Gold.java, for Android Auto: long made-up drives through epp/KorTurn with epp/KorMap's answers, compared with
 *  tests/aa/gold.txt by a check sum a drive. The whole text: GoldAa.txt in the work folder. After a change that is meant: copy GoldAa.sums there. */
public final class GoldAa{static StringBuilder out;static Random r;
 static NavigationCluster cl=new NavigationCluster(){@Override public void updateCluDataNew_14(int a,int b,int c,int d,int e){say("big "+a+" "+b+" "+c+" "+d+" "+e);}
  @Override public void updateTBTInfo(int a,int b,float c,float d,int e,int f,int g,int h,int i){say("tbt "+a+" "+b+" "+c+" "+d+" "+e+" "+f+" "+g+" "+h+" "+i);}
  @Override public void updateTBTSubInfo2C(int a,int b,int c,int d,int e,int f,int g,int h,int i){say("sub "+a+" "+b+" "+c+" "+d+" "+e+" "+f+" "+g+" "+h+" "+i);}
  @Override public void updateTPTurnListNew(byte[] b){StringBuilder s=new StringBuilder("list");for(byte x:b)s.append(' ').append(x&255);say(s.toString());}};
 static void say(String s){out.append(s).append('\n');}
 static int n(int k){return r.nextInt(k);}
 static <T> T one(T... a){return a[n(a.length)];}
 static final String[] ROADS={"가나대로","다라로","마바사거리","가나지하차도 진입","다라고가차도 옆길","사아IC","자차 방면","좌회전","가나요금소","다온휴게소","경유지",""};
 static final int[] TYPES={1,2,1,2,13,14,13,14,3,5,4,20,21,22,23,23,49,50,8,30,12};
 static final class T{int idx,type,exit,dist;String road,desc;int[] angles;}
 static T turn(int idx){T t=new T();t.idx=idx;t.type=TYPES[n(TYPES.length)];t.exit=n(3)==0?n(360)-180:0;t.dist=one(60,150,300,450,700,1200,2500,3800);t.road=ROADS[n(ROADS.length)];t.desc=t.type==12?"경유지":n(4)==0?"지하차도 진입":"";t.angles=n(5)==0?new int[]{0,90,-90}:null;return t;}
 /** the map: an answer as epp/KorNavi gives it, now and then none, a broken one or one for another turn */
 static String map(String l){say("ask "+l);if(n(8)==0||l.equals("9"))return null;String[] f=l.split(" ");if(n(40)==0)return "2 "+f[1]+" 0 0";
  String s="2 "+(n(12)==0?"1":f[1])+one(" 0 0 0 0"," 0 13 2065 12"," 0 13 16 36"," 91 46 0 36"," 84 46 0 12"," 88 44 0 36"," 164 17 0 12"," 165 18 0 36"," 161 0 0 0")+one(" 0 0"," 10114 10115")+one(" -1 -1"," 0 0"," 1 0"," 1 4"," 5 0"," 0 5");
  s+=f[12].equals("0")?" 0 0 0 0 0 0":one(" 0 0 0 0 0 0"," 0 13 2065 12 0 0"," 91 46 0 36 0 0"," 164 17 0 12 10193 10194"," 161 0 0 0 0 0");say("map "+s);return s;}
 /** late: an answer comes some updates after its question */
 static java.lang.reflect.Field field(String f)throws Exception{java.lang.reflect.Field x=KorMap.class.getDeclaredField(f);x.setAccessible(true);return x;}
 static void set(String f,Object v)throws Exception{field(f).set(null,v);}static Object get(String f)throws Exception{return field(f).get(null);}static boolean busy()throws Exception{return (Boolean)get("running");}
 static void work()throws Exception{java.lang.reflect.Method m=KorMap.class.getDeclaredMethod("work");m.setAccessible(true);m.invoke(null);}
 static void drive(int no,long now)throws Exception{boolean late=no%2==0;if(busy())work();r=new Random(8800+no);KorTurn.lower();KorTurn.end(now);now+=n(2)==0?1500:60000;boolean miles=n(4)==0;KorMap.test=new KorMap.Link(){public String send(String l){return map(l);}};
  List<T> list=new ArrayList<>();int idx=n(3);for(int i=0;i<7;i++){list.add(turn(idx));idx+=1+n(3);}
  double m=list.get(0).dist,v=one(30,50,70,100)/3.6;int quiet=0;double sum=0;for(T t:list)sum+=t.dist;
  for(int up=0;up<260;up++){T t=list.get(0);long dt=one(400,900,1000,1000,1000,1100,2000);now+=dt;if(n(25)==0)v=one(0,20,40,60,90,130)/3.6;double go=v*dt/1000;m-=go;sum=Math.max(0,sum-go);
   if(m<-15&&list.size()>1){list.remove(0);t=list.get(0);m=Math.max(8,t.dist+m);if(n(3)==0)quiet=1+n(5);}else if(m<-15)break;
   if(n(30)==0&&m>25)for(T q:list)q.idx+=one(1,2,-1,3);
   int rem=(int)Math.max(0,quiet>0?(n(2)==0?0:9):m);if(quiet>0)quiet--;if(rem>=1000)rem=(rem+50)/100*100;if(n(60)==0)rem+=70;
   int state=n(50)==0?KorTurn.REROUTING_AA:1;String name=KorTurn.name(t.road);KorTurn.route(state,n(6)==0?-1:(int)sum,rem,rem==0?"":rem+" m");
   say(up+" "+t.idx+"/"+t.type+" "+rem+" state "+state+" ["+name+"]");
   if(state==1)for(int k=0;k<3&&k<list.size();k++){T q=list.get(k);KorTurn.row(k,q.idx,q.type,0,q.type==8||q.type==30?1:0,q.exit,q.exit!=0,k==0?0:n(9)==0?KorTurn.APART:q.dist,q.desc,q.road,q.angles);}
   if(late&&!busy()){set("running",true);KorTurn.show(cl,0,miles,now);if(get("line")==null&&!(Boolean)get("bye"))set("running",false);}
   else{KorTurn.show(cl,0,miles,now);if(busy()&&n(3)==0)work();}
   if(n(150)==0){KorTurn.end(now);KorTurn.over(cl,now);now+=one(500,4000,11000);say("ended in between");}}
  KorTurn.route(2,0,0,"");KorTurn.show(cl,0,miles,now+=1000);KorTurn.end(now);KorTurn.over(cl,now);KorTurn.again(cl);}
 public static void main(String[] a)throws Exception{File dir=new File(a[0]),gold=new File(a[1]);StringBuilder sums=new StringBuilder();long now=1000000;KorSet.shift=0;
  try(Writer w=new OutputStreamWriter(new FileOutputStream(new File(dir,"GoldAa.txt")),StandardCharsets.UTF_8)){
   for(int no=1;no<=120;no++){out=new StringBuilder();drive(no,now);now+=10000000L;String s="== "+no+"\n"+out;w.write(s);StringBuilder h=new StringBuilder();for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)))h.append(String.format("%02x",b));
    sums.append(no).append(' ').append(s.split("\n").length).append(' ').append(h.substring(0,16)).append('\n');}}
  java.nio.file.Files.write(new File(dir,"GoldAa.sums").toPath(),sums.toString().getBytes(StandardCharsets.UTF_8));
  String[] x=sums.toString().split("\n"),y=new String(java.nio.file.Files.readAllBytes(gold.toPath()),StandardCharsets.UTF_8).split("\n");int bad=0;
  for(int i=0;i<Math.max(x.length,y.length);i++)if(i>=x.length||i>=y.length||!x[i].equals(y[i])){if(bad++<5)System.out.println("FAIL drive "+(i<x.length?x[i]:"-")+", not "+(i<y.length?y[i]:"-"));}
  System.out.println(x.length+" drives, "+bad+" not as written down");System.exit(bad==0?0:1);}}
