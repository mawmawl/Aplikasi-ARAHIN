package com.example.arahin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.arahin.data.Pois
import com.example.arahin.data.latLng
import com.example.arahin.design.Badge
import com.example.arahin.design.Card
import com.example.arahin.design.Grow
import com.example.arahin.design.HSpace
import com.example.arahin.design.HomeIndicator
import com.example.arahin.design.Ico
import com.example.arahin.design.MapArt
import com.example.arahin.data.LocalArahinState
import com.example.arahin.data.Places
import com.example.arahin.design.ArahinTextField
import com.example.arahin.design.PillChip
import com.example.arahin.design.OptionSheet
import com.example.arahin.design.PrimaryButton
import com.example.arahin.design.SecondaryButton
import com.example.arahin.design.ScreenScaffold
import com.example.arahin.design.StatusBar
import com.example.arahin.design.Text
import com.example.arahin.design.Ts
import com.example.arahin.design.VIcon
import com.example.arahin.design.CircleGlassButton
import com.example.arahin.design.Glass
import com.example.arahin.design.GlassSheet
import com.example.arahin.design.GradientBackdrop
import com.example.arahin.design.LocalPalette
import com.example.arahin.design.dot
import com.example.arahin.design.fillPath
import com.example.arahin.design.strokePath
import com.example.arahin.design.tabular
import com.example.arahin.design.VSpace

/**
 * Map thumbnail shared by the Explore / result cards. It draws the real OpenStreetMap tiles around the
 * place with its pin, so a card shows where the place actually is; the drawing that used to be here
 * said nothing about the location. Gestures stay off: inside a scrolling list a drag belongs to the list.
 */
@Composable
private fun PoiMapThumb(
    poi: com.example.arahin.data.Poi,
    modifier: Modifier,
    @Suppress("UNUSED_PARAMETER") vbH: Float = 104f,
    @Suppress("UNUSED_PARAMETER") label: Boolean = true,
) {
    val p = LocalPalette.current
    val coords = poi.latLng()
    if (coords == null) {
        Box(modifier.clip(RoundedCornerShape(16.dp)).background(p.sub))
        return
    }
    com.example.arahin.design.OsmMapThumb(coords.first, coords.second, modifier, markerColor = p.terra)
}

/** 05 — Explore. */
@Composable
fun Explore05(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    ScreenScaffold(
        backdrop = { GradientBackdrop() },
        dock = "Explore",
        onNavigate = onNavigate,
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Text("Jelajah", Ts.h1)
            Text("Tempat yang layak disinggahi.", Ts.secondary, p.ink2, Modifier.padding(top = 4.dp))
            Glass(
                Modifier.fillMaxWidth().height(48.dp).clickable { onNavigate("06") },
                shape = RoundedCornerShape(16.dp),
            ) {
                Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    VIcon("search", 18.dp, p.ink2, 1.7f)
                    HSpace(12.dp)
                    Text("Cari tempat", Ts.body, p.ink2)
                }
            }
            Row(
                Modifier.padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("Sekitar", "Populer", "Café", "Wisata").forEach { filter ->
                    PillChip(
                        filter,
                        active = state.exploreFilter == filter,
                        height = 34.dp,
                        onClick = { state.exploreFilter = filter },
                    )
                }
            }
            Text("Populer di sekitarmu", tabular(16, FontWeight.SemiBold), p.ink1, Modifier.padding(top = 16.dp, bottom = 12.dp))
            listOf(Pois.society, Pois.menara)
                .filter { poi ->
                    state.exploreFilter == "Sekitar" || state.exploreFilter == "Populer" ||
                        poi.category == state.exploreFilter
                }
                .forEach { poi ->
                // Tinggi kartu dihitung dari isinya, bukan ditebak: 12 + peta 120 + 12 + nama 22 +
                // alamat 18 + celah 8 + tombol 48 + 12 = 252. Sebelumnya kartu 200 dp dengan peta
                // 104 dp dan tombol 40 dp, sehingga baris tombol terpotong tepi bawah kartu dan
                // tombolnya terlihat ramping.
                Card(Modifier.fillMaxWidth().height(252.dp), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxSize().padding(12.dp)) {
                        Box(Modifier.fillMaxWidth().height(120.dp)) {
                            PoiMapThumb(poi, Modifier.fillMaxSize())
                            Badge(poi.category, Modifier.padding(12.dp))
                            Box(Modifier.align(Alignment.BottomEnd).padding(12.dp)) {
                                Box(
                                    Modifier.clip(RoundedCornerShape(8.dp)).background(p.glass.copy(alpha = 0.75f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) { Text("${poi.distance} · ${poi.duration}", tabular(11, FontWeight.SemiBold)) }
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                poi.name, tabular(17, FontWeight.SemiBold), p.ink1,
                                Modifier.weight(1f), maxLines = 1, softWrap = false,
                            )
                            VIcon("star", 13.dp, p.gold, 1.2f)
                            HSpace(4.dp)
                            Text(poi.rating, tabular(13, FontWeight.SemiBold))
                        }
                        Text(poi.location, Ts.secondary, p.ink2, Modifier.padding(top = 2.dp))
                        Grow()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryButton("Tambah ke rencana", Modifier.weight(1f), height = 48.dp, fontSize = 14, shape = RoundedCornerShape(14.dp)) { onNavigate("11") }
                            PrimaryButton("Navigasi", Modifier.weight(1f), height = 48.dp, fontSize = 14, shape = RoundedCornerShape(14.dp)) {
                                // Tujuan harus dipilih dulu: layar rute (08) memakai tujuan yang
                                // tersimpan, jadi tanpa ini ia bisa membuka tempat yang terakhir
                                // dipilih — pernah terbuka rute ke SPBU dari tombol Society.
                                state.chooseDestination(poi.id)
                                onNavigate("08")
                            }
                        }
                    }
                }
                VSpace(16.dp)
            }
        }
    }
}

