package com.example.arahin

import com.example.arahin.data.Fuel
import com.example.arahin.data.FuelVerdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Once the user has logged a fill-up, the prediction must use *their* consumption. These tests pin the
 * switch: the same distance and gauge reading must produce a different answer at 45 km/L than at the
 * measured figure, and a mistyped fill-up must never turn the prediction into fiction.
 */
class FuelCalibrationTest {

    private val car = Fuel.vehicle

    @Test
    fun `a measured consumption replaces the estimate`() {
        // 3 of 6 bars = 2,75 L.
        assertEquals(123.75, Fuel.reachableKm(car, 3, 45.0), 1e-6)
        assertEquals(96.25, Fuel.reachableKm(car, 3, 35.0), 1e-6)
        assertEquals(165.0, Fuel.reachableKm(car, 3, 60.0), 1e-6)
    }

    @Test
    fun `fuel needed follows the measured consumption`() {
        assertEquals(2.0, Fuel.litresNeeded(car, 90.0, 45.0), 1e-9)
        assertEquals(1.5, Fuel.litresNeeded(car, 90.0, 60.0), 1e-9)
    }

    @Test
    fun `the verdict changes when the measured consumption is better`() {
        // 100 km with 2,75 L available: tight at 45 km/L (needs 2,22 L), comfortable at 60 (1,67 L).
        assertEquals(FuelVerdict.TIGHT, Fuel.verdict(car, 3, 100.0, 45.0))
        assertEquals(FuelVerdict.SAFE, Fuel.verdict(car, 3, 100.0, 60.0))
        // And a thirstier bike turns a comfortable trip into a shortfall.
        assertEquals(FuelVerdict.NOT_ENOUGH, Fuel.verdict(car, 1, 100.0, 25.0))
    }

    @Test
    fun `nonsense consumption falls back to the planning figure`() {
        // A typo like "10 km over 5 L" (= 2 km/L) or 200 km/L must not move the prediction.
        assertEquals(car.planningKmPerLitre, Fuel.usableConsumption(car, 2.0), 1e-9)
        assertEquals(car.planningKmPerLitre, Fuel.usableConsumption(car, 200.0), 1e-9)
        assertEquals(car.planningKmPerLitre, Fuel.usableConsumption(car, 0.0), 1e-9)
        // Values inside the plausible band are used as measured.
        assertEquals(50.0, Fuel.usableConsumption(car, 50.0), 1e-9)
        assertEquals(15.0, Fuel.usableConsumption(car, 15.0), 1e-9)
        assertEquals(90.0, Fuel.usableConsumption(car, 90.0), 1e-9)
    }

    @Test
    fun `a measured value outside the band is ignored by the maths too`() {
        // reachableKm/litresNeeded go through usableConsumption, so a bad value cannot leak in.
        assertEquals(
            Fuel.reachableKm(car, 3, car.planningKmPerLitre),
            Fuel.reachableKm(car, 3, 3.0),
            1e-9,
        )
        assertEquals(
            Fuel.litresNeeded(car, 90.0, car.planningKmPerLitre),
            Fuel.litresNeeded(car, 90.0, 3.0),
            1e-9,
        )
    }

    @Test
    fun `the label says whether the number is measured or estimated`() {
        assertTrue(Fuel.consumptionLabel(car, null, 0).startsWith("estimasi"))
        assertEquals("50,0 km/L · data 3 pengisian", Fuel.consumptionLabel(car, 50.0, 3))
        assertTrue(Fuel.consumptionLabel(car, null, 0).contains("45"))
    }
}
