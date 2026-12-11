package com.nothing.glassdock.registry

import android.app.Activity
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.nothing.glassdock.core.GlassVisualState

/**
 * Contract each widget provides so the Gallery and Preset Sync work generically
 * without hardcoded widget-ID branches (Open/Closed Principle).
 */
interface DotWidgetAdapter {
    val previewHeightDp: Int? get() = null

    fun resolvePreviewLayoutRes(
        context: Context,
        defaultLayoutRes: Int?,
        appWidgetId: Int
    ): Int? = defaultLayoutRes

    fun bindGalleryPreview(context: Context, view: View, appWidgetId: Int)

    fun buildPinPreview(context: Context, appWidgetId: Int): RemoteViews

    fun refreshAll(context: Context)

    fun applyGlobalTheme(context: Context, visual: GlassVisualState)
}

/**
 * Metadata for a widget displayed in the DotSuite Widget Gallery.
 * Contributors add an entry in [DotWidgetRegistry] to publish their widget.
 */
data class DotWidgetSpec(
    val id: String,
    val title: String,
    val description: String,
    val author: String,
    val authorGithub: String,
    val sizeLabel: String,
    val category: String,
    val providerClass: Class<out AppWidgetProvider>,
    val configActivityClass: Class<out Activity>? = null,
    val previewLayoutResId: Int? = null,
    val adapter: DotWidgetAdapter? = null
)
