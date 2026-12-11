package com.nothing.glassdock.widgets.focus

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.roundToInt

/**
 * Renders the Nothing LED dot-matrix progress bar for the Focus Pomodoro widget.
 */
object FocusRenderer {

    fun renderDotProgressStrip(
        fraction: Float,
        accentColor: Int,
        primaryTextColor: Int,
        dotCount: Int = 20,
        widthPx: Int = 520,
        heightPx: Int = 28
    ): Bitmap {
        val w = widthPx.coerceIn(240, 800)
        val h = heightPx.coerceIn(18, 48)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val isLightText = Color.red(primaryTextColor) > 180
        val emptyColor = if (isLightText) Color.argb(46, 255, 255, 255) else Color.argb(42, 20, 20, 24)
        val filledPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emptyColor }

        val count = dotCount.coerceIn(10, 28)
        val step = w.toFloat() / count.toFloat()
        val dotR = minOf(step * 0.30f, h * 0.34f)
        val cy = h / 2f
        val filled = (fraction.coerceIn(0f, 1f) * count).roundToInt().coerceIn(0, count)

        for (i in 0 until count) {
            val cx = step * (i + 0.5f)
            canvas.drawCircle(cx, cy, dotR, if (i < filled) filledPaint else emptyPaint)
        }
        return bmp
    }
}
