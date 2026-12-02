package com.example.arahin

import com.example.arahin.data.ArahinState
import com.example.arahin.data.Fuel
import com.example.arahin.data.FuelCase
import com.example.arahin.data.Places
import com.example.arahin.data.latLng
import com.example.arahin.data.placeById
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The fuel screen lets the user choose which places to compare, so the choosing itself needs tests:
 * the default has to stay the teacher's case, the cap has to hold, and the order has to survive —
 * the chain route is measured in that order.
 */
class FuelPicksTest {

    @Test
    fun `the comparison starts as the teacher's case study`() {
        val state = ArahinState()
        assertEquals(FuelCase.CASE_IDS, state.fuelPicks.toList())
        assertEquals(listOf("Rita Supermall", "Arasta Cafe", "Mie Gacoan"), state.fuelDestinations().map { it.shortName })
    }

    @Test
    fun `picking and unpicking a place reports what happened`() {
        val state = ArahinState()
        assertTrue("picking a new place adds it", state.toggleFuelPick("baturraden"))
        assertTrue(state.fuelPicks.contains("baturraden"))
        assertFalse("picking it again removes it", state.toggleFuelPick("baturraden"))
        assertFalse(state.fuelPicks.contains("baturraden"))
    }

    @Test
    fun `the list never grows past the cap`() {
        val state = ArahinState()
        assertEquals(3, state.fuelPicks.size)
        assertTrue(state.toggleFuelPick("baturraden"))
        assertEquals(Fuel.MAX_DESTINATIONS, state.fuelPicks.size)
        assertFalse("a fifth place is refused", state.toggleFuelPick("smktelkom"))
        assertEquals(Fuel.MAX_DESTINATIONS, state.fuelPicks.size)
    }

    @Test
    fun `the pick order is kept, because the chain route follows it`() {
        val state = ArahinState()
        state.resetFuelPicks()
        state.toggleFuelPick("baturraden")
        assertEquals(listOf("rita-supermall", "arasta", "gacoan", "baturraden"), state.fuelPicks.toList())
        assertEquals(
            listOf("Rita Supermall", "Arasta Cafe", "Mie Gacoan", "Lokawisata Baturraden"),
            state.fuelDestinations().map { it.shortName },
        )
    }

    @Test
    fun `the teacher's case can always be restored`() {
        val state = ArahinState()
        state.toggleFuelPick("rita-supermall")
        state.toggleFuelPick("baturraden")
        state.resetFuelPicks()
        assertEquals(FuelCase.CASE_IDS, state.fuelPicks.toList())
    }

    @Test
    fun `an unknown id is dropped instead of breaking the screen`() {
        val state = ArahinState()
        state.toggleFuelPick("tempat-yang-tidak-ada")
        val destinations = state.fuelDestinations()
        assertEquals(3, destinations.size)
        assertTrue(destinations.none { it.id == "tempat-yang-tidak-ada" })
    }

    @Test
    fun `all picks resolve, including the case places outside the catalogue`() {
        // Arasta and Mie Gacoan are not in the searchable catalogue, so resolution must fall through
        // to the fuel case — otherwise a pick would silently disappear from the comparison.
        assertNotNull(placeById("arasta"))
        assertNotNull(placeById("gacoan"))
        assertEquals("Mie Gacoan", placeById("gacoan")!!.shortName)
    }

    @Test
    fun `the selectable list is the catalogue plus the case places, with no duplicate ids`() {
        val selectable = FuelCase.selectable
        assertTrue(selectable.size >= Places.all.size)
        assertEquals(
            "one entry per id — Rita is in both lists and must not appear twice",
            selectable.size,
            selectable.map { it.id }.toSet().size,
        )
        assertTrue(selectable.any { it.id == "arasta" })
    }

    @Test
    fun `the last destination cannot be removed, so the fuel screen never sits empty`() {
        // Regresi: menghapus tujuan terakhir membuat seluruh perbandingan hilang dan layar hanya
        // menampilkan keadaan kosong sampai pengguna memilih tempat lagi.
        val state = ArahinState()
        while (state.fuelPicks.size > 1) {
            state.toggleFuelPick(state.fuelPicks.last())
        }
        assertEquals(1, state.fuelPicks.size)
        val only = state.fuelPicks.first()
        state.toggleFuelPick(only)
        assertEquals("tujuan terakhir harus tetap ada", listOf(only), state.fuelPicks.toList())
        assertTrue(state.fuelDestinations().isNotEmpty())
    }

    @Test
    fun `Rita Supermall points at Jalan Jenderal Sudirman, not the wrong street`() {
        // Regression: the catalogue once carried Jalan Yos Sudarso with a coordinate ~1,7 km off, and
        // every fuel comparison inherited that error.
        val rita = placeById("rita-supermall")
        assertNotNull(rita)
        assertTrue(rita!!.address.contains("Jenderal Sudirman", ignoreCase = true))
        val coords = rita.latLng()
        assertNotNull(coords)
        assertEquals(-7.4258922, coords!!.first, 1e-6)
        assertEquals(109.2302834, coords.second, 1e-6)
    }
}
