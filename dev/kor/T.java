package epp;
public class T { public static boolean log;
 static String go(int icon,int idx,int ty,int j,int ex,int rem,String d,String r,long t){int[] x=KorTbt.turn(icon,idx,ty,0,j,ex,rem,1,d,r,null,t);return rem+"m -> "+x[0]+" streets "+x[1]+" dir "+x[2]*7.5+" bar "+x[3]+" | hud "+KorTbt.far+" name "+KorTbt.name;}
 public static void main(String[] a){KorTbt.seen(1000,"1.0km");
  System.out.println("exit right 23:");for(int m:new int[]{2000,1100,1000,395,60})System.out.println(" "+go(164,1,23,0,0,m,"","보람",m));
  System.out.println("right turn 2, stale first value:");System.out.println(" "+go(67,2,2,0,90,60,"","하늘IC(서울)",10000));for(int m:new int[]{138,126,20})System.out.println(" "+go(67,2,2,0,90,m,"","하늘IC(서울)",11000+m));
  System.out.println("underpass keep left / straight / right / beside:");
  System.out.println(" "+go(71,3,13,0,0,300,"","누리지하차도",20000));System.out.println(" "+go(65,4,3,0,0,290,"지하차도 진입","",21000));System.out.println(" "+go(66,5,14,0,0,280,"","누리지하차도",22000));System.out.println(" "+go(71,6,13,0,0,270,"지하차도 옆길","",23000));
  System.out.println("toll / roundabout 270:");System.out.println(" "+go(65,7,5,0,0,900,"","서울톨게이트",24000));System.out.println(" "+go(105,8,30,1,-90,200,"","",25000));
  String[][] f={{"13","누리지하차도"},{"1","지하차도 진입"},{"2","지하차도 진입"},{"14","누리지하차도"},{"13","지하차도 옆길"},{"14","지하차도 옆길"},{"3","지하차도 진입"},{"1","누리지하차도"},{"2","누리지하차도"},{"14","고가차도 옆길"},{"13","고가차도 옆길"},{"3","고가차도 진입"},{"2","고가차도 진입"},{"13","지하차도 진입 금지"}};
  System.out.println("facilities (near / far):");int fi=500;for(String[] x:f){fi++;int[] r=KorTbt.turn(65,fi,Integer.parseInt(x[0]),0,0,0,200+fi%2,1,x[1],"",null,90000+fi*5000L);System.out.println(" type "+x[0]+" "+x[1]+" -> "+r[0]+"@"+r[2]*7.5+" / "+KorTbt.far);}
  System.out.println("side streets 90,180,-90 at a right turn:");System.out.println(" "+Integer.toBinaryString(KorTbt.turn(67,700,2,0,0,90,210,1,"","r",new int[]{-90,0,180},9000000L)[1]));
  System.out.println("search 3/5: "+KorTbt.turn(67,701,2,0,0,90,200,3,"","r",null,9100000L)[0]+" "+KorTbt.turn(67,701,2,0,0,90,200,5,"","r",null,9100001L)[0]);
  System.out.println("toll, then a fee in place of the name:");for(String q:new String[]{"서울TG","2,200원","서울TG"})System.out.println(" "+q+" "+KorTbt.turn(65,702,5,0,0,0,600,1,"",q,null,9200000L)[0]);
  System.out.println("distance jumps to the next turn's first:");for(int m:new int[]{40,12,900,880,300})System.out.println(" "+m+" -> "+KorTbt.turn(67,703,2,0,0,90,m,1,"","r",null,9300000L)[3]);
 // all inputs: no throw, ranges valid
  int n=0,near=0;for(int ty=0;ty<60;ty++)for(int s=0;s<2;s++)for(int j=0;j<2;j++)for(int e=-360;e<=360;e+=3)for(int m:new int[]{0,1,35,349,351,1049,3000}){int[] x=KorTbt.turn(65,n,ty,s,j,e,m,1,"","",n%3==0?new int[]{-90,90,180}:null,n*5000L);n++;if(x[3]>0)near++;if(x[1]<0||x[1]>65535||x[2]<0||x[2]>48||x[3]<0||x[3]>100||x[0]<=0)throw new Error(ty+" "+e+" "+java.util.Arrays.toString(x));}
  System.out.println(n+" inputs ok, near "+near);
 }}
