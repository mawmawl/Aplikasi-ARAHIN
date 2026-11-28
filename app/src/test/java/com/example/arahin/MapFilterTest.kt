package com.example.arahin

import com.example.arahin.data.FuelCase
import com.example.arahin.data.latLng
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The map's filter chips must change what is drawn. They filter [FuelCase.selectable] by category, so if
 * a chip names a category the catalogue does not use, tapping it empties the map — a chip that looks
 * broken. These tests pin the mapping instead of trusting the chip labels.
 */
class MapFilterTest {

    private val chips = mapOf(
        "Café" to listOf("Café"),
        "Wisata" to listOf("Wisata"),
    )

    @Test
    fun `every filter chip matches at least one place`() {
        val all = FuelCase.selectable.filter { (it.latLng()) != null }
        for ((chip, categories) in chips) {
            val hits = all.filter { poi -> categories.any { poi.category.equals(it, true) } }
            assertTrue("chip '$chip' tidak menemukan tempat apa pun", hits.isNotEmpty())
        }
    }

    @Test
    fun `the catalogue actually spreads over the chip categories`() {
        val all = FuelCase.selectable
        val byCategory = all.groupBy { it.category }.mapValues { it.value.size }
        println("MAP FILTER · total tempat=${all.size} · per kategori=$byCategory")
        assertTrue("katalog terlalu kecil untuk bermakna", all.size >= 20)
        // at least two different categories, otherwise the chips cannot distinguish anything
        assertTrue(byCategory.size >= 3)
    }
}