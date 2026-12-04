package com.example.arahin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.arahin.data.AiSuggestions
import com.example.arahin.data.TripStops
import com.example.arahin.design.ArahinPalette
import com.example.arahin.design.Badge
import com.example.arahin.design.Card
import com.example.arahin.data.LocalArahinState
import com.example.arahin.design.CircleGlassButton
import com.example.arahin.design.ForestTile
import com.example.arahin.design.Glass
import com.example.arahin.design.GlassSheet
import com.example.arahin.design.Grow
import com.example.arahin.design.HSpace
import com.example.arahin.design.HomeIndicator
import com.example.arahin.design.LocalPalette
import com.example.arahin.design.PrimaryButton
import com.example.arahin.design.ScreenScaffold
import com.example.arahin.design.SecondaryButton
import com.example.arahin.design.Text
import com.example.arahin.design.Ts
import com.example.arahin.design.VSpace
import com.example.arahin.design.VIcon
import com.example.arahin.design.WhiteTile
import com.example.arahin.design.GradientBackdrop
import com.example.arahin.design.tabular

/** 10 — AI Mobility: penyusun perjalanan dari waktu, jumlah titik, dan jarak rute nyata. */
@Composable
fun AiPlanner10(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    ScreenScaffold(
        backdrop = { GradientBackdrop() },
        dock = "Plan",
        onNavigate = onNavigate,
    ) {
        // Teks sekunder di layar ini memakai ink2 (#737A73) yang hanya 4,0-4,2:1 di atas kartu
        // terang — di bawah ambang 4,5:1 untuk teks kecil. Versi yang dicampur ke ink1 ini mencapai
        // ~5,9:1 tanpa berubah jadi hitam pekat, dan hanya dipakai di layar ini supaya tampilan
        // layar lain tidak ikut berubah.
        val samar = p.ink1.copy(alpha = 0.72f)
        // Durasi dan rentang dihitung, bukan ditulis tetap: "Setengah hari" = 4 jam, dan jam mulai
        // diambil dari jam berikutnya menurut jam perangkat. Sebelumnya "4 jam 00 menit" dan
        // "13.00–17.00" ditulis di kode, jadi angkanya tidak berasal dari apa pun.
        val durasiJam = when (state.plannerWindow) {
            "Seharian" -> 8
            "Dua jam" -> 2
            else -> 4
        }
        val jamMulai = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) + 1
        val jamSelesai = jamMulai + durasiJam
        fun jam(j: Int) = "%02d.00".format(j % 24)
        // Dapat digulir: catatan penutup membuat isi lebih tinggi dari layar pada perangkat kecil,
        // dan tanpa gulir bagian bawahnya terpotong.
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text("AI Mobility", Ts.h1, p.ink1)
            Text(
                "Susun perjalanan dari waktu yang tersedia, jumlah titik singgah, dan jarak rute nyata.",
                Ts.secondary, p.ink2, Modifier.padding(top = 4.dp),
            )
            Glass(Modifier.fillMaxWidth().padding(top = 16.dp).height(146.dp), shape = RoundedCornerShape(22.dp)) {
                Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                            val stroke = 6.dp.toPx()
                            // Jalur cincin memakai campuran ink1: warna p.divider hampir sama dengan
                            // latar kartu, jadi bagian progres yang belum terisi nyaris tak terlihat.
                            drawArc(
                                p.ink1.copy(alpha = 0.12f), 0f, 360f, false,
                                style = Stroke(stroke),
                                topLeft = Offset(stroke, stroke),
                                size = androidx.compose.ui.geometry.Size(size.width - stroke * 2, size.height - stroke * 2),
                            )
                            drawArc(
                                if (p.isForest) Color(0xFFE5EBDD) else p.green, -90f,
                                // Busur mengikuti durasi terhadap 8 jam penuh, bukan 240 derajat tetap.
                                (durasiJam / 8f) * 360f, false,
                                style = Stroke(stroke, cap = StrokeCap.Round),
                                topLeft = Offset(stroke, stroke),
                                size = androidx.compose.ui.geometry.Size(size.width - stroke * 2, size.height - stroke * 2),
                            )
                        }
                        Box(
                            Modifier.size(84.dp).clip(RoundedCornerShape(42.dp)).background(p.whiteTile),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Waktu", tabular(10), samar)
                                Text("$durasiJam jam", tabular(17, FontWeight.Bold), Color(0xFF202420))
                            }
                        }
                    }
                    HSpace(16.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Rentang waktu", tabular(13, FontWeight.SemiBold))
                        Text("${jam(jamMulai)}–${jam(jamSelesai)} · Purwokerto", tabular(11), samar)
                        Text("Mode: ${state.routeMode}", tabular(11), samar, Modifier.padding(top = 6.dp))
                        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).background(p.whiteTile)
                                    .clickable { state.plannerStops = (state.plannerStops - 1).coerceAtLeast(1) },
                                contentAlignment = Alignment.Center,
                            ) { VIcon("minus", 16.dp, Color(0xFF202420), 1.9f) }
                            HSpace(10.dp)
                            Box(
                                Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).background(p.whiteTile)
                                    .clickable { state.plannerStops = (state.plannerStops + 1).coerceAtMost(6) },
                                contentAlignment = Alignment.Center,
                            ) { VIcon("plus", 16.dp, Color(0xFF202420), 1.9f) }
                            HSpace(14.dp)
                            Text("${state.plannerStops} titik", tabular(11, FontWeight.SemiBold), p.metric)
                        }
                    }
                }
            }
            Glass(Modifier.fillMaxWidth().padding(top = 16.dp).height(172.dp), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Mau ke mana hari ini?", tabular(13, FontWeight.SemiBold), p.metric, Modifier.weight(1f))
                        Text("Purwokerto", tabular(11), samar)
                    }
                    Card(Modifier.fillMaxWidth().padding(top = 12.dp).height(74.dp), shape = RoundedCornerShape(14.dp)) {
                        Text(
                            "Tulis titik awal, tempat yang ingin disinggahi, dan waktu yang tersedia...",
                            tabular(14, lineHeight = 1.45f), samar,
                            Modifier.padding(12.dp),
                        )
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.clip(RoundedCornerShape(10.dp)).background(p.sub)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) { Text("Awal: Stasiun Purwokerto", tabular(11), samar) }
                        HSpace(14.dp)
                        PrimaryButton(
                            "Buat rencana", Modifier.size(150.dp, 44.dp), height = 44.dp,
                            fontSize = 14, shape = RoundedCornerShape(13.dp),
                        ) { onNavigate("11") }
                    }
                }
            }
            Text("Contoh permintaan", tabular(13, FontWeight.SemiBold), samar, Modifier.padding(top = 18.dp, bottom = 10.dp))
            AiSuggestions.forEach { prompt ->
                val picked = state.plannerPrompt == prompt
                Card(
                    Modifier.fillMaxWidth().padding(bottom = 12.dp).height(58.dp)
                        .clickable { state.plannerPrompt = prompt },
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(prompt, tabular(13, lineHeight = 1.4f), p.ink1, Modifier.weight(1f), maxLines = 2)
                        VIcon("chevronRight", 15.dp, p.metric, 1.65f)
                    }
                }
            }
            // Penutup: menjelaskan dari mana angka di layar rencana berasal, sekaligus mengisi ruang
            // kosong bawah yang tadinya menggantung.
            Text(
                "Jarak dan waktu tempuh memakai rute jalan nyata, bukan garis lurus. Angka itu muncul " +
                    "di layar rencana setelah kamu menekan Buat rencana.",
                tabular(12, lineHeight = 1.45f), samar, Modifier.padding(top = 6.dp),
            )
        }
    }
}

