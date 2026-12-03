package com.example.arahin

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.arahin.design.ArahinPalette
import com.example.arahin.design.DaylightPalette
import com.example.arahin.data.LocalArahinState
import com.example.arahin.data.rememberArahinState
import com.example.arahin.design.LocalFontFamily
import com.example.arahin.design.LocalPalette
import com.example.arahin.design.rememberPlusJakarta
import com.example.arahin.design.Text
import com.example.arahin.design.Ts
import com.example.arahin.screens.*
import kotlinx.coroutines.launch

/** Route ids — the same 22 ids as the FigCraft board, so the two stay comparable. */
object Routes {
    const val SPLASH = "01"
    const val ONB1 = "02A"
    const val ONB2 = "02B"
    const val ONB3 = "02C"
    const val LOGIN = "03"
    const val HOME = "04"
    const val EXPLORE = "05"
    const val SEARCH = "06"
    const val POI = "07"
    const val ROUTE = "08"
    const val NAV = "09"
    const val PLANNER = "10"
    const val TRIP = "11"
    const val MAP = "12"
    const val OFFLINE = "13"
    const val FAVORITES = "14"
    const val PROFILE = "15"
    const val HISTORY = "16"
    const val SETTINGS = "17"
    const val OFFLINE_STATE = "18A"
    const val EMPTY_FAV = "18B"
    const val EMPTY_TRIP = "18C"
    const val FUEL = "19"

    val all = listOf(
        SPLASH, ONB1, ONB2, ONB3, LOGIN, HOME, EXPLORE, SEARCH, POI, ROUTE, NAV,
        PLANNER, TRIP, MAP, OFFLINE, FAVORITES, PROFILE, HISTORY, SETTINGS,
        OFFLINE_STATE, EMPTY_FAV, EMPTY_TRIP, FUEL,
    )
}

