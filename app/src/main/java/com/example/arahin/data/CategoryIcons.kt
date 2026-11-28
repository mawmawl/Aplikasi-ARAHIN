package com.example.arahin.data

/**
 * Which glyph a map marker shows for a place category.
 *
 * The map used to draw one coloured dot for every place, so 33 markers looked identical; a pin that
 * says "this is a café" is readable at a glance and survives a projector. Unknown categories fall back
 * to a plain pin rather than to a wrong picture.
 */
object CategoryIcons {

    private val byCategory = mapOf(
        "Café" to "cup",
        "Kuliner" to "cup",
        "Restoran" to "cup",
        "Toko Roti" to "bread",
        "Wisata" to "mountain",
        "Taman" to "mountain",
        "Transit" to "bus",
        "Transportasi" to "bus",
        "Belanja" to "bag",
        "Sekolah" to "school",
        "Kampus" to "school",
        "Olahraga" to "ball",
        "Kesehatan" to "health",
        "Ibadah" to "mosque",
        "Wilayah" to "building",
        "Publik" to "building",
    )

    /** The glyph name used by `VIcon`; never empty, so a marker always has something to show. */
    fun iconFor(category: String): String =
        byCategory[category.trim()] ?: byCategory.entries
            .firstOrNull { it.key.equals(category.trim(), ignoreCase = true) }?.value
            ?: "pin"

    /** Every category the map can meet, for tests and for a legend if one is ever drawn. */
    fun knownCategories(): Set<String> = byCategory.keys
}