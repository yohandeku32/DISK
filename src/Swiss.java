package id.deku.disk;

import android.graphics.*;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.Size;
import android.view.MotionEvent;
import java.util.Locale;
import java.util.concurrent.*;
import static id.deku.disk.Player.*;

final class Swiss {
 final Spectrum spectrum;
 private final Main host;
 private final Main.Panel view;
 private final TextPaint pen=new TextPaint(7);
 private final Paint face=new Paint(7);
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
 boolean lettering,badges;
 private final Vinyl vinyl;
 Swiss(Main host,Main.Panel view){vinyl=new Vinyl(host);lettering=host.prefs.getBoolean("swiss.lettering",false);badges=host.prefs.getBoolean("swissBadges",true);spectrum=new Spectrum(host);this.host=host;this.view=view;mode=host.prefs.getInt("swissDiscMode",0);}

 static final class Info {
  String engraving="DISK",quality="",album="",format="—",channels="—",rate="—",depth="—";
  Bitmap artwork;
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
   byte[] bytes=r.getEmbeddedPicture();
   if(bytes!=null){
    BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
    BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
    o.inJustDecodeBounds=false;o.inSampleSize=1;
    while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>1200)o.inSampleSize*=2;
    data.artwork=BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
   }
   data.duration=Integer.parseInt(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
  }catch(Exception ignored){}finally{try{r.release();}catch(Exception ignored){}}
  if(data.artwork==null)try{
   data.artwork=host.getContentResolver().loadThumbnail(song.uri,new Size(800,800),null);
  }catch(Exception ignored){}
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
  current=song;selectDesign(); info=new Info();view.angle=0;seek=-1;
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
 private final Shader silver=new SweepGradient(0,0,new int[]{0xff9ba0a8,0xfffaf9f4,0xffa0a3aa,0xffd4d7da,0xff93979e,0xfffffef7,0xffc6c8cd,0xff9499a0,0xff9ba0a8},null);
 int mode;
 boolean dirty=true;
 private final java.util.ArrayList<Integer> bag=new java.util.ArrayList<>();
 private int style=-1;
 private Bitmap label;
 private Labels designs;
 private Song labelSong;
 private final RectF bounds=new RectF(-128,-128,128,128);

