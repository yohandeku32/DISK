package id.deku.disk;

final class Platter {
 static double delta(double from,double to){
  return (to-from+540)%360-180;
 }
 static double move(double ms,double degrees,int duration){
  // One revolution at 33 1/3 rpm spans 1.8 seconds.
  return Math.max(0,Math.min(Math.max(0,duration-1),ms+degrees*5));
 }
 static float sample(short[] pcm,int i,double fraction){
  return (float)(pcm[i]+fraction*(pcm[Math.min(i+1,pcm.length-1)]-pcm[i]));
 }
}
