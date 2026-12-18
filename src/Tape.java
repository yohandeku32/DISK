package id.deku.disk;

final class Tape {
 static float clamp(float x){return Math.max(0,Math.min(1,x));}
 // Cross-sectional area of the wound tape is proportional to length.
 static float radius(float fill){return (float)Math.sqrt(22*22+(55*55-22*22)*clamp(fill));}
 static float degrees(float fill){return (radius(fill)-22)*360;}
}
