package com.dividendsolo.ifruity

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.location.LocationManagerCompat
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/** Reads the temperature where the phone is from Open-Meteo, and keeps the last reading. */
class WeatherSource(context: Context, private val onChange: () -> Unit) {

    private companion object {
        const val RETRY_MS = 2 * 60_000L
        const val LOCATION_WAIT_MS = 20_000L
        const val TIMEOUT_MS = 10_000
        const val FRESH_PLACE_MIN = 30L
        const val USABLE_PLACE_MIN = 6 * 60L
    }

    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("ifruity", Context.MODE_PRIVATE)
    private val main = Handler(Looper.getMainLooper())
    private var busy = false
    private var triedAt: Long? = null

    fun isAllowed(): Boolean =
        app.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun reading(): Weather.Reading? {
        if (!prefs.contains("weather_at")) return null
        return Weather.Reading(prefs.getFloat("weather_c", 0f).toDouble(), prefs.getLong("weather_at", 0))
    }

    /** Runs on the main thread. A failed read is tried again after RETRY_MS. */
    fun refreshIfOld() {
        val tried = triedAt
        if (busy || !isAllowed() || !Weather.needsRefresh(reading(), System.currentTimeMillis())) return
        if (tried != null && SystemClock.elapsedRealtime() - tried < RETRY_MS) return
        busy = true
        triedAt = SystemClock.elapsedRealtime()
        findPlace { place -> if (place == null) finish(null) else fetch(place) }
    }

    fun retryNow() {
        triedAt = null
        refreshIfOld()
    }

    private fun ageMinutes(place: Location) =
        TimeUnit.NANOSECONDS.toMinutes(SystemClock.elapsedRealtimeNanos() - place.elapsedRealtimeNanos)

    private fun findPlace(found: (Location?) -> Unit) {
        try {
            val manager = app.getSystemService(LocationManager::class.java)
            val last = manager.allProviders.mapNotNull {
                try { manager.getLastKnownLocation(it) } catch (_: SecurityException) { null }
            }.minByOrNull { ageMinutes(it) }
            if (last != null && ageMinutes(last) < FRESH_PLACE_MIN) return found(last)
            val usable = last?.takeIf { ageMinutes(it) < USABLE_PLACE_MIN }
            val provider = listOf("fused", LocationManager.NETWORK_PROVIDER)
                .firstOrNull { it in manager.allProviders && manager.isProviderEnabled(it) }
                ?: return found(usable)
            val cancel = CancellationSignal()
            var answered = false
            val answer = { place: Location? ->
                if (!answered) {
                    answered = true
                    found(place ?: usable)
                }
            }
            LocationManagerCompat.getCurrentLocation(manager, provider, cancel, app.mainExecutorCompat()) { answer(it) }
            main.postDelayed({ if (!answered) { cancel.cancel(); answer(null) } }, LOCATION_WAIT_MS)
        } catch (_: SecurityException) {
            found(null)
        } catch (e: Exception) {
            Log.w("iFruity", "No location for the weather: ${e.javaClass.simpleName}")
            found(null)
        }
    }

    private fun Context.mainExecutorCompat() = androidx.core.content.ContextCompat.getMainExecutor(this)

    private fun fetch(place: Location) {
        val url = Weather.url(place.latitude, place.longitude)
        Thread {
            val celsius = try {
                val connection = URL(url).openConnection() as HttpURLConnection
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                try {
                    if (connection.responseCode == 200)
                        Weather.parse(connection.inputStream.bufferedReader().use { it.readText() })
                    else null
                } finally {
                    connection.disconnect()
                }
            } catch (e: Exception) {
                Log.w("iFruity", "Weather read failed: ${e.javaClass.simpleName}")
                null
            }
            main.post { finish(celsius) }
        }.start()
    }

    private fun finish(celsius: Double?) {
        busy = false
        if (celsius == null) return
        prefs.edit().putFloat("weather_c", celsius.toFloat())
            .putLong("weather_at", System.currentTimeMillis()).apply()
        onChange()
    }
}
