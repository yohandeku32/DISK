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
 final String[] names={"Classic Black","Crystal Clear","Studio Silver","Sunset '79","Arctic White","Smoke Amber"};
 final int[] bodies={0xff202020,0xffbac9c9,0xffbbbbba,0xff202020,0xfffaf9f2,0xff60391d};
 final int[] hubs={0xfffff6e2,0xff14dadf,0xffdcdcdc,0xffff850d,0xfffbfaf6,0xffefb358};
 final String[] keys={"|◀","◀◀","▶","Ⅱ","■","▶▶","▶|"};
 final String[] labels={"PREV","REW","PLAY","PAUSE","STOP","FF","NEXT"};
 static final int paper=0xfff8f3e6,black=0xff111110,red=0xffdf2115;
 int skin,down=-1,anchorMs;
 long anchorTime;
 float scale,left,top,preview=-1,startY,initial,shown;
 long last,held;
 boolean moving;
 Object track;
 Kasetip(Main h,Main.Panel v){
  host=h;view=v;audio=h.getSystemService(AudioManager.class);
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
   "Tema pemutar","Desain kaset • "+names[skin],"Spektrum audio","Koleksi musik","Favorit","Pindai ulang dan hentikan musik"},
   (d,i)->{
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
 void screw(Canvas c,int x,int y){
  dot(c,x,y,5,black);dot(c,x,y,3,0xffb4afa5);
  box(c,x-2,y-.5f,4,1,0,black);box(c,x-.5f,y-2,1,4,0,black);
 }
 void reel(Canvas c,int x,float fill,int sign){
  float r=radius(fill);
  dot(c,x,314,r,black);
  for(float i=23;i<r;i+=2){
   pen.setColor(0xff352c25);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(.55f);
   c.drawCircle(x,314,i,pen);pen.setStyle(Paint.Style.FILL);
  }
  c.save();c.rotate(sign*degrees(fill),x,314);
  dot(c,x,314,22,black);dot(c,x,314,20,hubs[skin]);dot(c,x,314,13,black);
  for(int i=0;i<6;i++){
   box(c,x-2,299,4,6,1,hubs[skin]);dot(c,x,297,1.6f,0x65000000);
   c.rotate(60,x,314);
  }
  c.restore();
 }
 void cassette(Canvas c,float p){
  box(c,11,203,338,214,8,black);box(c,12,204,336,212,7,paper);
  box(c,21,214,318,196,12,0xffaba69d);
  box(c,21,211,318,196,12,black);box(c,23,213,314,192,11,bodies[skin]);
  if(skin==2)for(int i=216;i<401;i+=2)box(c,27,i,306,.7f,0,0x40ffffff);
  if(skin==1||skin==5){
   for(int i=0;i<6;i++)box(c,32+i*53,224,31,156,5,0x27ffffff);
   for(int i=0;i<2;i++){dot(c,49+i*262,376,11,black);dot(c,49+i*262,376,8,hubs[skin]);}
  }
  box(c,45,221,270,39,4,paper);
  for(int i=0;i<3;i++)box(c,54,231+i*8,252,.6f,0,0xffb5ac9b);
  box(c,45,253,270,2,0,red);
  if(skin==3||skin==4){
   for(int i=0;i<4;i++)box(c,23,264+i*22,314,22,0,
    skin==4?(i%2==0?0xff29678b:0xff89c4df):(0xffffbd17-i*0x183700));
  }
  box(c,47,261,266,106,8,0xff423932);
  box(c,50,264,260,100,6,skin==5?0xff906336:0xff928b80);
  reel(c,116,1-p,-1);reel(c,244,p,1);
  box(c,54,277,252,3,1,0x22ffffff);
  box(c,73,373,214,34,7,0x66000000);
  for(int i=0;i<4;i++)dot(c,105+i*50,392,6,black);
  screw(c,34,225);screw(c,326,225);screw(c,34,392);screw(c,326,392);
 }
 void dial(Canvas c,int x,float v,String name){
  dot(c,x,643,22,black);dot(c,x,643,20,paper);dot(c,x,643,19,black);
  c.save();c.rotate(-135,x,643);
  for(int i=0;i<=10;i++){box(c,x-.5f,614,1,5,0,black);c.rotate(27,x,643);}
  c.restore();c.save();c.rotate(270*v-135,x,643);
  box(c,x-1,625,2,10,0,paper);c.restore();label(c,name,x,681,9,black);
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
  c.drawColor(paper);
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
  label(c,"DISK",42,33,24,black);dot(c,139,27,3,on?red:black);label(c,"KASETIP",185,32,15,black);
  label(c,"⚙",332,35,24,black);
  box(c,0,48,360,1,0,black);box(c,11,59,338,132,5,black);
  for(int i=0;i<17;i++)box(c,18+20*i,80,.5f,88,0,0x55ffffff);
  for(int i=0;i<6;i++)box(c,18,82+i*17,324,.5f,0,0x55ffffff);
  Spectrum spec=view.swiss.spectrum;
  label(c,spec.mode==3?"OFF":host.allowed?"FREQUENCY SPECTRUM":"KETUK UNTUK IZIN SPEKTRUM",180,74,9,paper);
  spec.draw(c,on,167,83,paper,red);
  label(c,"60          150          400          1K          2.4K          6K          15K",180,183,9,paper);
  cassette(c,p);
  label(c,song==null?host.status:song.title,180,446,21,black);
  if(song!=null)label(c,song.artist,180,467,14,black);
  box(c,19,492,322,1,0,black);
  for(int i=0;i<=40;i++)box(c,19+i*8,492-(i%5==0?9:4),1,i%5==0?9:4,0,black);
  box(c,18+320*p,478,3,21,0,red);
  label(c,time((int)(duration*p)),37,512,11,black);label(c,time(duration),321,512,11,black);
  box(c,11,537,338,52,3,black);
  for(int i=0;i<7;i++){
   int x=12+i*48;
   boolean locked=down==i||i==2&&on||i==3&&ready&&!on&&ms>0;
   int y=locked?545:538;
   label(c,labels[i],x+23,532,9,black);
   box(c,x,y,46,586-y,2,locked?0xffd1c9b9:0xffaca492);
   box(c,x,y,46,locked?39:41,2,locked?0xffddd5c5:paper);
   if(locked)box(c,x+15,y+2,16,2,1,red);
   label(c,keys[i],x+23,y+26,16,i==4?red:black);
  }
  box(c,0,602,360,1,0,black);box(c,77,612,206,63,4,black);
  meter(c,130,spec.meter(0),"LOW");meter(c,230,spec.meter(24),"HIGH");
  dial(c,39,(float)volume()/max(),"VOLUME");dial(c,321,p,"SEEK");
  box(c,0,692,360,1,0,black);
  label(c,"KOLEKSI",45,721,11,black);label(c,"ACAK",135,721,11,shuffle?red:black);
  label(c,"ULANG",225,721,11,repeat?red:black);
  label(c,"♥",315,723,19,song!=null&&host.prefs.getBoolean(song.uri.toString(),false)?red:black);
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
