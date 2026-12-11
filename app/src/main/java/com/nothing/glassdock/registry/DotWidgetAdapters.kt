package com.nothing.glassdock.registry

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.view.View
import android.widget.ImageView
import android.widget.RemoteViews
import android.widget.TextView
import com.nothing.glassdock.R
import com.nothing.glassdock.core.GlassRenderer
import com.nothing.glassdock.core.GlassVisualState
import com.nothing.glassdock.widgets.clock.DotClockBinder
import com.nothing.glassdock.widgets.clock.DotClockPrefs
import com.nothing.glassdock.widgets.clock.DotClockWidgetProvider
import com.nothing.glassdock.widgets.dock.DockPrefs
import com.nothing.glassdock.widgets.dock.GlassDockWidgetProvider
import com.nothing.glassdock.widgets.focus.FocusEngine
import com.nothing.glassdock.widgets.focus.FocusPhase
import com.nothing.glassdock.widgets.focus.FocusPrefs
import com.nothing.glassdock.widgets.focus.FocusRenderer
import com.nothing.glassdock.widgets.focus.FocusWidgetProvider
import com.nothing.glassdock.widgets.music.DotMediaListenerService
import com.nothing.glassdock.widgets.music.MusicPrefs
import com.nothing.glassdock.widgets.music.MusicRenderer
import com.nothing.glassdock.widgets.music.MusicStateHelper
import com.nothing.glassdock.widgets.music.MusicWidgetProvider
import com.nothing.glassdock.widgets.prayer.PrayerPrefs
import com.nothing.glassdock.widgets.prayer.PrayerRenderer
import com.nothing.glassdock.widgets.prayer.PrayerWidgetProvider
import com.nothing.glassdock.widgets.progress.ProgressPrefs
import com.nothing.glassdock.widgets.progress.ProgressRenderer
import com.nothing.glassdock.widgets.progress.ProgressWidgetProvider
import com.nothing.glassdock.widgets.speeddial.SpeedDialPrefs
import com.nothing.glassdock.widgets.speeddial.SpeedDialWidgetProvider
import com.nothing.glassdock.widgets.telemetry.TelemetryPrefs
import com.nothing.glassdock.widgets.telemetry.TelemetryRenderer
import com.nothing.glassdock.widgets.telemetry.TelemetryWidgetProvider
import com.nothing.glassdock.widgets.weather.WeatherPrefs
import com.nothing.glassdock.widgets.weather.WeatherRenderer
import com.nothing.glassdock.widgets.weather.WeatherWidgetProvider
import java.util.Locale

private fun allIdsWithDefault(context: Context, providerClass: Class<*>): List<Int> {
    val mgr = AppWidgetManager.getInstance(context)
    return (listOf(0) + mgr.getAppWidgetIds(ComponentName(context, providerClass)).toList()).distinct()
}

internal object DockWidgetAdapter : DotWidgetAdapter {
    override val previewHeightDp: Int = 72

    override fun bindGalleryPreview(context: Context, view: View, appWidgetId: Int) {
        val cfg = DockPrefs.load(context, appWidgetId)
        view.findViewById<ImageView>(R.id.dock_glass_bg)?.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = context,
                style = cfg.style,
                opacityPercent = cfg.opacityPercent,
                cornerRadiusDp = cfg.cornerRadiusDp,
                blurRadius = cfg.blurRadius,
                wallpaperFile = DockPrefs.wallpaperFile(context, appWidgetId)
            )
        )
        val slotIds = intArrayOf(R.id.slot_1, R.id.slot_2, R.id.slot_3, R.id.slot_4)
        slotIds.forEachIndexed { idx, slotId ->
            val pkg = cfg.slots.getOrNull(idx)
            val img = view.findViewById<ImageView>(slotId)
            if (pkg != null && img != null) {
                runCatching { img.setImageDrawable(context.packageManager.getApplicationIcon(pkg)) }
            }
        }
    }

    override fun buildPinPreview(context: Context, appWidgetId: Int): RemoteViews =
        GlassDockWidgetProvider.buildPreviewRemoteViews(context, appWidgetId)

    override fun refreshAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        mgr.getAppWidgetIds(ComponentName(context, GlassDockWidgetProvider::class.java))
            .forEach { GlassDockWidgetProvider.updateWidget(context, mgr, it) }
    }

    override fun applyGlobalTheme(context: Context, visual: GlassVisualState) {
        allIdsWithDefault(context, GlassDockWidgetProvider::class.java).forEach { id ->
            val cur = DockPrefs.load(context, id)
            DockPrefs.save(
                context,
                id,
                cur.copy(
                    style = visual.style,
                    opacityPercent = visual.opacityPercent,
                    cornerRadiusDp = visual.cornerRadiusDp,
                    blurRadius = visual.blurRadius
                )
            )
        }
        refreshAll(context)
    }
}

