package com.dividendsolo.ifruity

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

class WeatherTest {
    private val now = 1_800_000_000_000L
    private val minute = 60_000L
    private val before = Locale.getDefault()

    @Before fun commaDecimals() = Locale.setDefault(Locale.GERMANY)
    @After fun restore() = Locale.setDefault(before)

    private fun read(celsius: Double, minutesAgo: Long = 0) = Weather.Reading(celsius, now - minutesAgo * minute)

    @Test fun `sends the position rounded to one decimal place`() {
        assertEquals("https://api.open-meteo.com/v1/forecast?latitude=12.3&longitude=-98.8&current=temperature_2m",
            Weather.url(12.34567, -98.76543))
    }

    @Test fun `reads the current temperature`() {
        assertEquals(-0.6, Weather.parse("""{"current":{"time":"x","temperature_2m":-0.6}}""")!!, 0.0)
    }

    @Test fun `an answer with no temperature is no reading`() {
        assertNull(Weather.parse("""{"error":true,"reason":"x"}"""))
        assertNull(Weather.parse("""{"current":{"temperature_2m":null}}"""))
        assertNull(Weather.parse("<html>"))
    }

    @Test fun `shows both units as whole degrees`() {
        assertEquals("31°", Weather.text(read(-0.6), now, fahrenheit = true))
        assertEquals("-1°", Weather.text(read(-0.6), now, fahrenheit = false))
        assertEquals("0°", Weather.text(read(-0.4), now, fahrenheit = false))
    }

    @Test fun `never makes a number up`() {
        assertEquals("--°", Weather.text(null, now, fahrenheit = true))
        assertEquals("--°", Weather.text(read(20.0, minutesAgo = 121), now, fahrenheit = true))
        assertEquals("--°", Weather.text(read(20.0, minutesAgo = -5), now, fahrenheit = true))
        assertEquals("68°", Weather.text(read(20.0, minutesAgo = 119), now, fahrenheit = true))
    }

    @Test fun `asks again after half an hour`() {
        assertTrue(Weather.needsRefresh(null, now))
        assertFalse(Weather.needsRefresh(read(20.0, minutesAgo = 29), now))
        assertTrue(Weather.needsRefresh(read(20.0, minutesAgo = 30), now))
        assertTrue(Weather.needsRefresh(read(20.0, minutesAgo = -5), now))
    }
}
