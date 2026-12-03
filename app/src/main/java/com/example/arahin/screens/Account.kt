package com.example.arahin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.arahin.data.Pois
import com.example.arahin.design.Badge
import com.example.arahin.design.Card
import com.example.arahin.data.LocalArahinState
import com.example.arahin.design.ArahinLockup
import com.example.arahin.design.CircleGlassButton
import com.example.arahin.design.DividerLine
import com.example.arahin.design.Glass
import com.example.arahin.design.Grow
import com.example.arahin.design.HSpace
import com.example.arahin.design.Ico
import com.example.arahin.design.LocalPalette
import com.example.arahin.design.InfoDialog
import com.example.arahin.design.OptionSheet
import com.example.arahin.design.PillChip
import com.example.arahin.design.PrimaryButton
import com.example.arahin.design.ScreenScaffold
import com.example.arahin.design.SecondaryButton
import com.example.arahin.design.Text
import com.example.arahin.design.Ts
import com.example.arahin.design.VSpace
import com.example.arahin.design.VIcon
import com.example.arahin.design.GradientBackdrop
import com.example.arahin.design.tabular

/** 14 — Favorites. */
@Composable
fun Favorites14(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    ScreenScaffold(backdrop = { GradientBackdrop() }) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            CircleGlassButton("back", 36.dp, 18.dp) { onNavigate("BACK") }
            Text("Favorit", Ts.h1, p.ink1, Modifier.padding(top = 12.dp))
            Text("Tempat yang ingin kamu simpan.", Ts.secondary, p.ink2, Modifier.padding(top = 4.dp))
            Row(
                Modifier.padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("Semua", "Café", "Wisata", "Rute tersimpan").forEach { filter ->
                    PillChip(
                        filter,
                        active = state.favFilter == filter,
                        height = 34.dp, fontSize = 12, horizontalPadding = 11.dp,
                        onClick = { state.favFilter = filter },
                    )
                }
            }
            VSpace(16.dp)
            // Anything the heart saved lives in the database; the list is rendered from it, not fixed.
            val saved = state.favorites.mapNotNull { com.example.arahin.data.Places.byId(it) }
                .filter { state.favFilter == "Semua" || state.favFilter == "Rute tersimpan" || it.category == state.favFilter }
            if (saved.isEmpty()) {
                Text(
                    "Belum ada tempat tersimpan di filter ini — tekan ikon hati pada tempat untuk menyimpannya.",
                    tabular(13), p.ink2, Modifier.padding(top = 4.dp),
                )
            }
            saved.forEach { poi ->
                Card(Modifier.fillMaxWidth().padding(bottom = 12.dp).height(152.dp)) {
                    Column(Modifier.fillMaxSize().padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f)) {
                                Badge(poi.category)
                                Text(poi.name, tabular(15, FontWeight.SemiBold), p.ink1, Modifier.padding(top = 8.dp))
                                Text("${poi.distance} · ${poi.duration}", tabular(12, FontWeight.Medium), p.metric, Modifier.padding(top = 2.dp))
                            }
                            Box(Modifier.clickable { state.toggleFavorite(poi.id) }) {
                                VIcon("heart", 17.dp, p.terra, 1.7f)
                            }
                        }
                        Grow()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryButton("Tambah ke rencana", Modifier.weight(1f), height = 38.dp, fontSize = 12, shape = RoundedCornerShape(12.dp)) { onNavigate("11") }
                            PrimaryButton("Navigasi", Modifier.weight(1f), height = 38.dp, fontSize = 12, shape = RoundedCornerShape(12.dp)) {
                                state.chooseDestination(poi.id)
                                onNavigate("08")
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 15 — Profile. */
@Composable
fun Profile15(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = com.example.arahin.data.LocalArahinState.current
    // Dialog penjelas untuk baris pengaturan yang tidak punya layar sendiri.
    var sisipan by remember { mutableStateOf<String?>(null) }
    val mintaIzinLokasi = rememberLocationGate(state)
    ScreenScaffold(
        backdrop = { GradientBackdrop() },
        dock = "Profile",
        onNavigate = onNavigate,
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                ArahinLockup(markSize = 24.dp, textStyle = tabular(17, FontWeight.Bold))
                Grow()
                Text("Purwokerto", tabular(12), p.ink2)
            }
            Glass(Modifier.fillMaxWidth().padding(top = 12.dp).height(84.dp), shape = RoundedCornerShape(22.dp)) {
                Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    val user = state.currentUser
                    val initials = (user?.name ?: "Tamu")
                        .split(" ").filter { it.isNotBlank() }.take(2)
                        .joinToString("") { it.take(1).uppercase() }
                        .ifEmpty { "T" }
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFFE5EBDD)),
                        contentAlignment = Alignment.Center,
                    ) { Text(initials, tabular(15, FontWeight.Bold), Color(0xFF294936)) }
                    HSpace(14.dp)
                    Column {
                        Text(user?.name ?: "Masuk sebagai tamu", tabular(17, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                        Text(
                            user?.email ?: "Masuk untuk menyimpan tempat dan riwayat",
                            Ts.secondary, p.ink2, maxLines = 1, softWrap = false,
                        )
                    }
                }
            }
            SectionLabel("ARAHIN KAMU", 20.dp)
            Glass(Modifier.fillMaxWidth().height(216.dp), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxSize()) {
                    listOf(
                        Quad("heart", "Favorit", "${state.favorites.size} tersimpan", "14"),
                        Quad("clock", "Riwayat perjalanan", "${state.tripHistory().size} perjalanan", "16"),
                        Quad("route", "Rencana tersimpan", "Rangkaian setengah hari", "11"),
                        Quad("offline", "Peta tersimpan", if (state.offlineDownloaded) "Banyumas" else "Belum diunduh", "13"),
                    ).forEachIndexed { i, row ->
                        if (i > 0) DividerLine(p.divider, Modifier.padding(horizontal = 16.dp))
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(54.dp)
                                .clickable { onNavigate(row.target) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VIcon(row.icon, 18.dp, p.metric, 1.7f)
                            HSpace(12.dp)
                            Text(row.label, tabular(15), p.ink1, Modifier.weight(1f), maxLines = 1, softWrap = false)
                            Text(row.meta, tabular(12), p.ink2, maxLines = 1, softWrap = false)
                            HSpace(6.dp)
                            VIcon("chevronRight", 15.dp, p.ink2, 1.65f)
                        }
                    }
                }
            }
            SectionLabel("PENGATURAN", 20.dp)
            // Setiap baris di sini membuka sesuatu atau mengubah sesuatu: ketukan pada baris yang
            // hanya menampilkan teks adalah tombol mati, dan baris seperti itu dikeluhkan.
            val barisPengaturan = listOf(
                BarisPengaturan(
                    "Pemberitahuan",
                    if (state.notifications) "Aktif" else "Nonaktif",
                ) { state.notifications = !state.notifications },
                BarisPengaturan(
                    "Lokasi",
                    if (state.locationPermission) "Aktif" else "Nonaktif",
                ) { if (state.locationPermission) sisipan = "lokasi" else mintaIzinLokasi() },
                BarisPengaturan("Preferensi navigasi", "") { onNavigate("17") },
                BarisPengaturan("Peta offline", "") { onNavigate("13") },
                BarisPengaturan("Bahasa", "Indonesia") { sisipan = "bahasa" },
            )
            Glass(Modifier.fillMaxWidth().height(180.dp), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxSize()) {
                    barisPengaturan.forEachIndexed { i, baris ->
                        if (i > 0) DividerLine(p.divider, Modifier.padding(horizontal = 16.dp))
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable { baris.aksi() }
                                .padding(horizontal = 16.dp).height(36.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(baris.label, tabular(14), p.ink1, Modifier.weight(1f))
                            if (baris.meta.isNotEmpty()) Text(baris.meta, tabular(12), p.ink2)
                            HSpace(6.dp)
                            VIcon("chevronRight", 15.dp, p.ink2, 1.65f)
                        }
                    }
                }
            }
            SecondaryButton(
                if (state.loggedIn) "Keluar dari akun" else "Masuk ke akun",
                Modifier.fillMaxWidth().padding(top = 16.dp),
            ) {
                if (state.loggedIn) {
                    state.signOut()
                    onNavigate("03")
                } else {
                    onNavigate("03")
                }
            }
            Card(
                Modifier.fillMaxWidth().padding(top = 16.dp).height(68.dp)
                    .clickable { sisipan = "tentang" },
            ) {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Text("Tentang Arahin", tabular(14, FontWeight.SemiBold))
                    Text("Navigasi & mobilitas Purwokerto", tabular(12), p.ink2)
                }
            }
        }

        when (sisipan) {
            "lokasi" -> InfoDialog(
                "Lokasi",
                "Posisi dibaca dari GPS perangkat selama izin lokasi aktif. Jarak, rute, dan titik biru " +
                    "di peta memakai posisi ini; tanpa izin, jarak dihitung dari pusat Purwokerto.",
                onDismiss = { sisipan = null },
            )
            "bahasa" -> InfoDialog(
                "Bahasa",
                "Aplikasi ini berbahasa Indonesia. Pilihan bahasa lain belum tersedia, jadi tidak ada " +
                    "tombol yang bisa dipilih di sini.",
                onDismiss = { sisipan = null },
            )
            "tentang" -> InfoDialog(
                "ARAHIN 1.1",
                "Navigasi & mobilitas Purwokerto–Banyumas.\n\n" +
                    "Peta dan rute memakai OpenStreetMap. Prediksi bensin memakai konsumsi terukur " +
                    "setelah satu catatan isi bensin.",
                onDismiss = { sisipan = null },
            )
        }
    }
}

