package id.deku.disk;

import android.content.res.AssetManager;
import android.graphics.*;
import java.util.*;

final class Labels {
    private final DiscSurface surface=new DiscSurface();
    private final Typeface letters,ink;
    private final Paint pen=new Paint(7);
    private final Random random=new Random();
    static final String[] ARTISTS={"Hindia","NOAH","Tulus","Dewa 19","Raisa","Coldplay",
        "Sheila On 7","Adele","Radiohead","Yura Yunita","Queen","Chrisye"};
    // U+E00C onwards, in the same order as the lettering in the design sheets.
    static final String[] NOTES={"Top 40 This Year","Play It Loud!","Good Old Days","Road Trip Vol. 02",
        "For Someone Special","Late Night Mix","Don't Erase!","Memories Forever","Best of All Time",
        "My Favorite Songs","Turn It Up!","Back in the Day"};
    private int note=-1;
    Labels(AssetManager assets){
        letters=Typeface.createFromAsset(assets,"Kalam-Bold.ttf");
        ink=Typeface.createFromAsset(assets,"DiskInk.ttf");
    }
    void next(){
        note=note<0?random.nextInt(NOTES.length):(note+1+random.nextInt(NOTES.length-1))%NOTES.length;
    }
    private String glyph(int n){return String.valueOf((char)(0xe000+n));}

