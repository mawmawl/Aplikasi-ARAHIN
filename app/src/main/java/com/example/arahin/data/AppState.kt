package com.example.arahin.data

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The mutable UI state the screens share, so taps actually change what is on screen: selected filter
 * chips, the route mode, saved places, switches, typed queries, offline download progress.
 *
 * One instance lives at the top of the app (see `ArahinApp`), is read through [LocalArahinState], and
 * is saved to [android.content.SharedPreferences] so a relaunch keeps the user's choices.
 */
/** Filter chips, in the order they appear. Kept here so a stored value can be validated on restore. */
private val EXPLORE_FILTERS = listOf("Sekitar", "Populer", "Café", "Wisata")
private val FAV_FILTERS = listOf("Semua", "Café", "Wisata", "Rute tersimpan")
private val RESULT_FILTERS = listOf("Semua", "Café", "Wisata", "Tersimpan")

class ArahinState {
    // 04 Home / 05 Explore / 12 Map / 14 Favorites filter chips
    var corridor by mutableStateOf("Semua")
    var exploreFilter by mutableStateOf(EXPLORE_FILTERS.first())
    var mapFilter by mutableStateOf("Semua")
    var favFilter by mutableStateOf(FAV_FILTERS.first())
    var resultFilter by mutableStateOf(RESULT_FILTERS.first())

    // 06 search — starts with the board's example query so the screen reads like the design
    var query by mutableStateOf("Baturaden")

    // 07 detail: saved places + which facility chips are on
    val favorites = mutableStateListOf("baturraden", "society")
    val facilities = mutableStateListOf("Parking", "Toilet")

    // 04 switches
    var gpsOn by mutableStateOf(true)

    // 08 route preview: which travel mode is selected
    var routeMode by mutableStateOf("Mobil")

    // 10 planner
    var plannerWindow by mutableStateOf("Setengah hari")
    var plannerStops by mutableStateOf(3)
    var plannerPrompt by mutableStateOf("Coffee & viewpoints")

    // 11 / 08 saved state
    var tripSaved by mutableStateOf(false)
    var routeSaved by mutableStateOf(false)

    // 13 offline maps: null = not downloading, else 0f..1f
    var downloadProgress by mutableStateOf<Float?>(null)
    var offlineDownloaded by mutableStateOf(true)

    /**
     * Paket area yang ubinnya sudah disimpan ke cache (id dari OfflineAreas). Isinya bertambah hanya
     * setelah ubin area itu benar-benar diunduh, jadi label "Tersimpan" di layar punya dasar.
     */
    val offlineAreas = mutableStateListOf<String>()

    fun areaTersimpan(id: String): Boolean = offlineAreas.contains(id)

    fun tandaiAreaTersimpan(id: String) {
        if (!offlineAreas.contains(id)) offlineAreas.add(id)
    }

    fun lupakanArea(id: String) {
        offlineAreas.remove(id)
    }

    // 12 map zoom + style + "my location" (not persisted: it is a live fix, not a preference)
    var locating by mutableStateOf(false)
    var locationText by mutableStateOf("Purwokerto (perkiraan)")
    var zoom by mutableStateOf(1f)
    var satellite by mutableStateOf(false)

    // 06 / 12 search: what the user looked at recently, and which place the map shows
    val recents = mutableStateListOf("rotigo", "kalimanah", "bumiayu", "smktelkom")
    var selectedPoi by mutableStateOf<String?>(null)
        private set

    /**
     * Memilih tujuan. Sesi navigasi yang menunjuk tempat lain sekaligus diakhiri: tanpa itu, kartu
     * Beranda terus menampilkan tujuan lama yang sudah ditinggalkan pengguna.
     */
    fun chooseDestination(poiId: String?) {
        selectedPoi = poiId
        if (navActiveId != null && navActiveId != poiId) stopNavigation()
    }
    var homeLabel by mutableStateOf("Setel lokasi")
    var officeLabel by mutableStateOf("Setel lokasi")

    // 17 settings
    var avoidTolls by mutableStateOf(true)
    var autoUpdate by mutableStateOf(true)
    var notifications by mutableStateOf(true)
    var routePreference by mutableStateOf("Fastest")
    var transportMode by mutableStateOf("Car")
    var locationAccuracy by mutableStateOf("High")
    var language by mutableStateOf("Indonesia")