private fun tsSecondary(p: com.example.arahin.design.ArahinPalette) = Ts.secondary

/** 06 — Search Results. */
@Composable
fun SearchResults06(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    var picker by remember { mutableStateOf<String?>(null) }

    ScreenScaffold(backdrop = { GradientBackdrop() }) {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                // search field: back out of the screen, clear the text, or type a new query
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircleGlassButton("back", 40.dp, 18.dp) { onNavigate("BACK") }
                    HSpace(10.dp)
                    Glass(Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(16.dp)) {
                        Row(
                            Modifier.fillMaxSize().padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArahinTextField(
                                value = state.query,
                                onValueChange = { state.query = it },
                                modifier = Modifier.weight(1f),
                                placeholder = "Telusuri di sini",
                            )
                            if (state.query.isNotEmpty()) {
                                Box(Modifier.clickable { state.query = "" }) {
                                    VIcon("close", 15.dp, p.ink2, 1.8f)
                                }
                            } else {
                                Box(Modifier.clickable { state.query = "baturraden" }) {
                                    VIcon("search", 16.dp, p.metric, 1.8f)
                                }
                            }
                        }
                    }
                }

                // shortcuts: home / office / add — the address is picked, not typed
                Row(
                    Modifier.padding(top = 14.dp).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ShortcutTile("home", "Rumah", state.homeLabel) { picker = "home" }
                    ShortcutTile("user", "Kantor", state.officeLabel) { picker = "office" }
                    ShortcutTile("plus", "Tambahkan", "set lokasi") { picker = "home" }
                }

                // filter chips keep the ARAHIN habit of narrowing a list
                Row(
                    Modifier.padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("Semua", "Café", "Wisata", "Tersimpan").forEach { filter ->
                        PillChip(
                            filter,
                            active = state.resultFilter == filter,
                            height = 32.dp, fontSize = 12, horizontalPadding = 12.dp,
                            onClick = { state.resultFilter = filter },
                        )
                    }
                }

                // Browsing (empty query, no filter) shows history; anything else shows a result list,
                // so the chips keep working even before the user types.
                val browsing = state.query.isBlank() && state.resultFilter == "Semua"
                val base = if (state.query.isBlank()) Places.all else Places.search(state.query)
                val results = base.filter { poi ->
                    when (state.resultFilter) {
                        "Tersimpan" -> state.isFavorite(poi.id)
                        "Semua" -> true
                        else -> poi.category == state.resultFilter
                    }
                }
                val recents = state.recents.mapNotNull { Places.byId(it) }

                if (browsing) {
                    SectionHeader("Terbaru")
                    recents.forEach { poi -> PlaceRow(poi) { open(poi, state, onNavigate) } }
                } else {
                    SectionHeader("Hasil · ${results.size}")
                    if (state.query.isNotBlank()) {
                        PlaceRow(
                            title = "Telusuri di peta: ${state.query}",
                            subtitle = "Pusatkan peta pada area ini",
                            icon = "map",
                            highlight = true,
                        ) { onNavigate("12") }
                    }
                    if (results.isEmpty()) {
                        Card(Modifier.fillMaxWidth().padding(bottom = 10.dp).height(84.dp)) {
                            Column(
                                Modifier.fillMaxSize().padding(16.dp),
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text("Tidak ada hasil", tabular(14, FontWeight.SemiBold), p.ink1)
                                Text(
                                    "Coba kata kunci lain atau ubah filter.",
                                    tabular(12), p.ink2, Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                    results.forEach { poi -> PlaceRow(poi) { open(poi, state, onNavigate) } }
                }
                Grow()
                HomeIndicator()
            }

            when (picker) {
                "home" -> OptionSheet(
                    "Setel alamat Rumah",
                    listOf("Purwokerto Timur", "Karangreja", "Baturraden", "Purbalingga"),
                    state.homeLabel,
                    onSelect = { state.homeLabel = it },
                    onDismiss = { picker = null },
                )
                "office" -> OptionSheet(
                    "Setel alamat Kantor",
                    listOf("Purwokerto Utara", "Karangreja", "Purwokerto Selatan"),
                    state.officeLabel,
                    onSelect = { state.officeLabel = it },
                    onDismiss = { picker = null },
                )
            }
        }
    }
}

/** Open a place from a search row: remember it, show it on the map, then show its detail. */
private fun open(poi: com.example.arahin.data.Poi, state: com.example.arahin.data.ArahinState, onNavigate: (String) -> Unit) {
    state.rememberSearch(poi.id)
    state.chooseDestination(poi.id)
    onNavigate("07")
}

/** "Rumah / Setel lokasi"-style shortcut tile. */
@Composable
private fun ShortcutTile(icon: String, title: String, subtitle: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Card(
        Modifier.width(132.dp).height(76.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(17.dp)).background(p.badge),
                contentAlignment = Alignment.Center,
            ) { VIcon(icon, 16.dp, p.badgeInk, 1.8f) }
            HSpace(10.dp)
            Column {
                Text(title, tabular(13, FontWeight.SemiBold), p.ink1, maxLines = 1)
                Text(subtitle, tabular(11), p.ink2, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    val p = LocalPalette.current
    Text(
        text, tabular(13, FontWeight.SemiBold), p.ink2,
        Modifier.padding(top = 18.dp, bottom = 6.dp),
    )
}

/** One search / history row: icon, title, address, and the opening-hours status line. */
@Composable
private fun PlaceRow(
    poi: com.example.arahin.data.Poi? = null,
    title: String = poi?.name ?: "",
    subtitle: String = poi?.address?.ifEmpty { poi.location } ?: "",
    icon: String = "clock",
    highlight: Boolean = false,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(19.dp)).background(p.sub),
            contentAlignment = Alignment.Center,
        ) { VIcon(icon, 17.dp, if (highlight) p.metric else p.ink2, 1.8f) }
        HSpace(12.dp)
        Column(Modifier.weight(1f)) {
            Text(title, tabular(15, FontWeight.SemiBold), p.ink1, maxLines = 1, softWrap = false)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, tabular(12), p.ink2, Modifier.padding(top = 2.dp), maxLines = 1, softWrap = false)
            }
            if (poi != null && poi.hours.isNotEmpty()) {
                Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (poi.openNow) "Buka" else "Tutup",
                        tabular(12, FontWeight.SemiBold),
                        if (poi.openNow) p.green else p.terra,
                    )
                    Text(" · ${poi.hours} · ${poi.distance}", tabular(12), p.ink2)
                }
            }
        }
        VIcon("chevronRight", 15.dp, p.ink2, 1.65f)
    }
    Box(Modifier.fillMaxWidth().padding(start = 50.dp).height(1.dp).background(p.divider))
}

