package id.deku.disk;

import android.app.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.Locale;
import java.util.function.IntConsumer;

final class BackgroundPicker {
    private final float[] hsv=new float[3];
    private final SeekBar[] sliders=new SeekBar[3];
    private final TextView sample;
    private final IntConsumer preview;
    private final int original;
    private int selected;
    private boolean saved;
    private final boolean lcd;

    BackgroundPicker(Activity activity,int color,IntConsumer preview,IntConsumer save){
        this(activity,color,preview,save,false);
    }
    BackgroundPicker(Activity activity,int color,IntConsumer preview,IntConsumer save,boolean lcd){
        this.lcd=lcd;
        this.preview=preview;
        original=selected=color;
        Color.colorToHSV(color==0?0xffcccccc:color,hsv);
        int dp=Math.round(activity.getResources().getDisplayMetrics().density*20);
        LinearLayout box=new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp,dp/2,dp,0);
        sample=new TextView(activity);
        sample.setGravity(Gravity.CENTER);
        sample.setTypeface(android.graphics.Typeface.MONOSPACE);
        box.addView(sample,-1,dp*2);
        String[] names={"Warna","Kejenuhan","Kecerahan"};
        for(int i=0;i<3;i++){
            final int channel=i;
            TextView label=new TextView(activity);
            label.setText(names[i]);
            label.setPadding(0,dp/2,0,0);
            box.addView(label);
            SeekBar bar=sliders[i]=new SeekBar(activity);
            bar.setContentDescription(names[i]);
            bar.setMax(i==0?3600:1000);
            bar.setMinimumHeight(dp*2);
            box.addView(bar,-1,Math.round(dp*2.4f));
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar v){}
                public void onStopTrackingTouch(SeekBar v){}
                public void onProgressChanged(SeekBar v,int progress,boolean user){
                    if(!user)return;
                    hsv[channel]=progress/(channel==0?10f:1000f);
                    // A hue drag must give immediate feedback even from black or grey.
                    if(channel==0){
                        if(hsv[1]==0)hsv[1]=1;
                        if(hsv[2]==0)hsv[2]=1;
                    }
                    selected=Color.HSVToColor(hsv);
                    refresh();
                }
            });
        }
        ScrollView scroll=new ScrollView(activity);
        scroll.addView(box);
        AlertDialog dlg=new AlertDialog.Builder(activity).setTitle(lcd?"Warna LCD":"Warna latar")
            .setView(scroll).setNegativeButton("Batal",null)
            .setNeutralButton("Reset",null)
            .setPositiveButton("Simpan",(d,i)->{saved=true;save.accept(selected);}).create();
        dlg.setOnDismissListener(d->{if(!saved)preview.accept(original);});
        dlg.show();
        dlg.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        dlg.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            selected=lcd?0:Color.BLACK;
            Color.colorToHSV(selected==0?0xffcccccc:selected,hsv);
            refresh();
        });
        refresh();
    }

    private void refresh(){
        int shown=selected==0?0xffc7caca:selected;
        sample.setBackgroundColor(shown);
        sample.setTextColor(Color.luminance(shown)>=.19f?Color.BLACK:Color.WHITE);
        sample.setText(selected==0?"LCD • Otomatis":String.format(Locale.ROOT,"#%06X",selected&0xffffff));
        int hue=Color.HSVToColor(new float[]{hsv[0],1,1});
        int vivid=Color.HSVToColor(new float[]{hsv[0],hsv[1],1});
        int[][] scales={{Color.RED,Color.YELLOW,Color.GREEN,Color.CYAN,Color.BLUE,Color.MAGENTA,Color.RED},
                        {Color.WHITE,hue},{Color.BLACK,vivid}};
        for(int i=0;i<3;i++){
            SeekBar bar=sliders[i];
            bar.setProgress(Math.round(hsv[i]*(i==0?10:1000)));
            GradientDrawable track=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,scales[i]);
            track.setCornerRadius(60);
            bar.setSplitTrack(false);
            bar.setProgressDrawable(track);
            bar.setProgressTintList(null);
            bar.setThumbTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        }
        preview.accept(selected);
    }
}