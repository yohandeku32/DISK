package id.deku.disk;

import android.animation.*;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;

final class PlayerStage extends FrameLayout {
 final Main host;
 final Main.Panel panel;
 final int slop;
 TrackIndex library;
 private float x,y,progress;
 private boolean candidate,dragging;
 private VelocityTracker velocity;
 private ValueAnimator animation;

 PlayerStage(Main main){
  super(main);host=main;panel=main.panel;
  slop=ViewConfiguration.get(main).getScaledTouchSlop();
  addView(panel,-1,-1);
 }
 void prepare(boolean favorites){
  if(library!=null&&library.favorites==favorites)return;
  discard();
  library=new TrackIndex(host,favorites);
  library.setVisibility(INVISIBLE);
  addView(library,0,new FrameLayout.LayoutParams(-1,-1));
 }
 void discard(){
  if(library!=null)removeView(library);
  library=null;
 }
 void showList(boolean fav){
  prepare(fav);library.setVisibility(VISIBLE);finish(true);
 }
 void showPlayer(){
  if(host.tracks!=null&&host.tracks==library&&isAttachedToWindow()){
   panel.setVisibility(VISIBLE);
   settle(false,0);
  }else{
   discard();finish(false);host.setContentView(this);
   post(()->prepare(false));
  }
 }
 private float distance(){
  return Math.max(1,getHeight()-Math.min(getHeight()/3,Math.round(120*getResources().getDisplayMetrics().density)));
 }
 private void move(float p){
  progress=Math.min(1,Math.max(0,p));
  panel.setTranslationY(progress*distance());
  float mix=Math.max(0,(progress-.72f)/.28f);
  panel.setAlpha(1-mix*mix*(3-2*mix));
 }
 private void finish(boolean minimized){
  move(minimized?1:0);
  panel.setVisibility(minimized?INVISIBLE:VISIBLE);
  host.tracks=minimized?library:null;
  if(minimized)panel.swiss.spectrum.stop();
  else{
   if(library!=null)library.setVisibility(INVISIBLE);
   panel.invalidate();
  }
 }
 private void settle(boolean minimize,float v){
  if(animation!=null)return;
  float goal=minimize?1:0;
  float gap=Math.abs(goal-progress);
  if(gap<.001f){finish(minimize);return;}
  ValueAnimator a=ValueAnimator.ofFloat(progress,goal);
  animation=a;
  float ms=180+180*gap;
  if(Math.abs(v)>1)ms=Math.min(ms,Math.max(145,1400*gap/Math.abs(v)));
  a.setDuration((long)ms);
  a.setInterpolator(new PathInterpolator(.2f,.72f,.25f,1f));
  a.addUpdateListener(anim->move((float)anim.getAnimatedValue()));
  a.addListener(new AnimatorListenerAdapter(){
   public void onAnimationEnd(Animator anim){animation=null;finish(minimize);}
  });
  a.start();
 }
 private void clear(){
  candidate=dragging=false;
  if(velocity!=null){velocity.recycle();velocity=null;}
 }
 public boolean onInterceptTouchEvent(MotionEvent e){
  if(animation!=null)return true;
  if(host.tracks!=null)return false;
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    clear();x=e.getX();y=e.getY();
    candidate=!Player.songs.isEmpty()&&panel.swiss.canMinimize(x,y);
    if(candidate){velocity=VelocityTracker.obtain();velocity.addMovement(e);}
    break;
   case MotionEvent.ACTION_MOVE:
    if(!candidate)break;
    float dy=e.getY()-y,dx=Math.abs(e.getX()-x);
    if(dy< -slop||dx>Math.max(slop,dy)){clear();break;}
    velocity.addMovement(e);
    if(dy>slop&&dy>dx*1.2f){
     if(library==null||library.favorites)prepare(false);
     library.setVisibility(VISIBLE);
     dragging=true;
     move((dy-slop)/distance());
     return true;
    }
    break;
   case MotionEvent.ACTION_POINTER_DOWN:
   case MotionEvent.ACTION_UP:
   case MotionEvent.ACTION_CANCEL:clear();break;
  }
  return false;
 }
 public boolean onTouchEvent(MotionEvent e){
  if(!dragging)return true;
  velocity.addMovement(e);
  int action=e.getActionMasked();
  if(action==MotionEvent.ACTION_MOVE)move((e.getY()-y-slop)/distance());
  if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_DOWN){
   velocity.computeCurrentVelocity(1000);
   float v=velocity.getYVelocity()/distance();
   boolean minimize=action==MotionEvent.ACTION_UP&&(v>.85f||(v>-.65f&&progress>=.32f));
   clear();settle(minimize,v);
  }
  return true;
 }
 protected void onDetachedFromWindow(){
  clear();if(animation!=null)animation.end();super.onDetachedFromWindow();
 }
}
