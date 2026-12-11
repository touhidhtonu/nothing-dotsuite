package com.nothing.glassdock.widgets.prayer

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassRenderer

/**
 * Offline Prayer Times & Next Namaz Countdown Glass Widget.
 */
class PrayerWidgetProvider : BaseGlassWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_PRAYER_TICK,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                updateAllWidgets(context)
                scheduleNextPrayerTick(context)
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        scheduleNextPrayerTick(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmMgr.cancel(tickPendingIntent(context))
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (id in appWidgetIds) {
            PrayerPrefs.delete(context, id)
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
        const val ACTION_PRAYER_TICK = "com.nothing.glassdock.ACTION_PRAYER_TICK"

        fun updateAllWidgets(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, mgr, id)
            }
        }

        fun scheduleNextPrayerTick(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java))
            if (ids.isEmpty()) return

            val config = PrayerPrefs.load(context, ids[0])
            val triggerAt = maxOf(
                PrayerCalculator.nextTransitionEpochMillis(config),
                System.currentTimeMillis() + 60_000L
            )
            val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmMgr.set(AlarmManager.RTC, triggerAt, tickPendingIntent(context))
        }

        private fun tickPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, PrayerWidgetProvider::class.java).apply {
                action = ACTION_PRAYER_TICK
            }
            return PendingIntent.getBroadcast(
                context,
                77002,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320).coerceAtLeast(220)
            val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 150).coerceAtLeast(100)
            val views = buildRemoteViews(
                context = context,
                appWidgetId = appWidgetId,
                widthDp = widthDp,
                heightDp = heightDp,
                renderWidthPx = 640,
                includeClickIntent = true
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
            heightDp = 150,
            renderWidthPx = 420,
            includeClickIntent = false
        )

        private fun buildRemoteViews(
            context: Context,
            appWidgetId: Int,
            widthDp: Int,
            heightDp: Int,
            renderWidthPx: Int,
            includeClickIntent: Boolean
        ): RemoteViews {
            val config = PrayerPrefs.load(context, appWidgetId)
            val views = RemoteViews(context.packageName, R.layout.widget_prayer_times)

            val aspect = widthDp.toFloat() / heightDp.toFloat()
            val minH = (renderWidthPx * 220f / 640f).toInt().coerceAtLeast(140)
            val maxH = (renderWidthPx * 480f / 640f).toInt().coerceAtLeast(minH)
            val renderH = (renderWidthPx / aspect).toInt().coerceIn(minH, maxH)

            views.setImageViewBitmap(
                R.id.prayer_glass_bg,
                GlassRenderer.renderDockBackground(
                    context = context,
                    style = config.style,
                    opacityPercent = config.opacityPercent,
                    cornerRadiusDp = config.cornerRadiusDp,
                    blurRadius = config.blurRadius,
                    wallpaperFile = PrayerPrefs.backgroundFile(context, appWidgetId),
                    widthPx = renderWidthPx,
                    heightPx = renderH
                )
            )

            views.setImageViewBitmap(
                R.id.prayer_content_img,
                PrayerRenderer.renderPrayerBitmap(
                    context = context,
                    config = config,
                    widthPx = renderWidthPx,
                    heightPx = renderH
                )
            )

            if (includeClickIntent) {
                val configIntent = Intent(context, PrayerConfigActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                views.setOnClickPendingIntent(
                    R.id.prayer_root,
                    PendingIntent.getActivity(
                        context,
                        appWidgetId * 10 + 4,
                        configIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }

            return views
        }
    }
}
