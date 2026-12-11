package com.nothing.glassdock.widgets.music

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.roundToInt

/**
 * Renders the Nothing LED dot-matrix equalizer strip for the Music Bar widget.
 */
object MusicRenderer {

    fun renderEqualizerDots(
        isPlaying: Boolean,
        accentColor: Int,
        primaryTextColor: Int,
        seed: Int = 1,
        widthPx: Int = 180,
        heightPx: Int = 56
    ): Bitmap {
        val w = widthPx.coerceIn(100, 320)
        val h = heightPx.coerceIn(32, 100)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val isLight = Color.red(primaryTextColor) > 180
        val emptyColor = if (isLight) Color.argb(40, 255, 255, 255) else Color.argb(36, 20, 20, 24)
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emptyColor }

        val cols = 8
        val rows = 5
        val levels = MusicStateHelper.buildEqualizerLevels(isPlaying, cols, seed)
        val stepX = w.toFloat() / cols.toFloat()
        val stepY = h.toFloat() / rows.toFloat()
        val r = minOf(stepX, stepY) * 0.30f

        for (c in 0 until cols) {
            val activeRows = (levels[c] * rows).roundToInt().coerceIn(1, rows)
            val cx = stepX * (c + 0.5f)
            for (rowFromBottom in 0 until rows) {
                val yIdx = rows - 1 - rowFromBottom
                val cy = stepY * (yIdx + 0.5f)
                val paint = if (rowFromBottom < activeRows) activePaint else dimPaint
                canvas.drawCircle(cx, cy, r, paint)
            }
        }
        return bmp
    }
}
