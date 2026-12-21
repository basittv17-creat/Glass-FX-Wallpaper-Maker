package Com.awasigogera.glassfxwallpapermaker

import android.graphics.*
import androidx.core.graphics.PathParser
import kotlin.math.*
import kotlin.random.Random

val styles = listOf("Broken Apple","Apple","Heart","Broken Heart","Moon","Tears","Shattered","Crystal","Freeform","Original")
val controls = listOf("Photo opacity","Glass","Spread","Count","Rotation","Scale","Zoom","Focus X","Focus Y","Glow","Particles","Shape X","Shape Y","Left X","Right X","Left turn","Right turn","Shadow","Tilt")
data class Recipe(val style:Int=0,val seed:Int=7,val bg:Int=0,val fit:Boolean=false,
    val values:List<Float> = listOf(1f,.55f,.18f,.35f,.5f,.68f,0f,.5f,.5f,.3f,.2f,.5f,.5f,.5f,.5f,.5f,.5f,.5f,0f))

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

fun render(photo:Bitmap, size:Size, recipe:Recipe):Bitmap {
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
    val rng=Random(recipe.seed)
    p.color=0x99ffdfae.toInt()
    repeat((v[10]*240).toInt()){ c.drawCircle(rng.nextFloat()*w,rng.nextFloat()*h,w*.003f*rng.nextFloat(),p) }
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
    val factor=(if(recipe.fit) min(x/photo.width,y/photo.height) else max(x/photo.width,y/photo.height))*(1+2*v[6])
    val dw=photo.width*factor/x
    val dh=photo.height*factor/y
    val left=(1-dw)*v[7]
    val top=(1-dh)*v[8]
    val dest=RectF(left,top,left+dw,top+dh)
    paths.forEachIndexed { j,path ->
        path.op(mask,Path.Op.INTERSECT)
        if(path.isEmpty) return@forEachIndexed
        val bounds=RectF()
        path.computeBounds(bounds,true)
        val a=bounds.centerX()
        val b=bounds.centerY()
        val half=i==0 || i==3
        c.save()
        c.translate((a-.5f)*v[2]*.7f + (if(half) v[13+j]-.5f else 0f),(b-.5f)*v[2]*.7f)
        c.rotate((v[4]-.5f)*180+(if(half) (v[15+j]-.5f)*180 else (rng.nextFloat()-.5f)*v[2]*40),a,b)
        c.scale(1-v[18]*rng.nextFloat()*.45f,1f,a,b)
        if(!full) {
            p.style=Paint.Style.STROKE
            p.strokeWidth=.006f
            p.color=Color.argb(v[9],.45f,.85f,1f)
            p.setShadowLayer(.025f*x,0f,.012f*x,Color.argb(v[17],0f,0f,0f))
            c.drawPath(path,p)
            p.clearShadowLayer()
        }
        c.clipPath(path)
        p.style=Paint.Style.FILL
        p.color=Color.WHITE
        p.alpha=(255*v[0]).toInt()
        c.drawBitmap(photo,null,dest,p)
        if(!full) {
            p.alpha=255
            p.shader=LinearGradient(bounds.left,bounds.top,bounds.right,bounds.bottom,
                Color.argb(v[1]*.48f,.7f,.95f,1f),Color.TRANSPARENT,Shader.TileMode.CLAMP)
            c.drawPath(path,p)
            p.shader=null
            p.style=Paint.Style.STROKE
            p.strokeWidth=.005f
            p.color=Color.argb(v[1],.8f,.94f,1f)
            c.drawPath(path,p)
        }
        c.restore()
    }
    return out
}
