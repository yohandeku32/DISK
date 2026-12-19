package id.deku.disk;

import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.text.*;
import android.view.inputmethod.InputMethodManager;
import java.util.*;
import static id.deku.disk.Player.*;

final class TrackIndex extends LinearLayout {
 final Main host;
 final boolean favorites;
 final int ink,paper,accent;
 final ListView list;
 final EditText search;
 final TextView count,empty,title,artist,play,start,end;
 final ArrayList<Integer> ids=new ArrayList<>();
 final SeekBar progress;
 final View disc;
 final android.animation.ValueAnimator spin=android.animation.ValueAnimator.ofFloat(0f,360f);
 final String[] levels={"▂▆▄","▄▃▆","▆▄▂","▃▆▃"};
 int selected=-1;
 boolean running,reverse,seeking;
 final BaseAdapter adapter=new BaseAdapter(){
  public int getCount(){return ids.size();}
  public Song getItem(int i){return songs.get(ids.get(i));}
  public long getItemId(int i){return ids.get(i);}
  public View getView(int i,View recycled,ViewGroup parent){
   Row row=recycled==null?new Row():(Row)recycled;
   row.bind(ids.get(i),getItem(i));
   return row;
  }
 };
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 LinearLayout line(LinearLayout parent,int height){
  LinearLayout l=new LinearLayout(host);
  l.setGravity(Gravity.CENTER_VERTICAL);
  l.setPadding(dp(16),0,dp(12),0);
  parent.addView(l,-1,dp(height));
  return l;
 }
 void rule(){
  View v=new View(host);v.setBackgroundColor((ink&0xffffff)|0x80000000);addView(v,-1,1);
 }
 TextView text(LinearLayout parent,String value,int size,boolean bold,int width){
  TextView t=new TextView(host);
  t.setText(value);t.setTextColor(ink);t.setTextSize(size);
  t.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.MONOSPACE);
  t.setSingleLine();t.setEllipsize(TextUtils.TruncateAt.END);
  t.setGravity(width>0?Gravity.CENTER:Gravity.CENTER_VERTICAL);
  parent.addView(t,new LayoutParams(width>0?dp(width):width,width>0?-1:-2,width==0?1:0));
  return t;
 }
 LinearLayout stack(LinearLayout parent){
  LinearLayout col=new LinearLayout(host);col.setOrientation(VERTICAL);
  parent.addView(col,new LayoutParams(0,-2,1));return col;
 }
 TrackIndex(Main main,boolean fav){
  super(main);host=main;favorites=fav;
  int theme=main.panel.theme;
  paper=theme==1?0xfffaf7f0:theme==2?0xff101010:Color.BLACK;
  ink=theme==1?0xff101010:0xfffaf7f0;
  accent=main.panel.accent(main.panel.accentIndex);
  setBackgroundColor(paper);setOrientation(VERTICAL);
  boolean wide=getResources().getConfiguration().orientation==2;
  LinearLayout top=line(this,50);
  TextView logo=text(top,"DISK",25,true,0);
  logo.setOnClickListener(v->main.closeLibrary());
  search=new EditText(main);search.setSingleLine();search.setHint("Cari lagu atau artis");
  search.setHintTextColor(ink);search.setTextColor(ink);search.setVisibility(GONE);
  top.addView(search,new LayoutParams(0,-2,1));
  ImageButton find=new ImageButton(main);
  find.setTag("search");find.setBackgroundColor(paper);find.setImageResource(android.R.drawable.ic_menu_search);
  find.setColorFilter(ink);find.setContentDescription("Cari lagu atau artis");
  top.addView(find,dp(48),-1);
  find.setOnClickListener(v->{
   boolean open=search.getVisibility()!=VISIBLE;
   logo.setVisibility(open?GONE:VISIBLE);search.setVisibility(open?VISIBLE:GONE);
   InputMethodManager im=main.getSystemService(InputMethodManager.class);
   if(open){search.requestFocus();im.showSoftInput(search,0);}
   else{search.setText("");im.hideSoftInputFromWindow(getWindowToken(),0);}
  });
  View settings=new View(main){
   final Paint p=new Paint(1);
   protected void onDraw(Canvas c){
    p.setStrokeWidth(dp(1.6f));
    for(int i=0;i<3;i++){
     int y=getHeight()/2+dp(7*(i-1)),x=dp(i==1?18:29);
     p.setColor(ink);c.drawLine(dp(12),y,dp(36),y,p);c.drawCircle(x,y,dp(3),p);
     p.setColor(paper);c.drawCircle(x,y,dp(1.5f),p);
    }
   }
  };
  settings.setContentDescription("Pengaturan");top.addView(settings,dp(48),-1);
  settings.setOnClickListener(v->{main.panel.settings();});
  rule();
  LinearLayout meta=line(this,42);
  text(meta,"■ ",18,false,-2).setTextColor(accent);
  count=text(meta,"",15,false,0);
  meta.addView(new View(main){
   final Paint p=new Paint();
   protected void onDraw(Canvas c){
    p.setColor(ink);int x=0;
    for(char ch:"312132114121312211412331214132".toCharArray()){
     int w=dp(ch-'0');c.drawRect(x,dp(11),x+w,dp(31),p);x+=w+dp(1.7f);
    }
   }
  },dp(115),-1);
  if(wide)meta.setVisibility(GONE);else rule();
  LinearLayout heading=line(this,wide?48:62);
  text(heading,fav?"FAVORITES":"TRACKS",wide?22:32,true,0);
  TextView sort=text(heading,"↑↓",21,false,48);sort.setContentDescription("Balik urutan judul");
  sort.setOnClickListener(v->{reverse=!reverse;sort.setText(reverse?"↓↑":"↑↓");reload();listToTop();});
  rule();
  list=new ListView(main);list.setAdapter(adapter);
  list.setDivider(new android.graphics.drawable.ColorDrawable((ink&0xffffff)|0x60000000));
  list.setDividerHeight(1);
  addView(list,new LayoutParams(-1,0,1));
  empty=text(this,"",14,false,-1);empty.setGravity(Gravity.CENTER);
  empty.setLayoutParams(new LayoutParams(-1,0,1));list.setEmptyView(empty);
  list.setOnItemClickListener((a,v,i,id)->{main.command(ids.get(i));main.closeLibrary();});
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){}
   public void afterTextChanged(Editable e){reload();listToTop();}
  });
  rule();
  progress=new SeekBar(main);progress.setMax(1000);progress.setContentDescription("Posisi lagu");
  progress.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
  progress.setProgressTintList(android.content.res.ColorStateList.valueOf(ink));
  progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf((ink&0xffffff)|0x38000000));
  addView(progress,-1,dp(wide?22:32));
  progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   int track;
   public void onStartTrackingTouch(SeekBar b){seeking=true;track=index;}
   public void onProgressChanged(SeekBar b,int n,boolean user){}
   public void onStopTrackingTouch(SeekBar b){
    if(track==index&&live!=null&&live.ready)live.seek((int)(live.duration()*(b.getProgress()/1000f)));
    seeking=false;
   }
  });
  LinearLayout times=line(this,18);
  start=text(times,"",12,false,0);end=text(times,"",12,false,-2);
  if(wide)times.setVisibility(GONE);
  LinearLayout mini=line(this,wide?54:78);
  mini.setOnClickListener(v->main.closeLibrary());
  disc=new View(main){
   final Paint p=new Paint(1);
   protected void onDraw(Canvas c){
    float r=getWidth()/2f;c.translate(r,r);
    p.setColor(ink);c.drawCircle(0,0,r,p);
    p.setColor(paper);c.drawCircle(0,0,r*.14f,p);c.drawCircle(0,-r*.72f,dp(1.5f),p);
    p.setStyle(Paint.Style.STROKE);c.drawCircle(0,0,r*.91f,p);c.drawCircle(0,0,r*.29f,p);
    p.setStyle(Paint.Style.FILL);
   }
  };
  spin.setInterpolator(new android.view.animation.LinearInterpolator());
  spin.setDuration(Math.round(360f/(.028f*main.panel.speed)));
  spin.setRepeatCount(android.animation.ValueAnimator.INFINITE);
  spin.addUpdateListener(a->disc.setRotation(main.panel.angle+(float)a.getAnimatedValue()));
  mini.addView(disc,dp(44),dp(44));
  LinearLayout info=stack(mini);info.setPadding(dp(10),0,dp(4),0);
  title=text(info,"",14,true,-1);artist=text(info,"",12,false,-1);
  play=text(mini,"▶",18,true,48);
  android.graphics.drawable.GradientDrawable round=new android.graphics.drawable.GradientDrawable();
  round.setShape(android.graphics.drawable.GradientDrawable.OVAL);round.setColor(ink);
  play.setLayoutParams(new LayoutParams(dp(44),dp(44)));play.setBackground(round);play.setTextColor(paper);
  play.setOnClickListener(v->{if(!songs.isEmpty())main.command(-1);});
  TextView next=text(mini,"▶I",17,true,48);next.setContentDescription("Lagu berikutnya");
  next.setOnClickListener(v->{if(!songs.isEmpty())main.command(nextIndex());});
  reload();list.setSelectionFromTop(Math.max(0,ids.indexOf(index)-3),0);
 }
 void listToTop(){list.setSelection(0);}
 void reload(){
  ids.clear();String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
  for(int i=0;i<songs.size();i++){
   Song s=songs.get(i);
   if(favorites&&!host.prefs.getBoolean(s.uri.toString(),false))continue;
   if(q.isEmpty()||s.title.toLowerCase(Locale.ROOT).contains(q)||s.artist.toLowerCase(Locale.ROOT).contains(q))ids.add(i);
  }
  if(reverse)Collections.reverse(ids);
  count.setText(ids.size()+" TRACKS");
  empty.setText(!q.isEmpty()?"Tidak ada hasil":favorites?"Belum ada favorit":"Belum ada lagu");
  selected=-1;adapter.notifyDataSetChanged();
 }
 final class Row extends LinearLayout{
  final TextView number,name,by,bars,length;
  Row(){
   super(TrackIndex.this.getContext());setGravity(Gravity.CENTER_VERTICAL);
   setPadding(dp(16),dp(7),dp(16),dp(7));setMinimumHeight(dp(54));
   number=text(this,"",14,false,-2);number.setMinWidth(dp(43));number.setPadding(0,0,dp(6),0);
   LinearLayout col=stack(this);
   name=text(col,"",16,true,-1);by=text(col,"",13,false,-1);
   bars=text(this,"",13,false,26);length=text(this,"",14,false,-2);
  }
  void bind(int id,Song song){
   boolean current=id==index;
   int color=current?accent:ink;
   number.setText(String.format(Locale.US,"%03d",id+1));
   name.setText(song.title.toUpperCase(Locale.ROOT));by.setText(song.artist);
   length.setText(song.length>0?host.panel.time(song.length):"–:–");
   bars.setText(current?(running?"▂▆▄":"Ⅱ"):"");
   number.setTextColor(color);name.setTextColor(color);by.setTextColor(color);
   bars.setTextColor(color);length.setTextColor(color);
  }
 }
 final Runnable tick=new Runnable(){
  public void run(){
   if(!isAttachedToWindow())return;
   boolean on=live!=null&&live.playing();
   if(selected!=index||running!=on){
    selected=index;running=on;adapter.notifyDataSetChanged();
    Song s=songs.isEmpty()?null:songs.get(index);
    title.setText(s==null?"DISK":s.title.toUpperCase(Locale.ROOT));artist.setText(s==null?"":s.artist);
    play.setText(on?"Ⅱ":"▶");play.setContentDescription(on?"Jeda":"Putar");
   }
   if(on&&host.visible){
    if(!spin.isStarted())spin.start();
    int pos=list.getFirstVisiblePosition();
    for(int k=0;k<list.getChildCount();k++){
     if(pos+k<ids.size()&&ids.get(pos+k)==index&&list.getChildAt(k) instanceof Row)
      ((Row)list.getChildAt(k)).bars.setText(levels[(int)(android.os.SystemClock.uptimeMillis()/250%4)]);
    }
   }else stopSpin();
   int d=live==null?0:live.duration(),t=live==null?0:live.position();
   progress.setEnabled(d>0);
   if(!seeking)progress.setProgress(d>0?(int)(1000f*t/d):0);
   start.setText(host.panel.time(t));end.setText("−"+host.panel.time(Math.max(0,d-t)));
   postDelayed(this,250);
  }
 };
 void stopSpin(){
  if(spin.isStarted()){host.panel.angle=disc.getRotation()%360;spin.cancel();}
 }
 protected void onAttachedToWindow(){super.onAttachedToWindow();post(tick);}
 protected void onDetachedFromWindow(){removeCallbacks(tick);stopSpin();super.onDetachedFromWindow();}
}
