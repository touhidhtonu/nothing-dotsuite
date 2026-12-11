package com.nothing.glassdock.widgets.telemetry

import android.content.Context
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassStyle
import com.nothing.glassdock.core.GlassVisualState
import com.nothing.glassdock.widgets.clock.ClockAccent
import com.nothing.glassdock.widgets.clock.ClockTextMode
import java.io.File

enum class TelemetryMode(val label: String) {
    FULL_3("Bat + RAM + Disk"),
    COMPACT_2("Bat + RAM")
}

data class TelemetryConfig(
    val visual: GlassVisualState = GlassVisualState(accent = ClockAccent.MATRIX_GREEN),
    val mode: TelemetryMode = TelemetryMode.FULL_3,
    val useFahrenheit: Boolean = false,
    val dotCount: Int = 20
)

object TelemetryPrefs {
    private const val PREFS_NAME = "dotsuite_telemetry_prefs"

    fun load(context: Context, appWidgetId: Int): TelemetryConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val effId = if (appWidgetId != 0 && !prefs.contains("tel_${appWidgetId}_style") && prefs.contains("tel_0_style")) 0 else appWidgetId
        val p = "tel_${effId}_"

        fun <T : Enum<T>> loadEnum(key: String, default: T, values: Array<T>): T {
            val name = prefs.getString("$p$key", default.name) ?: default.name
            return values.firstOrNull { it.name == name } ?: default
        }

        return TelemetryConfig(
            visual = GlassVisualState(
                style = loadEnum("style", GlassStyle.NOTHING_FROST, GlassStyle.values()),
                opacityPercent = prefs.getInt("${p}opacity", 54),
                cornerRadiusDp = prefs.getInt("${p}radius", 28),
                blurRadius = prefs.getInt("${p}blur", 18),
                accent = loadEnum("accent", ClockAccent.MATRIX_GREEN, ClockAccent.values()),
                textMode = loadEnum("text_mode", ClockTextMode.AUTO, ClockTextMode.values())
            ),
            mode = loadEnum("mode", TelemetryMode.FULL_3, TelemetryMode.values()),
            useFahrenheit = prefs.getBoolean("${p}fahrenheit", false),
            dotCount = prefs.getInt("${p}dots", 20)
        )
    }

    fun save(context: Context, appWidgetId: Int, config: TelemetryConfig) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "tel_${appWidgetId}_"
        editor.putString("${p}style", config.visual.style.name)
        editor.putInt("${p}opacity", config.visual.opacityPercent.coerceIn(5, 90))
        editor.putInt("${p}radius", config.visual.cornerRadiusDp.coerceIn(6, 40))
        editor.putInt("${p}blur", config.visual.blurRadius.coerceIn(1, 25))
        editor.putString("${p}accent", config.visual.accent.name)
        editor.putString("${p}text_mode", config.visual.textMode.name)
        editor.putString("${p}mode", config.mode.name)
        editor.putBoolean("${p}fahrenheit", config.useFahrenheit)
        editor.putInt("${p}dots", config.dotCount.coerceIn(12, 26))
        editor.apply()
    }

    fun delete(context: Context, appWidgetId: Int) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "tel_${appWidgetId}_"
        listOf("style", "opacity", "radius", "blur", "accent", "text_mode", "mode", "fahrenheit", "dots")
            .forEach { editor.remove("$p$it") }
        editor.apply()
        backgroundFile(context, appWidgetId).delete()
    }

    fun backgroundFile(context: Context, appWidgetId: Int): File {
        return GlassBackgroundHelper.bgFile(context, "tel", appWidgetId)
    }
}
