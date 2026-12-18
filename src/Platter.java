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

 // 48 kHz. Smooth finger updates without quantizing slow backwards motion.
 static double speed(double gap,double old){
  double target=Math.max(-12,Math.min(12,gap/960));
  return old+(target-old)/192;
 }
 static float gain(double speed){
  return 1.6f*(float)Math.min(1,Math.abs(speed)/.018);
 }
 static float channel(short[] pcm,int index,double fraction){
  int next=index+2<pcm.length?index+2:index;
  return (float)(pcm[index]+fraction*(pcm[next]-pcm[index]));
 }
 // Stereo-linked soft knee so quiet details rise without clipping peaks.
 static float limit(float peak){
  if(peak<=23000)return 1;
  float excess=peak-23000;
  return (23000+excess*9400/(9400+excess))/peak;
 }
}
