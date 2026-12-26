import com.mnsoft.navi.NativeCall;import android.content.*;
public class S{static void car(int sp,int bar){int[] w=new int[22];w[0]=sp;w[19]=bar;System.out.println("CAR speed "+sp+" bar "+bar);NativeCall.sendClusterData(1,w,null,null,null);}
static void ph(int bar,int tg){System.out.println("PHONE bar "+bar);Context.r.onReceive(null,new Intent("x").putExtra("bar",bar).putExtra("tg",tg));}
public static void main(String[] a){car(0,0);car(60,20);NativeCall.guiding=true;NativeCall.sendClusterData(0,new int[8],null,null,null);ph(50,0);ph(50,0);car(80,0);ph(40,0);ph(70,1);ph(0,0);ph(90,0);ph(-1,0);ph(30,0);NativeCall.guiding=false;System.out.println("PHONE gone");NativeCall.sendClusterData(0,new int[8],null,null,null);car(80,10);
 // the heading: display 8 passes it on when it changes, and when asked; 1.6.5 (D1): display 2 (off the route, to the route's end) does not
 Context.sent.clear();int[] w=new int[8];w[0]=8;w[2]=15;NativeCall.sendClusterData(0,w,null,null,null);NativeCall.sendClusterData(0,w,null,null,null);w[0]=2;w[2]=18;NativeCall.sendClusterData(0,w,null,null,null);w[0]=3;w[2]=21;NativeCall.sendClusterData(0,w,null,null,null);w[0]=8;w[2]=60;NativeCall.sendClusterData(0,w,null,null,null);
 Context.all.get("epp.tbt.DIRQ").onReceive(null,new Intent("epp.tbt.DIRQ"));
 StringBuilder d=new StringBuilder();for(Intent i:Context.sent)if("epp.tbt.DIR".equals(i.action))d.append(i.getIntExtra("dir",-1)).append(' ');System.out.println("HEADING "+d);
 if(!d.toString().equals("15 15 "))throw new RuntimeException("heading "+d);}}