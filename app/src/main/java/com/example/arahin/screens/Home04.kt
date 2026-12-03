package com.example.arahin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.arahin.design.Badge
import com.example.arahin.design.BottomDock
import com.example.arahin.design.Card
import com.example.arahin.design.CircleGlassButton
import com.example.arahin.design.DividerLine
import com.example.arahin.design.EarthTile
import com.example.arahin.design.ForestTile
import com.example.arahin.design.Glass
import com.example.arahin.design.GlassSheet
import com.example.arahin.design.Grow
import com.example.arahin.design.HRow
import com.example.arahin.design.HSpace
import com.example.arahin.design.Ico
import com.example.arahin.design.LocalPalette
import com.example.arahin.data.LocalArahinState
import com.example.arahin.design.PillChip
import com.example.arahin.design.ScreenScaffold
import com.example.arahin.design.StatusBar
import com.example.arahin.design.Text
import com.example.arahin.design.Ts
import com.example.arahin.design.VSpace
import com.example.arahin.design.WhiteTile
import com.example.arahin.design.tabular

/**
 * Isian chip/kotak kecil di atas tile berwarna: gradasi lembut, bukan kotak warna datar. Kotak datar
 * dengan alpha tetap terlihat sebagai "siluet" di atas gradasi tile induknya.
 */
private fun chipBlush(base: Color, kuat: Float, lemah: Float): Brush =
    Brush.linearGradient(listOf(base.copy(alpha = kuat), base.copy(alpha = lemah)))

/** Gradasi tipis untuk chip warna pekat: warna dasar -> versi lebih terang, arah diagonal. */
private fun chipTone(base: Color, terang: Float = 0.22f): Brush =
    Brush.linearGradient(
        listOf(
            base,
            Color(
                red = base.red + (1f - base.red) * terang,
                green = base.green + (1f - base.green) * terang,
                blue = base.blue + (1f - base.blue) * terang,
                alpha = base.alpha,
            ),
        ),
    )