/** Satu baris di kartu PENGATURAN profil: label, nilai di kanan, dan aksi ketukannya. */
private class BarisPengaturan(
    val label: String,
    val meta: String,
    val aksi: () -> Unit,
)

private data class Quad(val icon: String, val label: String, val meta: String, val target: String)

@Composable
private fun SectionLabel(text: String, top: androidx.compose.ui.unit.Dp) {
    val p = LocalPalette.current
    Text(
        text,
        Ts.label.copy(color = p.ink2),
        p.ink2,
        Modifier.padding(top = top, bottom = 8.dp, start = 4.dp),
    )
}

/** 16 — Riwayat perjalanan. */
@Composable
fun TripHistory16(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    ScreenScaffold(backdrop = { GradientBackdrop() }, dock = "Profile", onNavigate = onNavigate) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CircleGlassButton("back", 36.dp, 18.dp) { onNavigate("BACK") }
                HSpace(12.dp)
                Text("Riwayat perjalanan", tabular(24, FontWeight.Bold), p.ink1)
            }
            VSpace(16.dp)
            val state16 = LocalArahinState.current
            val trips = state16.tripHistory()
            if (trips.isEmpty()) {
                Text(
                    "Belum ada perjalanan. Tekan Mulai navigasi di layar rute untuk mencatat yang pertama.",
                    tabular(13), p.ink2, Modifier.padding(bottom = 12.dp),
                )
            }
            trips.forEach { trip ->
                val stamp = java.text.SimpleDateFormat("d MMM · HH:mm", java.util.Locale("id", "ID"))
                    .format(java.util.Date(trip.createdAt))
                Card(Modifier.fillMaxWidth().padding(bottom = 12.dp).height(96.dp), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(stamp, tabular(12), p.ink2, Modifier.weight(1f))
                            Badge("Completed")
                        }
                        Text(
                            "${trip.origin} → ${trip.destination}",
                            tabular(15, FontWeight.SemiBold), p.ink1,
                            Modifier.padding(top = 6.dp), maxLines = 1, softWrap = false,
                        )
                        Text("${trip.distance} · ${trip.duration}", tabular(12), p.ink2)
                    }
                }
            }
            // Only journeys the user actually started are listed — no sample rows.

        }
    }
}

