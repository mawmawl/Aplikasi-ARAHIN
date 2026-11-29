package com.example.arahin

import com.example.arahin.data.Motorcycle
import com.example.arahin.data.RouteResult
import com.example.arahin.data.RouteSegment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The motorcycle time is a model over the car's road line, because no free server offers a motorcycle
 * route (measured: the demo OSRM returns the identical car result for `car`, `bike`, `foot` and
 * `motorcycle`). The model must behave predictably and must admit when it cannot compute.
 */
class MotorcycleTest {

    private fun route(segments: List<RouteSegment>, carSeconds: Double) = RouteResult(
        points = listOf(-7.42 to 109.24, -7.41 to 109.23),
        distanceMeters = segments.sumOf { it.distanceMeters },
        durationSeconds = carSeconds,
        segments = segments,
    )

    @Test
    fun `a bike is quicker in congestion and slower on a fast road`() {
        // 5 km/h — crawling traffic
        assertEquals(0.75, Motorcycle.ratioFor(5.0), 1e-9)
        // 20 km/h — still congested
        assertEquals(0.75, Motorcycle.ratioFor(20.0), 1e-9)
        // 40 km/h — ordinary town road
        assertEquals(0.95, Motorcycle.ratioFor(40.0), 1e-9)
        // 70 km/h — arterial, the bike is the slower vehicle
        assertEquals(1.15, Motorcycle.ratioFor(70.0), 1e-9)
        // unknown speed must not change the time
        assertEquals(1.0, Motorcycle.ratioFor(0.0), 1e-9)
    }

    @Test
    fun `the whole trip is retimed stretch by stretch`() {
        // 3 km at 18 km/h (congested, 600 s) + 4 km at 48 km/h (300 s)
        val congested = RouteSegment(3_000.0, 600.0)
        val open = RouteSegment(4_000.0, 300.0)
        val result = Motorcycle.estimate(route(listOf(congested, open), carSeconds = 900.0))
        assertTrue(result.usable)
        // 600*0,75 + 300*0,95 = 450 + 285 = 735 s, i.e. 2,8 minutes saved on a 15-minute car trip
        assertEquals(735.0, result.durationSeconds, 0.5)
        assertEquals(3_000.0, result.congestedMetres, 0.5)
        assertEquals(0.43, result.congestedShare, 0.01)
        assertTrue("motor harus lebih cepat di rute padat", result.durationSeconds < 900.0)
        assertEquals("43% jalan padat", Motorcycle.congestedLabel(result))
    }

    @Test
    fun `without per-stretch timing the model refuses instead of inventing`() {
        val result = Motorcycle.estimate(route(emptyList(), carSeconds = 900.0))
        assertFalse(result.usable)
        assertEquals(900.0, result.durationSeconds, 1e-9)
        assertTrue(Motorcycle.NOTE.contains("model"))
        assertTrue(Motorcycle.NOTE.contains("jalur mobil"))
    }
}
