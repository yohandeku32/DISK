package id.deku.disk;

import android.graphics.*;

/** All dimensions use a 440-unit disc with the spindle at the canvas origin. */
final class DiscSurface {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);

    // Repeat the same optical spectrum on opposite sides of the spindle.
    private void spectrum(Canvas c, int alpha, int... half) {
        int n=half.length;
        int[] colors=new int[2*n+1];
        for(int j=0;j<colors.length;j++)colors[j]=half[j%n];
        p.setShader(new SweepGradient(0,0,colors,null));
        p.setColor(Color.WHITE);p.setAlpha(alpha);
        c.drawCircle(0,0,220,p);
        p.setShader(null);p.setAlpha(255);
    }

    private void text(Canvas c,String value,float x,float y,float height,float width,Typeface face) {
        p.setTypeface(face);p.setTextSize(height);p.setTextAlign(Paint.Align.CENTER);
        p.setTextScaleX(width/p.measureText(value));
        c.drawText(value,x,y,p);p.setTextScaleX(1);
    }

    void draw(Canvas c,int style) {
        c.save();c.rotate(-12);
        switch(style){
            case 0:
                spectrum(c,255,0xff473f48,0xff723e44,0xffed4554,0xffff951d,0xfffff483,
                    0xff8cffe1,0xff15cfff,0xff2471ff,0xff393d95,0xff242443,0xff585779,
                    0xffb783ae,0xfffff6e3,0xffaef5ff,0xff697ea9,0xff4e5166,0xff393243,
                    0xff823447,0xfff87940,0xfffcc348,0xff94ffa0,0xff3896dd,0xff263d8c,0xff32283d);
                break;
            case 4:
                spectrum(c,255,0xff29272f,0xff564b65,0xff83778e,0xff393740,0xff211e29,
                    0xff41404c,0xff56515f,0xff292931,0xff322f38,0xff24232c);
                break;
            case 5:
                spectrum(c,255,0xffa47139,0xffcd9153,0xffffd58b,0xfffff0c1,0xffe3b174,
                    0xffc68f52,0xffad763a,0xffecc786,0xffffeabb,0xffdea459);
                break;
            default:
                int base=style==1?0xffd5e4df:style==2?0xffa29f8a:0xffebe5dc;
                p.setColor(base);c.drawCircle(0,0,220,p);
                spectrum(c,style==2?158:70,0xff767878,0xffced4cc,0xfffffefa,0xffb0a399,
                    0xff969698,0xfff4fafb,0xffdadadb,0xff848181);
        }
        spectrum(c,new int[]{45,63,121,49,35,15}[style],
            0x00000000,0x00ff6282,0x88ff6282,0xccfff78d,0xaa70ffe3,0x7778a4ff,0x0078a4ff,
            0x00ffffff,0x00ffffff,0x99ffffff,0x00ffffff,0x00ffffff,0x00ffffff,0x00ffffff,
            0x0078a4ff,0x8878a4ff,0xbb62ffe7,0xbbff70c2,0x00ff70c2,0x00000000);
        c.restore();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(.24f);
        for(int k=71;k<219;k++){
            p.setColor(k%2==0?0x13ffffff:0x09000000);
            c.drawCircle(0,0,k,p);
        }
        if(style==4||style==5){
            p.setColor(style==4?0xffab66c9:0xfffde9bc);p.setStrokeWidth(1.6f);
            if(style==4)c.drawArc(-209,-209,209,209,-62,117,false,p);
            else {c.drawCircle(0,0,211,p);c.drawCircle(0,0,215,p);}
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(style==4?0xffdedad8:0xff17151a);
        Typeface serif=Typeface.create("serif",Typeface.BOLD);
        Typeface italic=Typeface.create("serif",Typeface.BOLD_ITALIC);
        Typeface bold=Typeface.DEFAULT_BOLD;
        switch(style){
            case 1: case 4:
                text(c,style==1?"SONY":"maxell",-143,-24,21,84,style==1?serif:bold);
                text(c,"CD-R",-143,16,33,85,italic);
                text(c,"700 MB",144,14,25,91,italic);
                if(style==1)text(c,"RECORDABLE",143,-16,10,76,bold);
                else text(c,"DIGITAL AUDIO",-142,36,9,70,bold);
                break;
            case 3:
                text(c,"◀ TDK",-103,-120,25,85,bold);
                text(c,"CD-R",-103,-87,31,86,italic);
                text(c,"COMPACT",112,-121,9,55,bold);
                text(c,"disc",112,-101,23,54,bold);
                text(c,"80 MIN",145,29,21,78,bold);
                p.setStrokeWidth(.95f);
                for(int j=0;j<3;j++)c.drawLine(-147+20*j,94+j*32,147-20*j,94+j*32,p);
                p.setColor(0xffff7324);c.drawRect(-220,-70,220,-65,p);
                break;
            case 5:
                text(c,"VERBATIM",0,-155,16,94,serif);
                text(c,"CD-R GOLD",0,-118,28,187,italic);
                text(c,"Archival Grade",0,-94,14,107,serif);
                text(c,"80 min",143,10,30,88,italic);
                text(c,"COMPACT",-144,-11,9,55,bold);
                text(c,"disc",-144,13,27,61,bold);
                text(c,"RECORDABLE",-144,26,8,62,bold);
                break;
        }
    }
}
