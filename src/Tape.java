package id.deku.disk;

final class Tape {
 static float clamp(float x){return Math.max(0,Math.min(1,x));}
 static float collection(int index,int count,float progress){
  if(count<=0)return 0;
  int slot=Math.max(0,Math.min(index,count-1));
  return (slot+clamp(progress))/count;
 }
 // Cross-sectional area of the wound tape is proportional to length.
 static float radius(float fill){return (float)Math.sqrt(22*22+(55*55-22*22)*clamp(fill));}
 static float degrees(float fill){return (radius(fill)-22)*360;}
}
