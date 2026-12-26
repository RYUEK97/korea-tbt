// From HMG_Phone_Projection_TBT 1.0.12 (ch0iiih, https://github.com/ch0iiih/HMG_Phone_Projection_TBT, AGPL-3.0).
// Changed for this package: what nothing here calls is taken out, and so is the bar (epp/KorTbt works it out as the K7 does).
package epp;

/** Phone-supplied geometry only. Factory type 13 and 16-bit road directions.
 * Sector algorithm adapted from BeegSchmooze/Lambda-Carplay-AA-Bridge,
 * src/java/com/daudio/app/dipo/LeafiaCpTurn.java (GPL-3.0).
 * Verified against the factory 0x811 crossroad mask in this project's captures.
 */
final class PhoneJunction {
 static int roadBit(int angle) {
  int cw=((angle%360)+360)%360;
  if(cw<12 || cw>348)return 1;
  int lo=12,bit=1;
  for(int k=0;k<15;k++) {
   int hi=lo+(k%2==0?22:23);
   if(k!=7) { if(cw>=lo && cw<hi)return 1<<bit; bit++; }
   lo=hi;
  }
  return 0;
 }
 static float displayAngle(int bit) {
  float[] centres={0,22.5f,45,67.5f,90,112.5f,135,157.5f,202.5f,225,247.5f,270,292.5f,315,337.5f};
  for(int i=0;i<centres.length;i++)if(bit==(1<<i))return centres[i];
  return Float.NaN;
 }
}
