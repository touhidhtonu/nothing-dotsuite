package com.nothing.glassdock.widgets.progress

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
 * Day, Month & Year Progress LED Dot-Matrix Widget.
 * Updates automatically via 30-min batched system widget updates and date/time broadcasts.
 */
class ProgressWidgetProvider : BaseGlassWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> updateAllWidgets(context)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (id in appWidgetIds) {
            ProgressPrefs.delete(context, id)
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
        fun updateAllWidgets(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, ProgressWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, mgr, id)
            }
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val config = ProgressPrefs.load(context, appWidgetId)
            val views = RemoteViews(context.packageName, R.layout.widget_dot_progress)

            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320).coerceAtLeast(200)
            val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 96).coerceAtLeast(64)
            val aspect = widthDp.toFloat() / heightDp.toFloat()
            val renderW = 640
            val renderH = (renderW / aspect).toInt().coerceIn(150, 420)

            views.setImageViewBitmap(
                R.id.progress_glass_bg,
                GlassRenderer.renderDockBackground(
                    context = context,
                    style = config.style,
                    opacityPercent = config.opacityPercent,
                    cornerRadiusDp = config.cornerRadiusDp,
                    blurRadius = config.blurRadius,
                    wallpaperFile = ProgressPrefs.backgroundFile(context, appWidgetId),
                    widthPx = renderW,
                    heightPx = renderH
                )
            )

            views.setImageViewBitmap(
                R.id.progress_content_img,
                ProgressRenderer.renderProgressBitmap(
                    context = context,
                    config = config,
                    widthPx = renderW,
                    heightPx = renderH
                )
            )

            val configIntent = Intent(context, ProgressConfigActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            views.setOnClickPendingIntent(
                R.id.progress_root,
                PendingIntent.getActivity(
                    context,
                    appWidgetId * 10 + 3,
                    configIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
