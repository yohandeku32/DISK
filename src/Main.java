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
  visible=false;panel.deck.cancel();panel.swiss.endSpin(false);panel.swiss.spectrum.stop();super.onPause();
 }
 protected void onDestroy(){panel.swiss.spectrum.destroy();super.onDestroy();}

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
    if(live==null){songs=list;index=0;resetOrder();shown=-1;cover=null;}
    status="Belum ada musik · Ketuk untuk pindai";panel.invalidate();
   });
  }).start();
 }
 public void onRequestPermissionsResult(int n,String[] p,int[] r){
  if(n==42){allowed=checkSelfPermission(record)==0;panel.invalidate();return;}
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
 @Override public void onBackPressed(){
  if(panel!=null&&panel.layout.editing)panel.layout.cancel();else super.onBackPressed();
 }
 class Panel extends View{
  final LayoutEditor layout=new LayoutEditor(this,prefs);
  int activePart=-1;
  Panel(){super(Main.this);}
  Paint p=new Paint(7);
  int white=-1,gray=0xffbcbac2,purple=0xff872aff;
  float scale,angle;long last;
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
   if(theme==SILVER){
    stamp(c,"PORTABLE",-54,100,6,37,false);
    stamp(c,"DISC PLAYER",-54,109,6,44,false);
    stamp(c,"STEREO •",54,100,6,34,false);
    stamp(c,"AUDIO DECK",54,109,6,43,false);
    stamp(c,"⏏ EJECT",0,132,7,32,false);
    return;
   }
   stamp(c,"SONY",-54,105,12.8f,53,true);
   stamp(c,"CD WALKMAN",-54,112,4.3f,50,false);
   stamp(c,"MP3 • FLAC • ALAC",56,102,5.2f,55,false);
   stamp(c,"DIGITAL STEREO",56,110,5.1f,45,false);
   Path eject=new Path();eject.moveTo(-6,130);eject.lineTo(0,124);eject.lineTo(6,130);p.setColor(white);c.drawPath(eject,p);box(c,-6,132,12,1.5f,.5f,white);
  }
  final RectF bounds=new RectF(-160,-160,160,160);
  static final float PANEL_SCALE=.93f;
  int ink=0xff101111;
  int glassColor=prefs.getInt("glassColor",0),oldGlass=-1;
  void previewGlass(int color){glassColor=color;invalidate();}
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
   if(display==null||oldGlass!=glassColor||!title.equals(oldTitle)||!artist.equals(oldArtist)||oldTime!=t/1000||oldDuration!=d||oldPlay!=on){
    if(display==null)display=Bitmap.createBitmap(1080,360,Bitmap.Config.ARGB_8888);
    display.eraseColor(0);Canvas c=new Canvas(display);c.scale(4,4);c.translate(-45,-414);
    // Panel coordinates start at 414.
    rockerFrame(c,49,414,262,88,19);
    c.save();
    Path glass=new Path();glass.addRoundRect(new RectF(56,420,304,496),9,9,Path.Direction.CW);c.clipPath(glass);
    oldGlass=glassColor;
    ink=glassColor!=0&&Color.luminance(glassColor)<.19f?Color.WHITE:0xff101111;
    if(glassColor!=0){
     c.drawColor(glassColor);
     shade(420,496,0x46000000,0x03ffffff,0x00000000,0x40000000);
     c.drawPaint(p);finishPaint();
     if(on){
      p.setShader(new RadialGradient(180,454,136,0x18ffffff,0x00ffffff,Shader.TileMode.CLAMP));
      c.drawPaint(p);finishPaint();
     }
    }else{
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
     if(d<=0||i>=Math.round(15f*t/d))box(c,146+i*6,501,3.3f,4,0,glassColor==0?0xffcbcbcb:glassColor);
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
  // Use the same graphite finish and bevel across the LCD, rocker and settings.
  void rockerFrame(Canvas c,float x,float y,float w,float h,float radius){
   shade(y,y+h,0xffa6a6a7,0xff353537,0xff121214,0xff38383a,0xff111113);
   box(c,x,y,w,h,radius,white);finishPaint();
   shade(y+1,y+h-2,0xff454547,0xff1d1d20,0xff19191a);
   box(c,x+1,y+1,w-2,h-2.5f,radius-1,white);finishPaint();
   box(c,x+5,y+5,w-10,h-10,radius-5,0xff060607);
  }
  Bitmap makeBezel(){
   Bitmap b=Bitmap.createBitmap(1048,248,Bitmap.Config.ARGB_8888);
   Canvas c=new Canvas(b);c.scale(4,4);
   rockerFrame(c,0,0,262,62,31);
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
   if(theme==SILVER){c.save();c.translate(keyX-180,keyY-KEYS_Y);}
   else layout.place(c,LayoutEditor.KEYS,KEYS_Y);
   c.scale(PANEL_SCALE,PANEL_SCALE,180,KEYS_Y);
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
   c.restore();
   boolean down=pressed==3||released==3&&now<releaseAt;
   if(theme==SILVER){c.save();c.translate(gearX,gearY);}
   else {layout.place(c,LayoutEditor.GEAR,GEAR_Y);c.translate(180,GEAR_Y);}
   if(down){c.translate(0,1);c.scale(.94f,.94f);postInvalidateOnAnimation();}
   if(gear==null)gear=makeGear();
   p.setColor(white);c.drawBitmap(gear,null,gearBox,p);c.restore();
  }
  Bitmap gear;
  final RectF gearBox=new RectF(-15,-15,15,15);
  Bitmap makeGear(){
   Bitmap b=Bitmap.createBitmap(180,180,Bitmap.Config.ARGB_8888);
   Canvas c=new Canvas(b);c.scale(6,6);c.translate(15,15);
   rockerFrame(c,-15,-15,30,30,15);
   shade(-11,11,0xff99999a,0xff39393b,0xff202022,0xff0d0d0e);
   circle(c,0,0,11,white);finishPaint();
   shade(-10,10,0xff5a595b,0xff303032,0xff242426,0xff18181a);
   circle(c,0,.2f,10,white);finishPaint();
   Random grain=new Random(81);
   Paint dot=new Paint(1);dot.setStrokeWidth(.25f);
   for(int j=0;j<1200;j++){
    float x=grain.nextFloat()*20-10,y=grain.nextFloat()*20-10;
    if(x*x+y*y<96){
     dot.setColor(grain.nextBoolean()?0x0dffffff:0x33000000);
     c.drawPoint(x,y,dot);
    }
   }
   int ivory=0xfff2eee2;
   circle(c,0,.45f,6,0xff080808);
   for(int i=0;i<8;i++){box(c,-1.1f,-6.7f,2.2f,3,.35f,ivory);c.rotate(45);}
   circle(c,0,0,5.35f,ivory);circle(c,0,0,2.45f,0xff181819);
   return b;
  }
  final Random shuffle=new Random();
  int style=-1,mode=prefs.getInt("discMode",0);
  float speed=prefs.getInt("rpm",20)/10f;
  boolean wide;
  Labels labels;
  Song labelSong;
  final ArrayList<Integer> bag=new ArrayList<>();
  int nextStyle(){return nextStyle(bag,style);}
  int nextStyle(ArrayList<Integer> bag,int style){
   if(bag.isEmpty()){
    for(int i=0;i<modes.length-2;i++)bag.add(i);
    Collections.shuffle(bag,shuffle);
   }
   if(bag.size()>1&&bag.get(0)==style)Collections.swap(bag,0,1);
   return bag.remove(0);
  }
  final String[] modes={"Acak • A–R","Artwork album","A • Rainbow Silver","B • Classic Silver","C • Handwritten","D • Vintage Recordable","E • Black Titanium","F • Gold Edition","G • Ocean Blue","H • Cherry Red","I • Frosted White","J • Emerald Green","K • Lavender","L • Carbon Black","M • Vintage Orange","N • Crystal Clear","O • Midnight Blue","P • Sakura Pink","Q • Retro Stripe","R • Platinum"};
  boolean classicText=prefs.getBoolean("classic.lettering",false);
  void options(){
   LinearLayout body=new LinearLayout(Main.this);body.setOrientation(1);
   int pad=(int)(22*getResources().getDisplayMetrics().density);
   body.setPadding(pad,pad/2,pad,pad/2);
   boolean isSwiss=theme!=0;
   String[] choices=isSwiss?java.util.Arrays.copyOf(modes,modes.length+1):modes;
   if(isSwiss)choices[modes.length]="S • Mono A (adaptif)";
   Button choice=new Button(Main.this);choice.setText(choices[isSwiss?swiss.mode:mode]);body.addView(choice);
   choice.setOnClickListener(v->new AlertDialog.Builder(Main.this).setTitle("Gaya CD").setSingleChoiceItems(choices,isSwiss?swiss.mode:mode,(dlg,n)->{
    if(isSwiss)swiss.choose(n);
    else {bag.clear();mode=n;shown=-1;printedSong=null;}
    choice.setText(choices[n]);prefs.edit().putInt(isSwiss?"swissDiscMode":"discMode",n).apply();
    invalidate();dlg.dismiss();
   }).show());
   CheckBox lettering=new CheckBox(Main.this);
   lettering.setText("Tampilkan tulisan dan ukiran CD");
   lettering.setChecked(isSwiss?swiss.lettering:classicText);
   body.addView(lettering);
   LinearLayout details=new LinearLayout(Main.this);
   details.setOrientation(LinearLayout.VERTICAL);
   details.setVisibility(lettering.isChecked()?VISIBLE:GONE);
   body.addView(details);
   lettering.setOnCheckedChangeListener((v,on)->{
    prefs.edit().putBoolean(isSwiss?"swiss.lettering":"classic.lettering",on).apply();
    if(isSwiss){swiss.lettering=on;swiss.dirty=true;}
    else {classicText=on;printedSong=null;}
    details.setVisibility(on?VISIBLE:GONE);
    invalidate();
   });
   for(String key:new String[]{"marker","number","discTitle"}){
    CheckBox check=new CheckBox(Main.this);
    check.setText(key.equals("marker")?"Tulisan spidol":key.equals("discTitle")?"Judul lagu di CD (ganti artis)":"Nomor acak • B dan D");
    String option=isSwiss?"swiss."+key:key;
    check.setChecked(prefs.getBoolean(option,!key.equals("discTitle")));
    check.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean(option,on).apply();if(isSwiss)swiss.dirty=true;else printedSong=null;invalidate();});
    details.addView(check);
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
  int backdrop=prefs.getInt("backdrop",Color.BLACK);
  static final int SILVER=4;
  int theme=prefs.getInt("playerTheme",0);
  final Swiss swiss=new Swiss(Main.this,this);
  final Kasetip deck=new Kasetip(Main.this,this);
  final String[] themes={"Graphite","Swiss Audio Light","Swiss Audio Dark","Swiss AMOLED","Portable Silver","Kasetip"};
  void chooseTheme(){
   new AlertDialog.Builder(Main.this).setTitle("Tema pemutar").setSingleChoiceItems(themes,theme,(dialog,n)->{
    if((theme==SILVER)!=(n==SILVER)){shell=lid=spindle=null;lastDraw=0;}
    theme=n; prefs.edit().putInt("playerTheme",n).apply();
    last=SystemClock.uptimeMillis(); invalidate(); dialog.dismiss();
    if(n==0||n==SILVER)swiss.spectrum.stop();else askSpectrum();
   }).show();
  }
  void askSpectrum(){
   if(swiss.spectrum.mode!=3&&!allowed)
    new AlertDialog.Builder(Main.this).setTitle("Spektrum audio")
     .setMessage("Android memerlukan izin mikrofon untuk membaca spektrum keluaran perangkat, termasuk suara aplikasi lain. DISK tidak menyimpan audio.")
     .setPositiveButton("Lanjut",(d,i)->requestPermissions(new String[]{record},42))
     .setNegativeButton("Nanti",null).show();
  }
  final String[] styles={"A — Linear","B — Retro Digital","C — Fluid","Off"};
  final String[] accentNames={"Merah klasik","Oranye","Kuning emas","Hijau","Toska","Biru","Ungu","Merah muda"};
  // Light and dark variants keep small dots visible on both backgrounds.
  final int[] paperAccents={0xffef4728,0xffcf5900,0xffa57500,0xff168044,0xff007e82,0xff1565d8,0xff773dd1,0xffcd226c};
  final int[] nightAccents={0xffef4728,0xffff882d,0xffffcf38,0xff48db84,0xff28ddd0,0xff509aff,0xffb088ff,0xffff669e};
  int accentIndex=prefs.getInt("swissAccent",0);
  int accent(int index){return (theme==1?paperAccents:nightAccents)[index];}
  void chooseAccent(){
   CharSequence[] items=new CharSequence[accentNames.length];
   for(int i=0;i<items.length;i++){
    android.text.SpannableString label=new android.text.SpannableString("●   "+accentNames[i]);
    label.setSpan(new android.text.style.ForegroundColorSpan(accent(i)),0,1,33);
    items[i]=label;
   }
   new AlertDialog.Builder(Main.this).setTitle("Warna aksen Swiss")
    .setSingleChoiceItems(items,accentIndex,(dialog,index)->{
     accentIndex=index;
     prefs.edit().putInt("swissAccent",index).apply();
     invalidate();dialog.dismiss();
    }).setNegativeButton("Batal",null).show();
  }
  void spectrumMenu(){
   Spectrum spec=swiss.spectrum;
   new AlertDialog.Builder(Main.this).setTitle("Spektrum audio").setSingleChoiceItems(styles,spec.mode,(d,n)->{
    spec.mode=n;spec.retry();prefs.edit().putInt("spectrum",n).apply();
    d.dismiss();if(n==3)spec.stop();else askSpectrum();invalidate();
   }).show();
  }
  void settings(){
   if(theme==5){deck.settings();return;}
   String[] entries={"Koleksi musik","Favorit","Pindai ulang dan hentikan musik","Piringan CD dan rotasi","Warna latar","Warna LCD","Edit tampilan","Tema pemutar • "+themes[theme],"Info DISK"};
   if(theme!=0)entries=new String[]{"Koleksi musik","Favorit","Pindai ulang dan hentikan musik","Piringan CD dan rotasi","Tema pemutar • "+themes[theme],"Spektrum audio • "+styles[swiss.spectrum.mode],"Warna aksen • "+accentNames[accentIndex],"Badge Hi-Res / Lossless • "+(swiss.badges?"On":"Off"),"Info DISK"};
   if(theme==SILVER)entries=new String[]{"Koleksi musik","Favorit","Pindai ulang dan hentikan musik","Tema pemutar • Portable Silver","Info DISK"};
   new AlertDialog.Builder(Main.this).setTitle("Pengaturan").setItems(entries,(a,i)->{
    if(i<2)library(i==1);
    else if(i==2){stopService(new Intent(Main.this,Player.class));postDelayed(()->scan(),350);}
   else if(theme==SILVER&&i==3)chooseTheme();
   else if(i==3)options();
    else if(theme!=SILVER&&(theme==0?i==7:i==4))chooseTheme();
    else if(theme==0&&i==4)new BackgroundPicker(Main.this,backdrop,
     color->{backdrop=color;invalidate();},
     color->prefs.edit().putInt("backdrop",color).apply());
    else if(theme==0&&i==5)new BackgroundPicker(Main.this,glassColor,this::previewGlass,
     color->prefs.edit().putInt("glassColor",color).apply(),true);
    else if(theme!=0&&i==5)spectrumMenu();
    else if(i==6){if(theme==0)layout.start();else chooseAccent();}
    else if(theme!=0&&theme!=SILVER&&i==7){
     swiss.badges=!swiss.badges;
     prefs.edit().putBoolean("swissBadges",swiss.badges).apply();
     invalidate();
     android.widget.Toast.makeText(Main.this,swiss.badges?"Badge aktif":"Badge nonaktif",0).show();
    }
    else new AlertDialog.Builder(Main.this).setTitle("DISK 0.21.0").setMessage("Pemutar pribadi • LibVLC • DSEG\nTema penggemar independen. Tidak berafiliasi dengan Sony.").setPositiveButton("Tutup",null).show();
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
    if(labelSong!=song){labels.next();labelSong=song;}
    labels.lettering(classicText);
    labels.draw(c,style,song.artist,prefs.getBoolean("discTitle",false)?song.title:null,prefs.getBoolean("marker",true),prefs.getBoolean("number",true));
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
   if(theme==SILVER){
    circle(c,0,0,40,0xff424247);
    circle(c,0,0,39,0xff89898a);
    shade(-38,38,0xff77777a,0xff49494c);
    circle(c,0,0,38,white);finishPaint();
    Paint type=new Paint(Paint.ANTI_ALIAS_FLAG);
    type.setTextAlign(Paint.Align.CENTER);type.setTextSize(5.6f);
    type.setColor(0xff19191c);
    Path arc=new Path();
    arc.addArc(new RectF(-26,-26,26,26),180,180);
    c.drawTextOnPath("COMPACT DISC",arc,0,0,type);
    arc.reset();arc.addArc(new RectF(-31,-31,31,31),180,-180);
    c.drawTextOnPath("DIGITAL AUDIO",arc,0,0,type);
    circle(c,0,0,19,0xff88888b);circle(c,0,0,18,0xff101012);
    for(int i=0;i<3;i++){
     c.drawArc(-17,-17,17,17,-86,112,true,type);
     box(c,-1,-17,2,9,1,0xff48484b);c.rotate(120);
    }
    circle(c,0,0,7,0xff343438);circle(c,0,0,6,0xff19191d);
   }
   return spindle;
  }
  float originX,originY,discX,discY,keyX,keyY,gearX,gearY,lcdX,lcdY;
  final Paint silver=new Paint(Paint.ANTI_ALIAS_FLAG);
  final Paint bodyPaint=new Paint();
  final Paint legend=new Paint(Paint.ANTI_ALIAS_FLAG);
  void portable(Canvas c){
   originX=(getWidth()-(wide?680:340)*scale)/2;
   originY=(getHeight()-(wide?340:704)*scale)/2;
   discX=wide?166:170;discY=wide?170:264;
   keyX=lcdX=wide?504:170;keyY=wide?240:612;lcdY=wide?137:524;
   gearX=wide?645:300;gearY=wide?33:54;
   if(silver.getShader()==null){
    silver.setShader(new SweepGradient(0,0,new int[]{
     0xfff5fcff,0xffeae2ca,0xffa6a6ac,0xff73757b,0xffdedddd,0xfffefeff,
     0xffd6f3f4,0xffdcc9d6,0xffa1a0a1,0xfffaf1d7,0xfff5fcff,
     0xffc9cbd1,0xff84878b,0xffd5d4d2,0xfffafafa,0xffd0f3ef,
     0xffeed3e2,0xffa4a4a5,0xffcecccc,0xfffff3dc,0xfff5fcff},null));
    bodyPaint.setShader(new RadialGradient(170,155,570,0xff39393c,0xff19191b,Shader.TileMode.CLAMP));
    legend.setTextAlign(Paint.Align.CENTER);legend.setColor(0xffa5a5a8);legend.setTextSize(6.5f);
   }
   c.save();c.translate(originX,originY);c.scale(scale,scale);c.drawPaint(bodyPaint);
   Song song=songs.isEmpty()?null:songs.get(index);
   boolean on=live!=null&&live.playing();
   long now=SystemClock.uptimeMillis();
   if(on)angle=(angle+Math.min(50,now-last)*.028f*speed)%360;
   last=now;
   c.save();c.translate(discX,discY);
   if(shell==null)hardware();
   for(int i=0;i<8;i++)circle(c,0,7,156+i,0x12000000);
   p.setColor(white);c.drawBitmap(shell,null,bounds,p);
   c.save();c.rotate(angle);c.drawCircle(0,0,128,silver);c.restore();
   if(spindle==null)spindle=makeSpindle();
   p.setColor(white);c.drawBitmap(spindle,null,spindleBox,p);
   c.drawBitmap(lid,null,bounds,p);c.restore();
   int d=live!=null&&live.ready?live.duration():0;
   int t=scrub>=0?(int)(scrub*d):d>0?live.position():0;
   c.save();c.translate(lcdX,lcdY);c.scale(1.1f,1.1f);c.translate(-180,-475);
   int saved=glassColor;glassColor=0xffc6c9ad;
   try{lcd(c,song,on,t,d);}finally{glassColor=saved;c.restore();}
   controls(c,on);
   c.drawText("ANTI-SHOCK MEMORY SYSTEM",keyX,keyY+45,legend);
   c.drawText("COMPACT DISC PLAYER",keyX,keyY+54,legend);
   c.restore();
   if(on)postInvalidateOnAnimation();else postInvalidateDelayed(200);
  }
  protected void onDraw(Canvas c){
   c.drawColor(backdrop);wide=getWidth()>getHeight();
   scale=wide?Math.min(getWidth()/680f,getHeight()/340f):Math.min(getWidth()/340f,getHeight()/704f);
   if(theme==5){deck.draw(c);return;}
   if(theme==SILVER){portable(c);return;}
   if(theme!=0){
    swiss.draw(c,theme,songs.isEmpty()?null:songs.get(index),status);
    return;
   }
   layout.viewport(getWidth(),getHeight(),scale);
   layout.begin(c);
   Song s=songs.isEmpty()?null:songs.get(index);
   if(s!=null&&shown!=index){
    shown=index;cover=null;angle=0;
    if(mode!=1)style=mode>=2?mode-2:nextStyle();
    if(mode==1)    new Thread(()->{try{Bitmap b=getContentResolver().loadThumbnail(s.uri,new Size(800,800),null);
     Bitmap art=b.getConfig()==Bitmap.Config.HARDWARE?b.copy(Bitmap.Config.ARGB_8888,false):b;
     post(()->{if(!songs.isEmpty()&&songs.get(index)==s){cover=art;invalidate();}});}catch(Exception ignored){}}).start();
   }
   boolean on=live!=null&&live.playing();
   long now=SystemClock.uptimeMillis();if(on)angle=(angle+Math.min(50,now-last)*.028f*speed)%360;last=now;
   layout.place(c,LayoutEditor.DISC,DISC_Y);c.translate(180,DISC_Y);
   if(shell==null)hardware();
   p.setColor(white);c.drawBitmap(shell,null,bounds,p);
   c.save();c.rotate(angle);
   if(printed==null||printedSong!=s||source!=cover)printDisc(s);
   p.setColor(white);c.drawBitmap(printed,null,face,p);
   c.restore();
   // The lens highlights and spindle use the same origin as the rotating print.
   c.drawCircle(0,0,128,sheen);
   if(classicText&&s!=null&&markedSong!=s)engrave(s);
   if(spindle==null)spindle=makeSpindle();
   p.setColor(white);c.drawBitmap(spindle,null,spindleBox,p);
   if(classicText&&s!=null){
    c.save();c.rotate(angle);c.drawBitmap(matrixMark,null,markBox,p);c.restore();
   }
   p.setColor(white);c.drawBitmap(lid,null,bounds,p);c.restore();


   int d=live!=null&&live.ready?live.duration():0,t=d>0?live.position():0;
   layout.place(c,LayoutEditor.LCD,475);c.scale(PANEL_SCALE,PANEL_SCALE,180,475);
   lcd(c,s,on,scrub>=0?(int)(scrub*d):t,d);
   c.restore();
   controls(c,on);
   layout.end(c);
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
   
   if(theme==5)return deck.touch(e);
   if(theme!=0&&theme!=SILVER)return swiss.touch(e);
   if(layout.editing)return layout.handle(e);
   int action=e.getActionMasked();
   float x,y;
   int k;
   if(theme==SILVER){
    if(scale<=0)return true;
    float u=(e.getX()-originX)/scale,v=(e.getY()-originY)/scale;
    boolean gearHit=Math.hypot(u-gearX,v-gearY)<=25;
    if(action==MotionEvent.ACTION_DOWN){
     activePart=gearHit?LayoutEditor.GEAR:
      Math.abs(u-keyX)<=122&&Math.abs(v-keyY)<=30?LayoutEditor.KEYS:
      Math.abs(u-lcdX)<=144&&Math.abs(v-lcdY)<=50?LayoutEditor.LCD:
      Math.hypot(u-discX,v-discY)<=158?LayoutEditor.DISC:-1;
    }
    if(activePart<0)return true;
    x=180+u-discX;y=DISC_Y+v-discY;k=-1;
    if(activePart==LayoutEditor.GEAR)k=gearHit?3:-1;
    if(activePart==LayoutEditor.KEYS)k=key(180+(u-keyX)/PANEL_SCALE,KEYS_Y+(v-keyY)/PANEL_SCALE);
    if(activePart==LayoutEditor.LCD){
     x=180+(u-lcdX)/1.1f;y=475+(v-lcdY)/1.1f;
    }
   }else{
    if(action==MotionEvent.ACTION_DOWN)activePart=layout.target(e);
    if(activePart<0)return true;
    x=180+layout.localX(activePart,e.getX());
    y=layout.localY(activePart,e.getY())+(activePart==LayoutEditor.DISC?DISC_Y:
      activePart==LayoutEditor.LCD?475:activePart==LayoutEditor.KEYS?KEYS_Y:GEAR_Y);
    k=activePart==LayoutEditor.GEAR?3:activePart==LayoutEditor.KEYS?key(x,y):-1;
    if(activePart==LayoutEditor.GEAR&&action!=MotionEvent.ACTION_DOWN&&layout.target(e)!=activePart)k=-1;
  }
   if(action==MotionEvent.ACTION_CANCEL){pressed=startKey=-1;scrub=-1;invalidate();return true;}
   if(action==MotionEvent.ACTION_DOWN){
    startKey=pressed=k;released=-1;
    if(k>=0)performHapticFeedback(k<3&&Build.VERSION.SDK_INT>=30?HapticFeedbackConstants.CLOCK_TICK:HapticFeedbackConstants.KEYBOARD_TAP);
    if(activePart==LayoutEditor.LCD&&y>=483&&y<=521&&x>=60&&x<=300&&live!=null&&live.ready)scrub=0;
   }
   if(startKey>=0){
    pressed=k==startKey?k:-1;
    if(action==MotionEvent.ACTION_UP){
     released=pressed;releaseAt=SystemClock.uptimeMillis()+65;pressed=startKey=-1;
     if(released==3)settings();
     else if(released>=0&&!songs.isEmpty())command(k==0?previousIndex():k==2?nextIndex():-1);
    }
    invalidate();return true;
   }
   if(scrub>=0){
    scrub=Math.max(0f,Math.min(1f,((x-180)/(theme==SILVER?1f:PANEL_SCALE)+35)/90));
    if(action==MotionEvent.ACTION_UP){
     if(live!=null&&live.ready)live.seek((int)(scrub*live.duration()));
     scrub=-1;
    }
    invalidate();return true;
   }
   if(activePart==LayoutEditor.DISC&&y<=DISC_Y+108&&Math.hypot(x-180,y-DISC_Y)<=158&&!songs.isEmpty()){discTaps.onTouchEvent(e);return true;}
   if(action!=MotionEvent.ACTION_UP)return true;
   if(songs.isEmpty()){scan();return true;}
   if(activePart==LayoutEditor.DISC&&Math.abs(x-180)<=34&&Math.abs(y-DISC_Y-129)<=21)library(false);
   else if(activePart==LayoutEditor.LCD&&y>=430&&y<483&&x>=50&&x<=310)library(false);
   invalidate();return true;
  }
 }
}
