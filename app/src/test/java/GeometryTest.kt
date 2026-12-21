package Com.awasigogera.glassfxwallpapermaker
import org.junit.Test
import org.junit.Assert.*
class GeometryTest {
    @Test fun partition() {
        for (seed in 0..20) {
            val parts = cells(32,seed)
            assertEquals(parts,cells(32,seed))
            assertEquals(32,parts.size)
            var area = 0.0
            for (p in parts) {
                assertTrue(p.size>=3)
                p.forEachIndexed { i,a ->
                    val b=p[(i+1)%p.size]
                    area += (a.x*b.y-a.y*b.x)/2.0
                }
            }
            assertEquals(1.0,area,0.0001)
        }
    }
    @Test fun sizing() {
        assertEquals(Size(600,1200),Size(1200,2400).limit(720000))
        assertEquals(Size(800,400),Size(800,400).limit(720000))
    }
    @Test fun subjectFitKeepsEntirePortraitInsideInset() {
        for(style in 0..8) {
            val zone=subjectZone(style)
            for(aspect in listOf(.4f,.65f,1f,2f,4f)) {
                val f=placePhoto(aspect,1f,zone,true,0f,.5f,.5f)
                assertTrue(f.left>=zone.left-.00001f && f.top>=zone.top-.00001f)
                assertTrue(f.right<=zone.right+.00001f && f.bottom<=zone.bottom+.00001f)
                assertEquals(aspect,f.width/f.height,.0001f)
            }
        }
    }
    @Test fun fillCoversCanvasAndPreservesAspect() {
        val f=placePhoto(.5f,1f,fullFrame,false,0f,.5f,.5f)
        assertEquals(1f,f.width,.0001f)
        assertEquals(2f,f.height,.0001f)
        assertEquals(-.5f,f.top,.0001f)
        val portrait=placePhoto(.5f,.5f,fullFrame,true,0f,.5f,.5f)
        assertEquals(fullFrame,portrait)
    }
    @Test fun zoomAndFocalPoints() {
        val left=placePhoto(1f,1f,fullFrame,false,.5f,0f,0f)
        val right=placePhoto(1f,1f,fullFrame,false,.5f,1f,1f)
        assertEquals(0f,left.left,.0001f)
        assertEquals(-1f,right.left,.0001f)
        assertEquals(2f,right.width,.0001f)
    }
}