/** 04 — Home (Spatial Bento Hub). */
@Composable
fun Home04(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    var menuTerbuka by remember { mutableStateOf(false) }
    ScreenScaffold(
        backdrop = { com.example.arahin.design.GradientBackdrop() },
        dock = "Home",
        onNavigate = onNavigate,
    ) {
        Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // top bar
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                CircleGlassButton("menu", 40.dp, 18.dp) { menuTerbuka = true }
                Grow()
                HSpace(10.dp)
                Box {
                    CircleGlassButton("bell", 40.dp, 18.dp) { onNavigate("13") }
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp)
                            .size(6.dp).clip(RoundedCornerShape(3.dp)).background(p.terra),
                    )
                }
                HSpace(10.dp)
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFEFF4EA), Color(0xFFD9E5D2)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("RP", tabular(13, FontWeight.Bold), Color(0xFF294936))
                }
            }

            // greeting + search + corridor pills
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                    Text(
                        when {
                            hour < 11 -> "Selamat pagi"
                            hour < 15 -> "Selamat siang"
                            hour < 19 -> "Selamat sore"
                            else -> "Selamat malam"
                        },
                        Ts.secondary, p.ink2,
                    )
                    Text("Mau ke mana?", Ts.h1)
                }
                Glass(
                    Modifier.fillMaxWidth().height(58.dp).clickable { onNavigate("06") },
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        com.example.arahin.design.VIcon("search", 20.dp, p.metric, 1.7f)
                        HSpace(14.dp)
                        Text("Cari tujuan", Ts.body, p.ink2, Modifier.weight(1f))
                        Box(
                            Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(chipTone(p.badge)),
                            contentAlignment = Alignment.Center,
                        ) {
                            com.example.arahin.design.VIcon("pin", 18.dp, p.badgeInk, 1.5f)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Glass(
                        Modifier.size(36.dp)
                            .semantics { contentDescription = "Susun rencana perjalanan" }
                            .clickable { onNavigate("10") },
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            com.example.arahin.design.VIcon("plus", 18.dp, p.ink1)
                        }
                    }
                    listOf("Semua", "Purwokerto", "Baturraden").forEach { corridor ->
                        PillChip(
                            corridor,
                            active = state.corridor == corridor,
                            onClick = { state.corridor = corridor },
                        )
                    }
                }
            }

            // bento 1 — route quick resume
            Glass(Modifier.fillMaxWidth().height(84.dp)) {
                Row(
                    Modifier.fillMaxSize().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(p.green),
                        contentAlignment = Alignment.Center,
                    ) { com.example.arahin.design.VIcon("route", 18.dp, p.onPrimary, 1.75f) }
                    HSpace(14.dp)
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Purwokerto → Baturraden", tabular(14, FontWeight.SemiBold), p.ink1, Modifier.weight(1f), maxLines = 1)
                            HSpace(8.dp)
                            Text("18,4 km", tabular(11, FontWeight.SemiBold), p.metric)
                        }
                        VSpace(2.dp)
                        Text("Jl. Raya Baturraden · 32 menit", tabular(12), p.ink2)
                        VSpace(8.dp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(p.divider)) {
                                Box(Modifier.width(80.dp).height(3.dp).background(p.green))
                            }
                            HSpace(8.dp)
                            Text("32m", tabular(10), p.ink2)
                        }
                    }
                    HSpace(8.dp)
                    CircleGlassButton("navigate", 36.dp, 17.dp) { onNavigate("09") }
                }
            }

            // fuel prediction (the teacher's case): state the gauge, compare the trip
            Card(Modifier.fillMaxWidth().clickable { onNavigate("19") }) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(34.dp).clip(RoundedCornerShape(17.dp)).background(chipTone(p.badge)),
                        contentAlignment = Alignment.Center,
                    ) { com.example.arahin.design.VIcon("route", 17.dp, p.badgeInk) }
                    HSpace(12.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Prediksi bahan bakar", tabular(14, FontWeight.SemiBold), p.ink1)
                        Text(
                            // Nama tujuan mengikuti pilihan pengguna; tidak ada daftar bawaan.
                            when (state.fuelPicks.size) {
                                0 -> "Belum ada tujuan — ketuk untuk memilih"
                                1 -> "Sisa bensin untuk ${state.fuelDestinations().firstOrNull()?.shortName.orEmpty()}"
                                else -> "Sisa bensin untuk ${state.fuelPicks.size} tujuan pilihanmu"
                            },
                            tabular(10), p.ink2, Modifier.padding(top = 2.dp),
                        )
                    }
                    Text(
                        "${state.fuelBars}/${com.example.arahin.data.Fuel.vehicle.gaugeSegments}",
                        tabular(14, FontWeight.Bold),
                        if (state.fuelBars <= 1) p.terra else p.metric,
                    )
                }
            }
            VSpace(12.dp)

            // bento 2 — AI planner + GPS tile
            Row(Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ForestTile(Modifier.weight(1f).fillMaxSize()) {
                    Column(Modifier.fillMaxSize().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.clip(RoundedCornerShape(7.dp))
                                    .background(chipBlush(Color(0xFFFAFAF7), 0.30f, 0.04f))
                                    .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(7.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) { Text("PERENCANA AI", tabular(10, FontWeight.SemiBold), Color(0xFFE5EBDD)) }
                            Grow()
                            com.example.arahin.design.VIcon("arrowRight", 15.dp, Color(0xFFE5EBDD))
                        }
                        Grow()
                        Text("Susun perjalanan dengan Arahin", tabular(16, FontWeight.Bold, 1.28f), Color(0xFFFAFAF7))
                        VSpace(4.dp)
                        Text("Rute multi-titik & anggaran waktu", tabular(11), Color(0xFFE5EBDD))
                    }
                }
                WhiteTile(Modifier.weight(1f).fillMaxSize()) {
                    Column(Modifier.fillMaxSize().padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f)) {
                                Text("Lokasimu", tabular(12), Color(0xFF737A73))
                                Text("Purwokerto", tabular(19, FontWeight.Bold), Color(0xFF202420))
                            }
                            Box(Modifier.padding(top = 6.dp).size(10.dp).clip(RoundedCornerShape(5.dp)).background(p.green))
                        }
                        Grow()
                        Text("Banyumas · 32 menit", tabular(11), Color(0xFF737A73))
                        VSpace(6.dp)
                        Row(
                            Modifier.clickable { state.gpsOn = !state.gpsOn },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (state.gpsOn) "GPS On" else "GPS Off",
                                tabular(12, FontWeight.SemiBold), Color(0xFF202420), Modifier.weight(1f),
                            )
                            Box(
                                Modifier.size(44.dp, 24.dp).clip(RoundedCornerShape(12.dp))
                                    .background(if (state.gpsOn) p.terra else Color(0xFFD8CBB5)),
                            ) {
                                Box(
                                    Modifier.align(if (state.gpsOn) Alignment.CenterEnd else Alignment.CenterStart)
                                        .padding(horizontal = 2.dp)
                                        .size(20.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFFAFAF7)),
                                )
                            }
                        }
                    }
                }
            }

            // bento 3 — offline tile + arc gauge
            Row(Modifier.fillMaxWidth().height(126.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EarthTile(Modifier.weight(1f).fillMaxSize().clickable { onNavigate("13") }) {
                    Column(Modifier.fillMaxSize().padding(14.dp)) {
                        Box(
                            Modifier.size(32.dp).clip(RoundedCornerShape(16.dp))
                                .background(chipBlush(Color(0xFFFAFAF7), 0.44f, 0.06f))
                                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) { com.example.arahin.design.VIcon("offline", 18.dp, p.ink1) }
                        Grow()
                        Text("Peta offline", tabular(15, FontWeight.Bold))
                        Text("Banyumas · siap offline", tabular(12), p.ink2)
                    }
                }
                Glass(Modifier.weight(1f).fillMaxSize().clickable { onNavigate("08") }) {
                    Column(
                        Modifier.fillMaxSize().padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                val stroke = 5.dp.toPx()
                                drawArc(
                                    color = p.divider, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(stroke),
                                    topLeft = androidx.compose.ui.geometry.Offset(stroke, stroke),
                                    size = androidx.compose.ui.geometry.Size(
                                        size.width - stroke * 2, size.height - stroke * 2,
                                    ),
                                )
                                drawArc(
                                    color = p.green, startAngle = -90f, sweepAngle = 250f, useCenter = false,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                                        stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                    ),
                                    topLeft = androidx.compose.ui.geometry.Offset(stroke, stroke),
                                    size = androidx.compose.ui.geometry.Size(
                                        size.width - stroke * 2, size.height - stroke * 2,
                                    ),
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("18.4", tabular(14, FontWeight.Bold))
                                Text("km", tabular(10), p.ink2)
                            }
                        }
                        Grow()
                        Text("Rute berikutnya", tabular(12, FontWeight.SemiBold))
                        Text("Baturraden · 32 menit", tabular(10), p.ink2)
                    }
                }
            }

            // quick actions
            Row(Modifier.fillMaxWidth().height(72.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    Triple("navigate", "Navigasi", "08"),
                    Triple("route", "Susun rencana", "10"),
                    Triple("compass", "Jelajah", "05"),
                    Triple("offline", "Offline", "13"),
                ).forEach { (icon, label, target) ->
                    Glass(
                        Modifier.weight(1f).fillMaxSize()
                            .semantics { contentDescription = label }
                            .clickable { onNavigate(target) },
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Column(
                            Modifier.fillMaxSize().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            com.example.arahin.design.VIcon(icon, 18.dp, p.metric)
                            Text(label, tabular(11, FontWeight.SemiBold))
                        }
                    }
                }
            }
        }

            if (menuTerbuka) {
                com.example.arahin.design.MenuSheet(
                    rows = listOf(
                        com.example.arahin.design.MenuRow(
                            "bookmark", "Favorit", "Tempat yang kamu simpan", "14",
                        ),
                        com.example.arahin.design.MenuRow(
                            "clock", "Riwayat Perjalanan", "Perjalanan yang sudah selesai", "16",
                        ),
                        com.example.arahin.design.MenuRow(
                            "route", "Prediksi Bahan Bakar", "Sisa bensin untuk tujuan pilihan", "19",
                        ),
                        com.example.arahin.design.MenuRow(
                            "layers", "Pengaturan", "Profil, kendaraan, preferensi", "17",
                        ),
                    ),
                    onPick = { tujuan -> onNavigate(tujuan) },
                    onDismiss = { menuTerbuka = false },
                )
            }
        }
    }
}
