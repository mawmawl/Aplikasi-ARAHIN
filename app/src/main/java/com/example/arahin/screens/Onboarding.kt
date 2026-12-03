package com.example.arahin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.arahin.design.ArahinLockup
import com.example.arahin.design.ArahinMark
import com.example.arahin.design.BackdropHost
import com.example.arahin.design.Card
import com.example.arahin.design.ArahinTextField
import com.example.arahin.data.LocalArahinState
import com.example.arahin.design.Glass
import com.example.arahin.design.GradientBackdrop
import com.example.arahin.design.Grow
import com.example.arahin.design.HSpace
import com.example.arahin.design.HomeIndicator
import com.example.arahin.design.LocalPalette
import com.example.arahin.design.PrimaryButton
import com.example.arahin.design.SecondaryButton
import com.example.arahin.design.StatusBar
import com.example.arahin.design.Text
import com.example.arahin.design.Ts
import com.example.arahin.design.VSpace
import com.example.arahin.design.VIcon
import com.example.arahin.design.tabular

/** 01 — Splash Screen. Tap anywhere → onboarding 1. */
@Composable
fun Splash01(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    var left by remember { mutableStateOf(false) }

    /**
     * Onboarding is a first-run experience: once it has been completed the app opens straight into
     * the app itself, and a remembered session skips the login screen too.
     */
    fun go() {
        if (left || !state.booted) return
        left = true
        onNavigate(com.example.arahin.data.Auth.startRoute(state.onboardingDone, state.loggedIn))
    }
    // A splash that only waits for a tap is a dead end: advance on its own, tap still short-circuits.
    LaunchedEffect(state.booted) {
        if (!state.booted) return@LaunchedEffect
        delay(1800)
        go()
    }
    BackdropHost(backdrop = { GradientBackdrop() }) {
        Box(
            Modifier.fillMaxSize().clickableNoIndication { go() },
        ) {
            Column(Modifier.fillMaxSize()) {
                StatusBar()
                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ArahinMark(104.dp)
                        VSpace(16.dp)
                        Text("ARAHIN", Ts.display, p.ink1)
                    }
                    Text(
                        "Navigasi & mobilitas Purwokerto",
                        Ts.secondary, p.ink2,
                        Modifier.padding(top = 18.dp),
                    )
                }
                Column(
                    Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(40.dp, 3.dp).clip(RoundedCornerShape(2.dp)).background(p.divider)) {
                        Box(Modifier.size(27.dp, 3.dp).clip(RoundedCornerShape(2.dp)).background(p.green))
                    }
                    Text("Ketuk di mana saja untuk lanjut", Ts.caption, p.ink2, Modifier.padding(top = 10.dp))
                }
                HomeIndicator()
            }
        }
    }
}

