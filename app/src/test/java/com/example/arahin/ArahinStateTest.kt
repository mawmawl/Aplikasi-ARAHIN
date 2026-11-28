package com.example.arahin

import com.example.arahin.data.ArahinState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** State rules that the screens rely on (no Android dependencies, so plain JVM tests). */
class ArahinStateTest {

    @Test
    fun `credentials follow the shared validation rules of the form`() {
        val state = ArahinState()
        state.email = "raka.pratama@email.com"
        state.password = "arahin2026"
        assertTrue(state.credentialsValid)

        // Signing in only checks the shape: a password policy there would lock out accounts created
        // under an older rule. The full policy belongs to registration (see AuthTest).
        state.password = "12345"
        assertTrue("a short password must still be allowed to sign in", state.credentialsValid)
        state.password = ""
        assertFalse("an empty password must block log in", state.credentialsValid)

        state.password = "arahin2026"
        state.email = "raka.pratama"
        assertFalse("email without domain must block log in", state.credentialsValid)

        state.email = "raka@email"
        assertFalse("email without a dot in the domain must block log in", state.credentialsValid)
    }

    @Test
    fun `favourites toggle both ways`() {
        val state = ArahinState()
        val id = "quattro"
        val wasSaved = state.isFavorite(id)
        state.toggleFavorite(id)
        assertNotEquals(wasSaved, state.isFavorite(id))
        state.toggleFavorite(id)
        assertEquals(wasSaved, state.isFavorite(id))
    }

    @Test
    fun `search history keeps newest first, unique, and capped`() {
        val state = ArahinState()
        state.recents.clear()
        listOf("a", "b", "c").forEach { state.rememberSearch(it) }
        assertEquals(listOf("c", "b", "a"), state.recents)

        state.rememberSearch("a")
        assertEquals("a", state.recents.first())
        assertEquals(3, state.recents.size)

        (1..10).forEach { state.rememberSearch("x$it") }
        assertEquals(6, state.recents.size)
    }

    @Test
    fun `facility chips toggle`() {
        val state = ArahinState()
        state.facilities.clear()
        state.toggleFacility("Parkir")
        assertTrue(state.facilities.contains("Parkir"))
        state.toggleFacility("Parkir")
        assertFalse(state.facilities.contains("Parkir"))
    }
}