internal object SpeedDialWidgetAdapter : DotWidgetAdapter {
    override fun bindGalleryPreview(context: Context, view: View, appWidgetId: Int) {
        val cfg = SpeedDialPrefs.load(context, appWidgetId)
        view.findViewById<ImageView>(R.id.sd_glass_bg)?.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = context,
                style = cfg.style,
                opacityPercent = cfg.opacityPercent,
                cornerRadiusDp = cfg.cornerRadiusDp,
                blurRadius = cfg.blurRadius,
                wallpaperFile = SpeedDialPrefs.backgroundFile(context, appWidgetId),
                widthPx = 640,
                heightPx = 360
            )
        )
        view.findViewById<TextView>(R.id.sd_blood_badge)?.text = cfg.bloodGroup
        view.findViewById<TextView>(R.id.sd_ice_btn)?.text = "SOS ${cfg.emergencyNumber}"
        val nameIds = intArrayOf(R.id.sd_name_1, R.id.sd_name_2, R.id.sd_name_3)
        val avatarIds = intArrayOf(R.id.sd_avatar_1, R.id.sd_avatar_2, R.id.sd_avatar_3)
        val subIds = intArrayOf(R.id.sd_sub_1, R.id.sd_sub_2, R.id.sd_sub_3)
        val sampleSubs = arrayOf("+880 17XX-XXXXXX", "+880 18XX-XXXXXX", "+880 19XX-XXXXXX")
        val sampleNames = arrayOf("Amma", "Abbu", "Home ICE")
        for (i in 0 until 3) {
            val c = cfg.contacts.getOrNull(i)
            val name = c?.name?.takeIf { it.isNotBlank() && !it.startsWith("Family") && it != "Close Friend" }
                ?: sampleNames[i]
            val phone = c?.phone?.takeIf { it.isNotBlank() } ?: sampleSubs[i]
            view.findViewById<TextView>(nameIds[i])?.text = name
            view.findViewById<TextView>(avatarIds[i])?.text = name.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
            view.findViewById<TextView>(subIds[i])?.text = phone
        }
    }

    override fun buildPinPreview(context: Context, appWidgetId: Int): RemoteViews =
        SpeedDialWidgetProvider.buildPreviewRemoteViews(context, appWidgetId)

    override fun refreshAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        mgr.getAppWidgetIds(ComponentName(context, SpeedDialWidgetProvider::class.java))
            .forEach { SpeedDialWidgetProvider.updateWidget(context, mgr, it) }
    }

    override fun applyGlobalTheme(context: Context, visual: GlassVisualState) {
        allIdsWithDefault(context, SpeedDialWidgetProvider::class.java).forEach { id ->
            val cur = SpeedDialPrefs.load(context, id)
            SpeedDialPrefs.save(
                context,
                id,
                cur.copy(
                    style = visual.style,
                    opacityPercent = visual.opacityPercent,
                    cornerRadiusDp = visual.cornerRadiusDp,
                    blurRadius = visual.blurRadius
                )
            )
        }
        refreshAll(context)
    }
}

internal object DotClockWidgetAdapter : DotWidgetAdapter {
    override fun resolvePreviewLayoutRes(
        context: Context,
        defaultLayoutRes: Int?,
        appWidgetId: Int
    ): Int = DotClockPrefs.load(context, appWidgetId).design.layoutRes

    override fun bindGalleryPreview(context: Context, view: View, appWidgetId: Int) {
        val cfg = DotClockPrefs.load(context, appWidgetId)
        DotClockBinder.bindPreviewView(context, view, cfg, appWidgetId)
    }

    override fun buildPinPreview(context: Context, appWidgetId: Int): RemoteViews =
        DotClockWidgetProvider.buildPreviewRemoteViews(context, appWidgetId)

    override fun refreshAll(context: Context) {
        DotClockWidgetProvider.updateAllWidgets(context)
        DotClockWidgetProvider.scheduleNextMidnightUpdate(context)
    }

    override fun applyGlobalTheme(context: Context, visual: GlassVisualState) {
        allIdsWithDefault(context, DotClockWidgetProvider::class.java).forEach { id ->
            val cur = DotClockPrefs.load(context, id)
            DotClockPrefs.save(
                context,
                id,
                cur.copy(
                    style = visual.style,
                    opacityPercent = visual.opacityPercent,
                    cornerRadiusDp = visual.cornerRadiusDp,
                    blurRadius = visual.blurRadius,
                    accent = visual.accent,
                    textMode = visual.textMode
                )
            )
        }
        refreshAll(context)
    }
}