    // 03 login / register — the form starts empty because the database decides what is valid
    var email by mutableStateOf("")
    var password by mutableStateOf("")

    // 19 fuel prediction. The model is stored per account at registration; the gauge reading is the
    // user's input each time and is remembered so reopening the screen keeps it.
    var accountVehicle by mutableStateOf("")
    var fuelBars by mutableStateOf(DEFAULT_FUEL_BARS)

    /**
     * The destinations the fuel screen compares, in the order the user picked them (the order matters:
     * the three-stop route follows it). Starts as the teacher's case study and survives a relaunch.
     */
    /**
     * Tujuan yang dibandingkan di layar Prediksi BBM. Dimulai kosong: setiap tujuan diisi pengguna
     * sendiri lewat pencarian, jadi tidak ada nama contoh yang muncul tanpa diminta.
     */
    val fuelPicks = mutableStateListOf<String>()

    /**
     * @return true when [id] is now picked. The list never grows past [Fuel.MAX_DESTINATIONS].
     *
     * Melepas tujuan terakhir diizinkan: daftar memang mulai kosong, dan layar sudah punya keadaan
     * kosong yang menyuruh pengguna memilih — jadi tidak ada jalan buntu.
     */
    fun toggleFuelPick(id: String): Boolean {
        if (fuelPicks.contains(id)) {
            fuelPicks.remove(id)
            return false
        }
        if (fuelPicks.size >= Fuel.MAX_DESTINATIONS) return false
        fuelPicks.add(id)
        return true
    }

    /** Lepas semua tujuan sekaligus. */
    fun clearFuelPicks() {
        fuelPicks.clear()
    }

    /** The picked places, resolved and in order; unknown ids are dropped rather than crashing. */
    fun fuelDestinations(): List<Poi> = fuelPicks.mapNotNull { placeById(it) }

    /**
     * Tujuan yang dibuka layar rute (08) dan navigasi (09).
     *
     * Satu sumber untuk ketiganya bersama kartu rute di Beranda. Sebelumnya kartu Beranda menulis
     * "Purwokerto → Baturraden" sebagai teks tetap, sementara layar rute memakai pilihan pengguna —
     * begitu lokasi HP menyala, kartu dan layar yang dibukanya menunjuk tujuan yang berbeda.
     */
    val navDestination: Poi get() = placeById(selectedPoi) ?: Pois.baturraden

    /**
     * Tujuan yang benar-benar dipilih pengguna, tanpa cadangan. Beranda memakai ini supaya tidak
     * menampilkan rute ke tempat yang tidak pernah dipilih.
     */
    val chosenDestination: Poi? get() = placeById(selectedPoi)

    /**
     * Navigasi yang sedang berjalan (dibuka dari "Mulai navigasi"). Beranda menampilkan tujuan ini,
     * jadi kartunya selalu menunjuk tempat yang sedang dinavigasi.
     */
    var navActiveId by mutableStateOf<String?>(null)
        private set

    /** Sisa jarak menurut rute yang sedang dipakai; diisi layar navigasi saat pengguna bergerak. */
    var navRemainingM by mutableStateOf<Double?>(null)
        private set

    val navActive: Poi? get() = placeById(navActiveId)

    fun startNavigation(poiId: String) {
        navActiveId = poiId
        navRemainingM = null
    }

    fun updateNavigationRemaining(remainingM: Double?) {
        navRemainingM = remainingM
    }

    fun stopNavigation() {
        navActiveId = null
        navRemainingM = null
    }

    /**
     * Ringkasan rute terakhir yang benar-benar dihitung layar rute, beserta titik awalnya.
     *
     * Titik awal disimpan sebagai koordinat, bukan hanya nama: pengguna yang sudah bergerak lebih dari
     * [RESUME_NEAR_M] tidak boleh melihat jarak dari posisi lamanya.
     */
    data class RouteResume(
        val poiId: String,
        val fromLat: Double,
        val fromLng: Double,
        val km: String,
        val minutes: String,
    )

    /**
     * Diisi layar rute setelah rutenya benar-benar terhitung. Beranda tidak menghitung rute sendiri,
     * jadi selama catatan ini belum ada atau tidak cocok dengan tujuan/titik awal sekarang, Beranda
     * tidak menampilkan jarak maupun waktu — lebih baik kosong daripada angka karangan.
     */
    var routeResume by mutableStateOf<RouteResume?>(null)
        private set

