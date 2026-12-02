package com.example.arahin.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * "Where am I", without Play Services.
 *
 * [currentFix] asks the platform for a *fresh* position (GPS first, then network) and falls back to the
 * last known one when nothing arrives in time — distances are computed from the user's real position,
 * so a cached fix from another town would be worse than admitting the fix is stale.
 */
object Locations {

    /** A position, plus whether it is fresh and how accurate the platform says it is. */
    data class Fix(
        val lat: Double,
        val lng: Double,
        val accuracyM: Float?,
        val fresh: Boolean,
    ) {
        val pair: Pair<Double, Double> get() = lat to lng
    }

    private val permissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    )

    fun hasPermission(context: Context): Boolean = permissions.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    fun manager(context: Context): LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    /** True when at least one provider is switched on, i.e. the fix can actually improve. */
    fun providersEnabled(context: Context): Boolean =
        enabledProviders(context).isNotEmpty()

    private fun enabledProviders(context: Context): List<String> {
        val manager = manager(context) ?: return emptyList()
        return listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        ).filter { provider -> runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false) }
    }

    /** The cached fix, or null when nothing is cached yet. */
    fun lastKnownFix(context: Context): Fix? {
        if (!hasPermission(context)) return null
        val manager = manager(context) ?: return null
        val fix = manager.getProviders(true).asSequence()
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time } ?: return null
        return Fix(fix.latitude, fix.longitude, fix.accuracy, fresh = false)
    }

    fun lastKnown(context: Context): Pair<Double, Double>? = lastKnownFix(context)?.pair

    /**
     * Ask for a fresh fix and wait up to [timeoutMs]. Blocking: call it from a background dispatcher.
     * Returns the last known fix when no provider answers, so the caller can still say where it thinks
     * the user is — and [Fix.fresh] tells it not to pretend otherwise.
     */
    fun currentFix(context: Context, timeoutMs: Long = 8000L): Fix? {
        if (!hasPermission(context)) return null
        val manager = manager(context) ?: return lastKnownFix(context)
        val providers = enabledProviders(context)
        if (providers.isEmpty()) return lastKnownFix(context)

        val latch = CountDownLatch(1)
        val received = AtomicReference<Location?>(null)
        // getCurrentLocation() memanggil consumer dengan null ketika tidak ada posisi (GPS mati, di dalam
        // ruangan, atau provider kehabisan waktu). Parameter wajib nullable: kalau tidak, Kotlin melempar
        // NullPointerException sebelum baris kita sempat jalan — itulah yang membuat aplikasi tertutup sendiri.
        val pending = AtomicInteger(providers.size)
        val consumer: (Location?) -> Unit = { location ->
            if (location != null) received.set(location)
            val sisa = pending.decrementAndGet()
            if (location != null || sisa <= 0) latch.countDown()
        }
        val cancel = CancellationSignal()
        var listener: LocationListener? = null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val executor = ContextCompat.getMainExecutor(context)
                providers.forEach { provider ->
                    runCatching { manager.getCurrentLocation(provider, cancel, executor, consumer) }
                }
                latch.await(timeoutMs, TimeUnit.MILLISECONDS)
            } else {
                val single = object : LocationListener {
                    override fun onLocationChanged(location: Location) = consumer(location)
                }
                listener = single
                providers.forEach { provider ->
                    runCatching { manager.requestSingleUpdate(provider, single, Looper.getMainLooper()) }
                }
                latch.await(timeoutMs, TimeUnit.MILLISECONDS)
            }
        } catch (e: Exception) {
            // Permission revoked mid-flight, provider died: the cached fix is still better than nothing.
        } finally {
            cancel.cancel()
            listener?.let { runCatching { manager.removeUpdates(it) } }
        }
        val fix = received.get() ?: return lastKnownFix(context)
        return Fix(fix.latitude, fix.longitude, fix.accuracy, fresh = true)
    }

    /** "Lokasi saya · -7.4249, 109.2396", or a readable reason why there is none. */
    fun label(context: Context, fix: Fix?): String {
        if (!hasPermission(context)) return "Izin lokasi belum diberikan"
        if (fix == null) return "Menunggu sinyal lokasi"
        val lat = String.format(Locale.US, "%.4f", fix.lat)
        val lng = String.format(Locale.US, "%.4f", fix.lng)
        val accuracy = fix.accuracyM?.let { " · ±${it.toInt()} m" }.orEmpty()
        return (if (fix.fresh) "Lokasi saya · " else "Lokasi terakhir · ") + "$lat, $lng$accuracy"
    }

    /** Label for the old call site that only had a context. */
    fun lastKnownLabel(context: Context): String = label(context, lastKnownFix(context))
}
