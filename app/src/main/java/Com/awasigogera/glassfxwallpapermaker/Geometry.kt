package Com.awasigogera.glassfxwallpapermaker

import kotlin.math.*
import kotlin.random.Random

data class Point(val x: Float, val y: Float)
typealias Cell = List<Point>

// Partition a common source plane using perpendicular bisectors.
fun cells(count: Int, seed: Int): List<Cell> {
    val rng = Random(seed)
    val sites = List(count) { Point(rng.nextFloat(), rng.nextFloat()) }
    return sites.map { a ->
        var poly = listOf(Point(0f,0f), Point(1f,0f), Point(1f,1f), Point(0f,1f))
        for (b in sites) {
            if (a == b) continue
            fun side(p: Point) = (p.x-(a.x+b.x)/2)*(b.x-a.x) + (p.y-(a.y+b.y)/2)*(b.y-a.y)
            val next = mutableListOf<Point>()
            poly.forEachIndexed { i, p ->
                val q = poly[(i+1)%poly.size]
                val u = side(p)
                val v = side(q)
                if (u <= 0) next.add(p)
                if ((u <= 0) != (v <= 0)) {
                    val t = u/(u-v)
                    next.add(Point(p.x+t*(q.x-p.x),p.y+t*(q.y-p.y)))
                }
            }
            poly = next
        }
        poly
    }
}

data class Size(val w:Int,val h:Int) {
    fun limit(pixels:Long): Size {
        val scale = min(1.0,sqrt(pixels.toDouble()/w/h))
        return Size(max(1,(w*scale).toInt()), max(1,(h*scale).toInt()))
    }
}

/** Normalized coordinates, shared by preview and full-resolution export. */
data class Frame(val left:Float,val top:Float,val right:Float,val bottom:Float) {
    val width get()=right-left
    val height get()=bottom-top
}
val fullFrame=Frame(0f,0f,1f,1f)

/** Conservative, inset body areas. The leaf, notches and narrow tips are decorative. */
fun subjectZone(style:Int):Frame = when(style) {
    0,1 -> Frame(.27f,.25f,.73f,.80f)
    2,3 -> Frame(.33f,.27f,.67f,.67f)
    4 -> Frame(.15f,.32f,.38f,.68f)
    5 -> Frame(.32f,.47f,.68f,.83f)
    7 -> Frame(.31f,.17f,.69f,.70f)
    else -> Frame(.055f,.055f,.945f,.945f)
}

/** One source placement for every shard, preserving aspect and pixel correspondence. */
fun placePhoto(photoAspect:Float,canvasAspect:Float,area:Frame,fit:Boolean,
               zoom:Float,focusX:Float,focusY:Float):Frame {
    require(photoAspect>0f && canvasAspect>0f)
    val aspect=photoAspect/canvasAspect
    val h=(if(fit) min(area.height,area.width/aspect) else max(area.height,area.width/aspect)) *
        (1f+2f*zoom.coerceIn(0f,1f))
    val w=h*aspect
    val x=area.left+(area.width-w)*focusX.coerceIn(0f,1f)
    val y=area.top+(area.height-h)*focusY.coerceIn(0f,1f)
    return Frame(x,y,x+w,y+h)
}