internal object ProgressWidgetAdapter : DotWidgetAdapter {
    override val previewHeightDp: Int = 98

    override fun bindGalleryPreview(context: Context, view: View, appWidgetId: Int) {
        val cfg = ProgressPrefs.load(context, appWidgetId)
        view.findViewById<ImageView>(R.id.progress_glass_bg)?.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = context,
                style = cfg.style,
                opacityPercent = cfg.opacityPercent,
                cornerRadiusDp = cfg.cornerRadiusDp,
                blurRadius = cfg.blurRadius,
                wallpaperFile = ProgressPrefs.backgroundFile(context, appWidgetId),
                widthPx = 640,
                heightPx = 220
            )
        )
        view.findViewById<ImageView>(R.id.progress_content_img)?.setImageBitmap(
            ProgressRenderer.renderProgressBitmap(context = context, config = cfg, widthPx = 640, heightPx = 220)
        )
    }

    override fun buildPinPreview(context: Context, appWidgetId: Int): RemoteViews =
        ProgressWidgetProvider.buildPreviewRemoteViews(context, appWidgetId)

    override fun refreshAll(context: Context) {
        ProgressWidgetProvider.updateAllWidgets(context)
    }

    override fun applyGlobalTheme(context: Context, visual: GlassVisualState) {
        allIdsWithDefault(context, ProgressWidgetProvider::class.java).forEach { id ->
            val cur = ProgressPrefs.load(context, id)
            ProgressPrefs.save(
                context,
                id,
                cur.copy(
                    style = visual.style,
                    opacityPercent = visual.opacityPercent,
                    cornerRadiusDp = visual.cornerRadiusDp,
                    blurRadius = visual.blurRadius,
                    accent = visual.accent,
                    textMode = visual.textMode
                )
            )
        }
        refreshAll(context)
    }
}

internal object PrayerWidgetAdapter : DotWidgetAdapter {
    override fun bindGalleryPreview(context: Context, view: View, appWidgetId: Int) {
        val cfg = PrayerPrefs.load(context, appWidgetId)
        view.findViewById<ImageView>(R.id.prayer_glass_bg)?.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = context,
                style = cfg.style,
                opacityPercent = cfg.opacityPercent,
                cornerRadiusDp = cfg.cornerRadiusDp,
                blurRadius = cfg.blurRadius,
                wallpaperFile = PrayerPrefs.backgroundFile(context, appWidgetId),
                widthPx = 640,
                heightPx = 300
            )
        )
        view.findViewById<ImageView>(R.id.prayer_content_img)?.setImageBitmap(
            PrayerRenderer.renderPrayerBitmap(context = context, config = cfg, widthPx = 640, heightPx = 300)
        )
    }

    override fun buildPinPreview(context: Context, appWidgetId: Int): RemoteViews =
        PrayerWidgetProvider.buildPreviewRemoteViews(context, appWidgetId)

    override fun refreshAll(context: Context) {
        PrayerWidgetProvider.updateAllWidgets(context)
        PrayerWidgetProvider.scheduleNextPrayerTick(context)
    }

    override fun applyGlobalTheme(context: Context, visual: GlassVisualState) {
        allIdsWithDefault(context, PrayerWidgetProvider::class.java).forEach { id ->
            val cur = PrayerPrefs.load(context, id)
            PrayerPrefs.save(
                context,
                id,
                cur.copy(
                    style = visual.style,
                    opacityPercent = visual.opacityPercent,
                    cornerRadiusDp = visual.cornerRadiusDp,
                    blurRadius = visual.blurRadius,
                    accent = visual.accent,
                    textMode = visual.textMode
                )
            )
        }
        refreshAll(context)
    }
}