    fun noteRouteResume(poiId: String, km: String, minutes: String) {
        val from = origin
        routeResume = RouteResume(poiId, from.first, from.second, km, minutes)
    }

    /** Catatan rute yang masih berlaku untuk [poiId] dari posisi pengguna sekarang. */
    fun routeResumeFor(poiId: String): RouteResume? =
        routeResume?.takeIf { berlaku(it, poiId, origin) }

    fun isFavorite(id: String) = favorites.contains(id)

    fun toggleFavorite(id: String) {
        val user = currentUser
        if (user == null) {
            if (isFavorite(id)) favorites.remove(id) else favorites.add(id)
            return
        }
        // Signed in: the database is the source of truth, the list mirrors it.
        val nowSaved = database?.toggleSaved(user.id, id) ?: false
        if (nowSaved) {
            if (!favorites.contains(id)) favorites.add(id)
        } else {
            favorites.remove(id)
        }
    }

    /** Search history: most recent first, no duplicates, capped. */
    fun rememberSearch(id: String) {
        recents.remove(id)
        recents.add(0, id)
        while (recents.size > 6) recents.removeAt(recents.size - 1)
        database?.recordSearch(id)
    }

    fun toggleFacility(name: String) {
        if (facilities.contains(name)) facilities.remove(name) else facilities.add(name)
    }

    /** True when the typed credentials look usable, so the Log In button can enable itself. */
    val credentialsValid: Boolean
        get() = Auth.loginError(email, password) == null

    /** The model the prediction uses: the account's choice, or the demo's single model for a guest. */
    val fuelModel: String get() = accountVehicle.ifBlank { Fuel.vehicle.model }

    /**
     * The user's measured consumption, straight from their fill-up log. Null means "not measured
     * yet", and the screen then says it is using the conservative planning figure.
     */
    var personalConsumption by mutableStateOf<Double?>(null)
        private set

    var fuelLogCount by mutableStateOf(0)
        private set

    /** What the prediction actually uses: the measured figure when there is one. */
    val planningConsumption: Double
        get() = personalConsumption ?: Fuel.vehicle.planningKmPerLitre

    val consumptionLabel: String
        get() = Fuel.consumptionLabel(Fuel.vehicle, personalConsumption, fuelLogCount)

    // ------------------------------------------------------------------ live position
    /**
     * The device's position. Every distance in the app (fuel prediction, route preview, navigation,
     * map) is measured from [origin], so this is the single place a fix enters the app.
     */
    var userFix by mutableStateOf<Locations.Fix?>(null)
        private set

    var locationPermission by mutableStateOf(false)
        private set

    var locationBusy by mutableStateOf(false)
        private set

    /** Where distances are measured from: the user's fix when there is one, else the town centre. */
    val origin: Pair<Double, Double> get() = userFix?.pair ?: PURWOKERTO

    /** Short label for the origin, e.g. "Lokasi saya" or "Purwokerto (perkiraan)". */
    val originLabel: String
        get() = when {
            userFix?.fresh == true -> "Lokasi saya"
            userFix != null -> "Lokasi terakhir"
            else -> "Purwokerto (perkiraan)"
        }

    val originDetail: String
        get() = appContext?.let { Locations.label(it, userFix) } ?: originLabel

    /** Called after the permission dialog, and on start when permission is already granted. */
    suspend fun refreshLocation(context: Context) {
        val app = context.applicationContext
        locationPermission = Locations.hasPermission(app)
        if (!locationPermission) {
            userFix = null
            return
        }
        locationBusy = true
        userFix = withContext(Dispatchers.IO) { Locations.currentFix(app) }
        locationBusy = false
    }

    /** Whatever the user answered in the permission dialog. */
    fun noteLocationPermission(granted: Boolean) {
        locationPermission = granted
        if (!granted) userFix = null
    }

