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
 * the list starts empty (every destination is typed in by the user), the cap has to hold, and the
 * order has to survive — the chain route is measured in that order.
 */
class FuelPicksTest {

    @Test
    fun `the comparison starts empty, so nothing is compared that the user did not choose`() {
        val state = ArahinState()
        assertTrue("tidak ada tujuan bawaan", state.fuelPicks.isEmpty())
        assertTrue(state.fuelDestinations().isEmpty())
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
        listOf("rita-supermall", "arasta", "gacoan").forEach { state.toggleFuelPick(it) }
        assertEquals(3, state.fuelPicks.size)
        assertTrue(state.toggleFuelPick("baturraden"))
        assertEquals(Fuel.MAX_DESTINATIONS, state.fuelPicks.size)
        assertFalse("a fifth place is refused", state.toggleFuelPick("smktelkom"))
        assertEquals(Fuel.MAX_DESTINATIONS, state.fuelPicks.size)
    }

    @Test
    fun `the pick order is kept, because the chain route follows it`() {
        val state = ArahinState()
        listOf("rita-supermall", "arasta", "gacoan").forEach { state.toggleFuelPick(it) }
        state.toggleFuelPick("baturraden")
        assertEquals(listOf("rita-supermall", "arasta", "gacoan", "baturraden"), state.fuelPicks.toList())
        assertEquals(
            listOf("Rita Supermall", "Arasta Cafe", "Mie Gacoan", "Lokawisata Baturraden"),
            state.fuelDestinations().map { it.shortName },
        )
    }

    @Test
    fun `clearing removes every destination`() {
        val state = ArahinState()
        listOf("rita-supermall", "baturraden").forEach { state.toggleFuelPick(it) }
        state.clearFuelPicks()
        assertTrue(state.fuelPicks.isEmpty())
    }

    @Test
    fun `an unknown id is dropped instead of breaking the screen`() {
        val state = ArahinState()
        state.toggleFuelPick("rita-supermall")
        state.toggleFuelPick("tempat-yang-tidak-ada")
        val destinations = state.fuelDestinations()
        assertEquals(1, destinations.size)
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
    fun `removing the last destination leaves an empty list, which the screen guides`() {
        // Daftar mulai kosong dan tujuan diisi pengguna, jadi melepas yang terakhir harus berhasil;
        // layar menampilkan keadaan kosong dengan tombol "Pilih tujuan", bukan jalan buntu.
        val state = ArahinState()
        listOf("rita-supermall", "arasta").forEach { state.toggleFuelPick(it) }
        state.toggleFuelPick("rita-supermall")
        assertEquals(listOf("arasta"), state.fuelPicks.toList())
        state.toggleFuelPick("arasta")
        assertTrue("tujuan terakhir boleh dilepas", state.fuelPicks.isEmpty())
        assertTrue(state.fuelDestinations().isEmpty())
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
