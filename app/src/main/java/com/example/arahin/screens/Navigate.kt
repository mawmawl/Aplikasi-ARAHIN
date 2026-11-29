package com.example.arahin.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.arahin.design.BackdropHost
import com.example.arahin.data.LocalArahinState
import com.example.arahin.data.latLng
import com.example.arahin.design.CircleGlassButton
import com.example.arahin.design.ForestTile
import com.example.arahin.design.GlassSheet
import com.example.arahin.data.Directions
import com.example.arahin.design.Glass
import com.example.arahin.design.Grow
import com.example.arahin.design.HSpace
import com.example.arahin.design.HomeIndicator
import com.example.arahin.design.LocalPalette
import com.example.arahin.design.OsmMap
import com.example.arahin.design.MapArt
import com.example.arahin.design.PillChip
import com.example.arahin.design.PrimaryButton
import com.example.arahin.design.SecondaryButton
import com.example.arahin.design.StatusBar
import com.example.arahin.design.Text
import com.example.arahin.design.Ts
import com.example.arahin.design.VSpace
import com.example.arahin.design.VIcon
import com.example.arahin.design.dot
import com.example.arahin.design.fillPath
import com.example.arahin.design.strokePath
import androidx.compose.ui.platform.testTag
import com.example.arahin.design.tabular

