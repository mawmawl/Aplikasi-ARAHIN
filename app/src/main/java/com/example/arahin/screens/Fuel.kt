package com.example.arahin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.arahin.data.Fuel
import com.example.arahin.data.FuelCase
import com.example.arahin.data.FuelVerdict
import com.example.arahin.data.LocalArahinState
import com.example.arahin.data.Poi
import com.example.arahin.data.Routing
import com.example.arahin.data.latLng
import com.example.arahin.design.ArahinTextField
import com.example.arahin.design.Card
import com.example.arahin.design.CircleGlassButton
import com.example.arahin.design.DividerLine
import com.example.arahin.design.GradientBackdrop
import com.example.arahin.design.Glass
import com.example.arahin.design.Grow
import com.example.arahin.design.HSpace
import com.example.arahin.design.LocalPalette
import com.example.arahin.design.PrimaryButton
import com.example.arahin.design.ScreenScaffold
import com.example.arahin.design.SecondaryButton
import com.example.arahin.design.Text
import com.example.arahin.design.VSpace
import com.example.arahin.design.VIcon
import com.example.arahin.design.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** How many places the unfiltered picker shows before it asks for a search. */
private const val PICKER_HEAD = 12

/** One destination of the comparison: how far it is by road and whether the fuel covers it. */
private data class FuelPlan(val poi: Poi, val metres: Double) {
    val km: Double get() = metres / 1000.0
    val roundTripKm: Double get() = km * 2
}

/**
 * 19 — fuel prediction (the teacher's case study).
 *
 * The user states how much fuel is left on the gauge; the screen compares that with the *real* road
 * distance to the picked destinations and, when the fuel would run out first, picks the petrol station
 * with the shortest real route and offers to navigate there.
 *
 * The comparison starts as the teacher's case (Rita Supermall, Arasta, Mie Gacoan) and can be changed
 * to any place in the catalogue — up to [Fuel.MAX_DESTINATIONS], in pick order, because the chain
 * route follows that order. Distances are OSRM road distances, not straight lines, and the arithmetic
 * lives in [Fuel] so it is unit-tested rather than eyeballed.
 */
