package com.example.arahin.data

import android.os.Build
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * One manoeuvre from OSRM: what to do, on which road, and how long this stretch is. Without these the
 * navigation screen can only say "follow the route", which is not navigation.
 */
data class RouteStep(
    val distanceMeters: Double,
    val type: String,
    val modifier: String,
    val roadName: String,
    val exit: Int = 0,
)

/** A computed route: real road geometry plus the numbers the UI shows. */
/** One stretch of road with the router's own time for it: the raw material for a speed model. */
data class RouteSegment(val distanceMeters: Double, val durationSeconds: Double) {
    /** km/h, guarded against a zero-length stretch. */
    val kmh: Double
        get() = if (durationSeconds <= 0.0) 0.0 else distanceMeters / durationSeconds * 3.6
}

data class RouteResult(
    val points: List<Pair<Double, Double>>,   // lat, lng
    val distanceMeters: Double,
    val durationSeconds: Double,
    val steps: List<RouteStep> = emptyList(),
    val segments: List<RouteSegment> = emptyList(),
) {
    val distanceLabel: String
        get() = if (distanceMeters >= 1000) {
            // Indonesian writes a decimal comma: "18,4 km". Locale.GERMANY is the closest stock locale that
            // formats that way; the URL builder below keeps Locale.US, where the dot is syntax, not style.
            String.format(Locale.GERMANY, "%.1f km", distanceMeters / 1000.0)
        } else {
            "${distanceMeters.toInt()} m"
        }

    val durationLabel: String
        get() {
            val minutes = (durationSeconds / 60.0).toInt()
            return if (minutes >= 60) "${minutes / 60} jam ${minutes % 60} mnt" else "$minutes menit"
        }
}

/**
 * Routing through an OSRM server (the public demo instance by default).
 *
 * OSRM returns real road geometry, so the map draws the path that actually exists and the distance /
 * ETA in the UI are computed, not typed in. When the server is unreachable the caller falls back to
 * the catalogue numbers — a route preview must never be blank.
 */
object Routing {
    private const val BASE = "https://router.project-osrm.org/route/v1"

    /**
     * OSRM profile per travel mode. The public demo server only serves the car profile, so every mode
     * asks for the road route and the on-foot time is estimated locally instead of pretending the
     * server answered it.
     */
    fun profileFor(mode: String): String = "driving"

    /** Urban walking pace, used for the on-foot estimate. */
    private const val FALLBACK_KMH = 32.0
    const val WALK_KMH = 4.5

    /** Seconds needed on foot for [distanceMeters] at [WALK_KMH]. */
    fun walkDurationSeconds(distanceMeters: Double): Double =
        if (distanceMeters <= 0.0) 0.0 else distanceMeters / (WALK_KMH * 1000.0 / 3600.0)

    /** True when the mode's time is estimated locally rather than returned by the router. */
    fun isEstimatedTime(mode: String): Boolean = mode == MODE_WALK

    const val MODE_DRIVE = "Mobil"
    const val MODE_WALK = "Jalan kaki"

    fun url(
        from: Pair<Double, Double>,
        to: Pair<Double, Double>,
        profile: String,
        steps: Boolean = false,
        segments: Boolean = false,
    ): String =
        String.format(
            Locale.US,
            "%s/%s/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson&steps=%s%s",
            BASE, profileFor(profile), from.second, from.first, to.second, to.first,
            steps.toString(),
            if (segments) "&annotations=duration,distance" else "",
        )

    /** Parse an OSRM response. Kept separate so it can be unit-tested without a network. */
    fun parse(body: String): RouteResult? {
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return null
        if (json.optString("code") != "Ok") return null
        val route = json.optJSONArray("routes")?.optJSONObject(0) ?: return null
        val coords = route.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return null
        val points = ArrayList<Pair<Double, Double>>(coords.length())
        for (i in 0 until coords.length()) {
            val pair = coords.optJSONArray(i) ?: continue
            points.add(pair.optDouble(1) to pair.optDouble(0))
        }
        if (points.isEmpty()) return null
        return RouteResult(
            points = points,
            distanceMeters = route.optDouble("distance"),
            durationSeconds = route.optDouble("duration"),
            steps = parseSteps(route),
            segments = parseSegments(route),
        )
    }

    /**
     * A route through every waypoint at once — this is how the fuel screen measures the real chain
     * "origin → Rita → Arasta → Gacoan → origin" instead of adding straight lines together.
     */
    fun urlThrough(points: List<Pair<Double, Double>>, profile: String): String {
        val path = points.joinToString(";") {
            String.format(Locale.US, "%.6f,%.6f", it.second, it.first)
        }
        return String.format(
            Locale.US,
            "%s/%s/%s?overview=full&geometries=geojson&steps=false",
            BASE, profileFor(profile), path,
        )
    }

