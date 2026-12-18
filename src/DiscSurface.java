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

    boolean lettering;
    private void text(Canvas c,String value,float x,float y,float height,float width,Typeface face) {
        if(!lettering)return;
        p.setTypeface(face);p.setTextSize(height);p.setTextAlign(Paint.Align.CENTER);
        p.setTextScaleX(width/p.measureText(value));
        c.drawText(value,x,y,p);p.setTextScaleX(1);
    }

    // G through R. Each palette is sampled twice around the same spindle.
    private static final int[][] FINISHES={
        {0xff005199,0xff0dbcff,0xff74f3fe,0xff147ce4,0xff023c81,0xff0bbfff},
        {0xff780b24,0xffd0082d,0xffff4465,0xff9f021d,0xff510c21,0xffb80029},
        {0xffc3cadc,0xfff6fcff,0xffd2dff9,0xfff5f2f4,0xffd1d2d9},
        {0xff04382b,0xff006343,0xff11bc79,0xff016540,0xff05261f},
        {0xffa993e4,0xffe8bbfa,0xffb7b2f6,0xffd4a4e8,0xffaba0e0},
        {0xff19191b,0xff38383a,0xff484649,0xff28282a,0xff18181b},
        {0xffed671c,0xfffc8637,0xffe95f13,0xffff8a3d},
        {0xff252830,0xff414449,0xff66696a,0xff2c3037,0xff16191d},
        {0xff030e29,0xff0e2962,0xff164490,0xff061e50,0xff040e2c},
        {0xffed8db6,0xffffd9e6,0xffefa4c9,0xfff6b8d1,0xffe88db3},
        {0xfff3e8d0,0xfffff7e6,0xfff4e6cd},
        {0xff939192,0xffd4cccb,0xfffffdf6,0xffb3b1b5,0xff787779,0xffdedde0,0xfffafafa,0xffaaa8a9}
    };
    static boolean lightInk(int i){
        return i==4||i==7||i==9||i==11||i==13||i==14;
    }
    private void newPrint(Canvas c,int i){
        if(i==12){
            p.setColor(0xfff6e9cb);c.drawRect(-221,-60,221,60,p);
            for(int j=0;j<3;j++){
                p.setColor(0xfff5dcb8);c.drawRect(-221,64+j*7,221,67+j*7,p);
            }
            if(lettering){
            c.save();c.translate(129,108);c.rotate(-16);
            p.setColor(0x57000000);c.drawRoundRect(-37,-16,39,19,3,3,p);
            p.setColor(0xfffdf1df);c.drawRoundRect(-38,-18,38,17,3,3,p);
            p.setColor(0xff292123);text(c,"Rp 3.500",0,5,14,61,Typeface.MONOSPACE);c.restore();
            }
        }
        if(i==16){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(14);
            int[] colors={0xffc23e19,0xfff3851b,0xffffbc2a,0xff007780};
            for(int j=0;j<4;j++){
                float r=56+15*j;
                Path stripe=new Path();
                stripe.moveTo(-83-r,-215);stripe.lineTo(-83-r,-27);
                stripe.arcTo(-83-r,-27-r,-83+r,-27+r,180,-90,false);
                stripe.lineTo(230,-27+r);
                p.setColor(colors[j]);c.drawPath(stripe,p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        if(i==15){
            for(int j=0;j<6;j++){
                c.save();c.translate(new float[]{-141,-99,118,152,132,-169}[j],
                        new float[]{60,31,-90,12,80,21}[j]);
                c.rotate(47*j);
                for(int k=0;k<(j==0?5:1);k++){
                    p.setColor(0xcfffe0eb);c.drawOval(-7,-23,7,0,p);
                    p.setColor(0xaaff8eaf);c.drawOval(-2,-13,2,0,p);
                    c.rotate(72);
                }
                if(j==0){p.setColor(0xffffcf68);c.drawCircle(0,0,4,p);}
                c.restore();
            }
        }
        p.setColor(lightInk(i)?0xe2edeae4:0xde16161c);
        float x=i==16?-104:-151;
        float width=i==16?46:65;
        text(c,"CD-R",x,-24,20,width,Typeface.DEFAULT_BOLD);
        text(c,"700 MB",x,-5,13,width*.88f,Typeface.DEFAULT_BOLD);
        text(c,"80 min",x,11,13,width*.82f,Typeface.DEFAULT);
        if(i!=16){
            text(c,"COMPACT",155,40,8,44,Typeface.DEFAULT_BOLD);
            text(c,"disc",155,59,22,45,Typeface.DEFAULT_BOLD);
            text(c,"Recordable",155,69,8,45,Typeface.DEFAULT);
        }
    }
    void draw(Canvas c,int style) {
        c.save();c.rotate(-12);
        if(style>=6)spectrum(c,255,FINISHES[style-6]);
        else switch(style){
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
        spectrum(c,new int[]{45,63,121,49,35,15,155,54,132,96,115,79,4,198,35,93,0,55}[style],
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
        if(style>=6){newPrint(c,style);return;}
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
                text(c,"TDK",-146,-20,22,65,bold);
                text(c,"CD-R",-146,7,26,74,italic);
                text(c,"COMPACT",145,-28,9,55,bold);
                text(c,"disc",145,-9,23,54,bold);
                text(c,"80 MIN",145,19,18,73,bold);
                p.setStrokeWidth(.85f);
                c.drawLine(-104,177,104,177,p);
                c.drawLine(-83,191,83,191,p);
                p.setColor(0xffff7324);c.drawRect(-220,-70,220,-65,p);
                break;
            case 5:
                text(c,"VERBATIM",0,-187,13,82,serif);
                text(c,"CD-R GOLD",0,188,18,130,italic);
                text(c,"80 min",143,10,30,88,italic);
                text(c,"COMPACT",-144,-11,9,55,bold);
                text(c,"disc",-144,13,27,61,bold);
                text(c,"RECORDABLE",-144,26,8,62,bold);
                break;
        }
    }
}
