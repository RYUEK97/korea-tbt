package com.hkmc.cluster;import java.util.*;
/** Fin16's cluster: as tests/sim/st, and every call of the arrival flag kept in calls (numbers only) */
public class NavigationCluster{public static List<String> calls=new ArrayList<>();public static class CrossroadName{public String name;}
 public void responseNaviAliveStatus(boolean b){calls.add("alive "+b);}public void updateOperationStatus(int s){calls.add("op "+s);}
 public void updateCluDataNew_14(int a,int b,int c,int d,int e){}
 public void updateTBTInfo(int a,int b,float c,float d,int e,int f,int g,int h,int i){calls.add("tbt "+a);}
 public void updateTPTurnListNew(byte[] b){calls.add("list "+(b.length>2?b[2]&255:0));}public void updateTPCrossroadName(CrossroadName n){calls.add("name");}}
