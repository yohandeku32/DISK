package id.deku.disk;

import android.content.Context;
import android.media.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import com.arthenica.ffmpegkit.*;
import java.io.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReferenceArray;

// Short, bounded stereo preview only. Normal playback stays on LibVLC.
final class Vinyl {
 private static final int MS=8000,RATE=48000,N=MS*48;
 private static final ExecutorService decode=Executors.newSingleThreadExecutor();
 private final Context app;
 private final AtomicReferenceArray<Block> cache=new AtomicReferenceArray<>(3);
 private volatile Uri source;
 private volatile int center;
 private volatile boolean busy;
 private long retry;
 private volatile int serial;
 private volatile double cursor;
 private static final class Block {
  final Uri uri; final int id; final short[] pcm;
  Block(Uri u,int n,short[] a){uri=u;id=n;pcm=a;}
 }
 Vinyl(Context context){app=context.getApplicationContext();}
 private Block get(Uri uri,int n){
  Block b=cache.get(n%3);
  return b!=null&&b.id==n&&b.uri.equals(uri)?b:null;
 }
 void prepare(Uri uri,int ms,int duration){
  source=uri;center=Math.max(0,ms/MS);
  if(busy||android.os.SystemClock.uptimeMillis()<retry)return;
  int n=center;
  if(get(uri,n)!=null){
   if(n>0&&get(uri,n-1)==null)n--;
   else if((n+1)*MS<duration&&get(uri,n+1)==null)n++;
   else return;
  }
  final int id=n;
  busy=true;
  decode.execute(()->{
   try{
    if(!uri.equals(source)||Math.abs(center-id)>1)return;
    String input=FFmpegKitConfig.getSafParameterForRead(app,uri);
    ParcelFileDescriptor[] pipe=ParcelFileDescriptor.createPipe();
    try(InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(pipe[0]);ParcelFileDescriptor out=pipe[1]){
     String[] args={"-nostdin","-v","error","-protocol_whitelist","saf,file,pipe","-ss",String.valueOf(id*8),
      "-i",input,"-t","8","-map","0:a:0","-vn","-ac","2","-ar","48000","-f","s16le","pipe:"+out.getFd()};
     FFmpegKit.executeWithArgumentsAsync(args,s->{try{out.close();}catch(IOException ignored){}});
     byte[] bytes=new byte[N*4];int size=0,k;
     while(size<bytes.length&&(k=in.read(bytes,size,bytes.length-size))>0)size+=k;
     size-=size%4;
     if(size<4)throw new IOException("Empty scratch window");
     short[] pcm=new short[size/2];
     java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcm);
     cache.set(id%3,new Block(uri,id,pcm));
    }
   }catch(Exception|LinkageError e){retry=android.os.SystemClock.uptimeMillis()+3000;}
   finally{busy=false;}
  });
 }
 void stop(){serial++;}
 void move(double ms){cursor=ms*48;}
 void start(Uri uri,int ms){
  move(ms);int token=++serial;
  new Thread(()->render(token,uri,ms*48.0),"DISK scratch").start();
 }
 private void render(int token,Uri uri,double pos){
  android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO);
  AudioTrack track=null;
  try{
   int channel=AudioFormat.CHANNEL_OUT_STEREO,format=AudioFormat.ENCODING_PCM_16BIT;
   track=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
    .setAudioFormat(new AudioFormat.Builder().setEncoding(format).setSampleRate(RATE).setChannelMask(channel).build())
    .setBufferSizeInBytes(Math.max(1920,AudioTrack.getMinBufferSize(RATE,channel,format)))
    .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY).build();
   short[] out=new short[480];double step=0;float envelope=0;
   if(token!=serial)return;
   track.play();
   while(token==serial){
    double goal=cursor,gap=goal-pos;
    if(Math.abs(gap)>RATE*.35){
     pos=goal-Math.copySign(RATE*.08,gap);envelope=0;step=0;
    }
    for(int j=0;j<out.length;j+=2){
     step=Platter.speed(goal-pos,step);
     int frame=(int)pos;
     Block b=get(uri,frame/N);
     int i=2*(frame%N);
     float l=0,r=0;
     if(b!=null&&i+1<b.pcm.length){
      envelope+=(Platter.gain(step)-envelope)/96;
      // Average adjacent source frames on fast sweeps to reduce aliasing.
      int count=Math.max(1,(int)Math.abs(step));
      int stride=step<0?-2:2;
      int used=0;
      for(int k=0;k<count&&i>=0&&i+1<b.pcm.length;k++,i+=stride){
       l+=Platter.channel(b.pcm,i,pos-frame);
       r+=Platter.channel(b.pcm,i+1,pos-frame);
       used++;
      }
      l*=envelope/used;r*=envelope/used;
     }else envelope=0;
     float scale=Platter.limit(Math.max(Math.abs(l),Math.abs(r)));
     out[j]=(short)(l*scale);out[j+1]=(short)(r*scale);
     pos=Math.max(0,pos+step);
    }
    int sent=0;
    while(sent<out.length&&token==serial){
     int written=track.write(out,sent,out.length-sent);
     if(written<=0)return;
     sent+=written;
    }
   }
  }catch(RuntimeException e){android.util.Log.w("DISK","Scratch preview unavailable",e);}
  finally{if(track!=null){try{track.pause();track.flush();}catch(RuntimeException ignored){}track.release();}}
 }
}
