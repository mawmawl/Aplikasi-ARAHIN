package com.example.arahin.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.arahin.design.Badge
import com.example.arahin.design.Card
import com.example.arahin.design.ForestTile
import com.example.arahin.design.Glass
import com.example.arahin.design.Grow
import com.example.arahin.design.HSpace
import com.example.arahin.design.HomeIndicator
import com.example.arahin.design.LocalPalette
import com.example.arahin.design.PrimaryButton
import com.example.arahin.design.ScreenScaffold
import com.example.arahin.design.Text
import com.example.arahin.design.Ts
import com.example.arahin.design.VSpace
import com.example.arahin.design.VIcon
import com.example.arahin.design.GradientBackdrop
import com.example.arahin.design.dot
import com.example.arahin.design.strokePath
import com.example.arahin.design.tabular

/** Shared onboarding layout: skip, hero art (335dp), dots, headline, body, CTA. */
@Composable
private fun OnboardingScaffold(
    step: Int,
    skip: Boolean = true,
    title: String,
    body: String,
    cta: String,
    ctaTarget: String,
    onNavigate: (String) -> Unit,
    hero: @Composable () -> Unit,
) {
    val p = LocalPalette.current
    val state = com.example.arahin.data.LocalArahinState.current
    ScreenScaffold(backdrop = { GradientBackdrop() }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                if (skip) {
                    // Skipping is a decision too: the intro is marked as seen and never shown again.
                    Text(
                        "Lewati", tabular(14), p.ink2,
                        Modifier.align(Alignment.CenterEnd)
                            .clickableNoIndication {
                                state.finishOnboarding()
                                onNavigate("03")
                            },
                    )
                }
            }
            Box(Modifier.fillMaxWidth().padding(top = 12.dp).height(335.dp)) { hero() }
            Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0..2) {
                    if (i == step) {
                        Box(Modifier.size(24.dp, 8.dp).clip(RoundedCornerShape(4.dp)).background(p.pillActive))
                    } else {
                        Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(p.divider))
                    }
                }
            }
            Text(title, Ts.h1, p.ink1, Modifier.padding(top = 16.dp))
            Text(body, Ts.body, p.ink2, Modifier.padding(top = 10.dp))
            Grow()
            PrimaryButton(cta, Modifier.fillMaxWidth(), height = 52.dp) {
                // The last step ends the intro; the earlier steps just move along.
                if (ctaTarget == "03") state.finishOnboarding()
                onNavigate(ctaTarget)
            }
            VSpace(16.dp)
            HomeIndicator()
        }
    }
}

/** 02A — Onboarding 1 · Plan journey. */
@Composable
fun Onboarding02A(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    OnboardingScaffold(
        step = 0,
        title = "Rencanakan perjalananmu, dengan caramu.",
        body = "Beri tahu Arahin tujuanmu dan cara kamu ingin sampai.",
        cta = "Lanjut",
        ctaTarget = "02B",
        onNavigate = onNavigate,
    ) {
        com.example.arahin.design.Glass(Modifier.fillMaxSize(), shape = RoundedCornerShape(28.dp)) {
            com.example.arahin.design.MapArt(
                Modifier.fillMaxSize(), vbW = 350f, vbH = 335f,
                color = Color.Transparent, shape = RoundedCornerShape(28.dp),
            ) {
                strokePath("M46 250 C 65 188 195 178 226 92", p.route, 4f)
                drawCircle(p.divider, 95f, Offset(206f, 92f), style = Stroke(1.2f))
                drawCircle(p.divider, 55f, Offset(206f, 92f), style = Stroke(1.2f))
                dot(46f, 250f, 5f, p.route)
                dot(226f, 92f, 6f, p.route)
            }
            Glass(Modifier.align(Alignment.TopEnd).padding(top = 22.dp, end = 18.dp).size(176.dp, 64.dp), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text("Destination", tabular(11), p.ink2)
                    Text("Lokawisata Baturraden · 18.4 km", tabular(12, FontWeight.SemiBold), p.ink1, maxLines = 2)
                }
            }
            Box(
                Modifier.align(Alignment.Center).clip(RoundedCornerShape(14.dp)).background(p.green)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) { Text("32 min · Jl. Raya Baturraden", tabular(12, FontWeight.SemiBold), Color(0xFFFAFAF7)) }
            Glass(Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 22.dp).size(150.dp, 50.dp), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text("Current Location", tabular(11), p.ink2)
                    Text("Purwokerto", tabular(13, FontWeight.SemiBold), p.ink1)
                }
            }
        }
    }
}

