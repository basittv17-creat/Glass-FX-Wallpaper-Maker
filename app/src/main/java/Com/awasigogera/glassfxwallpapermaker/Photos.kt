package Com.awasigogera.glassfxwallpapermaker

import android.app.WallpaperManager
import android.content.*
import android.graphics.*
import android.net.Uri
import android.provider.MediaStore
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.tasks.await

fun decode(context:Context,uri:Uri,limit:Long,onSize:(Size)->Unit={}):Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver,uri)) { decoder,info,_ ->
        onSize(Size(info.size.width,info.size.height))
        val s=Size(info.size.width,info.size.height).limit(limit)
        decoder.setTargetSize(s.w,s.h)
        decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.isMutableRequired=true
    }

suspend fun portrait(input:Bitmap):Bitmap {
    val client=Segmentation.getClient(SelfieSegmenterOptions.Builder()
        .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE).build())
    try {
        val mask=client.process(InputImage.fromBitmap(input,0)).await()
        val buffer=mask.buffer
        buffer.rewind()
        val alpha=Bitmap.createBitmap(mask.width,mask.height,Bitmap.Config.ARGB_8888)
        val row=IntArray(mask.width)
        var found=false
        repeat(mask.height) { y ->
            for(x in row.indices) {
                val confidence=buffer.float
                if(confidence>.65f) found=true
                row[x]=(((confidence-.2f)*425).toInt().coerceIn(0,255) shl 24)
            }
            alpha.setPixels(row,0,row.size,0,y,row.size,1)
        }
        check(found) { "No person detected. Switch Off or choose another photo." }
        input.setHasAlpha(true)
        Canvas(input).drawBitmap(alpha,null,Rect(0,0,input.width,input.height),Paint(Paint.FILTER_BITMAP_FLAG).apply {
            xfermode=PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })
        alpha.recycle()
        return input
    } finally { client.close() }
}

fun save(ctx:Context,bitmap:Bitmap):Uri {
    val cr=ctx.contentResolver
    val values=ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME,"GlassFX-"+System.currentTimeMillis()+".png")
        put(MediaStore.Images.Media.MIME_TYPE,"image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/GlassFX")
        put(MediaStore.Images.Media.IS_PENDING,1)
    }
    val uri=checkNotNull(cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values))
    try {
        checkNotNull(cr.openOutputStream(uri)).use { check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it)) }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING,0)
        check(cr.update(uri,values,null,null)==1)
        return uri
    } catch(e:Exception) { cr.delete(uri,null,null); throw e }
}

fun wallpaper(ctx:Context,b:Bitmap,flags:Int) {
    val manager=WallpaperManager.getInstance(ctx)
    check(manager.isWallpaperSupported && manager.isSetWallpaperAllowed)
    check(manager.setBitmap(b,null,false,flags)>0)
}
