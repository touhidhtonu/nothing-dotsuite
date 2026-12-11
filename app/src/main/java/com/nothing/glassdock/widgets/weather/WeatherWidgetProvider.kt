package com.nothing.glassdock.widgets.weather

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassRenderer
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Nothing OS Dot-Matrix Weather Widget backed by Open-Meteo (with offline cache fallback).
 */
class WeatherWidgetProvider : BaseGlassWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val pendingResult = goAsync()
                val appContext = context.applicationContext
                executor.execute {
                    try {
                        val mgr = AppWidgetManager.getInstance(appContext)
                        val ids = mgr.getAppWidgetIds(ComponentName(appContext, WeatherWidgetProvider::class.java))
                        for (id in ids) {
                            fetchAndCacheWeather(appContext, id)
                            updateWidget(appContext, mgr, id)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // Render cached snapshot immediately so the widget is never blank, then refresh asynchronously
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val idsCopy = appWidgetIds.copyOf()
        executor.execute {
            try {
                for (id in idsCopy) {
                    if (fetchAndCacheWeather(appContext, id)) {
                        updateWidget(appContext, appWidgetManager, id)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (id in appWidgetIds) {
            WeatherPrefs.delete(context, id)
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
        const val ACTION_REFRESH = "com.nothing.glassdock.ACTION_WEATHER_REFRESH"
        private val executor = Executors.newSingleThreadExecutor()

        fun fetchAndCacheWeather(context: Context, appWidgetId: Int): Boolean {
            val cfg = WeatherPrefs.loadConfig(context, appWidgetId)
            val urlStr = WeatherEngine.buildOpenMeteoUrl(cfg.latitude, cfg.longitude)
            return runCatching {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6000
                    readTimeout = 6000
                    requestMethod = "GET"
                }
                try {
                    if (conn.responseCode in 200..299) {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val snap = WeatherEngine.parseOpenMeteoResponse(body, System.currentTimeMillis())
                        if (snap != null) {
                            WeatherPrefs.saveCachedSnapshot(context, appWidgetId, snap)
                            return@runCatching true
                        }
                    }
                    false
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(false)
        }

        fun updateAllWidgets(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, WeatherWidgetProvider::class.java))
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
            val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 148).coerceAtLeast(100)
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
            val config = WeatherPrefs.loadConfig(context, appWidgetId)
            val snap = WeatherPrefs.loadCachedSnapshot(context, appWidgetId)
            val views = RemoteViews(context.packageName, R.layout.widget_weather)

            val aspect = widthDp.toFloat() / heightDp.toFloat()
            val minH = (renderWidthPx * 220f / 640f).toInt().coerceAtLeast(140)
            val maxH = (renderWidthPx * 480f / 640f).toInt().coerceAtLeast(minH)
            val renderH = (renderWidthPx / aspect).toInt().coerceIn(minH, maxH)

            views.setImageViewBitmap(
                R.id.wth_glass_bg,
                GlassRenderer.renderDockBackground(
                    context = context,
                    style = config.visual.style,
                    opacityPercent = config.visual.opacityPercent,
                    cornerRadiusDp = config.visual.cornerRadiusDp,
                    blurRadius = config.visual.blurRadius,
                    wallpaperFile = WeatherPrefs.backgroundFile(context, appWidgetId),
                    widthPx = renderWidthPx,
                    heightPx = renderH
                )
            )
            views.setImageViewBitmap(
                R.id.wth_content_img,
                WeatherRenderer.renderWeatherBitmap(
                    context = context,
                    config = config,
                    snapshot = snap,
                    widthPx = renderWidthPx,
                    heightPx = renderH
                )
            )
            views.setInt(R.id.wth_refresh_btn, "setColorFilter", config.visual.resolvedSecondaryTextColor())

            if (includeClickIntents) {
                val cfgIntent = Intent(context, WeatherConfigActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                views.setOnClickPendingIntent(
                    R.id.wth_root,
                    PendingIntent.getActivity(
                        context,
                        appWidgetId * 10 + 7,
                        cfgIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )

                val refreshIntent = Intent(context, WeatherWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                views.setOnClickPendingIntent(
                    R.id.wth_refresh_btn,
                    PendingIntent.getBroadcast(
                        context,
                        appWidgetId * 10 + 8,
                        refreshIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }

            return views
        }
    }
}