internal object FocusWidgetAdapter : DotWidgetAdapter {
    override fun bindGalleryPreview(context: Context, view: View, appWidgetId: Int) {
        val cfg = FocusPrefs.loadConfig(context, appWidgetId)
        val now = SystemClock.elapsedRealtime()
        val state = FocusEngine.syncIfExpired(FocusPrefs.loadState(context, appWidgetId), now)
        val primary = cfg.visual.resolvedPrimaryTextColor()
        val secondary = cfg.visual.resolvedSecondaryTextColor()
        val accent = cfg.visual.accent.colorInt

        view.findViewById<ImageView>(R.id.focus_glass_bg)?.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = context,
                style = cfg.visual.style,
                opacityPercent = cfg.visual.opacityPercent,
                cornerRadiusDp = cfg.visual.cornerRadiusDp,
                blurRadius = cfg.visual.blurRadius,
                wallpaperFile = FocusPrefs.backgroundFile(context, appWidgetId),
                widthPx = 640,
                heightPx = 300
            )
        )
        view.findViewById<ImageView>(R.id.focus_dot_indicator)?.setColorFilter(if (state.isRunning) accent else secondary)
        val mins = if (state.phase == FocusPhase.FOCUS) state.preset.focusMinutes else state.preset.breakMinutes
        view.findViewById<TextView>(R.id.focus_phase_text)?.apply {
            text = "${state.phase.label} · ${mins}M"
            setTextColor(secondary)
        }
        view.findViewById<TextView>(R.id.focus_sessions_text)?.apply {
            text = String.format(Locale.ENGLISH, "%02d DONE", state.completedSessions)
            setTextColor(accent)
        }
        view.findViewById<View>(R.id.focus_chrono)?.visibility = View.GONE
        view.findViewById<TextView>(R.id.focus_time_static)?.apply {
            visibility = View.VISIBLE
            text = FocusEngine.formatMmSs(FocusEngine.remainingMs(state, now))
            setTextColor(primary)
        }
        view.findViewById<ImageView>(R.id.focus_dots_img)?.setImageBitmap(
            FocusRenderer.renderDotProgressStrip(
                fraction = if (state.isRunning) FocusEngine.progressFraction(state, now) else 0.35f,
                accentColor = accent,
                primaryTextColor = primary
            )
        )
        view.findViewById<TextView>(R.id.focus_btn_toggle)?.apply {
            text = if (state.isRunning) "❚❚ PAUSE" else "▶ START"
            setTextColor(accent)
        }
        view.findViewById<TextView>(R.id.focus_btn_reset)?.setTextColor(primary)
        view.findViewById<TextView>(R.id.focus_btn_mode)?.apply {
            text = "⇄ ${state.preset.focusMinutes}M"
            setTextColor(secondary)
        }
    }

    override fun buildPinPreview(context: Context, appWidgetId: Int): RemoteViews =
        FocusWidgetProvider.buildPreviewRemoteViews(context, appWidgetId)

    override fun refreshAll(context: Context) {
        FocusWidgetProvider.updateAllWidgets(context)
    }

    override fun applyGlobalTheme(context: Context, visual: GlassVisualState) {
        allIdsWithDefault(context, FocusWidgetProvider::class.java).forEach { id ->
            val cur = FocusPrefs.loadConfig(context, id)
            FocusPrefs.saveConfig(context, id, cur.copy(visual = visual))
        }
        refreshAll(context)
    }
}

internal object TelemetryWidgetAdapter : DotWidgetAdapter {
    override fun bindGalleryPreview(context: Context, view: View, appWidgetId: Int) {
        val cfg = TelemetryPrefs.load(context, appWidgetId)
        view.findViewById<ImageView>(R.id.tel_glass_bg)?.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = context,
                style = cfg.visual.style,
                opacityPercent = cfg.visual.opacityPercent,
                cornerRadiusDp = cfg.visual.cornerRadiusDp,
                blurRadius = cfg.visual.blurRadius,
                wallpaperFile = TelemetryPrefs.backgroundFile(context, appWidgetId),
                widthPx = 640,
                heightPx = 300
            )
        )
        view.findViewById<ImageView>(R.id.tel_content_img)?.setImageBitmap(
            TelemetryRenderer.renderTelemetryBitmap(context = context, config = cfg, widthPx = 640, heightPx = 300)
        )
        view.findViewById<ImageView>(R.id.tel_refresh_btn)?.setColorFilter(cfg.visual.resolvedSecondaryTextColor())
    }

    override fun buildPinPreview(context: Context, appWidgetId: Int): RemoteViews =
        TelemetryWidgetProvider.buildPreviewRemoteViews(context, appWidgetId)

    override fun refreshAll(context: Context) {
        TelemetryWidgetProvider.updateAllWidgets(context)
    }

    override fun applyGlobalTheme(context: Context, visual: GlassVisualState) {
        allIdsWithDefault(context, TelemetryWidgetProvider::class.java).forEach { id ->
            val cur = TelemetryPrefs.load(context, id)
            TelemetryPrefs.save(context, id, cur.copy(visual = visual))
        }
        refreshAll(context)
    }
}

