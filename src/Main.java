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
   try(Cursor c=getContentResolver().query(base,new String[]{"_id","title","artist"},"is_music!=0 OR lower(_display_name) LIKE '%.flac' OR lower(_display_name) LIKE '%.alac' OR lower(_display_name) LIKE '%.m4a' OR lower(_display_name) LIKE '%.ape' OR lower(_display_name) LIKE '%.wv'",null,"title COLLATE NOCASE")){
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
  static final float DISC_Y=218, KEYS_Y=583, GEAR_Y=659;
  void stamp(Canvas c,String text,float x,float baseline,float size,float width,boolean logo){
   Paint stamp=new Paint(7);
   stamp.setTextAlign(Paint.Align.CENTER);
   stamp.setTypeface(Typeface.create(logo?"serif":"sans-serif",Typeface.BOLD));
   stamp.setLetterSpacing(logo?.025f:text.equals("CD WALKMAN")?.26f:.045f);
   stamp.setTextSize(size);
   stamp.setTextScaleX(width/stamp.measureText(text));
   stamp.setColor(0x99000000);
   c.drawText(text,x,baseline+.45f,stamp);
   stamp.setColor(x<0?0xffe1dfdb:0xffb8b7b5);
   c.drawText(text,x,baseline,stamp);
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
   stamp(c,"SONY",-54,105,12.8f,53,true);
   stamp(c,"CD WALKMAN",-54,112,4.3f,50,false);
   stamp(c,"MP3 • FLAC • ALAC",56,102,5.2f,55,false);
   stamp(c,"DIGITAL STEREO",56,110,5.1f,45,false);
   Path eject=new Path();eject.moveTo(-6,130);eject.lineTo(0,124);eject.lineTo(6,130);p.setColor(white);c.drawPath(eject,p);box(c,-6,132,12,1.5f,.5f,white);
  }
  final RectF bounds=new RectF(-160,-160,160,160);
  final int ink=0xff101111;
  final float[] centers={97,180,263};
  Bitmap display;
  String oldTitle,oldArtist;
  int oldTime=-1,oldDuration;
  boolean oldPlay;
  float scrub=-1;
  long releaseAt;
  int released=-1;
  final Stereo stereo=new Stereo(Main.this);
  final Typeface titleFace=Typeface.createFromAsset(getAssets(),"DSEG14Classic-BoldItalic.ttf");
  final Typeface artistFace=Typeface.createFromAsset(getAssets(),"DSEG14Classic-Italic.ttf");
  final Typeface digitFace=Typeface.createFromAsset(getAssets(),"DSEG7Classic-Italic.ttf");
  final Paint letter=new Paint(7);
  void digits(Canvas c,String text,float x){
   letter.setTypeface(digitFace);letter.setColor(ink);letter.setTextSize(13);
   letter.setTextScaleX(1);letter.setTextScaleX(45/letter.measureText(text));
   c.drawText(text,x,509,letter);letter.setTextScaleX(1);
  }
  long startText,lastMeter;
  final float[] lamps={0,0};
  String upperTitle="",upperArtist="";
  void runLine(Canvas c,String text,int row,long elapsed){
   letter.setTypeface(row==0?titleFace:artistFace);letter.setTextSize(row==0?14:10);
   letter.setColor(ink);
   if(!letter.hasGlyph("A"))letter.setTypeface(Typeface.MONOSPACE);
   float width=letter.measureText(text);
   float offset=0;
   if(width>120){
    float distance=width-120;
    float phase=(elapsed%((long)(distance*42)+3200));
    offset=Math.min(distance,Math.max(0,(phase-1600)/42));
   }
   c.save();c.clipRect(65,439,188,484);
   c.drawText(text,66-offset,row==0?457:474,letter);c.restore();
  }
  void meters(Canvas c,Song song,boolean on,int time){
   long now=SystemClock.uptimeMillis();
   if(now-lastMeter>=33||!on){
    int v=0;
    if(song!=null&&on)v=stereo.at(song.uri,time,now);else stereo.reset();
    float diff=Math.min(15,(now-lastMeter)*.041f);
    lamps[0]=Math.max(v>>8,lamps[0]-diff);
    lamps[1]=Math.max(v&255,lamps[1]-diff);
    lastMeter=now;
   }
   box(c,194,442,101,30,4,0xff777879);
   box(c,195,443,99,28,3,0xff171718);
   letter.setTypeface(Typeface.DEFAULT_BOLD);letter.setTextSize(8);letter.setColor(0xffdddddd);
   for(int row=0;row<2;row++){
    float y=448+row*12;
    c.drawText(row==0?"L":"R",199,y+5.5f,letter);
    for(int j=0;j<15;j++){
     float x=210+j*5.35f;
     boolean lit=j<Math.round(lamps[row]);
     int hue=j<10?0xff78f89a:0xffffbd4f;
     if(lit)box(c,x-1,y-1,6,8,1.6f,(hue&0xffffff)|0x30000000);
     box(c,x,y,3.9f,5.8f,.8f,lit?hue:0xff373737);
     if(lit)box(c,x+.45f,y+.45f,3,1.1f,.35f,0x99ffffff);
    }
   }
  }
  void lcd(Canvas canvas,Song song,boolean on,int t,int d){
   String title=song==null?status:song.title,artist=song==null?"DISK / ONYX":song.artist;
   if(artist==null)artist="";
   if(title==null)title="DISK";
   if(display==null||!title.equals(oldTitle)||!artist.equals(oldArtist)||oldTime!=t/1000||oldDuration!=d||oldPlay!=on){
    if(display==null)display=Bitmap.createBitmap(1080,360,Bitmap.Config.ARGB_8888);
    display.eraseColor(0);Canvas c=new Canvas(display);c.scale(4,4);c.translate(-45,-414);
    // Panel coordinates start at 414.
    shade(414,501,0xff565659,0xff242427,0xff151517,0xff29292b,0xff101011);
    box(c,50,414,260,88,13,white);finishPaint();
    box(c,55,419,250,78,10,0xff101011);
    c.save();
    Path glass=new Path();glass.addRoundRect(new RectF(56,420,304,496),9,9,Path.Direction.CW);c.clipPath(glass);
    shade(423,493,0xff64686a,0xffacb1b2,0xffc7caca,0xffa1a4a5,0xff737578);
    c.drawPaint(p);finishPaint();
    if(on){
     p.setShader(new RadialGradient(170,456,151,0xfff3f9fc,0xffb7c7ce,Shader.TileMode.CLAMP));
     c.drawPaint(p);finishPaint();
     for(int x:new int[]{67,293}){
      p.setShader(new RadialGradient(x,460,52,0xbbe5f8ff,0x00e5f8ff,Shader.TileMode.CLAMP));
      c.drawPaint(p);finishPaint();
     }
    }
    p.setShader(new LinearGradient(60,423,300,423,new int[]{0x72000000,0,0,0x66000000},new float[]{0,.038f,.96f,1},Shader.TileMode.CLAMP));
    c.drawPaint(p);finishPaint();
    p.setShader(new LinearGradient(0,423,0,493,new int[]{0x90000000,0,0,0x40000000},new float[]{0,.095f,.91f,1},Shader.TileMode.CLAMP));
    c.drawPaint(p);finishPaint();
    if(!title.equals(oldTitle)||!artist.equals(oldArtist)){
     startText=SystemClock.uptimeMillis();upperTitle=title.toUpperCase(Locale.ROOT);upperArtist=artist.toUpperCase(Locale.ROOT);
    }
    c.translate(0,-24);
    if(on){Path a=new Path();a.moveTo(71,498);a.lineTo(79,503);a.lineTo(71,508);p.setColor(ink);c.drawPath(a,p);}
    else{box(c,71,498,2.5f,10,0,ink);box(c,76,498,2.5f,10,0,ink);}
    digits(c,time(t),87);digits(c,time(d),244);
    for(int i=0;i<15;i++){
     box(c,145+i*6,500,5.3f,6,.4f,ink);
     if(d<=0||i>=Math.round(15f*t/d))box(c,146+i*6,501,3.3f,4,0,0xffcbcbcb);
    }
    c.translate(0,24);
    p.setShader(new LinearGradient(83,423,275,493,new int[]{0x08ffffff,0x2effffff,0x0affffff,0,0x24ffffff,0},new float[]{0,.21f,.22f,.59f,.78f,1},Shader.TileMode.CLAMP));
    c.drawPaint(p);finishPaint();
    shade(423,434,0x80ffffff,0x00ffffff);box(c,63,424,234,10,5,white);finishPaint();
    c.restore();
    oldTitle=title;oldArtist=artist;oldTime=t/1000;oldDuration=d;oldPlay=on;
   }
   p.setColor(white);canvas.drawBitmap(display,null,new RectF(45,430,315,520),p);
   long elapsed=SystemClock.uptimeMillis()-startText;
   runLine(canvas,upperTitle,0,elapsed);runLine(canvas,upperArtist,1,elapsed);
   meters(canvas,song,on,t);
  }
  final Bitmap[] keys=new Bitmap[3];
  final RectF keyBox=new RectF(-42,-26,42,26);
  final RectF bezelBox=new RectF(49,KEYS_Y-31,311,KEYS_Y+31);
  final float[] depth=new float[3];
  Bitmap bezel;
  long lastDraw;
  Bitmap makeBezel(){
   Bitmap b=Bitmap.createBitmap(1048,248,Bitmap.Config.ARGB_8888);
   Canvas c=new Canvas(b);c.scale(4,4);
   shade(0,62,0xffa6a6a7,0xff353537,0xff121214,0xff38383a,0xff111113);
   box(c,0,0,262,62,31,white);finishPaint();
   shade(1,60,0xff454547,0xff1d1d20,0xff19191a);
   box(c,1,1,260,59.5f,30,white);finishPaint();
   box(c,5,5,252,52,26,0xff060607);
   return b;
  }
  Bitmap makeKey(int i){
   Bitmap b=Bitmap.createBitmap(336,208,Bitmap.Config.ARGB_8888);
   Canvas c=new Canvas(b);c.scale(4,4);c.translate(42,26);
   float left=i==0?22:2,right=i==2?22:2;
   float[] radii={left,left,right,right,right,right,left,left};
   float h=i==1?23:22;
   Path shape=new Path();shape.addRoundRect(new RectF(-40.7f,-h,40.7f,h),radii,Path.Direction.CW);
   c.clipPath(shape);
   shade(-h,h,0xff99999a,0xff39393b,0xff202022,0xff0d0d0e);c.drawPaint(p);finishPaint();
   shape.reset();shape.addRoundRect(new RectF(-40,-h+1.3f,40,h-2),radii,Path.Direction.CW);
   c.clipPath(shape);
   shade(-h,h,0xff5a595b,0xff303032,0xff242426,0xff18181a);c.drawPaint(p);finishPaint();
   Random grain=new Random(77+i);
   Paint dot=new Paint(1);dot.setStrokeWidth(.34f);
   for(int j=0;j<8500;j++){
    dot.setColor(grain.nextBoolean()?0x0dffffff:0x33000000);
    c.drawPoint(grain.nextFloat()*82-41,grain.nextFloat()*46-23,dot);
   }
   return b;
  }
  void controls(Canvas c,boolean on){
   long now=SystemClock.uptimeMillis();
   float dt=Math.max(1,Math.min(32,now-lastDraw));lastDraw=now;
   if(bezel==null)bezel=makeBezel();
   p.setColor(white);c.drawBitmap(bezel,null,bezelBox,p);
   for(int i=0;i<3;i++){
    boolean down=pressed==i||released==i&&now<releaseAt;
    float z=depth[i]=down?Math.min(1,depth[i]+dt/38):Math.max(0,depth[i]-dt/95);
    if(z>0||down)postInvalidateOnAnimation();
    c.save();c.translate(centers[i],KEYS_Y+2.3f*z);
    c.scale(1-.015f*z,1-.065f*z);
    if(keys[i]==null)keys[i]=makeKey(i);
    p.setColor(white);p.setAlpha(255-(int)(79*z));
    c.drawBitmap(keys[i],null,keyBox,p);
    int ivory=0xfff2eee2;
    if(i==1&&on){box(c,-6,-8,4,16,1,ivory);box(c,2,-8,4,16,1,ivory);}
    else{
     if(i==0)c.scale(-1,1);
     if(i!=1)box(c,5,-7,2.7f,14,1,ivory);
     Path tri=new Path();tri.moveTo(-6.5f,i==1?-9:-7);tri.lineTo(i==1?9:5,0);tri.lineTo(-6.5f,i==1?9:7);tri.close();
     p.setPathEffect(new CornerPathEffect(1.3f));p.setColor(ivory);c.drawPath(tri,p);p.setPathEffect(null);
    }c.restore();
   }
   boolean down=pressed==3||released==3&&now<releaseAt;
   c.save();c.translate(180,GEAR_Y);
   box(c,-38,-11,76,26,13,0xff111112);
   if(down){c.translate(0,2);c.scale(.97f,.97f);postInvalidateOnAnimation();}
   if(gear==null)gear=makeGear();
   p.setColor(white);c.drawBitmap(gear,null,gearBox,p);c.restore();
  }
  Bitmap gear;
  final RectF gearBox=new RectF(-38,-13,38,13);
  Bitmap makeGear(){
   Bitmap b=Bitmap.createBitmap(380,130,Bitmap.Config.ARGB_8888);
   Canvas c=new Canvas(b);c.scale(5,5);c.translate(38,13);
   shade(-12,12,0xffc8c7c5,0xff484849,0xff0f0f10,0xff5a5959);
   box(c,-37,-12,74,24,12,white);finishPaint();
   box(c,-36,-11,72,22,11,0xff111113);
   shade(-10,10,0xff535355,0xff303031,0xff171719);
   box(c,-35,-10,70,20,10,white);finishPaint();
   for(int i=-20;i<21;i++)box(c,-30,i*.44f,60,.14f,0,0x0cffffff);
   int ivory=0xffeeeae1;
   circle(c,0,.45f,6,0xff080808);
   for(int i=0;i<8;i++){box(c,-1.1f,-6.7f,2.2f,3,.35f,ivory);c.rotate(45);}
   circle(c,0,0,5.35f,ivory);circle(c,0,0,2.45f,0xff181819);
   return b;
  }
  final Random shuffle=new Random();
  int style=-1,mode=prefs.getInt("discMode",0);
  float speed=prefs.getInt("rpm",20)/10f;
  boolean wide,leftTouch;
  Labels labels;
  final String[] modes={"Acak • A–F","Artwork album","A • Rainbow Silver","B • Classic Silver","C • Handwritten","D • Vintage Recordable","E • Black Titanium","F • Gold Edition"};
  void options(){
   LinearLayout body=new LinearLayout(Main.this);body.setOrientation(1);
   int pad=(int)(22*getResources().getDisplayMetrics().density);
   body.setPadding(pad,pad/2,pad,pad/2);
   Button choice=new Button(Main.this);choice.setText(modes[mode]);body.addView(choice);
   choice.setOnClickListener(v->new AlertDialog.Builder(Main.this).setTitle("Gaya CD").setSingleChoiceItems(modes,mode,(dlg,n)->{
    mode=n;choice.setText(modes[n]);prefs.edit().putInt("discMode",n).apply();
    shown=-1;printedSong=null;invalidate();dlg.dismiss();
   }).show());
   for(String key:new String[]{"marker","number"}){
    CheckBox check=new CheckBox(Main.this);
    check.setText(key.equals("marker")?"Tulisan spidol":"Nomor acak • B dan D");
    check.setChecked(prefs.getBoolean(key,true));
    check.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean(key,on).apply();printedSong=null;invalidate();});
    body.addView(check);
   }
   TextView rate=new TextView(Main.this);body.addView(rate);
   SeekBar bar=new SeekBar(Main.this);bar.setMax(50);bar.setMin(5);
   bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
    public void onProgressChanged(SeekBar b,int n,boolean user){
     speed=n/10f;rate.setText(String.format(Locale.getDefault(),"Rotasi CD  %.1f×",speed));invalidate();
     if(user)prefs.edit().putInt("rpm",n).apply();
    }
    public void onStartTrackingTouch(SeekBar b){}
    public void onStopTrackingTouch(SeekBar b){}
   });
   bar.setProgress(Math.round(speed*10));rate.setText(String.format(Locale.getDefault(),"Rotasi CD  %.1f×",speed));body.addView(bar);
   ScrollView scroll=new ScrollView(Main.this);scroll.addView(body);
   new AlertDialog.Builder(Main.this).setTitle("Piringan CD").setView(scroll).setPositiveButton("Selesai",null).show();
  }
  void settings(){
   String[] entries={"Koleksi musik","Favorit","Pindai ulang dan hentikan musik","Piringan CD dan rotasi","Info DISK"};
   new AlertDialog.Builder(Main.this).setTitle("Pengaturan").setItems(entries,(a,i)->{
    if(i<2)library(i==1);
    else if(i==2){stopService(new Intent(Main.this,Player.class));postDelayed(()->scan(),350);}
   else if(i==3)options();
    else new AlertDialog.Builder(Main.this).setTitle("DISK 0.11.5").setMessage("Pemutar pribadi • LibVLC • DSEG\nTema penggemar independen. Tidak berafiliasi dengan Sony.").setPositiveButton("Tutup",null).show();
   }).show();
  }
  Bitmap printed,source;
  Song printedSong;
  final RectF face=new RectF(-128,-128,128,128);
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
  void printDisc(Song song){
   if(printed==null)printed=Bitmap.createBitmap(2048,2048,Bitmap.Config.ARGB_8888);
   printed.eraseColor(0);printed.setHasMipMap(true);printedSong=song;source=cover;
   Canvas c=new Canvas(printed);c.translate(1024,1024);c.scale(8,8);
   Path edge=new Path();edge.addCircle(0,0,128,Path.Direction.CW);c.clipPath(edge);
   if(mode!=1&&song!=null){
    if(labels==null)labels=new Labels(getAssets());
    labels.draw(c,style,song.artist,song.title,prefs.getBoolean("marker",true),prefs.getBoolean("number",true));
    finishDisc(c);return;
   }
   shade(-128,128,0xfff7e7d2,0xffb4c1ce);
   circle(c,0,0,129,white);finishPaint();
   if(cover!=null){
    float f=129f/Math.min(cover.getWidth(),cover.getHeight());
    float a=cover.getWidth()*f,b=cover.getHeight()*f;
    c.drawBitmap(cover,null,new RectF(-a,-b,a,b),p);
   }else{
    circle(c,0,-64,9,0xffe03831);
    for(int i=0;i<6;i++){
     Path r=new Path();r.moveTo(-131,135);
     for(int x=-131;x<=131;x++)r.lineTo(x,(float)(i==0?-35:i*19-9+12*Math.sin(x*.035+i)+3*Math.sin(x*.14+i)));
     r.lineTo(131,135);p.setColor(0xff547598-i*0x0e1014);c.drawPath(r,p);
    }
   }
   finishDisc(c);
  }
  int batteryBars=-1;
  final BroadcastReceiver batteryReceiver=new BroadcastReceiver(){
   @Override public void onReceive(Context context,Intent event){
    int level=event.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);
    int maximum=event.getIntExtra(BatteryManager.EXTRA_SCALE,0);
    int bars=level<0||maximum<=0?-1:Math.min(5,(int)Math.ceil(5.0*level/maximum));
    if(bars!=batteryBars){batteryBars=bars;invalidate();}
   }
  };
  @Override protected void onAttachedToWindow(){
   super.onAttachedToWindow();
   Main.this.registerReceiver(batteryReceiver,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
  }
  @Override protected void onDetachedFromWindow(){
   Main.this.unregisterReceiver(batteryReceiver);
   super.onDetachedFromWindow();
  }
  final Bitmap[] cells=new Bitmap[6];
  final RectF cellBox=new RectF(0,0,48,23);
  Bitmap drawCell(int count){
   Bitmap b=Bitmap.createBitmap(288,138,Bitmap.Config.ARGB_8888);
   Canvas c=new Canvas(b);c.scale(6,6);
   shade(0,23,0xffaaa9aa,0xff464649,0xff111113,0xff353537);
   box(c,0,0,48,23,4,white);finishPaint();
   box(c,2,2,44,19,3,0xff111113);
   shade(3,20,0xff64686a,0xffb9bcbe,0xffd4d6d6,0xffb4b8b9,0xff777a7c);
   box(c,3,3,42,17,2,white);finishPaint();
   box(c,7,6,32,11,1,ink);
   box(c,39.6f,9,1.6f,5,.4f,ink);
   box(c,8,7,30,9,.5f,0xffc6caca);
   for(int j=0;j<5;j++)box(c,9+j*5.8f,8,4.8f,7,.25f,j<count?ink:0x15656b6d);
   return b;
  }
  void battery(Canvas c){
   if(batteryBars<0)return;
   if(cells[batteryBars]==null)cells[batteryBars]=drawCell(batteryBars);
   c.save();c.translate(wide?262:290,wide?400:29);
   p.setColor(white);c.drawBitmap(cells[batteryBars],null,cellBox,p);c.restore();
  }
  final Bitmap matrixMark=Bitmap.createBitmap(544,544,Bitmap.Config.ARGB_8888);
  final RectF markBox=new RectF(-34,-34,34,34);
  final Random serials=new Random();
  Song markedSong;
  boolean rainbow,secondInPair;
  final Bitmap[] hubs=new Bitmap[2];
  void engrave(Song song){
   markedSong=song;
   matrixMark.eraseColor(0);
   Canvas c=new Canvas(matrixMark);
   c.translate(272,272);c.scale(8,8);
   Paint type=new Paint(7);
   type.setTypeface(Typeface.create(Typeface.MONOSPACE,Typeface.BOLD));
   rainbow=secondInPair?!rainbow:serials.nextBoolean();
   secondInPair=!secondInPair;
   type.setTextSize(7.4f);type.setLetterSpacing(.054f);
   String code=String.format(Locale.US,"%04d %04d",serials.nextInt(10000),serials.nextInt(10000));
   Path arc=new Path();arc.addArc(new RectF(-24,-24,24,24),180,180);
   float left=(24*(float)Math.PI-type.measureText(code))/2;
   // Relief from opposite edge highlights, leaving the material visible inside.
   type.setStyle(Paint.Style.STROKE);type.setStrokeWidth(.38f);
   type.setColor(0xc4333439);c.drawTextOnPath(code,arc,left+.34f,.46f,type);
   type.setColor(0xfaffffff);c.drawTextOnPath(code,arc,left-.16f,-.18f,type);
   type.setStyle(Paint.Style.FILL);type.setColor(0x70ffffff);
   c.drawTextOnPath(code,arc,left,0,type);
  }

  final RectF spindleBox=new RectF(-46,-46,46,46);
  Bitmap makeSpindle(boolean prism){
   Bitmap spindle=Bitmap.createBitmap(736,736,Bitmap.Config.ARGB_8888);
   Canvas c=new Canvas(spindle);c.translate(368,368);c.scale(8,8);
   circle(c,0,0,45,0xff65666a);
   if(prism)rim(c,44.6f,0xff90f3e4,0xff9caeff,0xffef9de2,0xfffce590,0xff8cf0dd,0xff87b3ff,0xfff4a8e1,0xffffeb93,0xff90f3e4);
   else rim(c,44.6f,0xff777779,0xfffafafa,0xffa09e9e,0xffdededd,0xff78777a,0xfff4f3f3,0xffacaaae,0xffefefef,0xff777779);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.18f);
   for(int n=0;n<22;n++)circle(c,0,0,36.5f+n*.37f,n%2==0?0x52ffffff:0x35000000);
   finishPaint();
   rim(c,36,0xff666971,0xfffefeff,0xff55555e,0xffeeeeff,0xff83868c,0xffffffff,0xff444446,0xff666971);
   circle(c,0,0,35.3f,0xff48484c);
   rim(c,34.8f,0xffd9dada,0xffffffff,0xff696a69,0xffe6e6e6,0xff919297,0xffffffff,0xffd9dada);
   shade(-33,33,0xffa19e9e,0xff777577,0xffaaa7a6,0xffd6d5d4,0xff9e9c9e);
   circle(c,0,0,33,white);finishPaint();
   circle(c,0,0,22.4f,0x62ffffff);
   circle(c,0,0,20.6f,0xffdadbd7);circle(c,0,0,19.5f,0xffe2e1dc);
   rim(c,17.6f,0xff7d7c78,0xffc3c4c3,0xff686967,0xffbebeb9,0xff7d7c78);
   circle(c,0,0,16.4f,0xff555557);circle(c,0,0,15.4f,0xff17171a);
   circle(c,0,0,14.2f,Color.BLACK);
   return spindle;
  }
  protected void onDraw(Canvas c){
   c.drawColor(Color.BLACK);wide=getWidth()>getHeight();
   scale=wide?Math.min(getWidth()/680f,getHeight()/340f):Math.min(getWidth()/340f,getHeight()/704f);
   top=(getHeight()-(wide?340:704)*scale)/2;
   c.translate((getWidth()-360*scale)/2,top);c.scale(scale,scale);if(wide)c.translate(-160,-48);
   Song s=songs.isEmpty()?null:songs.get(index);
   if(s!=null&&shown!=index){
    shown=index;cover=null;angle=0;
    if(mode!=1)style=mode>=2?mode-2:style<0?shuffle.nextInt(6):(style+1+shuffle.nextInt(5))%6;
    if(mode==1)    new Thread(()->{try{Bitmap b=getContentResolver().loadThumbnail(s.uri,new Size(800,800),null);
     Bitmap art=b.getConfig()==Bitmap.Config.HARDWARE?b.copy(Bitmap.Config.ARGB_8888,false):b;
     post(()->{if(!songs.isEmpty()&&songs.get(index)==s){cover=art;invalidate();}});}catch(Exception ignored){}}).start();
   }
   boolean on=live!=null&&live.playing();
   long now=SystemClock.uptimeMillis();if(on)angle=(angle+Math.min(50,now-last)*.028f*speed)%360;last=now;
   c.save();c.translate(180,DISC_Y);
   if(shell==null)hardware();
   p.setColor(white);c.drawBitmap(shell,null,bounds,p);
   c.save();c.rotate(angle);
   if(printed==null||printedSong!=s||source!=cover)printDisc(s);
   p.setColor(white);c.drawBitmap(printed,null,face,p);
   c.restore();
   // The lens highlights and spindle use the same origin as the rotating print.
   c.drawCircle(0,0,128,sheen);
   if(s!=null&&markedSong!=s)engrave(s);
   int ring=rainbow?1:0;
   if(hubs[ring]==null)hubs[ring]=makeSpindle(rainbow);
   Bitmap spindle=hubs[ring];
   p.setColor(white);c.drawBitmap(spindle,null,spindleBox,p);
   if(s!=null){

    c.save();c.rotate(angle);c.drawBitmap(matrixMark,null,markBox,p);c.restore();
   }
   p.setColor(white);c.drawBitmap(lid,null,bounds,p);c.restore();
   if(wide)c.translate(320,-335);
   battery(c);
   int d=live!=null&&live.ready?live.duration():0,t=d>0?live.position():0;
   lcd(c,s,on,scrub>=0?(int)(scrub*d):t,d);
   controls(c,on);
   if(on)postInvalidateOnAnimation();else postInvalidateDelayed(200);
  }
  int key(float x,float y){
   if(Math.abs(x-180)<=41&&Math.abs(y-GEAR_Y)<=24)return 3;
   if(Math.abs(y-KEYS_Y)<=31&&x>=53&&x<=307)return x<138.5f?0:x<221.5f?1:2;
   return -1;
  }
  int startKey=-1;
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
  public boolean onTouchEvent(MotionEvent e){
   
   float x=(e.getX()-getWidth()/2f)/scale+180,y=(e.getY()-top)/scale;
   if(wide){
    if(e.getActionMasked()==MotionEvent.ACTION_DOWN)leftTouch=x<180;
    x+=leftTouch?160:-160;y+=leftTouch?48:383;
   }
   int action=e.getActionMasked();
   int k=key(x,y);
   if(action==MotionEvent.ACTION_CANCEL){pressed=startKey=-1;scrub=-1;invalidate();return true;}
   if(action==MotionEvent.ACTION_DOWN){
    startKey=pressed=k;released=-1;
    if(k>=0)performHapticFeedback(k<3&&Build.VERSION.SDK_INT>=30?HapticFeedbackConstants.CLOCK_TICK:HapticFeedbackConstants.KEYBOARD_TAP);
    if(y>=483&&y<=521&&x>=60&&x<=300&&live!=null&&live.ready)scrub=0;
   }
   if(startKey>=0){
    pressed=k==startKey?k:-1;
    if(action==MotionEvent.ACTION_UP){
     released=pressed;releaseAt=SystemClock.uptimeMillis()+65;pressed=startKey=-1;
     if(released==3)settings();
     else if(released>=0&&!songs.isEmpty())command(k==0?Math.floorMod(index-1,songs.size()):k==2?(index+1)%songs.size():-1);
    }
    invalidate();return true;
   }
   if(scrub>=0){
    scrub=Math.max(0f,Math.min(1f,(x-145)/90));
    if(action==MotionEvent.ACTION_UP){
     if(live!=null&&live.ready)live.seek((int)(scrub*live.duration()));
     scrub=-1;
    }
    invalidate();return true;
   }
   if(y<=DISC_Y+108&&Math.hypot(x-180,y-DISC_Y)<=158&&!songs.isEmpty()){discTaps.onTouchEvent(e);return true;}
   if(action!=MotionEvent.ACTION_UP)return true;
   if(songs.isEmpty()){scan();return true;}
   if(Math.abs(x-180)<=34&&Math.abs(y-DISC_Y-129)<=21)library(false);
   else if(y>=430&&y<483&&x>=50&&x<=310)library(false);
   invalidate();return true;
  }
 }
}