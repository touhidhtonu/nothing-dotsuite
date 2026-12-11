package com.nothing.glassdock.widgets.focus

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassRenderer
import java.util.Locale

/**
 * Interactive Nothing-inspired Pomodoro & Deep Focus timer widget.
 */
class FocusWidgetProvider : BaseGlassWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val now = SystemClock.elapsedRealtime()

        when (intent.action) {
            ACTION_TOGGLE -> if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val next = FocusEngine.toggle(FocusPrefs.loadState(context, widgetId), now)
                FocusPrefs.saveState(context, widgetId, next)
                syncAlarm(context, widgetId, next)
                renderWidget(context, AppWidgetManager.getInstance(context), widgetId)
            }
            ACTION_RESET -> if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val next = FocusEngine.reset(FocusPrefs.loadState(context, widgetId))
                FocusPrefs.saveState(context, widgetId, next)
                syncAlarm(context, widgetId, next)
                renderWidget(context, AppWidgetManager.getInstance(context), widgetId)
            }
            ACTION_CYCLE_PRESET -> if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val next = FocusEngine.cyclePreset(FocusPrefs.loadState(context, widgetId))
                FocusPrefs.saveState(context, widgetId, next)
                syncAlarm(context, widgetId, next)
                renderWidget(context, AppWidgetManager.getInstance(context), widgetId)
            }
            ACTION_FINISH,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> updateAllWidgets(context)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (id in appWidgetIds) {
            cancelAlarm(context, id)
            FocusPrefs.delete(context, id)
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
        const val ACTION_TOGGLE = "com.nothing.glassdock.ACTION_FOCUS_TOGGLE"
        const val ACTION_RESET = "com.nothing.glassdock.ACTION_FOCUS_RESET"
        const val ACTION_CYCLE_PRESET = "com.nothing.glassdock.ACTION_FOCUS_PRESET"
        const val ACTION_FINISH = "com.nothing.glassdock.ACTION_FOCUS_FINISH"

        fun updateAllWidgets(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, FocusWidgetProvider::class.java))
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
            val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140).coerceAtLeast(100)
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
            heightDp = 148,
            renderWidthPx = 420,
            includeClickIntents = false
        )

        private fun buildRemoteViews(
            context: Context,
            appWidgetId: Int,
            widthDp: Int,
            heightDp: Int,
            renderWidthPx: Int,
            includeClickIntents: Boolean
        ): RemoteViews {
            val now = SystemClock.elapsedRealtime()
            val config = FocusPrefs.loadConfig(context, appWidgetId)
            val rawState = FocusPrefs.loadState(context, appWidgetId)
            val state = FocusEngine.syncIfExpired(rawState, now)
            if (state != rawState) {
                FocusPrefs.saveState(context, appWidgetId, state)
                syncAlarm(context, appWidgetId, state)
            }

            val views = RemoteViews(context.packageName, R.layout.widget_dot_focus)
            val aspect = widthDp.toFloat() / heightDp.toFloat()
            val minH = (renderWidthPx * 220f / 640f).toInt().coerceAtLeast(140)
            val maxH = (renderWidthPx * 480f / 640f).toInt().coerceAtLeast(minH)
            val renderH = (renderWidthPx / aspect).toInt().coerceIn(minH, maxH)

            views.setImageViewBitmap(
                R.id.focus_glass_bg,
                GlassRenderer.renderDockBackground(
                    context = context,
                    style = config.visual.style,
                    opacityPercent = config.visual.opacityPercent,
                    cornerRadiusDp = config.visual.cornerRadiusDp,
                    blurRadius = config.visual.blurRadius,
                    wallpaperFile = FocusPrefs.backgroundFile(context, appWidgetId),
                    widthPx = renderWidthPx,
                    heightPx = renderH
                )
            )

            bindContent(context, views, config, state, now)

            if (includeClickIntents) {
                views.setOnClickPendingIntent(
                    R.id.focus_btn_toggle,
                    actionPending(context, appWidgetId, ACTION_TOGGLE, 1)
                )
                views.setOnClickPendingIntent(
                    R.id.focus_btn_reset,
                    actionPending(context, appWidgetId, ACTION_RESET, 2)
                )
                views.setOnClickPendingIntent(
                    R.id.focus_btn_mode,
                    actionPending(context, appWidgetId, ACTION_CYCLE_PRESET, 3)
                )

                val cfgIntent = Intent(context, FocusConfigActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                views.setOnClickPendingIntent(
                    R.id.focus_header_row,
                    PendingIntent.getActivity(
                        context,
                        appWidgetId * 20 + 9,
                        cfgIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }

            return views
        }

        private fun bindContent(
            context: Context,
            views: RemoteViews,
            config: FocusConfig,
            state: FocusTimerState,
            nowElapsedMs: Long
        ) {
            val primary = config.visual.resolvedPrimaryTextColor()
            val secondary = config.visual.resolvedSecondaryTextColor()
            val accent = config.visual.accent.colorInt

            val dotColor = if (state.isRunning) accent else secondary
            views.setInt(R.id.focus_dot_indicator, "setColorFilter", dotColor)

            val durMins = if (state.phase == FocusPhase.FOCUS) state.preset.focusMinutes else state.preset.breakMinutes
            views.setTextViewText(R.id.focus_phase_text, "${state.phase.label} · ${durMins}M")
            views.setTextColor(R.id.focus_phase_text, secondary)

            views.setTextViewText(R.id.focus_sessions_text, String.format(Locale.ENGLISH, "%02d DONE", state.completedSessions))
            views.setTextColor(R.id.focus_sessions_text, accent)

            if (state.isRunning) {
                views.setViewVisibility(R.id.focus_time_static, View.GONE)
                views.setViewVisibility(R.id.focus_chrono, View.VISIBLE)
                views.setChronometerCountDown(R.id.focus_chrono, true)
                views.setChronometer(R.id.focus_chrono, state.endElapsedMs, null, true)
                views.setTextColor(R.id.focus_chrono, primary)
                views.setTextViewText(R.id.focus_btn_toggle, "❚❚ PAUSE")
            } else {
                views.setViewVisibility(R.id.focus_chrono, View.GONE)
                views.setViewVisibility(R.id.focus_time_static, View.VISIBLE)
                views.setTextViewText(
                    R.id.focus_time_static,
                    FocusEngine.formatMmSs(FocusEngine.remainingMs(state, nowElapsedMs))
                )
                views.setTextColor(R.id.focus_time_static, primary)
                views.setTextViewText(R.id.focus_btn_toggle, "▶ START")
            }

            views.setTextColor(R.id.focus_btn_toggle, accent)
            views.setTextColor(R.id.focus_btn_reset, primary)
            views.setTextViewText(R.id.focus_btn_mode, "⇄ ${state.preset.focusMinutes}M")
            views.setTextColor(R.id.focus_btn_mode, secondary)

            val frac = FocusEngine.progressFraction(state, nowElapsedMs)
            views.setImageViewBitmap(
                R.id.focus_dots_img,
                FocusRenderer.renderDotProgressStrip(
                    fraction = frac,
                    accentColor = accent,
                    primaryTextColor = primary
                )
            )
        }

        private fun actionPending(
            context: Context,
            appWidgetId: Int,
            action: String,
            slotOffset: Int
        ): PendingIntent {
            val intent = Intent(context, FocusWidgetProvider::class.java).apply {
                this.action = action
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            return PendingIntent.getBroadcast(
                context,
                appWidgetId * 20 + slotOffset,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun syncAlarm(context: Context, appWidgetId: Int, state: FocusTimerState) {
            val mgr = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pending = actionPending(context, appWidgetId, ACTION_FINISH, 7)
            if (state.isRunning && state.endElapsedMs > 0L) {
                mgr.set(AlarmManager.ELAPSED_REALTIME, state.endElapsedMs, pending)
            } else {
                mgr.cancel(pending)
            }
        }

        private fun cancelAlarm(context: Context, appWidgetId: Int) {
            val mgr = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            mgr.cancel(actionPending(context, appWidgetId, ACTION_FINISH, 7))
        }
    }
}
