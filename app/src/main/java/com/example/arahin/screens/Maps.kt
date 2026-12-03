package com.example.arahin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.arahin.data.OfflineAreas
import com.example.arahin.data.OfflineTiles
import com.example.arahin.data.PURWOKERTO
import com.example.arahin.data.latLng
import com.example.arahin.design.BackdropHost
import com.example.arahin.data.LocalArahinState
import com.example.arahin.design.CircleGlassButton
import com.example.arahin.design.ForestTile
import com.example.arahin.design.Glass
import com.example.arahin.design.GlassSheet
import com.example.arahin.design.Grow
import com.example.arahin.design.HSpace
import com.example.arahin.design.HomeIndicator
import com.example.arahin.design.LocalPalette
import com.example.arahin.design.OsmMap
import com.example.arahin.design.MapMarker
import com.example.arahin.design.MapArt
import com.example.arahin.design.PillChip
import com.example.arahin.design.SecondaryButton
import com.example.arahin.design.PrimaryButton
import com.example.arahin.design.ScreenScaffold
import com.example.arahin.design.StatusBar
import com.example.arahin.design.Text
import com.example.arahin.design.Ts
import com.example.arahin.design.VSpace
import com.example.arahin.design.VIcon
import com.example.arahin.design.Card
import com.example.arahin.design.GradientBackdrop
import com.example.arahin.design.dot
import com.example.arahin.design.fillPath
import com.example.arahin.design.strokePath
import com.example.arahin.design.tabular

