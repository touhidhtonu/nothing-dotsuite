package com.nothing.glassdock.widgets.clock

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassStyle

/**
 * Minimal frosted-glass clock & date widget using Nothing dot-matrix typography.
 * Serves as a clean template for community contributors.
 */
class DotClockWidgetProvider : BaseGlassWidgetProvider() {

    override fun renderWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_dot_clock)
        val glassBg = renderGlassCard(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetId = appWidgetId,
            style = GlassStyle.NOTHING_FROST,
            opacityPercent = 48,
            cornerRadiusDp = 26
        )
        views.setImageViewBitmap(R.id.clock_glass_bg, glassBg)
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
