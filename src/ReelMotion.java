package id.deku.disk;

// Integrate the changing angular speed once per display frame, even during a crossfade.
final class ReelMotion {
 float angle;
 private float speed,start,target;
 private long changed,last=-1;
 boolean frame(long now,boolean play,float rate){
  if(now==last)return speed>0||target>0;
  float dt=last<0?0:Math.min(50,Math.max(0,now-last));
  last=now;
  float goal=play?rate:0;
  if(goal!=target){
   start=speed;target=goal;changed=now;
  }
  float u=Math.min(1f,(now-changed)/(target>start?650f:900f));
  float before=speed;
  speed=u>=1?target:start+(target-start)*u*u*(3-2*u);
  angle=(angle+dt*.014f*(before+speed))%360;
  return speed>0||play;
 }
 void hold(long now){
  last=now;start=speed=target=0;
 }
}
