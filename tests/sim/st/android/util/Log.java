package android.util;
public class Log{public static java.io.PrintStream out=System.getProperty("log")==null?null:System.out;public static String now="";
 public static int i(String t,String m){if(out!=null)out.println("   "+now+" "+t+" "+m);return 0;}public static int w(String t,String m){return i(t,m);}public static int d(String t,String m){return 0;}public static int e(String t,String m){return i(t,m);}
 public static int w(String t,String m,Throwable e){return i(t,m+" "+e);}}