/** 02B — Onboarding 2 · Temukan tempat di sepanjang jalan. */
@Composable
fun Onboarding02B(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    OnboardingScaffold(
        step = 1,
        title = "Temukan tempat di sepanjang jalan.",
        body = "Cari kafe, wisata, dan tempat berguna yang pas dengan perjalananmu.",
        cta = "Lanjut",
        ctaTarget = "02C",
        onNavigate = onNavigate,
    ) {
        com.example.arahin.design.Glass(Modifier.fillMaxSize(), shape = RoundedCornerShape(28.dp)) {
            com.example.arahin.design.MapArt(
                Modifier.fillMaxSize(), vbW = 350f, vbH = 335f,
                color = Color.Transparent, shape = RoundedCornerShape(28.dp),
            ) {
                strokePath("M30 280 L115 165 L140 85 L290 20", p.route, 4f)
                strokePath("M0 120 H350", p.road, 8f)
                dot(128f, 140f, 18f, p.terra)
                dot(128f, 140f, 6f, Color(0xFFFAFAF7))
            }
            Box(
                Modifier.align(Alignment.TopStart).padding(start = 22.dp, top = 20.dp)
                    .clip(RoundedCornerShape(15.dp)).background(p.glass)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) { Text("Along Jl. Prof. Dr. Suharso", tabular(12), p.ink1) }
            Glass(Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp, start = 22.dp, end = 22.dp).fillMaxWidth().height(152.dp), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxSize().padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Badge("Café")
                        Grow()
                        VIcon("star", 13.dp, p.gold, 1.2f)
                        HSpace(4.dp)
                        Text("4.7", tabular(12, FontWeight.SemiBold))
                    }
                    Text("Society Coffee House", tabular(16, FontWeight.SemiBold), p.ink1, Modifier.padding(top = 6.dp))
                    Text("+3 menit memutar · 1,8 km dari rute", tabular(13), p.ink2, Modifier.padding(top = 2.dp))
                    Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(1.dp).background(p.divider))
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Cocok dengan jadwal 4 jam", tabular(12), p.metric, Modifier.weight(1f))
                        Box(
                            Modifier.clip(RoundedCornerShape(10.dp)).background(p.green).padding(horizontal = 12.dp, vertical = 6.dp),
                        ) { Text("+ Titik", tabular(12, FontWeight.SemiBold), Color(0xFFFAFAF7)) }
                    }
                }
            }
        }
    }
}

/** 02C — Onboarding 3 · Let Arahin guide you there. */
@Composable
fun Onboarding02C(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    OnboardingScaffold(
        step = 2,
        skip = false,
        title = "Biar Arahin antar kamu ke sana.",
        body = "Dari rencana sampai navigasi, semua perjalanan di satu tempat.",
        cta = "Get Started",
        ctaTarget = "03",
        onNavigate = onNavigate,
    ) {
        com.example.arahin.design.Glass(Modifier.fillMaxSize(), shape = RoundedCornerShape(28.dp)) {
            Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp).clip(RoundedCornerShape(7.dp)).background(p.green))
                    HSpace(14.dp)
                    Card(Modifier.weight(1f).height(58.dp)) {
                        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 9.dp)) {
                            Text("Awal", tabular(11), p.ink2)
                            Text("Stasiun Purwokerto", tabular(14, FontWeight.SemiBold))
                        }
                    }
                }
                Row(Modifier.padding(start = 6.dp)) {
                    Box(Modifier.size(2.dp, 26.dp).background(p.green))
                    HSpace(18.dp)
                    Text("10 menit · 2,9 km", tabular(11, FontWeight.SemiBold), p.metric, Modifier.align(Alignment.CenterVertically))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(RoundedCornerShape(6.dp)).background(Color.Transparent))
                    HSpace(14.dp)
                    Card(Modifier.weight(1f).height(58.dp)) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Titik 1 · Café", tabular(11, FontWeight.SemiBold), p.metric)
                                Text("Quattro Cafe Purwokerto", tabular(14, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                            }
                            Text("45 min", tabular(11), p.ink2)
                        }
                    }
                }
                Row(Modifier.padding(start = 6.dp)) {
                    Box(Modifier.size(2.dp, 26.dp).background(p.green))
                    HSpace(18.dp)
                    Text("28 menit · 16,5 km", tabular(11, FontWeight.SemiBold), p.metric, Modifier.align(Alignment.CenterVertically))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp).clip(RoundedCornerShape(7.dp)).background(p.green))
                    HSpace(14.dp)
                    ForestTile(Modifier.weight(1f).height(62.dp), shape = RoundedCornerShape(16.dp)) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Arrival · Wisata", tabular(11, FontWeight.SemiBold), Color(0xFFE5EBDD))
                                Text("Kebun Raya Baturraden", tabular(14, FontWeight.SemiBold), Color(0xFFFAFAF7), maxLines = 1, softWrap = false)
                            }
                            Text("ETA 14:40", tabular(11, FontWeight.SemiBold), Color(0xFFE5EBDD))
                        }
                    }
                }
            }
        }
    }
}
/** Modifier helper: clickable without the ripple (the design has no material ripple anywhere). */
private fun Modifier.clickableNoIndication(onClick: () -> Unit): Modifier = this.then(
    Modifier.clickable(
        interactionSource = androidx.compose.foundation.interaction.MutableInteractionSource(),
        indication = null,
        onClick = onClick,
    ),
)
