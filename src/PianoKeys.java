package id.deku.disk;

import android.media.*;
import android.os.SystemClock;
import android.view.*;

final class PianoKeys {
 static final String SOUND="piano.click";
 private final long[] start=new long[5];
 private final float[] from=new float[5], depth=new float[5];
 private final boolean[] locked=new boolean[5];
 private int held=-1;
 private long minimum;
 private final SoundPool pool;
 private final int pressSound,releaseSound;
 private boolean unlocking;
 private int stream;

 PianoKeys(android.content.Context context){
  pool=new SoundPool.Builder().setMaxStreams(1)
    .setAudioAttributes(new AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
  pressSound=pool.load(context,R.raw.casio_down,1);
  releaseSound=pool.load(context,R.raw.casio_up,1);
 }

 void press(View v,int key){
  unlocking=locked[key]&&(key==0||key==2||key==4);
  held=last=key;
  minimum=SystemClock.uptimeMillis()+80;
  v.invalidate();
 }
 void release(View v,boolean accepted,boolean sound){
  if(held<0)return;
  held=-1;
  if(!accepted)minimum=0;
  else {
   v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
   if(sound){
    if(stream!=0)pool.stop(stream);
    stream=pool.play(unlocking?releaseSound:pressSound,.65f,.65f,1,0,1f);
   }
  }
  v.invalidate();
 }
 private int last=-1;
 boolean update(boolean shuffle,boolean playing,boolean repeat){
  long now=SystemClock.uptimeMillis();
  boolean moving=now<minimum;
  for(int i=0;i<5;i++){
   boolean down=i==held||(i==last&&now<minimum)||(i==0&&shuffle)||(i==2&&playing)||(i==4&&repeat);
   if(locked[i]!=down){
    from[i]=depth[i];start[i]=now;locked[i]=down;
   }
   float t=Math.min(1f,(now-start[i])/(down?80f:160f));
   float u=1-t;
   depth[i]=down?1-(1-from[i])*u*u:from[i]*u*u*(1-2.4f*t);
   moving|=t<1;
  }
  return moving;
 }
 float depth(int i){return depth[i];}

 void destroy(){pool.release();}
}
