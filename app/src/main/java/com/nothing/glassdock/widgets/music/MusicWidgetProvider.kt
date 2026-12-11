package com.nothing.glassdock.widgets.music

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.widget.RemoteViews
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassRenderer

/**
 * Nothing OS Music Bar Widget.
 * Dispatches hardware media transport events universally and displays live metadata when connected.
 */
class MusicWidgetProvider : BaseGlassWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_PREV -> {
                dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                updateAllWidgets(context)
            }
            ACTION_PLAY_PAUSE -> {
                dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                val snap = MusicPrefs.loadTrack(context)
                MusicPrefs.saveTrack(context, snap.copy(isPlaying = !snap.isPlaying, updatedEpochMs = System.currentTimeMillis()))
                updateAllWidgets(context)
            }
            ACTION_NEXT -> {
                dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                updateAllWidgets(context)
            }
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> updateAllWidgets(context)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (id in appWidgetIds) {
            MusicPrefs.delete(context, id)
        }
    }

    override fun renderWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        const val ACTION_PREV = "com.nothing.glassdock.ACTION_MUSIC_PREV"
        const val ACTION_PLAY_PAUSE = "com.nothing.glassdock.ACTION_MUSIC_PLAY_PAUSE"
        const val ACTION_NEXT = "com.nothing.glassdock.ACTION_MUSIC_NEXT"

        private fun dispatchMediaKey(context: Context, keyCode: Int) {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val now = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }

        fun updateAllWidgets(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, MusicWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, mgr, id)
            }
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320).coerceAtLeast(220)
            val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 92).coerceAtLeast(64)
            val views = buildRemoteViews(
                context = context,
                appWidgetId = appWidgetId,
                widthDp = widthDp,
                heightDp = heightDp,
                renderWidthPx = 640,
                includeClickIntents = true
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun buildPreviewRemoteViews(
            context: Context,
            appWidgetId: Int = 0
        ): RemoteViews = buildRemoteViews(
            context = context,
            appWidgetId = appWidgetId,
            widthDp = 320,
            heightDp = 100,
            renderWidthPx = 440,
            includeClickIntents = false
        )

        fun resolvePlayerLabel(context: Context, pkg: String): String {
            if (pkg.isBlank()) return ""
            return runCatching {
                val ai = context.packageManager.getApplicationInfo(pkg, 0)
                context.packageManager.getApplicationLabel(ai).toString()
            }.getOrDefault("")
        }

        private fun buildRemoteViews(
            context: Context,
            appWidgetId: Int,
            widthDp: Int,
            heightDp: Int,
            renderWidthPx: Int,
            includeClickIntents: Boolean
        ): RemoteViews {
            val config = MusicPrefs.loadConfig(context, appWidgetId)
            val snap = MusicPrefs.loadTrack(context)
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val playerLabel = resolvePlayerLabel(context, config.playerPackage)
            val (title, artist, isPlaying) = MusicStateHelper.resolveDisplayLines(
                snapshot = snap,
                audioManagerActive = am?.isMusicActive == true,
                playerLabel = playerLabel
            )

            val views = RemoteViews(context.packageName, R.layout.widget_music_bar)
            val aspect = widthDp.toFloat() / heightDp.toFloat()
            val minH = (renderWidthPx * 140f / 640f).toInt().coerceAtLeast(100)
            val maxH = (renderWidthPx * 360f / 640f).toInt().coerceAtLeast(minH)
            val renderH = (renderWidthPx / aspect).toInt().coerceIn(minH, maxH)

            views.setImageViewBitmap(
                R.id.mus_glass_bg,
                GlassRenderer.renderDockBackground(
                    context = context,
                    style = config.visual.style,
                    opacityPercent = config.visual.opacityPercent,
                    cornerRadiusDp = config.visual.cornerRadiusDp,
                    blurRadius = config.visual.blurRadius,
                    wallpaperFile = MusicPrefs.backgroundFile(context, appWidgetId),
                    widthPx = renderWidthPx,
                    heightPx = renderH
                )
            )

            val primary = config.visual.resolvedPrimaryTextColor()
            val secondary = config.visual.resolvedSecondaryTextColor()
            val accent = config.visual.accent.colorInt

            views.setInt(R.id.mus_status_dot, "setColorFilter", if (isPlaying) accent else secondary)
            views.setTextViewText(R.id.mus_title, title)
            views.setTextColor(R.id.mus_title, primary)
            views.setTextViewText(R.id.mus_artist, artist)
            views.setTextColor(R.id.mus_artist, secondary)

            views.setTextColor(R.id.mus_btn_prev, primary)
            views.setTextViewText(R.id.mus_btn_play, if (isPlaying) "❚❚" else "▶")
            views.setTextColor(R.id.mus_btn_play, accent)
            views.setTextColor(R.id.mus_btn_next, primary)

            if (config.showEqualizer) {
                views.setViewVisibility(R.id.mus_eq_img, View.VISIBLE)
                views.setImageViewBitmap(
                    R.id.mus_eq_img,
                    MusicRenderer.renderEqualizerDots(
                        isPlaying = isPlaying,
                        accentColor = accent,
                        primaryTextColor = primary,
                        seed = (System.currentTimeMillis() / 1000L).toInt()
                    )
                )
            } else {
                views.setViewVisibility(R.id.mus_eq_img, View.GONE)
            }

            if (includeClickIntents) {
                views.setOnClickPendingIntent(R.id.mus_btn_prev, actionPending(context, appWidgetId, ACTION_PREV, 1))
                views.setOnClickPendingIntent(R.id.mus_btn_play, actionPending(context, appWidgetId, ACTION_PLAY_PAUSE, 2))
                views.setOnClickPendingIntent(R.id.mus_btn_next, actionPending(context, appWidgetId, ACTION_NEXT, 3))

                val targetPkg = config.playerPackage.ifBlank { snap.packageName }
                val launchIntent = if (targetPkg.isNotBlank()) {
                    context.packageManager.getLaunchIntentForPackage(targetPkg)
                } else {
                    null
                } ?: Intent(context, MusicConfigActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                views.setOnClickPendingIntent(
                    R.id.mus_info_area,
                    PendingIntent.getActivity(
                        context,
                        appWidgetId * 20 + 8,
                        launchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }

            return views
        }

        private fun actionPending(
            context: Context,
            appWidgetId: Int,
            action: String,
            offset: Int
        ): PendingIntent {
            val intent = Intent(context, MusicWidgetProvider::class.java).apply {
                this.action = action
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            return PendingIntent.getBroadcast(
                context,
                appWidgetId * 20 + offset,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
