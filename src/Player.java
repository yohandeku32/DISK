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
  Song(Uri u,String t,String a){uri=u;title=t;artist=a;}
  public String toString(){return title+"\n"+artist;}
 }
 static List<Song> songs=new ArrayList<>();
 static int index;
 static Player live;
 MediaPlayer mp;
 MediaSession session;
 AudioManager audio;
 AudioFocusRequest focus;
 boolean ready,resume;
 BroadcastReceiver noisy=new BroadcastReceiver(){public void onReceive(Context c,Intent i){pause();}};
 public IBinder onBind(Intent i){return null;}
 public void onCreate(){
  live=this;
  audio=getSystemService(AudioManager.class);
  focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setOnAudioFocusChangeListener(change->{
   if(change<0){boolean was=playing();pause();resume=was&&change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT;}
   else if(resume)play();
  }).build();
  registerReceiver(noisy,new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
  getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("disk","Musik",2));
  session=new MediaSession(this,"DISK");
  session.setCallback(new MediaSession.Callback(){
   public void onPlay(){play();}
   public void onPause(){pause();}
   public void onSkipToNext(){open(index+1);}
   public void onSkipToPrevious(){open(index-1);}
   public void onSeekTo(long p){seek((int)p);}
   public void onStop(){stopSelf();}
  });
  session.setActive(true);
 }
 public int onStartCommand(Intent i,int flags,int id){
  if(songs.isEmpty()){stopSelf();return START_NOT_STICKY;}
  int n=i.getIntExtra("song",-1);
  if(n>=0||mp==null)open(n<0?index:n);
  else if(playing())pause();else play();
  return START_NOT_STICKY;
 }
 boolean playing(){return ready&&mp.isPlaying();}
 void open(int n){
  ready=resume=false;
  if(mp!=null)mp.release();
  index=Math.floorMod(n,songs.size());
  mp=new MediaPlayer();
  update();
  try{
   mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
   mp.setDataSource(this,songs.get(index).uri);
   mp.setOnPreparedListener(p->{if(mp==p){ready=true;play();}});
   mp.setOnCompletionListener(p->{if(p==mp)open(index+1);});
   mp.setOnErrorListener((p,a,b)->{if(mp==p)fail();return true;});
   mp.prepareAsync();
  }catch(Exception e){fail();}
 }
 void fail(){ready=false;android.widget.Toast.makeText(this,"Lagu tidak bisa diputar",0).show();stopSelf();}
 void play(){if(!ready)return;resume=false;if(audio.requestAudioFocus(focus)==1)mp.start();update();}
 void pause(){resume=false;if(playing()){mp.pause();update();}}
 void seek(int p){if(ready){mp.seekTo(p);update();}}
 void update(){
  Song s=songs.get(index);
  session.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,s.title).putString(MediaMetadata.METADATA_KEY_ARTIST,s.artist).putLong(MediaMetadata.METADATA_KEY_DURATION,ready?mp.getDuration():0).build());
  session.setPlaybackState(new PlaybackState.Builder().setActions(2|4|16|32|256|512).setState(playing()?3:ready?2:6,ready?mp.getCurrentPosition():0,playing()?1:0).build());
  PendingIntent pi=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
  Notification note=new Notification.Builder(this,"disk").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(s.title).setContentText(s.artist).setContentIntent(pi).setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken())).addAction(playing()?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,playing()?"Jeda":"Putar",PendingIntent.getService(this,0,new Intent(this,Player.class),PendingIntent.FLAG_IMMUTABLE)).build();
  startForeground(1,note);
 }
 public void onDestroy(){
  live=null;ready=false;unregisterReceiver(noisy);audio.abandonAudioFocusRequest(focus);
  if(mp!=null)mp.release();session.release();super.onDestroy();
 }
}