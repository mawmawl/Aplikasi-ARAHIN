package com.example.arahin

import com.example.arahin.data.CategoryIcons
import com.example.arahin.data.FuelCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Map markers show a glyph per category; a wrong or missing mapping shows the wrong picture on the map. */
class CategoryIconsTest {

    @Test
    fun `every category in the catalogue has a glyph`() {
        val categories = FuelCase.selectable.map { it.category }.toSet()
        val missing = categories.filter { CategoryIcons.iconFor(it) == "pin" }
        assertEquals("kategori tanpa ikon: $missing", emptyList<String>(), missing)
    }

    @Test
    fun `glyphs are distinct per family and stable for unknown input`() {
        assertEquals("cup", CategoryIcons.iconFor("Café"))
        assertEquals("cup", CategoryIcons.iconFor("kuliner"))
        assertEquals("mountain", CategoryIcons.iconFor("Wisata"))
        assertEquals("bus", CategoryIcons.iconFor("Transit"))
        assertEquals("school", CategoryIcons.iconFor("Kampus"))
        assertEquals("mosque", CategoryIcons.iconFor("Ibadah"))
        // an unknown category must not borrow another place's glyph
        assertEquals("pin", CategoryIcons.iconFor("Bangunan Bersejarah"))
        assertEquals("pin", CategoryIcons.iconFor(""))
        assertNotEquals(CategoryIcons.iconFor("Café"), CategoryIcons.iconFor("Wisata"))
    }
}
