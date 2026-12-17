package id.deku.disk;

import android.content.Context;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import com.arthenica.ffmpegkit.FFmpegKit;
import com.arthenica.ffmpegkit.ReturnCode;
import java.io.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

// Decode only the visible section of the current song. Never record the mic
// or the system mix. Two independent RMS measurements per 1/30 second.
final class Stereo {
 private static final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final Context app;
 private final int[][] frames=new int[2][];
 private final int[] tags={-1,-1};
 private final boolean[] pending=new boolean[2];
 private Uri source;
 private int generation,base=-1;
 private long anchor;
 private static final int MS=12000;
 Stereo(Context app){this.app=app.getApplicationContext();}
 void reset(){base=-1;}
 int at(Uri uri,int time,long now){
  if(!uri.equals(source)){
   source=uri;generation++;base=-1;
   for(int i=0;i<2;i++){tags[i]=-1;pending[i]=false;frames[i]=null;}
  }
  if(base!=time){base=time;anchor=now;}
  int pos=time+(int)Math.min(300,now-anchor);
  int chunk=pos/MS,slot=chunk%2;
  request(chunk);
  if(pos%MS>MS-2500)request(chunk+1);
  int i=(pos%MS)*30/1000;
  return tags[slot]==chunk&&frames[slot]!=null&&i<frames[slot].length?frames[slot][i]:0;
 }
 private void request(int chunk){
  int slot=chunk%2;
  if(tags[slot]==chunk||pending[slot])return;
  pending[slot]=true;
  int id=generation;
  Uri uri=source;
  worker.execute(()->{
   int[] levels=decode(uri,chunk);
   new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{
    if(generation==id){frames[slot]=levels;tags[slot]=chunk;pending[slot]=false;}
   });
  });
 }
 private static int level(double sum,int count){
  if(sum<=0)return 0;
  double db=10*Math.log10(sum/(count*1073741824.0));
  return (int)Math.max(0,Math.min(15,Math.ceil((db+54)*15/54)));
 }
 private int[] decode(Uri uri,int chunk){
  try(ParcelFileDescriptor in=app.getContentResolver().openFileDescriptor(uri,"r")){
   if(in==null)return null;
   ParcelFileDescriptor[] pipe=ParcelFileDescriptor.createPipe();
   try(InputStream stream=new BufferedInputStream(new ParcelFileDescriptor.AutoCloseInputStream(pipe[0]));
       ParcelFileDescriptor out=pipe[1]){
    String[] args={"-nostdin","-v","error","-y","-protocol_whitelist","file,pipe","-ss",Integer.toString(chunk*12),
     "-i","/proc/self/fd/"+in.getFd(),"-t","12","-map","0:a:0","-vn","-ac","2","-ar","48000","-f","s16le","/proc/self/fd/"+out.getFd()};
    FFmpegKit.executeWithArgumentsAsync(args,session->{
     try{out.close();}catch(IOException ignored){}
     if(!ReturnCode.isSuccess(session.getReturnCode()))android.util.Log.w("Stereo","Audio analysis unavailable");
    });
    int[] levels=new int[360];byte[] data=new byte[6400];
    for(int i=0;i<levels.length;i++){
     int n=0,r;
     while(n<data.length&&(r=stream.read(data,n,data.length-n))>0)n+=r;
     if(n<4)break;
     double l=0,right=0;
     for(int k=0;k+3<n;k+=4){
      int a=(data[k]&255)|(data[k+1]<<8),b=(data[k+2]&255)|(data[k+3]<<8);
      l+=a*a;right+=b*b;
     }
     levels[i]=(level(l,n/4)<<8)|level(right,n/4);
    }
    while(stream.read(data)!=-1){}
    return levels;
   }
  }catch(Exception|LinkageError e){android.util.Log.w("Stereo","Cannot decode meter",e);return null;}
 }
}