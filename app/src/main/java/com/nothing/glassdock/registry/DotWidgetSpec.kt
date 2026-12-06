package com.nothing.glassdock.registry

import android.app.Activity
import android.appwidget.AppWidgetProvider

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
    val previewLayoutResId: Int? = null
)
