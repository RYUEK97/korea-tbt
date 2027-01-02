// From HMG_Phone_Projection_TBT 1.0.12 (ch0iiih, https://github.com/ch0iiih/HMG_Phone_Projection_TBT, AGPL-3.0).
// Changed for this package: what nothing here calls is taken out, and so is the bar (epp/KorTbt works it out as the K7 does).
package epp;
// 1.7.7 (approval 99, K7 package): a node seen once is remembered REMEMBER_MS over lookups that miss it (the phone's distance moves about
// once a second and the car goes on between, so at the edge of the tolerance "found, not found" alternate: K7, the road
// beside an overpass, four finds with three misses between, the picture after 10.3 s). Only the same node (its coordinates are in its
// key) is confirmed so; another node begins anew as before, and so does another turn or route (clear()). A confirmed one is held as before.
/** A confirmed physical target survives transient lookup failures, never a route change. */
final class MapJunctionDisplay {
 static final long REMEMBER_MS=3000;
 private String token,node;
 private float[] accepted;
 private long candidateAt,candidateSeen,lastAccepted;
 private boolean missed;
 /** the node now confirmed was not found in a lookup between its first two finds (for the record) */
 boolean over;
 /** the node being confirmed or held, or null */
 String node(){return node;}
 /** 1.1.3 (approval 347): the node confirmed for this turn, or null */
 String confirmed(String turn){return accepted!=null&&turn.equals(token)?node:null;}
 /** a node seen, not yet confirmed, and still remembered at this time */
 boolean remembers(long now){return accepted==null&&node!=null&&now>=candidateSeen&&now-candidateSeen<=REMEMBER_MS;}
 private float lastDistance,minDistance;
 String state="none";
 // 1.0.99 (approval 299, this package): a walk that could not read on (StockMapLookahead.unread; partial here) gives the nearest junction of
 // the part it read, and the right one may lie just beyond (two junctions 12 to 25 m apart, the road between them not readable at first:
 // the first was confirmed and held to the turn's end, also after later walks had read on and found the second). A node confirmed by such
 // walks alone is provisional: a walk that read to its end and finds the same node makes it certain; one that finds another node, twice the
 // same one with no third between, puts that one in its place (replaced, for the record). A certain node is held as before.
 // 1.2.0 (approval 361): the same for a junction picked where the way parts (StockMapLookahead.branches; branch here): which way fits can turn over
 // from one lookup to the next (K7: the wrong one stood for 26 s, the right one found all the while). It is drawn at once as before, is provisional
 // however often it is found, and another one, also of such a walk, takes its place after two finds without the old one between.
 private boolean full,provisional;
 private String other;
 private int otherSeen;
 /** the confirmed node took the place of a provisional one in this lookup (for the record) */
 boolean replaced;
 /** a node is confirmed, but only by walks that could not read on */
 boolean provisional(){return accepted!=null&&provisional;}
 // 1.3.2 beta (approvals 396, 397) (sure): the node that the phone's road name or its next guidance speaks for takes the place of the confirmed one at once and is not
 // given up for another
 private boolean proven;
 void clear(){proven=false;token=null;node=null;accepted=null;candidateAt=0;candidateSeen=0;lastAccepted=0;missed=false;over=false;state="none";
  full=provisional=replaced=false;other=null;otherSeen=0;first=true;}
 float[] apply(String turnToken,String candidateNode,float[] candidate,long now,float distance,
         int threshold,double longitude,double latitude) {
  return apply(turnToken,candidateNode,candidate,now,distance,threshold,longitude,latitude,false);
 }
 float[] apply(String turnToken,String candidateNode,float[] candidate,long now,float distance,
         int threshold,double longitude,double latitude,boolean partial) {
  return apply(turnToken,candidateNode,candidate,now,distance,threshold,longitude,latitude,partial,false,false);
 }
 float[] apply(String turnToken,String candidateNode,float[] candidate,long now,float distance,
         int threshold,double longitude,double latitude,boolean partial,boolean quick) {
  return apply(turnToken,candidateNode,candidate,now,distance,threshold,longitude,latitude,partial,quick,false);
 }
 /**
  * 1.1.1 (approval 329) quick: a plain junction (1.1.2, approvals 350, 353: a coded fork too, and what is read ahead of the next turn), read whole, whose distance by the map is the phone's: its shape is given out with the first lookup
  * that finds it, while the state is still confirming-node (nothing else goes by it before the second). Until 1.1.0 it waited for the second lookup, 0.7
  * to 1 s; of 125 such first answers in the drive records 124 were the one confirmed. Only the turn's first node: another one waits as before, so
  * that two nodes in turn do not make the picture change to and fro.
  */
 private boolean first=true;
 float[] apply(String turnToken,String candidateNode,float[] candidate,long now,float distance,
         int threshold,double longitude,double latitude,boolean partial,boolean quick,boolean branch) {
  return apply(turnToken,candidateNode,candidate,now,distance,threshold,longitude,latitude,partial,quick,branch,false);
 }
 float[] apply(String turnToken,String candidateNode,float[] candidate,long now,float distance,
         int threshold,double longitude,double latitude,boolean partial,boolean quick,boolean branch,boolean sure) {
  replaced=false;
  if(turnToken==null || !turnToken.equals(token) || distance>lastDistance+40
      || (Float.isNaN(distance)||Float.isInfinite(distance)) || distance<0 || distance>threshold) {
   clear();token=turnToken;
  }
  boolean valid=accepted!=null && now>=lastAccepted && now-lastAccepted<=120000
      && distance<=minDistance+30 && plausible(node,longitude,latitude,distance);
  if(valid && sure && candidate!=null && candidateNode!=null && !candidateNode.equals(node) && !proven && (int)accepted[0]!=32 && (int)candidate[0]!=32
      && plausible(candidateNode,longitude,latitude,distance)) {
   node=candidateNode;accepted=candidate.clone();candidateAt=candidateSeen=lastAccepted=now;lastDistance=minDistance=distance;
   full=true;provisional=false;replaced=true;proven=true;missed=over=false;other=null;otherSeen=0;
   state="matched-stable";return frame(distance,threshold);
  }
  if(valid && sure && candidateNode!=null && candidateNode.equals(node))proven=true;
  if(valid && provisional && !partial && candidate!=null && candidateNode!=null && !candidateNode.equals(node)
      && !((int)accepted[0]==32&&candidate[0]==32) && plausible(candidateNode,longitude,latitude,distance)) {
   if(candidateNode.equals(other))otherSeen++;else{other=candidateNode;otherSeen=1;}
   if(otherSeen>=2) {
    node=candidateNode;accepted=candidate.clone();candidateAt=candidateSeen=lastAccepted=now;lastDistance=minDistance=distance;
    full=!branch;provisional=branch;replaced=true;missed=over=false;other=null;otherSeen=0;
    state="matched-stable";return frame(distance,threshold);
   }
  }
  // A different lookup result must not replace a still plausible confirmed target.
  if(valid && (candidate==null || !node.equals(candidateNode) || ((int)accepted[0]==32&&candidate[0]==32))) {
   lastDistance=distance;minDistance=Math.min(minDistance,distance);
   state="confirmed-target-hold";return frame(distance,threshold);
  }
  if(candidate!=null && candidateNode!=null && plausible(candidateNode,longitude,latitude,distance)) {
   // found again after a miss: only while it is remembered, else it begins anew like another node
   boolean stale=accepted==null&&missed&&!(now>=candidateSeen&&now-candidateSeen<=REMEMBER_MS);
   if(stale||!candidateNode.equals(node)) {node=candidateNode;candidateAt=now;accepted=null;missed=false;over=false;full=false;}
   if(!partial&&!branch)full=true;
   candidateSeen=now;lastDistance=distance;
   boolean may=first;first=false;
   if(now-candidateAt<350){state="confirming-node";return may&&quick&&!partial?candidate.clone():null;}
   if(accepted==null)over=missed;
   accepted=candidate.clone();lastAccepted=now;minDistance=distance;if(sure)proven=true;
   provisional=!full;if(!provisional||branch){other=null;otherSeen=0;}
   state="matched-stable";return frame(distance,threshold);
  }
  if(remembers(now)){missed=true;state="no-match";lastDistance=distance;return null;}
  state="no-match";accepted=null;node=null;missed=false;over=false;full=provisional=false;other=null;otherSeen=0;lastDistance=distance;return null;
 }
 private float[] frame(float distance,int threshold) {
  float[] result=accepted.clone();result[3]=distance;return result;
 }
 private static boolean plausible(String key,double longitude,double latitude,float distance) {
  if(key==null || Double.isNaN(longitude) || Double.isInfinite(longitude)
      || Double.isNaN(latitude) || Double.isInfinite(latitude)
      || Math.abs(longitude)>180 || Math.abs(latitude)>90)return false;
  try {
   String[] parts=key.split(":");if(parts.length!=3&&parts.length!=4)return false;
   int radius=parts.length==4?Integer.parseInt(parts[3]):0;if(radius<0||radius>180)return false;
   double lon=Long.parseLong(parts[1])/360000.0,lat=Long.parseLong(parts[2])/360000.0;
   return Math.abs(lon)<=180 && Math.abs(lat)<=90
       && StockMapJunction.distance(longitude,latitude,lon,lat)<=distance+radius+40;
  }catch(NumberFormatException e){return false;}
 }
}
