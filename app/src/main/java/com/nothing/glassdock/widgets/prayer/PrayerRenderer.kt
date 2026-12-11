package com.nothing.glassdock.widgets.prayer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.nothing.glassdock.R
import java.util.Locale

/**
 * Renders the Prayer Times & Next Namaz Countdown foreground layout onto a crisp Bitmap.
 */
object PrayerRenderer {

    fun renderPrayerBitmap(
        context: Context,
        config: PrayerConfig,
        widthPx: Int = 640,
        heightPx: Int = 300
    ): Bitmap {
        val w = widthPx.coerceIn(360, 960)
        val h = heightPx.coerceIn(180, 520)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val res = PrayerCalculator.computeToday(config)
        val ndot = runCatching { ResourcesCompat.getFont(context, R.font.ndot) }.getOrNull()
            ?: Typeface.MONOSPACE
        val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val sansNorm = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        val primary = config.resolvedPrimaryTextColor()
        val secondary = config.resolvedSecondaryTextColor()
        val accent = config.accent.colorInt
        val isLightText = Color.red(primary) > 180

        val padX = w * 0.045f
        val topY = h * 0.17f

        // 1. Top Status Bar: Dot + NEXT PRAYER + Countdown + Hijri Date
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawCircle(padX + h * 0.018f, topY - h * 0.03f, h * 0.022f, dotPaint)

        val nextTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            typeface = ndot
            textSize = h * 0.095f
        }
        val nextText = "NEXT: ${res.nextName}"
        canvas.drawText(nextText, padX + h * 0.06f, topY, nextTitlePaint)

        val countdownPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = ndot
            textSize = h * 0.092f
        }
        val nextW = nextTitlePaint.measureText(nextText)
        canvas.drawText("  ${res.countdownText}", padX + h * 0.06f + nextW, topY, countdownPaint)

        val hijriPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondary
            typeface = ndot
            textSize = h * 0.075f
            textAlign = Paint.Align.RIGHT
        }
        val cityLabel = if (config.city == PrayerCity.CUSTOM) "CUSTOM" else config.city.label.uppercase(Locale.ENGLISH)
        canvas.drawText("${res.hijriDate} · $cityLabel", w - padX, topY, hijriPaint)

        // 2. Five Waqt Cards Row
        val names = arrayOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA")
        val cardTop = h * 0.27f
        val cardBottom = h * 0.90f
        val gap = w * 0.018f
        val totalCardsW = w - padX * 2f - gap * 4f
        val cardW = totalCardsW / 5f
        val cardR = h * 0.075f

        val normalBg = if (isLightText) Color.argb(26, 255, 255, 255) else Color.argb(22, 20, 20, 24)
        val normalBorder = if (isLightText) Color.argb(48, 255, 255, 255) else Color.argb(42, 20, 20, 24)
        val activeBg = Color.argb(38, Color.red(accent), Color.green(accent), Color.blue(accent))

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ndot
            textSize = h * 0.072f
            textAlign = Paint.Align.CENTER
        }
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = h * 0.115f
            textAlign = Paint.Align.CENTER
        }
        val ampmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansNorm
            textSize = h * 0.065f
            textAlign = Paint.Align.CENTER
        }

        for (i in 0 until 5) {
            val isNext = (i == res.nextIndex)
            val left = padX + i * (cardW + gap)
            val rect = RectF(left, cardTop, left + cardW, cardBottom)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isNext) activeBg else normalBg
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = if (isNext) 2.5f else 1.2f
                color = if (isNext) accent else normalBorder
            }
            canvas.drawRoundRect(rect, cardR, cardR, bgPaint)
            canvas.drawRoundRect(rect, cardR, cardR, borderPaint)

            val cx = rect.centerX()
            labelPaint.color = if (isNext) accent else secondary
            canvas.drawText(names[i], cx, cardTop + (cardBottom - cardTop) * 0.28f, labelPaint)

            val timeStr = res.timeAt(i, config.use24Hour)
            timePaint.color = if (isNext) accent else primary
            canvas.drawText(timeStr, cx, cardTop + (cardBottom - cardTop) * 0.64f, timePaint)

            if (!config.use24Hour) {
                val mins = when (i) {
                    0 -> res.fajrMins
                    1 -> res.dhuhrMins
                    2 -> res.asrMins
                    3 -> res.maghribMins
                    else -> res.ishaMins
                }
                val suffix = if (((mins % 1440) + 1440) % 1440 >= 720) "PM" else "AM"
                ampmPaint.color = if (isNext) accent else secondary
                canvas.drawText(suffix, cx, cardTop + (cardBottom - cardTop) * 0.84f, ampmPaint)
            }
        }

        return bmp
    }
}
