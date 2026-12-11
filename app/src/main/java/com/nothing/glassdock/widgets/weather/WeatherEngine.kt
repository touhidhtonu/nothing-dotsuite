package com.nothing.glassdock.widgets.weather

import java.util.Locale
import kotlin.math.roundToInt

enum class WeatherCity(val label: String, val lat: Double, val lon: Double) {
    DHAKA("Dhaka", 23.8103, 90.4125),
    CHITTAGONG("Chittagong", 22.3569, 91.7832),
    SYLHET("Sylhet", 24.8949, 91.8687),
    LONDON("London", 51.5072, -0.1276),
    RIYADH("Riyadh", 24.7136, 46.6753),
    CUSTOM("Custom", 23.8103, 90.4125)
}

enum class WeatherGlyph {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    STORM,
    SNOW
}

data class WeatherSnapshot(
    val tempC: Double = 27.0,
    val feelsLikeC: Double = 29.0,
    val humidityPct: Int = 62,
    val windKmh: Double = 9.0,
    val wmoCode: Int = 0,
    val isDay: Boolean = true,
    val fetchedEpochMs: Long = 0L,
    val isCached: Boolean = false
)

/**
 * Pure Open-Meteo response parser, WMO weather glyph mapper, and unit formatter.
 * Zero Android dependencies so JVM unit tests run reliably offline.
 */
object WeatherEngine {

    fun buildOpenMeteoUrl(lat: Double, lon: Double): String {
        val safeLat = lat.coerceIn(-89.9, 89.9)
        val safeLon = lon.coerceIn(-180.0, 180.0)
        return String.format(
            Locale.ENGLISH,
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m&timezone=auto",
            safeLat,
            safeLon
        )
    }

    fun mapWmoCode(code: Int, isDay: Boolean): Pair<WeatherGlyph, String> {
        return when (code) {
            0 -> (if (isDay) WeatherGlyph.CLEAR_DAY else WeatherGlyph.CLEAR_NIGHT) to "CLEAR"
            1, 2 -> WeatherGlyph.PARTLY_CLOUDY to "PARTLY CLOUDY"
            3 -> WeatherGlyph.CLOUDY to "OVERCAST"
            45, 48 -> WeatherGlyph.FOG to "MIST / FOG"
            in 51..67, in 80..82 -> WeatherGlyph.RAIN to "RAIN"
            in 71..77, 85, 86 -> WeatherGlyph.SNOW to "SNOW"
            in 95..99 -> WeatherGlyph.STORM to "THUNDERSTORM"
            else -> WeatherGlyph.CLOUDY to "CLOUDY"
        }
    }

    fun formatTemperature(tempC: Double, useFahrenheit: Boolean): String {
        val value = if (useFahrenheit) tempC * 9.0 / 5.0 + 32.0 else tempC
        return "${value.roundToInt()}°"
    }

    fun parseOpenMeteoResponse(json: String, nowMs: Long): WeatherSnapshot? {
        val currentIdx = json.indexOf("\"current\"")
        if (currentIdx < 0) return null
        val objStart = json.indexOf('{', currentIdx)
        val objEnd = json.indexOf('}', objStart.coerceAtLeast(0))
        if (objStart < 0 || objEnd <= objStart) return null
        val block = json.substring(objStart, objEnd + 1)

        fun extractNumber(key: String): Double? {
            val regex = Regex("\"$key\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)")
            return regex.find(block)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        }

        val temp = extractNumber("temperature_2m") ?: return null
        val feels = extractNumber("apparent_temperature") ?: temp
        val humidity = extractNumber("relative_humidity_2m")?.roundToInt()?.coerceIn(0, 100) ?: 50
        val wind = extractNumber("wind_speed_10m") ?: 0.0
        val code = extractNumber("weather_code")?.roundToInt() ?: 0
        val isDay = (extractNumber("is_day")?.roundToInt() ?: 1) == 1

        return WeatherSnapshot(
            tempC = temp,
            feelsLikeC = feels,
            humidityPct = humidity,
            windKmh = wind.coerceAtLeast(0.0),
            wmoCode = code,
            isDay = isDay,
            fetchedEpochMs = nowMs,
            isCached = true
        )
    }
}
