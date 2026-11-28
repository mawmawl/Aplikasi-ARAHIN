package com.example.arahin.data

/**
 * The places the fuel-prediction case study compares, plus the petrol stations it can divert to.
 *
 * Every coordinate here comes from OpenStreetMap (fetched 2026-11-26, Overpass/Nominatim, bbox
 * Purwokerto–Banyumas) — nothing is invented, and where OSM only knows the street rather than the
 * building the entry says so. That matters: a fuel warning that points at the wrong corner is worse
 * than no warning at all.
 *
 * - Rita Supermall  : OSM node, exact (Jalan Jenderal Sudirman).
 * - Arasta          : OSM knows the street (Jalan Overste Isdiman, Jatiwinangun) but not the outlet,
 *                     so the point is the street centre. The address published for Arasta Alpha is
 *                     "Ruko Widodo, Jl. Overste Isdiman".
 * - Mie Gacoan      : OSM knows Perumahan Limas Permai but not the restaurant; the published address
 *                     is "Jl. DR. Soeparno No. 43–57, Limas Permai, Arcawinangun". The point is that
 *                     stretch of road.
 * - SPBU            : all eight are `amenity=fuel` in OSM, at their real coordinates. Where OSM has
 *                     no name tag the label is the street, not an invented station name.
 */
object FuelCase {

    val ritaSupermall = Poi(
        id = "rita-supermall",
        name = "Rita Supermall Purwokerto",
        shortName = "Rita Supermall",
        category = "Mall",
        rating = "",
        reviews = "",
        distance = "",
        duration = "",
        location = "Jalan Jenderal Sudirman, Purwokerto Timur",
        coords = "-7.4258922, 109.2302834",
        sector = "Purwokerto Timur",
        elevation = "90 m",
        about = "Pusat perbelanjaan di Jalan Jenderal Sudirman, titik tengah kasus perbandingan jarak.",
        facilities = listOf("Parkir", "Food Court"),
        address = "Jalan Jenderal Sudirman, Purwokerto Timur",
        hours = "Buka · Tutup pukul 22.00",
    )

    val arasta = Poi(
        id = "arasta",
        name = "Arasta Alpha (Arasta Cafe)",
        shortName = "Arasta Cafe",
        category = "Café",
        rating = "",
        reviews = "",
        distance = "",
        duration = "",
        location = "Ruko Widodo, Jalan Overste Isdiman, Jatiwinangun",
        coords = "-7.4201039, 109.2443550",
        sector = "Purwokerto Timur",
        elevation = "88 m",
        about = "Cafe di Ruko Widodo, Jalan Overste Isdiman. Titik peta = tengah jalan (data OSM), " +
            "bukan pintu masuk.",
        facilities = listOf("Parkir", "Wi-Fi"),
        address = "Ruko Widodo, Jalan Overste Isdiman, Jatiwinangun",
        hours = "Buka · Tutup pukul 24.00",
    )

    val gacoan = Poi(
        id = "gacoan",
        name = "Mie Gacoan Purwokerto",
        shortName = "Mie Gacoan",
        category = "Restoran",
        rating = "",
        reviews = "",
        distance = "",
        duration = "",
        location = "Jalan DR. Soeparno, Limas Permai, Arcawinangun",
        coords = "-7.4127411, 109.2527681",
        sector = "Purwokerto Utara",
        elevation = "95 m",
        about = "Mie Gacoan Purwokerto, Jalan DR. Soeparno No. 43–57, Limas Permai, Arcawinangun. " +
            "Titik peta = ruas jalan tersebut (data OSM).",
        facilities = listOf("Parkir", "Makan di tempat"),
        address = "Jalan DR. Soeparno No. 43–57, Limas Permai, Arcawinangun",
        hours = "Buka · Tutup pukul 22.00",
    )

    /** The three destinations the teacher's case compares. */
    val destinations = listOf(ritaSupermall, arasta, gacoan)

    /** The case ids, used as the default selection on screen 19. */
    val CASE_IDS = listOf(ritaSupermall.id, arasta.id, gacoan.id)

