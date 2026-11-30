package com.example.arahin

import com.example.arahin.data.PURWOKERTO
import com.example.arahin.data.Routing
import com.example.arahin.data.latLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Routing is the feature that turns "navigation UI" into navigation, so pin its contract down. */
class RoutingTest {

    private val baturraden = -7.3480 to 109.2196

    @Test
    fun `url asks OSRM for full GeoJSON geometry in the right coordinate order`() {
        val url = Routing.url(PURWOKERTO, baturraden, "Car")
        assertTrue(url.startsWith("https://router.project-osrm.org/route/v1/driving/"))
        assertTrue(url.contains("109.239600,-7.424900"))       // lng,lat — not lat,lng
        assertTrue(url.contains("109.219600,-7.348000"))
        assertTrue(url.endsWith("?overview=full&geometries=geojson&steps=false"))
    }

    @Test
    fun `every mode asks the router for the road route`() {
        // The public OSRM server only serves the car profile: asking for "foot" fails, so walking is
        // estimated locally instead of being requested and silently falling back.
        assertEquals("driving", Routing.profileFor("Mobil"))
        assertEquals("driving", Routing.profileFor("Jalan kaki"))
        assertEquals("driving", Routing.profileFor("anything else"))
        assertTrue(Routing.isEstimatedTime("Jalan kaki"))
        assertFalse(Routing.isEstimatedTime("Mobil"))
    }

    @Test
    fun `walking time is computed from the distance, slower than driving`() {
        // 4,5 km/jam: 4.500 m takes one hour, 9.000 m takes two.
        assertEquals(3600.0, Routing.walkDurationSeconds(4500.0), 1.0)
        assertEquals(7200.0, Routing.walkDurationSeconds(9000.0), 1.0)
        assertEquals(0.0, Routing.walkDurationSeconds(0.0), 1e-9)
        // 9 km on foot (2 jam) versus the driving fallback for the same leg (~17 min).
        val drive = Routing.fallback(PURWOKERTO, baturraden)
        val walkSeconds = Routing.walkDurationSeconds(drive.distanceMeters)
        assertTrue("jalan kaki harus lebih lama dari mobil", walkSeconds > drive.durationSeconds)
    }

    @Test
    fun `parses an OSRM response into points, distance and duration`() {
        val body = """
            {"code":"Ok","routes":[{"distance":18432.7,"duration":1932.4,
            "geometry":{"coordinates":[[109.2396,-7.4249],[109.23,-7.4],[109.2196,-7.348]]}}]}
        """.trimIndent()
        val route = Routing.parse(body)
        assertNotNull(route)
        assertEquals(3, route!!.points.size)
        assertEquals(-7.4249, route.points.first().first, 1e-6)
        assertEquals(109.2196, route.points.last().second, 1e-6)
        assertEquals("18,4 km", route.distanceLabel)
        assertEquals("32 menit", route.durationLabel)
    }

    @Test
    fun `short and long durations read naturally`() {
        val short = Routing.parse("""{"code":"Ok","routes":[{"distance":420.0,"duration":180.0,
            "geometry":{"coordinates":[[109.2,-7.4],[109.21,-7.41]]}}]}""")
        assertEquals("420 m", short!!.distanceLabel)
        assertEquals("3 menit", short.durationLabel)

        val long = Routing.parse("""{"code":"Ok","routes":[{"distance":41000.0,"duration":7800.0,
            "geometry":{"coordinates":[[109.2,-7.4],[109.3,-7.5]]}}]}""")
        assertEquals("41,0 km", long!!.distanceLabel)
        assertEquals("2 jam 10 mnt", long.durationLabel)
    }

    @Test
    fun `malformed or refused responses are rejected instead of guessed`() {
        assertNull(Routing.parse(""))
        assertNull(Routing.parse("not json"))
        assertNull(Routing.parse("""{"code":"NoRoute","routes":[]}"""))
        assertNull(Routing.parse("""{"code":"Ok","routes":[]}"""))
    }

    @Test
    fun `haversine measures a known city distance and the fallback stays sane`() {
        // straight line Purwokerto centre → Baturraden is ~8.8 km; the road distance is longer,
        // which is exactly why the fallback multiplies by 1.25.
        val metres = Routing.haversine(PURWOKERTO, baturraden)
        assertTrue("expected ~8.8 km, got $metres", metres in 8_200.0..9_400.0)

        val drive = Routing.fallback(PURWOKERTO, baturraden)
        assertTrue("jarak perkiraan harus lebih panjang dari garis lurus", drive.distanceMeters > metres)
        // The fallback is the car baseline for every mode; walking time is derived from the distance, not
        // from the fallback itself (it used to carry the walking speed, which poisoned the car's time).
        val walk = Routing.walkDurationSeconds(drive.distanceMeters)
        assertTrue("jalan kaki harus lebih lama", walk > drive.durationSeconds * 4)
    }

    @Test
    fun `coordinates parse from both the decimal and the degrees-minutes-seconds form`() {
        // decimal, as the wider catalogue writes them
        val decimal = com.example.arahin.data.Poi(
            id = "x", name = "X", shortName = "X", category = "c", rating = "-", reviews = "-",
            distance = "-", duration = "-", location = "-", coords = "-7.4185, 109.2384",
            sector = "-", elevation = "-", about = "-", facilities = emptyList(),
        )
        assertEquals(-7.4185, decimal.latLng()!!.first, 1e-6)
        assertEquals(109.2384, decimal.latLng()!!.second, 1e-6)

        // degrees/minutes/seconds, as the core destinations show them on the detail screen
        val dms = decimal.copy(coords = """7°18'54"S 109°13'44"E""")
        val parsed = dms.latLng()
        assertNotNull("DMS coordinates must parse, or routing falls back to 0 m", parsed)
        assertEquals(-7.315, parsed!!.first, 0.005)      // 7°18'54"S
        assertEquals(109.2289, parsed.second, 0.005)     // 109°13'44"E

        // junk must not become a fake destination
        assertNull(decimal.copy(coords = "").latLng())
        assertNull(decimal.copy(coords = "Purwokerto").latLng())
        assertNull(decimal.copy(coords = "7°18'54\"S").latLng())
    }

    @Test
    fun `a multi-stop route sends every waypoint in lng,lat order`() {
        val origin = -7.4249 to 109.2396
        val rita = -7.4258922 to 109.2302834
        val arasta = -7.4201039 to 109.2443550
        val gacoan = -7.4127411 to 109.2527681
        val url = com.example.arahin.data.Routing.urlThrough(
            listOf(origin, rita, arasta, gacoan, origin), "Motorcycle",
        )
        // OSRM wants lng,lat;...;lng,lat and the chain has to keep the order of the trip.
        assertEquals(5, url.substringAfter("/driving/").substringBefore("?").split(";").size)
        assertTrue(url.contains("109.239600,-7.424900;109.230283,-7.425892"))
        assertTrue(url.contains("109.252768,-7.412741"))
        assertTrue(url.endsWith("overview=full&geometries=geojson&steps=false"))
    }

    @Test
    fun `a route through fewer than two points is refused instead of queried`() {
        assertNull(com.example.arahin.data.Routing.routeThrough(listOf(-7.42 to 109.23), "Car"))
        assertNull(com.example.arahin.data.Routing.routeThrough(emptyList(), "Car"))
    }
}
