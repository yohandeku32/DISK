package id.deku.disk;
public class TapeTest {
 public static void main(String[] args){
  assert Tape.radius(-1)==22 && Tape.radius(2)==55;
  for(int i=0;i<=1000;i++){
   float p=i/1000f,a=Tape.radius(1-p),b=Tape.radius(p);
   assert Math.abs(a*a+b*b-3509)<.002;
   assert i==1000 || Tape.degrees(p)<Tape.degrees(p+.001f);
  }
 }
}
