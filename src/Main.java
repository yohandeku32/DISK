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
  int white=-1,gray=0xffbcbac2,purple=0xff872aff;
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
  Bitmap shell,lid;
  int pressed=-1;
  void finishPaint(){p.setShader(null);p.setStyle(Paint.Style.FILL);}
  void shade(float a,float b,int... colors){
   p.setShader(new LinearGradient(0,a,0,b,colors,null,Shader.TileMode.CLAMP));
  }
  void rim(Canvas c,float radius,int... colors){
   p.setShader(new SweepGradient(0,0,colors,null));circle(c,0,0,radius,white);finishPaint();
  }
  void hardware(){
   int side=Math.max(320,Math.min(1440,(int)Math.ceil(scale*320)));
   shell=Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888);
   lid=Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888);
   Canvas c=new Canvas(shell);
   c.scale(side/320f,side/320f);c.translate(160,160);
   shade(-158,158,0xff8a898d,0xff29282b,0xff060507);circle(c,0,0,158,white);
   shade(-157,157,0xff373638,0xff161518,0xff0b0a0c);circle(c,0,0,157,white);finishPaint();
   Random grain=new Random(17);
   for(int i=0;i<17000;i++){
    float a=grain.nextFloat()*6.2832f,r=149+grain.nextFloat()*7;
    circle(c,r*(float)Math.cos(a),r*(float)Math.sin(a),.24f,grain.nextBoolean()?0x35ffffff:0x65000000);
   }
   circle(c,0,0,149,0xff050507);
   rim(c,147,0xff39383d,0xff131215,0xff080709,0xff242327,0xff626166,0xff161518,0xff39383d);
   rim(c,144,0xff111013,0xff2d2c30,0xff060507,0xff161518,0xff08080a,0xff252428,0xffdbdadd,0xff6a696e,0xff131214,0xff080809,0xff111013);
   circle(c,0,0,136,0xff030305);
   circle(c,0,0,133,0xff242325);
   rim(c,130,0xffffb9e5,0xff9ff6ff,0xffffdec3,0xffa6d6ff,0xfffaabff,0xffbdfff5,0xffffb9e5);
   circle(c,0,0,127,0xff111113);
   c=new Canvas(lid);c.scale(side/320f,side/320f);c.translate(160,160);
   rim(c,28,0xff353337,0xff08080a,0xffdad8db,0xff454448,0xff111014,0xffecebed,0xff353337);
   circle(c,0,0,26,0xff080709);
   shade(-23,23,0xff414043,0xff171619);circle(c,0,0,23,white);
   shade(-21,21,0xff262528,0xff181719);circle(c,0,0,21,white);finishPaint();
   Path edge=new Path();edge.addCircle(0,0,145,Path.Direction.CW);c.clipPath(edge);
   Path arc=new Path();arc.moveTo(-120,102);arc.cubicTo(-85,68,85,68,120,102);arc.lineTo(120,160);arc.lineTo(-120,160);arc.close();
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(5);p.setColor(0x90000000);c.drawPath(arc,p);
   p.setStrokeWidth(2);p.setColor(0xff88868b);c.drawPath(arc,p);finishPaint();
   shade(76,144,0xff38373b,0xff1a191c,0xff0e0d10);p.setColor(white);c.drawPath(arc,p);finishPaint();
   p.setShader(new RadialGradient(0,102,11,0xbb852bff,0x00852bff,Shader.TileMode.CLAMP));circle(c,0,102,11,white);finishPaint();
   circle(c,0,102,3.5f,purple);circle(c,0,102,1.8f,white);
   box(c,-27,115,54,28,10,0xff080709);
   shade(118,140,0xff868489,0xff232225);box(c,-24,118,48,23,8,white);
   shade(119,139,0xff424145,0xff1b1a1e);box(c,-23,119,46,21,7,white);finishPaint();
   Path eject=new Path();eject.moveTo(-6,130);eject.lineTo(0,124);eject.lineTo(6,130);p.setColor(white);c.drawPath(eject,p);box(c,-6,132,12,1.5f,.5f,white);
  }
  final RectF bounds=new RectF(-160,-160,160,160);
  void controls(Canvas c,boolean on){
   for(int i=0;i<3;i++){
    c.save();c.translate(72+i*108,587);
    if(pressed==i)c.scale(.94f,.94f);
    if(i==1)shade(-34,34,0xff9345ff,0xff7822fa);
    else shade(-34,34,0xff242426,0xff1a1a1c);
    box(c,-49,-33,98,66,15,white);finishPaint();
    if(i==1&&on){box(c,-9,-10,6,20,1.6f,white);box(c,3,-10,6,20,1.6f,white);}
    else{
     if(i==0)c.scale(-1,1);
     if(i!=1)box(c,6,-8,3,16,1.2f,white);
     Path tri=new Path();tri.moveTo(i==1?-7:-9,i==1?-11:-8);tri.lineTo(i==1?11:6,0);tri.lineTo(i==1?-7:-9,i==1?11:8);tri.close();
     p.setPathEffect(new CornerPathEffect(2));p.setColor(white);c.drawPath(tri,p);p.setPathEffect(null);
    }c.restore();
   }
   for(int j=0;j<3;j++){
    box(c,26,661+j*6,j==2?12:20,2.3f,1,white);
    box(c,307,661+j*6,j==0?22:13,2.3f,1,white);
   }
   Path arrow=new Path();arrow.moveTo(324,666);arrow.lineTo(332,671);arrow.lineTo(324,676);c.drawPath(arrow,p);
  }
  Bitmap printed,source;
  Song printedSong;
  final RectF face=new RectF(-128,-128,128,128);
  void ink(Canvas c,String name,float y,float size,float max,int color){
   if(name==null)return;
   p.setTextSize(size);p.setColor(color);
   int count=p.breakText(name,true,max-size,null);
   String line=count<name.length()?name.substring(0,count)+"…":name;
   c.drawText(line,-p.measureText(line)/2,y,p);
  }
  void printDisc(Song song){
   if(printed==null)printed=Bitmap.createBitmap(900,900,Bitmap.Config.ARGB_8888);
   printed.eraseColor(0);printedSong=song;source=cover;
   Canvas c=new Canvas(printed);c.translate(450,450);c.scale(900f/256,900f/256);
   Path edge=new Path();edge.addCircle(0,0,128,Path.Direction.CW);c.clipPath(edge);
   rim(c,129,0xffaaa9b4,0xffeeeeef,0xff93939f,0xffcacbd2,0xfff4f3f3,0xffaaa9b4,
    0xffc3c7cd,0xffb9baca,0xff868798,0xffc7d7fe,0xffb4eded,0xfffff5c2,0xfff5c2dd,
    0xffb2aeca,0xffc5c5cf,0xfff4f3f2,0xffdadbe2,0xffc1bafb,0xffbcf0ef,0xfff6f5cd,
    0xffffc4de,0xffb8bad2,0xff999aa5,0xffd8d7dc,0xffaaa9b4);
   circle(c,0,-64,9,0xffe03831);
   c.save();
   Path hills=new Path();hills.moveTo(-130,130);
   for(int x=-130;x<=130;x++)hills.lineTo(x,(float)(-6+9*Math.sin(.04*x)+3*Math.sin(.13*x)+1.1*Math.sin(.52*x)));
   hills.lineTo(130,130);hills.close();c.clipPath(hills);
   if(cover!=null){
    float f=Math.max(258f/cover.getWidth(),158f/cover.getHeight())*.5f;
    float a=cover.getWidth()*f,b=cover.getHeight()*f;
    c.drawBitmap(cover,null,new RectF(-a,51-b,a,51+b),p);
   }else{
    for(int i=0;i<6;i++){
     Path r=new Path();r.moveTo(-131,135);
     for(int x=-131;x<=131;x++)r.lineTo(x,(float)(i==0?-35:i*19-9+12*Math.sin(x*.035+i)+3*Math.sin(x*.14+i)));
     r.lineTo(131,135);p.setColor(0xff547598-i*0x0e1014);c.drawPath(r,p);
    }
   }
   shade(15,104,0x00041124,0xba000817);box(c,-130,-32,260,164,0,white);finishPaint();c.restore();
   String artist=song==null||song.artist==null||"<unknown>".equals(song.artist)?"DISK":song.artist;
   p.setLetterSpacing(.18f);ink(c,artist.toUpperCase(Locale.ROOT),-87,10,152,0xff14151a);
   p.setLetterSpacing(.055f);ink(c,song==null?"Onyx":song.title,70,10,180,white);p.setLetterSpacing(0);
   circle(c,0,0,40,0x990d101a);
   rim(c,39,0xff939499,0xfffdfdff,0xff727480,0xffebebef,0xffa1a2a7,0xfffafafc,0xff939499);
   circle(c,0,0,37,0x60ffffff);
   Path matrix=new Path();matrix.addArc(new RectF(-32,-32,32,32),180,180);
   p.setColor(0xff30313a);p.setTextSize(4.4f);
   c.drawTextOnPath("DISK    •    ONYX    /    AUDIO    •    003",matrix,9,0,p);
   circle(c,0,0,30,0xff575860);circle(c,0,0,29,0xffeeeef0);
  }
  protected void onDraw(Canvas c){
   c.drawColor(Color.BLACK);scale=Math.min(getWidth()/360f,getHeight()/740f);top=(getHeight()-740*scale)/2;
   c.translate((getWidth()-360*scale)/2,top);c.scale(scale,scale);
   c.save();c.translate(36,41);c.rotate(45);box(c,-12,0,14,3,1,white);box(c,-1,-11,3,14,1,white);c.restore();label(c,"D I S K",147,48,20,white,100);
   for(int i=0;i<3;i++)circle(c,310+i*9,41,2.5f,white);
   Song s=songs.isEmpty()?null:songs.get(index);
   if(s!=null&&shown!=index){
    shown=index;cover=null;angle=0;
    new Thread(()->{try{Bitmap b=getContentResolver().loadThumbnail(s.uri,new Size(800,800),null);
     Bitmap art=b.getConfig()==Bitmap.Config.HARDWARE?b.copy(Bitmap.Config.ARGB_8888,false):b;
     post(()->{if(!songs.isEmpty()&&songs.get(index)==s){cover=art;invalidate();}});}catch(Exception ignored){}}).start();
   }
   boolean on=live!=null&&live.playing();
   long now=SystemClock.uptimeMillis();if(on)angle=(angle+Math.min(50,now-last)*.028f)%360;last=now;
   c.save();c.translate(180,248);
   if(shell==null)hardware();
   p.setColor(white);c.drawBitmap(shell,null,bounds,p);
   c.save();c.rotate(angle);
   if(printed==null||printedSong!=s||source!=cover)printDisc(s);
   p.setColor(white);c.drawBitmap(printed,null,face,p);
   c.restore();p.setColor(white);c.drawBitmap(lid,null,bounds,p);c.restore();
   p.setFakeBoldText(true);label(c,s==null?status:s.title,24,448,s==null?15:22,white,266);p.setFakeBoldText(false);
   label(c,s==null?"DISK  /  ONYX":s.artist,24,473,16,gray,270);
   boolean liked=s!=null&&prefs.getBoolean(s.uri.toString(),false);
   label(c,liked?"♥":"♡",304,459,29,liked?purple:white,45);
   int d=live!=null&&live.ready?live.mp.getDuration():0,t=d>0?live.mp.getCurrentPosition():0;
   label(c,time(t),24,517,12,white,50);label(c,time(d),300,517,12,white,50);
   box(c,74,510,212,4,2,0xff303034);float w=d>0?212f*t/d:0;box(c,74,510,w,4,2,purple);circle(c,74+w,512,7,purple);
   controls(c,on);
   if(on)postInvalidateOnAnimation();else postInvalidateDelayed(200);
  }
  public boolean onTouchEvent(MotionEvent e){
   
   float x=(e.getX()-getWidth()/2f)/scale+180,y=(e.getY()-top)/scale;
   int action=e.getActionMasked();
   if(action==MotionEvent.ACTION_DOWN){pressed=y>=550&&y<=625&&x>=20&&x<=340?Math.min(2,(int)((x-18)/108)):-1;invalidate();return true;}
   if(action==MotionEvent.ACTION_CANCEL){pressed=-1;invalidate();return true;}
   if(action!=MotionEvent.ACTION_UP)return true;
   int was=pressed;pressed=-1;invalidate();
   if(y>=540&&y<=636&&(was<0||was!=(int)((x-18)/108)))return true;
   if(songs.isEmpty()){scan();return true;}
   if(y<72&&x>255)new AlertDialog.Builder(Main.this).setItems(new String[]{"Pindai ulang dan hentikan musik","Info DISK"},(a,i)->{
    if(i==0){stopService(new Intent(Main.this,Player.class));postDelayed(()->scan(),350);}
    else Toast.makeText(Main.this,"DISK · Onyx 0.3.0",0).show();}).show();
   else if(y<72||y>355&&y<417||y>636)library(y>636&&x<180);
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