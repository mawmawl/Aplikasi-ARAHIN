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

/** 10 — Perencana Perjalanan AI. */
@Composable
fun AiPlanner10(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    ScreenScaffold(
        backdrop = { GradientBackdrop() },
        dock = "Plan",
        onNavigate = onNavigate,
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Text("Perencana Perjalanan AI", Ts.h1)
            Text("Beri tahu Arahin bagaimana kamu ingin bepergian.", Ts.secondary, p.ink2, Modifier.padding(top = 4.dp))
            Glass(Modifier.fillMaxWidth().padding(top = 16.dp).height(146.dp), shape = RoundedCornerShape(22.dp)) {
                Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                            val stroke = 6.dp.toPx()
                            drawArc(
                                p.divider, 0f, 360f, false,
                                style = Stroke(stroke),
                                topLeft = Offset(stroke, stroke),
                                size = androidx.compose.ui.geometry.Size(size.width - stroke * 2, size.height - stroke * 2),
                            )
                            drawArc(
                                if (p.isForest) Color(0xFFE5EBDD) else p.green, -90f, 240f, false,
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
                                Text("Waktu", tabular(10), Color(0xFF737A73))
                                Text("4 jam 00 menit", tabular(17, FontWeight.Bold), Color(0xFF202420))
                            }
                        }
                    }
                    HSpace(16.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Rentang waktu", tabular(13, FontWeight.SemiBold))
                        Text("13.00–17.00 · Purwokerto", tabular(11), p.ink2)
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
                        Text("Purwokerto", tabular(11), p.ink2)
                    }
                    Card(Modifier.fillMaxWidth().padding(top = 12.dp).height(74.dp), shape = RoundedCornerShape(14.dp)) {
                        Text(
                            "Tulis titik awal, tempat yang ingin disinggahi, dan waktu yang tersedia...",
                            tabular(14, lineHeight = 1.45f), p.ink2,
                            Modifier.padding(12.dp),
                        )
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.clip(RoundedCornerShape(10.dp)).background(p.sub)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) { Text("Awal: Stasiun Purwokerto", tabular(11), p.ink2) }
                        Grow()
                        PrimaryButton("Buat rencana", Modifier.size(140.dp, 34.dp), height = 34.dp, fontSize = 13, shape = RoundedCornerShape(12.dp)) { onNavigate("11") }
                    }
                }
            }
            Text("Contoh permintaan", tabular(13, FontWeight.SemiBold), p.ink2, Modifier.padding(top = 16.dp, bottom = 10.dp))
            AiSuggestions.forEach { prompt ->
                val picked = state.plannerPrompt == prompt
                Card(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp).height(52.dp)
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
        }
    }
}

/** 11 — AI Generated Trip Plan. */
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