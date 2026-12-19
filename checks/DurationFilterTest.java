package id.deku.disk;

class DurationFilterTest {
 public static void main(String[] args){
  assert DurationFilter.DEFAULT==30;
  for(int seconds:new int[]{20,30}){
   long limit=seconds*1000L;
   assert !DurationFilter.accepts(0,seconds);
   assert !DurationFilter.accepts(limit-1,seconds);
   assert DurationFilter.accepts(limit,seconds);
   assert DurationFilter.accepts(limit+1,seconds);
  }
  assert DurationFilter.accepts(25000,20);
  assert !DurationFilter.accepts(25000,30);
 }
}