@Composable
fun ArahinApp(startScreen: String? = null, @Suppress("UNUSED_PARAMETER") startTheme: String? = null) {
    // Light ("Daylight Frosted Glass") is the app theme; the dark glass palette is parked for later,
    // so the theme is fixed rather than switchable.
    val state = rememberArahinState()
    val nav = rememberNavController()
    val start = if (startScreen != null && startScreen in Routes.all) startScreen else Routes.SPLASH
    // Peminta izin lokasi dipasang di akar aplikasi, jadi dialog system bisa muncul sejak layar awal.
    val mintaIzinLokasi = com.example.arahin.screens.rememberLocationGate(state)

    CompositionLocalProvider(
        LocalPalette provides DaylightPalette,
        LocalFontFamily provides rememberPlusJakarta(),
        LocalArahinState provides state,
    ) {
        // The real system bars stay visible; the light theme needs dark icons.
        val view = LocalView.current
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
        }
        // Open the database and restore the session before the splash decides where to go.
        val context = LocalContext.current
        LaunchedEffect(Unit) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                state.attachDatabase(context.applicationContext)
            }
            // Distances are measured from the user's position, so try to have one before they open a
            // screen; the call is a no-op while the permission is still missing.
            state.refreshLocation(context.applicationContext)
            // Minta izin lokasi begitu aplikasi dibuka, bukan menunggu pengguna menekan "Gunakan
            // lokasi" di layar tertentu. Setelah izin tidak diberikan, Android sendiri yang berhenti
            // menampilkan dialog, dan tombol "Gunakan lokasi" di layar peta/BBM tetap tersedia.
            if (!state.locationPermission) mintaIzinLokasi()
        }
        // The position has to follow the user: a device that was in another town when the app started
        // must not keep measuring from there after the app comes back to the foreground.
        val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
        val locationScope = androidx.compose.runtime.rememberCoroutineScope()
        androidx.compose.runtime.DisposableEffect(lifecycle, state) {
            val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    locationScope.launch { state.refreshLocation(context.applicationContext) }
                }
            }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer) }
        }
        // Keep the user's choices (filters, saved places, switches) across launches.
        LaunchedEffect(state) {
            snapshotFlow {
                listOf(
                    state.corridor, state.exploreFilter, state.mapFilter, state.favFilter,
                    state.resultFilter, state.routeMode, state.plannerWindow, state.plannerStops,
                    state.plannerPrompt, state.gpsOn, state.avoidTolls, state.autoUpdate,
                    state.notifications, state.satellite, state.offlineDownloaded,
                    state.offlineAreas.toList(),
                    state.routePreference, state.transportMode, state.locationAccuracy,
                    state.language, state.favorites.toList(), state.facilities.toList(),
                    state.recents.toList(), state.selectedPoi, state.homeLabel, state.officeLabel,
                    // every field persist() writes has to be watched here, or it is only saved by
                    // accident — which is how the fuel gauge and the picked destinations got lost
                    state.fuelBars, state.fuelPicks.toList(),
                )
            }.collect { state.persist(context.applicationContext) }
        }
        // The system back gesture/button walks the stack, and falls back to each screen's parent
        // (deep-linked screens have nothing to pop, and "back = Home" is wrong for Settings).
        val entry by nav.currentBackStackEntryAsState()
        val route = entry?.destination?.route
        // Tumpukan navigasi dicatat di log: perilaku tombol kembali hanya bisa diperiksa dari sana,
        // karena dump layar emulator sering tertinggal satu layar di belakang animasi.
        androidx.compose.runtime.LaunchedEffect(route) {
            val tumpukan = nav.currentBackStack.value.mapNotNull { it.destination.route }
            android.util.Log.d("ArahinNav", "layar=$route tumpukan=${tumpukan.joinToString(">")}")
        }
        BackHandler(enabled = route != null && route != Routes.HOME && route != Routes.SPLASH) {
            if (!nav.popBackStack()) {
                nav.navigate(parents[route] ?: Routes.HOME) { launchSingleTop = true }
            }
        }
        // A requested start screen must win over the restored back stack: `rememberNavController`
        // brings back the last route, so launching with `--es screen 13` used to show whatever was on
        // screen before (which made screenshots and screen checks capture the wrong screen).
        LaunchedEffect(startScreen) {
            if (startScreen != null && startScreen in Routes.all && route != startScreen) {
                nav.navigate(startScreen) { launchSingleTop = true }
            }
        }
        Box(Modifier.fillMaxSize().background(DaylightPalette.baseTop)) {
            NavHost(
                navController = nav,
                startDestination = start,
                enterTransition = {
                    fadeIn(tween(220)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220))
                },
                exitTransition = { fadeOut(tween(150)) },
                popEnterTransition = { fadeIn(tween(200)) },
                popExitTransition = { fadeOut(tween(150)) },
            ) {
                Routes.all.forEach { id ->
                    composable(id) {
                        Screen(id) { target ->
                            if (target == "BACK") {
                                // Tombol kembali/X di layar harus menutup layar yang benar-benar
                                // dibuka sebelumnya. Kalau tidak ada yang bisa ditutup (layar dibuka
                                // langsung lewat tautan), pakai induk layarnya, jangan Beranda terus.
                                if (!nav.popBackStack()) {
                                    nav.navigate(parents[id] ?: Routes.HOME) { launchSingleTop = true }
                                }
                            } else if (target == Routes.HOME || target == Routes.SPLASH) {
                                // Masuk ke Beranda — setelah perkenalan, masuk, atau dari menu — tidak boleh
                                // menyisakan rangkaian layar perkenalan di belakangnya: tombol kembali dari
                                // Beranda jadi membawa pengguna ke layar pembuka lagi, bukan keluar aplikasi.
                                nav.navigate(target) {
                                    popUpTo(Routes.SPLASH) { inclusive = true }
                                    launchSingleTop = true
                                }
                            } else {
                                nav.navigate(target)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Where "back" goes when there is nothing left on the stack. */
private val parents = mapOf(
    "02A" to Routes.SPLASH, "02B" to Routes.ONB1, "02C" to Routes.ONB2, "03" to Routes.ONB3,
    "05" to Routes.HOME, "06" to Routes.HOME, "07" to Routes.EXPLORE, "08" to Routes.HOME,
    "09" to Routes.ROUTE, "10" to Routes.HOME, "11" to Routes.PLANNER, "12" to Routes.HOME,
    "13" to Routes.MAP, "14" to Routes.PROFILE, "15" to Routes.HOME, "16" to Routes.PROFILE,
    "17" to Routes.PROFILE, "18A" to Routes.OFFLINE, "18B" to Routes.FAVORITES,
    "18C" to Routes.TRIP, "19" to Routes.HOME,
)

/** Dispatches a route id to its screen composable. */
@Composable
fun Screen(id: String, onNavigate: (String) -> Unit) {
    when (id) {
        Routes.SPLASH -> Splash01(onNavigate)
        Routes.ONB1 -> Onboarding02A(onNavigate)
        Routes.ONB2 -> Onboarding02B(onNavigate)
        Routes.ONB3 -> Onboarding02C(onNavigate)
        Routes.LOGIN -> Login03(onNavigate)
        Routes.HOME -> Home04(onNavigate)
        Routes.EXPLORE -> Explore05(onNavigate)
        Routes.SEARCH -> SearchResults06(onNavigate)
        Routes.POI -> PoiDetail07(onNavigate)
        Routes.ROUTE -> RoutePreview08(onNavigate)
        Routes.NAV -> SmartNavigation09(onNavigate)
        Routes.PLANNER -> AiPlanner10(onNavigate)
        Routes.TRIP -> TripPlan11(onNavigate)
        Routes.MAP -> Map12(onNavigate)
        Routes.OFFLINE -> OfflineMaps13(onNavigate)
        Routes.FAVORITES -> Favorites14(onNavigate)
        Routes.PROFILE -> Profile15(onNavigate)
        Routes.HISTORY -> TripHistory16(onNavigate)
        Routes.SETTINGS -> Settings17(onNavigate)
        Routes.OFFLINE_STATE -> OfflineState18A(onNavigate)
        Routes.EMPTY_FAV -> EmptyFavorites18B(onNavigate)
        Routes.EMPTY_TRIP -> EmptyTripPlan18C(onNavigate)
        Routes.FUEL -> Fuel19(onNavigate)
        else -> NotImplemented(id, onNavigate)
    }
}

/** Plain fallback for a route without a screen; users never see internal route ids. */
@Composable
fun NotImplemented(id: String, onNavigate: (String) -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Layar tidak tersedia", Ts.h2)
            Text("Coba kembali ke halaman sebelumnya.", Ts.secondary)
        }
    }
}
