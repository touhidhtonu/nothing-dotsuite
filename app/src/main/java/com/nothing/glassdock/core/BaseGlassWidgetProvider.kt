package com.nothing.glassdock.core

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.RemoteViews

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

    companion object {
        /**
         * Requests launcher widget pinning while bundling [previewViews] in
         * [AppWidgetManager.EXTRA_APPWIDGET_PREVIEW] so the pin dialog renders a live preview.
         */
        fun requestPinWithPreview(
            context: Context,
            providerClass: Class<out AppWidgetProvider>,
            previewViews: RemoteViews?
        ): Boolean {
            val mgr = AppWidgetManager.getInstance(context)
            if (!mgr.isRequestPinAppWidgetSupported) return false
            val extras = previewViews?.let { views ->
                Bundle().apply {
                    putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, views)
                }
            }
            return mgr.requestPinAppWidget(ComponentName(context, providerClass), extras, null)
        }
    }
}
