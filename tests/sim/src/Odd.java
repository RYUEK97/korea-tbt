package epp;
import java.io.*;import java.lang.reflect.*;import java.util.*;import java.util.regex.*;
/** Approval 258: odd values in odd orders. Every function of ours the patched stock apps call (read from the built patches, so that a new one is in it by
 *  itself) gets numbers, texts and lists no phone should send. Nothing may be thrown back into the stock app, and the memory must not grow. The pictures are
 *  not looked at. One file for both sides: tests/sim/run.sh runs it for CarPlay and the car's navigation (on its own clock), tests/aa/t.sh for Android
 *  Auto. The same calls each time: a WRONG comes again.  usage: epp.Odd HKMC_xxx.delta... */
public final class Odd{static Random r;static int n(int k){return r.nextInt(k);}
 static final int ROUNDS=3000,CALLS=2000;static final long GROWS_KB=2048;
 static final int[] I={0,1,-1,2,3,5,8,13,22,23,49,50,64,66,70,71,99,112,180,-180,300,1000,1922,65535,65536,100000,Integer.MAX_VALUE,Integer.MIN_VALUE};
 static final float[] F={0,1,-1,Float.NaN,Float.POSITIVE_INFINITY,1e30f,90};
 static final String[] S={null,"","가나대로","다라지하차도 진입"," ","\0","A/B;C|D","\ud83d","300 m","1.2 km","좌회전","방면","경유지"};
 /** never null in the stock app: it has used the value itself, or looked, before the call */
 static final Set<String> GIVEN=new HashSet<String>(Arrays.asList("KorTurn.over","ArHud.subInfo","KorFork.dropped"));
 static final class Fn{Method m;String name;Class<?>[] t;}
 static Object context,cluster;static Method sleep;
 static int i(){return n(3)==0?I[n(I.length)]:n(3)==0?r.nextInt():n(400);}
 static String text(){if(n(60)==0){char[] c=new char[5000];Arrays.fill(c,'가');return new String(c);}return S[n(S.length)];}
 static Object arg(Class<?> t){if(t==int.class)return i();if(t==boolean.class)return n(2)==0;if(t==float.class)return F[n(F.length)];if(t==String.class)return text();
  if(t==int[].class){if(n(4)==0)return null;int[] a=new int[n(3)==0?n(40):n(4)];for(int k=0;k<a.length;k++)a[k]=i();return a;}
  if(t==double[].class){if(n(4)==0)return null;double[] a=new double[n(6)];for(int k=0;k<a.length;k++)a[k]=n(3)==0?Double.NaN:n(400);return a;}
  if(t==String[].class){if(n(4)==0)return null;String[] a=new String[n(6)];for(int k=0;k<a.length;k++)a[k]=text();return a;}
  if(t==byte[].class){if(n(6)==0)return null;byte[] b=new byte[n(3)==0?n(600):n(40)];r.nextBytes(b);return b;}
  if(t==android.content.Context.class)return n(8)==0?null:context;if(t==com.hkmc.cluster.NavigationCluster.class)return n(8)==0?null:cluster;return null;}
 /** what the stock code's changed lines call; not the calls inside our own classes (N blocks) */
 static Set<String> calls(String file)throws IOException{Set<String> s=new TreeSet<String>();BufferedReader b=new BufferedReader(new InputStreamReader(new FileInputStream(file),"UTF-8"));
  Pattern own=Pattern.compile("N L\\S+; \\S+ (\\d+)"),call=Pattern.compile("invoke-static.*Lepp/(\\w+);->(\\w+)\\(");
  try{for(String l;(l=b.readLine())!=null;){Matcher m=own.matcher(l);if(m.matches()){for(int k=Integer.parseInt(m.group(1));k>0;k--)b.readLine();continue;}m=call.matcher(l);if(m.find())s.add(m.group(1)+"."+m.group(2));}}finally{b.close();}return s;}
 static long kb(){for(int k=0;k<3;k++)System.gc();Runtime t=Runtime.getRuntime();return (t.totalMemory()-t.freeMemory())/1024;}
 public static void main(String[] z)throws Exception{PrintStream o=System.out;int wrong=0;
  // what the stand-ins print would be millions of lines
  System.setOut(new PrintStream(new OutputStream(){@Override public void write(int b){}@Override public void write(byte[] b,int f,int l){}}));
  try{android.util.Log.class.getField("out").set(null,System.out);}catch(NoSuchFieldException e){/* that stand-in prints to System.out */}
  try{sleep=Class.forName("epp.SimClock").getMethod("sleep",long.class);}catch(ClassNotFoundException e){/* the clock as it is */}
  context=new android.content.Context(){@Override public void sendBroadcast(android.content.Intent i){}};cluster=new com.hkmc.cluster.NavigationCluster();
  List<Fn> fs=new ArrayList<Fn>();Set<String> names=new TreeSet<String>();for(String f:z)names.addAll(calls(f));
  for(String s:names){if(s.startsWith("Gate."))continue; // two settings, read once
   int k=0;String[] p=s.split("\\.");for(Method m:Class.forName("epp."+p[0]).getDeclaredMethods())if(m.getName().equals(p[1])&&Modifier.isPublic(m.getModifiers())){m.setAccessible(true);Fn f=new Fn();f.m=m;f.name=s;f.t=m.getParameterTypes();fs.add(f);k++;}
   if(k==0){o.println(" WRONG not found: "+s);wrong++;}}
  if(fs.size()<10){o.println(" WRONG only "+fs.size()+" functions found");wrong++;}
  Map<String,Integer> thrown=new TreeMap<String,Integer>();long before=0;
  for(int no=1;no<=ROUNDS&&!fs.isEmpty();no++){r=new Random(no);
   for(int k=0;k<CALLS;k++){Fn f=fs.get(n(fs.size()));Object[] a=new Object[f.t.length];for(int q=0;q<a.length;q++)do a[q]=arg(f.t[q]);while(a[q]==null&&GIVEN.contains(f.name));
    if(sleep!=null&&n(3)==0)sleep.invoke(null,(long)new int[]{100,400,1000,3000,20000}[n(5)]);
    try{f.m.invoke(null,a);}catch(InvocationTargetException e){Throwable x=e.getCause();StackTraceElement[] s=x.getStackTrace();String w=f.name+" threw "+x.getClass().getSimpleName()+(s.length>0?" at "+s[0]:"");Integer c=thrown.get(w);thrown.put(w,c==null?1:c+1);}}
   // what the stand-in for the app's own context keeps of the broadcasts sent through it (KorTbt.ready)
   try{((List<?>)android.content.Context.class.getField("sent").get(null)).clear();}catch(NoSuchFieldException e){/* that stand-in keeps none */}
   if(no==ROUNDS/10)before=kb();}
  long grown=kb()-before;for(Map.Entry<String,Integer> e:thrown.entrySet()){o.println(" WRONG "+e.getKey()+", "+e.getValue()+" times");wrong++;}
  if(grown>GROWS_KB){o.println(" WRONG the memory grew by "+grown+" KB");wrong++;}
  o.println(wrong==0?"Odd ok, "+fs.size()+" functions, "+ROUNDS*CALLS+" calls":"Odd: "+wrong+" WRONG");System.exit(wrong==0?0:1);}}