 void choose(int selection){
  if(mode==selection)return;
  mode=selection;bag.clear();selectDesign();
 }
 private void selectDesign(){
  dirty=true;
  if(current==null||mode==1||mode==view.modes.length)return;
  style=mode==0?view.nextStyle(bag,style):mode-2;
 }
 private void renderLabel(){
  if(designs==null)designs=new Labels(host.getAssets());
  if(labelSong!=current){designs.next();labelSong=current;}
  if(label==null){
   label=Bitmap.createBitmap(1024,1024,Bitmap.Config.ARGB_8888);
   label.setHasMipMap(true);
  }
  label.eraseColor(Color.TRANSPARENT);
  Canvas target=new Canvas(label);
  target.translate(512,512);target.scale(4,4);
  Path edge=new Path();edge.addCircle(0,0,128,Path.Direction.CW);target.clipPath(edge);
  designs.lettering(lettering);
  designs.draw(target,style,current.artist,
    host.prefs.getBoolean("swiss.discTitle",false)?current.title:null,
    host.prefs.getBoolean("swiss.marker",true),host.prefs.getBoolean("swiss.number",true));
  view.finishDisc(target);
  dirty=false;
 }
 private void drawDesign(){
  if(dirty)renderLabel();
  if(view.spindle==null)view.spindle=view.makeSpindle();
  if(lettering&&view.markedSong!=current)view.engrave(current);
  c.save();c.scale(84f/128,84f/128);
  c.save();c.rotate(view.angle);c.drawBitmap(label,null,bounds,face);c.restore();
  c.drawCircle(0,0,128,view.sheen);
  c.drawBitmap(view.spindle,null,view.spindleBox,face);
  if(lettering){c.rotate(view.angle);c.drawBitmap(view.matrixMark,null,view.markBox,face);}
  c.restore();
 }
 private void monoDisc(){
  c.save();
  c.rotate(view.angle);
  dot(0,0,84.5f,fg);
  pen.setStyle(Paint.Style.STROKE);
  pen.setStrokeWidth(.45f);
  pen.setColor(bg);
  c.drawCircle(0,0,79,pen);
  pen.setColor(rule);
  c.drawCircle(0,0,23,pen);
  c.rotate(45);
  line(0,-79,0,-23,.38f,rule);
  line(0,23,0,79,.38f,rule);
  pen.setStyle(Paint.Style.FILL);
  pen.setColor(bg);pen.setTypeface(mono);pen.setTextSize(4.1f);
  if(lettering){
  c.drawText(info.engraving,-56-pen.measureText(info.engraving)/2,1.5f,pen);
  c.drawText("3",42,1.5f,pen);
  pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(.35f);
  c.drawCircle(50,0,1.7f,pen);c.drawCircle(52,0,1.7f,pen);
  c.drawRect(58,-3,64,3,pen);
  pen.setStyle(Paint.Style.FILL);c.drawText("M",59.8f,1.5f,pen);
  }
  c.rotate(-45);
  for(int i=0;i<3;i++){
   dot(0,-15,1.2f,0xff999999);dot(-.22f,-15.2f,.72f,0xffeeeeee);
   c.rotate(120);
  }
  dot(0,0,11.8f,0xff999999);dot(0,0,11,bg);
  c.restore();
 }
 private void disc(float x,float y){
  c.save();c.translate(x,y);
  if(mode==view.modes.length){monoDisc();c.restore();return;}
  dot(0,0,85,0xffa6a6a6);
  if(current!=null&&mode!=1){drawDesign();dot(0,0,12,bg);c.restore();return;}
  c.rotate(view.angle);
  face.setShader(silver);c.drawCircle(0,0,84,face);face.setShader(null);
  Bitmap b=info.artwork;
  if(b!=null){
   if(b!=lastArt){
    lastArt=b;
    BitmapShader shader=new BitmapShader(b,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
    Matrix m=new Matrix();float k=162f/Math.min(b.getWidth(),b.getHeight());
    m.setScale(k,k);m.postTranslate(-b.getWidth()*k/2,-b.getHeight()*k/2);
    shader.setLocalMatrix(m);art.setShader(shader);
   }
   c.drawCircle(0,0,81,art);
  }
  dot(0,0,24,0x88686868);face.setShader(silver);c.drawCircle(0,0,22,face);face.setShader(null);
  dot(0,0,18,0xffe2e1de);dot(0,0,11,0xffb6b6b6);dot(0,0,10,bg);
  c.restore();
 }
 private Bitmap lastArt;
 private final Paint art=new Paint(7);
 private void triangle(float x,float y,float sign,int color){
  path.reset();path.moveTo(x+sign*8,y);path.lineTo(x-sign*6,y-9);path.lineTo(x-sign*6,y+9);
  path.close();pen.setColor(color);c.drawPath(path,pen);
 }
 private void controls(boolean on){
  for(int i=-1;i<=1;i+=2){
   float x=180+i*72;
   triangle(x,0,i,fg);line(x+i*9,-9,x+i*9,9,3,fg);
  }
  dot(180,0,28,fg);
  if(on){for(int x:new int[]{175,185})line(x,-10,x,10,5,bg);}
  else triangle(181,0,1,bg);
  int a=shuffle?accent:fg,b=repeat?accent:fg;
  for(int i:new int[]{-1,1}){
   path.reset();path.moveTo(28,i*7);path.cubicTo(40,i*7,39,-i*7,50,-i*7);
   path.moveTo(46,-i*7-4);path.lineTo(51,-i*7);path.lineTo(46,-i*7+4);
   pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(2.2f);pen.setColor(a);c.drawPath(path,pen);
   c.save();c.translate(320,0);c.scale(i,i);
   path.reset();path.moveTo(-11,2);path.quadTo(-12,-7,-5,-7);path.lineTo(10,-7);
   path.moveTo(6,-11);path.lineTo(11,-7);path.lineTo(6,-3);
   pen.setColor(b);c.drawPath(path,pen);c.restore();pen.setStyle(Paint.Style.FILL);
  }
  if(repeat)text("1",317,4,10,mono,10);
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
  long now=SystemClock.uptimeMillis();
  if(spinning&&(live==null||live.scratching!=vinyl||current!=song))endSpin(false);
  if(on&&!spinning)view.angle=(view.angle+Math.min(50,now-view.last)*.028f*view.speed)%360;
  view.last=now;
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
  line(0,0,360,0,.65f,rule);line(198,0,198,row,.65f,rule);
  disc(99,row/2);
  float step=row/5;
  text(info.format,215,step*.7f,15,regular,132);
  text(info.channels,215,step*1.7f,15,regular,132);
  text(info.rate,215,step*2.7f,15,mono,132);
  text(info.depth,215,step*3.7f,15,mono,132);
  for(int i=1;i<=4;i++)line(215,i*step,344,i*step,.5f,rule);
  dot(220,step*4.5f,5,accent);text(on?"PLAYING":"PAUSED",235,step*4.5f+5,14,mono,110);
  c.translate(0,row);line(0,0,360,0,.65f,rule);
  int d=live!=null&&live.ready?live.duration():info.duration;
  int t=spinning?(int)positionMs:seek>=0?(int)(seek*d):live!=null&&live.ready?Math.min(d,live.position()):0;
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
  if(on||fading||spinning)view.postInvalidateOnAnimation();else view.postInvalidateDelayed(200);
 }
 private String track="",next="",elapsed="",remaining="";
 private int second=-1,length=-1,number=-1,total=-1;
 private Song upcoming;
 private void refreshLabels(){
  if(total!=songs.size()||number!=index){
   total=songs.size();number=index;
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
   return Math.hypot(x-99,local+row/2)<=85?3:-1;
  }
  if(local<58)return 4;
  if(local<142)return 5+Math.min(4,(int)(x/72));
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
   else live.audio.abandonAudioFocusRequest(live.focus);
  }
  if(!commit)view.angle=anchorAngle;
  view.invalidate();
 }
 private boolean spin(MotionEvent e,float x,float y,int action){
  double dx=x-(landscape?459:99),dy=y-(landscape?95:359+extra*.79f);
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
    if(!wasPlaying&&live.audio.requestAudioFocus(live.focus)!=android.media.AudioManager.AUDIOFOCUS_REQUEST_GRANTED){down=-1;return true;}
    startMs=live.position();positionMs=startMs;anchorAngle=view.angle;
    live.scratching=vinyl;spinning=true;
    if(wasPlaying)live.mp.pause();
    vinyl.start(current.uri,startMs);turn=travel;
   }
   view.angle=(float)((view.angle+turn+360)%360);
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
 private int down=-1;
 boolean touch(MotionEvent e){
  float x=(e.getX()-left)/unit,y=(e.getY()-top)/unit;
  int action=e.getActionMasked(),target=hit(x,y);
  if(action==MotionEvent.ACTION_DOWN)down=target;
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