    /** Everything worth keeping across launches. */
    fun persist(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("corridor", corridor)
            .putString("exploreFilter", exploreFilter)
            .putString("mapFilter", mapFilter)
            .putString("favFilter", favFilter)
            .putString("resultFilter", resultFilter)
            .putString("routeMode", routeMode)
            .putString("plannerWindow", plannerWindow)
            .putInt("plannerStops", plannerStops)
            .putString("plannerPrompt", plannerPrompt)
            .putBoolean("gpsOn", gpsOn)
            .putBoolean("avoidTolls", avoidTolls)
            .putBoolean("autoUpdate", autoUpdate)
            .putBoolean("notifications", notifications)
            .putBoolean("satellite", satellite)
            .putBoolean("offlineDownloaded", offlineDownloaded)
            .putString("offlineAreas", offlineAreas.joinToString(","))
            .putString("routePreference", routePreference)
            .putString("transportMode", transportMode)
            .putString("locationAccuracy", locationAccuracy)
            .putString("language", language)
            .putString("selectedPoi", selectedPoi)
            .putString("homeLabel", homeLabel)
            .putString("officeLabel", officeLabel)
            .putInt("fuelBars", fuelBars)
            // comma-joined: the order of the picks is meaningful, a StringSet would lose it.
            // Kunci baru ("fuelPicksChosen") sengaja berbeda dari kunci lama: nilai lama bisa berisi
            // tiga tempat contoh yang dulu terisi otomatis, dan kalau ikut dipulihkan pengguna melihat
            // layar penuh dengan Rita/Arasta/Gacoan lalu hanya bisa menambah satu tempat (batas 4).
            .putString("fuelPicksChosen", fuelPicks.joinToString(","))
            .putStringSet("recents", recents.toSet())
            .putStringSet("favorites", favorites.toSet())
            .putStringSet("facilities", facilities.toSet())
            .apply()
    }

    /** Restore what [persist] stored; called once when the app starts. */
    fun restore(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        corridor = prefs.getString("corridor", corridor) ?: corridor
        exploreFilter = prefs.getString("exploreFilter", exploreFilter) ?: exploreFilter
        // Values stored by an older build are English ("Nearby"); fall back instead of showing nothing.
        if (exploreFilter !in EXPLORE_FILTERS) exploreFilter = EXPLORE_FILTERS.first()
        mapFilter = prefs.getString("mapFilter", mapFilter) ?: mapFilter
        favFilter = prefs.getString("favFilter", favFilter) ?: favFilter
        if (favFilter !in FAV_FILTERS) favFilter = FAV_FILTERS.first()
        resultFilter = prefs.getString("resultFilter", resultFilter) ?: resultFilter
        if (resultFilter !in RESULT_FILTERS) resultFilter = RESULT_FILTERS.first()
        routeMode = prefs.getString("routeMode", routeMode) ?: routeMode
        // Older builds stored "Car"/"Motorcycle"/"Walking"/"Transit"; keep only the two real modes.
        if (routeMode !in setOf("Mobil", "Motor", "Jalan kaki")) routeMode = "Mobil"
        plannerWindow = prefs.getString("plannerWindow", plannerWindow) ?: plannerWindow
        plannerStops = prefs.getInt("plannerStops", plannerStops)
        plannerPrompt = prefs.getString("plannerPrompt", plannerPrompt) ?: plannerPrompt
        gpsOn = prefs.getBoolean("gpsOn", gpsOn)
        avoidTolls = prefs.getBoolean("avoidTolls", avoidTolls)
        autoUpdate = prefs.getBoolean("autoUpdate", autoUpdate)
        notifications = prefs.getBoolean("notifications", notifications)
        satellite = prefs.getBoolean("satellite", satellite)
        offlineDownloaded = prefs.getBoolean("offlineDownloaded", offlineDownloaded)
        // Daftar area ditulis sebagai id yang dipisah koma; id yang tidak dikenal (paket lama)
        // diabaikan, bukan dianggap tersimpan.
        prefs.getString("offlineAreas", null)?.split(",")?.filter { it.isNotBlank() }?.forEach { id ->
            if (offlineAreas.none { it == id }) offlineAreas.add(id)
        }
        routePreference = prefs.getString("routePreference", routePreference) ?: routePreference
        transportMode = prefs.getString("transportMode", transportMode) ?: transportMode
        locationAccuracy = prefs.getString("locationAccuracy", locationAccuracy) ?: locationAccuracy
        language = prefs.getString("language", language) ?: language
        selectedPoi = prefs.getString("selectedPoi", selectedPoi)
        homeLabel = prefs.getString("homeLabel", homeLabel) ?: homeLabel
        officeLabel = prefs.getString("officeLabel", officeLabel) ?: officeLabel
        fuelBars = prefs.getInt("fuelBars", fuelBars)
        prefs.getString("fuelPicksChosen", null)?.split(",")?.filter { it.isNotBlank() }?.let { saved ->
            if (saved.isNotEmpty()) {
                fuelPicks.clear()
                fuelPicks.addAll(saved.take(Fuel.MAX_DESTINATIONS))
            }
        }
        prefs.getStringSet("recents", null)?.let { set ->
            if (set.isNotEmpty()) {
                val ordered = recents.filter { it in set } + set.filter { it !in recents }
                recents.clear(); recents.addAll(ordered)
            }
        }
        prefs.getStringSet("favorites", null)?.let { set ->
            favorites.clear(); favorites.addAll(set.sorted())
        }
        prefs.getStringSet("facilities", null)?.let { set ->
            facilities.clear(); facilities.addAll(set.sorted())
        }
    }


