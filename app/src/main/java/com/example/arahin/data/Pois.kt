package com.example.arahin.data

/** One destination of the Purwokerto / Banyumas mobility dataset (copy of the design's dataset). */
data class Poi(
    val id: String,
    val name: String,
    val shortName: String,
    val category: String,
    val rating: String,
    val reviews: String,
    val distance: String,
    val duration: String,
    val location: String,
    val coords: String,
    val sector: String,
    val elevation: String,
    val about: String,
    val facilities: List<String>,
    /** Street address shown under a search result; falls back to [location]. */
    val address: String = "",
    /** "Buka · Tutup pukul 21.00" — the status line search results carry. */
    val hours: String = "",
    val openNow: Boolean = true,
)

object Pois {
    val baturraden = Poi(
        id = "baturraden",
        name = "Lokawisata Baturraden",
        shortName = "Lokawisata Baturraden",
        category = "Wisata",
        rating = "4.8",
        reviews = "1,240",
        distance = "18,4 km",
        duration = "32 menit",
        location = "Banyumas, Jawa Tengah",
        coords = "7°18'54\"S 109°13'44\"E",
        sector = "Jl. Raya Baturraden · North Slope",
        elevation = "640 m ASL",
        about = "Taman botani dan pemandian air panas di dataran tinggi, 18,4 km di utara pusat " +
            "Purwokerto lewat Jl. Raya Baturraden. Buka setiap hari 07.00–17.00, jalan menuju lokasi " +
            "sudah beraspal.",
        facilities = listOf("Parkir", "Toilet", "Makanan", "Mushola"),
    )
    val society = Poi(
        id = "society",
        name = "Society Coffee House",
        shortName = "Society Coffee House",
        category = "Café",
        rating = "4.7",
        reviews = "680",
        distance = "1,8 km",
        duration = "6 menit",
        location = "Purwokerto Timur, Banyumas",
        coords = "7°25'19\"S 109°14'38\"E",
        sector = "Jl. Prof. Dr. Suharso · City Center",
        elevation = "84 m ASL",
        about = "Kedai sangrai kopi khusus dengan ruang kerja yang tenang di jalur utama Purwokerto " +
            "Timur, tersedia parkir sendiri.",
        facilities = listOf("Parkir", "Toilet", "Makanan", "Wi-Fi"),
    )
    val menara = Poi(
        id = "menara",
        name = "Menara Pandang Teratai",
        shortName = "Menara Pandang Teratai",
        category = "Wisata",
        rating = "4.8",
        reviews = "910",
        distance = "2,4 km",
        duration = "8 menit",
        location = "Jl. Bung Karno, Purwokerto",
        coords = "7°25'42\"S 109°13'55\"E",
        sector = "Bung Karno Boulevard · Central",
        elevation = "88 m ASL",
        about = "117-meter observation tower along Purwokerto’s Bung Karno corridor offering panoramic " +
            "orientation across Banyumas and Mount Slamet.",
        facilities = listOf("Parking", "Toilet", "Prayer Room", "Elevator"),
    )
    val quattro = Poi(
        id = "quattro",
        name = "Quattro Cafe Purwokerto",
        shortName = "Quattro Cafe",
        category = "Café",
        rating = "4.7",
        reviews = "540",
        distance = "3,1 km",
        duration = "9 menit",
        location = "Jl. Pungkuran, Purwokerto",
        coords = "7°25'28\"S 109°14'12\"E",
        sector = "Pungkuran · Alun-Alun East",
        elevation = "82 m ASL",
        about = "Tempat makan dan kopi yang lapang dekat Alun-Alun Purwokerto, mudah dicapai dari " +
            "Stasiun Purwokerto dan jalur utara–selatan.",
        facilities = listOf("Parkir", "Toilet", "Makanan", "Mushola"),
    )
    val stasiun = Poi(
        id = "stasiun",
        name = "Stasiun Purwokerto",
        shortName = "Stasiun Purwokerto",
        category = "Transit",
        rating = "4.9",
        reviews = "2,150",
        distance = "2,2 km",
        duration = "7 menit",
        location = "Kober, Purwokerto Barat",
        coords = "7°25'09\"S 109°13'19\"E",
        sector = "DAOP 5 Main Rail Hub",
        elevation = "75 m ASL",
        about = "Primary intercity railway hub connecting Purwokerto with Jakarta, Bandung, " +
            "Yogyakarta, and Surabaya.",
        facilities = listOf("Parking", "Toilet", "Food", "Prayer Room"),
    )
    val kebunraya = Poi(
        id = "kebunraya",
        name = "Kebun Raya Baturraden",
        shortName = "Kebun Raya Baturraden",
        category = "Wisata",
        rating = "4.8",
        reviews = "790",
        distance = "19,6 km",
        duration = "35 menit",
        location = "Kemutug Lor, Baturraden",
        coords = "7°18'12\"S 109°13'58\"E",
        sector = "Upper Baturraden · Forest Reserve",
        elevation = "710 m ASL",
        about = "Mountain flora conservation garden situated just above Lokawisata Baturraden with " +
            "cool forest paths and parking.",
        facilities = listOf("Parking", "Toilet", "Prayer Room", "Shuttle"),
    )
    val kopikeprok = Poi(
        id = "kopikeprok",
        name = "Kopi Keprok Baturraden",
        shortName = "Kopi Keprok",
        category = "Café",
        rating = "4.6",
        reviews = "320",
        distance = "16,8 km",
        duration = "29 menit",
        location = "Jl. Raya Baturraden KM 12",
        coords = "7°19'45\"S 109°13'40\"E",
        sector = "Mid-Slope Corridor · Baturraden",
        elevation = "490 m ASL",
        about = "Kedai kopi terbuka di lereng bukit, tepat di jalur pendakian Purwokerto–Baturraden.",
        facilities = listOf("Parkir", "Toilet", "Makanan"),
    )
    val terminal = Poi(
        id = "terminalbaturraden",
        name = "Terminal Bawah Baturraden",
        shortName = "Terminal Baturraden",
        category = "Transit",
        rating = "4.5",
        reviews = "210",
        distance = "17,9 km",
        duration = "31 menit",
        location = "Karangmangu, Baturraden",
        coords = "7°19'08\"S 109°13'46\"E",
        sector = "Baturraden Transport Hub",
        elevation = "595 m ASL",
        about = "Terminal angkutan umum dan titik ganti angkutan menuju kawasan dataran tinggi " +
            "Baturraden.",
        facilities = listOf("Parkir", "Toilet", "Mushola"),
    )

