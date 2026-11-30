package com.example.arahin.data

/**
 * The places the search box can find, in one list.
 *
 * [Pois] holds the destinations the app is built around; these are the everyday entries a Purwokerto
 * user actually types (an area, a school, a bakery) and they carry the address, opening-hours line
 * and coordinates that search results, map markers and routing all rely on.
 */
object Places {
    val smkTelkom = Poi(
        id = "smktelkom",
        name = "SMK Telkom Purwokerto",
        shortName = "SMK Telkom Purwokerto",
        category = "Sekolah",
        rating = "4.9",
        reviews = "215",
        distance = "6,2 km",
        duration = "14 menit",
        location = "Jalan DI Panjaitan, Karangreja, Purwokerto",
        coords = "-7.4021, 109.2231",
        sector = "Purwokerto Utara",
        elevation = "112 m",
        about = "Sekolah menengah kejuruan bidang teknologi telekomunikasi dan informatika.",
        facilities = listOf("Parkir", "Kantin", "Lab"),
        address = "Jalan DI Panjaitan, Karangreja, Purwokerto",
        hours = "Buka · Tutup pukul 16.00",
    )

    val rotiGo = Poi(
        id = "rotigo",
        name = "Toko Roti Go",
        shortName = "Toko Roti Go",
        category = "Toko Roti",
        rating = "4.6",
        reviews = "98",
        distance = "2,1 km",
        duration = "5 menit",
        location = "Jalan Jendral Sudirman, Kauman",
        coords = "-7.4231, 109.2412",
        sector = "Purwokerto Timur",
        elevation = "98 m",
        about = "Toko roti dan kue klasik Purwokerto, buka sejak pagi.",
        facilities = listOf("Parkir", "Take away"),
        address = "Jalan Jendral Sudirman, Kauman",
        hours = "Buka · Tutup pukul 19.00",
    )

    val kalimanah = Poi(
        id = "kalimanah",
        name = "Kalimanah Wetan",
        shortName = "Kalimanah Wetan",
        category = "Wilayah",
        rating = "-",
        reviews = "-",
        distance = "12,4 km",
        duration = "24 menit",
        location = "Kabupaten Purbalingga, Jawa Tengah",
        coords = "-7.4103, 109.3500",
        sector = "Purbalingga",
        elevation = "105 m",
        about = "Desa di Kecamatan Kalimanah, Kabupaten Purbalingga.",
        facilities = emptyList(),
        address = "Kabupaten Purbalingga, Jawa Tengah",
        openNow = false,
    )

    val bumiayu = Poi(
        id = "bumiayu",
        name = "Kecamatan Bumiayu",
        shortName = "Kecamatan Bumiayu",
        category = "Wilayah",
        rating = "-",
        reviews = "-",
        distance = "32,7 km",
        duration = "52 menit",
        location = "Kabupaten Brebes, Jawa Tengah",
        coords = "-7.2500, 109.0100",
        sector = "Brebes",
        elevation = "215 m",
        about = "Kecamatan di jalur selatan menuju Purwokerto, Kabupaten Brebes.",
        facilities = emptyList(),
        address = "Kabupaten Brebes, Jawa Tengah",
        openNow = false,
    )

    /** Compact constructor for catalogue entries that do not need bespoke copy. */
    private fun place(
        id: String,
        name: String,
        category: String,
        address: String,
        distance: String,
        duration: String,
        sector: String,
        hours: String = "",
        open: Boolean = true,
        rating: String = "4.7",
        about: String = "",
        facilities: List<String> = emptyList(),
        coords: String = "",
    ) = Poi(
        id = id,
        name = name,
        shortName = name,
        category = category,
        rating = rating,
        reviews = "-",
        distance = distance,
        duration = duration,
        location = address,
        coords = coords,
        sector = sector,
        elevation = "-",
        about = about.ifEmpty { "$name, $address." },
        facilities = facilities,
        address = address,
        hours = hours,
        openNow = open,
    )

