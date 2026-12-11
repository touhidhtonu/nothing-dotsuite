package com.nothing.glassdock.widgets.dock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.nothing.glassdock.R
import com.nothing.glassdock.core.GlassRenderer

class GlassDockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (appWidgetId in appWidgetIds) {
            DockPrefs.delete(context, appWidgetId)
        }
    }

    companion object {
        private val SLOT_VIEW_IDS = intArrayOf(
            R.id.slot_1,
            R.id.slot_2,
            R.id.slot_3,
            R.id.slot_4
        )

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320).coerceAtLeast(220)
            val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 72).coerceAtLeast(56)
            val views = buildRemoteViews(
                context = context,
                appWidgetId = appWidgetId,
                widthDp = widthDp,
                heightDp = heightDp,
                renderWidthPx = 960,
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
            heightDp = 72,
            renderWidthPx = 560,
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
            val config = DockPrefs.load(context, appWidgetId)
            val views = RemoteViews(context.packageName, R.layout.widget_glass_dock)

            val aspect = widthDp.toFloat() / heightDp.toFloat()
            val minH = (renderWidthPx * 150f / 960f).toInt().coerceAtLeast(90)
            val maxH = (renderWidthPx * 380f / 960f).toInt().coerceAtLeast(minH)
            val renderH = (renderWidthPx / aspect).toInt().coerceIn(minH, maxH)

            val glassBitmap = GlassRenderer.renderDockBackground(
                context = context,
                style = config.style,
                opacityPercent = config.opacityPercent,
                cornerRadiusDp = config.cornerRadiusDp,
                blurRadius = config.blurRadius,
                wallpaperFile = DockPrefs.wallpaperFile(context, appWidgetId),
                widthPx = renderWidthPx,
                heightPx = renderH
            )
            views.setImageViewBitmap(R.id.dock_glass_bg, glassBitmap)

            val pm = context.packageManager
            SLOT_VIEW_IDS.forEachIndexed { index, viewId ->
                val pkg = config.slots.getOrNull(index)
                val launchIntent = pkg?.let { pm.getLaunchIntentForPackage(it) }

                if (pkg != null && launchIntent != null) {
                    runCatching {
                        val appIcon = pm.getApplicationIcon(pkg)
                        views.setImageViewBitmap(viewId, GlassRenderer.drawableToBitmap(appIcon))
                    }.onFailure {
                        views.setImageViewResource(viewId, R.drawable.ic_placeholder_app)
                    }

                    if (includeClickIntents) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        val pendingIntent = PendingIntent.getActivity(
                            context,
                            appWidgetId * 10 + index,
                            launchIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(viewId, pendingIntent)
                    }
                } else {
                    views.setImageViewResource(viewId, R.drawable.ic_placeholder_app)
                    if (includeClickIntents) {
                        val configIntent = Intent(context, DockConfigActivity::class.java).apply {
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        val pendingIntent = PendingIntent.getActivity(
                            context,
                            appWidgetId * 10 + index,
                            configIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(viewId, pendingIntent)
                    }
                }
            }

            return views
        }
    }
}
