package id.deku.disk;
class ReelMotionTest {
 public static void main(String[] args){
  for(int step:new int[]{8,16}){
   ReelMotion m=new ReelMotion();
   float prev=0;
   for(int t=0;t<=800;t+=step){
    float a=m.angle;
    m.frame(t,true,2);
    float dx=m.angle-a;
    assert dx>=prev-.00001f;
    prev=dx;
    m.frame(t,true,2);
    assert m.angle==a+dx;
   }
   assert Math.abs(prev-.056f*step)<.00001f;
   float atPause=m.angle;
   for(int t=800+step;t<=1800;t+=step){
    float a=m.angle;
    m.frame(t,false,2);
    float dx=m.angle-a;
    assert dx<=prev+.00001f;
    prev=dx;
   }
   assert prev==0 && m.angle-atPause>24;
   assert !m.frame(1900,false,2);
   m.frame(1910,true,2);m.frame(1950,true,2);
   float a=m.angle;
   m.frame(1960,false,2);assert m.angle>a;
   m.hold(1970);a=m.angle;m.frame(1980,false,2);assert m.angle==a;
  }
 }
}
