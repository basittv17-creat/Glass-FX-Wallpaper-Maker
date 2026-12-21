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

data class Cutout(val bitmap:Bitmap,val mask:Bitmap,val bounds:Frame)

fun applyMask(input:Bitmap,mask:Bitmap) {
    input.setHasAlpha(true)
    Canvas(input).drawBitmap(mask,null,Rect(0,0,input.width,input.height),
        Paint(Paint.FILTER_BITMAP_FLAG).apply {
            xfermode=PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })
}

// Segmentation is performed once per imported preview. Export reuses this mask
// in the same original-photo coordinates so the selected subject does not change.
suspend fun portrait(input:Bitmap):Cutout {
    val client=Segmentation.getClient(SelfieSegmenterOptions.Builder()
        .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE).build())
    try {
        val result=client.process(InputImage.fromBitmap(input,0)).await()
        val buffer=result.buffer
        buffer.rewind()
        val mask=Bitmap.createBitmap(result.width,result.height,Bitmap.Config.ARGB_8888)
        val row=IntArray(result.width)
        var found=false
        var left=result.width
        var right=0
        var top=result.height
        var bottom=0
        try {
            repeat(result.height) { y ->
                for(x in row.indices) {
                    val confidence=buffer.float
                    if(confidence>.65f) found=true
                    val alpha=((confidence-.2f)*425).toInt().coerceIn(0,255)
                    row[x]=alpha shl 24
                    if(alpha>=32) {
                        left=minOf(left,x)
                        right=maxOf(right,x+1)
                        top=minOf(top,y)
                        bottom=maxOf(bottom,y+1)
                    }
                }
                mask.setPixels(row,0,row.size,0,y,row.size,1)
            }
            check(found && right>left && bottom>top) {
                "No person detected. Switch Off or choose another photo."
            }
            val padX=maxOf(2,((right-left)*.025f).toInt())
            val padY=maxOf(2,((bottom-top)*.025f).toInt())
            val bounds=Frame(
                (left-padX).coerceAtLeast(0).toFloat()/result.width,
                (top-padY).coerceAtLeast(0).toFloat()/result.height,
                (right+padX).coerceAtMost(result.width).toFloat()/result.width,
                (bottom+padY).coerceAtMost(result.height).toFloat()/result.height
            )
            val cut=input.copy(Bitmap.Config.ARGB_8888,true)
            try { applyMask(cut,mask) } catch(e:Throwable) { cut.recycle(); throw e }
            return Cutout(cut,mask,bounds)
        } catch(e:Throwable) { mask.recycle(); throw e }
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
