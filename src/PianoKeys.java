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
 private AudioTrack click;

 void press(View v,int key){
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
   if(sound)playClick();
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

 // Short double impact, independent of the music session and audio focus.
 private void playClick(){
  try{
   if(click==null){
    short[] pcm=new short[2400];
    java.util.Random noise=new java.util.Random(17);
    for(int i=0;i<pcm.length;i++){
     double t=(i<620?i:i-620)/48000.0;
     pcm[i]=(short)((i<620?7400:4600)*Math.exp(-185*t)*
       (Math.sin(2*Math.PI*(i<620?1350:680)*t)+noise.nextDouble()-.5));
    }
    click=new AudioTrack.Builder()
     .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
       .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
     .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
       .setSampleRate(48000).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
     .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.length*2).build();
    if(click.write(pcm,0,pcm.length)!=pcm.length){destroy();return;}
   }else{
    click.stop();click.reloadStaticData();
   }
   click.play();
  }catch(RuntimeException unavailable){destroy();}
 }
 void destroy(){if(click!=null){click.release();click=null;}}
}