@Composable
fun Fuel19(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    val context = LocalContext.current
    val vehicle = Fuel.vehicle
    val bars = state.fuelBars
    // Measured from the user's fill-ups when available; the conservative estimate otherwise.
    val kmPerLitre = state.planningConsumption
    // Same origin rule as screens 08/09: the device's own position, else the town centre — and the
    // screen says which one it used.
    val origin = state.origin
    val requestLocation = rememberLocationGate(state)

    // Reading the snapshot list here is what makes the screen follow the user's picks.
    val picks = state.fuelPicks.toList()
    val destinations = remember(picks) { state.fuelDestinations() }
    var picking by remember { mutableStateOf(false) }
    var fuelQuery by remember { mutableStateOf("") }
    // Fill-up form: litres that went in, and the distance covered since the previous fill-up.
    var litresText by remember { mutableStateOf("") }
    var kmText by remember { mutableStateOf("") }
    var logError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    var plans by remember { mutableStateOf<List<FuelPlan>>(emptyList()) }
    var chainMetres by remember { mutableStateOf<Double?>(null) }
    var candidates by remember { mutableStateOf<List<Pair<Poi, Double>>>(emptyList()) }
    var busy by remember { mutableStateOf(true) }
    /** True when any distance had to fall back to the straight-line estimate. */
    var estimated by remember { mutableStateOf(false) }

    LaunchedEffect(bars, origin, picks, kmPerLitre) {
        if (destinations.isEmpty()) {
            plans = emptyList()
            chainMetres = null
            candidates = emptyList()
            busy = false
            return@LaunchedEffect
        }
        busy = true
        // The public OSRM demo only serves the car profile; a motorbike rides the same roads minus
        // tolls, so the car profile is the closest honest distance available. The screen says so.
        val mode = "Motorcycle"
        var fellBack = false
        val legs = destinations.mapNotNull { destination ->
            val target = destination.latLng() ?: return@mapNotNull null
            val routed = withContext(Dispatchers.IO) { Routing.route(origin, target, mode) }
            if (routed == null) fellBack = true
            FuelPlan(destination, (routed ?: Routing.fallback(origin, target)).distanceMeters)
        }
        plans = legs
        estimated = fellBack

        // The whole tour in one OSRM request: origin → first pick → … → last pick → origin. Summing
        // straight lines would understate the real drive.
        val via = listOf(origin) + destinations.mapNotNull { it.latLng() } + listOf(origin)
        chainMetres = if (via.size >= 3) {
            withContext(Dispatchers.IO) { Routing.routeThrough(via, mode) }?.distanceMeters
                ?: legs.sumOf { it.metres * 2 }
        } else null

        // A diversion is only computed when it is actually needed: the fuel does not cover the
        // furthest pick, or the gauge is already flashing.
        val furthest = plans.maxByOrNull { it.metres }?.km ?: 0.0
        val chainKm = (chainMetres ?: 0.0) / 1000.0
        val needed = Fuel.verdict(vehicle, bars, furthest, kmPerLitre) == FuelVerdict.NOT_ENOUGH ||
            (chainKm > 0 && Fuel.verdict(vehicle, bars, chainKm, kmPerLitre) == FuelVerdict.NOT_ENOUGH) ||
            Fuel.blinking(vehicle, bars)
        if (needed) {
            // Rank by straight line first, then confirm the four closest with real road distances:
            // routing to all eight would hammer the public OSRM server for no better answer.
            val shortlist = Fuel.nearestCandidates(origin, FuelCase.stations)
            candidates = shortlist.mapNotNull { station ->
                val target = station.latLng() ?: return@mapNotNull null
                val route = withContext(Dispatchers.IO) { Routing.route(origin, target, mode) }
                    ?: Routing.fallback(origin, target)
                station to route.distanceMeters
            }.sortedBy { it.second }
        } else {
            candidates = emptyList()
        }
        busy = false
    }

    val chainKm = (chainMetres ?: 0.0) / 1000.0
    val blinking = Fuel.blinking(vehicle, bars)
    val worst = plans.maxByOrNull { it.metres }?.km ?: 0.0
    val needsFuel = Fuel.verdict(vehicle, bars, worst, kmPerLitre) == FuelVerdict.NOT_ENOUGH ||
        (chainKm > 0 && Fuel.verdict(vehicle, bars, chainKm, kmPerLitre) == FuelVerdict.NOT_ENOUGH)
    val best = Fuel.bestStation(candidates)

    ScreenScaffold(backdrop = { GradientBackdrop() }, dock = "Home", onNavigate = onNavigate) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CircleGlassButton("back", 36.dp, 18.dp) { onNavigate("BACK") }
                HSpace(12.dp)
                Column(Modifier.weight(1f)) {
                    Text("Prediksi Bahan Bakar", tabular(21, FontWeight.Bold), p.ink1)
                    Text(
                        when {
                            picking -> "Pilih tempat untuk dibandingkan"
                            // Subjudul selalu mengikuti pilihan pengguna; tidak ada nama bawaan.
                            picks.isEmpty() -> "Belum ada tujuan — ketik tempat yang mau dibandingkan"
                            picks.size == 1 -> "1 tempat dipilih · ketik lagi untuk menambah"
                            else -> "${picks.size} tempat dipilih · bandingkan dengan sisa bensin"
                        },
                        tabular(11), p.ink2,
                    )
                }
                if (picking) {
                    Text(
                        "Selesai", tabular(12, FontWeight.SemiBold), p.metric,
                        Modifier.clickable { picking = false },
                    )
                }
            }
            VSpace(14.dp)

            // ------------------------------------------------ the vehicle and the gauge reading
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VIcon("navigate", 16.dp, p.ink2, 1.7f)
                        HSpace(8.dp)
                        Column(Modifier.weight(1f)) {
                            Text(state.fuelModel, tabular(15, FontWeight.SemiBold), p.ink1)
                            Text(
                                "Tangki ${Fuel.litresFormat(vehicle.tankLitres)} · " +
                                    state.consumptionLabel,
                                tabular(11), p.ink2,
                            )
                        }
                        if (blinking) VerdictPill("Kelap-kelip", p.terra)
                    }
                    VSpace(12.dp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(24.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (bars == 0) p.terra else p.divider)
                                .clickable { state.fuelBars = 0 },
                            contentAlignment = Alignment.Center,
                        ) { Text("E", tabular(10, FontWeight.Bold), if (bars == 0) p.baseTop else p.ink2) }
                        HSpace(8.dp)
                        (1..vehicle.gaugeSegments).forEach { segment ->
                            Box(
                                Modifier.weight(1f).height(16.dp).clip(RoundedCornerShape(4.dp))
                                    .background(if (segment <= bars) p.green else p.divider)
                                    .semantics {
                                        contentDescription =
                                            "Bensin $segment dari ${vehicle.gaugeSegments}"
                                    }
                                    .clickable { state.fuelBars = segment },
                            )
                            if (segment != vehicle.gaugeSegments) HSpace(5.dp)
                        }
                        HSpace(8.dp)
                        Box(
                            Modifier.size(24.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (bars == vehicle.gaugeSegments) p.green else p.divider)
                                .clickable { state.fuelBars = vehicle.gaugeSegments },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "F", tabular(10, FontWeight.Bold),
                                if (bars == vehicle.gaugeSegments) p.baseTop else p.ink2,
                            )
                        }
                    }
                    VSpace(10.dp)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "Sisa ≈ ${Fuel.litresFormat(Fuel.litres(vehicle, bars))}",
                            tabular(15, FontWeight.SemiBold), p.ink1,
                        )
                        Grow()
                        Text(
                            "bisa ± ${Fuel.kmFormat(Fuel.reachableKm(vehicle, bars, kmPerLitre))}",
                            tabular(12), p.metric,
                        )
                    }
                    Text(
                        "Sesuaikan dengan indikator bensin di motormu.",
                        tabular(10), p.ink2, Modifier.padding(top = 4.dp),
                    )
                }
            }
            VSpace(10.dp)
            OriginStrip(state, requestLocation)
            VSpace(10.dp)

            // ------------------------------------------------------------ measured consumption
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VIcon("check", 16.dp, if (state.personalConsumption != null) p.green else p.ink2, 1.8f)
                        HSpace(8.dp)
                        Text("Catat pengisian bensin", tabular(13, FontWeight.SemiBold), p.ink1)
                    }
                    Text(
                        if (state.personalConsumption == null) {
                            "Isi liter yang masuk dan jarak sejak pengisian sebelumnya. Setelah satu " +
                                "catatan, prediksi memakai konsumsi motormu, bukan asumsi."
                        } else {
                            "Prediksi sekarang memakai ${state.consumptionLabel}."
                        },
                        tabular(10, lineHeight = 1.45f), p.ink2, Modifier.padding(top = 4.dp),
                    )
                    if (!state.loggedIn) {
                        Text(
                            "Masuk ke akun supaya catatan isi bensin tersimpan.",
                            tabular(10), p.metric, Modifier.padding(top = 6.dp),
                        )
                    } else {
                        VSpace(10.dp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp))
                                    .background(p.sub).padding(horizontal = 10.dp),
                            ) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                    ArahinTextField(
                                        value = litresText,
                                        onValueChange = { litresText = it.filter { c -> c.isDigit() || c == ',' || c == '.' } },
                                        modifier = Modifier.weight(1f),
                                        fontSize = 13,
                                        number = true,
                                        placeholder = "Liter",
                                    )
                                }
                            }
                            Box(
                                Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp))
                                    .background(p.sub).padding(horizontal = 10.dp),
                            ) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                    ArahinTextField(
                                        value = kmText,
                                        onValueChange = { kmText = it.filter { c -> c.isDigit() || c == ',' || c == '.' } },
                                        modifier = Modifier.weight(1f),
                                        fontSize = 13,
                                        number = true,
                                        placeholder = "Km",
                                    )
                                }
                            }
                        }
                        VSpace(8.dp)
                        // Tombol dan keterangan tidak lagi satu baris: tombolnya selebar kartu, jadi
                        // keterangan di sebelahnya hanya kebagian lebar nol dan pecah satu huruf per baris.
                        SecondaryButton(
                            "Simpan", Modifier.fillMaxWidth().height(40.dp), height = 40.dp, fontSize = 13,
                            icon = "check",
                        ) {
                            val litres = litresText.replace(',', '.').toDoubleOrNull()
                            val km = kmText.replace(',', '.').toDoubleOrNull()
                            if (litres == null || km == null) {
                                logError = "Isi kedua kolom dengan angka"
                            } else {
                                scope.launch {
                                    logError = state.recordFuelLog(litres, km)
                                    if (logError == null) {
                                        litresText = ""
                                        kmText = ""
                                    }
                                }
                            }
                        }
                        Text(
                            if (state.fuelLogCount == 0) {
                                "Belum ada catatan tersimpan."
                            } else {
                                "${state.fuelLogCount} catatan tersimpan · konsumsi ${state.consumptionLabel}"
                            },
                            tabular(10), p.ink2, Modifier.padding(top = 6.dp),
                        )
                        logError?.let { message ->
                            Text(message, tabular(10), p.terra, Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
            VSpace(14.dp)

            if (picking) {
                // ------------------------------------------------------------- destination picker
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${picks.size} dari ${Fuel.MAX_DESTINATIONS} tempat dipilih",
                                tabular(11, FontWeight.SemiBold), p.ink2, Modifier.weight(1f),
                            )
                            // Mengganti semua tujuan sekaligus: tanpa ini, kalau daftar sudah penuh
                            // pengguna harus melepas satu per satu sebelum bisa memilih yang baru.
                            if (picks.isNotEmpty()) {
                                Text(
                                    "Kosongkan", tabular(11, FontWeight.SemiBold), p.metric,
                                    Modifier.clickable {
                                        state.clearFuelPicks()
                                        fuelQuery = ""
                                    },
                                )
                            }
                        }
                        VSpace(8.dp)
                        Box(
                            Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp))
                                .background(p.sub).padding(horizontal = 12.dp),
                        ) {
                            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                VIcon("search", 15.dp, p.ink2, 1.6f)
                                HSpace(10.dp)
                                ArahinTextField(
                                    value = fuelQuery,
                                    onValueChange = { fuelQuery = it },
                                    modifier = Modifier.weight(1f),
                                    fontSize = 13,
                                    placeholder = "Ketik nama tempat",
                                )
                            }
                        }
                        Text(
                            if (picks.size >= Fuel.MAX_DESTINATIONS) {
                                "Sudah penuh — ketuk tempat yang menyala untuk melepasnya."
                            } else {
                                "Ketik nama tempat, lalu ketuk untuk menambahkannya. Urutan pilihan " +
                                    "menentukan rute rangkaian."
                            },
                            tabular(10), p.ink2, Modifier.padding(top = 6.dp, bottom = 4.dp),
                        )
                        VSpace(8.dp)
                        // Unfiltered, the catalogue is 36 rows: show the head of it and say so, so the
                        // list stays a chooser instead of a scroll marathon.
                        val results = remember(fuelQuery) {
                            val source = FuelCase.selectable
                            if (fuelQuery.isBlank()) source else source.filter { poi ->
                                poi.name.contains(fuelQuery, ignoreCase = true) ||
                                    poi.address.contains(fuelQuery, ignoreCase = true) ||
                                    poi.category.contains(fuelQuery, ignoreCase = true)
                            }
                        }
                        val shown = if (fuelQuery.isBlank()) results.take(PICKER_HEAD) else results
                        if (results.isEmpty()) {
                            Text(
                                "Tidak ada tempat bernama itu di data offline (${FuelCase.selectable.size} " +
                                    "tempat). Coba kata lain, atau pilih dari daftar.",
                                tabular(11), p.terra,
                            )
                        } else if (shown.size < results.size) {
                            Text(
                                "${shown.size} dari ${results.size} tempat · ketik untuk mencari yang lain.",
                                tabular(10), p.ink2, Modifier.padding(bottom = 4.dp),
                            )
                        }
                        shown.forEach { poi ->
                            val on = picks.contains(poi.id)
                            Row(
                                Modifier.fillMaxWidth().clickable { state.toggleFuelPick(poi.id) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(poi.shortName, tabular(13, FontWeight.SemiBold), p.ink1)
                                    Text(poi.address.ifEmpty { poi.location }, tabular(10), p.ink2)
                                }
                                HSpace(8.dp)
                                Text(poi.category, tabular(10), p.ink2)
                                HSpace(8.dp)
                                Box(
                                    Modifier.size(22.dp).clip(RoundedCornerShape(11.dp))
                                        .background(if (on) p.green else p.divider),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (on) VIcon("check", 12.dp, p.baseTop, 1.9f)
                                }
                            }
                            DividerLine()
                        }
                    }
                }
                VSpace(12.dp)
                PrimaryButton("Selesai memilih", Modifier.fillMaxWidth(), icon = "check") {
                    picking = false
                }
            } else {
                // ------------------------------------------------------------------ the comparison
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("PERBANDINGAN JARAK", tabular(11, FontWeight.SemiBold), p.ink2)
                    Grow()
                    Text(
                        "Ubah tujuan", tabular(11, FontWeight.SemiBold), p.metric,
                        Modifier.clickable { picking = true },
                    )
                }
                // Say where the distances came from: a road distance and a straight-line estimate must
                // never look the same on a screen about accuracy.
                Text(
                    if (estimated) "Jarak: perkiraan (offline)" else "Jarak: rute jalan",
                    tabular(10), if (estimated) p.gold else p.ink2,
                    Modifier.padding(top = 2.dp),
                )
                VSpace(8.dp)
                if (destinations.isEmpty()) {
                    // Layar ini tidak boleh mandek kosong: pengguna langsung diberi isian awal yang
                    // bisa dipakai (kasus perbandingan bawaan) atau membuka pemilih tempat.
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Text("Belum ada tujuan dipilih", tabular(13, FontWeight.SemiBold), p.ink1)
                            Text(
                                "Tujuan diisi sendiri: ketik nama tempat yang mau dibandingkan, lalu " +
                                    "ketuk hasilnya. Bisa sampai ${Fuel.MAX_DESTINATIONS} tempat sekaligus.",
                                tabular(11), p.ink2, Modifier.padding(top = 4.dp),
                            )
                            PrimaryButton(
                                "Pilih tujuan",
                                Modifier.fillMaxWidth().padding(top = 10.dp),
                                height = 42.dp,
                                icon = "search",
                            ) { picking = true }
                        }
                    }
                    VSpace(8.dp)
                }
                destinations.forEach { destination ->
                    DestinationRow(
                        name = destination.shortName,
                        address = destination.address.ifEmpty { destination.location },
                        plan = plans.firstOrNull { it.poi.id == destination.id },
                        bars = bars,
                        kmPerLitre = kmPerLitre,
                        busy = busy,
                    )
                    VSpace(8.dp)
                }

                if (destinations.size > 1) {
                    // ------------------------------------------------------------ the chain route
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Text("Rute rangkaian (pergi–pulang)", tabular(13, FontWeight.SemiBold), p.ink1)
                            Text(
                                (listOf("Titik awal") + destinations.map { it.shortName } +
                                    listOf("Titik awal")).joinToString(" → "),
                                tabular(10), p.ink2, Modifier.padding(top = 2.dp),
                            )
                            VSpace(8.dp)
                            if (busy) {
                                Text("Menghitung rute…", tabular(11), p.ink2)
                            } else if (chainMetres == null) {
                                Text("Rute belum bisa dihitung. Periksa koneksi internet.", tabular(11), p.terra)
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(Fuel.kmFormat(chainKm), tabular(16, FontWeight.Bold), p.ink1)
                                    HSpace(10.dp)
                                    Text(
                                        "perlu ${Fuel.litresFormat(Fuel.litresNeeded(vehicle, chainKm, kmPerLitre))}",
                                        tabular(11), p.ink2,
                                    )
                                    Grow()
                                    val verdict = Fuel.verdict(vehicle, bars, chainKm, kmPerLitre)
                                    VerdictPill(
                                        Fuel.verdictLabel(verdict),
                                        verdictColor(verdict, p.terra, p.gold, p.green),
                                    )
                                }
                            }
                        }
                    }
                    VSpace(14.dp)
                }

                // --------------------------------------------------- diversion to the nearest SPBU
                if (needsFuel || blinking) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VIcon("pin", 16.dp, p.terra, 1.7f)
                                HSpace(8.dp)
                                Text(
                                    if (blinking) "Bensin kelap-kelip" else "Bensin tidak cukup",
                                    tabular(14, FontWeight.SemiBold), p.terra,
                                )
                            }
                            Text(
                                if (blinking) {
                                    "Indikator sudah menyala. Isi dulu sebelum jalan — arahkan ke SPBU terdekat."
                                } else {
                                    "Jarak terjauh (${Fuel.kmFormat(worst)}) melebihi sisa bensin. " +
                                        "Isi dulu di SPBU terdekat."
                                },
                                tabular(11), p.ink2, Modifier.padding(top = 4.dp, bottom = 10.dp),
                            )
                            if (busy) {
                                Text("Mencari SPBU terdekat…", tabular(11), p.ink2)
                            } else if (best == null) {
                                Text(
                                    "SPBU terdekat belum bisa dihitung. Periksa koneksi internet.",
                                    tabular(11), p.terra,
                                )
                            } else {
                                Text(best.first.name, tabular(14, FontWeight.SemiBold), p.ink1)
                                Text(best.first.address, tabular(10), p.ink2)
                                VSpace(6.dp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        Fuel.kmFormat(best.second / 1000.0),
                                        tabular(15, FontWeight.Bold), p.ink1,
                                    )
                                    HSpace(8.dp)
                                    Text(
                                        "perlu ${Fuel.litresFormat(Fuel.litresNeeded(vehicle, best.second / 1000.0, kmPerLitre))}",
                                        tabular(11), p.ink2,
                                    )
                                    Grow()
                                    val verdict = Fuel.verdict(vehicle, bars, best.second / 1000.0, kmPerLitre)
                                    VerdictPill(
                                        Fuel.verdictLabel(verdict),
                                        verdictColor(verdict, p.terra, p.gold, p.green),
                                    )
                                }
                                VSpace(10.dp)
                                PrimaryButton("Rute ke SPBU terdekat", Modifier.fillMaxWidth(), icon = "route") {
                                    state.chooseDestination(best.first.id)
                                    onNavigate("08")
                                }
                            }

                            if (candidates.size > 1) {
                                VSpace(12.dp)
                                DividerLine()
                                VSpace(10.dp)
                                Text(
                                    "SPBU terdekat",
                                    tabular(11, FontWeight.SemiBold), p.ink2,
                                )
                                VSpace(6.dp)
                                candidates.forEachIndexed { index, (station, metres) ->
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .clickable { state.chooseDestination(station.id); onNavigate("08") }
                                            .padding(vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("${index + 1}", tabular(11, FontWeight.Bold), p.metric)
                                        HSpace(8.dp)
                                        Column(Modifier.weight(1f)) {
                                            Text(station.name, tabular(12, FontWeight.SemiBold), p.ink1)
                                            Text(station.address, tabular(10), p.ink2)
                                        }
                                        Text(Fuel.kmFormat(metres / 1000.0), tabular(12), p.ink1)
                                    }
                                }
                                Text(
                                    "Diurutkan berdasarkan jarak tempuh.",
                                    tabular(10), p.ink2, Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                    VSpace(14.dp)
                }

                // ------------------------------------------------------------------------ notes
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("Catatan", tabular(12, FontWeight.SemiBold), p.ink1)
                        Text(
                            "Perkiraan memakai jarak rute jalan dan ${state.consumptionLabel}. " +
                                "Sisa bensin dibaca per batang indikator, jadi hasilnya bisa berbeda " +
                                "beberapa kilometer.",
                            tabular(10, lineHeight = 1.5f), p.ink2,
                        )
                        VSpace(4.dp)
                        Text(
                            "Titik awal: ${state.originLabel}. Jarak diukur dari titik itu, bukan dari pusat kota.",
                            tabular(10), p.ink2,
                        )
                        if (state.currentUser == null) {
                            Text(
                                "Masuk untuk menyimpan kendaraanmu.",
                                tabular(10), p.metric, Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
            VSpace(24.dp)
        }
    }
}

