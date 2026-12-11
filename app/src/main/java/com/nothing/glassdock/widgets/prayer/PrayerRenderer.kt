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
 * Automatically scales header and card text so strings never overlap at any widget size.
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

        val padX = w * 0.048f
        val usableW = w - padX * 2f
        val topY = h * 0.17f

        // 1. Top Status Bar: Dot + Next Prayer + Countdown (left) and Hijri + City (right)
        val dotR = h * 0.02f
        val dotCx = padX + dotR
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawCircle(dotCx, topY - h * 0.028f, dotR, dotPaint)

        val textStartX = padX + dotR * 2.8f
        val leftAvailW = usableW - dotR * 2.8f

        val nextTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            typeface = ndot
        }
        val countdownPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = ndot
        }
        val hijriPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondary
            typeface = ndot
            textAlign = Paint.Align.RIGHT
        }

        val nextText = res.nextName
        val countdownStr = " ${res.countdownText}"
        val cityLabel = if (config.city == PrayerCity.CUSTOM) "CUSTOM" else config.city.label.uppercase(Locale.ENGLISH)
        val rightText = "${res.hijriDate} · $cityLabel"

        // Dynamically scale top bar fonts so left & right never collide
        var topScale = 1f
        val minGap = w * 0.035f
        while (topScale > 0.52f) {
            nextTitlePaint.textSize = h * 0.088f * topScale
            countdownPaint.textSize = h * 0.085f * topScale
            hijriPaint.textSize = h * 0.068f * topScale
            val leftW = nextTitlePaint.measureText(nextText) + countdownPaint.measureText(countdownStr)
            val rightW = hijriPaint.measureText(rightText)
            if (leftW + rightW + minGap <= leftAvailW) break
            topScale -= 0.05f
        }

        canvas.drawText(nextText, textStartX, topY, nextTitlePaint)
        val nextW = nextTitlePaint.measureText(nextText)
        canvas.drawText(countdownStr, textStartX + nextW, topY, countdownPaint)
        canvas.drawText(rightText, w - padX, topY, hijriPaint)

        // 2. Five Waqt Cards Row
        val names = arrayOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA")
        val cardTop = h * 0.27f
        val cardBottom = h * 0.90f
        val gap = w * 0.018f
        val totalCardsW = usableW - gap * 4f
        val cardW = totalCardsW / 5f
        val cardR = h * 0.075f

        val normalBg = if (isLightText) Color.argb(26, 255, 255, 255) else Color.argb(22, 20, 20, 24)
        val normalBorder = if (isLightText) Color.argb(48, 255, 255, 255) else Color.argb(42, 20, 20, 24)
        val activeBg = Color.argb(38, Color.red(accent), Color.green(accent), Color.blue(accent))

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ndot
            textAlign = Paint.Align.CENTER
        }
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textAlign = Paint.Align.CENTER
        }
        val ampmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansNorm
            textSize = h * 0.062f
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

            // Fit label inside card width cleanly (especially MAGHRIB)
            var lblSize = h * 0.064f
            labelPaint.textSize = lblSize
            while (labelPaint.measureText(names[i]) > cardW * 0.86f && lblSize > h * 0.04f) {
                lblSize -= 1f
                labelPaint.textSize = lblSize
            }
            labelPaint.color = if (isNext) accent else secondary
            canvas.drawText(names[i], cx, cardTop + (cardBottom - cardTop) * 0.28f, labelPaint)

            val timeStr = res.timeAt(i, config.use24Hour)
            var tSize = h * 0.112f
            timePaint.textSize = tSize
            while (timePaint.measureText(timeStr) > cardW * 0.88f && tSize > h * 0.065f) {
                tSize -= 1f
                timePaint.textSize = tSize
            }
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