/** 07 — Destination / POI Detail. */
@Composable
fun PoiDetail07(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    // Whatever was picked in search or on the map; the flagship destination is the fallback.
    val poi = Places.byId(state.selectedPoi) ?: Pois.baturraden
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        com.example.arahin.design.BackdropHost(
            backdrop = {
                MapArt(Modifier.fillMaxSize(), vbW = 390f, vbH = 844f) {
                    fillPath("M24 54 h90 a14 14 0 0 1 14 14 v40 a14 14 0 0 1 -14 14 h-90 a14 14 0 0 1 -14 -14 v-40 a14 14 0 0 1 14 -14 z", p.park)
                    strokePath("M30 214 Q160 180 290 139", p.route, 3.5f)
                    dot(290f, 139f, 7f, p.route)
                    drawCircle(p.route, 22f, Offset(290f, 139f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
                }
            },
        ) {
            Column(Modifier.fillMaxSize()) {
                StatusBar()
                Box(Modifier.fillMaxSize()) {
                    // toolbar over the map header
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircleGlassButton("back", 40.dp, 18.dp) { onNavigate("BACK") }
                        Grow()
                        CircleGlassButton(
                            "heart", 40.dp, 17.dp,
                            tint = if (state.isFavorite(poi.id)) p.terra else p.ink1,
                        ) { state.toggleFavorite(poi.id) }
                        HSpace(8.dp)
                        val context = LocalContext.current
                        CircleGlassButton("share", 40.dp, 17.dp) {
                            val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    android.content.Intent.EXTRA_TEXT,
                                    "${poi.shortName} · ${poi.distance} dari Purwokerto — dibagikan dari Arahin",
                                )
                            }
                            context.startActivity(
                                android.content.Intent.createChooser(send, "Bagikan tempat ini"),
                            )
                        }
                    }
                    // detail sheet
                    GlassSheet(
                        Modifier.fillMaxWidth().padding(top = 104.dp).fillMaxSize(),
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Row(Modifier.padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                                Badge(poi.category)
                                Grow()
                                Card(Modifier.size(80.dp, 24.dp), shape = RoundedCornerShape(8.dp)) {
                                    Row(
                                        Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        VIcon("star", 13.dp, p.gold, 1.2f)
                                        HSpace(4.dp)
                                        Text(poi.rating, tabular(13, FontWeight.SemiBold))
                                    }
                                }
                            }
                            Text(poi.shortName, Ts.h1, p.ink1, Modifier.padding(top = 10.dp))
                            Text(poi.location, Ts.secondary, p.ink2, Modifier.padding(top = 2.dp))
                            // metrics strip
                            Card(Modifier.fillMaxWidth().padding(top = 14.dp).height(74.dp)) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                    Metric(poi.distance, "Jarak", p.ink1, Modifier.weight(1f))
                                    Box(Modifier.size(1.dp, 46.dp).background(p.divider))
                                    Metric(poi.duration, "Perkiraan waktu", p.metric, Modifier.weight(1f))
                                    Box(Modifier.size(1.dp, 46.dp).background(p.divider))
                                    Metric("Purwokerto", "dari lokasimu", p.ink1, Modifier.weight(1f), 14)
                                }
                            }
                            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PrimaryButton("Mulai navigasi", Modifier.weight(1.9f), height = 50.dp, icon = "navigate") {
                                    state.startNavigation(poi.id)
                                    onNavigate("09")
                                }
                                SecondaryButton("Tambah ke rencana", Modifier.weight(1f), height = 50.dp, fontSize = 13, shape = RoundedCornerShape(14.dp)) { onNavigate("11") }
                            }
                            Text("Tentang", tabular(17, FontWeight.SemiBold), p.ink1, Modifier.padding(top = 20.dp))
                            Text(poi.about, Ts.secondary, p.ink2, Modifier.padding(top = 6.dp))
                            Text("Fasilitas", tabular(17, FontWeight.SemiBold), p.ink1, Modifier.padding(top = 18.dp))
                            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                poi.facilities.forEach { fac ->
                                    val on = state.facilities.contains(fac)
                                    Card(
                                        Modifier.weight(1f).height(54.dp)
                                            .clickable { state.toggleFacility(fac) },
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Column(
                                            Modifier.fillMaxSize().padding(top = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            VIcon("check", 13.dp, if (on) p.badgeInk else p.ink2, 2f)
                                            VSpace(6.dp)
                                            Text(fac, tabular(10), p.ink1, textAlign = TextAlign.Center, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            Text("Lokasi", tabular(17, FontWeight.SemiBold), p.ink1, Modifier.padding(top = 18.dp))
                            // The real map around the place, with its pin.
                            poi.latLng()?.let { coords ->
                                com.example.arahin.design.OsmMapThumb(
                                    lat = coords.first,
                                    lng = coords.second,
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(96.dp),
                                    zoom = 15.5f,
                                    markerColor = p.terra,
                                )
                            }
                            Grow()
                            PrimaryButton("Mulai navigasi", Modifier.fillMaxWidth(), height = 50.dp, icon = "navigate") {
                                state.startNavigation(poi.id)
                                onNavigate("09")
                            }
                            HomeIndicator()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Metric(value: String, label: String, color: Color, modifier: Modifier = Modifier, size: Int = 18) {
    val p = LocalPalette.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, tabular(size, FontWeight.Bold), color)
        VSpace(2.dp)
        Text(label, tabular(11), p.ink2)
    }
}