    // ------------------------------------------------------------- database
    /**
     * Local SQLite via [ArahinDb]: accounts, saved places, search history, trips and app flags.
     * Attached once at startup on a background thread; [booted] flips when it is ready so the splash
     * can wait for it instead of guessing.
     */
    private var database: ArahinDb? = null
    private var appContext: Context? = null

    var booted by mutableStateOf(false)
        private set

    /** The signed-in account, or null for a guest. */
    var currentUser by mutableStateOf<User?>(null)
        private set

    /** True once the user has finished (or skipped) the onboarding screens. */
    var onboardingDone by mutableStateOf(false)
        private set

    var registerMode by mutableStateOf(false)
    var name by mutableStateOf("")
    var authBusy by mutableStateOf(false)
    var authError by mutableStateOf<String?>(null)

    val loggedIn: Boolean get() = currentUser != null

    fun attachDatabase(context: Context) {
        val app = context.applicationContext
        appContext = app
        val db = database ?: ArahinDb(app).also { database = it }
        onboardingDone = db.state(ArahinDb.KEY_ONBOARDING_DONE) == "1"
        val userId = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_USER_ID, -1L)
        currentUser = if (userId > 0) db.userById(userId) else null
        accountVehicle = currentUser?.vehicle.orEmpty()
        currentUser?.let { syncFromDatabase(it) }
        // attachDatabase runs on an IO thread, so the log can be read directly here.
        loadConsumption()
        // Recent searches come back as the place ids the search screen understands.
        val history = db.searchHistory(RECENTS_KEPT)
        if (history.isNotEmpty()) {
            recents.clear()
            recents.addAll(history)
        }
        booted = true
    }

    private fun syncFromDatabase(user: User) {
        favorites.clear()
        favorites.addAll(database?.savedIds(user.id) ?: emptySet())
        homeLabel = database?.userLabel(user.id, "home").orEmpty().ifEmpty { "Setel lokasi" }
        officeLabel = database?.userLabel(user.id, "office").orEmpty().ifEmpty { "Setel lokasi" }
    }

    /** Called when the user taps Skip or the last onboarding CTA — never shown again afterwards. */
    fun finishOnboarding() {
        database?.putState(ArahinDb.KEY_ONBOARDING_DONE, "1")
        onboardingDone = true
    }

    /** @return an error message for the form, or null when the account was found. */
    suspend fun signIn(email: String, password: String): String? = withContext(Dispatchers.IO) {
        val db = database ?: return@withContext "Database belum siap"
        Auth.loginError(email, password)?.let { return@withContext it }
        val user = db.authenticate(email, password) ?: return@withContext "Email atau kata sandi salah"
        rememberSession(user.id)
        currentUser = user
        accountVehicle = user.vehicle
        syncFromDatabase(user)
        refreshConsumption()
        null
    }

    /** @return an error message for the form, or null when the account was created. */
    /** @param vehicle the model chosen in the registration form; stored on the account. */
    suspend fun signUp(
        name: String,
        email: String,
        password: String,
        vehicle: String = Fuel.vehicle.model,
    ): String? =
        withContext(Dispatchers.IO) {
            val db = database ?: return@withContext "Database belum siap"
            Auth.nameError(name)?.let { return@withContext it }
            Auth.emailError(email)?.let { return@withContext it }
            Auth.passwordError(password)?.let { return@withContext it }
            val id = db.createUser(name, email, password, vehicle)
                ?: return@withContext "Email sudah terdaftar — coba masuk"
            rememberSession(id)
            currentUser = db.userById(id)
            accountVehicle = currentUser?.vehicle.orEmpty()
            favorites.clear()
            refreshConsumption()
            null
        }

    fun signOut() {
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()
            ?.remove(KEY_USER_ID)?.apply()
        currentUser = null
        favorites.clear()
        recents.clear()
        email = ""
        password = ""
        name = ""
        authError = null
        accountVehicle = ""
        personalConsumption = null
        fuelLogCount = 0
    }

    private fun rememberSession(userId: Long) {
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()
            ?.putLong(KEY_USER_ID, userId)?.apply()
    }

    /**
     * Journeys the user actually started, newest first. Guests are recorded under id 0 so the screen
     * still works before signing in, and accounts stay separate.
     */
    fun recordTrip(origin: String, destination: String, distance: String, duration: String) {
        database?.addTrip(ownerId(), origin, destination, distance, duration)
    }

    fun tripHistory(): List<Trip> = database?.trips(ownerId()) ?: emptyList()

    // ------------------------------------------------------------------ fuel log

    fun fuelLogs(): List<FuelLog> = database?.fuelLogs(ownerId()) ?: emptyList()

    /**
     * Record one fill-up and refresh the consumption the prediction uses.
     *
     * @return an error message for the form, or null when it was stored.
     */
    suspend fun recordFuelLog(litres: Double, km: Double): String? = withContext(Dispatchers.IO) {
        val db = database ?: return@withContext "Database belum siap"
        val owner = ownerId()
        if (owner <= 0L) return@withContext "Masuk ke akun dulu supaya catatan tersimpan"
        if (litres <= 0.0) return@withContext "Isi liter harus lebih dari 0"
        if (km <= 0.0) return@withContext "Jarak tempuh harus lebih dari 0"
        val id = db.addFuelLog(owner, fuelModel, litres, km)
            ?: return@withContext "Angka tidak masuk akal — periksa liter dan jarak"
        refreshConsumption()
        if (id <= 0L) "Gagal menyimpan catatan" else null
    }

    /** Recompute the measured consumption from the log. Cheap enough to run on the calling thread. */
    private fun loadConsumption() {
        val db = database
        val owner = ownerId()
        if (db == null || owner <= 0L) {
            personalConsumption = null
            fuelLogCount = 0
            return
        }
        personalConsumption = db.averageConsumption(owner)
        fuelLogCount = db.fuelLogs(owner, 100).size
    }

    /** Suspending variant for the screens, which must not touch the database on the main thread. */
    suspend fun refreshConsumption() = withContext(Dispatchers.IO) { loadConsumption() }

    private fun ownerId(): Long = currentUser?.id ?: GUEST_ID

    fun searchHistory(): List<String> = database?.searchHistory(RECENTS_KEPT) ?: emptyList()

    fun logoutLabel(): String = if (loggedIn) "Keluar" else "Masuk"

    companion object {
        const val PREFS = "arahin_state"
        const val KEY_USER_ID = "userId"
        const val RECENTS_KEPT = 6
        const val GUEST_ID = 0L

        /** Half a tank: the middle of the gauge, so the screen opens on a useful example. */
        const val DEFAULT_FUEL_BARS = 3

        /** Jarak maksimum titik awal catatan rute (untuk kartu Beranda) dari posisi sekarang. */
        const val RESUME_NEAR_M = 50.0

        /**
         * Catatan rute masih bisa dipakai kalau tujuannya sama dan titik awalnya masih dekat posisi
         * sekarang. Dipisah dari [ArahinState] supaya bisa diuji tanpa memasang posisi palsu.
         */
        fun berlaku(catatan: RouteResume?, poiId: String, origin: Pair<Double, Double>): Boolean {
            if (catatan == null || catatan.poiId != poiId) return false
            return Routing.haversine(origin, catatan.fromLat to catatan.fromLng) <= RESUME_NEAR_M
        }

    }
}

val LocalArahinState = staticCompositionLocalOf { ArahinState() }

/** Remembers one [ArahinState] for the whole app and loads whatever the last run saved. */
@Composable
fun rememberArahinState(): ArahinState {
    val context = LocalContext.current
    return remember { ArahinState().also { it.restore(context.applicationContext) } }
}
