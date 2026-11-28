package com.example.arahin.data

import java.util.Locale

/**
 * The one vehicle this demo predicts for.
 *
 * Numbers are the published Honda Vario 125 figures: tank 5,5 L (same for the old and new model) and
 * an AHM economy claim of up to 59,7 km/L. The prediction deliberately plans with a lower figure —
 * 45 km/L — because the economy test is not real Purwokerto riding (stop-and-go, two-up, uphill
 * toward Baturraden). Predicting with the marketing number would let the app cheerfully send someone
 * up a mountain on fumes.
 */
data class Vehicle(
    val model: String,
    val tankLitres: Double,
    val gaugeSegments: Int,
    val planningKmPerLitre: Double,
    val claimKmPerLitre: Double,
) {
    /** One gauge segment ≈ this many litres; the bottom one is what flashes (the "reserve"). */
    val litresPerSegment: Double get() = tankLitres / gaugeSegments
}

/** How the available fuel compares with the fuel a trip needs. */
enum class FuelVerdict { SAFE, TIGHT, NOT_ENOUGH }

/**
 * Fuel maths, kept as pure functions so `FuelTest` can check the numbers without a device: the bar
 * input, the reachable distance, the verdict thresholds and the station ranking.
 */
object Fuel {

    /**
     * The single model the demo supports (one model keeps the prediction honest — the teacher asked
     * for exactly that). Segment count is the digital gauge's six bars; 0 bars means the gauge is
     * empty and the engine is about to stop.
     */
    val vehicle = Vehicle(
        model = "Honda Vario 125",
        tankLitres = 5.5,
        gaugeSegments = 6,
        planningKmPerLitre = 45.0,
        claimKmPerLitre = 59.7,
    )

    /** Extra distance required before the app calls a trip comfortable, not merely possible. */
    const val SAFETY_MARGIN = 1.3

    /** How many destinations the comparison screen may hold: four still fits on one screen. */
    const val MAX_DESTINATIONS = 4

    /** Litres left for a gauge reading. The gauge is linear, which is an approximation. */
    fun litres(v: Vehicle, bars: Int): Double =
        v.litresPerSegment * bars.coerceIn(0, v.gaugeSegments)

    /**
     * Distance the remaining fuel covers. [kmPerLitre] is the user's *measured* consumption once they
     * have logged a fill-up, and the conservative planning figure otherwise.
     */
    fun reachableKm(v: Vehicle, bars: Int, kmPerLitre: Double = v.planningKmPerLitre): Double =
        litres(v, bars) * usableConsumption(v, kmPerLitre)

    /** Fuel a distance needs at [kmPerLitre] (defaults to the planning figure). */
    fun litresNeeded(v: Vehicle, km: Double, kmPerLitre: Double = v.planningKmPerLitre): Double =
        (km / usableConsumption(v, kmPerLitre)).coerceAtLeast(0.0)

    /**
     * A measured consumption is trusted, but only inside a sane band: a mistyped fill-up (10 km over
     * 5 L) must not turn the prediction into fiction.
     */
    fun usableConsumption(v: Vehicle, kmPerLitre: Double): Double =
        if (kmPerLitre in 15.0..90.0) kmPerLitre else v.planningKmPerLitre

    /** The bottom segment flashing — the condition the teacher described as "kelap-kelip". */
    fun blinking(v: Vehicle, bars: Int): Boolean = bars <= 1

    /**
     * The verdict for [km] with [bars] left. Needs a 30 % margin to be called safe and any shortfall
     * at all is "not enough": a prediction that says "just about" is how people end up pushing a
     * motorbike.
     */
    fun verdict(
        v: Vehicle,
        bars: Int,
        km: Double,
        kmPerLitre: Double = v.planningKmPerLitre,
    ): FuelVerdict {
        if (km <= 0.0) return FuelVerdict.SAFE
        val needed = litresNeeded(v, km, kmPerLitre)
        val available = litres(v, bars)
        return when {
            available >= needed * SAFETY_MARGIN -> FuelVerdict.SAFE
            available >= needed -> FuelVerdict.TIGHT
            else -> FuelVerdict.NOT_ENOUGH
        }
    }

    fun verdictLabel(verdict: FuelVerdict): String = when (verdict) {
        FuelVerdict.SAFE -> "Aman"
        FuelVerdict.TIGHT -> "Mejepit"
        FuelVerdict.NOT_ENOUGH -> "Tidak cukup"
    }

    fun verdictDetail(
        v: Vehicle,
        bars: Int,
        km: Double,
        kmPerLitre: Double = v.planningKmPerLitre,
    ): String = when (verdict(v, bars, km, kmPerLitre)) {
        FuelVerdict.SAFE -> "Sisa bensin masih di atas kebutuhan"
        FuelVerdict.TIGHT -> "Sampai, tapi tanpa cadangan"
        // num(), not litresFormat(): the message already carries the unit, and "0,03 L L" is how the
        // double unit reached the screen the first time.
        FuelVerdict.NOT_ENOUGH ->
            "Kekurangan ${num(litresNeeded(v, km, kmPerLitre) - litres(v, bars))} L"
    }

    /** "2,75 L" — comma decimal, because the rest of the app is Indonesian. */
    fun litresFormat(value: Double): String = num(value) + " L"

    /** "59,7" — a bare number with the Indonesian decimal comma. */
    fun num(value: Double): String = String.format(Locale.GERMANY, "%.1f", value)

    /** "43,1 km/L (data 3 pengisian)" or "estimasi 45 km/L" — the screen must never hide which. */
    fun consumptionLabel(v: Vehicle, kmPerLitre: Double?, fillUps: Int): String =
        if (kmPerLitre == null) {
            "estimasi ${v.planningKmPerLitre.toInt()} km/L"
        } else {
            "${num(kmPerLitre)} km/L · data $fillUps pengisian"
        }

    fun kmFormat(value: Double): String =
        if (value >= 10) String.format(Locale.GERMANY, "%.0f km", value)
        else String.format(Locale.GERMANY, "%.1f km", value)

    /**
     * The stations worth checking with a real route: the [limit] closest by straight line. Routing
     * to all of them would hammer the public OSRM demo server, and a station that is 4 km away as
     * the crow flies never wins against one that is 1 km away.
     */
    fun nearestCandidates(
        from: Pair<Double, Double>,
        stations: List<Poi>,
        limit: Int = 4,
    ): List<Poi> = stations
        .mapNotNull { poi -> poi.latLng()?.let { poi to Routing.haversine(from, it) } }
        .sortedBy { it.second }
        .take(limit)
        .map { it.first }

    /** Picks the station with the shortest *road* distance from [distances]; null when none routed. */
    fun bestStation(distances: List<Pair<Poi, Double>>): Pair<Poi, Double>? =
        distances.filter { it.second > 0.0 }.minByOrNull { it.second }
}
