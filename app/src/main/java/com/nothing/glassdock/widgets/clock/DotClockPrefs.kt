package com.nothing.glassdock.widgets.clock

import android.content.Context
import android.graphics.Color
import com.nothing.glassdock.R
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassStyle
import java.io.File
import java.util.Calendar

enum class ClockDesign(val label: String, val layoutRes: Int) {
    DIGITAL_SPLIT("Digital Split", R.layout.widget_dot_clock),
    DIGITAL_MINIMAL("Digital Center", R.layout.widget_dot_clock_minimal),
    ANALOG_MINIMAL("Nothing Analog", R.layout.widget_dot_clock_analog),
    ANALOG_HYBRID("Analog + Digital", R.layout.widget_dot_clock_hybrid),
    ANALOG_CALENDAR("Analog + Calendar", R.layout.widget_dot_clock_calendar)
}

enum class ClockAccent(val label: String, val colorInt: Int) {
    NOTHING_RED("Red", Color.parseColor("#D71920")),
    PURE_WHITE("White", Color.parseColor("#FFFFFF")),
    AMBER("Amber", Color.parseColor("#FF9F0A")),
    ICE_BLUE("Blue", Color.parseColor("#38BDF8")),
    MATRIX_GREEN("Green", Color.parseColor("#22C55E"))
}

enum class ClockTimeFormat(val label: String) {
    AUTO("System"),
    HOUR_12("12H"),
    HOUR_24("24H")
}

enum class ClockTextMode(val label: String) {
    AUTO("Auto"),
    LIGHT("White"),
    DARK("Dark")
}

enum class WeekStart(val label: String, val calendarDay: Int) {
    SUNDAY("SUN", Calendar.SUNDAY),
    MONDAY("MON", Calendar.MONDAY),
    SATURDAY("SAT", Calendar.SATURDAY)
}

enum class ClockTapAction(val label: String) {
    OPEN_CLOCK("Alarms"),
    OPEN_CALENDAR("Calendar"),
    OPEN_SETTINGS("Customize")
}

data class DotClockConfig(
    val design: ClockDesign = ClockDesign.DIGITAL_SPLIT,
    val style: GlassStyle = GlassStyle.NOTHING_FROST,
    val opacityPercent: Int = 54,
    val cornerRadiusDp: Int = 28,
    val blurRadius: Int = 18,
    val accent: ClockAccent = ClockAccent.NOTHING_RED,
    val timeFormat: ClockTimeFormat = ClockTimeFormat.AUTO,
    val textMode: ClockTextMode = ClockTextMode.AUTO,
    val weekStart: WeekStart = WeekStart.SUNDAY,
    val tapAction: ClockTapAction = ClockTapAction.OPEN_CLOCK,
    val showSeconds: Boolean = false,
    val showBattery: Boolean = true,
    val showDate: Boolean = true
) {
    fun resolvedPrimaryTextColor(): Int {
        return when (textMode) {
            ClockTextMode.LIGHT -> Color.WHITE
            ClockTextMode.DARK -> Color.parseColor("#141418")
            ClockTextMode.AUTO -> if (style == GlassStyle.LIGHT_FROST) Color.parseColor("#141418") else Color.WHITE
        }
    }

    fun resolvedSecondaryTextColor(): Int {
        return when (textMode) {
            ClockTextMode.LIGHT -> Color.argb(185, 255, 255, 255)
            ClockTextMode.DARK -> Color.argb(180, 20, 20, 24)
            ClockTextMode.AUTO -> if (style == GlassStyle.LIGHT_FROST) Color.argb(180, 20, 20, 24) else Color.argb(185, 255, 255, 255)
        }
    }
}

object DotClockPrefs {
    private const val PREFS_NAME = "dotsuite_clock_prefs"

    fun load(context: Context, appWidgetId: Int): DotClockConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val effectiveId = if (appWidgetId != 0 && !prefs.contains("clk_${appWidgetId}_design") && prefs.contains("clk_0_design")) {
            0
        } else {
            appWidgetId
        }
        val p = "clk_${effectiveId}_"

        fun <T : Enum<T>> loadEnum(key: String, default: T, values: Array<T>): T {
            val name = prefs.getString("$p$key", default.name) ?: default.name
            return values.firstOrNull { it.name == name } ?: default
        }

        return DotClockConfig(
            design = loadEnum("design", ClockDesign.DIGITAL_SPLIT, ClockDesign.values()),
            style = loadEnum("style", GlassStyle.NOTHING_FROST, GlassStyle.values()),
            opacityPercent = prefs.getInt("${p}opacity", 54),
            cornerRadiusDp = prefs.getInt("${p}radius", 28),
            blurRadius = prefs.getInt("${p}blur", 18),
            accent = loadEnum("accent", ClockAccent.NOTHING_RED, ClockAccent.values()),
            timeFormat = loadEnum("time_fmt", ClockTimeFormat.AUTO, ClockTimeFormat.values()),
            textMode = loadEnum("text_mode", ClockTextMode.AUTO, ClockTextMode.values()),
            weekStart = loadEnum("week_start", WeekStart.SUNDAY, WeekStart.values()),
            tapAction = loadEnum("tap_action", ClockTapAction.OPEN_CLOCK, ClockTapAction.values()),
            showSeconds = prefs.getBoolean("${p}sec", false),
            showBattery = prefs.getBoolean("${p}bat", true),
            showDate = prefs.getBoolean("${p}date", true)
        )
    }

    fun save(context: Context, appWidgetId: Int, config: DotClockConfig) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "clk_${appWidgetId}_"
        editor.putString("${p}design", config.design.name)
        editor.putString("${p}style", config.style.name)
        editor.putInt("${p}opacity", config.opacityPercent.coerceIn(5, 90))
        editor.putInt("${p}radius", config.cornerRadiusDp.coerceIn(6, 40))
        editor.putInt("${p}blur", config.blurRadius.coerceIn(1, 25))
        editor.putString("${p}accent", config.accent.name)
        editor.putString("${p}time_fmt", config.timeFormat.name)
        editor.putString("${p}text_mode", config.textMode.name)
        editor.putString("${p}week_start", config.weekStart.name)
        editor.putString("${p}tap_action", config.tapAction.name)
        editor.putBoolean("${p}sec", config.showSeconds)
        editor.putBoolean("${p}bat", config.showBattery)
        editor.putBoolean("${p}date", config.showDate)
        editor.apply()
    }

    fun delete(context: Context, appWidgetId: Int) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "clk_${appWidgetId}_"
        listOf(
            "design", "style", "opacity", "radius", "blur", "accent",
            "time_fmt", "text_mode", "week_start", "tap_action",
            "sec", "bat", "date"
        ).forEach { editor.remove("$p$it") }
        editor.apply()
        backgroundFile(context, appWidgetId).delete()
    }

    fun backgroundFile(context: Context, appWidgetId: Int): File {
        return GlassBackgroundHelper.bgFile(context, "clk", appWidgetId)
    }
}
