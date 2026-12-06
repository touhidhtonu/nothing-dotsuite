package com.nothing.glassdock.core

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle

/**
 * Base AppWidgetProvider for DotSuite community widgets.
 * Handles sizing, lifecycle hooks, and shared frosted glass background rendering.
 */
abstract class BaseGlassWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            renderWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        renderWidget(context, appWidgetManager, appWidgetId)
    }

    protected abstract fun renderWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    )

    protected fun renderGlassCard(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        style: GlassStyle = GlassStyle.DARK_FROST,
        opacityPercent: Int = 44,
        cornerRadiusDp: Int = 26
    ): Bitmap {
        val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
        val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320).coerceAtLeast(180)
        val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140).coerceAtLeast(72)
        val aspect = widthDp.toFloat() / heightDp.toFloat()
        val renderW = 640
        val renderH = (renderW / aspect).toInt().coerceIn(140, 480)

        return GlassRenderer.renderDockBackground(
            context = context,
            style = style,
            opacityPercent = opacityPercent,
            cornerRadiusDp = cornerRadiusDp,
            blurRadius = 18,
            widthPx = renderW,
            heightPx = renderH
        )
    }
}
