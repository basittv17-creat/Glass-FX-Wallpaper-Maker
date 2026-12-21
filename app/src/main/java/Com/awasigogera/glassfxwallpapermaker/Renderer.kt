package Com.awasigogera.glassfxwallpapermaker

import android.graphics.*
import androidx.core.graphics.PathParser
import kotlin.math.*
import kotlin.random.Random

val styles = listOf("Broken Apple","Apple","Heart","Broken Heart","Moon","Tears","Shattered","Crystal","Freeform","Original")
val controls = listOf("Photo opacity","Glass","Spread","Count","Rotation","Scale","Zoom","Focus X","Focus Y","Glow","Particles","Shape X","Shape Y","Left X","Right X","Left turn","Right turn","Shadow","Tilt")
data class Recipe(val style:Int=0,val seed:Int=7,val bg:Int=0,val fit:Boolean=false,
    val values:List<Float> = listOf(1f,.65f,.12f,.35f,.5f,.76f,0f,.5f,.5f,.3f,.2f,.5f,.5f,.5f,.5f,.5f,.5f,.5f,0f))

private fun silhouette(i:Int):Path {
    val data = when(i) {
        0,1 -> "M49 22 C15 -1 0 42 17 72 Q32 103 50 90 Q70 103 84 72 C103 30 75 5 49 22 Z M49 18 Q49 1 71 1 Q69 17 49 18Z"
        2,3 -> "M50 94 C-40 26 27 -20 50 24 C73 -20 140 26 50 94Z"
        4 -> "M69 5 A46 46 0 1 0 94 74 A39 39 0 0 1 69 5Z"
        5 -> "M50 2 C42 27 15 43 15 65 A35 32 0 0 0 85 65 C85 43 58 27 50 2Z"
        7 -> "M28 4 L72 4 98 36 50 97 2 36Z"
        else -> "M0 0H100V100H0Z"
    }
    return requireNotNull(PathParser.createPathFromPathData(data)).apply { transform(Matrix().apply { setScale(.01f,.01f) }) }
}

