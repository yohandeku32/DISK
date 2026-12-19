package id.deku.disk;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.Locale;
import java.util.function.IntConsumer;

final class AccentPicker extends LinearLayout {
 final int ink,paper;
 final float[] hsv=new float[3];
 final EditText field;
 final TextView sample,apply,notice;
 final Plane plane;
 final SeekBar hue;
 int selected;
 boolean updating;

 static String hex(int color){return String.format(Locale.US,"#%06X",color&0xffffff);}
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 TextView label(String value){
  TextView t=new TextView(getContext());t.setText(value);t.setTextSize(15);
  t.setTypeface(Typeface.MONOSPACE);t.setTextColor(ink);t.setGravity(Gravity.CENTER);return t;
 }
 AccentPicker(Context context,int ink,int paper,int initial,IntConsumer save){
  super(context);this.ink=ink;this.paper=paper;setOrientation(VERTICAL);
  setPadding(dp(18),dp(12),dp(18),dp(24));
  Color.colorToHSV(initial,hsv);
  plane=new Plane(context);
  addView(plane,-1,dp(200));
  FrameLayout strip=new FrameLayout(context);
  View spectrum=new View(context){
   final Paint p=new Paint();
   protected void onSizeChanged(int w,int h,int oldW,int oldH){
    if(w>0)p.setShader(new LinearGradient(0,0,w,0,new int[]{Color.RED,Color.YELLOW,Color.GREEN,Color.CYAN,Color.BLUE,Color.MAGENTA,Color.RED},null,Shader.TileMode.CLAMP));
   }
   protected void onDraw(Canvas c){c.drawRect(0,0,getWidth(),getHeight(),p);}
  };
  hue=new SeekBar(context);hue.setMax(3600);hue.setContentDescription("Rona warna");
  hue.setProgressDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
  hue.setThumbTintList(ColorStateList.valueOf(ink));
  FrameLayout.LayoutParams bar=new FrameLayout.LayoutParams(-1,dp(14),Gravity.CENTER);
  bar.setMargins(hue.getPaddingLeft(),0,hue.getPaddingRight(),0);
  strip.addView(spectrum,bar);strip.addView(hue,-1,-1);addView(strip,-1,dp(54));
  hue.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int n,boolean user){
    if(user){hsv[0]=n/10f;refresh(Color.HSVToColor(hsv),false);}
   }
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
  });
  LinearLayout line=new LinearLayout(context);
  sample=label("■ DISK");sample.setTypeface(Typeface.DEFAULT_BOLD);sample.setTextSize(22);
  line.addView(sample,new LayoutParams(0,-1,1));
  field=new EditText(context);field.setSingleLine();field.setTextColor(ink);
  field.setTypeface(Typeface.MONOSPACE);field.setHint("#RRGGBB");field.setHintTextColor(ink);
  field.setContentDescription("Kode HEX");field.setGravity(Gravity.CENTER);
  field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  line.addView(field,dp(142),-1);addView(line,-1,dp(54));
  notice=label("");notice.setTextSize(13);notice.setMinHeight(dp(42));addView(notice,-1,-2);
  apply=label("TERAPKAN  →");apply.setTextColor(paper);apply.setBackgroundColor(ink);
  addView(apply,-1,dp(54));
  apply.setOnClickListener(v->{
   context.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(getWindowToken(),0);
   save.accept(selected);
  });
  field.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){}
   public void afterTextChanged(Editable e){
    if(updating)return;
    String s=e.toString().trim();
    if(!s.matches("#?[0-9a-fA-F]{6}")){
     apply.setEnabled(false);apply.setAlpha(.4f);notice.setText("Masukkan 6 digit HEX, misalnya #EF4728");return;
    }
    int color=Color.parseColor(s.startsWith("#")?s:"#"+s);
    Color.colorToHSV(color,hsv);refresh(color,true);
   }
  });
  refresh(initial,false);
 }
 void refresh(int color,boolean typed){
  selected=color;
  hue.setProgress(Math.round(hsv[0]*10));
  if(!typed){updating=true;field.setText(hex(color));field.setSelection(field.length());updating=false;}
  plane.invalidate();sample.setTextColor(color);
  apply.setEnabled(true);apply.setAlpha(1);
  double a=Color.luminance(color)+.05,b=Color.luminance(paper)+.05;
  notice.setText(Math.max(a,b)/Math.min(a,b)<3?"Kontras rendah pada tema ini":"Geser bidang dan bilah warna");
 }
 final class Plane extends View{
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  final float[] pure={0,1,1};
  Plane(Context c){super(c);setContentDescription("Kejenuhan dan kecerahan");}
  protected void onDraw(Canvas c){
   int w=getWidth(),h=getHeight();
   pure[0]=hsv[0];
   p.setStyle(Paint.Style.FILL);
   p.setShader(new LinearGradient(0,0,w,0,Color.WHITE,Color.HSVToColor(pure),Shader.TileMode.CLAMP));
   c.drawRect(0,0,w,h,p);
   p.setShader(new LinearGradient(0,0,0,h,Color.TRANSPARENT,Color.BLACK,Shader.TileMode.CLAMP));
   c.drawRect(0,0,w,h,p);p.setShader(null);
   float x=w*hsv[1],y=h*(1-hsv[2]);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(4));p.setColor(Color.BLACK);c.drawCircle(x,y,dp(9),p);
   p.setStrokeWidth(dp(2));p.setColor(Color.WHITE);c.drawCircle(x,y,dp(9),p);
  }
  public boolean onTouchEvent(MotionEvent e){
   int action=e.getActionMasked();
   getParent().requestDisallowInterceptTouchEvent(action!=MotionEvent.ACTION_UP&&action!=MotionEvent.ACTION_CANCEL);
   if(action!=MotionEvent.ACTION_CANCEL){
    hsv[1]=Math.max(0,Math.min(1,e.getX()/getWidth()));
    hsv[2]=1-Math.max(0,Math.min(1,e.getY()/getHeight()));
    refresh(Color.HSVToColor(hsv),false);
   }
   return true;
  }
 }
}
