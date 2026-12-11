package com.nothing.glassdock.presets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.nothing.glassdock.core.GlassStyle
import com.nothing.glassdock.core.GlassVisualState
import com.nothing.glassdock.widgets.clock.ClockAccent
import com.nothing.glassdock.widgets.clock.ClockTextMode
import com.nothing.glassdock.widgets.clock.DotClockPrefs
import com.nothing.glassdock.widgets.clock.DotClockWidgetProvider
import com.nothing.glassdock.widgets.dock.DockPrefs
import com.nothing.glassdock.widgets.dock.GlassDockWidgetProvider
import com.nothing.glassdock.widgets.focus.FocusPrefs
import com.nothing.glassdock.widgets.focus.FocusWidgetProvider
import com.nothing.glassdock.widgets.music.MusicPrefs
import com.nothing.glassdock.widgets.music.MusicWidgetProvider
import com.nothing.glassdock.widgets.prayer.PrayerPrefs
import com.nothing.glassdock.widgets.prayer.PrayerWidgetProvider
import com.nothing.glassdock.widgets.progress.ProgressPrefs
import com.nothing.glassdock.widgets.progress.ProgressWidgetProvider
import com.nothing.glassdock.widgets.speeddial.SpeedDialPrefs
import com.nothing.glassdock.widgets.speeddial.SpeedDialWidgetProvider
import com.nothing.glassdock.widgets.telemetry.TelemetryPrefs
import com.nothing.glassdock.widgets.telemetry.TelemetryWidgetProvider
import com.nothing.glassdock.widgets.weather.WeatherPrefs
import com.nothing.glassdock.widgets.weather.WeatherWidgetProvider

/**
 * Exports active DotSuite styling and applies global visual presets cleanly across all widgets.
 */
object PresetManager {

    fun exportCurrent(context: Context): DotSuitePreset {
        val mgr = AppWidgetManager.getInstance(context)
        val clkId = mgr.getAppWidgetIds(ComponentName(context, DotClockWidgetProvider::class.java)).firstOrNull() ?: 0
        val clk = DotClockPrefs.load(context, clkId)
        return DotSuitePreset(
            styleName = clk.style.name,
            opacityPercent = clk.opacityPercent,
            cornerRadiusDp = clk.cornerRadiusDp,
            blurRadius = clk.blurRadius,
            accentName = clk.accent.name,
            textModeName = clk.textMode.name
        )
    }

    fun applyGlobally(context: Context, preset: DotSuitePreset) {
        val style = GlassStyle.values().firstOrNull { it.name == preset.styleName } ?: GlassStyle.NOTHING_FROST
        val accent = ClockAccent.values().firstOrNull { it.name == preset.accentName } ?: ClockAccent.NOTHING_RED
        val textMode = ClockTextMode.values().firstOrNull { it.name == preset.textModeName } ?: ClockTextMode.AUTO
        val visual = GlassVisualState(
            style = style,
            opacityPercent = preset.opacityPercent.coerceIn(5, 90),
            cornerRadiusDp = preset.cornerRadiusDp.coerceIn(6, 40),
            blurRadius = preset.blurRadius.coerceIn(1, 25),
            accent = accent,
            textMode = textMode
        )

        val mgr = AppWidgetManager.getInstance(context)
        fun idsFor(cls: Class<*>): List<Int> =
            (listOf(0) + mgr.getAppWidgetIds(ComponentName(context, cls)).toList()).distinct()

        idsFor(GlassDockWidgetProvider::class.java).forEach { id ->
            val cur = DockPrefs.load(context, id)
            DockPrefs.save(context, id, cur.copy(style = visual.style, opacityPercent = visual.opacityPercent, cornerRadiusDp = visual.cornerRadiusDp, blurRadius = visual.blurRadius))
            if (id != 0) GlassDockWidgetProvider.updateWidget(context, mgr, id)
        }
        idsFor(SpeedDialWidgetProvider::class.java).forEach { id ->
            val cur = SpeedDialPrefs.load(context, id)
            SpeedDialPrefs.save(context, id, cur.copy(style = visual.style, opacityPercent = visual.opacityPercent, cornerRadiusDp = visual.cornerRadiusDp, blurRadius = visual.blurRadius))
            if (id != 0) SpeedDialWidgetProvider.updateWidget(context, mgr, id)
        }
        idsFor(DotClockWidgetProvider::class.java).forEach { id ->
            val cur = DotClockPrefs.load(context, id)
            DotClockPrefs.save(context, id, cur.copy(style = visual.style, opacityPercent = visual.opacityPercent, cornerRadiusDp = visual.cornerRadiusDp, blurRadius = visual.blurRadius, accent = visual.accent, textMode = visual.textMode))
        }
        DotClockWidgetProvider.updateAllWidgets(context)

        idsFor(ProgressWidgetProvider::class.java).forEach { id ->
            val cur = ProgressPrefs.load(context, id)
            ProgressPrefs.save(context, id, cur.copy(style = visual.style, opacityPercent = visual.opacityPercent, cornerRadiusDp = visual.cornerRadiusDp, blurRadius = visual.blurRadius, accent = visual.accent, textMode = visual.textMode))
        }
        ProgressWidgetProvider.updateAllWidgets(context)

        idsFor(PrayerWidgetProvider::class.java).forEach { id ->
            val cur = PrayerPrefs.load(context, id)
            PrayerPrefs.save(context, id, cur.copy(style = visual.style, opacityPercent = visual.opacityPercent, cornerRadiusDp = visual.cornerRadiusDp, blurRadius = visual.blurRadius, accent = visual.accent, textMode = visual.textMode))
        }
        PrayerWidgetProvider.updateAllWidgets(context)

        idsFor(FocusWidgetProvider::class.java).forEach { id ->
            val cur = FocusPrefs.loadConfig(context, id)
            FocusPrefs.saveConfig(context, id, cur.copy(visual = visual))
        }
        FocusWidgetProvider.updateAllWidgets(context)

        idsFor(TelemetryWidgetProvider::class.java).forEach { id ->
            val cur = TelemetryPrefs.load(context, id)
            TelemetryPrefs.save(context, id, cur.copy(visual = visual))
        }
        TelemetryWidgetProvider.updateAllWidgets(context)

        idsFor(WeatherWidgetProvider::class.java).forEach { id ->
            val cur = WeatherPrefs.loadConfig(context, id)
            WeatherPrefs.saveConfig(context, id, cur.copy(visual = visual))
        }
        WeatherWidgetProvider.updateAllWidgets(context)

        idsFor(MusicWidgetProvider::class.java).forEach { id ->
            val cur = MusicPrefs.loadConfig(context, id)
            MusicPrefs.saveConfig(context, id, cur.copy(visual = visual))
        }
        MusicWidgetProvider.updateAllWidgets(context)
    }
}