/** 12 — Map. */
@Composable
fun Map12(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    // Real OSM tiles. The camera lives in one MapViewState so the pinch/drag gestures and the buttons
    // act on the same thing, and the zoom stays fractional.
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val requestLocation = rememberLocationGate(state)
    val mapView = com.example.arahin.design.rememberMapViewState(
        state.origin.first, state.origin.second, 14f,
    )
    var followedFix by remember { mutableStateOf(false) }
    // Centre on the user the first time a real fix arrives.
    LaunchedEffect(state.userFix) {
        val fix = state.userFix ?: return@LaunchedEffect
        if (!followedFix) {
            mapView.lat = fix.lat
            mapView.lng = fix.lng
            followedFix = true
            state.locating = true
            state.locationText = com.example.arahin.data.Locations.label(context, fix)
        }
    }
    // Which places to draw: every catalogue place that has coordinates (the degrees/minutes/seconds
    // entries used to be skipped, so eight destinations never appeared), filtered by the chips.
    val visibleMarkers = remember(state.mapFilter, state.favorites.toList()) {
        com.example.arahin.data.FuelCase.selectable.mapNotNull { poi ->
            val coords = poi.latLng() ?: return@mapNotNull null
            val keep = when (state.mapFilter) {
                "Semua" -> true
                "Tersimpan" -> state.favorites.contains(poi.id)
                else -> poi.category.equals(state.mapFilter, ignoreCase = true)
            }
            if (!keep) null
            else com.example.arahin.design.MapMarker(
                poi.id, coords.first, coords.second, p.terra,
                icon = com.example.arahin.data.CategoryIcons.iconFor(poi.category),
            )
        }
    }

    ScreenScaffold(
        backdrop = {
            OsmMap(
                modifier = Modifier.fillMaxSize(),
                view = mapView,
                markers = visibleMarkers,
                markersVisible = !state.satellite,
                selectedMarkerId = state.selectedPoi,
                onMarkerClick = { id -> state.chooseDestination(id) },
                // Titik biru "kamu" mengikuti koordinat, bukan tengah layar: dulu titik ini diletakkan
                // dengan Alignment.Center sehingga saat peta digeser ia tetap di tengah dan tidak lagi
                // menunjuk posisi sebenarnya.
                userLatLng = state.userFix?.pair,
                userAccuracyM = state.userFix?.accuracyM,
            )
        },
        dock = "Map",
        onNavigate = onNavigate,
    ) {
        Box(Modifier.fillMaxSize()) {
            // Peta menangani geser/zoom sendiri; titik "kamu" digambar oleh OsmMap pada koordinatnya.
            // pins
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                GlassSheet(
                    Modifier.fillMaxWidth().padding(top = 8.dp).height(50.dp)
                        .clickable { onNavigate("06") },
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        VIcon("search", 18.dp, p.metric, 1.7f)
                        HSpace(10.dp)
                        Text("Telusuri di sini", tabular(15), p.ink2, Modifier.weight(1f))
                        Box(
                            Modifier.clip(RoundedCornerShape(8.dp)).background(p.badge)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) { Text("Purwokerto", tabular(11, FontWeight.SemiBold), p.badgeInk) }
                    }
                }
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Semua", "Café", "Wisata", "Tersimpan").forEach { filter ->
                        PillChip(
                            filter,
                            active = state.mapFilter == filter,
                            height = 32.dp, fontSize = 12, horizontalPadding = 13.dp,
                            onClick = { state.mapFilter = filter },
                        )
                    }
                }
                // Under the chips, not beside them: a counter on the same row squeezed the last two
                // chips off the screen. Without a count the chips looked inert, because the markers are
                // small dots — 33 places dropping to 4 read as "nothing happened".
                Text(
                    "${visibleMarkers.size} tempat di peta",
                    tabular(11, FontWeight.SemiBold), p.ink2, Modifier.padding(top = 6.dp, start = 2.dp),
                )
                if (visibleMarkers.isEmpty()) {
                    Box(
                        Modifier.padding(top = 8.dp).clip(RoundedCornerShape(9.dp)).background(p.badge)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            if (state.mapFilter == "Tersimpan") "Belum ada tempat tersimpan"
                            else "Tidak ada tempat di kategori ini",
                            tabular(11), p.badgeInk,
                        )
                    }
                }
                Grow()
                if (state.locating) {
                    Box(
                        Modifier.padding(top = 8.dp).clip(RoundedCornerShape(9.dp)).background(p.badge)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) { Text(state.locationText, tabular(11, FontWeight.SemiBold), p.badgeInk) }
                }
                Box(
                    Modifier.padding(top = 8.dp).clip(RoundedCornerShape(9.dp)).background(p.badge)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    val zoomLabel = String.format(java.util.Locale.US, "%.1f", mapView.zoom)
                    Text(
                        if (state.satellite) "Peta · z$zoomLabel" else "Peta · z$zoomLabel · penanda",
                        tabular(11, FontWeight.SemiBold), p.badgeInk,
                    )
                }
                Box(Modifier.fillMaxWidth().padding(end = 0.dp), contentAlignment = Alignment.CenterEnd) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircleGlassButton("crosshair", 44.dp, 18.dp, sheet = true, tint = p.metric) {
                            if (com.example.arahin.data.Locations.hasPermission(context)) {
                                state.locating = true
                                scope.launch {
                                    state.refreshLocation(context)
                                    state.userFix?.let { fix ->
                                        mapView.lat = fix.lat
                                        mapView.lng = fix.lng
                                        followedFix = true
                                    }
                                    state.locationText = com.example.arahin.data.Locations.label(
                                        context, state.userFix,
                                    )
                                }
                            } else {
                                requestLocation()
                            }
                        }
                        CircleGlassButton("layers", 44.dp, 18.dp, sheet = true) {
                            state.satellite = !state.satellite
                        }
                        CircleGlassButton("plus", 44.dp, 18.dp, sheet = true) {
                            mapView.zoom = (mapView.zoom + 1f).coerceAtMost(com.example.arahin.design.MapMath.MAX_ZOOM)
                        }
                        CircleGlassButton("minus", 44.dp, 18.dp, sheet = true) {
                            mapView.zoom = (mapView.zoom - 1f).coerceAtLeast(com.example.arahin.design.MapMath.MIN_ZOOM)
                        }
                        CircleGlassButton("offline", 44.dp, 18.dp, sheet = true) { onNavigate("13") }
                    }
                }
                val chosen = com.example.arahin.data.Places.byId(state.selectedPoi)
                GlassSheet(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp).height(if (chosen != null) 118.dp else 92.dp),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Box(Modifier.fillMaxSize().padding(16.dp)) {
                        if (chosen == null) {
                            Column {
                                Text("Jelajahi peta", tabular(16, FontWeight.SemiBold))
                                Text("Purwokerto & Banyumas · siap offline", tabular(12), p.ink2)
                            }
                            PrimaryButton(
                                "Rute Terdekat", Modifier.align(Alignment.CenterEnd).size(120.dp, 36.dp),
                                height = 36.dp, fontSize = 12, shape = RoundedCornerShape(12.dp),
                            ) { onNavigate("08") }
                        } else {
                            Column(Modifier.fillMaxSize()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(chosen.name, tabular(16, FontWeight.SemiBold), p.ink1, maxLines = 1, softWrap = false)
                                        Text(
                                            chosen.address.ifEmpty { chosen.location },
                                            tabular(12), p.ink2, Modifier.padding(top = 2.dp),
                                            maxLines = 1, softWrap = false,
                                        )
                                        if (chosen.hours.isNotEmpty()) {
                                            Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    if (chosen.openNow) "Buka" else "Tutup",
                                                    tabular(12, FontWeight.SemiBold),
                                                    if (chosen.openNow) p.green else p.terra,
                                                )
                                                Text(" · ${chosen.hours} · ${chosen.distance}", tabular(12), p.ink2)
                                            }
                                        }
                                    }
                                    CircleGlassButton("close", 30.dp, 14.dp, sheet = true) {
                                        state.chooseDestination(null)
                                    }
                                }
                                Row(
                                    Modifier.fillMaxWidth().padding(top = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    PrimaryButton(
                                        "Rute", Modifier.weight(1f), height = 40.dp, fontSize = 13,
                                        icon = "navigate", shape = RoundedCornerShape(12.dp),
                                    ) {
                                        state.rememberSearch(chosen.id)
                                        onNavigate("08")
                                    }
                                    SecondaryButton(
                                        if (state.isFavorite(chosen.id)) "Tersimpan" else "Simpan",
                                        Modifier.weight(1f), height = 40.dp, fontSize = 13,
                                        icon = if (state.isFavorite(chosen.id)) "check" else "bookmark",
                                        shape = RoundedCornerShape(12.dp),
                                    ) { state.toggleFavorite(chosen.id) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.PinLabel(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Box(
        modifier.clip(RoundedCornerShape(14.dp)).background(color)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) { Text(text, tabular(11, FontWeight.SemiBold), Color(0xFFFAFAF7)) }
}

/** 13 — Offline Maps. */
@Composable
fun OfflineMaps13(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    val konteks = LocalContext.current
    val scope = rememberCoroutineScope()
    // Area yang sedang disimpan, dan kemajuannya dalam (selesai, total) ubin sungguhan.
    var sedangSimpan by remember { mutableStateOf<String?>(null) }
    var kemajuan by remember { mutableStateOf(0 to 0) }
    // Area yang penyimpanannya gagal (mis. tanpa koneksi) — ditampilkan apa adanya, tidak ditandai
    // "Tersimpan", karena ubin yang gagal tidak bisa dipakai offline.
    var gagalSimpan by remember { mutableStateOf<String?>(null) }

    val ubinPaket = remember { OfflineTiles.tiles(PURWOKERTO.first, PURWOKERTO.second, 0.06).size }
    val zoom = OfflineTiles.rentangZoom

    ScreenScaffold(backdrop = { GradientBackdrop() }) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CircleGlassButton("back", 36.dp, 18.dp) { onNavigate("BACK") }
                Grow()
                Box(
                    Modifier.clip(RoundedCornerShape(13.dp)).background(p.badge)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) { Text("Siap offline", tabular(12, FontWeight.SemiBold), p.badgeInk) }
            }
            Text("Peta offline", Ts.h1, p.ink1, Modifier.padding(top = 14.dp))
            Text(
                "Peta yang sudah disimpan tetap terbaca tanpa sinyal.",
                Ts.secondary, p.ink2, Modifier.padding(top = 4.dp),
            )

            Text("Peta tersimpan", tabular(16, FontWeight.SemiBold), p.ink1, Modifier.padding(top = 18.dp, bottom = 10.dp))
            // Kartu ini sebelumnya hanya teks, padahal layarnya bernama "Peta offline": tidak ada
            // peta sama sekali. Sekarang ada pratinjau ubin sungguhan di sekitar Purwokerto,
            // dengan penanda paketnya.
            ForestTile(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxWidth().height(104.dp)) {
                        com.example.arahin.design.OsmMapThumb(
                            PURWOKERTO.first, PURWOKERTO.second, Modifier.fillMaxSize(),
                            zoom = 11f, markerColor = p.terra,
                        )
                        // Pil status di kiri ATAS: di kiri bawah ia menimpa kredit "© OpenStreetMap"
                        // yang wajib tetap terbaca.
                        Box(
                            Modifier.align(Alignment.TopStart).padding(10.dp)
                                .clip(RoundedCornerShape(8.dp)).background(Color(0xE6FAFAF7))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(
                                if (state.offlineDownloaded) "Tersedia offline · ${ubinPaket} ubin $zoom"
                                else "Belum disimpan · ${ubinPaket} ubin $zoom",
                                tabular(11, FontWeight.SemiBold), Color(0xFF294936),
                            )
                        }
                    }
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        Text("Purwokerto & Banyumas", tabular(16, FontWeight.SemiBold), Color(0xFFFAFAF7))
                        Text(
                            if (state.offlineDownloaded) "Ubin peta di sekitar Purwokerto sudah ada di perangkat."
                            else "Ubin peta belum ada di perangkat. Simpan dari Area tersedia di bawah.",
                            tabular(12), Color(0xFFE5EBDD), Modifier.padding(top = 2.dp),
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(top = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                Modifier.weight(1f).height(44.dp).clickable { onNavigate("12") }
                                    .clip(RoundedCornerShape(13.dp)).background(Color(0xFFFAFAF7)),
                                contentAlignment = Alignment.Center,
                            ) { Text("Buka", tabular(14, FontWeight.SemiBold), Color(0xFF294936)) }
                            Box(
                                Modifier.weight(1f).height(44.dp)
                                    .clickable { state.offlineDownloaded = false }
                                    .clip(RoundedCornerShape(13.dp))
                                    .border(1.dp, Color(0x99FAFAF7), RoundedCornerShape(13.dp)),
                                contentAlignment = Alignment.Center,
                            ) { Text("Hapus", tabular(14, FontWeight.SemiBold), Color(0xFFFAFAF7)) }
                        }
                    }
                }
            }

            Text("Area tersedia", tabular(16, FontWeight.SemiBold), p.ink1, Modifier.padding(top = 18.dp, bottom = 10.dp))
            OfflineAreas.forEach { area ->
                val tersimpan = state.areaTersimpan(area.id)
                val jumlah = remember(area.id) { OfflineTiles.tiles(area.lat, area.lng, area.spanDeg).size }
                Card(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Column(Modifier.fillMaxSize()) {
                        // Tiap area diberi pratinjau petanya sendiri, seperti kartu paket di atas:
                        // layar bernama "Peta offline" sebaiknya memang memperlihatkan petanya.
                        com.example.arahin.design.OsmMapThumb(
                            area.lat, area.lng, Modifier.fillMaxWidth().height(84.dp),
                            zoom = 11f, markerColor = p.terra,
                        )
                        Column(Modifier.fillMaxSize().padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                area.name, tabular(15, FontWeight.SemiBold), p.ink1,
                                Modifier.weight(1f), maxLines = 1, softWrap = false,
                            )
                            if (tersimpan) {
                                Box(
                                    Modifier.clip(RoundedCornerShape(8.dp)).background(p.green)
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                ) { Text("Tersimpan", tabular(11, FontWeight.SemiBold), Color(0xFFFAFAF7)) }
                            }
                        }
                        Text(area.meta, tabular(12), p.ink2, Modifier.padding(top = 2.dp), maxLines = 2)

                        when {
                            // Kemajuan = ubin yang selesai dibagi total, bukan bilah yang jalan sendiri.
                            sedangSimpan == area.id -> {
                                val (selesai, total) = kemajuan
                                val persen = if (total > 0) selesai * 100 / total else 0
                                Column(Modifier.padding(top = 12.dp)) {
                                    Row(Modifier.fillMaxWidth()) {
                                        Text("Menyimpan ubin peta…", tabular(12, FontWeight.SemiBold), p.metric, Modifier.weight(1f))
                                        Text("$selesai/$total ubin", tabular(12, FontWeight.SemiBold), p.metric)
                                    }
                                    Box(
                                        Modifier.fillMaxWidth().padding(top = 6.dp).height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)).background(p.divider),
                                    ) {
                                        Box(Modifier.fillMaxWidth(persen / 100f).height(6.dp).background(p.green))
                                    }
                                }
                            }
                            tersimpan -> {
                                Row(
                                    Modifier.fillMaxWidth().padding(top = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("$jumlah ubin $zoom ada di perangkat", tabular(12), p.metric, Modifier.weight(1f))
                                    // Tombol setinggi 40 dp supaya sebanding dengan tombol Unduh, bukan
                                    // teks kecil yang terlihat seperti label.
                                    Box(
                                        Modifier.height(40.dp).clickable { state.lupakanArea(area.id) }
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, p.divider, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center,
                                    ) { Text("Hapus", tabular(13, FontWeight.SemiBold), p.ink1) }
                                }
                            }
                            else -> Column(Modifier.fillMaxWidth()) {
                                if (gagalSimpan == area.id) {
                                    Text(
                                        "Gagal menyimpan: ${kemajuan.first} dari ${kemajuan.second} ubin. " +
                                            "Periksa koneksi lalu coba lagi.",
                                        tabular(12), p.terra, Modifier.padding(top = 10.dp),
                                    )
                                }
                                PrimaryButton(
                                    "Unduh", Modifier.fillMaxWidth().padding(top = 12.dp), height = 44.dp, fontSize = 14,
                                    shape = RoundedCornerShape(13.dp),
                                ) {
                                    sedangSimpan = area.id
                                    kemajuan = 0 to jumlah
                                    gagalSimpan = null
                                    scope.launch {
                                        val hasil = OfflineTiles.simpan(konteks, area) { selesai, total ->
                                            kemajuan = selesai to total
                                        }
                                        sedangSimpan = null
                                        if (hasil.tersimpan) state.tandaiAreaTersimpan(area.id)
                                        else gagalSimpan = area.id
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
