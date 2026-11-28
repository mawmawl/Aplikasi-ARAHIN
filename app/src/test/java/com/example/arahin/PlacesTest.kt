package com.example.arahin

import com.example.arahin.data.Places
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The search box is only as good as its matching rules, so pin them down. */
class PlacesTest {

    @Test
    fun `dataset covers the app destinations plus everyday places`() {
        assertTrue("expected a useful catalogue", Places.all.size >= 11)
        assertTrue(Places.all.any { it.id == "baturraden" })
        assertTrue(Places.all.any { it.id == "smktelkom" })
    }

    @Test
    fun `search matches name, address, category and sector`() {
        assertEquals("baturraden", Places.search("lokawisata").first().id)
        assertEquals("rotigo", Places.search("sudirman").first().id)
        assertEquals("smktelkom", Places.search("sekolah").first().id)
        assertTrue(Places.search("brebes").any { it.id == "bumiayu" })
    }

    @Test
    fun `search is case insensitive and empty for blank input`() {
        assertEquals("menara", Places.search("MENARA").first().id)
        assertTrue(Places.search("").isEmpty())
        assertTrue(Places.search("   ").isEmpty())
    }

    @Test
    fun `unknown query finds nothing`() {
        assertTrue(Places.search("zzzz-not-a-place").isEmpty())
    }

    @Test
    fun `byId is forgiving about case and null`() {
        assertNull(Places.byId(null))
        assertNull(Places.byId("nope"))
        assertEquals("smktelkom", Places.byId("SMKTelkom")?.id)
    }
}
