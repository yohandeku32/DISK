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
 boolean visible,allowed;
 final String record="android.permission.RECORD_AUDIO";
 protected void onResume(){
  super.onResume();visible=true;allowed=checkSelfPermission(record)==0;
  panel.invalidate();
 }
 protected void onPause(){
  visible=false;panel.swiss.endSpin(false);panel.swiss.spectrum.stop();super.onPause();
 }
 protected void onDestroy(){panel.swiss.spectrum.destroy();super.onDestroy();}

 SharedPreferences prefs;
 public void onCreate(Bundle b){
  super.onCreate(b);
  prefs=getSharedPreferences("disk",0);
  panel=new Panel();setContentView(panel);
  getWindow().getDecorView().setSystemUiVisibility(4102);
  if(songs.isEmpty())scan();
 }
 void scan(){
  if(checkSelfPermission(permission)!=0){requestPermissions(new String[]{permission},1);return;}
  status="Membaca koleksi…";panel.invalidate();
  new Thread(()->{
   ArrayList<Song> list=new ArrayList<>();
   Uri base=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
   try(Cursor c=getContentResolver().query(base,new String[]{"_id","title","artist","duration"},"is_music!=0 OR lower(_display_name) LIKE '%.flac' OR lower(_display_name) LIKE '%.alac' OR lower(_display_name) LIKE '%.m4a' OR lower(_display_name) LIKE '%.ape' OR lower(_display_name) LIKE '%.wv'",null,"title COLLATE NOCASE")){
    while(c!=null&&c.moveToNext())list.add(new Song(ContentUris.withAppendedId(base,c.getLong(0)),c.getString(1),c.getString(2),c.getInt(3)));
   }catch(Exception ignored){}
   runOnUiThread(()->{if(isDestroyed())return;
    if(live==null){songs=list;index=0;resetOrder();if(tracks!=null)tracks.reload();}
    status="Belum ada musik · Ketuk untuk pindai";panel.invalidate();
   });
  }).start();
 }
 public void onRequestPermissionsResult(int n,String[] p,int[] r){
  if(n==42){allowed=checkSelfPermission(record)==0;panel.invalidate();return;}
  if(checkSelfPermission(permission)==0)scan();else{status="Ketuk untuk izinkan akses musik";panel.invalidate();}
 }
 void command(int n){startForegroundService(new Intent(this,Player.class).putExtra("song",n));}

 SwissSettings settingsPage;
 TrackIndex tracks;
 void library(boolean fav){
  panel.swiss.spectrum.stop();
  tracks=new TrackIndex(this,fav);
  setContentView(tracks);
 }
 void closeLibrary(){
  tracks=null;
  setContentView(panel);
  getWindow().getDecorView().setSystemUiVisibility(4102);
  panel.invalidate();
 }
 @Override public void onBackPressed(){
  if(settingsPage!=null)settingsPage.back();else if(tracks!=null)closeLibrary();else super.onBackPressed();
 }
 class Panel extends View{
  Panel(){super(Main.this);}
  Paint p=new Paint(7);
  int white=-1;
  float angle;long last;
  void circle(Canvas c,float x,float y,float r,int color){p.setColor(color);c.drawCircle(x,y,r,p);}
  String time(int ms){return String.format(Locale.US,"%02d:%02d",ms/60000,ms/1000%60);}
  void finishPaint(){p.setShader(null);p.setStyle(Paint.Style.FILL);}
  void shade(float a,float b,int... colors){
   p.setShader(new LinearGradient(0,a,0,b,colors,null,Shader.TileMode.CLAMP));
  }
  void rim(Canvas c,float radius,int... colors){
   p.setShader(new SweepGradient(0,0,colors,null));circle(c,0,0,radius,white);finishPaint();
  }
  final Random shuffle=new Random();
  float speed=prefs.getInt("rpm",20)/10f;
  int nextStyle(ArrayList<Integer> bag,int style){
   if(bag.isEmpty()){
    for(int i=0;i<modes.length-2;i++)bag.add(i);
    Collections.shuffle(bag,shuffle);
   }
   if(bag.size()>1&&bag.get(0)==style)Collections.swap(bag,0,1);
   return bag.remove(0);
  }
  final String[] modes={"Acak • A–R","Artwork album","A • Rainbow Silver","B • Classic Silver","C • Handwritten","D • Vintage Recordable","E • Black Titanium","F • Gold Edition","G • Ocean Blue","H • Cherry Red","I • Frosted White","J • Emerald Green","K • Lavender","L • Carbon Black","M • Vintage Orange","N • Crystal Clear","O • Midnight Blue","P • Sakura Pink","Q • Retro Stripe","R • Platinum"};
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
  int accent(int index){return (theme==1?paperAccents:nightAccents)[index];}
  void settings(){
   swiss.spectrum.stop();
   settingsPage=new SwissSettings(Main.this);
   setContentView(settingsPage);
  }
  final Paint sheen=new Paint(7);
  void finishDisc(Canvas c){
   // Bake print grain and hairline scratches once per cover, beneath the hub.
   Random noise=new Random(1907);
   Paint hair=new Paint(1);
   hair.setStyle(Paint.Style.STROKE);hair.setStrokeCap(Paint.Cap.ROUND);
   for(int j=0;j<19000;j++){
    hair.setColor(noise.nextBoolean()?0x28ffffff:0x22000000);
    hair.setStrokeWidth(.32f);
    c.drawPoint(noise.nextFloat()*256-128,noise.nextFloat()*256-128,hair);
   }
   for(int j=0;j<115;j++){
    c.save();c.rotate(noise.nextFloat()*360);
    float r=48+noise.nextFloat()*77,len=2+noise.nextFloat()*12;
    hair.setStrokeWidth(.15f+noise.nextFloat()*.22f);
    hair.setColor(0x19000000);float slope=noise.nextFloat()*5-2.5f;
    c.drawLine(r,0,r+slope,len,hair);
    hair.setColor(j%6==0?0x70ffffff:0x38ffffff);
    c.drawLine(r+.28f,0,r+slope+.28f,len,hair);c.restore();
   }
   for(int j=0;j<38;j++){
    float r=48+noise.nextFloat()*79;
    hair.setStrokeWidth(.24f);hair.setColor(0x32ffffff);
    c.drawArc(-r,-r,r,r,noise.nextFloat()*360,2+noise.nextFloat()*14,false,hair);
   }
   if(sheen.getShader()==null) sheen.setShader(new SweepGradient(0,0,
    new int[]{0,0,0x1577ddff,0x32ffffff,0x16ffd982,0,0,0,0,0x1577ddff,0x32ffffff,0x16ffd982,0,0},
    new float[]{0,.09f,.14f,.16f,.18f,.21f,.42f,.45f,.51f,.64f,.66f,.68f,.71f,1}));
  }
  final Bitmap matrixMark=Bitmap.createBitmap(544,544,Bitmap.Config.ARGB_8888);
  final RectF markBox=new RectF(-34,-34,34,34);
  final Random serials=new Random();
  Song markedSong;
  Bitmap spindle;
  void engrave(Song song){
   markedSong=song;
   matrixMark.eraseColor(0);
   Canvas c=new Canvas(matrixMark);
   c.translate(272,272);c.scale(8,8);
   Paint type=new Paint(7);
   type.setTypeface(Typeface.create(Typeface.MONOSPACE,Typeface.BOLD));
   type.setTextSize(4.8f);type.setLetterSpacing(.054f);
   String code=String.format(Locale.US,"%04d %04d",serials.nextInt(10000),serials.nextInt(10000));
   Path arc=new Path();arc.addArc(new RectF(-26,-26,26,26),180,180);
   float left=(26*(float)Math.PI-type.measureText(code))/2;
   type.setColor(0xff252528);
   c.drawTextOnPath(code,arc,left,0,type);
   c.rotate(19);
   for(int i=0;i<21;i++){
    float width=serials.nextBoolean()?.62f:1.18f;
    c.drawRect(25.2f,0,30.6f,width,type);
    c.rotate(3.25f);
   }
  }

  final RectF spindleBox=new RectF(-46,-46,46,46);
  Bitmap makeSpindle(){
   Bitmap spindle=Bitmap.createBitmap(736,736,Bitmap.Config.ARGB_8888);
   Canvas c=new Canvas(spindle);c.translate(368,368);c.scale(8,8);
   // Let the rotating print supply the ring color, including album art.
   // A stationary, feathered shadow gives depth without a solid band.
   p.setShader(new RadialGradient(0,0,46,
     new int[]{0x42000000,0x42000000,0x29000000,0x20000000,0x16000000,0x00000000},
     new float[]{0f,35f/46,37f/46,40f/46,43f/46,1f},Shader.TileMode.CLAMP));
   circle(c,0,0,46,white);finishPaint();
   circle(c,0,0,35.5f,0x44888888);
   shade(-35,35,0xffcececf,0xfffafaf9,0xffd3d3d4);
   circle(c,0,0,34.8f,white);finishPaint();
   circle(c,0,0,21,0x55000000);circle(c,0,0,20.5f,0xffe2e1dc);
   rim(c,17.6f,0xff7d7c78,0xffc3c4c3,0xff686967,0xffbebeb9,0xff7d7c78);
   circle(c,0,0,16.4f,0xff555557);circle(c,0,0,15.4f,0xff17171a);
   circle(c,0,0,14.2f,Color.BLACK);
   return spindle;
  }
  Labels labels;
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
