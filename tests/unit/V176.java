package epp;import android.os.Handler;import com.broadcom.bt.hfdevice.hfbtcm.HfDeviceBTCMManager;import java.io.*;
/** 1.7.7.1: approval 92 (the song) is out by approval 93, its checks with it. 1.7.6, approvals 91 and 92: epp/KorOne alone, with the build's stand-ins (kor/stub): the song asked when a wireless session starts and
 *  when the wireless link comes up under one; the registration file; the guard's first steps. Addresses are made up. */
public class V176{static int bad;static final String MINE="AA:00:00:00:00:01",OTH="BB:00:00:00:00:02";
 static void ck(String w,boolean ok,String g){System.out.println((ok?"  ok    ":"  WRONG ")+w+"  ["+g+"]");if(!ok)bad++;}
 static void put(String f,String t)throws IOException{FileOutputStream o=new FileOutputStream(f);o.write(t.getBytes("UTF-8"));o.close();}
 static void later(){java.util.List<Runnable> l=new java.util.ArrayList<Runnable>(Handler.later);Handler.later.clear();for(Runnable r:l)r.run();}
 public static void main(String[] a)throws Exception{
  File d=File.createTempFile("v176","");d.delete();d.mkdirs();String own=d+"/own",set=d+"/set";
  KorOneStore.own=own;KorOneStore.set=set;android.content.Context.dir=new File(d,"app");android.content.Context.service=new android.phoneprojection.PPManager();
  com.daudio.app.dipo.e.b b=new com.daudio.app.dipo.e.b();HfDeviceBTCMManager bt=HfDeviceBTCMManager.one;
  // ---- 92 is out since 1.7.7.1 (approval 93): nothing is asked of the app's iAP2 object any more
  b.started=true;KorOne.connected(b,5,MINE);ck("a wireless link up under a session: nothing asked, nothing planned",b.asked==0&&Handler.later.isEmpty(),b.asked+" "+Handler.later.size());KorOne.disconnected(5);
  KorOne.connected(null,5,null);ck("nothing given: nothing thrown",true,"");
  // ---- 91: the file of the phone that has the link, for the page
  android.bluetooth.BluetoothAdapter.names.put(MINE,"my\nphone");b.started=false;
  KorOne.connected(b,5,MINE);String[] n=KorOneStore.lines(new File(d,"app/tbt-now"));
  ck("written for the page: boot id, pid, address, name on one line",n[1].equals("4242")&&n[2].equals(MINE)&&n[3].equals("my phone")&&n[0].length()>0,n[1]+" "+n[3]);
  KorOne.disconnected(5);ck("the link down: the file is gone",!new File(d,"app/tbt-now").exists(),"");
  // 1.7.7 (approval 94): the wireless link alone writes and clears the file
  KorOne.connected(b,5,MINE);KorOne.connected(b,3,MINE);ck("another kind of link up while the wireless one stands: the phone stays told (1.7.6: cleared)",KorOneStore.lines(new File(d,"app/tbt-now"))[2].equals(MINE),"");
  KorOne.disconnected(3);ck("another kind of link down: the phone stays told (1.7.6: cleared)",new File(d,"app/tbt-now").exists(),"");
  KorOne.connected(b,3,OTH);ck("another phone's link of another kind: the file is not that phone's",KorOneStore.lines(new File(d,"app/tbt-now"))[2].equals(MINE),"");
  KorOne.disconnected(5);ck("the wireless link down: the file is gone",!new File(d,"app/tbt-now").exists(),"");
  KorOne.connected(b,3,MINE);ck("a link of another kind alone: no phone told",!new File(d,"app/tbt-now").exists(),"");
  // ---- 91: the registration
  ck("no file: every phone may",KorOneStore.own().isEmpty()&&!KorOne.guard(5,OTH)&&bt.did.isEmpty(),bt.did.toString());
  put(own,"garbage\n");ck("a file that is no address: every phone may",KorOneStore.own().isEmpty(),"");
  put(own,MINE+"\nmy phone\n");ck("278 registered, no settings file: every phone may",KorOneStore.own().isEmpty()&&!KorOne.guard(5,OTH),"");
  put(set,"tbt=1\n");ck("278 no line: every phone may",KorOneStore.own().isEmpty(),"");
  put(set,"tbt=1\ntbt_one=1\n");ck("registered",KorOneStore.own().equals(MINE),KorOneStore.own());
  put(set,"tbt=1\ntbt_one=0\n");ck("the switch off: every phone may",KorOneStore.own().isEmpty()&&!KorOne.guard(5,OTH),"");
  put(set,"tbt=1\ntbt_one=1\n");ck("the switch on again",KorOneStore.own().equals(MINE),"");
  // ---- 1.8.2, approval 124: 5 minutes after a launch from the Manager every phone may; the registration stays
  KorOneStore.boot=d+"/boot";KorOneStore.all=d+"/all";KorOneStore.up=d+"/up";put(d+"/boot","boot-a\n");put(d+"/up","1000.52 3000.10\n");
  put(d+"/all","boot-a\n1300\n");ck("124 launched just now: every phone may, nothing closed",KorOneStore.own().isEmpty()&&!KorOne.guard(5,OTH)&&bt.did.isEmpty(),bt.did.toString());
  put(d+"/up","1299.99 1\n");ck("124 to the end of the 5 minutes",KorOneStore.own().isEmpty(),"");put(d+"/up","1300.00 1\n");ck("124 then the registered phone alone again",KorOneStore.own().equals(MINE),KorOneStore.own());
  put(d+"/up","1000.52 1\n");put(d+"/all","boot-b\n1300\n");ck("124 written before this start of the car: does not count",KorOneStore.own().equals(MINE),"");
  for(String x:new String[]{"boot-a\n1301\n","boot-a\nx\n","boot-a\n","","\n1300\n","boot-a\n99999999999999999999\n"}){put(d+"/all",x);ck("124 a file that is not one: does not count",KorOneStore.own().equals(MINE),x.replace('\n','|'));}
  put(d+"/boot","\n");put(d+"/all","\n1300\n");ck("124 the start of the car not known: does not count",KorOneStore.own().equals(MINE),"");put(d+"/boot","boot-a\n");new File(d,"all").delete();
  // ---- 91: the guard
  bt.spp.add(MINE);ck("the registered phone's link: left alone",!KorOne.guard(5,MINE)&&bt.did.isEmpty(),bt.did.toString());
  bt.spp.add(OTH);bt.hfp=new android.bluetooth.BluetoothDevice(MINE,"x");b.started=true;int q=b.asked;Handler.later.clear();
  KorOne.connected(b,5,OTH);ck("another phone's link: closed, that link alone; the song is not asked on it",bt.did.toString().equals("[close "+OTH+"]")&&b.asked==q&&Handler.later.size()==1&&Handler.later.get(0) instanceof KorOneGuard,bt.did+" "+Handler.later.size());
  ((android.phoneprojection.PPManager)android.content.Context.service).cp=OTH;later();
  ck("then the own link is closed to be opened anew, the car's remembered CarPlay phone set right",bt.did.toString().equals("[close "+OTH+", close "+MINE+"]")&&((android.phoneprojection.PPManager)android.content.Context.service).cp.equals(MINE),bt.did.toString());
  later();ck("... and opened",bt.did.toString().endsWith("open "+MINE+"]")&&Handler.later.isEmpty(),bt.did.toString());
  bt.did.clear();bt.spp.add(OTH);KorOne.connected(b,5,OTH);later();later();later();bt.spp.add(OTH);KorOne.connected(b,5,OTH);later();later();later();bt.spp.add(OTH);int c=0;for(String s:bt.did)if(s.equals("close "+OTH))c++;
  boolean third=KorOne.guard(5,OTH);ck("three times an ignition, then the other phone is left alone",c==2&&!third&&KorOne.g.cuts==3,c+" "+third+" "+KorOne.g.cuts);
  bt.did.clear();KorOne.g.cuts=0;bt.hfp=null;bt.spp.remove(MINE);bt.spp.add(OTH);KorOne.connected(b,5,OTH);later();
  ck("the registered phone is not in the car: the other's link closed, nothing opened",bt.did.toString().equals("[close "+OTH+"]")&&Handler.later.isEmpty(),bt.did.toString());
  // ---- 91: the Bluetooth manager binds after it is asked for (a new ignition: nothing bound, the other phone's link is the first)
  KorOne.bt=null;KorOne.g=null;KorOne.ready=false;HfDeviceBTCMManager.bound=false;bt.did.clear();Handler.later.clear();bt.spp.clear();bt.spp.add(OTH);bt.spp.add(MINE);bt.hfp=new android.bluetooth.BluetoothDevice(MINE,"x");q=b.asked;
  KorOne.connected(b,5,OTH);later();later();ck("not bound yet: nothing closed, nothing counted, the link waits; the song is not asked on it",bt.did.isEmpty()&&KorOne.g.cuts==0&&Handler.later.size()==1&&b.asked==q,bt.did+" "+Handler.later.size());
  HfDeviceBTCMManager.bound=true;later();ck("bound (it tells the link is open): the other phone's link is closed then",bt.did.toString().equals("[close "+OTH+"]")&&KorOne.g.cuts==1&&KorOne.ready,bt.did.toString());
  later();later();ck("... and the own link closed and opened as before",bt.did.toString().equals("[close "+OTH+", close "+MINE+", open "+MINE+"]"),bt.did.toString());
  KorOne.bt=null;KorOne.g=null;KorOne.ready=false;HfDeviceBTCMManager.bound=false;bt.did.clear();Handler.later.clear();bt.spp.add(OTH);
  KorOne.connected(b,5,OTH);KorOne.disconnected(5);bt.spp.remove(OTH);HfDeviceBTCMManager.bound=true;HfDeviceBTCMManager.listener.onBTCMServiceConnected();later();later();
  ck("the link went down by itself while waiting: nothing done",bt.did.isEmpty()&&Handler.later.isEmpty(),bt.did+" "+Handler.later.size());
  KorOne.bt=null;KorOne.g=null;KorOne.ready=false;HfDeviceBTCMManager.bound=false;bt.spp.add(OTH);KorOne.connected(b,5,OTH);for(int i=0;i<30;i++)later();
  ck("never bound: given up after 10 s, nothing done",bt.did.isEmpty()&&Handler.later.isEmpty(),bt.did+" "+Handler.later.size());
  HfDeviceBTCMManager.bound=true;KorOne.connected(b,5,MINE);ck("the own phone's link while not known to be bound: no wait",Handler.later.isEmpty()||!(Handler.later.get(0) instanceof KorOne),""+Handler.later.size());
  System.out.println(bad==0?"V176 ok":"V176 WRONG "+bad);System.exit(bad==0?0:1);}}