/** 08 — Route Preview. */
@Composable
fun RoutePreview08(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    val context = LocalContext.current
    // Destination comes from the app's selection (search result or map pin), the origin from the
    // device's last fix when permission allows — otherwise the town centre.
    val destination = remember(state.selectedPoi) {
        com.example.arahin.data.placeById(state.selectedPoi) ?: com.example.arahin.data.Pois.baturraden
    }
    // Distances are measured from the device's own position; the town centre is only the fallback.
    val origin = state.origin
    var route by remember { mutableStateOf<com.example.arahin.data.RouteResult?>(null) }
    var routed by remember { mutableStateOf(false) }
    // The route used to be fetched once, keyed only on the destination: after the rider moved, the tile
    // still showed the distance from the old position. Re-fetch once they have actually gone somewhere
    // (>50 m, so GPS jitter does not hammer the server) or when they ask for a recalculation.
    var routeOrigin by remember { mutableStateOf(origin) }
    var recalculate by remember { mutableStateOf(0) }
    LaunchedEffect(origin) {
        if (com.example.arahin.data.Routing.haversine(routeOrigin, origin) > 50.0) routeOrigin = origin
    }
    LaunchedEffect(state.routeMode, destination.id, routeOrigin, recalculate) {
        val target = destination.latLng()
        if (target == null) {
            // No coordinates means no route: better an empty value than a made-up "0 m".
            route = null
            routed = false
            return@LaunchedEffect
        }
        val walking = com.example.arahin.data.Routing.isEstimatedTime(state.routeMode)
        val computed = withContext(Dispatchers.IO) {
            com.example.arahin.data.Routing.route(
                routeOrigin, target, state.routeMode, withSteps = true, withSegments = true,
            )
        }
        // On foot the road geometry still comes from the router, but the time is our own estimate.
        val adjusted = computed?.let {
            if (walking) {
                it.copy(
                    durationSeconds = com.example.arahin.data.Routing.walkDurationSeconds(it.distanceMeters),
                    steps = emptyList(),
                )
            } else it
        }
        route = adjusted ?: com.example.arahin.data.Routing.fallback(origin, target, state.routeMode)
        routed = computed != null
    }
    val mapView = com.example.arahin.design.rememberMapViewState(origin.first, origin.second, 12f)
    var mapTouched by remember { mutableStateOf(false) }
    // Follow the route while the camera is still ours; once the user pans or pinches, it is theirs.
    LaunchedEffect(route, mapTouched) {
        val points = route?.points
        if (!mapTouched && points != null && points.size >= 2) {
            val mid = points[points.size / 2]
            mapView.lat = mid.first
            mapView.lng = mid.second
        }
    }
    // Departure-time planning: the router gives one duration, the hour decides how much of it you feel.
    val nowHour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val plannedHour = if (state.departHour < 0) nowHour else state.departHour
    val baseSeconds = route?.durationSeconds ?: 0.0
    // Each mode answers from the same road line, but not with the same time: the motorcycle figure is a
    // per-stretch model (no server offers a motorcycle route), walking is computed locally.
    val motorcycle = route?.let { com.example.arahin.data.Motorcycle.estimate(it) }
    val modeSeconds = when (state.routeMode) {
        com.example.arahin.data.Motorcycle.MODE -> motorcycle?.durationSeconds ?: baseSeconds
        com.example.arahin.data.Routing.MODE_WALK ->
            com.example.arahin.data.Routing.walkDurationSeconds(route?.distanceMeters ?: 0.0)
        else -> baseSeconds
    }
    val plannedSeconds = com.example.arahin.data.Traffic.durationSeconds(modeSeconds, plannedHour)
    val plannedLabel = if (baseSeconds > 0) {
        com.example.arahin.data.Traffic.minutesLabel(plannedSeconds)
    } else {
        route?.durationLabel ?: "…"
    }
    // Only the quietest-departure advice needs the car figure; it stays as the baseline for comparison.
    val motoLabel = motorcycle?.let { com.example.arahin.data.Motorcycle.label(it.durationSeconds) }
    val bestDeparture = com.example.arahin.data.Traffic.bestDeparture(baseSeconds)
    val detour = route?.let {
        com.example.arahin.data.Traffic.detourFactor(
            it.distanceMeters,
            com.example.arahin.data.Routing.haversine(routeOrigin, destination.latLng() ?: routeOrigin),
        )
    }
    val etaText = route?.durationLabel ?: "..."
    val distText = route?.distanceLabel ?: "…"
    BackdropHost(
        backdrop = {
            OsmMap(
                modifier = Modifier.fillMaxSize(),
                view = mapView,
                onUserGesture = { mapTouched = true },
                markers = listOfNotNull(
                    destination.latLng()?.let {
                        com.example.arahin.design.MapMarker(
                            destination.id, it.first, it.second, p.terra,
                            icon = com.example.arahin.data.CategoryIcons.iconFor(destination.category),
                        )
                    },
                    com.example.arahin.design.MapMarker(
                        "origin", origin.first, origin.second, p.green, icon = "you",
                    ),
                ),
                route = route?.points ?: emptyList(),
                routeColor = p.green,
            )
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            StatusBar()
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                CircleGlassButton("back", 40.dp, 18.dp, sheet = true) { onNavigate("04") }
                HSpace(10.dp)
                GlassSheet(Modifier.weight(1f).height(92.dp), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(p.green))
                            HSpace(10.dp)
                            Text(state.originLabel, tabular(13), p.ink2)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(p.terra))
                            HSpace(10.dp)
                            Text(destination.name, tabular(13, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().padding(end = 24.dp), contentAlignment = Alignment.CenterEnd) {
                GlassSheet(Modifier.height(28.dp), shape = RoundedCornerShape(10.dp)) {
                    Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (routed) "Rute tercepat" else "Perkiraan · offline",
                            tabular(11), p.ink2, maxLines = 1,
                        )
                    }
                }
            }
            Grow()
            GlassSheet(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(p.divider))
                    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(destination.name, Ts.h2, maxLines = 1, softWrap = false)
                            Text(
                                destination.address.ifEmpty { destination.location },
                                Ts.secondary, p.ink2, maxLines = 1, softWrap = false,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            // The estimate follows the chosen departure hour, and says which hour it is for.
                            Text(plannedLabel, tabular(20, FontWeight.Bold), p.metric)
                            Text(distText, tabular(13, FontWeight.Medium), p.ink2)
                            if (baseSeconds > 0.0 && state.departHour >= 0) {
                                Text(
                                    (if (com.example.arahin.data.Traffic.isBusy(plannedHour)) "jam sibuk "
                                    else "lancar ") +
                                        com.example.arahin.data.Traffic.hourLabel(plannedHour),
                                    tabular(11, FontWeight.SemiBold),
                                    if (com.example.arahin.data.Traffic.isBusy(plannedHour)) p.terra else p.metric,
                                )
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Only the modes the app can answer honestly: the road route for driving, and a
                        // locally computed walking time. The old chips printed four invented times.
                        listOf(
                            com.example.arahin.data.Routing.MODE_DRIVE to
                                (route?.durationLabel ?: "..."),
                            com.example.arahin.data.Motorcycle.MODE to (motoLabel ?: "..."),
                            com.example.arahin.data.Routing.MODE_WALK to
                                (route?.let {
                                    com.example.arahin.data.Routing.walkDurationSeconds(it.distanceMeters)
                                        .let { s -> "${(s / 60).toInt()} min" }
                                } ?: "..."),
                        ).forEach { (mode, time) ->
                                val active = state.routeMode == mode
                                Box(
                                    Modifier.weight(1f).height(52.dp)
                                        .clickable { state.routeMode = mode }
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) p.pillActive else p.pill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            mode,
                                            tabular(12, FontWeight.SemiBold),
                                            if (active) p.pillActiveInk else p.pillInk,
                                        )
                                        Text(
                                            time, tabular(11),
                                            if (active) p.pillActiveInk else p.pillInk,
                                        )
                                    }
                                }
                            }
                        Text(
                            if (state.routeMode == com.example.arahin.data.Motorcycle.MODE) {
                                com.example.arahin.data.Motorcycle.NOTE +
                                    (motorcycle?.takeIf { it.usable }?.let {
                                        " · " + com.example.arahin.data.Motorcycle.congestedLabel(it)
                                    } ?: " · belum bisa dihitung")
                            } else {
                                "Motor: model kecepatan per ruas · jalan kaki: estimasi"
                            },
                            tabular(10), p.ink2, Modifier.padding(top = 6.dp),
                        )
                    }
                    // Departure-time planning: the same route costs more or less depending on when you leave.
                    if (baseSeconds > 0.0) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            PillChip(
                                "Sekarang", active = state.departHour < 0, height = 30.dp, fontSize = 11,
                                horizontalPadding = 11.dp,
                            ) { state.departHour = -1 }
                            com.example.arahin.data.Traffic.offeredHours.forEach { hour ->
                                PillChip(
                                    com.example.arahin.data.Traffic.hourLabel(hour),
                                    active = state.departHour == hour, height = 30.dp, fontSize = 11,
                                    horizontalPadding = 11.dp,
                                ) { state.departHour = hour }
                            }
                        }
                        // Advice is only honest if it names the alternative it beat, and by how much.
                        bestDeparture?.let { (hour, seconds) ->
                            val worst = com.example.arahin.data.Traffic.worstDeparture(baseSeconds)
                            // Rounded, not truncated: 25,1 minus 19,2 minutes is 6, not 5.
                            val saving = worst?.let {
                                kotlin.math.round((it.second - seconds) / 60.0).toInt()
                            } ?: 0
                            Text(
                                "Paling lancar ${com.example.arahin.data.Traffic.hourLabel(hour)} · " +
                                    com.example.arahin.data.Traffic.minutesLabel(seconds) +
                                    (worst?.let {
                                        ", jam ${com.example.arahin.data.Traffic.hourLabel(it.first)} " +
                                            com.example.arahin.data.Traffic.minutesLabel(it.second) +
                                            " (selisih $saving menit)"
                                    } ?: ""),
                                tabular(11, FontWeight.SemiBold), p.metric, Modifier.padding(top = 8.dp),
                            )
                        }
                        Text(
                            "${route?.distanceLabel ?: "..."} · " +
                                (detour?.let { com.example.arahin.data.Traffic.detourLabel(it) } ?: "-") +
                                " · " + com.example.arahin.data.Traffic.MODEL_NOTE,
                            tabular(10), p.ink2, Modifier.padding(top = 6.dp),
                        )
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton("Tambah titik", Modifier.weight(1f), height = 40.dp, fontSize = 13, icon = "plus", shape = RoundedCornerShape(12.dp)) { onNavigate("10") }
                        SecondaryButton("Simpan rute", Modifier.weight(1f), height = 40.dp, fontSize = 13, shape = RoundedCornerShape(12.dp)) { onNavigate("14") }
                    }
                    PrimaryButton("Mulai navigasi", Modifier.fillMaxWidth().padding(top = 12.dp), height = 50.dp, icon = "navigate") {
                        // The journey is written to the database here, so screen 16 shows real trips.
                        state.recordTrip(
                            origin = "Lokasimu",
                            destination = destination.name,
                            distance = route?.distanceLabel ?: "-",
                            duration = route?.durationLabel ?: "-",
                        )
                        onNavigate("09")
                    }
                    HomeIndicator()
                }
            }
        }
    }
}

