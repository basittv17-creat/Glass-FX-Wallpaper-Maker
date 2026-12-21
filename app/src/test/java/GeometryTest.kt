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
}
