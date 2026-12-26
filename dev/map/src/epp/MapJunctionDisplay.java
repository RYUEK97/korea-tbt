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
 /** a node seen, not yet confirmed, and still remembered at this time */
 boolean remembers(long now){return accepted==null&&node!=null&&now>=candidateSeen&&now-candidateSeen<=REMEMBER_MS;}
 private float lastDistance,minDistance;
 String state="none";
 void clear(){token=null;node=null;accepted=null;candidateAt=0;candidateSeen=0;lastAccepted=0;missed=false;over=false;state="none";}
 float[] apply(String turnToken,String candidateNode,float[] candidate,long now,float distance,
         int threshold,double longitude,double latitude) {
  if(turnToken==null || !turnToken.equals(token) || distance>lastDistance+40
      || (Float.isNaN(distance)||Float.isInfinite(distance)) || distance<0 || distance>threshold) {
   clear();token=turnToken;
  }
  boolean valid=accepted!=null && now>=lastAccepted && now-lastAccepted<=120000
      && distance<=minDistance+30 && plausible(node,longitude,latitude,distance);
  // A different lookup result must not replace a still plausible confirmed target.
  if(valid && (candidate==null || !node.equals(candidateNode) || ((int)accepted[0]==32&&candidate[0]==32))) {
   lastDistance=distance;minDistance=Math.min(minDistance,distance);
   state="confirmed-target-hold";return frame(distance,threshold);
  }
  if(candidate!=null && candidateNode!=null && plausible(candidateNode,longitude,latitude,distance)) {
   // found again after a miss: only while it is remembered, else it begins anew like another node
   boolean stale=accepted==null&&missed&&!(now>=candidateSeen&&now-candidateSeen<=REMEMBER_MS);
   if(stale||!candidateNode.equals(node)) {node=candidateNode;candidateAt=now;accepted=null;missed=false;over=false;}
   candidateSeen=now;lastDistance=distance;
   if(now-candidateAt<350){state="confirming-node";return null;}
   if(accepted==null)over=missed;
   accepted=candidate.clone();lastAccepted=now;minDistance=distance;
   state="matched-stable";return frame(distance,threshold);
  }
  if(remembers(now)){missed=true;state="no-match";lastDistance=distance;return null;}
  state="no-match";accepted=null;node=null;missed=false;over=false;lastDistance=distance;return null;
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
