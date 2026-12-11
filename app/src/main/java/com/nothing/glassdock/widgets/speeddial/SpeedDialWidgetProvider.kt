package com.nothing.glassdock.widgets.speeddial

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.nothing.glassdock.R
import com.nothing.glassdock.core.BaseGlassWidgetProvider
import com.nothing.glassdock.core.GlassRenderer

/**
 * One-Tap Speed Dial & Emergency (ICE) Glass Widget.
 * Lets users call or WhatsApp up to 3 top contacts in one tap, with Blood Group & SOS number.
 */
class SpeedDialWidgetProvider : BaseGlassWidgetProvider() {

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (id in appWidgetIds) {
            SpeedDialPrefs.delete(context, id)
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
        private val AVATAR_IDS = intArrayOf(R.id.sd_avatar_1, R.id.sd_avatar_2, R.id.sd_avatar_3)
        private val NAME_IDS = intArrayOf(R.id.sd_name_1, R.id.sd_name_2, R.id.sd_name_3)
        private val SUB_IDS = intArrayOf(R.id.sd_sub_1, R.id.sd_sub_2, R.id.sd_sub_3)
        private val CALL_IDS = intArrayOf(R.id.sd_call_1, R.id.sd_call_2, R.id.sd_call_3)
        private val WA_IDS = intArrayOf(R.id.sd_wa_1, R.id.sd_wa_2, R.id.sd_wa_3)
        private val ROW_IDS = intArrayOf(R.id.sd_row_1, R.id.sd_row_2, R.id.sd_row_3)

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320).coerceAtLeast(220)
            val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 170).coerceAtLeast(130)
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
            heightDp = 170,
            renderWidthPx = 480,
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
            val config = SpeedDialPrefs.load(context, appWidgetId)
            val views = RemoteViews(context.packageName, R.layout.widget_speed_dial)

            views.setImageViewBitmap(
                R.id.sd_glass_bg,
                SpeedDialBgHelper.render(
                    context = context,
                    appWidgetId = appWidgetId,
                    config = config,
                    widthDp = widthDp,
                    heightDp = heightDp,
                    renderWidthPx = renderWidthPx
                )
            )

            // Blood group + ICE emergency pill
            views.setTextViewText(R.id.sd_blood_badge, config.bloodGroup)
            views.setTextViewText(R.id.sd_ice_btn, "SOS ${config.emergencyNumber}")

            val configIntent = Intent(context, SpeedDialConfigActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            if (includeClickIntents) {
                val iceIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${config.emergencyNumber}")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                views.setOnClickPendingIntent(
                    R.id.sd_ice_btn,
                    PendingIntent.getActivity(
                        context,
                        appWidgetId * 100 + 99,
                        iceIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )

                // Tap blood badge to open configuration
                views.setOnClickPendingIntent(
                    R.id.sd_blood_badge,
                    PendingIntent.getActivity(
                        context,
                        appWidgetId * 100 + 98,
                        configIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }

            // Bind 3 speed dial contacts
            for (i in 0 until SpeedDialPrefs.CONTACT_COUNT) {
                val contact = config.contacts.getOrNull(i)
                val name = contact?.name?.ifBlank { "Contact ${i + 1}" } ?: "Contact ${i + 1}"
                val phone = contact?.phone.orEmpty()
                val initial = name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"

                views.setTextViewText(AVATAR_IDS[i], initial)
                views.setTextViewText(NAME_IDS[i], name)
                views.setTextViewText(
                    SUB_IDS[i],
                    if (phone.isNotBlank()) phone else "Tap to setup"
                )
                views.setViewVisibility(ROW_IDS[i], View.VISIBLE)

                if (includeClickIntents) {
                    if (phone.isNotBlank()) {
                        val callIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        views.setOnClickPendingIntent(
                            CALL_IDS[i],
                            PendingIntent.getActivity(
                                context,
                                appWidgetId * 100 + i * 2,
                                callIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                        )

                        val waNumber = phone.replace(Regex("[^0-9]"), "")
                        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waNumber")).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        views.setOnClickPendingIntent(
                            WA_IDS[i],
                            PendingIntent.getActivity(
                                context,
                                appWidgetId * 100 + i * 2 + 1,
                                waIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                        )
                    } else {
                        val slotCfgPending = PendingIntent.getActivity(
                            context,
                            appWidgetId * 100 + 50 + i,
                            configIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(CALL_IDS[i], slotCfgPending)
                        views.setOnClickPendingIntent(WA_IDS[i], slotCfgPending)
                    }
                }
            }

            return views
        }
    }
}

private object SpeedDialBgHelper {
    fun render(
        context: Context,
        appWidgetId: Int,
        config: SpeedDialConfig,
        widthDp: Int,
        heightDp: Int,
        renderWidthPx: Int
    ): android.graphics.Bitmap {
        val aspect = widthDp.toFloat() / heightDp.toFloat()
        val minH = (renderWidthPx * 220f / 640f).toInt().coerceAtLeast(150)
        val maxH = (renderWidthPx * 540f / 640f).toInt().coerceAtLeast(minH)
        val renderH = (renderWidthPx / aspect).toInt().coerceIn(minH, maxH)
        return GlassRenderer.renderDockBackground(
            context = context,
            style = config.style,
            opacityPercent = config.opacityPercent,
            cornerRadiusDp = config.cornerRadiusDp,
            blurRadius = config.blurRadius,
            wallpaperFile = SpeedDialPrefs.backgroundFile(context, appWidgetId),
            widthPx = renderWidthPx,
            heightPx = renderH
        )
    }
}
