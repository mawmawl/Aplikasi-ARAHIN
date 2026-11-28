package com.example.arahin.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.arahin.design.Glass
import com.example.arahin.design.Grow
import com.example.arahin.design.HomeIndicator
import com.example.arahin.design.LocalPalette
import com.example.arahin.design.PrimaryButton
import com.example.arahin.design.ScreenScaffold
import com.example.arahin.design.Text
import com.example.arahin.design.Ts
import com.example.arahin.design.VIcon
import com.example.arahin.design.GradientBackdrop

/** Shared shape of 18A / 18B / 18C — a 72dp glass circle, heading, body, one CTA. */
@Composable
private fun EmptyState(
    icon: String,
    title: String,
    body: String,
    cta: String,
    target: String,
    onNavigate: (String) -> Unit,
) {
    val p = LocalPalette.current
    ScreenScaffold(backdrop = { GradientBackdrop() }) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Glass(Modifier.size(72.dp), shape = RoundedCornerShape(36.dp)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    VIcon(icon, 28.dp, p.metric, 1.6f)
                }
            }
            Grow()
            Text(title, Ts.h2, p.ink1, Modifier.padding(top = 20.dp), textAlign = TextAlign.Center)
            Text(body, Ts.body, p.ink2, Modifier.padding(top = 8.dp), textAlign = TextAlign.Center)
            PrimaryButton(cta, Modifier.padding(top = 24.dp), height = 50.dp) { onNavigate(target) }
            Grow()
        }
    }
}

/** 18A — Offline State (No Internet). */
@Composable
fun OfflineState18A(onNavigate: (String) -> Unit) = EmptyState(
    icon = "cloudOff",
    title = "Kamu sedang offline",
    body = "Peta yang sudah diunduh masih bisa dipakai.",
    cta = "Buka peta offline",
    target = "13",
    onNavigate = onNavigate,
)

/** 18B — Empty State (No Favorites). */
@Composable
fun EmptyFavorites18B(onNavigate: (String) -> Unit) = EmptyState(
    icon = "bookmark",
    title = "Belum ada tempat tersimpan",
    body = "Simpan tempat yang ingin dikunjungi atau dimasukkan ke perjalanan berikutnya.",
    cta = "Jelajahi tempat",
    target = "05",
    onNavigate = onNavigate,
)

/** 18C — Empty State (No Trip Plan). */
@Composable
fun EmptyTripPlan18C(onNavigate: (String) -> Unit) = EmptyState(
    icon = "route",
    title = "Belum ada rencana perjalanan",
    body = "Biar Arahin bantu susun perjalanan berikutnya.",
    cta = "Rencanakan dengan AI",
    target = "10",
    onNavigate = onNavigate,
)

@Composable
internal fun HomeBarOnly() = HomeIndicator()
