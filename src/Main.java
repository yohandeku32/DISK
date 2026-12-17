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
 SharedPreferences prefs;
 int shown=-1;
 Bitmap cover;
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
   try(Cursor c=getContentResolver().query(base,new String[]{"_id","title","artist"},"is_music!=0",null,"title COLLATE NOCASE")){
    while(c!=null&&c.moveToNext())list.add(new Song(ContentUris.withAppendedId(base,c.getLong(0)),c.getString(1),c.getString(2)));
   }catch(Exception ignored){}
   runOnUiThread(()->{if(isDestroyed())return;
    if(live==null){songs=list;index=0;shown=-1;cover=null;}
    status="Belum ada musik · Ketuk untuk pindai";panel.invalidate();
   });
  }).start();
 }
 public void onRequestPermissionsResult(int n,String[] p,int[] r){
  if(checkSelfPermission(permission)==0)scan();else{status="Ketuk untuk izinkan akses musik";panel.invalidate();}
 }
 void command(int n){startForegroundService(new Intent(this,Player.class).putExtra("song",n));}
 void library(boolean fav){
  ArrayList<Song> list=new ArrayList<>();
  for(Song s:songs)if(!fav||prefs.getBoolean(s.uri.toString(),false))list.add(s);
  ArrayAdapter<Song> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,list);
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);
  EditText input=new EditText(this);input.setHint("Cari lagu atau artis");box.addView(input);
  ListView rows=new ListView(this);rows.setAdapter(adapter);box.addView(rows);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(fav?"Favorit":"Koleksi musik").setView(box).setNegativeButton("Tutup",null).show();
  rows.setOnItemClickListener((a,b,i,l)->{command(songs.indexOf(adapter.getItem(i)));dialog.dismiss();});
  input.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){adapter.getFilter().filter(s);}
   public void afterTextChanged(android.text.Editable e){}
  });
 }
 class Panel extends View{
  Panel(){super(Main.this);}
  Paint p=new Paint(7);
  int white=-1,gray=0xffbcbac2,purple=0xff873aff;
  float scale,top,angle;long last;
  void circle(Canvas c,float x,float y,float r,int color){p.setColor(color);c.drawCircle(x,y,r,p);}
  void label(Canvas c,String s,float x,float y,float size,int color,float width){
   p.setColor(color);p.setTextSize(size);
   if(s==null)return;
   if(p.measureText(s)>width)s=s.substring(0,p.breakText(s,true,width-size,null))+"…";
   c.drawText(s,x,y,p);
  }
  void box(Canvas c,float x,float y,float w,float h,float r,int col){p.setColor(col);c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
  String time(int ms){return String.format(Locale.US,"%02d:%02d",ms/60000,ms/1000%60);}
  protected void onDraw(Canvas c){
   c.drawColor(Color.BLACK);scale=Math.min(getWidth()/360f,getHeight()/740f);top=(getHeight()-740*scale)/2;
   c.translate((getWidth()-360*scale)/2,top);c.scale(scale,scale);
   label(c,"⌄",26,46,26,white,40);label(c,"D I S K",147,48,20,white,100);
   for(int i=0;i<3;i++)circle(c,310+i*9,41,2.5f,white);
   Song s=songs.isEmpty()?null:songs.get(index);
   if(s!=null&&shown!=index){
    shown=index;cover=null;angle=0;
    new Thread(()->{try{Bitmap b=getContentResolver().loadThumbnail(s.uri,new Size(800,800),null);
     post(()->{if(!songs.isEmpty()&&songs.get(index)==s){cover=b;invalidate();}});}catch(Exception ignored){}}).start();
   }
   boolean on=live!=null&&live.playing();
   long now=SystemClock.uptimeMillis();if(on)angle=(angle+Math.min(50,now-last)*.028f)%360;last=now;
   c.save();c.translate(180,251);
   int[] metal={0xff141418,0xff818185,0xff242427,0xff09090b,0xff48484a,0xff141418};
   p.setShader(new SweepGradient(0,0,metal,null));circle(c,0,0,158,white);p.setShader(null);
   circle(c,0,0,155,0xff232326);circle(c,0,0,149,0xff09090a);
   p.setShader(new SweepGradient(0,0,metal,null));circle(c,0,0,146,white);p.setShader(null);
   circle(c,0,0,138,0xff101012);
   p.setShader(new SweepGradient(0,0,new int[]{0xffeaaaff,0xff99edff,0xffffeebc,0xffa9aaff,0xffeaaaff},null));circle(c,0,0,131,white);p.setShader(null);
   c.save();c.rotate(angle);Path disc=new Path();disc.addCircle(0,0,128,Path.Direction.CW);c.clipPath(disc);
   if(cover!=null)c.drawBitmap(cover,null,new RectF(-128,-128,128,128),p);
   else{
    p.setShader(new LinearGradient(0,-128,0,128,0xffede0ce,0xffb4a2c1,Shader.TileMode.CLAMP));circle(c,0,0,129,white);p.setShader(null);
    circle(c,10,-68,16,0xffed503d);
    for(int i=0;i<5;i++){Path ridge=new Path();ridge.moveTo(-130,140);
     for(int x=-130;x<=130;x++)ridge.lineTo(x,(float)(i*23+12*Math.sin(x*.03+i)+4*Math.sin(x*.12+i)));
     ridge.lineTo(130,140);p.setColor(0xff425e80-i*0x0b1014);c.drawPath(ridge,p);}
   }
   c.restore();circle(c,0,0,26,gray);circle(c,0,0,25,Color.BLACK);circle(c,0,0,21,0xff242427);
   c.save();c.clipPath(disc);p.setShader(new LinearGradient(0,83,0,133,0xff414144,0xff111113,Shader.TileMode.CLAMP));
   c.drawOval(-168,85,168,255,p);p.setShader(null);c.restore();
   circle(c,0,110,3,on?purple:gray);box(c,-24,125,48,22,7,0xff353538);label(c,"⏏", -7,142,15,white,30);c.restore();
   label(c,s==null?status:s.title,24,448,s==null?16:24,white,266);
   label(c,s==null?"DISK  /  ONYX":s.artist,24,473,16,gray,270);
   boolean liked=s!=null&&prefs.getBoolean(s.uri.toString(),false);
   label(c,liked?"♥":"♡",304,459,29,liked?purple:white,45);
   int d=live!=null&&live.ready?live.mp.getDuration():0,t=d>0?live.mp.getCurrentPosition():0;
   label(c,time(t),24,517,12,white,50);label(c,time(d),300,517,12,white,50);
   box(c,74,510,212,4,2,0xff303034);float w=d>0?212f*t/d:0;box(c,74,510,w,4,2,purple);circle(c,74+w,512,7,purple);
   for(int i=0;i<3;i++){
    c.save();c.translate(73+i*107,587);box(c,-49,-34,98,68,16,i==1?purple:0xff202022);
    if(i==1&&on){box(c,-9,-10,6,20,1,white);box(c,3,-10,6,20,1,white);}
    else{if(i==0)c.scale(-1,1);if(i!=1)box(c,8,-9,3,18,1,white);
     Path tri=new Path();tri.moveTo(-7,-10);tri.lineTo(i==1?10:7,0);tri.lineTo(-7,10);p.setColor(white);c.drawPath(tri,p);}
    c.restore();
   }
   label(c,"Koleksi",25,678,15,white,120);label(c,"Favorit",282,678,15,white,90);
   if(on)postInvalidateOnAnimation();else postInvalidateDelayed(200);
  }
  public boolean onTouchEvent(MotionEvent e){
   if(e.getAction()!=1)return true;
   float x=(e.getX()-getWidth()/2f)/scale+180,y=(e.getY()-top)/scale;
   if(songs.isEmpty()){scan();return true;}
   if(y<72&&x>255)new AlertDialog.Builder(Main.this).setItems(new String[]{"Pindai ulang dan hentikan musik","Info DISK"},(a,i)->{
    if(i==0){stopService(new Intent(Main.this,Player.class));postDelayed(()->scan(),350);}
    else Toast.makeText(Main.this,"DISK · Onyx 0.1.0",0).show();}).show();
   else if(y<72||y>355&&y<417||y>636)library(y>636&&x>180);
   else if(y<417)command(-1);
   else if(y<490){
    if(x>280){String k=songs.get(index).uri.toString();prefs.edit().putBoolean(k,!prefs.getBoolean(k,false)).apply();}
    else library(false);
   }else if(y<540){if(live!=null&&live.ready)live.seek((int)(Math.max(0f,Math.min(1f,(x-74)/212))*live.mp.getDuration()));}
   else command(x<125?Math.floorMod(index-1,songs.size()):x>235?(index+1)%songs.size():-1);
   invalidate();return true;
  }
 }
}