    /** The wider catalogue: what a Purwokerto/Banyumas user actually searches for. */
    private val more = listOf(
        place(
            "gor-satria", "Gedung Olahraga Satria", "Olahraga",
            "Jalan S. Parman, Purwokerto Kulon", "1,2 km", "4 menit", "Purwokerto",
            "Buka · Tutup pukul 22.00", coords = "-7.4185, 109.2384",
        ),
        place(
            "alun-alun", "Alun-Alun Purwokerto", "Wisata",
            "Jalan Jenderal Soedirman, Purwokerto", "0,8 km", "3 menit", "Purwokerto",
            about = "Taman kota dan titik kumpul warga Purwokerto.",
            coords = "-7.4249, 109.2340",
        ),
        place(
            "margono", "RSUD Prof. Dr. Margono Soekarjo", "Kesehatan",
            "Jalan Dr. Gumbreg, Berkoh, Purwokerto Selatan", "3,4 km", "9 menit", "Purwokerto Selatan",
            "Buka 24 jam", coords = "-7.4462, 109.2404",
        ),
        place(
            "bulupitu", "Terminal Bulupitu", "Transportasi",
            "Jalan Yusuf Hasiru, Purwokerto Kidul", "4,1 km", "11 menit", "Purwokerto Selatan",
            "Buka 24 jam", coords = "-7.4351, 109.2501",
        ),
        place(
            "unsoed", "Universitas Jenderal Soedirman", "Kampus",
            "Jalan Prof. Dr. HR Boenyamin, Grendeng", "5,6 km", "15 menit", "Purwokerto Utara",
            "Buka · Tutup pukul 21.00", coords = "-7.4105, 109.2547",
        ),
        place(
            "ump", "Universitas Muhammadiyah Purwokerto", "Kampus",
            "Jalan KH. Ahmad Dahlan, Dukuhwaluh", "7,2 km", "18 menit", "Kembaran",
            "Buka · Tutup pukul 21.00", coords = "-7.3887, 109.2654",
        ),
        place(
            "rita-supermall", "Rita Supermall", "Belanja",
            "Jalan Jenderal Sudirman No. 296, Sokanegara", "3,9 km", "10 menit", "Purwokerto Timur",
            "Buka · Tutup pukul 22.00", coords = "-7.4258922, 109.2302834",
        ),
        place(
            "living-plaza", "Living Plaza Purwokerto", "Belanja",
            "Jalan Overste Isdiman, Purwokerto", "1,7 km", "6 menit", "Purwokerto Barat",
            "Buka · Tutup pukul 22.00", coords = "-7.4288, 109.2296",
        ),
        place(
            "andhang", "Taman Andhang Pangrenan", "Taman",
            "Jalan Sutoyo, Purwokerto Kulon", "1,5 km", "5 menit", "Purwokerto Barat",
            coords = "-7.4275, 109.2305",
        ),
        place(
            "cipendok", "Curug Cipendok", "Wisata",
            "Desa Karangtengah, Cilongok, Banyumas", "26,4 km", "48 menit", "Banyumas Barat",
            "Buka · Tutup pukul 17.00", coords = "-7.3390, 109.1339",
        ),
        place(
            "pancuran-pitu", "Pancuran Pitu", "Wisata",
            "Kecamatan Baturraden, Kabupaten Banyumas", "16,1 km", "30 menit", "Baturraden",
            "Buka · Tutup pukul 17.00", coords = "-7.3427, 109.2233",
        ),
        place(
            "the-forest", "The Forest Baturraden", "Wisata",
            "Jalan Raya Baturraden, Kemutug Lor", "18,9 km", "34 menit", "Baturraden",
            "Buka · Tutup pukul 18.00", coords = "-7.3480, 109.2196",
        ),
        place(
            "adventure-forest", "Baturaden Adventure Forest", "Wisata",
            "Jalan Raya Baturraden, Karangsalam", "20,2 km", "36 menit", "Baturraden",
            "Buka · Tutup pukul 16.30", coords = "-7.3361, 109.2279",
        ),
        place(
            "owabong", "Owabong Waterpark", "Wisata",
            "Jalan Raya Owabong, Bojongsari, Purbalingga", "21,7 km", "40 menit", "Purbalingga",
            "Buka · Tutup pukul 17.00", coords = "-7.3624, 109.3419",
        ),
        place(
            "sanggaluri", "Sanggaluri Park", "Wisata",
            "Jalan Raya Purbalingga, Kutasari", "24,3 km", "44 menit", "Purbalingga",
            "Buka · Tutup pukul 16.00", coords = "-7.3866, 109.3537",
        ),
        place(
            "soto-sokaraja", "Soto Sokaraja H. Mochtar", "Kuliner",
            "Jalan Raya Sokaraja, Banyumas", "8,8 km", "20 menit", "Sokaraja",
            "Buka · Tutup pukul 21.00", coords = "-7.4520, 109.2941",
        ),
        place(
            "mendoan", "Mendoan Gethuk Sokaraja", "Kuliner",
            "Jalan Raya Sokaraja Wetan, Banyumas", "9,4 km", "22 menit", "Sokaraja",
            "Buka · Tutup pukul 20.00", coords = "-7.4544, 109.2966",
        ),
        place(
            "kopi-sore", "Kopi Sore Purwokerto", "Café",
            "Jalan Karang Kobar, Purwokerto Timur", "2,6 km", "8 menit", "Purwokerto Timur",
            "Buka · Tutup pukul 23.00", coords = "-7.4249, 109.2482",
        ),
        place(
            "masjid-agung", "Masjid Agung Baitussalam", "Ibadah",
            "Jalan Jenderal Soedirman, Purwokerto", "0,9 km", "3 menit", "Purwokerto",
            "Buka 24 jam", coords = "-7.4237, 109.2369",
        ),
        place(
            "perpusda", "Perpustakaan Daerah Banyumas", "Publik",
            "Jalan S. Parman, Purwokerto Kulon", "1,6 km", "5 menit", "Purwokerto",
            "Buka · Tutup pukul 16.00", coords = "-7.4170, 109.2400",
        ),
    )

    /** Every searchable place, destinations first. */
    val all = listOf(
        Pois.baturraden, Pois.society, Pois.menara, Pois.quattro, Pois.stasiun, Pois.kebunraya,
        Pois.terminal, smkTelkom, rotiGo, kalimanah, bumiayu,
    ) + more

    fun byId(id: String?): Poi? =
        if (id == null) null else all.firstOrNull { it.id.equals(id, ignoreCase = true) }

    /** Free-text match over name, address and category. */
    fun search(query: String): List<Poi> {
        if (query.isBlank()) return emptyList()
        return all.filter { poi ->
            poi.name.contains(query, ignoreCase = true) ||
                poi.address.ifEmpty { poi.location }.contains(query, ignoreCase = true) ||
                poi.category.contains(query, ignoreCase = true) ||
                poi.sector.contains(query, ignoreCase = true)
        }
    }
}
