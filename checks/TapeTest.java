package id.deku.disk;
public class TapeTest {
 public static void main(String[] args){
  assert Tape.collection(0,0,1)==0;
  assert Tape.collection(0,1,.75f)==.75f;
  assert Tape.collection(49,100,1)==.5f;
  assert Tape.collection(99,100,1)==1;
  for(int count:new int[]{2,3,100,50000}){
   for(int i=0;i<count-1;i++){
    assert Tape.collection(i,count,1)==Tape.collection(i+1,count,0);
    assert Tape.collection(i,count,.5f)>Tape.collection(i,count,0);
   }
  }
  assert Tape.radius(-1)==22 && Tape.radius(2)==55;
  for(int i=0;i<=1000;i++){
   float p=i/1000f,a=Tape.radius(1-p),b=Tape.radius(p);
   assert Math.abs(a*a+b*b-3509)<.002;
   assert i==1000 || Tape.degrees(p)<Tape.degrees(p+.001f);
  }
 }
}
