package com.nothing.glassdock.widgets.clock

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.BatteryManager
import android.provider.AlarmClock
import android.view.View
import android.widget.RemoteViews
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassRenderer
import java.util.Calendar

/**
 * Highly customizable Nothing OS frosted-glass Clock & Calendar widget.
 * Supports 5 layouts (Digital Split, Digital Center, Analog, Hybrid, Analog + Calendar),
 * accent themes, 12h/24h/seconds, battery visibility, week-start day, and tap actions.
 */
class DotClockWidgetProvider : BaseGlassWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_MIDNIGHT_UPDATE,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                updateAllWidgets(context)
                scheduleNextMidnightUpdate(context)
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        scheduleNextMidnightUpdate(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelMidnightUpdate(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (id in appWidgetIds) {
            DotClockPrefs.delete(context, id)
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
        const val ACTION_MIDNIGHT_UPDATE = "com.nothing.glassdock.ACTION_MIDNIGHT_UPDATE"

        fun updateAllWidgets(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, DotClockWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, mgr, id)
            }
        }

        fun scheduleNextMidnightUpdate(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, DotClockWidgetProvider::class.java))
            if (ids.isEmpty()) return

            val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val nextMidnight = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 5)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            alarmMgr.set(AlarmManager.RTC, nextMidnight, midnightPendingIntent(context))
        }

        fun cancelMidnightUpdate(context: Context) {
            val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmMgr.cancel(midnightPendingIntent(context))
        }

        private fun midnightPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, DotClockWidgetProvider::class.java).apply {
                action = ACTION_MIDNIGHT_UPDATE
            }
            return PendingIntent.getBroadcast(
                context,
                77001,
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
            val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320).coerceAtLeast(180)
            val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140).coerceAtLeast(90)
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
            heightDp = 150,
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
            val config = DotClockPrefs.load(context, appWidgetId)
            val views = RemoteViews(context.packageName, config.design.layoutRes)
            val primary = config.resolvedPrimaryTextColor()
            val secondary = config.resolvedSecondaryTextColor()
            val accent = config.accent.colorInt

            val aspect = widthDp.toFloat() / heightDp.toFloat()
            val minH = (renderWidthPx * 160f / 640f).toInt().coerceAtLeast(110)
            val maxH = (renderWidthPx * 480f / 640f).toInt().coerceAtLeast(minH)
            val renderH = (renderWidthPx / aspect).toInt().coerceIn(minH, maxH)

            val glassBg = GlassRenderer.renderDockBackground(
                context = context,
                style = config.style,
                opacityPercent = config.opacityPercent,
                cornerRadiusDp = config.cornerRadiusDp,
                blurRadius = config.blurRadius,
                wallpaperFile = DotClockPrefs.backgroundFile(context, appWidgetId),
                widthPx = renderWidthPx,
                heightPx = renderH
            )
            views.setImageViewBitmap(R.id.clock_glass_bg, glassBg)

            if (config.design == ClockDesign.ANALOG_CALENDAR) {
                views.setImageViewBitmap(
                    R.id.clock_calendar_img,
                    CalendarRenderer.renderMonthBitmap(
                        context = context,
                        accentColor = accent,
                        primaryTextColor = primary,
                        secondaryTextColor = secondary,
                        weekStartDay = config.weekStart.calendarDay
                    )
                )
                if (includeClickIntents) {
                    val refreshIntent = Intent(context, DotClockWidgetProvider::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(appWidgetId))
                    }
                    views.setOnClickPendingIntent(
                        R.id.clock_cal_refresh,
                        PendingIntent.getBroadcast(
                            context,
                            appWidgetId * 10 + 2,
                            refreshIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                    )
                }
            } else {
                val hasDigitalTime = config.design != ClockDesign.ANALOG_MINIMAL
                if (hasDigitalTime) {
                    val (fmt12, fmt24) = DotClockBinder.resolveTimeFormats(config)
                    views.setCharSequence(R.id.clock_time, "setFormat12Hour", fmt12)
                    views.setCharSequence(R.id.clock_time, "setFormat24Hour", fmt24)
                    views.setTextColor(R.id.clock_time, primary)

                    when (config.timeFormat) {
                        ClockTimeFormat.HOUR_24 -> views.setViewVisibility(R.id.clock_ampm, View.GONE)
                        ClockTimeFormat.HOUR_12 -> {
                            views.setViewVisibility(R.id.clock_ampm, View.VISIBLE)
                            views.setCharSequence(R.id.clock_ampm, "setFormat12Hour", "a")
                            views.setCharSequence(R.id.clock_ampm, "setFormat24Hour", "a")
                        }
                        ClockTimeFormat.AUTO -> {
                            views.setViewVisibility(R.id.clock_ampm, View.VISIBLE)
                            views.setCharSequence(R.id.clock_ampm, "setFormat12Hour", "a")
                            views.setCharSequence(R.id.clock_ampm, "setFormat24Hour", "")
                        }
                    }
                    views.setTextColor(R.id.clock_ampm, accent)
                }

                if (config.design == ClockDesign.DIGITAL_SPLIT || config.design == ClockDesign.DIGITAL_MINIMAL) {
                    views.setInt(R.id.clock_dot_accent, "setColorFilter", accent)
                }

                val dateVis = if (config.showDate) View.VISIBLE else View.GONE
                if (config.design == ClockDesign.DIGITAL_SPLIT || config.design == ClockDesign.ANALOG_MINIMAL) {
                    views.setTextColor(
                        R.id.clock_day,
                        if (config.design == ClockDesign.ANALOG_MINIMAL) accent else secondary
                    )
                    views.setViewVisibility(R.id.clock_day, dateVis)
                }

                views.setTextColor(
                    R.id.clock_date,
                    if (config.design == ClockDesign.ANALOG_MINIMAL) primary else secondary
                )
                views.setViewVisibility(R.id.clock_date, dateVis)

                if (config.design == ClockDesign.DIGITAL_SPLIT) {
                    views.setViewVisibility(R.id.clock_date_pill_wrap, dateVis)
                    views.setInt(R.id.clock_date_pill_bg, "setColorFilter", accent)
                    val isWhite = Color.red(accent) > 200 && Color.green(accent) > 200 && Color.blue(accent) > 200
                    views.setTextColor(R.id.clock_date_pill, if (isWhite) Color.parseColor("#141418") else Color.WHITE)
                }

                views.setViewVisibility(
                    R.id.clock_battery_group,
                    if (config.showBattery) View.VISIBLE else View.GONE
                )
                val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
                val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100)
                val isCharging = bm?.isCharging == true
                views.setTextViewText(
                    R.id.clock_battery_label,
                    if (isCharging) "CHARGING" else if (config.design == ClockDesign.DIGITAL_MINIMAL) "BAT" else "BATTERY"
                )
                views.setTextColor(R.id.clock_battery_label, secondary)
                views.setTextViewText(R.id.clock_battery_value, if (pct != null && pct >= 0) "$pct%" else "--%")
                views.setTextColor(R.id.clock_battery_value, primary)
            }

            // Tap action
            if (includeClickIntents) {
                val tapIntent = resolveTapIntent(context, config, appWidgetId)
                views.setOnClickPendingIntent(
                    R.id.clock_root,
                    PendingIntent.getActivity(
                        context,
                        appWidgetId * 10 + 1,
                        tapIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }

            return views
        }

        private fun resolveTapIntent(
            context: Context,
            config: DotClockConfig,
            appWidgetId: Int
        ): Intent {
            val settingsIntent = Intent(context, DotClockConfigActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val candidate = when (config.tapAction) {
                ClockTapAction.OPEN_SETTINGS -> return settingsIntent
                ClockTapAction.OPEN_CALENDAR -> Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_APP_CALENDAR)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                ClockTapAction.OPEN_CLOCK -> Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            return if (candidate.resolveActivity(context.packageManager) != null) candidate else settingsIntent
        }
    }
}