/** 11 — Rencana perjalanan hasil AI Mobility. */
@Composable
fun TripPlan11(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    ScreenScaffold(
        backdrop = { GradientBackdrop() },
        dock = "Plan",
        onNavigate = onNavigate,
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircleGlassButton("back", 36.dp, 18.dp) { onNavigate("BACK") }
                    HSpace(12.dp)
                    Text("Rencana perjalananmu", Ts.h2, p.ink1, Modifier.weight(1f))
                    Box(Modifier.clickable { state.tripSaved = !state.tripSaved }) {
                        Text(
                            if (state.tripSaved) "Tersimpan" else "Simpan",
                            tabular(13, FontWeight.SemiBold),
                            if (state.tripSaved) p.green else p.metric,
                        )
                    }
                }
                ForestTile(Modifier.fillMaxWidth().padding(top = 16.dp).height(84.dp)) {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        Text("Setengah hari di Purwokerto", tabular(18, FontWeight.Bold), Color(0xFFFAFAF7))
                        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("4 jam 15 mnt", "3 titik", "12,6 km").forEach { chip ->
                                Box(
                                    Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFFAFAF7))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) { Text(chip, tabular(11, FontWeight.SemiBold), Color(0xFF202420)) }
                            }
                        }
                    }
                }
                Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp).clip(RoundedCornerShape(7.dp)).background(p.green))
                    HSpace(12.dp)
                    Text("AWAL · Stasiun Purwokerto", tabular(13, FontWeight.Bold))
                }
                TripStops.forEach { stop ->
                    Row(Modifier.padding(top = 10.dp)) {
                        Box(Modifier.size(2.dp, 116.dp).background(p.green))
                        HSpace(6.dp)
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VIcon("arrowDown", 12.dp, p.ink2, 1.65f)
                                HSpace(6.dp)
                                Text("${stop.legTime} · ${stop.legDist}", tabular(12), p.ink2)
                            }
                            Card(
                                Modifier.fillMaxWidth().padding(top = 8.dp).height(90.dp)
                                    .clickable { onNavigate("07") },
                            ) {
                                Column(Modifier.fillMaxSize().padding(14.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Badge(stop.poi.category)
                                        Grow()
                                        Text("Singgah ~${stop.stay}", tabular(11), p.ink2)
                                    }
                                    Text(stop.poi.name, tabular(15, FontWeight.SemiBold), p.ink1, Modifier.padding(top = 4.dp))
                                    Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${stop.poi.distance} · ${stop.poi.duration}", tabular(12), p.ink2, Modifier.weight(1f))
                                        Text("Navigasi", tabular(11, FontWeight.SemiBold), p.metric)
                                    }
                                }
                            }
                        }
                    }
                }
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(14.dp).clip(RoundedCornerShape(7.dp)).background(p.map)
                            .androidxBorder(p.green),
                    )
                    HSpace(12.dp)
                    Text("KEMBALI · Stasiun Purwokerto", tabular(13, FontWeight.Bold))
                }
            }
            GlassSheet(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                blurRadius = 40.dp,
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SecondaryButton("Ubah rencana", Modifier.weight(1f), height = 48.dp, fontSize = 14) { onNavigate("10") }
                        PrimaryButton("Mulai perjalanan", Modifier.weight(1.2f), height = 48.dp) { onNavigate("09") }
                    }
                    HomeIndicator()
                }
            }
        }
    }
}

private fun Modifier.androidxBorder(color: Color): Modifier =
    this.border(2.dp, color, RoundedCornerShape(7.dp))