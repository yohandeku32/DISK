package id.deku.disk;

import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.Locale;

final class SwissSettings extends LinearLayout {
 final Main host;
 final Main.Panel panel;
 final Swiss swiss;
 final SharedPreferences prefs;
 final ScrollView scroll;
 final LinearLayout body;
 final TextView back;
 int ink,paper,accent,number,rootScroll;
 String page="";
 final static String ROOT="SETTINGS",THEME="TEMA",COLOR="WARNA AKSEN",DISC="PIRINGAN",
  SPECTRUM="SPEKTRUM",SCAN="PINDAI ULANG",INFO="INFO DISK",MIC="IZIN AUDIO";

 SwissSettings(Main h){
  super(h);host=h;panel=h.panel;swiss=panel.swiss;prefs=h.prefs;
  setOrientation(VERTICAL);
  back=label("←  KEMBALI",14,false);
  back.setOnClickListener(v->back());
  scroll=new ScrollView(h);
  body=new LinearLayout(h);body.setOrientation(VERTICAL);
  scroll.addView(body,-1,-2);
  show(ROOT);
 }
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 TextView label(String value,int size,boolean bold){
  TextView t=new TextView(host);t.setText(value);t.setTextSize(size);t.setTextColor(ink);
  t.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.MONOSPACE);
  t.setGravity(Gravity.CENTER_VERTICAL);return t;
 }
 LinearLayout line(LinearLayout parent,int height){
  LinearLayout l=new LinearLayout(host);l.setGravity(Gravity.CENTER_VERTICAL);
  l.setMinimumHeight(dp(height));l.setPadding(dp(18),dp(6),dp(18),dp(6));
  parent.addView(l,-1,-2);return l;
 }
 void rule(LinearLayout parent){
  View v=new View(host);v.setBackgroundColor((ink&0xffffff)|0x78000000);parent.addView(v,-1,1);
 }
 void section(String title){
  TextView t=label(title,13,false);t.setTextColor(accent);
  line(body,36).addView(t);rule(body);
 }
 void row(String name,String value,Runnable action){row(name,value,0,action);}
 void row(String name,String value,int swatch,Runnable action){
  LinearLayout l=line(body,52);
  l.addView(label(String.format(Locale.US,"%02d",++number),13,false),dp(34),-2);
  TextView key=label(name,16,true);
  l.addView(key,new LayoutParams(0,-2,1));
  if(swatch!=0){
   View square=new View(host);android.graphics.drawable.GradientDrawable chip=new android.graphics.drawable.GradientDrawable();chip.setColor(swatch);chip.setStroke(1,ink);square.setBackground(chip);l.addView(square,dp(15),dp(15));
  }
  TextView val=label(value,13,false);val.setMaxWidth(dp(136));val.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
  val.setPadding(dp(6),0,0,0);
  if(value.equals("ON")||value.equals("✓")){val.setTextColor(accent);key.setTextColor(accent);}
  l.addView(val);l.setOnClickListener(v->action.run());
  l.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf((accent&0xffffff)|0x28000000),null,new android.graphics.drawable.ColorDrawable(Color.WHITE)));
  rule(body);
 }
 void back(){
  if(page.equals("WARNA BEBAS")){show(COLOR);return;}
  if(page.equals(MIC)){show(SPECTRUM);return;}
  if(!page.equals(ROOT)){show(ROOT);return;}
  host.settingsPage=null;
  if(host.tracks==null)host.closeLibrary();
  else{
   TrackIndex old=host.tracks;
   int first=old.list.getFirstVisiblePosition();
   host.library(old.favorites);
   host.tracks.reverse=old.reverse;host.tracks.reload();
   if(old.search.getVisibility()==VISIBLE){
    host.tracks.findViewWithTag("search").performClick();
    host.tracks.search.setText(old.search.getText());
   }
   host.tracks.list.setSelection(first);
  }
 }
 void show(String target){
  if(ROOT.equals(page))rootScroll=scroll.getScrollY();
  int offset=target.equals(ROOT)?rootScroll:target.equals(page)?scroll.getScrollY():0;
  page=target;number=0;
  paper=panel.theme==1?0xfffaf7f0:panel.theme==2?0xff101010:Color.BLACK;
  ink=panel.theme==1?0xff101010:0xfffaf7f0;accent=panel.accent(panel.accentIndex);
  setBackgroundColor(paper);removeAllViews();body.removeAllViews();
  LinearLayout header=line(this,60);
  header.addView(label("DISK",26,true),new LayoutParams(0,-2,1));
  back.setTextColor(ink);back.setMinHeight(dp(48));
  if(back.getParent()!=null)((ViewGroup)back.getParent()).removeView(back);
  header.addView(back);rule(this);
  addView(scroll,new LayoutParams(-1,0,1));
  LinearLayout meta=line(body,44);
  TextView mark=label("■ ",18,false);mark.setTextColor(accent);meta.addView(mark);
  meta.addView(label("SYSTEM / 0.30.1",13,false),new LayoutParams(0,-2,1));
  meta.addView(new View(host){
   final Paint paint=new Paint();
   protected void onDraw(Canvas c){
    paint.setColor(ink);int x=0;
    for(char ch:"312132114121312211412331214132".toCharArray()){
     int w=dp(ch-'0');c.drawRect(x,0,x+w,getHeight(),paint);x+=w+dp(2);
    }
   }
  },dp(118),dp(20));
  rule(body);line(body,72).addView(label(target,target.length()>9?32:40,true));rule(body);
  switch(target){
   case ROOT:
    section("KOLEKSI");
    row("Koleksi musik",Player.songs.size()+"  ›",()->open(false));
    row("Favorit","›",()->open(true));
    row("Durasi minimum",host.minimumSeconds()+" detik  ›",()->show("DURASI MINIMUM"));
    row("Pindai ulang","›",()->show(SCAN));
    section("TAMPILAN");
    row("Tema",panel.themes[panel.theme-1]+"  ›",()->show(THEME));
    row("Warna aksen",(panel.accentIndex==-1?AccentPicker.hex(accent):panel.accentNames[panel.accentIndex])+"  ›",accent,()->show(COLOR));
    row("Piringan",Reel.names[swiss.reel.style]+"  ›",()->show(DISC));
    section("AUDIO");
    row("Spektrum",panel.styles[swiss.spectrum.mode]+"  ›",()->show(SPECTRUM));
    toggle("Hi-Res / Lossless","swissBadges",swiss.badges,()->swiss.badges=!swiss.badges);
    toggle("Suara klik tombol",PianoKeys.SOUND,prefs.getBoolean(PianoKeys.SOUND,true),()->{});
    section("SISTEM");row("Info DISK","0.30.1  ›",()->show(INFO));break;
   case THEME:
    preview();
    for(int i=0;i<3;i++){
     int n=i+1;
     row(panel.themes[i],panel.theme==n?"✓":"",n==1?0xfffaf7f0:n==2?0xff101010:Color.BLACK,()->{
      panel.theme=n;save("playerTheme",n);show(THEME);
     });
    }break;
   case COLOR:
    int initial=prefs.getInt("customAccent",accent);
    row("Pilih warna bebas",AccentPicker.hex(initial)+"  ›",initial,()->show("WARNA BEBAS"));
    if(panel.accentIndex==-1)section("AKTIF  "+AccentPicker.hex(accent));
    section("WARNA BAWAAN");
    for(int i=0;i<panel.accentNames.length;i++){
     int n=i;
     row(panel.accentNames[i],n==panel.accentIndex?"✓":"",panel.accent(n),()->{
      panel.accentIndex=n;save("swissAccent",n);show(COLOR);
     });
    }break;
   case "WARNA BEBAS":
    body.addView(new AccentPicker(host,ink,paper,prefs.getInt("customAccent",accent),color->{
     panel.customAccent=color;panel.accentIndex=-1;
     prefs.edit().putInt("customAccent",color).putInt("swissAccent",-1).apply();
     show(COLOR);
    }),-1,-2);
    break;
   case DISC:disc();break;
   case SPECTRUM:
    for(int i=0;i<panel.styles.length;i++){
     int n=i;
     row(panel.styles[i],swiss.spectrum.mode==i?"✓":"",()->{
      swiss.spectrum.mode=n;swiss.spectrum.retry();save("spectrum",n);
      if(n==3)swiss.spectrum.stop();
      show(n!=3&&!host.allowed?MIC:SPECTRUM);
     });
    }break;
   case MIC:
    note("Android memerlukan izin mikrofon untuk membaca spektrum keluaran perangkat, termasuk suara aplikasi lain. DISK tidak menyimpan audio.");
    row("Lanjut","→",()->{show(SPECTRUM);host.requestPermissions(new String[]{host.record},42);});
    row("Nanti","←",()->show(SPECTRUM));break;
   case "DURASI MINIMUM":
    note("Lagu yang lebih pendek akan dilewati saat pemindaian. File di HP tetap tersimpan.");
    for(int seconds:new int[]{20,30}){
     row(seconds+" detik",host.minimumSeconds()==seconds?"✓":"",()->{
      save(DurationFilter.KEY,seconds);show("DURASI MINIMUM");
     });
    }
    row("Pindai ulang sekarang","›",()->show(SCAN));
    break;
   case SCAN:
    note("Pemutaran akan berhenti. DISK akan memasukkan lagu berdurasi minimal "+host.minimumSeconds()+" detik.");
    row("Hentikan dan pindai","→",()->{
     host.settingsPage=null;host.closeLibrary();host.stopService(new Intent(host,Player.class));
     panel.postDelayed(host::scan,350);
    });
    row("Batal","←",()->show(ROOT));break;
   case INFO:
    note("DISK 0.30.1\nSwiss Index · LibVLC · FFmpegKit\n\nSuara tombol Casio AS-51R oleh OneKellyOrdered (CC0)\nFreesound 624637\n\nPemutar musik lokal independen. Tidak berafiliasi dengan Sony.");break;
  }
  scroll.post(()->scroll.scrollTo(0,offset));
 }
 void open(boolean fav){host.settingsPage=null;host.library(fav);}
 void note(String s){line(body,80).addView(label(s,15,false));rule(body);}
 void save(String key,int n){prefs.edit().putInt(key,n).apply();}
 void toggle(String title,String key,boolean on,Runnable change){
  row(title,on?"ON":"OFF",()->{
   change.run();prefs.edit().putBoolean(key,!on).apply();show(page);
  });
 }
 String speed(){return String.format(Locale.US,"%.1f×",panel.speed);}
 void disc(){
  preview();
  section("GAYA PIRINGAN");
  for(int i=0;i<Reel.names.length;i++){
   int n=i;
   row(Reel.names[i],swiss.reel.style==n?"✓":"",()->{
    swiss.reel.style=n;save(Reel.KEY,n);show(DISC);
   });
  }
  TextView rate=label("ROTASI   "+speed(),15,false);line(body,42).addView(rate);
  SeekBar slider=new SeekBar(host);slider.setMin(5);slider.setMax(50);slider.setProgress(Math.round(panel.speed*10));
  slider.setContentDescription("Kecepatan rotasi");
  slider.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
  slider.setProgressTintList(android.content.res.ColorStateList.valueOf(ink));
  slider.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf((ink&0xffffff)|0x40000000));
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar b,int n,boolean user){
    if(user){panel.speed=n/10f;rate.setText("ROTASI   "+speed());save("rpm",n);}
   }
   public void onStartTrackingTouch(SeekBar b){}
   public void onStopTrackingTouch(SeekBar b){}
  });
  body.addView(slider,-1,dp(48));rule(body);
  if(swiss.reel.style==Reel.MONO)toggle("Ukiran Mono","swiss.lettering",swiss.lettering,()->swiss.lettering=!swiss.lettering);
 }
 void preview(){
  LinearLayout l=line(body,162);
  l.addView(new View(host){
   final Paint p=new Paint(1);
   protected void onDraw(Canvas c){
    swiss.reel.draw(c,getWidth()/2f,getHeight()/2f,Math.min(getWidth(),getHeight())*.46f,0,panel.theme,accent);
   }
  },new LayoutParams(0,dp(144),1));
  LinearLayout detail=new LinearLayout(host);detail.setOrientation(VERTICAL);
  l.addView(detail,new LayoutParams(0,-2,1));
  detail.addView(label(panel.themes[panel.theme-1].toUpperCase(Locale.ROOT),16,true),-1,dp(44));
  rule(detail);detail.addView(label(speed(),14,false),-1,dp(44));rule(detail);
  TextView active=label("●  AKTIF",14,false);active.setTextColor(accent);detail.addView(active,-1,dp(44));
  rule(body);
 }
}
