package id.deku.disk;
import android.app.*;
import android.content.*;
import android.media.*;
import android.media.session.*;
import android.net.Uri;
import android.os.*;
import java.util.*;
public class Player extends Service {
 static class Song {
  Uri uri; String title,artist;
  final int length;
  Song(Uri u,String t,String a,int ms){uri=u;title=t==null?"—":t;artist=a==null?"—":a;length=ms;}
  public String toString(){return title+"\n"+artist;}
 }
 static List<Song> songs=new ArrayList<>();
 static int index;
 static boolean shuffle,repeat;
 static int queued=-1;
 static final ArrayDeque<Integer> history=new ArrayDeque<>();
 static void resetOrder(){queued=-1;history.clear();}
 static int nextIndex(){
  int n=songs.size();
  if(n<2)return 0;
  if(!shuffle)return (index+1)%n;
  if(queued<0||queued>=n||queued==index)
   queued=(index+1+new Random().nextInt(n-1))%n;
  return queued;
 }
 static int previousIndex(){
  if(shuffle&&!history.isEmpty())return history.removeLast();
  return Math.floorMod(index-1,Math.max(1,songs.size()));
 }
 static Player live;
 org.videolan.libvlc.LibVLC engine;
 org.videolan.libvlc.MediaPlayer mp;
 ParcelFileDescriptor fd;
 boolean active,wanted;
 int duration(){return ready?(int)Math.max(0,mp.getLength()):0;}
 int position(){return ready?(int)Math.max(0,mp.getTime()):0;}
 Vinyl scratching;
 void stopScratch(){
  if(scratching!=null){scratching.stop();scratching=null;}
 }
 void closeTrack(){
  stopScratch();
  active=ready=wanted=false;resumedAt=-1;
  if(mp!=null){mp.setEventListener(null);mp.release();mp=null;}
  if(fd!=null){try{fd.close();}catch(java.io.IOException ignored){}fd=null;}
 }
 MediaSession session;
 AudioManager audio;
 AudioFocusRequest focus;
 boolean ready,resume,focused;
 long resumedAt=-1;
 int resumePosition;
 boolean acquireFocus(){
  if(!focused)focused=audio.requestAudioFocus(focus)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
  return focused;
 }
 void releaseFocus(){
  focused=false;
  audio.abandonAudioFocusRequest(focus);
 }
 void toggle(){
  if(wanted)pause();else play();
 }
 BroadcastReceiver noisy=new BroadcastReceiver(){public void onReceive(Context c,Intent i){pause();}};
 public IBinder onBind(Intent i){return null;}
 public void onCreate(){
  engine=new org.videolan.libvlc.LibVLC(this,new ArrayList<>(Arrays.asList("--no-video")));
  live=this;
  audio=getSystemService(AudioManager.class);
  focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setOnAudioFocusChangeListener(change->{
   focused=change>0;
   if(change<0){boolean was=wanted;pause();resume=was&&change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT;}
   else if(resume)play();
  }).build();
  registerReceiver(noisy,new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
  getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("disk","Musik",2));
  session=new MediaSession(this,"DISK");
  session.setCallback(new MediaSession.Callback(){
   public void onPlay(){play();}
   public void onPause(){pause();}
   public void onSkipToNext(){open(nextIndex());}
   public void onSkipToPrevious(){open(previousIndex());}
   public void onSeekTo(long p){seek((int)p);}
   public void onStop(){stopSelf();}
  });
  session.setActive(true);
 }
 public int onStartCommand(Intent i,int flags,int id){
  if(songs.isEmpty()){stopSelf();return START_NOT_STICKY;}
  int n=i.getIntExtra("song",-1);
  if(n>=0||mp==null)open(n<0?index:n);
  else toggle();
  return START_NOT_STICKY;
 }
 boolean playing(){return active;}
 void open(int n){
  closeTrack();resume=false;
  if(n!=index){
   if(shuffle&&n==queued){history.addLast(index);if(history.size()>100)history.removeFirst();}
   queued=-1;
  }
  index=Math.floorMod(n,songs.size());
  update();
  try{
   fd=getContentResolver().openFileDescriptor(songs.get(index).uri,"r");
   if(fd==null)throw new java.io.IOException("Audio unavailable");
   org.videolan.libvlc.MediaPlayer current=new org.videolan.libvlc.MediaPlayer(engine);
   mp=current;
   org.videolan.libvlc.Media track=new org.videolan.libvlc.Media(engine,fd.getFileDescriptor());
   try{track.addOption(":no-video");track.addOption(":file-caching=150");current.setMedia(track);}finally{track.release();}
   current.setEventListener(event->{
    if(current!=mp)return;
    switch(event.type){
     case org.videolan.libvlc.MediaPlayer.Event.Playing:
      ready=true;
      if(!wanted||scratching!=null){current.pause();active=false;}
      else active=true;
      update();break;
     case org.videolan.libvlc.MediaPlayer.Event.TimeChanged:
      if(resumedAt>=0&&wanted&&scratching==null&&current.getTime()>resumePosition){
       android.util.Log.i("DISK","Resume to advancing clock ms="+(SystemClock.elapsedRealtime()-resumedAt));
       resumedAt=-1;
      }
      break;
     case org.videolan.libvlc.MediaPlayer.Event.Paused:
      if(wanted&&scratching==null){
       // A delayed pause acknowledgement must not override a newer play.
       if(!current.isPlaying())current.play();
       break;
      }
      active=false;update();break;
     case org.videolan.libvlc.MediaPlayer.Event.LengthChanged:
      if(ready)update();break;
     case org.videolan.libvlc.MediaPlayer.Event.EndReached:
      open(repeat?index:nextIndex());break;
     case org.videolan.libvlc.MediaPlayer.Event.EncounteredError:
      fail();break;
    }
   });
   play();
  }catch(Exception e){android.util.Log.e("DISK","Open audio",e);fail();}
 }
 void fail(){closeTrack();android.widget.Toast.makeText(this,"Tidak dapat membaca audio. Periksa izin atau berkas lagu.",0).show();stopSelf();}
 void play(){
  stopScratch();
  resume=false;
  if(mp==null)return;
  if(!acquireFocus()){
   wanted=false;
   android.widget.Toast.makeText(this,"Audio sedang digunakan aplikasi lain",0).show();
   return;
  }
  if(ready){
   resumePosition=position();
   resumedAt=SystemClock.elapsedRealtime();
  }
  wanted=true;
  mp.play();
 }
 void pause(){
  stopScratch();resume=false;resumedAt=-1;
  boolean pending=wanted;
  wanted=false;
  if(mp!=null&&(active||pending)){
   if(active||ready)mp.pause();
   active=false;update();
  }
 }
 void seek(int p){stopScratch();if(ready){mp.setTime(p);update();}}
 void update(){
  Song s=songs.get(index);
  session.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,s.title).putString(MediaMetadata.METADATA_KEY_ARTIST,s.artist).putLong(MediaMetadata.METADATA_KEY_DURATION,ready?duration():0).build());
  session.setPlaybackState(new PlaybackState.Builder().setActions(2|4|16|32|256|512).setState(playing()?3:ready?2:6,ready?position():0,playing()?1:0).build());
  PendingIntent pi=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
  Notification note=new Notification.Builder(this,"disk").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(s.title).setContentText(s.artist).setContentIntent(pi).setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken())).addAction(playing()?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,playing()?"Jeda":"Putar",PendingIntent.getService(this,0,new Intent(this,Player.class),PendingIntent.FLAG_IMMUTABLE)).build();
  startForeground(1,note);
 }
 public void onDestroy(){
  live=null;ready=false;unregisterReceiver(noisy);releaseFocus();
  closeTrack();engine.release();session.release();super.onDestroy();
 }
}