/** One row of the comparison: distance, fuel needed, verdict. */
@Composable
private fun DestinationRow(
    name: String,
    address: String,
    plan: FuelPlan?,
    bars: Int,
    kmPerLitre: Double,
    busy: Boolean,
) {
    val p = LocalPalette.current
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(name, tabular(14, FontWeight.SemiBold), p.ink1)
                    Text(address, tabular(10), p.ink2)
                }
                if (!busy && plan != null) {
                    val verdict = Fuel.verdict(Fuel.vehicle, bars, plan.km, kmPerLitre)
                    VerdictPill(Fuel.verdictLabel(verdict), verdictColor(verdict, p.terra, p.gold, p.green))
                }
            }
            VSpace(6.dp)
            if (busy) {
                Text("Menghitung…", tabular(11), p.ink2)
            } else if (plan == null) {
                Text("Tempat ini belum punya titik peta.", tabular(11), p.terra)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${Fuel.kmFormat(plan.km)} sekali jalan", tabular(12), p.ink1)
                    Grow()
                    Text(
                        "perlu ${Fuel.litresFormat(Fuel.litresNeeded(Fuel.vehicle, plan.km, kmPerLitre))} · " +
                            "PP ${Fuel.kmFormat(plan.roundTripKm)}",
                        tabular(11), p.ink2,
                    )
                }
                Text(
                    Fuel.verdictDetail(Fuel.vehicle, bars, plan.km, kmPerLitre),
                    tabular(10), p.ink2, Modifier.padding(top = 3.dp),
                )
            }
        }
    }
}

/** Small colour-coded verdict chip: green for safe, gold for tight, terracotta for a shortfall. */
@Composable
private fun VerdictPill(text: String, color: Color) {
    Box(
        Modifier.clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) { Text(text, tabular(10, FontWeight.SemiBold), color) }
}

private fun verdictColor(verdict: FuelVerdict, terra: Color, gold: Color, green: Color): Color =
    when (verdict) {
        FuelVerdict.SAFE -> green
        FuelVerdict.TIGHT -> gold
        FuelVerdict.NOT_ENOUGH -> terra
    }