/** 09 — Smart Navigation. */
@Composable
fun SmartNavigation09(onNavigate: (String) -> Unit) {
    val p = LocalPalette.current
    val state = LocalArahinState.current
    val context = LocalContext.current
    val destination = remember(state.selectedPoi) {
        com.example.arahin.data.placeById(state.selectedPoi) ?: com.example.arahin.data.Pois.baturraden
    }
    // Distances are measured from the device's own position; the town centre is only the fallback.
    val origin = state.origin
    var route by remember { mutableStateOf<com.example.arahin.data.RouteResult?>(null) }
    var routed by remember { mutableStateOf(false) }
    // The route used to be fetched once, keyed only on the destination: after the rider moved, the tile
    // still showed the distance from the old position. Re-fetch once they have actually gone somewhere
    // (>50 m, so GPS jitter does not hammer the server) or when they ask for a recalculation.
    var routeOrigin by remember { mutableStateOf(origin) }
    var recalculate by remember { mutableStateOf(0) }
    LaunchedEffect(origin) {
        if (com.example.arahin.data.Routing.haversine(routeOrigin, origin) > 50.0) routeOrigin = origin
    }
    LaunchedEffect(state.routeMode, destination.id, routeOrigin, recalculate) {
        val target = destination.latLng()
        if (target == null) {
            // No coordinates means no route: better an empty value than a made-up "0 m".
            route = null
            routed = false
            return@LaunchedEffect
        }
        val walking = com.example.arahin.data.Routing.isEstimatedTime(state.routeMode)
        val computed = withContext(Dispatchers.IO) {
            com.example.arahin.data.Routing.route(
                routeOrigin, target, state.routeMode, withSteps = true, withSegments = true,
            )
        }
        // On foot the geometry is still the road route, but the time is estimated here, and there are no
        // turn-by-turn manoeuvres for walking on this server, so none are shown.
        val adjusted = computed?.let {
            if (walking) {
                it.copy(
                    durationSeconds = com.example.arahin.data.Routing.walkDurationSeconds(it.distanceMeters),
                    steps = emptyList(),
                )
            } else it
        }
        route = adjusted ?: com.example.arahin.data.Routing.fallback(routeOrigin, target, state.routeMode)
        routed = computed != null
    }
    // Turn-by-turn: how far along the route the rider already is, which manoeuvre that is, and the
    // next few. The arithmetic lives in Directions so it is unit-tested instead of eyeballed.
    val steps = route?.steps.orEmpty()
    val travelled = remember(route, origin) {
        route?.points?.let { Directions.progressMetres(it, origin) } ?: 0.0
    }
    val currentStep = remember(steps, travelled) { Directions.current(steps, travelled) }
    val upcomingSteps = remember(steps, travelled) { Directions.upcoming(steps, travelled, 3) }
    // Guidance is only true while the rider is on the line: 3,5 km off-route the card used to keep
    // announcing turns they are nowhere near. Off the route it says so and offers a recalculation.
    val offRouteM = remember(route, origin) {
        route?.points?.let { Directions.distanceToRouteMetres(it, origin) } ?: 0.0
    }
    val offRoute = offRouteM > Directions.OFF_ROUTE_M
    // The navigation screen speaks the same departure hour the preview was planned for.
    // remember() must be called unconditionally: doing it inside the if changed the slot order and
    // crashed the screen on the first recomposition.
    val nowHourNav = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val plannedHour = if (state.departHour < 0) nowHourNav else state.departHour
    val plannedLabel = route?.let { r ->
        val baseForMode = when (state.routeMode) {
            com.example.arahin.data.Motorcycle.MODE ->
                com.example.arahin.data.Motorcycle.estimate(r).durationSeconds
            com.example.arahin.data.Routing.MODE_WALK ->
                com.example.arahin.data.Routing.walkDurationSeconds(r.distanceMeters)
            else -> r.durationSeconds
        }
        com.example.arahin.data.Traffic.minutesLabel(
            com.example.arahin.data.Traffic.durationSeconds(baseForMode, plannedHour),
        )
    } ?: "..."
    // The camera follows a point part-way along the real route, so the line runs "up" the map.
    val camera = route?.points?.let { points ->
        // Brackets matter: `points.size / 3.coerceAtLeast(1)` clamps the 3, not the quotient, which
        // indexes past the end for short routes.
        points[(points.size / 3).coerceIn(0, points.size - 1)]
    } ?: origin
    val mapView = com.example.arahin.design.rememberMapViewState(
        camera.first, camera.second, (13f + (state.zoom - 1f) * 3f).coerceIn(12f, 18f),
    )
    var mapTouched by remember { mutableStateOf(false) }
    LaunchedEffect(camera, mapTouched) {
        if (!mapTouched) {
            mapView.lat = camera.first
            mapView.lng = camera.second
        }
    }
    BackdropHost(
        backdrop = {
            OsmMap(
                modifier = Modifier.fillMaxSize(),
                view = mapView,
                onUserGesture = { mapTouched = true },
                markers = listOfNotNull(
                    destination.latLng()?.let {
                        com.example.arahin.design.MapMarker(
                            destination.id, it.first, it.second, p.terra,
                            icon = com.example.arahin.data.CategoryIcons.iconFor(destination.category),
                        )
                    },
                    com.example.arahin.design.MapMarker(
                        "origin", origin.first, origin.second, p.green, icon = "you",
                    ),
                ),
                route = route?.points ?: emptyList(),
                routeColor = p.green,
            )
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            StatusBar()
            ForestTile(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(88.dp)) {
                Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x29FAFAF7)),
                        contentAlignment = Alignment.Center,
                    ) { VIcon("arrowUp", 24.dp, Color(0xFFFAFAF7), 2.2f) }
                    HSpace(14.dp)
                    Column {
                        Text(
                            // Same hour as the preview, so the two screens never disagree.
                            "${destination.name} · ${plannedLabel} · ${route?.distanceLabel ?: "…"}",
                            tabular(11), Color(0xFFE5EBDD), maxLines = 1, softWrap = false,
                        )
                        Text(
                            if (routed) "Mengikuti rute nyata" else "Perkiraan rute (offline)",
                            tabular(17, FontWeight.Bold, 1.2f), Color(0xFFFAFAF7),
                        )
                    }
                }
            }
            if (offRoute) {
                OffRouteCard(
                    metresAway = offRouteM,
                    onRecalculate = { recalculate++ },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                )
                VSpace(6.dp)
            } else currentStep?.let { (step, left) ->
                ManoeuvreCard(step, left, Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                VSpace(6.dp)
            }
            Box(Modifier.fillMaxWidth().padding(end = 16.dp), contentAlignment = Alignment.CenterEnd) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircleGlassButton("crosshair", 44.dp, 18.dp, sheet = true, tint = p.metric) { onNavigate("12") }
                    CircleGlassButton("plus", 44.dp, 18.dp, sheet = true) {
                        state.zoom = if (state.zoom >= 2f) 1f else state.zoom + 0.5f
                    }
                    CircleGlassButton("route", 44.dp, 18.dp, sheet = true) { onNavigate("08") }
                }
            }
            Grow()
            GlassSheet(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(28.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Tujuan", tabular(12), p.ink2)
                            Text(destination.shortName, tabular(18, FontWeight.Bold), maxLines = 1, softWrap = false)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                plannedLabel + " ETA",
                                tabular(18, FontWeight.Bold), p.metric,
                            )
                            Text(
                                "${route?.distanceLabel ?: "…"} dari lokasimu",
                                tabular(12), p.ink2,
                            )
                        }
                    }
                    if (upcomingSteps.isNotEmpty() && !offRoute) {
                        VSpace(12.dp)
                        Box(Modifier.fillMaxWidth().height(1.dp).background(p.divider))
                        VSpace(8.dp)
                        upcomingSteps.forEachIndexed { index, step ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier.size(22.dp).clip(RoundedCornerShape(7.dp))
                                        .background(if (index == 0) p.green else p.sub),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    VIcon(
                                        Directions.icon(step), 13.dp,
                                        if (index == 0) p.ink1 else p.ink2, 2f,
                                    )
                                }
                                HSpace(10.dp)
                                Text(
                                    Directions.instruction(step),
                                    tabular(11), p.ink1,
                                    modifier = Modifier.weight(1f), maxLines = 1, softWrap = false,
                                )
                                Text(Directions.distanceLabel(step.distanceMeters), tabular(11), p.ink2)
                            }
                        }
                    } else if (route != null) {
                        // Be explicit rather than pretending: without manoeuvres the app can only
                        // follow the line on the map.
                        Text(
                            "Belokan belum bisa dihitung — ikuti garis rute di peta.",
                            tabular(10), p.ink2, modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                    Box(
                        Modifier.fillMaxWidth().padding(top = 14.dp).height(46.dp)
                            .clickable { onNavigate("04") }
                            .clip(RoundedCornerShape(14.dp)).background(p.terra),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Akhiri navigasi", tabular(15, FontWeight.SemiBold), Color(0xFFFAFAF7))
                    }
                }
            }
            HomeIndicator()
        }
    }
}
/** Test tag for the turn-by-turn card, so the instrumented test can assert on it. */
const val MANOEUVRE_TEST_TAG = "manoeuvre-card"

