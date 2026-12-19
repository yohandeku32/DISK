package id.deku.disk;

final class DurationFilter {
 static final String KEY="minimumTrackSeconds";
 static final int DEFAULT=30;
 static boolean accepts(long ms,int seconds){
  return ms>=seconds*1000L;
 }
}
