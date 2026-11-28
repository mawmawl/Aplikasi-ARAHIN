package com.example.arahin

import com.example.arahin.data.Directions
import com.example.arahin.data.RouteStep
import com.example.arahin.data.Routing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Turn-by-turn is only useful if the sentence, the icon and "which turn am I on" are right. These tests
 * run against a real OSRM reply captured for Purwokerto → Baturraden (18 manoeuvres, 13,6 km), so the
 * parsing path and the phrasing are checked on real data instead of on made-up steps.
 */
class DirectionsTest {

    // Android unit tests run with the module directory as the working directory; the classloader does
    // not always carry src/test/resources, so read the file and fall back to the classpath.
    private val fixture: String = run {
        val name = "osrm_steps_purwokerto_baturraden.json"
        // Depending on how Gradle is invoked the working directory is either the module or the root
        // project, so look in both before falling back to the classpath.
        val candidates = listOf(
            java.io.File("src/test/resources/$name"),
            java.io.File("app/src/test/resources/$name"),
        )
        val file = candidates.firstOrNull { it.exists() }
        if (file != null) {
            file.readText()
        } else {
            val stream = javaClass.classLoader!!.getResourceAsStream(name)
                ?: error("fixture $name not found in ${candidates.map { it.absolutePath }} nor on the classpath")
            stream.bufferedReader().readText()
        }
    }

    private fun step(
        metres: Double,
        type: String,
        modifier: String = "",
        name: String = "",
        exit: Int = 0,
    ) = RouteStep(metres, type, modifier, name, exit)

    @Test
    fun `the real reply keeps its manoeuvres`() {
        val route = Routing.parse(fixture)!!
        assertEquals(18, route.steps.size)
        assertEquals(13589.1, route.distanceMeters, 0.5)
        assertEquals("depart", route.steps.first().type)
        assertEquals("arrive", route.steps.last().type)
        // The stretches add up to the leg: if they did not, "which step am I on" would drift.
        val sum = route.steps.sumOf { it.distanceMeters }
        assertTrue("stretches sum to ${sum}, route is ${route.distanceMeters}", kotlin.math.abs(sum - route.distanceMeters) < 5.0)
    }

    @Test
    fun `a route without steps stays without steps`() {
        // overview-only replies (steps=false) simply carry no legs[].steps
        val body = """{"code":"Ok","routes":[{"distance":1200.0,"duration":180.0,
            "geometry":{"type":"LineString","coordinates":[[109.24,-7.42],[109.23,-7.41]]}}]}"""
        val route = Routing.parse(body)!!
        assertEquals(1200.0, route.distanceMeters, 1e-9)
        assertTrue(route.steps.isEmpty())
    }

    @Test
    fun `instructions read like directions, not like server codes`() {
        assertEquals("Belok kiri ke Jalan Jenderal Sudirman", Directions.instruction(step(0.0, "turn", "left", "Jalan Jenderal Sudirman")))
        assertEquals("Belok kanan", Directions.instruction(step(0.0, "turn", "right")))
        assertEquals("Di ujung jalan, belok kiri ke Jalan Sleman", Directions.instruction(step(0.0, "end of road", "left", "Jalan Sleman")))
        assertEquals("Ambil cabang kanan ke Jalan Raya", Directions.instruction(step(0.0, "fork", "slight right", "Jalan Raya")))
        assertEquals("Masuk bundaran, keluar ke-2 ke Jalan Veteran", Directions.instruction(step(0.0, "roundabout", "", "Jalan Veteran", exit = 2)))
        assertEquals("Putar balik", Directions.instruction(step(0.0, "turn", "uturn")))
        assertEquals("Tiba di tujuan", Directions.instruction(step(0.0, "arrive", "", "")))
        assertEquals("Mulai dari Jalan Veteran", Directions.instruction(step(0.0, "depart", "", "Jalan Veteran")))
        // A missing road name must never leave a dangling " ke ".
        assertTrue(!Directions.instruction(step(0.0, "turn", "left", "   ")).contains(" ke"))
    }

    @Test
    fun `the icon matches the sentence`() {
        assertEquals("turnLeft", Directions.icon(step(0.0, "turn", "left")))
        assertEquals("turnRight", Directions.icon(step(0.0, "turn", "sharp right")))
        assertEquals("uturn", Directions.icon(step(0.0, "turn", "uturn")))
        assertEquals("arrowUp", Directions.icon(step(0.0, "turn", "straight")))
        assertEquals("roundabout", Directions.icon(step(0.0, "rotary", "")))
        assertEquals("flag", Directions.icon(step(0.0, "arrive", "")))
        assertEquals("navigate", Directions.icon(step(0.0, "depart", "")))
    }

