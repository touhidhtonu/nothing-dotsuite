package com.nothing.glassdock.widgets.focus

import android.content.Context
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassStyle
import com.nothing.glassdock.core.GlassVisualState
import com.nothing.glassdock.widgets.clock.ClockAccent
import com.nothing.glassdock.widgets.clock.ClockTextMode
import java.io.File

data class FocusConfig(
    val visual: GlassVisualState = GlassVisualState(accent = ClockAccent.NOTHING_RED),
    val defaultPreset: FocusPreset = FocusPreset.CLASSIC_25
)

object FocusPrefs {
    private const val PREFS_NAME = "dotsuite_focus_prefs"

    fun loadConfig(context: Context, appWidgetId: Int): FocusConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val effId = if (appWidgetId != 0 && !prefs.contains("foc_${appWidgetId}_style") && prefs.contains("foc_0_style")) 0 else appWidgetId
        val p = "foc_${effId}_"

        fun <T : Enum<T>> loadEnum(key: String, default: T, values: Array<T>): T {
            val name = prefs.getString("$p$key", default.name) ?: default.name
            return values.firstOrNull { it.name == name } ?: default
        }

        val visual = GlassVisualState(
            style = loadEnum("style", GlassStyle.NOTHING_FROST, GlassStyle.values()),
            opacityPercent = prefs.getInt("${p}opacity", 54),
            cornerRadiusDp = prefs.getInt("${p}radius", 28),
            blurRadius = prefs.getInt("${p}blur", 18),
            accent = loadEnum("accent", ClockAccent.NOTHING_RED, ClockAccent.values()),
            textMode = loadEnum("text_mode", ClockTextMode.AUTO, ClockTextMode.values())
        )
        return FocusConfig(
            visual = visual,
            defaultPreset = loadEnum("preset", FocusPreset.CLASSIC_25, FocusPreset.values())
        )
    }

    fun saveConfig(context: Context, appWidgetId: Int, config: FocusConfig) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "foc_${appWidgetId}_"
        editor.putString("${p}style", config.visual.style.name)
        editor.putInt("${p}opacity", config.visual.opacityPercent.coerceIn(5, 90))
        editor.putInt("${p}radius", config.visual.cornerRadiusDp.coerceIn(6, 40))
        editor.putInt("${p}blur", config.visual.blurRadius.coerceIn(1, 25))
        editor.putString("${p}accent", config.visual.accent.name)
        editor.putString("${p}text_mode", config.visual.textMode.name)
        editor.putString("${p}preset", config.defaultPreset.name)
        editor.apply()
    }

    fun loadState(context: Context, appWidgetId: Int): FocusTimerState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = "foc_st_${appWidgetId}_"
        val cfg = loadConfig(context, appWidgetId)

        val presetName = prefs.getString("${p}preset", cfg.defaultPreset.name) ?: cfg.defaultPreset.name
        val preset = FocusPreset.values().firstOrNull { it.name == presetName } ?: cfg.defaultPreset

        val phaseName = prefs.getString("${p}phase", FocusPhase.FOCUS.name) ?: FocusPhase.FOCUS.name
        val phase = FocusPhase.values().firstOrNull { it.name == phaseName } ?: FocusPhase.FOCUS

        val defaultDur = FocusEngine.phaseDurationMs(preset, phase)
        return FocusTimerState(
            preset = preset,
            phase = phase,
            isRunning = prefs.getBoolean("${p}running", false),
            endElapsedMs = prefs.getLong("${p}end", 0L),
            remainingPausedMs = prefs.getLong("${p}paused", defaultDur),
            completedSessions = prefs.getInt("${p}done", 0)
        )
    }

    fun saveState(context: Context, appWidgetId: Int, state: FocusTimerState) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "foc_st_${appWidgetId}_"
        editor.putString("${p}preset", state.preset.name)
        editor.putString("${p}phase", state.phase.name)
        editor.putBoolean("${p}running", state.isRunning)
        editor.putLong("${p}end", state.endElapsedMs)
        editor.putLong("${p}paused", state.remainingPausedMs)
        editor.putInt("${p}done", state.completedSessions)
        editor.apply()
    }

    fun delete(context: Context, appWidgetId: Int) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val cp = "foc_${appWidgetId}_"
        listOf("style", "opacity", "radius", "blur", "accent", "text_mode", "preset")
            .forEach { editor.remove("$cp$it") }
        val sp = "foc_st_${appWidgetId}_"
        listOf("preset", "phase", "running", "end", "paused", "done")
            .forEach { editor.remove("$sp$it") }
        editor.apply()
        backgroundFile(context, appWidgetId).delete()
    }

    fun backgroundFile(context: Context, appWidgetId: Int): File {
        return GlassBackgroundHelper.bgFile(context, "foc", appWidgetId)
    }
}
