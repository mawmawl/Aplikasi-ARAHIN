package com.example.arahin.data

import java.util.Locale

/**
 * Turns OSRM manoeuvres into instructions a rider can follow, and keeps track of which one is current.
 *
 * Everything here is pure: the phrasing, the distance along the route and the "which step now" choice
 * are unit-tested instead of being checked by squinting at a phone while riding.
 */
object Directions {

    /** The sentence shown on the navigation card, e.g. "Belok kiri ke Jalan Jenderal Sudirman". */
    fun instruction(step: RouteStep): String {
        val road = step.roadName.trim()
        val onto = if (road.isEmpty()) "" else " ke $road"
        val along = if (road.isEmpty()) "" else " di $road"
        return when (step.type) {
            "depart" -> if (road.isEmpty()) "Mulai perjalanan" else "Mulai dari $road"
            "arrive" -> "Tiba di tujuan"
            "turn" -> when (step.modifier) {
                "uturn" -> "Putar balik"
                "straight" -> "Lurus terus$along"
                "slight left" -> "Agak ke kiri$onto"
                "slight right" -> "Agak ke kanan$onto"
                "sharp left" -> "Tajam ke kiri$onto"
                "sharp right" -> "Tajam ke kanan$onto"
                "left" -> "Belok kiri$onto"
                "right" -> "Belok kanan$onto"
                else -> "Lanjutkan$along"
            }
            "end of road" -> when (step.modifier) {
                "left" -> "Di ujung jalan, belok kiri$onto"
                "right" -> "Di ujung jalan, belok kanan$onto"
                else -> "Di ujung jalan, lurus$along"
            }
            "new name" -> "Lanjutkan$along"
            "continue" -> when (step.modifier) {
                "left" -> "Tetap di kiri$onto"
                "right" -> "Tetap di kanan$onto"
                "uturn" -> "Putar balik"
                else -> "Lanjutkan$along"
            }
            "merge" -> "Gabung$onto"
            "on ramp" -> "Masuk jalur$onto"
            "off ramp" -> "Keluar jalur$onto"
            "fork" -> when (step.modifier) {
                "left", "slight left" -> "Ambil cabang kiri$onto"
                "right", "slight right" -> "Ambil cabang kanan$onto"
                else -> "Ambil cabang jalan$onto"
            }
            "roundabout", "rotary" -> {
                val exit = if (step.exit > 0) step.exit else 1
                "Masuk bundaran, keluar ke-$exit$onto"
            }
            "roundabout turn" -> "Di bundaran, belok$onto"
            "notification" -> if (road.isEmpty()) "Lanjutkan" else road
            else -> if (road.isEmpty()) "Lanjutkan" else "Lanjutkan$along"
        }
    }

    /** Which glyph belongs to a manoeuvre: the icon must match the sentence the driver reads. */
    fun icon(step: RouteStep): String = when (step.type) {
        "depart" -> "navigate"
        "arrive" -> "flag"
        "roundabout", "rotary", "roundabout turn" -> "roundabout"
        "turn" -> when (step.modifier) {
            "left", "slight left", "sharp left" -> "turnLeft"
            "right", "slight right", "sharp right" -> "turnRight"
            "uturn" -> "uturn"
            else -> "arrowUp"
        }
        "end of road", "fork", "merge", "on ramp", "off ramp" -> when (step.modifier) {
            "left", "slight left", "sharp left" -> "turnLeft"
            "right", "slight right", "sharp right" -> "turnRight"
            else -> "arrowUp"
        }
        "continue" -> when (step.modifier) {
            "left" -> "turnLeft"
            "right" -> "turnRight"
            "uturn" -> "uturn"
            else -> "arrowUp"
        }
        else -> "arrowUp"
    }

    /** "350 m" / "1,2 km" — the length of a stretch. */
    fun distanceLabel(metres: Double): String = when {
        metres < 1000.0 -> "${(metres / 10).toInt() * 10} m"
        else -> String.format(Locale.GERMANY, "%.1f", metres / 1000.0) + " km"
    }

    /** "dalam 350 m", "dalam 1,2 km", or "sekarang" when the manoeuvre is under 30 m away. */
    fun aheadLabel(metres: Double): String =
        if (metres <= 30.0) "sekarang" else "dalam " + distanceLabel(metres)

    /**
     * Metres already travelled along [points] when standing at [position]: the cumulative distance up
     * to the nearest route point. Good enough for "which turn am I on", and it needs no GPS heading.
     */
    fun progressMetres(points: List<Pair<Double, Double>>, position: Pair<Double, Double>): Double {
        if (points.size < 2) return 0.0
        var cumulative = 0.0
        var best = Double.MAX_VALUE
        var bestProgress = 0.0
        for (i in points.indices) {
            if (i > 0) cumulative += Routing.haversine(points[i - 1], points[i])
            val distance = Routing.haversine(points[i], position)
            if (distance < best) {
                best = distance
                bestProgress = cumulative
            }
        }
        return bestProgress
    }

    /**
     * The manoeuvre the driver is on, with the distance left on that stretch.
     *
     * @return null when the server sent no steps (the screen must then say so, not invent turns).
     */
    fun current(steps: List<RouteStep>, travelledMetres: Double): Pair<RouteStep, Double>? {
        if (steps.isEmpty()) return null
        var cumulative = 0.0
        for (step in steps) {
            cumulative += step.distanceMeters
            if (travelledMetres < cumulative) {
                return step to (cumulative - travelledMetres).coerceAtLeast(0.0)
            }
        }
        // Past the last stretch: the last step is still the one being finished.
        return steps.last() to 0.0
    }

    /** The steps still ahead of the driver, at most [limit]. */
    fun upcoming(steps: List<RouteStep>, travelledMetres: Double, limit: Int = 4): List<RouteStep> {
        if (steps.isEmpty()) return emptyList()
        var cumulative = 0.0
        val out = ArrayList<RouteStep>(limit)
        for (step in steps) {
            cumulative += step.distanceMeters
            if (cumulative > travelledMetres) {
                out.add(step)
                if (out.size >= limit) break
            }
        }
        return out
    }
}