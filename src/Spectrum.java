package id.deku.disk;

import android.graphics.*;
import android.media.audiofx.Visualizer;
import android.os.*;
import android.widget.Toast;

final class Spectrum {
 private final Main host;
 private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Path curve=new Path();
 private final float[] levels=new float[48], peaks=new float[48], target=new float[48];
 private HandlerThread thread;
 private Handler worker;
 private Visualizer effect;
 private byte[] fft;
 private volatile boolean active;
 private boolean failed;
 private long frame;
 int mode;
 Spectrum(Main h){
  host=h;
  mode=h.prefs.getInt("spectrum",2);
 }
 void stop(){
  if(!active)return;
  active=false;
  worker.removeCallbacks(sample);
  worker.post(this::release);
 }
 void destroy(){
  stop();
  if(thread!=null)thread.quitSafely();
 }
 void retry(){failed=false;}
 private void release(){
  if(effect!=null){
   try{effect.release();}catch(RuntimeException ignored){}
   effect=null;
  }
 }
 private void start(){
  if(active||failed)return;
  if(thread==null){
   thread=new HandlerThread("DISK FFT");
   thread.start();
   worker=new Handler(thread.getLooper());
  }
  active=true;
  worker.post(sample);
 }
 private final Runnable sample=new Runnable(){
  public void run(){
   if(!active)return;
   try{
    if(effect==null){
     effect=new Visualizer(0);
     fft=new byte[Visualizer.getCaptureSizeRange()[1]];
     if(effect.setCaptureSize(fft.length)!=0||effect.setEnabled(true)!=0)
      throw new IllegalStateException();
    }
    if(effect.getFft(fft)!=0)throw new IllegalStateException();
    int limit=fft.length/2;
    synchronized(target){
     int lo=1;
     for(int i=0;i<48;i++){
      int hi=Math.min(limit,Math.max(lo+1,(int)Math.round(Math.pow(limit,(i+1)/48.0))));
      int max=0;
      for(int k=lo;k<hi;k++){
       int a=fft[k*2],b=fft[k*2+1];
       max=Math.max(max,a*a+b*b);
      }
      target[i]=Math.min(1,(float)Math.log1p(max)/8f);
      lo=hi;
     }
    }
    if(active)worker.postDelayed(this,16);
   }catch(RuntimeException ex){
    release();
    host.runOnUiThread(()->{
     if(active&&!host.isDestroyed()){
      failed=true;stop();
      Toast.makeText(host,"Spektrum tidak tersedia. Pilih ulang di Pengaturan untuk mencoba lagi.",Toast.LENGTH_LONG).show();
     }
    });
   }
  }
 };
 float meter(int start){
  if(mode==3||!host.allowed)return 0;
  float peak=0;
  for(int i=start;i<start+24;i++)peak=Math.max(peak,levels[i]);
  return peak;
 }
 boolean draw(Canvas c,boolean playing,float base,float height,int fg,int red){
  if(mode==3||!host.visible||!host.allowed){stop();return false;}
  if(playing)start();else stop();
  long now=SystemClock.uptimeMillis();
  if(now-frame>=15){
   float dt=Math.min(100,now-frame);
   frame=now;
   synchronized(target){
    for(int i=0;i<48;i++){
     float v=active?target[i]:0;
     levels[i]+=(v-levels[i])*(1-(float)Math.exp(-dt/(v>levels[i]?32:135)));
     peaks[i]=Math.max(levels[i],peaks[i]-dt*.001f);
    }
   }
  }
  ink.setColor(fg);
  ink.setStyle(Paint.Style.FILL);
  float max=0,mx=0;
  int count=mode==1?24:48;
  curve.rewind();
  float prev=base;
  for(int i=0;i<count;i++){
   int k=mode==1?2*i:i;
   float v=levels[k],p=peaks[k];
   if(mode==1){v=Math.max(v,levels[k+1]);p=Math.max(p,peaks[k+1]);}
   float x=18+i*324f/(count-1),y=base-height*v;
   if(v>max){max=v;mx=x;}
   if(mode==2){
    if(i==0)curve.moveTo(x,y);
    else curve.cubicTo(x-3.45f,prev,x-3.45f,y,x,y);
    prev=y;
   }else{
    float step=324f/count;
    x=18+i*step;
    if(mode==0)c.drawRect(x,y,x+4,base,ink);
    else for(int j=0;j<Math.round(v*10);j++)
     c.drawRect(x,base-(j+.65f)*height/10,x+10,base-j*height/10,ink);
    if(p>.08f){
     ink.setColor(red);
     c.drawRect(x,base-height*p-3,x+(mode==0?4:10),base-height*p-1,ink);
     ink.setColor(fg);
    }
   }
  }
  if(mode==2){
   ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(1.15f);
   c.drawPath(curve,ink);
   if(max>.025f){
    ink.setStyle(Paint.Style.FILL);ink.setColor(red);
    c.drawCircle(mx,base-height*max-5,2.2f,ink);
   }
  }
  for(float peak:peaks)if(peak>.08f)return true;
  return max>.003f;
 }
}

