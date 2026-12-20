package id.deku.disk;

import android.graphics.*;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.MotionEvent;
import java.util.Locale;
import java.util.concurrent.*;
import static id.deku.disk.Player.*;

final class Swiss {
 final Spectrum spectrum;
 private final Main host;
 private final Main.Panel view;
 private final TextPaint pen=new TextPaint(7);
 private final Path path=new Path();
 private final Typeface bold=Typeface.create("sans-serif",Typeface.BOLD);
 private final Typeface mono=Typeface.MONOSPACE;
 private final Typeface regular=Typeface.DEFAULT;
 private int accent;
 private int bg,fg,rule;
 private float unit,left,top,extra,seek=-1;
 private boolean landscape;
 private Song current;
 private Info info=new Info();
 private Canvas c;
 private static final ThreadPoolExecutor reader=new ThreadPoolExecutor(1,1,15,TimeUnit.SECONDS,
    new ArrayBlockingQueue<Runnable>(1),new ThreadPoolExecutor.DiscardOldestPolicy());
 static {reader.allowCoreThreadTimeOut(true);}
 final Reel reel;
 boolean lettering,badges;
 private final Vinyl vinyl;
 Swiss(Main host,Main.Panel view){keys=new PianoKeys(host);reel=new Reel(host.prefs);vinyl=new Vinyl(host);lettering=host.prefs.getBoolean("swiss.lettering",false);badges=host.prefs.getBoolean("swissBadges",true);spectrum=new Spectrum(host);this.host=host;this.view=view;}

