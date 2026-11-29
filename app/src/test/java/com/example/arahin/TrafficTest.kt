package com.example.arahin

import com.example.arahin.data.Traffic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Departure-time estimation. These numbers appear as advice in front of the user, so the model has to be
 * monotone and the wording has to admit it is a model — not measured traffic.
 */
class TrafficTest {

    @Test
    fun `the evening peak is the worst hour and the early morning the best`() {
        assertTrue(Traffic.multiplier(17) > Traffic.multiplier(12))
        assertTrue(Traffic.multiplier(12) > Traffic.multiplier(9))
        assertTrue(Traffic.multiplier(9) > Traffic.multiplier(4))
        assertTrue(Traffic.isBusy(7))
        assertTrue(Traffic.isBusy(17))
        assertFalse(Traffic.isBusy(12))
    }

    @Test
    fun `a trip takes longer in the peak than off peak`() {
        val base = 16.7 * 60   // the Baturraden leg OSRM returns
        assertEquals(base, Traffic.durationSeconds(base, 10), 0.5)
        assertTrue(Traffic.durationSeconds(base, 17) > base * 1.4)
        assertTrue(Traffic.durationSeconds(base, 4) < base)
    }

    @Test
    fun `the advised hour is the quietest one offered`() {
        val base = 20.0 * 60
        val (hour, seconds) = Traffic.bestDeparture(base)!!
        assertEquals(hour, Traffic.offeredHours.minByOrNull { Traffic.multiplier(it) })
        assertTrue("saran harus lebih cepat dari jam sibuk", seconds < Traffic.durationSeconds(base, 17))
        assertEquals(null, Traffic.bestDeparture(0.0))
        assertEquals(null, Traffic.bestDeparture(base, emptyList()))
    }

    @Test
    fun `wording says it is a model, and figures use Indonesian formats`() {
        assertTrue(Traffic.MODEL_NOTE.contains("model"))
        assertTrue(Traffic.MODEL_NOTE.contains("bukan data lalu lintas"))
        assertEquals("07.00", Traffic.hourLabel(7))
        assertEquals("17.00", Traffic.hourLabel(17))
        assertEquals("16 menit", Traffic.minutesLabel(16.7 * 60))
        assertEquals("1 j 5 mnt", Traffic.minutesLabel(65 * 60.0))
        // detour: the road route against the straight line
        assertEquals(1.5, Traffic.detourFactor(13_589.1, 8_800.0), 0.05)
        assertEquals("1,5× garis lurus", Traffic.detourLabel(Traffic.detourFactor(13_589.1, 8_800.0)))
        assertEquals(1.0, Traffic.detourFactor(1000.0, 0.0), 1e-9)
    }
}
