package com.nothing.glassdock.widgets.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherEngineTest {

    @Test
    fun parseOpenMeteoResponse_extractsCurrentWeatherFields() {
        val sample = """
            {"latitude":23.81,"current_units":{"temperature_2m":"°C"},"current":{"time":"2026-12-11T14:00","interval":900,"temperature_2m":24.6,"relative_humidity_2m":58,"apparent_temperature":25.1,"is_day":1,"weather_code":2,"wind_speed_10m":11.4}}
        """.trimIndent()

        val parsed = WeatherEngine.parseOpenMeteoResponse(sample, nowMs = 12345L)
        assertNotNull(parsed)
        assertEquals(24.6, parsed!!.tempC, 0.01)
        assertEquals(25.1, parsed.feelsLikeC, 0.01)
        assertEquals(58, parsed.humidityPct)
        assertEquals(2, parsed.wmoCode)
        assertEquals(11.4, parsed.windKmh, 0.01)
        assertEquals(true, parsed.isDay)
    }

    @Test
    fun parseOpenMeteoResponse_returnsNullOnMalformedInput() {
        assertNull(WeatherEngine.parseOpenMeteoResponse("{}", 0L))
    }

    @Test
    fun mapWmoCode_and_formatTemperature() {
        assertEquals(WeatherGlyph.CLEAR_NIGHT to "CLEAR", WeatherEngine.mapWmoCode(0, isDay = false))
        assertEquals(WeatherGlyph.RAIN to "RAIN", WeatherEngine.mapWmoCode(63, isDay = true))
        assertEquals("77°", WeatherEngine.formatTemperature(25.0, useFahrenheit = true))
        assertEquals("25°", WeatherEngine.formatTemperature(25.0, useFahrenheit = false))
    }
}