    /** Per-stretch timing from `annotations`, empty when the request did not ask for it. */
    private fun parseSegments(route: JSONObject): List<RouteSegment> {
        val leg = route.optJSONArray("legs")?.optJSONObject(0) ?: return emptyList()
        val annotation = leg.optJSONObject("annotation") ?: return emptyList()
        val durations = annotation.optJSONArray("duration") ?: return emptyList()
        val distances = annotation.optJSONArray("distance") ?: return emptyList()
        val n = minOf(durations.length(), distances.length())
        val out = ArrayList<RouteSegment>(n)
        for (i in 0 until n) {
            out.add(RouteSegment(distances.optDouble(i), durations.optDouble(i)))
        }
        return out
    }

    /** Manoeuvres of the first leg; an empty list when the server did not send them. */
    private fun parseSteps(route: JSONObject): List<RouteStep> {
        val leg = route.optJSONArray("legs")?.optJSONObject(0) ?: return emptyList()
        val steps = leg.optJSONArray("steps") ?: return emptyList()
        val out = ArrayList<RouteStep>(steps.length())
        for (i in 0 until steps.length()) {
            val step = steps.optJSONObject(i) ?: continue
            val maneuver = step.optJSONObject("maneuver") ?: continue
            out.add(
                RouteStep(
                    distanceMeters = step.optDouble("distance"),
                    type = maneuver.optString("type"),
                    modifier = maneuver.optString("modifier"),
                    roadName = step.optString("name"),
                    exit = maneuver.optInt("exit"),
                ),
            )
        }
        return out
    }

    /** Blocking call — invoke from a background dispatcher. Returns null when anything fails. */
    fun route(
        from: Pair<Double, Double>,
        to: Pair<Double, Double>,
        mode: String,
        withSteps: Boolean = false,
        withSegments: Boolean = false,
    ): RouteResult? = fetch(url(from, to, mode, withSteps, withSegments))

    fun routeThrough(points: List<Pair<Double, Double>>, mode: String): RouteResult? {
        if (points.size < 2) return null
        return fetch(urlThrough(points, mode))
    }

    private fun fetch(address: String): RouteResult? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(address).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parse(body)
        } catch (e: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    /** Straight-line estimate, used when the routing server cannot be reached. */
    /** Straight line plus 25% when the router cannot be reached.
     *
     * The duration is always the *car* estimate, whatever mode is on screen: this route is the baseline
     * every mode derives from (walking time comes from [walkDurationSeconds], the motorcycle from its own
     * per-stretch model). Letting the mode choose the fallback speed — which the earlier version did —
     * turned the car's own estimate into a walking one: 12 km read as "4 j 1 mnt" for Mobil.
     */
    fun fallback(from: Pair<Double, Double>, to: Pair<Double, Double>): RouteResult {
        val metres = haversine(from, to) * 1.25  // roads are longer than the crow flies
        val metresPerSecond = FALLBACK_KMH * 1000.0 / 3600.0
        return RouteResult(listOf(from, to), metres, metres / metresPerSecond)
    }

    fun haversine(a: Pair<Double, Double>, b: Pair<Double, Double>): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(b.first - a.first)
        val dLng = Math.toRadians(b.second - a.second)
        val lat1 = Math.toRadians(a.first)
        val lat2 = Math.toRadians(b.first)
        val h = Math.sin(dLat / 2).let { it * it } +
            Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLng / 2).let { it * it }
        return 2 * r * Math.asin(Math.sqrt(h))
    }

    private val USER_AGENT = "ARAHIN-Android/1.1 (com.example.arahin) " +
        "(Android ${Build.VERSION.RELEASE})"
}

/**
 * Coordinates are written two ways in this app: the core destinations carry human-readable degrees
 * and minutes ("7°18'54"S 109°13'44"E") for the detail screen, the wider catalogue carries decimals.
 * Both have to become a lat/lng pair, or routing silently falls back to "0 m away".
 */
fun Poi.latLng(): Pair<Double, Double>? {
    val parts = coords.split(",")
    if (parts.size == 2) {
        val lat = parts[0].trim().toDoubleOrNull()
        val lng = parts[1].trim().toDoubleOrNull()
        if (lat != null && lng != null) return lat to lng
    }
    val dms = DMS.findAll(coords).toList()
    if (dms.size == 2) {
        val lat = dmsDegrees(dms[0])
        val lng = dmsDegrees(dms[1])
        if (lat != null && lng != null) return lat to lng
    }
    return null
}

private val DMS = Regex("""(\d+)\s*°\s*(\d+)\s*'\s*([0-9.]+)\s*"\s*([NSEWnsew])""")

private fun dmsDegrees(match: MatchResult): Double? {
    val degrees = match.groupValues[1].toDoubleOrNull() ?: return null
    val minutes = match.groupValues[2].toDoubleOrNull() ?: return null
    val seconds = match.groupValues[3].toDoubleOrNull() ?: return null
    val value = degrees + minutes / 60.0 + seconds / 3600.0
    return if (match.groupValues[4].uppercase() in listOf("S", "W")) -value else value
}

/** Purwokerto town centre — the origin used when the device has no location permission. */
val PURWOKERTO = -7.4249 to 109.2396