    @Test
    fun `distances are spoken the way a rider expects`() {
        assertEquals("sekarang", Directions.aheadLabel(12.0))
        assertEquals("dalam 350 m", Directions.aheadLabel(351.0))
        assertEquals("dalam 1,2 km", Directions.aheadLabel(1249.0))
        assertEquals("350 m", Directions.distanceLabel(351.0))
        assertEquals("13,6 km", Directions.distanceLabel(13589.1))
    }

    @Test
    fun `progress is measured from the start of the route`() {
        // ~1,1 km apart on a straight north–south line
        val a = -7.4200 to 109.2400
        val b = -7.4300 to 109.2400
        val c = -7.4400 to 109.2400
        val points = listOf(a, b, c)
        assertEquals(0.0, Directions.progressMetres(points, a), 1.0)
        val half = Directions.progressMetres(points, b)
        val whole = Directions.progressMetres(points, c)
        assertTrue("half=$half whole=$whole", half > 1000 && half < whole - 1000)
        // Standing off to the side still snaps to the nearest point, not to zero.
        assertTrue(Directions.progressMetres(points, -7.4302 to 109.2405) > 1000)
    }

    @Test
    fun `the current manoeuvre follows the distance travelled`() {
        val steps = listOf(
            step(100.0, "depart", "", "Jalan A"),
            step(200.0, "turn", "left", "Jalan B"),
            step(300.0, "arrive", "", ""),
        )
        val first = Directions.current(steps, 0.0)!!
        assertEquals("depart", first.first.type)
        assertEquals(100.0, first.second, 1e-9)

        val second = Directions.current(steps, 150.0)!!
        assertEquals("Jalan B", second.first.roadName)
        assertEquals(150.0, second.second, 1e-9)

        // Past the end: the last stretch is still the one being finished, never a crash.
        val last = Directions.current(steps, 900.0)!!
        assertEquals("arrive", last.first.type)
        assertEquals(0.0, last.second, 1e-9)

        assertEquals(null, Directions.current(emptyList(), 10.0))
    }

    @Test
    fun `straying from the line is measured against the segments`() {
        // A dead-straight 2 km run north; vertices every ~1,1 km.
        val points = listOf(-7.4200 to 109.2400, -7.4300 to 109.2400, -7.4400 to 109.2400)
        // On the line, exactly at a vertex and halfway between two.
        assertEquals(0.0, Directions.distanceToRouteMetres(points, -7.4300 to 109.2400), 1.0)
        assertEquals(0.0, Directions.distanceToRouteMetres(points, -7.4250 to 109.2400), 1.5)
        assertFalse(Directions.isOffRoute(points, -7.4250 to 109.2400))
        // 130 m to the east: off the line, and the distance is the perpendicular, not to a vertex.
        val off = Directions.distanceToRouteMetres(points, -7.4250 to 109.2412)
        assertTrue("harus ~130 m, ternyata $off", off in 100.0..160.0)
        assertTrue(Directions.isOffRoute(points, -7.4250 to 109.2412))
        // 40 m off is still "on the road" for guidance purposes.
        assertFalse(Directions.isOffRoute(points, -7.4250 to 109.24037))
        // Beyond the last vertex the distance must still be finite (the segment end).
        val past = Directions.distanceToRouteMetres(points, -7.4500 to 109.2400)
        assertTrue("melewati ujung rute harus tetap terukur, dapat $past", past in 1_000.0..1_300.0)
    }

    @Test
    fun `upcoming steps start with the one being driven now`() {
        val steps = listOf(
            step(100.0, "depart", "", "Jalan A"),
            step(200.0, "turn", "left", "Jalan B"),
            step(300.0, "turn", "right", "Jalan C"),
            step(400.0, "arrive", "", ""),
        )
        val next = Directions.upcoming(steps, 150.0, 2)
        assertEquals(2, next.size)
        assertEquals("Jalan B", next[0].roadName)
        assertEquals("Jalan C", next[1].roadName)
        assertTrue(Directions.upcoming(emptyList(), 0.0, 2).isEmpty())
    }
}