package com.nothing.glassdock.presets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.nothing.glassdock.core.GlassStyle
import com.nothing.glassdock.core.GlassVisualState
import com.nothing.glassdock.registry.DotWidgetRegistry
import com.nothing.glassdock.widgets.clock.ClockAccent
import com.nothing.glassdock.widgets.clock.ClockTextMode
import com.nothing.glassdock.widgets.clock.DotClockPrefs
import com.nothing.glassdock.widgets.clock.DotClockWidgetProvider

/**
 * Exports active DotSuite styling and applies global visual presets cleanly across
 * every widget registered in [DotWidgetRegistry].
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

        DotWidgetRegistry.widgets.forEach { spec ->
            spec.adapter?.applyGlobalTheme(context, visual)
        }
    }
}
