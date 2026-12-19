package id.deku.disk;

import android.app.AlertDialog;
import android.graphics.*;
import android.media.AudioManager;
import android.os.SystemClock;
import android.view.*;
import static id.deku.disk.Player.*;
import static id.deku.disk.Tape.*;

final class Kasetip {
 final Main host;
 final Main.Panel view;
 final AudioManager audio;
 final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
 final String[] names={"Mono","Blueprint","Signal","Sunset","Mint","Racing"};
 final int[] bodies={0xff171717,0xff0024cc,0xfffafafa,0xff161616,0xffacebcc,0xff303030};
 final int[] hubs={0xfff8f3e6,0xfff8f3e6,0xfff8f3e6,0xffff8000,0xffacebcc,0xffffdd00};
 final String[] keys={"|◀","◀◀","▶","Ⅱ","■","▶▶","▶|"};
 final String[] labels={"PREV","REW","PLAY","PAUSE","STOP","FF","NEXT"};
 static final int paper=0xfff8f3e6,black=0xff111110,red=0xffdf2115;
 final String[] modes={"Light","Dark","AMOLED"};
 int mode,fg;
 int skin,down=-1,anchorMs;
 long anchorTime;
 float scale,left,top,preview=-1,startY,initial,shown;
 long last,held;
 boolean moving;
 Object track;
 Kasetip(Main h,Main.Panel v){
  host=h;view=v;audio=h.getSystemService(AudioManager.class);
  mode=h.prefs.getInt("tape.appearance",0);
  skin=h.prefs.getInt("tape.skin",0);
  pen.setTextAlign(Paint.Align.CENTER);
 }
 void skins(){
  new AlertDialog.Builder(host).setTitle("Desain Kasetip").setSingleChoiceItems(names,skin,(d,i)->{
   skin=i;host.prefs.edit().putInt("tape.skin",i).apply();d.dismiss();view.invalidate();
  }).show();
 }
 void settings(){
  new AlertDialog.Builder(host).setTitle("Kasetip").setItems(new String[]{
   "Tema pemutar","Desain kaset • "+names[skin],"Spektrum audio","Koleksi musik","Favorit","Pindai ulang dan hentikan musik","Tampilan Kasetip • "+modes[mode]},
   (d,i)->{
    if(i==6)new AlertDialog.Builder(host).setTitle("Tampilan Kasetip")
     .setSingleChoiceItems(modes,mode,(dialog,n)->{
      mode=n;host.prefs.edit().putInt("tape.appearance",n).apply();
      dialog.dismiss();view.invalidate();
     }).show();
    if(i==0)view.chooseTheme();
    if(i==1)skins();
    if(i==2)view.spectrumMenu();
    if(i==3||i==4)host.library(i==4);
    if(i==5){host.stopService(new android.content.Intent(host,Player.class));view.postDelayed(host::scan,350);}
   }).show();
 }
 void box(Canvas c,float x,float y,float w,float h,float r,int color){
  pen.setColor(color);c.drawRoundRect(x,y,x+w,y+h,r,r,pen);
 }
 void dot(Canvas c,float x,float y,float r,int color){
  pen.setColor(color);c.drawCircle(x,y,r,pen);
 }
 void label(Canvas c,String s,float x,float y,float size,int color){
  if(s==null)return;
  pen.setColor(color);pen.setTextSize(size);pen.setFakeBoldText(size>=16);
  int n=pen.breakText(s,true,316,null);
  c.drawText(s,0,n,x,y,pen);
 }
 final Path edge=new Path();
 final RectF rect=new RectF();
 void outline(Canvas c,int color,float width){
  pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(width);pen.setColor(color);
  c.drawPath(edge,pen);pen.setStyle(Paint.Style.FILL);
 }
 void stripe(Canvas c,int x,int y,int color,int w){
  c.save();c.rotate(45,x,y);box(c,x-w/2f,y-90,w,180,0,color);c.restore();
 }
 void printFace(Canvas c){
  switch(skin){
   case 0:
    box(c,16,20,288,142,5,paper);
    for(int i=0;i<3;i++)box(c,27,34+i*11,266,1.6f,0,black);
    box(c,20,125,280,18,0,0xffff4211);
    box(c,27,149,266,1.5f,0,black);break;
   case 1:
    edge.reset();edge.moveTo(28,157);edge.lineTo(15,100);
    edge.quadTo(9,41,68,31);edge.lineTo(134,24);edge.lineTo(186,24);
    edge.lineTo(252,31);edge.quadTo(311,41,305,100);edge.lineTo(292,157);edge.close();
    outline(c,paper,2);
    for(int i=0;i<4;i++){
     int x=i==0?28:i==1?134:i==2?186:292,y=i==0||i==3?151:24;
     dot(c,x,y,11,paper);dot(c,x,y,9,bodies[1]);dot(c,x,y,5,paper);dot(c,x,y,3,bodies[1]);
    }
    break;
   case 2:
    dot(c,85,84,77,0xffef1019);dot(c,320,87,60,black);
    box(c,0,157,320,4,0,0xffef1019);break;
   case 3:
    for(int i=0;i<4;i++){
     int r=83-i*13;
     edge.reset();edge.moveTo(120,86-r);edge.lineTo(99,86-r);
     edge.arcTo(99-r,86-r,99+r,86+r,-90,-180,false);
     edge.lineTo(322,86+r);
     outline(c,sunset[i],14);
    }
    break;
   case 4:
    box(c,14,18,292,144,7,black);
    c.save();rect.set(15,19,305,161);edge.reset();edge.addRoundRect(rect,6,6,Path.Direction.CW);c.clipPath(edge);
    c.drawColor(paper);
    stripe(c,49,49,teal,18);stripe(c,72,49,teal,8);
    stripe(c,259,130,teal,18);stripe(c,282,130,teal,8);c.restore();break;
   case 5:
    for(int i=0;i<32;i++){
     int h=i%5==0?16:7;
     box(c,18+i*6.5f,45-h,1.5f,h,0,hubs[5]);
     if(i<25)box(c,18+i*6.5f,138,1.5f,h,0,hubs[5]);
    }
    c.save();c.rotate(26,257,92);
    box(c,226,-80,24,340,0,hubs[5]);box(c,259,-80,24,340,0,hubs[5]);c.restore();break;
  }
 }
 final int[] sunset={paper,0xffc51200,0xffff7900,0xffffcf00};
 static final int teal=0xff005958;
 void wheel(Canvas c,int x,float angle){
  c.save();c.translate(x,92);c.rotate(angle);
  dot(c,0,0,21,black);dot(c,0,0,16,hubs[skin]);
  for(int i=0;i<6;i++){box(c,-2,-18,4,6,0,black);c.rotate(60);}
  c.restore();
 }
 void cassette(Canvas c,float p,float songProgress){
  c.save();c.translate(20,207);
  box(c,0,0,320,206,12,black);
  rect.set(2,2,318,204);edge.reset();edge.addRoundRect(rect,10,10,Path.Direction.CW);
  c.save();c.clipPath(edge);c.drawColor(bodies[skin]);printFace(c);c.restore();
  float a=radius(1-p),b=radius(p);
  if(skin==1){
   dot(c,88,92,a+2,paper);dot(c,88,92,a,black);
   dot(c,232,92,b+2,paper);dot(c,232,92,b,black);
  }else{
   box(c,62,66,196,52,26,black);
   box(c,64,68,192,48,24,skin==0?black:skin==4?bodies[4]:paper);
  }
  // Mask the winding packs behind the narrow opening in the printed shell.
  box(c,111,72,98,40,3,paper);box(c,112,73,96,38,3,black);
  c.save();c.clipRect(114,75,206,109);c.drawColor(paper);
  dot(c,88,92,a,black);dot(c,232,92,b,black);c.restore();
  // Reel speed remains visible even in very large libraries.
  wheel(c,88,-degrees(1-p)+songProgress*3600);
  wheel(c,232,degrees(p)+songProgress*3600);
  int ink=skin==2||skin==4?black:paper;
  edge.reset();edge.moveTo(65,204);edge.lineTo(76,167);edge.lineTo(244,167);edge.lineTo(255,204);
  outline(c,ink,1.2f);
  for(int i=0;i<4;i++){
   int x=94+i*44,r=i==0||i==3?8:3;
   box(c,x-8,181,16,16,r,ink);box(c,x-6.5f,182.5f,13,13,r,paper);
   x=i%2==0?14:306;int y=i<2?14:192;
   dot(c,x,y,8,black);dot(c,x,y,6.5f,paper);
   box(c,x-4,y-1,8,2,0,black);box(c,x-1,y-4,2,8,0,black);
  }
  c.restore();
 }
 void dial(Canvas c,int x,float v,String name){
  dot(c,x,643,22,black);dot(c,x,643,20,paper);dot(c,x,643,19,black);
  c.save();c.rotate(-135,x,643);
  for(int i=0;i<=10;i++){box(c,x-.5f,614,1,5,0,fg);c.rotate(27,x,643);}
  c.restore();c.save();c.rotate(270*v-135,x,643);
  box(c,x-1,625,2,10,0,paper);c.restore();label(c,name,x,681,9,fg);
 }
 void meter(Canvas c,int x,float v,String name){
  c.save();c.rotate(-47,x,666);
  for(int i=0;i<=16;i++){box(c,x-.6f,616,1.2f,i%4==0?8:4,0,i>12?red:paper);c.rotate(94/16f,x,666);}
  c.restore();label(c,name,x,647,8,paper);
  c.save();c.rotate(-47+94*v,x,666);box(c,x-.7f,618,1.4f,48,0,paper);c.restore();dot(c,x,666,6,paper);
 }
 int volume(){return audio.getStreamVolume(AudioManager.STREAM_MUSIC);}
 int max(){return Math.max(1,audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));}
 String time(int ms){int s=ms/1000;return s/60+":"+(s%60<10?"0":"")+s%60;}
 void draw(Canvas c){
  boolean dark=mode!=0;
  fg=dark?0xfff4f2ec:black;
  int surface=mode==2?Color.BLACK:dark?0xff202124:paper;
  int panel=mode==2?Color.BLACK:black;
  int rule=dark?0xff646668:black;
  int accent=dark?0xffff6158:red;
  c.drawColor(surface);
  scale=Math.min(view.getWidth()/360f,view.getHeight()/740f);
  left=(view.getWidth()-360*scale)/2;top=(view.getHeight()-740*scale)/2;
  c.save();c.translate(left,top);c.scale(scale,scale);
  Song song=songs.isEmpty()?null:songs.get(index);
  boolean ready=live!=null&&live.ready,on=ready&&live.playing();
  int duration=ready?live.duration():0,ms=ready?live.position():0;
  long now=SystemClock.uptimeMillis();
  float dt=Math.min(100,now-last);last=now;
  Object current=ready?live.mp:null;
  if(track!=current){cancel();track=current;shown=ms;anchorMs=ms;anchorTime=now;}
  if((down==1||down==5)&&now-held>350&&duration>0){
   moving=true;preview=clamp((preview<0?ms/(float)duration:preview)+(down==1?-1:1)*dt*12/duration);
  }
  // Interpolate sparse LibVLC time callbacks without running ahead during buffering.
  if(ms!=anchorMs||!on){anchorMs=ms;anchorTime=now;}
  float target=ms+Math.min(350,now-anchorTime);
  if(on&&Math.abs(ms-shown)<450)shown=Math.max(shown,Math.min(target+45,shown+dt*1.05f));
  else shown=ms;
  float p=preview>=0?preview:duration>0?clamp(shown/duration):0;
  label(c,"DISK",42,33,24,fg);dot(c,139,27,3,on?accent:rule);label(c,"KASETIP",185,32,15,fg);
  label(c,"⚙",332,35,24,fg);
  box(c,0,48,360,1,0,rule);box(c,11,59,338,132,5,panel);
  for(int i=0;i<17;i++)box(c,18+20*i,80,.5f,88,0,0x55ffffff);
  for(int i=0;i<6;i++)box(c,18,82+i*17,324,.5f,0,0x55ffffff);
  Spectrum spec=view.swiss.spectrum;
  label(c,spec.mode==3?"OFF":host.allowed?"FREQUENCY SPECTRUM":"KETUK UNTUK IZIN SPEKTRUM",180,74,9,paper);
  spec.draw(c,on,167,83,paper,accent);
  label(c,"60          150          400          1K          2.4K          6K          15K",180,183,9,paper);
  cassette(c,collection(index,songs.size(),p),p);
  if(song!=null)label(c,(index+1)+" / "+songs.size(),180,512,11,fg);
  label(c,song==null?host.status:song.title,180,446,21,fg);
  if(song!=null)label(c,song.artist,180,467,14,fg);
  box(c,19,492,322,1,0,fg);
  for(int i=0;i<=40;i++)box(c,19+i*8,492-(i%5==0?9:4),1,i%5==0?9:4,0,fg);
  box(c,18+320*p,478,3,21,0,accent);
  label(c,time((int)(duration*p)),37,512,11,fg);label(c,time(duration),321,512,11,fg);
  box(c,11,537,338,52,3,panel);
  for(int i=0;i<7;i++){
   int x=12+i*48;
   boolean locked=down==i||i==2&&on||i==3&&ready&&!on&&ms>0;
   int y=locked?545:538;
   label(c,labels[i],x+23,532,9,fg);
   box(c,x,y,46,586-y,2,dark?0xff25262a:locked?0xffd1c9b9:0xffaca492);
   box(c,x,y,46,locked?39:41,2,dark?(locked?0xff292a2e:0xff424449):locked?0xffddd5c5:paper);
   if(locked)box(c,x+15,y+2,16,2,1,accent);
   label(c,keys[i],x+23,y+26,16,i==4?accent:fg);
  }
  box(c,0,602,360,1,0,rule);box(c,77,612,206,63,4,panel);
  meter(c,130,spec.meter(0),"LOW");meter(c,230,spec.meter(24),"HIGH");
  dial(c,39,(float)volume()/max(),"VOLUME");dial(c,321,p,"SEEK");
  box(c,0,692,360,1,0,rule);
  label(c,"KOLEKSI",45,721,11,fg);label(c,"ACAK",135,721,11,shuffle?accent:fg);
  label(c,"ULANG",225,721,11,repeat?accent:fg);
  label(c,"♥",315,723,19,song!=null&&host.prefs.getBoolean(song.uri.toString(),false)?accent:fg);
  c.restore();
  if(host.visible){if(on||down>=0)view.postInvalidateOnAnimation();else view.postInvalidateDelayed(180);}
 }
 int hit(float x,float y){
  if(x<0||x>=360||y<0||y>740)return -1;
  if(y<50)return x>298?7:-1;
  if(y<198)return 8;
  if(y<420)return 9;
  if(y<473)return 10;
  if(y<518)return 11;
  if(y<600)return x>=12&&x<348?(int)((x-12)/48):-1;
  if(y<692)return x<76?12:x>284?13:-1;
  return 14+(int)(x/90);
 }
 void cancel(){down=-1;preview=-1;moving=false;}
 boolean touch(MotionEvent e){
  if(scale<=0)return true;
  float x=(e.getX()-left)/scale,y=(e.getY()-top)/scale;
  int action=e.getActionMasked(),key=hit(x,y);
  if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN){
   cancel();view.invalidate();return true;
  }
  if(action==MotionEvent.ACTION_DOWN){
   down=key;held=SystemClock.uptimeMillis();startY=y;
   initial=down==12?(float)volume()/max():live!=null&&live.duration()>0?(float)live.position()/live.duration():0;
   if(down>=0)view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
  }
  if(down<0)return true;
  if(down==11)preview=clamp((x-19)/320);
  if(down==13)preview=clamp(initial+(startY-y)/180);
  if(down==12)audio.setStreamVolume(AudioManager.STREAM_MUSIC,Math.round(max()*clamp(initial+(startY-y)/180)),0);
  if(action==MotionEvent.ACTION_UP){
   int id=down;boolean wind=moving;float dest=preview;cancel();
   if(id==11||id==13||wind){
    if(live!=null&&live.ready&&dest>=0)seekTo((int)(dest*live.duration()));
   }else if(id==key)press(id);
  }
  view.invalidate();return true;
 }
 void seekTo(int ms){
  shown=Math.max(0,Math.min(ms,live.duration()-1));
  live.seek((int)shown);
 }
 void press(int id){
  if(id==7){settings();return;}
  if(id==8){if(view.swiss.spectrum.mode!=3&&!host.allowed)view.askSpectrum();else view.spectrumMenu();return;}
  if(id==9){skins();return;}
  if(id==12)return;
  if(songs.isEmpty()){host.scan();return;}
  switch(id){
   case 0:host.command(previousIndex());break;
   case 1:case 5:
    if(live!=null&&live.ready)seekTo(live.position()+(id==1?-10000:10000));
    break;
   case 2:if(live==null)host.command(index);else if(!live.wanted)live.play();break;
   case 3:if(live!=null)live.pause();break;
   case 4:
    if(live!=null){live.pause();host.stopService(new android.content.Intent(host,Player.class));}
    shown=0;break;
   case 6:host.command(nextIndex());break;
   case 10:case 14:host.library(false);break;
   case 15:shuffle=!shuffle;resetOrder();break;
   case 16:repeat=!repeat;break;
   case 17:
    String k=songs.get(index).uri.toString();
    host.prefs.edit().putBoolean(k,!host.prefs.getBoolean(k,false)).apply();break;
  }
 }
}