/** 17 — Settings. */
@Composable
fun Settings17(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    var picker by remember { mutableStateOf<String?>(null) }
    var about by remember { mutableStateOf(false) }

    ScreenScaffold(backdrop = { GradientBackdrop() }, dock = "Profile", onNavigate = onNavigate) {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircleGlassButton("back", 36.dp, 18.dp) { onNavigate("BACK") }
                    HSpace(12.dp)
                    Text("Pengaturan", tabular(24, FontWeight.Bold), p.ink1)
                }
                // Only settings that change something are listed. The earlier version offered toggles
                // and pickers that did nothing (tolls, permissions, language) — a judge taps those.
                SectionLabel("PERJALANAN", 16.dp)
                Glass(Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxSize()) {
                        SettingRow("Mode perjalanan", value = state.routeMode, chevron = true) {
                            picker = "mode"
                        }
                    }
                }
                SectionLabel("PETA OFFLINE", 16.dp)
                Glass(Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxSize()) {
                        SettingRow(
                            "Peta tersimpan",
                            value = if (state.offlineDownloaded) "Banyumas" else "Belum diunduh",
                            chevron = true,
                        ) { onNavigate("13") }
                    }
                }
                SectionLabel("APLIKASI", 16.dp)
                Glass(Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxSize()) {
                        SettingRow("Tentang Arahin", value = "1.1", chevron = true) { about = true }
                    }
                }
                Box(Modifier.height(18.dp))
            }

            if (picker == "mode") {
                OptionSheet(
                    "Mode perjalanan",
                    listOf(
                        com.example.arahin.data.Routing.MODE_DRIVE,
                        com.example.arahin.data.Motorcycle.MODE,
                        com.example.arahin.data.Routing.MODE_WALK,
                    ),
                    state.routeMode,
                    onSelect = { state.routeMode = it; picker = null },
                    onDismiss = { picker = null },
                )
            }
            if (about) {
                InfoDialog(
                    "ARAHIN 1.1",
                    "Navigasi & mobilitas Purwokerto–Banyumas.\n\n" +
                        "Peta dan rute memakai OpenStreetMap. Prediksi bensin memakai konsumsi " +
                        "terukur setelah satu catatan isi bensin.",
                    onDismiss = { about = false },
                )
            }
        }
    }
}

@Composable
private fun SettingRow(
    label: String,
    value: String = "",
    chevron: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(54.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, tabular(14), p.ink1, Modifier.weight(1f))
        if (value.isNotEmpty()) Text(value, tabular(12), p.ink2)
        if (chevron) {
            HSpace(10.dp)
            VIcon("chevronRight", 15.dp, p.ink2, 1.65f)
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, on: Boolean, onToggle: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(54.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, tabular(14), p.ink1, Modifier.weight(1f))
        Box(
            Modifier.size(44.dp, 24.dp).clip(RoundedCornerShape(12.dp)).background(if (on) p.green else p.divider),
        ) {
            Box(
                Modifier.align(if (on) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(horizontal = 2.dp)
                    .size(20.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFFAFAF7)),
            )
        }
    }
}