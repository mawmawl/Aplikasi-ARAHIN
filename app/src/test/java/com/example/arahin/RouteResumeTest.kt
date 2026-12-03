package com.example.arahin

import com.example.arahin.data.ArahinState
import com.example.arahin.data.ArahinState.RouteResume
import com.example.arahin.data.PURWOKERTO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kartu rute di Beranda menampilkan tujuan dan angka dari layar rute, bukan teks tetap: dulu kartu
 * menulis "Purwokerto → Baturraden" sementara layar rute membuka tujuan lain begitu lokasi HP menyala.
 * Aturan yang menjaga itu ada di [ArahinState.berlaku], dan diuji di sini.
 */
class RouteResumeTest {

    private fun catatan(poiId: String = "society", lat: Double = -7.4259, lng: Double = 109.2303) =
        RouteResume(poiId, lat, lng, "2,6 km", "4 menit")

    @Test
    fun `the destination follows the chosen place, not a fixed name`() {
        val state = ArahinState()
        assertEquals("tujuan bawaan", "baturraden", state.navDestination.id)
        state.chooseDestination("society")
        assertEquals("society", state.navDestination.id)
        assertEquals("Society Coffee House", state.navDestination.shortName)
    }

    @Test
    fun `a note is shown only for the destination it was measured for`() {
        val note = catatan()
        assertTrue(ArahinState.berlaku(note, "society", -7.4259 to 109.2303))
        assertFalse(
            "catatan untuk tujuan lain tidak boleh muncul di kartu tujuan sekarang",
            ArahinState.berlaku(note, "baturraden", -7.4259 to 109.2303),
        )
    }

    @Test
    fun `a note is dropped once the rider has moved away`() {
        val note = catatan()
        // ~200 m ke utara: jarak dari titik awal catatan sudah tidak berlaku lagi.
        assertFalse(ArahinState.berlaku(note, "society", -7.4241 to 109.2303))
        // 30 m masih dianggap posisi yang sama (jitter GPS).
        assertTrue(ArahinState.berlaku(note, "society", -7.42563 to 109.2303))
    }

    @Test
    fun `choosing another place ends the navigation session that pointed elsewhere`() {
        val state = ArahinState()
        state.chooseDestination("society")
        state.startNavigation("society")
        assertEquals("society", state.navActive?.id)
        // Pengguna memilih tempat lain: sesi lama tidak boleh terus menempel di kartu Beranda.
        state.chooseDestination("baturraden")
        assertEquals(null, state.navActive)
        assertEquals("baturraden", state.chosenDestination?.id)
        assertEquals("Lokawisata Baturraden", state.chosenDestination?.shortName)
    }

    @Test
    fun `re-choosing the same place keeps the session running`() {
        val state = ArahinState()
        state.chooseDestination("society")
        state.startNavigation("society")
        state.chooseDestination("society")
        assertEquals("society", state.navActive?.id)
    }

    @Test
    fun `a fresh state has no note to show`() {
        val state = ArahinState()
        assertEquals(null, state.routeResumeFor("baturraden"))
        state.noteRouteResume("baturraden", "12,1 km", "14 menit")
        assertNotNull("catatan baru berlaku dari posisi saat ini", state.routeResumeFor("baturraden"))
        assertEquals(null, state.routeResumeFor("society"))
    }
}
