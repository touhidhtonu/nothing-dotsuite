package com.nothing.glassdock.widgets.progress

import android.content.Context
import android.graphics.Color
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassStyle
import com.nothing.glassdock.widgets.clock.ClockAccent
import com.nothing.glassdock.widgets.clock.ClockTextMode
import java.io.File

enum class ProgressMode(val label: String) {
    DAY_AND_YEAR("Day + Year"),
    DAY_ONLY("Day Only"),
    MONTH_ONLY("Month Only"),
    YEAR_ONLY("Year Only")
}

data class ProgressConfig(
    val mode: ProgressMode = ProgressMode.DAY_AND_YEAR,
    val style: GlassStyle = GlassStyle.NOTHING_FROST,
    val opacityPercent: Int = 54,
    val cornerRadiusDp: Int = 28,
    val blurRadius: Int = 18,
    val accent: ClockAccent = ClockAccent.NOTHING_RED,
    val textMode: ClockTextMode = ClockTextMode.AUTO,
    val dotCount: Int = 20
) {
    fun resolvedPrimaryTextColor(): Int = when (textMode) {
        ClockTextMode.LIGHT -> Color.WHITE
        ClockTextMode.DARK -> Color.parseColor("#141418")
        ClockTextMode.AUTO -> if (style == GlassStyle.LIGHT_FROST) Color.parseColor("#141418") else Color.WHITE
    }

    fun resolvedSecondaryTextColor(): Int = when (textMode) {
        ClockTextMode.LIGHT -> Color.argb(175, 255, 255, 255)
        ClockTextMode.DARK -> Color.argb(170, 20, 20, 24)
        ClockTextMode.AUTO -> if (style == GlassStyle.LIGHT_FROST) Color.argb(170, 20, 20, 24) else Color.argb(175, 255, 255, 255)
    }
}

object ProgressPrefs {
    private const val PREFS_NAME = "dotsuite_progress_prefs"

    fun load(context: Context, appWidgetId: Int): ProgressConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val effectiveId = if (appWidgetId != 0 && !prefs.contains("prg_${appWidgetId}_mode") && prefs.contains("prg_0_mode")) {
            0
        } else {
            appWidgetId
        }
        val p = "prg_${effectiveId}_"

        fun <T : Enum<T>> loadEnum(key: String, default: T, values: Array<T>): T {
            val name = prefs.getString("$p$key", default.name) ?: default.name
            return values.firstOrNull { it.name == name } ?: default
        }

        return ProgressConfig(
            mode = loadEnum("mode", ProgressMode.DAY_AND_YEAR, ProgressMode.values()),
            style = loadEnum("style", GlassStyle.NOTHING_FROST, GlassStyle.values()),
            opacityPercent = prefs.getInt("${p}opacity", 54),
            cornerRadiusDp = prefs.getInt("${p}radius", 28),
            blurRadius = prefs.getInt("${p}blur", 18),
            accent = loadEnum("accent", ClockAccent.NOTHING_RED, ClockAccent.values()),
            textMode = loadEnum("text_mode", ClockTextMode.AUTO, ClockTextMode.values()),
            dotCount = prefs.getInt("${p}dots", 20)
        )
    }

    fun save(context: Context, appWidgetId: Int, config: ProgressConfig) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "prg_${appWidgetId}_"
        editor.putString("${p}mode", config.mode.name)
        editor.putString("${p}style", config.style.name)
        editor.putInt("${p}opacity", config.opacityPercent.coerceIn(5, 90))
        editor.putInt("${p}radius", config.cornerRadiusDp.coerceIn(6, 40))
        editor.putInt("${p}blur", config.blurRadius.coerceIn(1, 25))
        editor.putString("${p}accent", config.accent.name)
        editor.putString("${p}text_mode", config.textMode.name)
        editor.putInt("${p}dots", config.dotCount.coerceIn(12, 28))
        editor.apply()
    }

    fun delete(context: Context, appWidgetId: Int) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "prg_${appWidgetId}_"
        listOf("mode", "style", "opacity", "radius", "blur", "accent", "text_mode", "dots")
            .forEach { editor.remove("$p$it") }
        editor.apply()
        backgroundFile(context, appWidgetId).delete()
    }

    fun backgroundFile(context: Context, appWidgetId: Int): File {
        return GlassBackgroundHelper.bgFile(context, "prg", appWidgetId)
    }
}
