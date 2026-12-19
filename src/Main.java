package id.deku.disk;
import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.provider.MediaStore;
import android.net.Uri;
import android.database.Cursor;
import android.util.Size;
import java.util.*;
import static id.deku.disk.Player.*;
public class Main extends Activity{
 String permission=Build.VERSION.SDK_INT>=33?"android.permission.READ_MEDIA_AUDIO":"android.permission.READ_EXTERNAL_STORAGE";
 String status="Membaca koleksi…";
 Panel panel;
 PlayerStage stage;
 boolean visible,allowed;
 final String record="android.permission.RECORD_AUDIO";
 protected void onResume(){
  super.onResume();visible=true;allowed=checkSelfPermission(record)==0;
  panel.invalidate();
 }
 protected void onPause(){
  visible=false;panel.swiss.endSpin(false);panel.swiss.spectrum.stop();super.onPause();
 }
 protected void onDestroy(){panel.swiss.keys.destroy();panel.swiss.spectrum.destroy();super.onDestroy();}

 SharedPreferences prefs;
 public void onCreate(Bundle b){
  super.onCreate(b);
  prefs=getSharedPreferences("disk",0);
  panel=new Panel();stage=new PlayerStage(this);setContentView(stage);
  stage.post(()->stage.prepare(false));
  getWindow().getDecorView().setSystemUiVisibility(4102);
  if(songs.isEmpty())scan();
 }
 int minimumSeconds(){return prefs.getInt(DurationFilter.KEY,DurationFilter.DEFAULT);}
 long readDuration(Uri uri){
  try(android.media.MediaMetadataRetriever metadata=new android.media.MediaMetadataRetriever()){
   metadata.setDataSource(this,uri);
   return Long.parseLong(metadata.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION));
  }catch(Exception unavailable){return 0;}
 }
 int scanGeneration;
 void scan(){
  if(checkSelfPermission(permission)!=0){requestPermissions(new String[]{permission},1);return;}
  final int minimum=minimumSeconds(),generation=++scanGeneration;
  status="Membaca koleksi…";panel.invalidate();
  new Thread(()->{
   ArrayList<Song> list=new ArrayList<>();
   Uri base=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
   try(Cursor c=getContentResolver().query(base,new String[]{"_id","title","artist","duration"},"is_music!=0 OR lower(_display_name) LIKE '%.flac' OR lower(_display_name) LIKE '%.alac' OR lower(_display_name) LIKE '%.m4a' OR lower(_display_name) LIKE '%.ape' OR lower(_display_name) LIKE '%.wv'",null,"title COLLATE NOCASE")){
    while(c!=null&&c.moveToNext()){
     Uri uri=ContentUris.withAppendedId(base,c.getLong(0));
     long length=c.getLong(3);
     if(length<=0)length=readDuration(uri);
     if(!DurationFilter.accepts(length,minimum))continue;
     list.add(new Song(uri,c.getString(1),c.getString(2),(int)Math.min(Integer.MAX_VALUE,length)));
    }
   }catch(Exception ignored){}
   runOnUiThread(()->{if(isDestroyed()||generation!=scanGeneration)return;
    if(live==null){songs=list;index=0;resetOrder();if(stage.library!=null)stage.library.reload();}
    status="Tidak ada lagu ≥ "+minimum+" detik · Ketuk untuk pindai";panel.invalidate();
   });
  }).start();
 }
 public void onRequestPermissionsResult(int n,String[] p,int[] r){
  if(n==42){allowed=checkSelfPermission(record)==0;panel.invalidate();return;}
  if(checkSelfPermission(permission)==0)scan();else{status="Ketuk untuk izinkan akses musik";panel.invalidate();}
 }
 void command(int n){
  if(n==-1&&live!=null&&live.mp!=null){live.toggle();return;}
  startForegroundService(new Intent(this,Player.class).putExtra("song",n));}

 SwissSettings settingsPage;
 TrackIndex tracks;
 void library(boolean fav){
  panel.swiss.spectrum.stop();
  stage.showList(fav);
  if(!stage.isAttachedToWindow())setContentView(stage);
 }
 void closeLibrary(){
  stage.showPlayer();
  getWindow().getDecorView().setSystemUiVisibility(4102);
  panel.invalidate();
 }
 @Override public void onBackPressed(){
  if(settingsPage!=null)settingsPage.back();else if(tracks!=null)closeLibrary();else super.onBackPressed();
 }
 class Panel extends View{
  Panel(){super(Main.this);}
  final ReelMotion motor=new ReelMotion();
  String time(int ms){return String.format(Locale.US,"%02d:%02d",ms/60000,ms/1000%60);}
  float speed=prefs.getInt("rpm",20)/10f;
  int savedTheme=prefs.getInt("playerTheme",1);
  int theme=savedTheme>=1&&savedTheme<=3?savedTheme:1;
  final Swiss swiss=new Swiss(Main.this,this);
  final String[] themes={"Swiss Light","Swiss Dark","Swiss AMOLED"};
  final String[] styles={"A — Linear","B — Retro Digital","C — Fluid","Off"};
  final String[] accentNames={"Merah klasik","Oranye","Kuning emas","Hijau","Toska","Biru","Ungu","Merah muda"};
  // Light and dark variants keep small dots visible on both backgrounds.
  final int[] paperAccents={0xffef4728,0xffcf5900,0xffa57500,0xff168044,0xff007e82,0xff1565d8,0xff773dd1,0xffcd226c};
  final int[] nightAccents={0xffef4728,0xffff882d,0xffffcf38,0xff48db84,0xff28ddd0,0xff509aff,0xffb088ff,0xffff669e};
  int accentIndex=prefs.getInt("swissAccent",0);
  int customAccent=prefs.getInt("customAccent",0xffef4728);
  int accent(int index){return index==-1?customAccent:(theme==1?paperAccents:nightAccents)[index];}
  void settings(){
   swiss.spectrum.stop();
   settingsPage=new SwissSettings(Main.this);
   setContentView(settingsPage);
   stage.discard();
  }
  protected void onDraw(Canvas c){
    swiss.draw(c,theme,songs.isEmpty()?null:songs.get(index),status);
  }
  final GestureDetector discTaps=new GestureDetector(Main.this,new GestureDetector.SimpleOnGestureListener(){
   public boolean onDown(MotionEvent e){return true;}
   public boolean onSingleTapConfirmed(MotionEvent e){if(!songs.isEmpty())command(-1);return true;}
   public boolean onDoubleTap(MotionEvent e){
    if(songs.isEmpty())return true;
    String k=songs.get(index).uri.toString();boolean like=!prefs.getBoolean(k,false);
    prefs.edit().putBoolean(k,like).apply();
    Toast.makeText(Main.this,like?"Ditambahkan ke favorit":"Dihapus dari favorit",0).show();
    return true;
   }
  });
  public boolean onTouchEvent(MotionEvent e){return swiss.touch(e);}
 }
}
