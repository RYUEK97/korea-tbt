package com.broadcom.bt.hfdevice.hfbtcm;import android.bluetooth.BluetoothDevice;
/** test stand-in: the links that are open (spp), the phones with calls and music, what was asked (did); bound false: not bound to the
 *  Bluetooth app yet, nothing is answered or done */
public class HfDeviceBTCMManager{public interface BTCMServiceListener{void onBTCMServiceConnected();void onBTCMServiceDisconnected();}
 public static HfDeviceBTCMManager one=new HfDeviceBTCMManager();public static boolean bound=true;public static BTCMServiceListener listener;
 public java.util.Set<String> spp=new java.util.HashSet<String>();public BluetoothDevice hfp,a1,a2;public java.util.List<String> did=new java.util.ArrayList<String>();
 public static HfDeviceBTCMManager getLocalBTCMService(android.content.Context c,BTCMServiceListener l){listener=l;return one;}
 public boolean IbtcmSppConnect(String s){if(!bound)return false;did.add("open "+s);spp.add(s);return true;}public boolean IbtcmSppDisconnect(String s){if(!bound)return false;did.add("close "+s);spp.remove(s);return true;}
 public boolean IbtcmIsSppConnectedDevice(String s){return bound&&spp.contains(s);}public BluetoothDevice IbtcmGetHfpConnectedDevice(){return bound?hfp:null;}
 public BluetoothDevice IbtcmGetA2dpConnectedDevice1(){return bound?a1:null;}public BluetoothDevice IbtcmGetA2dpConnectedDevice2(){return bound?a2:null;}}