fun render(photo:Bitmap, size:Size, recipe:Recipe, subject:Frame?=null):Bitmap {
    val out = Bitmap.createBitmap(size.w,size.h,Bitmap.Config.ARGB_8888)
    val c = Canvas(out)
    val w=size.w.toFloat()
    val h=size.h.toFloat()
    val v=recipe.values
    val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val colors=intArrayOf(0xff304875.toInt(),0xff802f60.toInt(),0xff00594d.toInt(),0xff352452.toInt(),0xff000000.toInt())
    p.shader=RadialGradient(w*.5f,h*.45f,max(w,h)*.7f,colors[recipe.bg],Color.BLACK,Shader.TileMode.CLAMP)
    c.drawRect(0f,0f,w,h,p)
    p.shader=null
    val particlesRng=Random(recipe.seed xor 0x4a17)
    p.color=0x99ffdfae.toInt()
    repeat((v[10]*240).toInt()){ c.drawCircle(particlesRng.nextFloat()*w,particlesRng.nextFloat()*h,w*.003f*particlesRng.nextFloat(),p) }
    val i=recipe.style
    val full=i==9
    val side=min(w,h)*(.35f+.72f*v[5])
    val x=if(full) w else side
    val y=if(full) h else side
    c.translate((w-x)/2+(v[11]-.5f)*w,(h-y)/2+(v[12]-.5f)*h)
    c.scale(x,y)
    val mask=silhouette(i)
    val paths=when(i) {
        0,3 -> listOf("M0 0H.5L.45 .33 .56 .48 .44 .64 .5 1H0Z","M.5 0H1V1H.5L.44 .64 .56 .48 .45 .33Z").map { requireNotNull(PathParser.createPathFromPathData(it)) }
        4,6,7,8 -> cells(5+(v[3]*55).toInt(),recipe.seed).map { poly ->
            Path().apply { poly.forEachIndexed { j,a -> if(j==0) moveTo(a.x,a.y) else lineTo(a.x,a.y) }; close() }
        }
        else -> listOf(Path(mask))
    }
    val crop=subject ?: fullFrame
    val src=Rect(
        floor(crop.left*photo.width).toInt().coerceIn(0,photo.width-1),
        floor(crop.top*photo.height).toInt().coerceIn(0,photo.height-1),
        ceil(crop.right*photo.width).toInt().coerceIn(1,photo.width),
        ceil(crop.bottom*photo.height).toInt().coerceIn(1,photo.height)
    )
    // An isolated person is fitted inside the main body, instead of enlarged
    // over the entire mask and accidentally cropped at the head or feet.
    val area=if(recipe.fit && !full) subjectZone(i) else fullFrame
    val frame=placePhoto(src.width().toFloat()/src.height(),x/y,area,
        recipe.fit,v[6],v[7],v[8])
    val dest=RectF(frame.left,frame.top,frame.right,frame.bottom)
    paths.forEachIndexed { j,path ->
        path.op(mask,Path.Op.INTERSECT)
        if(path.isEmpty) return@forEachIndexed
        val bounds=RectF()
        path.computeBounds(bounds,true)
        if(bounds.width()<.0001f || bounds.height()<.0001f) return@forEachIndexed
        val a=bounds.centerX()
        val b=bounds.centerY()
        val rng=Random(recipe.seed xor (j*1009))
        val half=i==0 || i==3
        c.save()
        c.translate((a-.5f)*v[2]*.7f + (if(half) v[13+j]-.5f else 0f),(b-.5f)*v[2]*.7f)
        c.rotate((v[4]-.5f)*180+(if(half) (v[15+j]-.5f)*180 else (rng.nextFloat()-.5f)*v[2]*40),a,b)
        c.scale(1-v[18]*rng.nextFloat()*.45f,1f,a,b)
        val glass=v[1]
        val glow=v[9]
        val shadow=v[17]
        if(!full) {
            // Draw a shallow offset silhouette and a broad transparent rim so
            // each shard looks like a separate pane rather than a flat outline.
            if(shadow>0f) {
                c.save()
                c.translate(.014f*shadow,.025f*shadow)
                p.style=Paint.Style.FILL
                p.color=Color.argb(shadow*.34f,0f,0f,0f)
                c.drawPath(path,p)
                c.restore()
            }
            if(glow>0f) {
                p.style=Paint.Style.STROKE
                p.strokeJoin=Paint.Join.ROUND
                for(step in 3 downTo 1) {
                    p.strokeWidth=.011f*step
                    p.color=Color.argb(glow*.10f,.40f,.86f,1f)
                    c.drawPath(path,p)
                }
            }
        }
        c.save()
        c.clipPath(path)
        p.style=Paint.Style.FILL
        p.color=Color.WHITE
        p.alpha=(255*v[0]).toInt()
        c.drawBitmap(photo,src,dest,p)
        if(!full && glass>0f) {
            // Clear tinted pane with opposed highlights, a light reflection
            // band and darker bevel on the opposite edge.
            p.alpha=255
            p.shader=LinearGradient(bounds.left,bounds.top,bounds.right,bounds.bottom,
                intArrayOf(Color.argb(glass*.40f,.80f,.96f,1f),
                    Color.argb(glass*.035f,.48f,.72f,1f),
                    Color.argb(glass*.06f,.55f,.76f,1f),
                    Color.argb(glass*.30f,.11f,.19f,.35f)),
                floatArrayOf(0f,.30f,.67f,1f),Shader.TileMode.CLAMP)
            c.drawPath(path,p)
            p.shader=LinearGradient(bounds.left,bounds.bottom,bounds.right,bounds.top,
                intArrayOf(Color.TRANSPARENT,Color.TRANSPARENT,
                    Color.argb(glass*.28f,1f,1f,1f),Color.TRANSPARENT,Color.TRANSPARENT),
                floatArrayOf(0f,.38f,.48f,.54f,1f),Shader.TileMode.CLAMP)
            c.drawPath(path,p)
            p.shader=null
        }
        c.restore()
        if(!full && glass>0f) {
            p.style=Paint.Style.STROKE
            p.strokeJoin=Paint.Join.ROUND
            p.strokeWidth=.012f
            p.color=Color.argb(glass*.65f,.08f,.15f,.25f)
            c.drawPath(path,p)
            p.strokeWidth=.006f
            p.alpha=255
            p.shader=LinearGradient(bounds.left,bounds.top,bounds.right,bounds.bottom,
                intArrayOf(Color.argb(glass,1f,1f,1f),
                    Color.argb(glass*.58f,.55f,.83f,1f),
                    Color.argb(glass*.72f,.12f,.25f,.40f),
                    Color.argb(glass,.78f,.93f,1f)),
                floatArrayOf(0f,.38f,.72f,1f),Shader.TileMode.CLAMP)
            c.drawPath(path,p)
            p.shader=null
        }
        c.restore()
    }
    return out
}
