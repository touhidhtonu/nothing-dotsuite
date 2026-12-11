package com.nothing.glassdock.widgets.music

import android.content.Context
import com.nothing.glassdock.core.GlassBackgroundHelper
import com.nothing.glassdock.core.GlassStyle
import com.nothing.glassdock.core.GlassVisualState
import com.nothing.glassdock.widgets.clock.ClockAccent
import com.nothing.glassdock.widgets.clock.ClockTextMode
import java.io.File

data class MusicConfig(
    val visual: GlassVisualState = GlassVisualState(accent = ClockAccent.NOTHING_RED),
    val showEqualizer: Boolean = true,
    val playerPackage: String = ""
)

object MusicPrefs {
    private const val PREFS_NAME = "dotsuite_music_prefs"

    fun loadConfig(context: Context, appWidgetId: Int): MusicConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val effId = if (appWidgetId != 0 && !prefs.contains("mus_${appWidgetId}_style") && prefs.contains("mus_0_style")) 0 else appWidgetId
        val p = "mus_${effId}_"

        fun <T : Enum<T>> loadEnum(key: String, default: T, values: Array<T>): T {
            val name = prefs.getString("$p$key", default.name) ?: default.name
            return values.firstOrNull { it.name == name } ?: default
        }

        return MusicConfig(
            visual = GlassVisualState(
                style = loadEnum("style", GlassStyle.NOTHING_FROST, GlassStyle.values()),
                opacityPercent = prefs.getInt("${p}opacity", 54),
                cornerRadiusDp = prefs.getInt("${p}radius", 28),
                blurRadius = prefs.getInt("${p}blur", 18),
                accent = loadEnum("accent", ClockAccent.NOTHING_RED, ClockAccent.values()),
                textMode = loadEnum("text_mode", ClockTextMode.AUTO, ClockTextMode.values())
            ),
            showEqualizer = prefs.getBoolean("${p}eq", true),
            playerPackage = prefs.getString("${p}player_pkg", "").orEmpty()
        )
    }

    fun saveConfig(context: Context, appWidgetId: Int, config: MusicConfig) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "mus_${appWidgetId}_"
        editor.putString("${p}style", config.visual.style.name)
        editor.putInt("${p}opacity", config.visual.opacityPercent.coerceIn(5, 90))
        editor.putInt("${p}radius", config.visual.cornerRadiusDp.coerceIn(6, 40))
        editor.putInt("${p}blur", config.visual.blurRadius.coerceIn(1, 25))
        editor.putString("${p}accent", config.visual.accent.name)
        editor.putString("${p}text_mode", config.visual.textMode.name)
        editor.putBoolean("${p}eq", config.showEqualizer)
        editor.putString("${p}player_pkg", config.playerPackage)
        editor.apply()
    }

    fun loadTrack(context: Context): TrackSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return TrackSnapshot(
            title = prefs.getString("track_title", "").orEmpty(),
            artist = prefs.getString("track_artist", "").orEmpty(),
            isPlaying = prefs.getBoolean("track_playing", false),
            packageName = prefs.getString("track_pkg", "").orEmpty(),
            updatedEpochMs = prefs.getLong("track_ts", 0L)
        )
    }

    fun saveTrack(context: Context, snap: TrackSnapshot) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString("track_title", snap.title)
            .putString("track_artist", snap.artist)
            .putBoolean("track_playing", snap.isPlaying)
            .putString("track_pkg", snap.packageName)
            .putLong("track_ts", snap.updatedEpochMs)
            .apply()
    }

    fun delete(context: Context, appWidgetId: Int) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val p = "mus_${appWidgetId}_"
        listOf("style", "opacity", "radius", "blur", "accent", "text_mode", "eq")
            .forEach { editor.remove("$p$it") }
        editor.apply()
        backgroundFile(context, appWidgetId).delete()
    }

    fun backgroundFile(context: Context, appWidgetId: Int): File {
        return GlassBackgroundHelper.bgFile(context, "mus", appWidgetId)
    }
}