    val all = listOf(baturraden, society, menara, quattro, stasiun, kebunraya, kopikeprok, terminal)
    fun byId(id: String) = all.firstOrNull { it.id == id } ?: baturraden
}

/** One stop of the generated trip plan. */
data class TripStop(val poi: Poi, val stay: String, val legTime: String, val legDist: String)

val TripStops = listOf(
    TripStop(Pois.society, "45 menit", "8 menit", "2,4 km"),
    TripStop(Pois.menara, "1 jam 15 mnt", "12 menit", "3,8 km"),
    TripStop(Pois.quattro, "1 jam", "10 menit", "3,1 km"),
)

/**
 * Satu paket peta yang bisa disimpan untuk dipakai tanpa sinyal.
 *
 * [lat]/[lng] adalah titik tengah kotaknya, [spanDeg] setengah sisi kotak dalam derajat. Keduanya
 * dipakai untuk menggambar pratinjau dan menghitung ubin mana yang benar-benar diunduh — angka
 * "tersimpan" di layar berasal dari ubin yang sungguh masuk cache, bukan dari bilah yang berjalan
 * sendiri.
 */
data class OfflineArea(
    val id: String,
    val name: String,
    val meta: String,
    val lat: Double,
    val lng: Double,
    val spanDeg: Double = 0.05,
)

val OfflineAreas = listOf(
    OfflineArea("baturraden", "Baturraden & Slamet Selatan", "Jalan akses dataran tinggi, jalur, dan wisata", -7.3005, 109.2230),
    OfflineArea("purbalingga", "Koridor Purbalingga & Sokaraja", "Jalur timur Banyumas dan rute kuliner", -7.4200, 109.3200),
    OfflineArea("cilacap", "Rute Cilacap & Kroya", "Jalan antarkota selatan dan stasiun", -7.6800, 109.1300),
)

val AiSuggestions = listOf(
    "Susun perjalanan 4 jam di Purwokerto",
    "Saya di Stasiun Purwokerto. Carikan satu kafe dan satu tempat wisata terdekat.",
    "Buat rute dengan tiga tempat singgah.",
)