/** The instruction card: icon, sentence and the distance left on this stretch. */
@Composable
fun ManoeuvreCard(
    step: com.example.arahin.data.RouteStep,
    metresLeft: Double,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    Glass(modifier.testTag(MANOEUVRE_TEST_TAG), shape = RoundedCornerShape(20.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(p.sub),
                contentAlignment = Alignment.Center,
            ) { VIcon(Directions.icon(step), 20.dp, p.metric, 2f) }
            HSpace(12.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    Directions.instruction(step),
                    tabular(15, FontWeight.SemiBold, 1.25f), p.ink1, maxLines = 2,
                )
                Text(
                    Directions.aheadLabel(metresLeft),
                    tabular(11), p.ink2, Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/** Test tag for the off-route card, so a device test can assert the app admits it lost the route. */
const val OFF_ROUTE_TEST_TAG = "off-route-card"

/**
 * Shown instead of a manoeuvre when the position is far from the drawn route. Saying "kamu di luar rute"
 * is the honest answer; inventing a turn 3 km away is how a navigation app sends someone the wrong way.
 */
@Composable
fun OffRouteCard(
    metresAway: Double,
    onRecalculate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    Glass(modifier.testTag(OFF_ROUTE_TEST_TAG), shape = RoundedCornerShape(20.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(p.sub),
                contentAlignment = Alignment.Center,
            ) { VIcon("cloudOff", 20.dp, p.terra, 2f) }
            HSpace(12.dp)
            Column(Modifier.weight(1f)) {
                Text("Kamu di luar rute", tabular(15, FontWeight.SemiBold, 1.25f), p.ink1)
                Text(
                    "${Directions.distanceLabel(metresAway)} dari garis rute · kembali ke garis hijau " +
                        "atau hitung ulang",
                    tabular(11), p.ink2, Modifier.padding(top = 2.dp),
                )
            }
            HSpace(8.dp)
            SecondaryButton("Hitung ulang", Modifier.height(36.dp), height = 36.dp, fontSize = 11) {
                onRecalculate()
            }
        }
    }
}
