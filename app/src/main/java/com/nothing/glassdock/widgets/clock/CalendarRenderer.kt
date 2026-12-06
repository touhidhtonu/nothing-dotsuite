package com.nothing.glassdock.widgets.clock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Renders a crisp clean monthly mini calendar bitmap (like classic Nothing / iOS style)
 * with configurable accent color, text contrast, and week-start day.
 */
object CalendarRenderer {

    fun renderMonthBitmap(
        context: Context,
        accentColor: Int = Color.parseColor("#FFAF00"),
        primaryTextColor: Int = Color.WHITE,
        secondaryTextColor: Int = Color.argb(190, 255, 255, 255),
        weekStartDay: Int = Calendar.SATURDAY,
        widthPx: Int = 480,
        heightPx: Int = 340
    ): Bitmap {
        val w = widthPx.coerceIn(260, 720)
        val h = heightPx.coerceIn(180, 540)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cal = Calendar.getInstance()
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val monthStart = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
        val dayOfWeek = monthStart.get(Calendar.DAY_OF_WEEK) // 1=Sun..7=Sat
        val firstDayOffset = (dayOfWeek - weekStartDay + 7) % 7

        val monthTitle = SimpleDateFormat("MMMM", Locale.ENGLISH).format(cal.time)
        val sansMedium = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = h * 0.105f
            typeface = sansMedium
        }
        canvas.drawText(monthTitle, w * 0.03f, h * 0.115f, titlePaint)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryTextColor
            textSize = h * 0.088f
            textAlign = Paint.Align.CENTER
            typeface = sansMedium
        }

        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextColor
            textSize = h * 0.086f
            textAlign = Paint.Align.CENTER
            typeface = sansMedium
        }

        val todayBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
        }

        val isLightAccent = Color.red(accentColor) > 200 &&
            Color.green(accentColor) > 200 &&
            Color.blue(accentColor) > 200
        val todayTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLightAccent) Color.parseColor("#141418") else Color.WHITE
            textSize = h * 0.086f
            textAlign = Paint.Align.CENTER
            typeface = sansBold
        }

        val cols = 7
        val colWidth = w / cols.toFloat()
        val weekdays = when (weekStartDay) {
            Calendar.MONDAY -> arrayOf("M", "T", "W", "T", "F", "S", "S")
            Calendar.SATURDAY -> arrayOf("S", "S", "M", "T", "W", "T", "F")
            else -> arrayOf("S", "M", "T", "W", "T", "F", "S")
        }
        val weekdayY = h * 0.255f

        for (c in 0 until cols) {
            val cx = colWidth * (c + 0.5f)
            canvas.drawText(weekdays[c], cx, weekdayY, headerPaint)
        }

        val gridTop = h * 0.315f
        val rowHeight = (h - gridTop) / 6f
        val circleRadius = minOf(colWidth, rowHeight) * 0.44f

        for (day in 1..daysInMonth) {
            val index = firstDayOffset + (day - 1)
            val row = index / cols
            val col = index % cols
            val cx = colWidth * (col + 0.5f)
            val cy = gridTop + rowHeight * (row + 0.55f)

            if (day == today) {
                canvas.drawCircle(cx, cy - dayPaint.textSize * 0.33f, circleRadius, todayBgPaint)
                canvas.drawText(day.toString(), cx, cy, todayTextPaint)
            } else {
                canvas.drawText(day.toString(), cx, cy, dayPaint)
            }
        }

        return bitmap
    }
}