internal object WeatherWidgetAdapter : DotWidgetAdapter {
    override fun bindGalleryPreview(context: Context, view: View, appWidgetId: Int) {
        val cfg = WeatherPrefs.loadConfig(context, appWidgetId)
        val snap = WeatherPrefs.loadCachedSnapshot(context, appWidgetId)
        view.findViewById<ImageView>(R.id.wth_glass_bg)?.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = context,
                style = cfg.visual.style,
                opacityPercent = cfg.visual.opacityPercent,
                cornerRadiusDp = cfg.visual.cornerRadiusDp,
                blurRadius = cfg.visual.blurRadius,
                wallpaperFile = WeatherPrefs.backgroundFile(context, appWidgetId),
                widthPx = 640,
                heightPx = 300
            )
        )
        view.findViewById<ImageView>(R.id.wth_content_img)?.setImageBitmap(
            WeatherRenderer.renderWeatherBitmap(context = context, config = cfg, snapshot = snap, widthPx = 640, heightPx = 300)
        )
        view.findViewById<ImageView>(R.id.wth_refresh_btn)?.setColorFilter(cfg.visual.resolvedSecondaryTextColor())
    }

    override fun buildPinPreview(context: Context, appWidgetId: Int): RemoteViews =
        WeatherWidgetProvider.buildPreviewRemoteViews(context, appWidgetId)

    override fun refreshAll(context: Context) {
        WeatherWidgetProvider.updateAllWidgets(context)
    }

    override fun applyGlobalTheme(context: Context, visual: GlassVisualState) {
        allIdsWithDefault(context, WeatherWidgetProvider::class.java).forEach { id ->
            val cur = WeatherPrefs.loadConfig(context, id)
            WeatherPrefs.saveConfig(context, id, cur.copy(visual = visual))
        }
        refreshAll(context)
    }
}

internal object MusicWidgetAdapter : DotWidgetAdapter {
    override val previewHeightDp: Int = 86

    override fun bindGalleryPreview(context: Context, view: View, appWidgetId: Int) {
        val cfg = MusicPrefs.loadConfig(context, appWidgetId)
        val primary = cfg.visual.resolvedPrimaryTextColor()
        val secondary = cfg.visual.resolvedSecondaryTextColor()
        val accent = cfg.visual.accent.colorInt

        view.findViewById<ImageView>(R.id.mus_glass_bg)?.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = context,
                style = cfg.visual.style,
                opacityPercent = cfg.visual.opacityPercent,
                cornerRadiusDp = cfg.visual.cornerRadiusDp,
                blurRadius = cfg.visual.blurRadius,
                wallpaperFile = MusicPrefs.backgroundFile(context, appWidgetId),
                widthPx = 640,
                heightPx = 220
            )
        )
        val snap = MusicPrefs.loadTrack(context)
        val (title, artist, playing) = MusicStateHelper.resolveDisplayLines(
            snapshot = snap,
            audioManagerActive = false,
            hasListenerAccess = DotMediaListenerService.isEnabled(context)
        )
        view.findViewById<ImageView>(R.id.mus_status_dot)?.setColorFilter(if (playing) accent else secondary)
        view.findViewById<TextView>(R.id.mus_title)?.apply {
            text = if (snap.title.isNotBlank()) title else "NOTHING AUDIO"
            setTextColor(primary)
        }
        view.findViewById<TextView>(R.id.mus_artist)?.apply {
            text = if (snap.artist.isNotBlank()) artist else "TAP PLAY TO CONTROL"
            setTextColor(secondary)
        }
        view.findViewById<TextView>(R.id.mus_btn_prev)?.setTextColor(primary)
        view.findViewById<TextView>(R.id.mus_btn_play)?.apply {
            text = if (playing) "❚❚" else "▶"
            setTextColor(accent)
        }
        view.findViewById<TextView>(R.id.mus_btn_next)?.setTextColor(primary)
        view.findViewById<ImageView>(R.id.mus_eq_img)?.apply {
            visibility = if (cfg.showEqualizer) View.VISIBLE else View.GONE
            if (cfg.showEqualizer) {
                setImageBitmap(
                    MusicRenderer.renderEqualizerDots(
                        isPlaying = true,
                        accentColor = accent,
                        primaryTextColor = primary
                    )
                )
            }
        }
    }

    override fun buildPinPreview(context: Context, appWidgetId: Int): RemoteViews =
        MusicWidgetProvider.buildPreviewRemoteViews(context, appWidgetId)

    override fun refreshAll(context: Context) {
        MusicWidgetProvider.updateAllWidgets(context)
    }

    override fun applyGlobalTheme(context: Context, visual: GlassVisualState) {
        allIdsWithDefault(context, MusicWidgetProvider::class.java).forEach { id ->
            val cur = MusicPrefs.loadConfig(context, id)
            MusicPrefs.saveConfig(context, id, cur.copy(visual = visual))
        }
        refreshAll(context)
    }
}
