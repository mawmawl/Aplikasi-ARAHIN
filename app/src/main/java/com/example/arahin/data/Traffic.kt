package com.example.arahin.data

import java.util.Locale

/**
 * Departure-time estimation — the part of "smart transportation" that does not need a paid traffic feed.
 *
 * Honesty rules this file follows:
 *  - The multipliers below are an **assumption** (a typical weekday pattern for a mid-size Indonesian
 *    city), not measured traffic. The screen says so where the numbers appear, and the values live here
 *    so they can be replaced by a real feed (Google/TomTom/HERE) without touching the screens.
 *  - Nothing here invents a road: it only scales the duration the router returned for the trip.
 *  - The best departure window is computed from those same multipliers, so the advice never claims more
 *    precision than the model has.
 */
object Traffic {

    /** Multiplier applied to the router's duration, per hour of departure. */
    private val byHour = mapOf(
        0 to 0.85, 1 to 0.85, 2 to 0.85, 3 to 0.85, 4 to 0.85, 5 to 0.90,
        6 to 1.35, 7 to 1.45, 8 to 1.35, 9 to 1.05, 10 to 1.00, 11 to 1.05,
        12 to 1.15, 13 to 1.15, 14 to 1.05, 15 to 1.05,
        16 to 1.40, 17 to 1.50, 18 to 1.30, 19 to 1.10, 20 to 1.05, 21 to 1.05,
        22 to 0.95, 23 to 0.90,
    )

    /**
     * The departure hours the screen offers. The advice is computed over exactly this list, so the app can
     * never suggest an hour the user cannot choose — which it did while this held 09.00 and the chips did
     * not.
     */
    val offeredHours = listOf(7, 12, 17)

    /** The busiest of [hours], for the "versus the peak" figure in the advice line. */
    fun worstDeparture(baseSeconds: Double, hours: List<Int> = offeredHours): Pair<Int, Double>? {
        if (hours.isEmpty() || baseSeconds <= 0.0) return null
        val hour = hours.maxByOrNull { multiplier(it) } ?: return null
        return hour to durationSeconds(baseSeconds, hour)
    }

    /** The multiplier for [hour]; hours outside 0..23 fall back to the neutral value. */
    fun multiplier(hour: Int): Double = byHour[hour] ?: 1.0

    /** Duration for a trip that starts at [hour]. */
    fun durationSeconds(baseSeconds: Double, hour: Int): Double = baseSeconds * multiplier(hour)

    /**
     * How much of the hour's congestion each mode actually feels, as a fraction of the car's penalty.
     *
     * A pedestrian is caught in the same jam but is not slowed by it in the same way (and would read a
     * car's peak factor as nonsense: walking 13 km does not take 4 hours because it is 17.00), and a
     * motorcycle filters through traffic, so it takes roughly half the penalty. Multiplying every mode by
     * the car's factor — which the screen did — inflated walking by 50%: 181 minutes became 272.
     */
    fun sensitivity(mode: String): Double = when (mode) {
        Motorcycle.MODE -> 0.5
        Routing.MODE_WALK -> 0.0
        else -> 1.0
    }

    /** The hour-adjusted figure for one travel mode. */
    fun durationFor(mode: String, baseSeconds: Double, hour: Int): Double =
        baseSeconds * (1.0 + (multiplier(hour) - 1.0) * sensitivity(mode))

    /** True when the model considers [hour] a busy period, so the screen can label it as such. */
    fun isBusy(hour: Int): Boolean = multiplier(hour) >= 1.30

    /**
     * The quietest of [hours] for this trip, and its duration.
     *
     * @return hour and seconds; null when [hours] is empty.
     */
    fun bestDeparture(baseSeconds: Double, hours: List<Int> = offeredHours): Pair<Int, Double>? {
        if (hours.isEmpty() || baseSeconds <= 0.0) return null
        val hour = hours.minByOrNull { multiplier(it) } ?: return null
        return hour to durationSeconds(baseSeconds, hour)
    }

    /** "07.00" — Indonesian 24-hour clock, no "o'clock" wording. */
    fun hourLabel(hour: Int): String = String.format(Locale.GERMANY, "%02d.00", hour)

    /** Minutes shown the way the rest of the app speaks them. */
    fun minutesLabel(seconds: Double): String {
        val minutes = (seconds / 60.0).toInt()
        return if (minutes >= 60) "${minutes / 60} j ${minutes % 60} mnt" else "$minutes menit"
    }

    /**
     * How much longer the road route is than the straight line. A very high factor means the router had to
     * go around something (a river, a one-way system), which is worth showing instead of hiding.
     */
    fun detourFactor(routeMetres: Double, straightMetres: Double): Double =
        if (straightMetres <= 0.0) 1.0 else routeMetres / straightMetres

    /** "1,5× garis lurus" — the efficiency figure the route screen prints. */
    fun detourLabel(factor: Double): String =
        String.format(Locale.GERMANY, "%.1f", factor) + "× garis lurus"

    /** The single caveat shown next to these numbers, in the user's words. */
    const val MODEL_NOTE = "Jam sibuk = model, bukan data lalu lintas langsung."
}