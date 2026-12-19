package id.deku.disk;

import android.graphics.*;
import android.content.SharedPreferences;

final class Reel {
 static final int CLASSIC=0, INDEX=1, ORBIT=2, MONO=3;
 static final String[] names={"A Classic","F Index","E Orbit","Mono Adaptif"};
 static final String KEY="swiss.reel";
 int style;
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Path slot=new Path();
 private final Path tape=new Path();
 private final Path ticks=new Path();

 Reel(SharedPreferences prefs){
  // Legacy S (Mono) followed shuffle, artwork and the 18 printed designs.
  style=prefs.getInt(KEY,prefs.getInt("swissDiscMode",-1)==20?MONO:CLASSIC);
  if(style<0||style>=names.length)style=CLASSIC;
  slot.moveTo(-34,-4);slot.quadTo(-34,-6,-37,-6.5f);
  slot.lineTo(-71,-11);slot.quadTo(-75,-11,-75,-8);
  slot.quadTo(-76,0,-75,8);slot.quadTo(-75,11,-71,11);
  slot.lineTo(-37,6.5f);slot.quadTo(-34,6,-34,4);slot.close();
  tape.addCircle(0,0,67,Path.Direction.CW);
  tape.op(slot,Path.Op.INTERSECT);
  for(int i=0;i<72;i++){
   double a=i*Math.PI/36;
   float x=(float)Math.sin(a),y=(float)Math.cos(a);
   int inner=i%6==0?70:76;
   ticks.moveTo(inner*x,inner*y);ticks.lineTo(81*x,81*y);
  }
 }
 private void dot(Canvas c,float x,float y,float radius,int color){
  p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawCircle(x,y,radius,p);
 }
 void draw(Canvas c,float x,float y,float radius,float angle,int theme,int accent){
  int base=theme==1?0xff101010:theme==2?0xffdadada:0xfffaf7f0;
  int cut=theme==1?0xfffaf7f0:theme==2?0xff101010:Color.BLACK;
  c.save();c.translate(x,y);c.scale(radius/85,radius/85);c.rotate(angle);
  dot(c,0,0,84.5f,base);
  p.setColor(cut);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.85f);
  if(style==MONO){
   c.drawCircle(0,0,79,p);c.drawCircle(0,0,23,p);
   c.drawLine(-56,56,-16,16,p);c.drawLine(56,-56,16,-16,p);
   dot(c,0,0,11,cut);c.restore();return;
  }
  if(style==INDEX)c.drawPath(ticks,p);
  for(int i=0;i<3;i++){
   if(style==ORBIT){
    p.setColor(cut);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(13);
    p.setStrokeCap(Paint.Cap.ROUND);c.drawArc(-68,-68,68,68,-90,66,false,p);
    p.setStrokeCap(Paint.Cap.BUTT);
   }else{
    c.save();
    if(style==INDEX)c.scale(.87f,.87f);
    p.setStyle(Paint.Style.FILL);p.setColor(cut);c.drawPath(slot,p);
    p.setColor(theme==1?0xff989592:0xff777573);c.drawPath(tape,p);c.restore();
   }
   dot(c,0,-28,1.35f,cut);c.rotate(120);
  }
  dot(c,0,0,24,cut);dot(c,0,0,23,style==CLASSIC?cut:base);
  dot(c,0,0,16,cut);dot(c,0,0,15,base);dot(c,0,0,13.5f,theme==1?base:cut);
  dot(c,0,0,3,theme==1?cut:base);
  dot(c,0,-78,3,accent);c.restore();
 }
}