 static final class Info {
  String engraving="DISK",quality="",album="",format="—",channels="—",rate="—",depth="—";
  int duration;
 }
 private static String clean(String text){
  return text==null||text.equals("<unknown>")?"":text.trim().toUpperCase(Locale.ROOT);
 }
 private static int value(MediaFormat f,String key){
  return f.containsKey(key)?f.getInteger(key):0;
 }
 private Info read(Song song){
  Info data=new Info();
  MediaMetadataRetriever r=new MediaMetadataRetriever();
  try{
   r.setDataSource(host,song.uri);
   data.album=clean(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM));
   String year=clean(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR));
   if(!year.isEmpty())data.album+=(data.album.isEmpty()?"":"  ·  ")+year;
   data.duration=Integer.parseInt(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
  }catch(Exception ignored){}finally{try{r.release();}catch(Exception ignored){}}
  MediaExtractor ex=new MediaExtractor();
  try{
   ex.setDataSource(host,song.uri,null);
   for(int i=0;i<ex.getTrackCount();i++){
    MediaFormat f=ex.getTrackFormat(i);
    String mime=f.getString(MediaFormat.KEY_MIME);
    if(mime==null||!mime.startsWith("audio/"))continue;
    data.format=clean(mime.substring(6)).replace("MP4A-LATM","AAC").replace("MPEG","MP3").replace("X-","");
    int ch=value(f,"channel-count"),hz=value(f,"sample-rate"),bits=value(f,"bits-per-sample");
    if(ch>0)data.channels=ch==2?"STEREO":ch==1?"MONO":ch+" CH";
    if(hz>0)data.rate=java.math.BigDecimal.valueOf(hz,3).stripTrailingZeros().toPlainString()+" kHz";
    if(data.format.equals("FLAC")&&f.containsKey("csd-0")){
     java.nio.ByteBuffer b=f.getByteBuffer("csd-0");
     if(b!=null&&b.remaining()>=42&&b.getInt(b.position())==0x664c6143)
      bits=1+((b.getShort(b.position()+20)>>>4)&31);
    }
    data.quality=AudioQuality.badge(data.format,bits);
    if(bits>0)data.depth=bits+"-BIT";
    else if(value(f,"bitrate")>0)data.depth=Math.round(value(f,"bitrate")/1000f)+" kbps";
    break;
   }
  }catch(Exception ignored){}finally{ex.release();}
  if(data.format.equals("—")||data.format.equals("ALAC")||data.format.equals("RAW")
     ||data.format.equals("FLAC")||data.quality.isEmpty()&&!data.depth.endsWith("kbps"))
   probeSource(song,data);
  if(data.depth.endsWith("-BIT")&&data.rate.endsWith(" kHz"))
   data.engraving=data.rate.replace(" kHz","")+" / "+data.depth.replace("-BIT","");
  return data;
 }
 // Read the encoded stream, never the decoder's output sample width.
 private void probeSource(Song song,Info data){
  try{
   String input=com.arthenica.ffmpegkit.FFmpegKitConfig.getSafParameterForRead(host,song.uri);
   com.arthenica.ffmpegkit.FFprobeSession session=com.arthenica.ffmpegkit.FFprobeKit.executeWithArguments(
    new String[]{"-v","error","-select_streams","a:0","-show_entries",
     "stream=codec_name,bits_per_raw_sample,bits_per_sample,sample_rate,channels","-of","json",input});
   if(!com.arthenica.ffmpegkit.ReturnCode.isSuccess(session.getReturnCode()))return;
   org.json.JSONObject stream=new org.json.JSONObject(session.getOutput()).getJSONArray("streams").getJSONObject(0);
   String codec=clean(stream.optString("codec_name"));
   if(codec.startsWith("PCM_S")||codec.startsWith("PCM_U")||codec.startsWith("PCM_F"))codec="PCM";
   int bits=stream.optInt("bits_per_raw_sample");
   if(bits<=0)bits=stream.optInt("bits_per_sample");
   int hz=stream.optInt("sample_rate"),ch=stream.optInt("channels");
   if(AudioQuality.badge(codec,16).isEmpty()){data.quality="";return;}
   data.format=codec;
   if(bits>0){
    data.depth=bits+"-BIT";
    data.quality=AudioQuality.badge(codec,bits);
   }
   if(hz>0)data.rate=java.math.BigDecimal.valueOf(hz,3).stripTrailingZeros().toPlainString()+" kHz";
   if(ch>0)data.channels=ch==2?"STEREO":ch==1?"MONO":ch+" CH";
  }catch(Exception | LinkageError unavailable){
   // Retain MediaExtractor values if this provider cannot be probed.
  }
 }
 private void load(Song song){
  current=song; info=new Info();seek=-1;
  if(song==null)return;
  reader.execute(()->{
   Info result=read(song);
   host.runOnUiThread(()->{
    if(current==song&&!host.isDestroyed()){info=result;view.invalidate();}
   });
  });
 }
 private void line(float x,float y,float a,float b,float w,int color){
  pen.setColor(color);pen.setStrokeWidth(w);c.drawLine(x,y,a,b,pen);
 }
 private void dot(float x,float y,float radius,int color){
  pen.setColor(color);c.drawCircle(x,y,radius,pen);
 }
 private void text(String s,float x,float y,float size,Typeface font,float width){
  pen.setColor(fg);pen.setTypeface(font);pen.setTextSize(size);
  c.drawText(TextUtils.ellipsize(s,pen,width,TextUtils.TruncateAt.END).toString(),x,y,pen);
 }
 private void title(String s,float bottom){
  pen.setTypeface(bold);
  float size=Math.min(46,(bottom-161)/2);
  int cut=0;
  for(;size>=25;size--){
   pen.setTextSize(size);cut=pen.breakText(s,true,324,null);
   if(cut>=s.length())break;
   int space=s.lastIndexOf(' ',cut);
   if(space>0)cut=space;
   if(pen.measureText(s.substring(cut).trim())<=324)break;
  }
  float y=107+size;
  text(s.substring(0,cut),18,y,size,bold,324);
  if(cut<s.length())text(s.substring(cut).trim(),18,y+size,size,bold,324);
 }
 private final Path window=new Path();
 {
  window.moveTo(-10,32);
  window.quadTo(0,29,10,32);
  window.quadTo(14,33,16,40);
  window.lineTo(22,67);
  window.quadTo(24,75,16,76);
  window.quadTo(0,79,-16,76);
  window.quadTo(-24,75,-22,67);
  window.lineTo(-16,40);
  window.quadTo(-14,33,-10,32);
  window.close();
 }
 private float leftTurn,rightTurn,lastMotor,grabX;
 private String catalogue="D-000";
 private void printLabel(String label,float x,float y,float size,Typeface font,int color){
  pen.setTypeface(font);pen.setTextSize(size);pen.setColor(color);
  c.drawText(label,x-pen.measureText(label)/2,y,pen);
 }
 private void spool(float x,float angle,float pack,boolean first){
  c.save();c.translate(x,85);c.rotate(angle);
  int paper=reel.style==Reel.MONO?fg:reel.style==Reel.ORBIT?0xff363636:0xfffaf7f0;
  int ink=reel.style==Reel.MONO?bg:reel.style==Reel.ORBIT?0xfffaf7f0:0xff101010;
  dot(0,0,84,rule);dot(0,0,83.5f,paper);
  for(int i=0;i<3;i++){
   pen.setColor(0xff060606);c.drawPath(window,pen);
   c.save();c.clipPath(window);
   dot(0,0,pack,0xff433a36);
   dot(0,0,pack-1,0xff221e1c);
   c.restore();
   dot(0,24,1.7f,ink);
   c.rotate(120);
  }
  if(reel.style==Reel.INDEX){
   for(int i=0;i<60;i++){line(0,79,0,82,i%5==0?1.4f:.45f,ink);c.rotate(6);}
  }
  dot(0,0,19,ink);dot(0,0,12,rule);dot(0,0,10,0xff080808);dot(0,0,2,paper);
  printLabel("STEREO",0,-65,6,mono,ink);
  printLabel("disk audio",0,-49,11,bold,ink);
  printLabel("音楽再生",0,-39,6,bold,accent);
  printLabel("Catalogue",-49,20,6,regular,ink);
  printLabel(catalogue,-49,28,7,bold,ink);
  line(-59,33,-39,33,2,accent);
  printLabel(first?"01":"02",48,32,18,bold,ink);
  if(reel.style==Reel.MONO&&lettering)printLabel(info.engraving,0,-29,4,mono,ink);
  c.restore();
 }
 private float deckScale(float row){return Math.min(1,(row-27)/193);}
 private void deck(float row,float progress,boolean on){
  float l=(float)Math.sqrt(6100-5200*progress),r=(float)Math.sqrt(900+5200*progress);
  float turn=(float)Platter.delta(lastMotor,view.motor.angle);
  lastMotor=view.motor.angle;
  float drive=spinning?(grabX<(landscape?540:180)?l:r):54;
  leftTurn=(leftTurn+turn*drive/l)%360;
  rightTurn=(rightTurn+turn*drive/r)%360;
  float scale=deckScale(row);
  c.save();c.translate(180,(row-27)/2);c.scale(scale,scale);c.translate(-180,-96.5f);
  line(42,140,118,186,1.6f,fg);line(318,140,242,186,1.6f,fg);
  line(118,186,242,186,1.6f,fg);
  spool(92,leftTurn,l,true);spool(268,rightTurn,r,false);
  for(int x=118;x<=242;x+=124){
   dot(x,180,7,fg);dot(x,180,5,rule);dot(x,180,2,bg);
  }
  pen.setColor(0xffc7c4bc);c.drawRoundRect(155,173,205,192,3,3,pen);
  line(166,179,194,179,3,0xff222222);
  dot(160,187,1.6f,0xff444444);dot(200,187,1.6f,0xff444444);
  line(175,187,185,187,2,accent);
  c.restore();
  float y=row-9;
  text(info.format,10,y,11,mono,53);text(info.channels,68,y,11,mono,56);
  text(info.rate,129,y,11,mono,74);text(info.depth,208,y,11,mono,60);
  dot(281,y-4,4,accent);text(on?"PLAYING":"PAUSED",291,y,11,mono,65);
 }
 private void triangle(float x,float y,float sign,int color){
  path.reset();path.moveTo(x+sign*8,y);path.lineTo(x-sign*6,y-9);path.lineTo(x-sign*6,y+9);
  path.close();pen.setColor(color);c.drawPath(path,pen);
 }
 final PianoKeys keys;
 private void controls(boolean on){
  if(keys.update(shuffle,on,repeat))view.postInvalidateOnAnimation();
  pen.setStyle(Paint.Style.FILL);
  for(int i=0;i<5;i++){
   float d=keys.depth(i);
   boolean outer=i==0||i==4;
   int ink=outer?0xfffaf7f0:0xff101010;
   int face=outer?0xff393939:0xfffaf7f0;
   c.save();c.translate(48+66*i,0);
   pen.setColor(0xff090909);c.drawRoundRect(-33,-36,33,36,3,3,pen);
   c.clipRect(-32,-35,32,35);
   c.translate(0,6*d);
   pen.setColor(face);c.drawRoundRect(-32,-35,32,35,2,2,pen);
   if(d>0){
    pen.setColor(Color.argb((int)(40*d),0,0,0));c.drawRoundRect(-32,-35,32,35,2,2,pen);
   }
   for(int y=16;y<=24;y+=4)line(-14,y,14,y,1.2f,ink);
   c.translate(0,-8);
   if(outer){
    boolean active=i==0?shuffle:repeat;
    for(int sign=-1;sign<=1;sign+=2){
     c.save();c.scale(i==0?1:sign,sign);
     path.reset();path.moveTo(-11,i==0?7:2);
     if(i==0)path.cubicTo(0,7,-1,-7,10,-7);
     else path.quadTo(-12,-7,-5,-7);
     path.lineTo(11,-7);path.moveTo(6,-11);path.lineTo(11,-7);path.lineTo(6,-3);
     pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(2.2f);pen.setColor(ink);
     c.drawPath(path,pen);pen.setStyle(Paint.Style.FILL);c.restore();
    }
    if(active)line(-8,-20,8,-20,3,accent);
   }else if(i==2){
    if(on){line(-5,-9,-5,9,5,ink);line(5,-9,5,9,5,ink);}
    else triangle(1,0,1,ink);
    line(-8,-20,8,-20,3,accent);
   }else{
    int sign=i-2;
    triangle(-sign,0,sign,ink);line(sign*9,-9,sign*9,9,3,ink);
   }
   c.restore();
  }
 }
 void draw(Canvas canvas,int theme,Song song,String status){
  boolean dark=theme>=2;
  accent=view.accent(view.accentIndex);
  c=canvas;bg=theme==3?Color.BLACK:dark?0xff101010:0xfffaf7f0;fg=dark?0xfffaf7f0:0xff101010;
  rule=dark?0xffa9a8a5:0xff595957;
  c.drawColor(bg);
  if(current!=song)load(song);
  refreshLabels();
  boolean on=live!=null&&live.playing();
  long now=android.view.animation.AnimationUtils.currentAnimationTimeMillis();
  if(spinning&&(live==null||live.scratching!=vinyl||current!=song))endSpin(false);
  if(spinning)view.motor.hold(now);
  boolean moving=!spinning&&view.motor.frame(now,on,view.speed);
  int w=view.getWidth(),h=view.getHeight();
  landscape=w>h;
  unit=landscape?Math.min(w/720f,h/380f):Math.min(w/360f,h/640f);
  left=(w-unit*(landscape?720:360))/2;
  top=landscape?(h-unit*380)/2:0;
  extra=landscape?112:h/unit-640;
  c.save();c.translate(left,top);c.scale(unit,unit);
  float bottom=268+extra*(landscape?1:.58f);
  text("DISK",18,34,28,bold,90);
  for(int i=0;i<3;i++){
   int y=18+7*i,x=i==1?324:335;
   line(318,y,342,y,1.5f,fg);dot(x,y,3,fg);dot(x,y,1.5f,bg);
  }
  line(0,49,360,49,.65f,rule);pen.setColor(accent);c.drawRect(18,65,30,77,pen);
  text(track,42,78,16,mono,193);
  int hash=song==null?0:song.uri.hashCode();
  for(int x=243;x<341;){int width=1+((hash>>>((x%29)))&3);line(x,61,x,81,width,fg);x+=width+1+(x%2);}
  line(0,94,360,94,.65f,rule);
  boolean show=spectrum.mode!=3&&host.allowed;
  float height=Math.min(49,19+extra*.22f);
  title(song==null?"DISK":clean(song.title),show?bottom-height-31:bottom);
  boolean fading=spectrum.draw(c,on,bottom-74,height,fg,accent);
  text(song==null?status:clean(song.artist),18,bottom-43,song==null?15:24,regular,324);
  text(info.album,18,bottom-16,13,mono,324);
  if(landscape){line(360,0,360,380,.65f,rule);c.translate(360,0);}
  else c.translate(0,bottom);
  float row=landscape?190:182+extra*.42f;
  line(0,0,360,0,.65f,rule);
  int d=live!=null&&live.ready?live.duration():info.duration;
  int t=spinning?(int)positionMs:seek>=0?(int)(seek*d):live!=null&&live.ready?Math.min(d,live.position()):0;
  deck(row,d>0?Math.max(0f,Math.min(1f,(float)t/d)):0f,on);
  c.translate(0,row);line(0,0,360,0,.65f,rule);
  if(current!=null&&d>0&&host.visible)vinyl.prepare(current.uri,t,d);
  float end=18+(d>0?324f*t/d:0);
  line(18,24,342,24,2,0x66888888);line(18,24,end,24,2.5f,fg);dot(end,24,5.5f,accent);
  if(t/1000!=second||d!=length){
   second=t/1000;length=d;elapsed=view.time(t);remaining="−"+view.time(Math.max(0,d-t));
  }
  text(elapsed,18,49,13,mono,120);text(remaining,342-remaining.length()*7.84f,49,13,mono,120);
  if(badges&&!info.quality.isEmpty()){
   pen.setColor(fg);
   pen.setStyle(Paint.Style.STROKE);
   pen.setStrokeWidth(1.15f);
   c.drawRoundRect(139,36,221,53,3.5f,3.5f,pen);
   pen.setStyle(Paint.Style.FILL);
   pen.setTypeface(bold);
   pen.setTextSize(10.5f);
   c.drawText(info.quality,180-pen.measureText(info.quality)/2,44.5f-(pen.ascent()+pen.descent())/2,pen);
  }
  c.save();c.translate(0,97);controls(on);c.restore();
  line(0,142,360,142,.65f,rule);
  for(int i=0;i<3;i++)line(21,160+i*5,35,160+i*5,1.7f,fg);
  text("UP NEXT",47,170,13,mono,75);
  text(next,132,170,13,mono,210);
  c.restore();c=null;
  if(moving||fading||spinning)view.postInvalidateOnAnimation();else view.postInvalidateDelayed(200);
 }
 private String track="",next="",elapsed="",remaining="";
 private int second=-1,length=-1,number=-1,total=-1;
 private Song upcoming;
 private void refreshLabels(){
  if(total!=songs.size()||number!=index){
   total=songs.size();number=index;
   catalogue=String.format(Locale.US,"D-%03d",Math.max(0,number+1));
   track=String.format(Locale.US,"TRACK %02d / %02d",total==0?0:number+1,total);
  }
  int n=total==0?0:repeat?index:nextIndex();
  Song item=total==0?null:songs.get(n);
  if(item!=upcoming){
   upcoming=item;
   next=item==null?"":String.format(Locale.US,"%02d  %s",n+1,clean(item.title));
  }
 }
 private int hit(float x,float y){
  if(x<0||y<0)return -1;
  if(x<360&&y<49&&x>=301)return 1;
  if(x<360&&y>=49&&y<94)return 2;
  if(landscape&&x<360)return -1;
  if(landscape)x-=360;
  if(x>360)return -1;
  float local=y-(landscape?190:450+extra);
  if(local<0){
   float row=landscape?190:182+extra*.42f;
   float scale=deckScale(row);
   return Math.hypot(Math.abs(x-180)-88*scale,local+(row+27)/2+11.5f*scale)<=84*scale?3:-1;
  }
  if(local<58)return 4;
  if(local<142)return x<15||x>=345?-1:5+(int)((x-15)/66);
  if(local>=190)return -1;
  return x<47?2:10;
 }
 private boolean spinning,armed,wasPlaying;
 private double previous,positionMs,travel;
 private int startMs,limit;
 private float anchorAngle;
 void endSpin(boolean commit){
  armed=false;
  if(!spinning)return;
  spinning=false;vinyl.stop();down=-1;
  if(live!=null&&live.scratching==vinyl){
   live.scratching=null;
   live.seek(commit?(int)positionMs:startMs);
   if(wasPlaying)live.play();
   else live.releaseFocus();
  }
  if(!commit)view.motor.angle=anchorAngle;
  view.invalidate();
 }
 private boolean spin(MotionEvent e,float x,float y,int action){
  float row=landscape?190:182+extra*.42f,scale=deckScale(row);
  float mid=landscape?540:180;
  if(action==MotionEvent.ACTION_DOWN)grabX=mid+(x<mid?-88:88)*scale;
  double dx=x-grabX,dy=y-(landscape?190:450+extra)+(row+27)/2+11.5f*scale;
  double angle=Math.toDegrees(Math.atan2(dy,dx));
  boolean outsideHub=Math.hypot(dx,dy)>14;
  if(action==MotionEvent.ACTION_DOWN){
   armed=outsideHub;previous=angle;travel=0;
   view.discTaps.onTouchEvent(e);return true;
  }
  if(action==MotionEvent.ACTION_POINTER_DOWN){endSpin(false);down=-1;cancelTap(e);return true;}
  if(action==MotionEvent.ACTION_MOVE){
   if(!outsideHub){armed=false;return true;}
   double turn=armed?Platter.delta(previous,angle):0;
   previous=angle;armed=true;
   if(!spinning){
    travel+=turn;
    if(Math.abs(travel)<5)return true;
    cancelTap(e);
    if(live==null||!live.ready||current==null||current!=songs.get(index)||(limit=live.duration())<=0){down=-1;return true;}
    wasPlaying=live.wanted;
    if(!wasPlaying&&!live.acquireFocus()){down=-1;return true;}
    startMs=live.position();positionMs=startMs;anchorAngle=view.motor.angle;
    live.scratching=vinyl;spinning=true;
    if(wasPlaying)live.mp.pause();
    vinyl.start(current.uri,startMs);turn=travel;
   }
   view.motor.angle=(float)((view.motor.angle+turn+360)%360);
   positionMs=Platter.move(positionMs,turn,limit);
   vinyl.move(positionMs);view.postInvalidateOnAnimation();return true;
  }
  if(action==MotionEvent.ACTION_UP){
   if(spinning)endSpin(true);else view.discTaps.onTouchEvent(e);
   down=-1;
  }
  return true;
 }
 private void cancelTap(MotionEvent e){
  MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
  view.discTaps.onTouchEvent(cancel);cancel.recycle();
 }
 boolean canMinimize(float x,float y){
  if(unit<=0)return false;
  int target=hit((x-left)/unit,(y-top)/unit);
  return target!=3&&target!=4;
 }
 private int down=-1;
 boolean touch(MotionEvent e){
  float x=(e.getX()-left)/unit,y=(e.getY()-top)/unit;
  int action=e.getActionMasked(),target=hit(x,y);
  if(action==MotionEvent.ACTION_DOWN){
   down=target;
   if(down>=5&&down<=9)keys.press(view,down-5);
  }
  if(down>=5&&down<=9){
   if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN||target!=down){
    keys.release(view,false,false);down=-1;return true;
   }
   if(action==MotionEvent.ACTION_UP)keys.release(view,true,host.prefs.getBoolean(PianoKeys.SOUND,true));
  }
  if(action==MotionEvent.ACTION_CANCEL){if(down==3)cancelTap(e);endSpin(false);seek=-1;down=-1;view.invalidate();return true;}
  if(down==3&&!songs.isEmpty())return spin(e,x,y,action);
  if(down==4&&live!=null&&live.ready){
   seek=Math.min(1,Math.max(0,(x-(landscape?360:0)-18)/324));
   if(action==MotionEvent.ACTION_UP){live.seek((int)(seek*live.duration()));seek=-1;}
   view.invalidate();return true;
  }
  if(action!=MotionEvent.ACTION_UP)return true;
  seek=-1;
  if(target!=down||down<0)return true;
  if(target==1)view.settings();
  else if(songs.isEmpty())host.scan();
  else switch(target){
   case 2:host.library(false);break;
   case 5:shuffle=!shuffle;resetOrder();break;
   case 6:host.command(previousIndex());break;
   case 7:host.command(-1);break;
   case 8:host.command(nextIndex());break;
   case 9:repeat=!repeat;break;
   case 10:host.command(repeat?index:nextIndex());break;
  }
  view.invalidate();return true;
 }
}
