package com.nothing.glassdock.widgets.weather

import android.content.Context
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassStyle
import com.nothing.glassdock.core.GlassVisualState
import com.nothing.glassdock.widgets.clock.ClockAccent
import com.nothing.glassdock.widgets.clock.ClockTextMode
import java.io.File

data class WeatherConfig(
    val city: WeatherCity = WeatherCity.DHAKA,
    val latitude: Double = WeatherCity.DHAKA.lat,
    val longitude: Double = WeatherCity.DHAKA.lon,
    val useFahrenheit: Boolean = false,
    val visual: GlassVisualState = GlassVisualState(accent = ClockAccent.ICE_BLUE)
)

object WeatherPrefs {
    private const val PREFS_NAME = "dotsuite_weather_prefs"

    fun loadConfig(context: Context, appWidgetId: Int): WeatherConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val effId = if (appWidgetId != 0 && !prefs.contains("wth_${appWidgetId}_city") && prefs.contains("wth_0_city")) 0 else appWidgetId
        val p = "wth_${effId}_"

        fun <T : Enum<T>> loadEnum(key: String, default: T, values: Array<T>): T {
            val name = prefs.getString("$p$key", default.name) ?: default.name
            return values.firstOrNull { it.name == name } ?: default
        }

        val city = loadEnum("city", WeatherCity.DHAKA, WeatherCity.values())
        return WeatherConfig(
            city = city,
            latitude = Double.fromBits(prefs.getLong("${p}lat_bits", city.lat.toBits())),
            longitude = Double.fromBits(prefs.getLong("${p}lon_bits", city.lon.toBits())),
            useFahrenheit = prefs.getBoolean("${p}fahrenheit", false),
            visual = GlassVisualState(
                style = loadEnum("style", GlassStyle.NOTHING_FROST, GlassStyle.values()),
                opacityPercent = prefs.getInt("${p}opacity", 54),
                cornerRadiusDp = prefs.getInt("${p}radius", 28),
                blurRadius = prefs.getInt("${p}blur", 18),
                accent = loadEnum("accent", ClockAccent.ICE_BLUE, ClockAccent.values()),
                textMode = loadEnum("text_mode", ClockTextMode.AUTO, ClockTextMode.values())
            )
        )
    }

    fun saveConfig(context: Context, appWidgetId: Int, config: WeatherConfig) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "wth_${appWidgetId}_"
        editor.putString("${p}city", config.city.name)
        editor.putLong("${p}lat_bits", config.latitude.toBits())
        editor.putLong("${p}lon_bits", config.longitude.toBits())
        editor.putBoolean("${p}fahrenheit", config.useFahrenheit)
        editor.putString("${p}style", config.visual.style.name)
        editor.putInt("${p}opacity", config.visual.opacityPercent.coerceIn(5, 90))
        editor.putInt("${p}radius", config.visual.cornerRadiusDp.coerceIn(6, 40))
        editor.putInt("${p}blur", config.visual.blurRadius.coerceIn(1, 25))
        editor.putString("${p}accent", config.visual.accent.name)
        editor.putString("${p}text_mode", config.visual.textMode.name)
        editor.apply()
    }

    fun loadCachedSnapshot(context: Context, appWidgetId: Int): WeatherSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = "wth_snap_${appWidgetId}_"
        if (!prefs.contains("${p}ts")) {
            return WeatherSnapshot(isCached = false)
        }
        return WeatherSnapshot(
            tempC = Double.fromBits(prefs.getLong("${p}temp", (27.0).toBits())),
            feelsLikeC = Double.fromBits(prefs.getLong("${p}feels", (29.0).toBits())),
            humidityPct = prefs.getInt("${p}hum", 62),
            windKmh = Double.fromBits(prefs.getLong("${p}wind", (9.0).toBits())),
            wmoCode = prefs.getInt("${p}code", 0),
            isDay = prefs.getBoolean("${p}day", true),
            fetchedEpochMs = prefs.getLong("${p}ts", 0L),
            isCached = true
        )
    }

    fun saveCachedSnapshot(context: Context, appWidgetId: Int, snap: WeatherSnapshot) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "wth_snap_${appWidgetId}_"
        editor.putLong("${p}temp", snap.tempC.toBits())
        editor.putLong("${p}feels", snap.feelsLikeC.toBits())
        editor.putInt("${p}hum", snap.humidityPct)
        editor.putLong("${p}wind", snap.windKmh.toBits())
        editor.putInt("${p}code", snap.wmoCode)
        editor.putBoolean("${p}day", snap.isDay)
        editor.putLong("${p}ts", snap.fetchedEpochMs)
        editor.apply()
    }

    fun delete(context: Context, appWidgetId: Int) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "wth_${appWidgetId}_"
        listOf("city", "lat_bits", "lon_bits", "fahrenheit", "style", "opacity", "radius", "blur", "accent", "text_mode")
            .forEach { editor.remove("$p$it") }
        val sp = "wth_snap_${appWidgetId}_"
        listOf("temp", "feels", "hum", "wind", "code", "day", "ts")
            .forEach { editor.remove("$sp$it") }
        editor.apply()
        backgroundFile(context, appWidgetId).delete()
    }

    fun backgroundFile(context: Context, appWidgetId: Int): File {
        return GlassBackgroundHelper.bgFile(context, "wth", appWidgetId)
    }
}
