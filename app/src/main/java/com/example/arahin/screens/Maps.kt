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
import com.example.arahin.data.OfflineAreas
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
                onMarkerClick = { id -> state.selectedPoi = id },
            )
        },
        dock = "Map",
        onNavigate = onNavigate,
    ) {
        Box(Modifier.fillMaxSize()) {
            // dragging is handled by the map itself (see OsmMap.onPan)
            if (state.locating) {
                Box(
                    Modifier.align(Alignment.Center).size(20.dp)
                        .clip(RoundedCornerShape(10.dp)).background(Color(0x332F6BFF)),
                )
                Box(
                    Modifier.align(Alignment.Center).size(12.dp)
                        .clip(RoundedCornerShape(6.dp)).background(Color(0xFF2F6BFF))
                        .border(2.dp, Color.White, RoundedCornerShape(6.dp)),
                )
            }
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
                                        state.selectedPoi = null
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
    ScreenScaffold(backdrop = { GradientBackdrop() }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CircleGlassButton("back", 36.dp, 18.dp) { onNavigate("12") }
                Grow()
                Box(
                    Modifier.clip(RoundedCornerShape(13.dp)).background(p.badge)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) { Text("Siap offline", tabular(12, FontWeight.SemiBold), p.badgeInk) }
            }
            Text("Peta offline", Ts.h1, p.ink1, Modifier.padding(top = 14.dp))
            Text(
                "Simpan informasi peta penting saat koneksi terbatas.",
                Ts.secondary, p.ink2, Modifier.padding(top = 4.dp),
            )
            Text("Peta tersimpan", tabular(16, FontWeight.SemiBold), p.ink1, Modifier.padding(top = 18.dp, bottom = 10.dp))
            ForestTile(Modifier.fillMaxWidth().height(134.dp)) {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text("Purwokerto & Banyumas", tabular(16, FontWeight.SemiBold), Color(0xFFFAFAF7))
                            Text("Banyumas · tersedia offline", tabular(13), Color(0xFFE5EBDD))
                        }
                        Box(
                            Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFFAFAF7))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) { Text("Tersedia offline", tabular(11, FontWeight.SemiBold), Color(0xFF294936)) }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            Modifier.weight(1f).height(38.dp).clickable { onNavigate("12") }
                                .clip(RoundedCornerShape(12.dp)).background(Color(0xFFFAFAF7)),
                            contentAlignment = Alignment.Center,
                        ) { Text("Buka", tabular(13, FontWeight.SemiBold), Color(0xFF294936)) }
                        Box(
                            Modifier.weight(1f).height(38.dp).clickable { state.offlineDownloaded = false }
                                .clip(RoundedCornerShape(12.dp)).background(Color(0x29FAFAF7)),
                            contentAlignment = Alignment.Center,
                        ) { Text("Hapus", tabular(13, FontWeight.SemiBold), Color(0xFFFAFAF7)) }
                    }
                    if (!state.offlineDownloaded) {
                        Text(
                            "Dihapus — unduh lagi dari Area tersedia",
                            tabular(11), Color(0xFFE5EBDD), Modifier.padding(top = 8.dp),
                        )
                    }
                    if (false) {
                    }
                }
            }
            Text("Area tersedia", tabular(16, FontWeight.SemiBold), p.ink1, Modifier.padding(top = 18.dp, bottom = 10.dp))
            OfflineAreas.forEach { area ->
                var progress by remember { mutableStateOf(area.progress?.toFloat()) }
                LaunchedEffect(progress) {
                    val current = progress ?: return@LaunchedEffect
                    if (current >= 100f) return@LaunchedEffect
                    var value = current
                    while (value < 100f) {
                        delay(60)
                        value = (value + 5f).coerceAtMost(100f)
                        progress = value
                    }
                }
                Card(Modifier.fillMaxWidth().padding(bottom = 12.dp).height(118.dp)) {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        Text(area.name, tabular(15, FontWeight.SemiBold), p.ink1, maxLines = 1, softWrap = false)
                        Text(area.meta, tabular(12), p.ink2, Modifier.padding(top = 2.dp), maxLines = 2)
                        Grow()
                        if (progress != null) {
                            Column {
                                Row(Modifier.fillMaxWidth()) {
                                    Text("Mengunduh paket offline...", tabular(12, FontWeight.SemiBold), p.metric, Modifier.weight(1f))
                                    Text("${progress!!.toInt()}%", tabular(12, FontWeight.SemiBold), p.metric)
                                }
                                Box(
                                    Modifier.fillMaxWidth().padding(top = 0.dp).height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)).background(p.divider),
                                ) {
                                    Box(Modifier.fillMaxWidth(progress!! / 100f).height(6.dp).background(p.green))
                                }
                            }
                        } else {
                            PrimaryButton(
                                "Unduh peta", Modifier.fillMaxWidth(), height = 32.dp, fontSize = 13,
                                shape = RoundedCornerShape(12.dp),
                            ) { progress = 0f }
                        }
                    }
                }
            }
        }
    }
}