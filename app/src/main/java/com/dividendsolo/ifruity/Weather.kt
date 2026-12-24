package com.dividendsolo.ifruity

import org.json.JSONException
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

/** What the header shows and what is asked of Open-Meteo. No Android classes, so it is tested without a phone. */
object Weather {
    const val UNKNOWN = "--°"
    const val REFRESH_MS = 30 * 60_000L
    const val KEEP_MS = 2 * 60 * 60_000L

    data class Reading(val celsius: Double, val at: Long)

    /** One decimal place is about 11 km: near enough for weather, too coarse to find a home. */
    fun url(latitude: Double, longitude: Double): String =
        String.format(Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.1f&longitude=%.1f&current=temperature_2m",
            latitude, longitude)

    fun parse(body: String): Double? = try {
        JSONObject(body).getJSONObject("current").getDouble("temperature_2m").takeIf { it.isFinite() }
    } catch (_: JSONException) {
        null
    }

    fun needsRefresh(reading: Reading?, now: Long): Boolean =
        reading == null || now - reading.at !in 0 until REFRESH_MS

    fun text(reading: Reading?, now: Long, fahrenheit: Boolean): String {
        if (reading == null || now - reading.at !in 0..KEEP_MS) return UNKNOWN
        val degrees = if (fahrenheit) reading.celsius * 9 / 5 + 32 else reading.celsius
        return "${degrees.roundToInt()}°"
    }
}
