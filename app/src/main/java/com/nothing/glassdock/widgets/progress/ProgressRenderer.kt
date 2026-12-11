package com.nothing.glassdock.widgets.progress

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.nothing.glassdock.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Renders Nothing-inspired LED dot-matrix progress bars for Day, Month, and Year progress.
 * Dynamically scales typography so left/right labels never overlap at any widget width.
 */
object ProgressRenderer {

    private data class ProgressRow(
        val title: String,
        val subtitle: String,
        val fraction: Float,
        val percentText: String
    )

    fun renderProgressBitmap(
        context: Context,
        config: ProgressConfig,
        widthPx: Int = 640,
        heightPx: Int = 220
    ): Bitmap {
        val w = widthPx.coerceIn(320, 960)
        val h = heightPx.coerceIn(120, 420)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val rows = buildRows(config.mode)
        val ndot = runCatching { ResourcesCompat.getFont(context, R.font.ndot) }.getOrNull()
            ?: Typeface.MONOSPACE

        val primary = config.resolvedPrimaryTextColor()
        val secondary = config.resolvedSecondaryTextColor()
        val accent = config.accent.colorInt

        val isLightText = Color.red(primary) > 180
        val emptyDotColor = if (isLightText) Color.argb(46, 255, 255, 255) else Color.argb(42, 20, 20, 24)

        val padX = w * 0.06f
        val usableW = w - padX * 2f

        val rowCount = rows.size
        val topMargin = h * (if (rowCount == 1) 0.22f else 0.14f)
        val bottomMargin = h * (if (rowCount == 1) 0.18f else 0.11f)
        val slotH = (h - topMargin - bottomMargin) / rowCount

        val baseTitleSize = if (rowCount == 1) h * 0.135f else h * 0.105f
        val baseSubSize = if (rowCount == 1) h * 0.095f else h * 0.078f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            typeface = ndot
        }
        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = ndot
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondary
            typeface = ndot
            textAlign = Paint.Align.RIGHT
        }
        val filledDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        val emptyDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emptyDotColor }

        val dotCount = config.dotCount.coerceIn(12, 28)

        rows.forEachIndexed { index, row ->
            val rowTop = topMargin + index * slotH
            val labelY = rowTop + slotH * 0.34f

            // Auto-scale header sizes so "TITLE 86%" and "3H 20M LEFT" never overlap
            var scale = 1f
            val minGap = w * 0.04f
            while (scale > 0.55f) {
                titlePaint.textSize = baseTitleSize * scale
                pctPaint.textSize = baseTitleSize * scale
                subPaint.textSize = baseSubSize * scale
                val leftW = titlePaint.measureText(row.title) + pctPaint.measureText(" ${row.percentText}")
                val rightW = subPaint.measureText(row.subtitle)
                if (leftW + rightW + minGap <= usableW) break
                scale -= 0.05f
            }

            canvas.drawText(row.title, padX, labelY, titlePaint)
            val titleW = titlePaint.measureText(row.title)
            canvas.drawText(" ${row.percentText}", padX + titleW, labelY, pctPaint)
            canvas.drawText(row.subtitle, w - padX, labelY, subPaint)

            // Dot-matrix progress bar below label
            val barY = rowTop + slotH * 0.69f
            val step = usableW / dotCount.toFloat()
            val maxR = if (rowCount == 1) h * 0.068f else h * 0.052f
            val dotR = minOf(step * 0.34f, maxR)
            val filledCount = (row.fraction * dotCount).roundToInt().coerceIn(0, dotCount)

            for (d in 0 until dotCount) {
                val cx = padX + step * (d + 0.5f)
                val paint = if (d < filledCount) filledDotPaint else emptyDotPaint
                canvas.drawCircle(cx, barY, dotR, paint)
            }
        }

        return bitmap
    }

    private fun buildRows(mode: ProgressMode): List<ProgressRow> {
        val now = Calendar.getInstance()

        fun dayRow(): ProgressRow {
            val secsPassed = now.get(Calendar.HOUR_OF_DAY) * 3600 +
                now.get(Calendar.MINUTE) * 60 +
                now.get(Calendar.SECOND)
            val totalSecs = 86400f
            val frac = (secsPassed / totalSecs).coerceIn(0f, 1f)
            val minsLeft = ((86400 - secsPassed) / 60).coerceAtLeast(0)
            val hLeft = minsLeft / 60
            val mLeft = minsLeft % 60
            return ProgressRow(
                title = "DAY",
                subtitle = "${hLeft}H ${mLeft}M LEFT",
                fraction = frac,
                percentText = "${(frac * 100).roundToInt()}%"
            )
        }

        fun monthRow(): ProgressRow {
            val dayOfMonth = now.get(Calendar.DAY_OF_MONTH)
            val maxDays = now.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
            val frac = (dayOfMonth.toFloat() / maxDays.toFloat()).coerceIn(0f, 1f)
            val monthName = SimpleDateFormat("MMM", Locale.ENGLISH).format(now.time).uppercase(Locale.ENGLISH)
            val left = (maxDays - dayOfMonth).coerceAtLeast(0)
            return ProgressRow(
                title = monthName,
                subtitle = "${left}D LEFT",
                fraction = frac,
                percentText = "${(frac * 100).roundToInt()}%"
            )
        }

        fun yearRow(): ProgressRow {
            val year = now.get(Calendar.YEAR)
            val dayOfYear = now.get(Calendar.DAY_OF_YEAR)
            val maxDays = now.getActualMaximum(Calendar.DAY_OF_YEAR).coerceAtLeast(1)
            val frac = (dayOfYear.toFloat() / maxDays.toFloat()).coerceIn(0f, 1f)
            val left = (maxDays - dayOfYear).coerceAtLeast(0)
            return ProgressRow(
                title = "$year",
                subtitle = "${left}D LEFT",
                fraction = frac,
                percentText = "${(frac * 100).roundToInt()}%"
            )
        }

        return when (mode) {
            ProgressMode.DAY_AND_YEAR -> listOf(dayRow(), yearRow())
            ProgressMode.DAY_ONLY -> listOf(dayRow())
            ProgressMode.MONTH_ONLY -> listOf(monthRow())
            ProgressMode.YEAR_ONLY -> listOf(yearRow())
        }
    }
}