    /**
     * Everything the fuel screen may compare: the searchable catalogue plus the case places the
     * catalogue does not carry (Arasta and Mie Gacoan). Rita appears once — the catalogue entry.
     */
    val selectable: List<Poi> by lazy {
        val catalogue = Places.all
        catalogue + destinations.filter { destination -> catalogue.none { it.id == destination.id } }
    }

    /** Fuel-case places by id, for the map and route screens. */
    fun byId(id: String?): Poi? =
        if (id == null) null else (destinations + stations).firstOrNull { it.id == id }

    private fun station(id: String, name: String, coords: String, area: String, note: String) = Poi(
        id = id,
        name = name,
        shortName = name,
        category = "SPBU",
        rating = "",
        reviews = "",
        distance = "",
        duration = "",
        location = area,
        coords = coords,
        sector = area,
        elevation = "",
        about = note,
        facilities = listOf("Bensin", "Toilet"),
        address = area,
    )

    /**
     * Real `amenity=fuel` points around Purwokerto (OSM). The list is a little wider than the city
     * centre on purpose — the case goes north toward Arcawinangun and the diversion has to be able
     * to pick a station along the way.
     */
    val stations = listOf(
        station(
            "spbu-gerilya-teluk", "SPBU Jalan Gerilya (Teluk)",
            "-7.44091, 109.22612", "Jalan Gerilya, Teluk, Purwokerto",
            "Titik OSM amenity=fuel tanpa nama papan; label memakai nama jalan.",
        ),
        station(
            "spbu-pertamina-gerilya", "SPBU Pertamina Jalan Gerilya",
            "-7.43932, 109.24737", "Jalan Gerilya, Teluk, Purwokerto",
            "Titik OSM amenity=fuel, nama tag: Pertamina.",
        ),
        station(
            "spbu-veteran-pasirmuncang", "SPBU Jalan Veteran (Pasirmuncang)",
            "-7.42263, 109.21289", "Jalan Veteran, Pasirmuncang, Banyumas",
            "Titik OSM amenity=fuel tanpa nama papan; label memakai nama jalan.",
        ),
        station(
            "spbu-isdiman-jatiwinangun", "SPBU Pertamina Overste Isdiman",
            "-7.42164, 109.24446", "Jalan Overste Isdiman, Jatiwinangun, Purwokerto",
            "Titik OSM amenity=fuel, nama tag: Pertamina. Satu jalan dengan Arasta.",
        ),
        station(
            "spbu-bunyamin-grendeng", "SPBU Jalan HR Bunyamin (Grendeng)",
            "-7.39859, 109.24497", "Jalan HR Bunyamin, Grendeng, Purwokerto Utara",
            "Titik OSM amenity=fuel tanpa nama papan; label memakai nama jalan.",
        ),
        station(
            "spbu-4453133-purwanegara", "SPBU Pertamina 44.531.33",
            "-7.39787, 109.23157", "Jalan Letjen Pol. Sumarto, Purwanegara, Purwokerto Utara",
            "Titik OSM amenity=fuel dengan nomor SPBU pada tag nama.",
        ),
        station(
            "spbu-sokaraja-kulon", "SPBU Pertamina Sokaraja Kulon",
            "-7.44448, 109.27337", "Jalan Supardjo Rustam, Sokaraja Kulon, Banyumas",
            "Titik OSM amenity=fuel, nama tag: Pertamina.",
        ),
        station(
            "spbu-klahang-sokaraja", "SPBU Klahang (Sokaraja)",
            "-7.44632, 109.31505", "Desa Klahang, Sokaraja, Banyumas",
            "Titik OSM amenity=fuel, nama tag: SPBU Klahang.",
        ),
    )
}

/**
 * Resolves any destination the app can navigate to: the searchable catalogue first (so a search
 * result wins), then the fuel-case places. Screen 08/09 use this instead of `Places.byId`, which
 * would send a "go to the nearest SPBU" tap to Baturraden.
 */
fun placeById(id: String?): Poi? = Places.byId(id) ?: FuelCase.byId(id)
