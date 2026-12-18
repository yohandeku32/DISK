package id.deku.disk;

final class AudioQuality {
 static String badge(String codec,int bits){
  switch(codec){
   case "FLAC": case "ALAC": case "RAW": case "PCM": case "WAV": case "AIFF":
   case "APE": case "TRUEHD":
    if(bits>=24 && bits<=64)return "HI-RES";
    if(bits>0 && bits<24)return "LOSSLESS";
  }
  return "";
 }
}