    // Center the visible ink rather than the font's baseline or advance.
    private void fit(Canvas c,String s,Typeface font,float x,float y,float w,float h){
        pen.setTypeface(font);pen.setTextSize(256);pen.setStyle(Paint.Style.FILL);
        Rect box=new Rect();
        pen.getTextBounds(s,0,s.length(),box);
        if(box.isEmpty())return;
        float uniform=Math.min(w/box.width(),h/box.height());
        c.save();c.translate(x,y);c.scale(uniform,uniform);
        c.drawText(s,-box.exactCenterX(),-box.exactCenterY(),pen);c.restore();
    }
    // Each note is one hand-lettered glyph, including its line breaks and underline.
    // Use one scale factor so the pen strokes retain their original proportions.
    private void noteInk(Canvas c,String phrase,int style){
        pen.setTypeface(ink);
        pen.setTextSize(512);
        pen.setStyle(Paint.Style.FILL);
        Rect bounds=new Rect();
        pen.getTextBounds(phrase,0,phrase.length(),bounds);
        if(bounds.isEmpty())return;
        boolean sticker=style==12;
        float width=sticker?201f:226f;
        float height=sticker?82f:style==5?84f:91f;
        float scale=Math.min(width/bounds.width(),height/bounds.height());
        c.save();
        c.translate(sticker?-20f:0f,style==5?124f:128f);
        c.rotate(-2f);
        c.scale(scale,scale);
        c.drawText(phrase,-bounds.exactCenterX(),-bounds.exactCenterY(),pen);
        c.restore();
    }
    private void name(Canvas c,String artist,float x,float y,float w,float h){
        artist=artist.toUpperCase(Locale.ROOT);
        // Only the first three traced wordmarks are fully uppercase.
        for(int n=0;n<3;n++){
            if(artist.equalsIgnoreCase(ARTISTS[n])){fit(c,glyph(n),ink,x,y,w,h);return;}
        }
        int count=artist.codePointCount(0,artist.length());
        if(count>13){
            if(count>34)artist=artist.substring(0,artist.offsetByCodePoints(0,33)).trim()+"…";
            int mid=artist.offsetByCodePoints(0,artist.codePointCount(0,artist.length())/2);
            int left=artist.lastIndexOf(' ',mid),right=artist.indexOf(' ',mid);
            int split=left<0?right:right<0?left:mid-left<right-mid?left:right;
            if(split<1)split=mid;
            c.save();c.translate(x,y);c.rotate(-2);
            fit(c,artist.substring(0,split).trim(),letters,0,-h*.23f,w*.85f,h*.43f);
            fit(c,artist.substring(split).trim(),letters,0,h*.23f,w*.98f,h*.43f);
            c.restore();return;
        }
        c.save();c.translate(x,y);c.rotate(-3);
        fit(c,artist,letters,0,-h*.09f,w*.96f,h*.78f);
        pen.setTextSize(100);
        float r=Math.min(w*.32f,pen.measureText(artist)*h/370);
        Path line=new Path();line.moveTo(-r,h*.41f);line.quadTo(0,h*.25f,r,h*.37f);
        line.quadTo(0,h*.34f,-r,h*.46f);c.drawPath(line,pen);c.restore();
    }
    void draw(Canvas c,int i,String artist,String title,boolean writing,boolean numbers){
        if(note<0)next();
        drawDesign(c,i,artist,title,writing,numbers,note);
    }
    void drawDesign(Canvas c,int i,String artist,String title,boolean writing,boolean numbers,int n){
        c.save();c.scale(128f/220,128f/220);
        surface.draw(c,i);
        if(writing){
            String a=artist==null||artist.trim().isEmpty()||artist.equalsIgnoreCase("<unknown>")?
                "DISK":DiscText.first(artist.trim());
            pen.setColor(DiscSurface.lightInk(i)?0xedece9e4:
                i==8||i==10?0xfa131950:i==15?0xfa66102e:0xf709080e);
            String phrase=glyph(n+ARTISTS.length);
            if(title!=null&&!title.trim().isEmpty())a=title.trim();
            name(c,a,0,-128,i==16?216:257,82);
            noteInk(c,phrase,i);
            if(numbers&&(i==1||i==3))
                fit(c,String.format(Locale.US,"#%02d",1+random.nextInt(99)),letters,141,i==1?65:54,49,23);
            doodle(c,i);
        }
        c.restore();
    }
    private void doodle(Canvas c,int i){
        c.save();
        c.translate(i==2||i==11||i==13||i==15||i==16?144:-136,
            i==2||i==11||i==13||i==15||i==16?-18:62);
        pen.setStrokeWidth(3);pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
        Path d=new Path();
        switch(i){
            case 2:case 6:case 13:
                for(int j=0;j<5;j++){
                    double a=j*Math.PI*.8-1.35;
                    float x=20*(float)Math.cos(a),y=20*(float)Math.sin(a);
                    if(j==0)d.moveTo(x,y);else d.lineTo(x,y);
                }d.close();break;
            case 7:case 16:
                d.moveTo(6,-18);d.lineTo(-12,1);d.lineTo(2,1);d.lineTo(-7,18);
                d.lineTo(14,-5);d.lineTo(1,-5);d.close();break;
            case 8:
                c.drawLine(-7,-9,-7,-5,pen);c.drawLine(7,-10,7,-6,pen);
                d.moveTo(-15,1);d.quadTo(0,26,15,0);break;
            case 9:
                c.drawRoundRect(-23,-4,23,7,3,3,pen);
                d.moveTo(-15,-4);d.lineTo(-9,-16);d.lineTo(9,-16);d.lineTo(15,-4);
                for(int x:new int[]{-13,13})c.drawCircle(x,9,4,pen);break;
            case 10:
                d.moveTo(0,6);d.lineTo(0,24);d.lineTo(-11,15);
                for(int j=0;j<5;j++){c.drawOval(-4,-16,4,-3,pen);c.rotate(72);}break;
            case 11:
                d.moveTo(0,-18);d.cubicTo(27,-9,15,23,-9,13);d.cubicTo(8,13,12,-9,0,-18);break;
            case 14:
                c.rotate(-12);c.drawRoundRect(-21,-13,21,13,3,3,pen);
                c.drawCircle(-9,-2,4,pen);c.drawCircle(9,-2,4,pen);c.drawLine(-10,8,10,8,pen);break;
            case 15:
                d.moveTo(0,15);d.cubicTo(-33,-8,-10,-24,0,-8);d.cubicTo(14,-27,30,-12,0,15);break;
            case 17:
                pen.setStyle(Paint.Style.FILL);fit(c,"08.12.03",letters,284,-63,68,19);break;
        }
        c.drawPath(d,pen);pen.setStyle(Paint.Style.FILL);c.restore();
    }
}