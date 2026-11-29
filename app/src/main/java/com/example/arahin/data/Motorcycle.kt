package com.example.arahin.data

import java.util.Locale

/**
 * Motorcycle travel time — the honest interim while no server offers a motorcycle *route*.
 *
 * What is measured (fact): the free OSRM server ignores the profile in the URL — `car`, `bike`, `foot` and
 * `motorcycle` all return the identical car route and duration (checked for Purwokerto → Baturraden:
 * 13,59 km · 16,7 menit for every one of them). So there is no motorcycle path planning to be had here.
 *
 * What this file does instead: it keeps the road route and re-times it per stretch, from the router's own
 * per-stretch speed, using the way a motorcycle actually behaves in Indonesian traffic:
 *   · in congestion (car speed ≤ 30 km/jam) a bike filters through → 0,75 of the car's time;
 *   · on ordinary urban roads (30–55 km/jam) roughly the same → 0,95;
 *   · on fast arterials (> 55 km/jam) the bike is the slower vehicle → 1,15.
 * The ratios are an assumption, so the screen says the time is a model and that the line is still the car
 * line. It is still far more honest than showing the car's time under a "Motor" label.
 */
object Motorcycle {

    const val MODE = "Motor"

    /** Ratio applied to a stretch's car time, by the car speed on that stretch. */
    fun ratioFor(carKmh: Double): Double = when {
        carKmh <= 0.0 -> 1.0
        carKmh <= 30.0 -> 0.75
        carKmh <= 55.0 -> 0.95
        else -> 1.15
    }

    /** How much of the trip the model considers congested, useful as a one-line explanation. */
    data class Result(
        val durationSeconds: Double,
        val congestedMetres: Double,
        val totalMetres: Double,
        val usable: Boolean,
    ) {
        val congestedShare: Double
            get() = if (totalMetres <= 0.0) 0.0 else congestedMetres / totalMetres
    }

    /**
     * Motorcycle time for a route, stretch by stretch.
     *
     * When the server sent no per-stretch timing ([RouteResult.segments] empty) this returns
     * `usable = false` and the car's duration untouched: the app then shows the car figure under the
     * motorcycle label *and says* it could not be computed, instead of pretending.
     */
    fun estimate(route: RouteResult): Result {
        val segments = route.segments.filter { it.distanceMeters > 0.0 }
        if (segments.isEmpty()) {
            return Result(route.durationSeconds, 0.0, route.distanceMeters, usable = false)
        }
        var seconds = 0.0
        var congested = 0.0
        var total = 0.0
        for (segment in segments) {
            seconds += segment.durationSeconds * ratioFor(segment.kmh)
            total += segment.distanceMeters
            if (segment.kmh <= 30.0) congested += segment.distanceMeters
        }
        return Result(seconds, congested, total, usable = true)
    }

    /** "14 menit" — the same wording the rest of the app uses. */
    fun label(seconds: Double): String = Traffic.minutesLabel(seconds)

    /** "42% jalan padat" — why the motorcycle figure is what it is. */
    fun congestedLabel(result: Result): String =
        "${String.format(Locale.GERMANY, "%.0f", result.congestedShare * 100)}% jalan padat"

    /** The one caveat shown next to the motorcycle figure. */
    const val NOTE = "Waktu motor = model kecepatan per ruas; garis rute tetap jalur mobil."
}