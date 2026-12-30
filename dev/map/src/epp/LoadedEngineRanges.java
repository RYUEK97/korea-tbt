// From HMG_Phone_Projection_TBT 1.0.12 (ch0iiih, https://github.com/ch0iiih/HMG_Phone_Projection_TBT, AGPL-3.0).
package epp;
import java.io.*;
import java.util.*;
/** Executable mappings belonging to the exact engine file verified by SHA-256. */
final class LoadedEngineRanges {
 static long[] read(String path)throws IOException {
  try(BufferedReader in=new BufferedReader(new FileReader("/proc/self/maps"))) {return parse(in,path);}
 }
 static long[] parse(BufferedReader in,String path)throws IOException {
  ArrayList<Long> values=new ArrayList<Long>();String line;
  while((line=in.readLine())!=null) {
   // 1.1.1 (approval 330): only the engine's own lines are taken apart. A lookup took 0.3 to 0.6 s on the K7 and the testers' cars, also where the
   // map gave no road, and a whole walk along the roads 6 ms: most of it was very likely this, for each of the app's thousands of lines
   if(!line.trim().endsWith(path))continue;
   String[] f=line.trim().split("\\s+",6);
   if(f.length!=6 || !f[5].equals(path) || f[1].length()!=4 || f[1].charAt(2)!='x')continue;
   String[] range=f[0].split("-");
   try {
    if(range.length!=2)throw new NumberFormatException();
    long a=Long.parseLong(range[0],16),b=Long.parseLong(range[1],16);
    if(a<=0 || b<=a || b>0x100000000L || values.size()>=32)throw new NumberFormatException();
    values.add(a);values.add(b);
   }catch(NumberFormatException e){throw new IOException("invalid engine mapping",e);}
  }
  long[] result=new long[values.size()];for(int i=0;i<result.length;i++)result[i]=values.get(i);return result;
 }
}
