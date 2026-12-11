package com.nothing.glassdock.widgets.prayer

import android.content.Context
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassStyle
import com.nothing.glassdock.widgets.clock.ClockAccent
import com.nothing.glassdock.widgets.clock.ClockTextMode
import java.io.File

enum class PrayerCity(val label: String, val lat: Double, val lon: Double, val zoneId: String) {
    DHAKA("Dhaka", 23.8103, 90.4125, "Asia/Dhaka"),
    CHITTAGONG("Chattogram", 22.3569, 91.7832, "Asia/Dhaka"),
    SYLHET("Sylhet", 24.8949, 91.8687, "Asia/Dhaka"),
    RAJSHAHI("Rajshahi", 24.3745, 88.6042, "Asia/Dhaka"),
    KHULNA("Khulna", 22.8456, 89.5403, "Asia/Dhaka"),
    MECCA("Makkah", 21.3891, 39.8579, "Asia/Riyadh"),
    LONDON("London", 51.5072, -0.1276, "Europe/London"),
    DUBAI("Dubai", 25.2048, 55.2708, "Asia/Dubai"),
    CUSTOM("Custom", 23.8103, 90.4125, "")
}

enum class PrayerMethod(val label: String, val fajrAngle: Double, val ishaAngle: Double, val ishaMinutes: Int = 0) {
    KARACHI("Karachi / BD", 18.0, 18.0),
    MWL("MWL", 18.0, 17.0),
    ISNA("ISNA", 15.0, 15.0),
    MAKKAH("Umm al-Qura", 18.5, 0.0, ishaMinutes = 90)
}

enum class AsrJuristic(val label: String, val factor: Double) {
    HANAFI("Hanafi", 2.0),
    STANDARD("Shafi / Standard", 1.0)
}

data class PrayerConfig(
    val city: PrayerCity = PrayerCity.DHAKA,
    val latitude: Double = PrayerCity.DHAKA.lat,
    val longitude: Double = PrayerCity.DHAKA.lon,
    val method: PrayerMethod = PrayerMethod.KARACHI,
    val asrJuristic: AsrJuristic = AsrJuristic.HANAFI,
    val use24Hour: Boolean = false,
    val style: GlassStyle = GlassStyle.NOTHING_FROST,
    val opacityPercent: Int = 54,
    val cornerRadiusDp: Int = 28,
    val blurRadius: Int = 18,
    val accent: ClockAccent = ClockAccent.AMBER,
    val textMode: ClockTextMode = ClockTextMode.AUTO
) {
    fun resolvedPrimaryTextColor(): Int = when (textMode) {
        ClockTextMode.LIGHT -> 0xFFFFFFFF.toInt()
        ClockTextMode.DARK -> 0xFF141418.toInt()
        ClockTextMode.AUTO -> if (style == GlassStyle.LIGHT_FROST) 0xFF141418.toInt() else 0xFFFFFFFF.toInt()
    }

    fun resolvedSecondaryTextColor(): Int = when (textMode) {
        ClockTextMode.LIGHT -> 0xAFFFFFFF.toInt()
        ClockTextMode.DARK -> 0xAA141418.toInt()
        ClockTextMode.AUTO -> if (style == GlassStyle.LIGHT_FROST) 0xAA141418.toInt() else 0xAFFFFFFF.toInt()
    }
}

object PrayerPrefs {
    private const val PREFS_NAME = "dotsuite_prayer_prefs"

    fun load(context: Context, appWidgetId: Int): PrayerConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val effectiveId = if (appWidgetId != 0 && !prefs.contains("pr_${appWidgetId}_city") && prefs.contains("pr_0_city")) {
            0
        } else {
            appWidgetId
        }
        val p = "pr_${effectiveId}_"

        fun <T : Enum<T>> loadEnum(key: String, default: T, values: Array<T>): T {
            val name = prefs.getString("$p$key", default.name) ?: default.name
            return values.firstOrNull { it.name == name } ?: default
        }

        val city = loadEnum("city", PrayerCity.DHAKA, PrayerCity.values())
        val lat = prefs.getString("${p}lat", null)?.toDoubleOrNull() ?: city.lat
        val lon = prefs.getString("${p}lon", null)?.toDoubleOrNull() ?: city.lon

        return PrayerConfig(
            city = city,
            latitude = lat,
            longitude = lon,
            method = loadEnum("method", PrayerMethod.KARACHI, PrayerMethod.values()),
            asrJuristic = loadEnum("asr", AsrJuristic.HANAFI, AsrJuristic.values()),
            use24Hour = prefs.getBoolean("${p}24h", false),
            style = loadEnum("style", GlassStyle.NOTHING_FROST, GlassStyle.values()),
            opacityPercent = prefs.getInt("${p}opacity", 54),
            cornerRadiusDp = prefs.getInt("${p}radius", 28),
            blurRadius = prefs.getInt("${p}blur", 18),
            accent = loadEnum("accent", ClockAccent.AMBER, ClockAccent.values()),
            textMode = loadEnum("text_mode", ClockTextMode.AUTO, ClockTextMode.values())
        )
    }

    fun save(context: Context, appWidgetId: Int, config: PrayerConfig) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "pr_${appWidgetId}_"
        editor.putString("${p}city", config.city.name)
        editor.putString("${p}lat", config.latitude.toString())
        editor.putString("${p}lon", config.longitude.toString())
        editor.putString("${p}method", config.method.name)
        editor.putString("${p}asr", config.asrJuristic.name)
        editor.putBoolean("${p}24h", config.use24Hour)
        editor.putString("${p}style", config.style.name)
        editor.putInt("${p}opacity", config.opacityPercent.coerceIn(5, 90))
        editor.putInt("${p}radius", config.cornerRadiusDp.coerceIn(6, 40))
        editor.putInt("${p}blur", config.blurRadius.coerceIn(1, 25))
        editor.putString("${p}accent", config.accent.name)
        editor.putString("${p}text_mode", config.textMode.name)
        editor.apply()
    }

    fun delete(context: Context, appWidgetId: Int) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "pr_${appWidgetId}_"
        listOf("city", "lat", "lon", "method", "asr", "24h", "style", "opacity", "radius", "blur", "accent", "text_mode")
            .forEach { editor.remove("$p$it") }
        editor.apply()
        backgroundFile(context, appWidgetId).delete()
    }

    fun backgroundFile(context: Context, appWidgetId: Int): File {
        return GlassBackgroundHelper.bgFile(context, "pr", appWidgetId)
    }
}