/** 03 — Login. */
@Composable
fun Login03(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    val scope = rememberCoroutineScope()
    // Dialog penjelasan untuk tombol Google; lihat komentar di tombolnya.
    var googleNote by remember { mutableStateOf(false) }
    com.example.arahin.design.ScreenScaffold(backdrop = { GradientBackdrop() }) {
        // The fields scroll; the buttons stay pinned above the keyboard. A form whose submit button
        // hides behind the IME cannot be completed, which is exactly what happened before.
        Column(Modifier.fillMaxSize().imePadding()) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.padding(top = 28.dp)) {
                    ArahinLockup(markSize = 30.dp, textStyle = tabular(22, FontWeight.Bold))
                }
                Column(Modifier.padding(top = 14.dp)) {
                    Text("Selamat datang di Arahin", Ts.h1)
                    Text(
                        "Cara lebih cerdas berkendara di Purwokerto.",
                        Ts.body, p.ink2, Modifier.padding(top = 8.dp),
                    )
                }
                if (state.registerMode) {
                    Glass(Modifier.fillMaxWidth().height(54.dp)) {
                        Row(
                            Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VIcon("profile", 18.dp, p.ink2, 1.65f)
                            HSpace(12.dp)
                            ArahinTextField(
                                value = state.name,
                                onValueChange = { state.name = it },
                                modifier = Modifier.weight(1f),
                                placeholder = "Nama lengkap",
                            )
                        }
                    }
                    // The vehicle is part of the account because the fuel prediction needs it, and the
                    // demo deliberately offers one model only: a second model would need its own tank
                    // and consumption figures to stay accurate.
                    Glass(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VIcon("navigate", 18.dp, p.ink2, 1.65f)
                                HSpace(12.dp)
                                Column(Modifier.weight(1f)) {
                                    Text("Kendaraan", Ts.caption, p.ink2)
                                    Text(
                                        com.example.arahin.data.Fuel.vehicle.model,
                                        tabular(15, FontWeight.SemiBold), p.ink1,
                                    )
                                }
                                Box(
                                    Modifier.size(22.dp).clip(RoundedCornerShape(11.dp)).background(p.green),
                                    contentAlignment = Alignment.Center,
                                ) { VIcon("check", 12.dp, p.ink1) }
                            }
                            Text(
                                "Tangki 5,5 L · estimasi 45 km/L",
                                Ts.caption, p.ink2, Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
                Glass(Modifier.fillMaxWidth().height(54.dp)) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VIcon("mail", 18.dp, p.ink2, 1.65f)
                        HSpace(12.dp)
                        ArahinTextField(
                            value = state.email,
                            onValueChange = { state.email = it },
                            modifier = Modifier.weight(1f),
                            placeholder = "nama@email.com",
                        )
                    }
                }
                Glass(Modifier.fillMaxWidth().height(54.dp)) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VIcon("lock", 18.dp, p.ink2, 1.65f)
                        HSpace(12.dp)
                        ArahinTextField(
                            value = state.password,
                            onValueChange = { state.password = it },
                            modifier = Modifier.weight(1f),
                            placeholder = "Kata sandi",
                            masked = true,
                        )
                    }
                }
                if (googleNote) {
        com.example.arahin.design.InfoDialog(
            title = "Masuk dengan Google belum tersedia",
            body = "Versi ini berjalan tanpa layanan Google, jadi tidak ada akun Google yang bisa " +
                "dipakai untuk masuk. Kamu bisa lanjut sebagai tamu: semua fitur tetap bisa dicoba " +
                "dan datanya tersimpan di perangkat ini. Masuk dengan email dan kata sandi tetap " +
                "bisa dilakukan di layar ini.",
            onDismiss = { googleNote = false },
            actionLabel = "Lanjut sebagai tamu",
            onAction = {
                googleNote = false
                onNavigate("04")
            },
        )
    }
    val message = state.authError
                    ?: if (!state.credentialsValid) {
                        "Lengkapi email dan kata sandi (min. 8 karakter, ada angka)."
                    } else null
                if (message != null) {
                    Text(message, Ts.caption, p.terra)
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).height(1.dp).background(p.divider))
                    Text("atau", tabular(12), p.ink2, Modifier.padding(horizontal = 12.dp))
                    Box(Modifier.weight(1f).height(1.dp).background(p.divider))
                }
                // Masuk dengan Google belum ada (aplikasi ini tidak memakai layanan Google), jadi
                // tombolnya tidak boleh langsung membuka Beranda seolah-olah sudah masuk. Dialognya
                // menjelaskan keadaan sebenarnya dan menawarkan lanjut sebagai tamu.
                SecondaryButton("Lanjutkan dengan Google", Modifier.fillMaxWidth()) { googleNote = true }
                com.example.arahin.design.VSpace(6.dp)
            }

            // Pinned actions: always visible, with or without the keyboard.
            Column(
                Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PrimaryButton(
                    when {
                        state.authBusy -> if (state.registerMode) "Membuat akun..." else "Masuk..."
                        state.registerMode -> "Daftar"
                        else -> "Masuk"
                    },
                    Modifier.fillMaxWidth(),
                ) {
                    if (state.authBusy || !state.credentialsValid) return@PrimaryButton
                    scope.launch {
                        state.authBusy = true
                        state.authError = null
                        val error = if (state.registerMode) {
                            state.signUp(state.name, state.email, state.password, state.fuelModel)
                        } else {
                            state.signIn(state.email, state.password)
                        }
                        state.authBusy = false
                        state.authError = error
                        if (error == null) onNavigate("04")
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clickableNoIndication {
                        state.registerMode = !state.registerMode
                        state.authError = null
                    },
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        if (state.registerMode) "Sudah punya akun?" else "Belum punya akun?",
                        Ts.secondary, p.ink2,
                    )
                    HSpace(4.dp)
                    Text(
                        if (state.registerMode) "Masuk" else "Daftar sekarang",
                        tabular(13, FontWeight.SemiBold), p.metric,
                    )
                }
            }
        }
    }
}

/** Modifier helper: clickable without the ripple (the design has no material ripple anywhere). */
private fun Modifier.clickableNoIndication(onClick: () -> Unit): Modifier = this.then(
    Modifier.clickable(
        interactionSource = MutableInteractionSource(),
        indication = null,
        onClick = onClick,
    ),
)
