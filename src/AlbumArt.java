package id.deku.disk;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.util.Size;

final class AlbumArt {
 private static final int SIZE=512;
 static Bitmap read(Context context,Uri uri){
  MediaMetadataRetriever reader=new MediaMetadataRetriever();
  try{
   reader.setDataSource(context,uri);
   byte[] data=reader.getEmbeddedPicture();
   if(data!=null){
    BitmapFactory.Options opt=new BitmapFactory.Options();
    opt.inJustDecodeBounds=true;
    BitmapFactory.decodeByteArray(data,0,data.length,opt);
    int side=Math.max(opt.outWidth,opt.outHeight);
    opt.inJustDecodeBounds=false;
    opt.inSampleSize=1;
    while(side/opt.inSampleSize>SIZE)opt.inSampleSize*=2;
    Bitmap cover=BitmapFactory.decodeByteArray(data,0,data.length,opt);
    if(cover!=null)return cover;
   }
  }catch(Exception ignored){}
  finally{try{reader.release();}catch(Exception ignored){}}
  try{return context.getContentResolver().loadThumbnail(uri,new Size(SIZE,SIZE),null);}
  catch(Exception ignored){return null;}
 }
}
