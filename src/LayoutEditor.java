package id.deku.disk;

import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import android.widget.Toast;
import java.util.Locale;

/** Positions in player units relative to the center of the full viewport. */
final class LayoutEditor {
    static final int DISC=0, LCD=1, KEYS=2, GEAR=3;
    private static final String[] NAMES={"CD","LCD","Playback","Setelan"};
    private static final float[] RX={158,122,123,15}, RY={158,42,29,15};
    private static final float[] MIN={.52f,.72f,.75f,.88f};
    private final View view;
    private final SharedPreferences prefs;
    private final float[] x=new float[4],y=new float[4],z=new float[4];
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int width,height,selected=LCD,button=-1;
    private boolean wide,dragging;
    private float scale,zoom=1,barY,dx,dy,span,initialScale;
    boolean editing;
    LayoutEditor(View v,SharedPreferences sp){view=v;prefs=sp;}

    void viewport(int w,int h,float s){
        if(width==w&&height==h)return;
        width=w;height=h;scale=s;wide=w>h;
        barY=h-(wide?60:98)*s;
        read(true);
    }
    private String prefix(){return wide?"layout.w.":"layout.p.";}
    private void read(boolean saved){
        float[] px=wide?new float[]{-160,160,160,160}:new float[4];
        float[] py=wide?new float[]{0,-78,30,106}:new float[]{-12,-253,231,307};
        String key=prefix();
        for(int i=0;i<4;i++){
            z[i]=saved?prefs.getFloat(key+"z"+i,1):1;
            x[i]=saved?prefs.getFloat(key+"x"+i,px[i]*scale/width)*width/scale:px[i];
            y[i]=saved?prefs.getFloat(key+"y"+i,py[i]*scale/height)*height/scale:py[i];
            constrain(i);
        }
    }
    void start(){
        editing=true;zoom=barY/height;selected=LCD;
        dragging=false;button=-1;span=0;
        Toast.makeText(view.getContext(),"Geser bagian yang dipilih. Cubit atau gunakan − dan + untuk mengubah ukuran.",Toast.LENGTH_SHORT).show();
        view.invalidate();
    }
    void cancel(){read(true);finish();}
    private void finish(){editing=false;zoom=1;button=-1;dragging=false;view.invalidate();}
    private void save(){
        for(int a=0;a<4;a++)for(int b=a+1;b<4;b++){
            float u=Math.abs(x[a]-x[b])-RX[b]*z[b];
            float v=Math.abs(y[a]-y[b])-RY[b]*z[b];
            boolean overlap=a==DISC?Math.hypot(Math.max(0,u),Math.max(0,v))<158*z[a]:
                    u<RX[a]*z[a]&&v<RY[a]*z[a];
            if(overlap){
                Toast.makeText(view.getContext(),NAMES[a]+" dan "+NAMES[b]+" bertumpuk. Geser salah satunya.",Toast.LENGTH_SHORT).show();
                return;
            }
        }
        SharedPreferences.Editor out=prefs.edit();
        String key=prefix();
        for(int i=0;i<4;i++)out.putFloat(key+"x"+i,x[i]*scale/width)
            .putFloat(key+"y"+i,y[i]*scale/height).putFloat(key+"z"+i,z[i]);
        out.apply();finish();
    }
    private static float clamp(float v,float min,float max){return Math.max(min,Math.min(max,v));}
    private void constrain(int i){
        float w=width/(2*scale)-5,h=height/(2*scale)-5;
        z[i]=clamp(z[i],MIN[i],Math.min(2,Math.min(w/RX[i],h/RY[i])));
        x[i]=clamp(x[i],-w+RX[i]*z[i],w-RX[i]*z[i]);
        y[i]=clamp(y[i],-h+RY[i]*z[i],h-RY[i]*z[i]);
    }
    void begin(Canvas c){
        c.save();
        c.translate(width*.5f,editing?barY*.5f:height*.5f);
        c.scale(scale*zoom,scale*zoom);
    }
    void place(Canvas c,int i,float anchorY){
        c.save();c.translate(x[i],y[i]);c.scale(z[i],z[i]);c.translate(-180,-anchorY);
    }
    float localX(int i,float screenX){return ((screenX-width*.5f)/scale-x[i])/z[i];}
    float localY(int i,float screenY){return ((screenY-height*.5f)/scale-y[i])/z[i];}
    private boolean contains(int i,float a,float b,float pad){
        float u=Math.abs(a-x[i]),v=Math.abs(b-y[i]);
        if(i==DISC)return Math.hypot(u,v)<=158*z[i];
        if(i==GEAR)return Math.hypot(u,v)<=Math.max(15*z[i],23)+pad;
        return u<=RX[i]*z[i]+pad&&v<=Math.max(RY[i]*z[i],pad>0?23:0)+pad;
    }
    private int hit(float a,float b){
        for(int i=3;i>=0;i--)if(contains(i,a,b,0))return i;
        for(int i=3;i>=0;i--)if(contains(i,a,b,5))return i;
        return -1;
    }
    int target(MotionEvent e){return hit((e.getX()-width/2f)/scale,(e.getY()-height/2f)/scale);}
    private int tool(float a,float b){
        if(b<barY)return -1;
        if(wide)return Math.min(5,(int)(a*6/width));
        return (b<(height+barY)/2?0:3)+Math.min(2,(int)(a*3/width));
    }
    private void action(int n){
        switch(n){
            case 0:selected=(selected+1)%4;break;
            case 1:case 2:z[selected]+=(n==1?-.05f:.05f);constrain(selected);break;
            case 3:cancel();break;
            case 4:read(false);break;
            case 5:save();break;
        }
    }
    boolean handle(MotionEvent e){
        int a=e.getActionMasked();
        float u=(e.getX()-width*.5f)/(zoom*scale),v=(e.getY()-barY*.5f)/(zoom*scale);
        if(a==MotionEvent.ACTION_DOWN){
            button=tool(e.getX(),e.getY());span=0;
            int i=button<0?hit(u,v):-1;
            dragging=i>=0;
            if(dragging){selected=i;dx=u-x[i];dy=v-y[i];}
        }else if(a==MotionEvent.ACTION_POINTER_DOWN&&e.getPointerCount()==2&&button<0){
            span=Math.max(1,distance(e));initialScale=z[selected];dragging=false;
        }else if(a==MotionEvent.ACTION_MOVE){
            if(span>0&&e.getPointerCount()==2){
                z[selected]=initialScale*distance(e)/span;constrain(selected);
            }else if(dragging){
                x[selected]=u-dx;y[selected]=v-dy;
                if(Math.abs(x[selected])<4)x[selected]=0;
                if(Math.abs(y[selected])<4)y[selected]=0;
                constrain(selected);
            }
        }else if(a==MotionEvent.ACTION_POINTER_UP){span=0;dragging=false;button=-1;}
        else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){
            if(a==MotionEvent.ACTION_UP&&button>=0&&button==tool(e.getX(),e.getY()))action(button);
            button=-1;dragging=false;span=0;
        }
        view.invalidate();return true;
    }
    private float distance(MotionEvent e){return (float)Math.hypot(e.getX(1)-e.getX(0),e.getY(1)-e.getY(0));}
    void end(Canvas c){
        if(editing){
            int i=selected;
            float w=RX[i]*z[i]+3,h=RY[i]*z[i]+3;
            p.setStyle(Paint.Style.STROKE);
            for(int j=0;j<2;j++){
                p.setColor(j==0?0xb0000000:0xffb9a0ff);p.setStrokeWidth(j==0?3:1.6f);
                if(i==DISC||i==GEAR)c.drawCircle(x[i],y[i],w,p);
                else c.drawRoundRect(x[i]-w,y[i]-h,x[i]+w,y[i]+h,9,9,p);
            }
        }
        c.restore();
        if(!editing)return;
        p.setStyle(Paint.Style.FILL);p.setColor(0xff151519);c.drawRect(0,barY,width,height,p);
        String[] names={NAMES[selected]+" "+Math.round(z[selected]*100)+"%","−","+","Batal","Reset","Simpan"};
        int cols=wide?6:3;
        float w=(float)width/cols,h=(height-barY)/(wide?1:2);
        p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);
        for(int i=0;i<6;i++){
            float a=w*(i%cols),b=barY+h*(i/cols),gap=4*scale;
            p.setColor(i==5?0xff7044bc:i==button?0xff58565f:0xff303037);
            c.drawRoundRect(a+gap,b+gap,a+w-gap,b+h-gap,gap*2,gap*2,p);
            p.setColor(Color.WHITE);p.setTextSize(scale*(i==1||i==2?23:13));
            c.drawText(names[i],a+w/2,b+h/2-(p.ascent()+p.descent())/2,p);
        }
    }
}