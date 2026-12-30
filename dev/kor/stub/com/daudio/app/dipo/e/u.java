package com.daudio.app.dipo.e;
/** test stand-in for the CarPlay app's turn-by-turn class: redraw is the method this package adds to it (1.0.99, approval 303) */
public class u{public static java.util.List<Integer> redrawn=new java.util.ArrayList<Integer>();public static void redraw(int index){redrawn.add(index);}
 /** 1.1.0 (approval 310): search too: a test gives the cluster, and whether the car's own navigation guides */
 public static com.hkmc.cluster.NavigationCluster cluster;public static boolean own;public static void search(){if(cluster!=null)epp.KorTbt.searching(null,cluster,own);}}
