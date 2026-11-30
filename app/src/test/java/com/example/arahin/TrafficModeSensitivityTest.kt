package com.example.arahin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The hour of the day slows the car down; it must not slow a pedestrian down at all, and it must only
 * half-apply to a motorcycle (which filters through the same jam). The screen used to multiply every
 * mode by the car's peak factor, which turned a 3-hour walk into a 4-hour one.
 */
class TrafficModeSensitivityTest {

    private val base = 900.0  // a 15-minute car trip in free flow

    @Test
    fun atPeakTheCarTakesTheFullPenalty() {
        val peak = Traffic.durationFor(Routing.MODE_DRIVE, base, 17)
        assertEquals(base * Traffic.multiplier(17), peak, 0.001)
        assertTrue("peak must be slower than free flow", peak > base)
    }

    @Test
    fun walkingIgnoresTheHour() {
        val noon = Traffic.durationFor(Routing.MODE_WALK, base, 12)
        val peak = Traffic.durationFor(Routing.MODE_WALK, base, 17)
        val night = Traffic.durationFor(Routing.MODE_WALK, base, 3)
        assertEquals(base, noon, 0.001)
        assertEquals("a jam does not make a pedestrian late", noon, peak, 0.001)
        assertEquals(noon, night, 0.001)
    }

    @Test
    fun motorcycleFeelsHalfOfThePeak() {
        val car = Traffic.durationFor(Routing.MODE_DRIVE, base, 17)
        val motor = Traffic.durationFor(Motorcycle.MODE, base, 17)
        assertTrue("motor must be faster than the car in a jam", motor < car)
        assertTrue("motor must still be slower than free flow", motor > base)
        // half the penalty, exactly
        assertEquals(base * (1 + (Traffic.multiplier(17) - 1) * 0.5), motor, 0.001)
    }

    @Test
    fun theThreeModesAreOrderedDriveSlowestWalkSlowestOfAll() {
        val distance = 13_600.0
        val hour = 17
        val motor = Traffic.durationFor(Motorcycle.MODE, base, hour)
        val car = Traffic.durationFor(Routing.MODE_DRIVE, base, hour)
        val walk = Traffic.durationFor(Routing.MODE_WALK, Routing.walkDurationSeconds(distance), hour)
        assertTrue("motor under car at peak", motor < car)
        assertTrue("walking takes much longer than driving", walk > car * 5)
        assertEquals("13,6 km at 4,5 km/j is about 181 minutes", 181.0, walk / 60.0, 1.0)
    }
}