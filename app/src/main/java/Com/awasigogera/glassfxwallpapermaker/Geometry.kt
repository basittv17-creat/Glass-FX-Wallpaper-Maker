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
