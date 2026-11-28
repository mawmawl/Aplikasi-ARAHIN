package com.example.arahin

import com.example.arahin.data.Fuel
import com.example.arahin.data.FuelCase
import com.example.arahin.data.FuelVerdict
import com.example.arahin.data.Poi
import com.example.arahin.data.latLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The fuel prediction is the one place in this app where a wrong number sends a student up a
 * mountain with an empty tank, so the arithmetic is tested instead of eyeballed on the device.
 */
class FuelTest {

    private val car = Fuel.vehicle

    private fun station(id: String, coords: String) = Poi(
        id = id, name = id, shortName = id, category = "SPBU", rating = "", reviews = "",
        distance = "", duration = "", location = "", coords = coords, sector = "",
        elevation = "", about = "", facilities = emptyList(),
    )

    @Test
    fun `gauge segments become litres and clamp at both ends`() {
        assertEquals(5.5, Fuel.litres(car, 6), 1e-9)          // full tank
        assertEquals(2.75, Fuel.litres(car, 3), 1e-9)         // half
        assertEquals(0.0, Fuel.litres(car, 0), 1e-9)          // flashing / empty
        assertEquals(5.5, Fuel.litres(car, 9), 1e-9)          // cannot exceed the tank
        assertEquals(0.0, Fuel.litres(car, -2), 1e-9)         // cannot go negative
    }

    @Test
    fun `reachable distance follows the planning consumption, not the marketing claim`() {
        // 3 of 6 bars = 2,75 L; 2,75 × 45 km/L
        assertEquals(123.75, Fuel.reachableKm(car, 3), 1e-6)
        // The plan must be more pessimistic than the AHM claim or it is useless.
        assertTrue(car.planningKmPerLitre < car.claimKmPerLitre)
    }

    @Test
    fun `fuel needed for a distance is distance over consumption`() {
        assertEquals(13.6 / 45.0, Fuel.litresNeeded(car, 13.6), 1e-9)
        assertEquals(0.0, Fuel.litresNeeded(car, -5.0), 1e-9)  // negative distance cannot need fuel
    }

    @Test
    fun `safe needs the margin, tight only arrives, and anything else is not enough`() {
        // 3 bars = 2,75 L available.
        assertEquals(FuelVerdict.SAFE, Fuel.verdict(car, 3, 20.0))        // 0,44 L needed
        assertEquals(FuelVerdict.TIGHT, Fuel.verdict(car, 3, 100.0))      // 2,22 L needed
        assertEquals(FuelVerdict.NOT_ENOUGH, Fuel.verdict(car, 3, 150.0)) // 3,33 L needed
        assertEquals(FuelVerdict.SAFE, Fuel.verdict(car, 3, 0.0))         // staying put
    }

    @Test
    fun `the safety margin boundary is inclusive`() {
        val available = Fuel.litres(car, 3)
        val kmAtBoundary = available / Fuel.SAFETY_MARGIN * car.planningKmPerLitre
        assertEquals(FuelVerdict.SAFE, Fuel.verdict(car, 3, kmAtBoundary))
        assertEquals(FuelVerdict.TIGHT, Fuel.verdict(car, 3, kmAtBoundary + 0.01))
    }

    @Test
    fun `the verdict detail never repeats the unit`() {
        val detail = Fuel.verdictDetail(car, 0, 1.3)
        assertTrue("was: $detail", detail.endsWith("L"))
        assertFalse("the unit appeared twice: $detail", detail.contains("L L"))
    }

    @Test
    fun `the bottom segment is what blinks`() {
        assertTrue(Fuel.blinking(car, 0))
        assertTrue(Fuel.blinking(car, 1))
        assertFalse(Fuel.blinking(car, 2))
        assertFalse(Fuel.blinking(car, 6))
    }

    @Test
    fun `a dry tank never reaches anywhere`() {
        assertEquals(FuelVerdict.NOT_ENOUGH, Fuel.verdict(car, 0, 1.0))
        // …but an empty tank with nowhere to go is not a shortfall either.
        assertEquals(FuelVerdict.SAFE, Fuel.verdict(car, 0, 0.0))
    }

    @Test
    fun `station shortlist is the closest few by straight line`() {
        // Origin at the town centre; the coordinates are written in the two formats the app uses.
        val origin = -7.4249 to 109.2396
        val near = station("near", "-7.4250, 109.2400")
        val farther = station("farther", "-7.4300, 109.2450")
        val far = station("far", "-7.4400, 109.2500")
        val farthest = station("farthest", "-7.4500, 109.2600")
        val broken = station("broken", "di suatu tempat")

        val picked = Fuel.nearestCandidates(origin, listOf(far, broken, farthest, near, farther), limit = 3)

        assertEquals(listOf("near", "farther", "far"), picked.map { it.id })
        assertFalse("a station without coordinates can never be routed", picked.any { it.id == "broken" })
    }

    @Test
    fun `the diversion picks the shortest real route and ignores unroutable entries`() {
        val a = station("a", "-7.4250, 109.2400")
        val b = station("b", "-7.4260, 109.2410")
        val best = Fuel.bestStation(listOf(a to 3200.0, b to 1400.0))
        assertNotNull(best)
        assertEquals("b", best!!.first.id)
        assertEquals(1400.0, best.second, 1e-9)

        // A station the router could not reach (0 m) must not win by being "closest".
        assertEquals("a", Fuel.bestStation(listOf(a to 3200.0, b to 0.0))!!.first.id)
        assertNull(Fuel.bestStation(emptyList()))
    }

    @Test
    fun `the case places all have real coordinates`() {
        FuelCase.destinations.forEach { poi ->
            assertNotNull("${poi.id} must have parsable coordinates", poi.latLng())
        }
        FuelCase.stations.forEach { poi ->
            assertNotNull("${poi.id} must have parsable coordinates", poi.latLng())
        }
        assertEquals(3, FuelCase.destinations.size)
        assertTrue("the case needs enough stations to compare", FuelCase.stations.size >= 4)
        assertEquals(3, FuelCase.destinations.map { it.id }.toSet().size)
    }
}