package id.deku.disk;

import android.content.res.AssetManager;
import android.graphics.*;
import android.text.TextUtils;
import java.io.*;
import java.util.*;

final class Labels {
    private final Bitmap sheet;
    private final Typeface marker,pen;
    private final Paint ink=new Paint(7);
    private final Random rng=new Random();
    private static final int[][] CENTERS={{262,236,217},{751,237,218},{262,734,216},{747,734,216},{261,1235,218},{744,1235,217}};

    Labels(AssetManager assets){
        try(InputStream stream=assets.open("discs.webp")){
            sheet=BitmapFactory.decodeStream(stream);
        }catch(IOException e){throw new IllegalStateException(e);}
        marker=Typeface.createFromAsset(assets,"PermanentMarker-Regular.ttf");
        pen=Typeface.createFromAsset(assets,"Kalam-Bold.ttf");
        ink.setTextAlign(Paint.Align.CENTER);
    }

    String clean(String s,String fallback){
        if(s==null||s.trim().isEmpty()||s.equalsIgnoreCase("<unknown>"))return fallback;
        return s.trim().replaceAll("\\s+"," ");
    }

    void writeSong(Canvas c,String s,float x,float y,float size,float width,float curve,float tilt){
        ink.setTextSize(size*.65f);
        write(c,DiscText.shortTitle(s,ink.measureText(s)>width),x,y,size,width,curve,tilt);
    }

    void write(Canvas c,String s,float x,float y,float size,float width,float curve,float tilt){
        ink.setTextSize(size);
        float w=ink.measureText(s);
        if(w>width)ink.setTextSize(size*Math.max(.65f,width/w));
        if(ink.measureText(s)>width){
            int n=ink.breakText(s,true,width-ink.measureText("…"),null);
            if(n>0&&Character.isHighSurrogate(s.charAt(n-1)))n--;
            s=s.substring(0,n).trim()+"…";
        }
        c.save();
        c.translate(x,y);
        c.rotate(tilt+rng.nextFloat()*2-1);
        if(curve==0)c.drawText(s,0,0,ink);
        else{
            Path path=new Path();
            path.moveTo(-width/2,curve);
            path.quadTo(0,-curve,width/2,curve);
            c.drawTextOnPath(s,path,0,0,ink);
        }
        c.restore();
    }

    void star(Canvas c,float x,float y){
        Path shape=new Path();
        for(int i=0;i<5;i++){
            double a=i*Math.PI*.8-1.36;
            float u=x+24*(float)Math.cos(a),v=y+24*(float)Math.sin(a);
            if(i==0)shape.moveTo(u,v);else shape.lineTo(u,v);
        }
        shape.close();
        ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(5);
        ink.setStrokeJoin(Paint.Join.ROUND);c.drawPath(shape,ink);ink.setStyle(Paint.Style.FILL);
    }

    void line(Canvas c,float x,float y,float w){
        Path path=new Path();path.moveTo(x-w,y);path.quadTo(x,y-13,x+w,y-5);
        path.quadTo(x,y-4,x-w,y+5);c.drawPath(path,ink);
    }

    void draw(Canvas c,int i,String artist,String title,boolean handwriting,boolean numbers){
        int[] m=CENTERS[i];int a=m[0],b=m[1],r=m[2];
        c.save();c.scale(128f/220,128f/220);
        c.drawBitmap(sheet,new Rect(a-r,b-r,a+r,b+r),new RectF(-220,-220,220,220),new Paint(7));
        if(handwriting){
            String author=DiscText.first(clean(artist,"DISK")),song=DiscText.shortTitle(clean(title,"Untitled"),false);
            String track=String.format(Locale.US,"%02d",1+rng.nextInt(99));
            ink.setColor(i==4?0xefece9ef:0xf20c080c);
            ink.setTypeface(i==1||i==3||i==4?pen:marker);
            switch(i){
                case 0: case 2:
                    write(c,author.toUpperCase(Locale.ROOT),0,-123,76,304,66,-2);
                    writeSong(c,i==2?song.toUpperCase(Locale.ROOT):song,0,172,69,320,-75,-3);
                    if(i==2)star(c,151,0);
                    break;
                case 1:
                    write(c,author,0,-107,69,302,32,-3);
                    writeSong(c,song,-23,155,78,201,0,-6);
                    line(c,-24,164,76);
                    if(numbers)write(c,"#"+track,111,96,38,85,0,-13);
                    break;
                case 3:
                    write(c,author,0,94,37,272,0,0);
                    writeSong(c,song,0,126,37,245,0,0);
                    if(numbers)write(c,"Track "+track,0,159,36,210,0,1);
                    break;
                case 4:
                    write(c,author,0,-104,74,276,15,-5);
                    writeSong(c,song,-15,154,74,217,0,-8);
                    star(c,126,94);
                    break;
                case 5:
                    write(c,author,0,110,40,250,0,-2);
                    writeSong(c,song,0,152,45,238,0,-4);
                    line(c,0,170,63);
                    break;
            }
        }
        c.restore();
    }
}