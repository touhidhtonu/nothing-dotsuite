package com.nothing.glassdock.widgets.clock

import android.content.Context
import android.graphics.Color
import android.os.BatteryManager
import android.view.View
import android.widget.ImageView
import android.widget.TextClock
import android.widget.TextView
import com.nothing.glassdock.R
import com.nothing.glassdock.core.GlassRenderer

/**
 * Shared live-view binder for DotClockConfigActivity and MainActivity Widget Gallery previews.
 */
object DotClockBinder {

    fun bindPreviewView(context: Context, root: View, config: DotClockConfig, appWidgetId: Int = 0) {
        val primary = config.resolvedPrimaryTextColor()
        val secondary = config.resolvedSecondaryTextColor()
        val accent = config.accent.colorInt

        root.findViewById<ImageView>(R.id.clock_glass_bg)?.setImageBitmap(
            GlassRenderer.renderDockBackground(
                context = context,
                style = config.style,
                opacityPercent = config.opacityPercent,
                cornerRadiusDp = config.cornerRadiusDp,
                blurRadius = config.blurRadius,
                wallpaperFile = DotClockPrefs.backgroundFile(context, appWidgetId),
                widthPx = 640,
                heightPx = 320
            )
        )

        val (fmt12, fmt24) = resolveTimeFormats(config)
        root.findViewById<TextClock>(R.id.clock_time)?.apply {
            format12Hour = fmt12
            format24Hour = fmt24
            setTextColor(primary)
        }

        root.findViewById<TextClock>(R.id.clock_ampm)?.apply {
            when (config.timeFormat) {
                ClockTimeFormat.HOUR_24 -> visibility = View.GONE
                ClockTimeFormat.HOUR_12 -> {
                    visibility = View.VISIBLE
                    format12Hour = "a"
                    format24Hour = "a"
                }
                ClockTimeFormat.AUTO -> {
                    visibility = View.VISIBLE
                    format12Hour = "a"
                    format24Hour = ""
                }
            }
            setTextColor(accent)
        }

        root.findViewById<ImageView>(R.id.clock_dot_accent)?.setColorFilter(accent)

        root.findViewById<TextClock>(R.id.clock_day)?.apply {
            setTextColor(if (config.design == ClockDesign.ANALOG_MINIMAL) accent else secondary)
            visibility = if (config.showDate) View.VISIBLE else View.GONE
        }

        root.findViewById<TextClock>(R.id.clock_date)?.apply {
            setTextColor(if (config.design == ClockDesign.ANALOG_MINIMAL) primary else secondary)
            visibility = if (config.showDate) View.VISIBLE else View.GONE
        }

        root.findViewById<View>(R.id.clock_date_pill_wrap)?.visibility =
            if (config.showDate) View.VISIBLE else View.GONE
        root.findViewById<ImageView>(R.id.clock_date_pill_bg)?.setColorFilter(accent)
        root.findViewById<TextClock>(R.id.clock_date_pill)?.apply {
            val isWhite = Color.red(accent) > 200 && Color.green(accent) > 200 && Color.blue(accent) > 200
            setTextColor(if (isWhite) Color.parseColor("#141418") else Color.WHITE)
        }

        root.findViewById<View>(R.id.clock_battery_group)?.visibility =
            if (config.showBattery) View.VISIBLE else View.GONE

        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100)
        val isCharging = bm?.isCharging == true
        root.findViewById<TextView>(R.id.clock_battery_label)?.apply {
            text = if (isCharging) "CHARGING" else if (config.design == ClockDesign.DIGITAL_MINIMAL) "BAT" else "BATTERY"
            setTextColor(secondary)
        }
        root.findViewById<TextView>(R.id.clock_battery_value)?.apply {
            text = if (pct != null && pct >= 0) "$pct%" else "86%"
            setTextColor(primary)
        }

        root.findViewById<ImageView>(R.id.clock_calendar_img)?.setImageBitmap(
            CalendarRenderer.renderMonthBitmap(
                context = context,
                accentColor = accent,
                primaryTextColor = primary,
                secondaryTextColor = secondary,
                weekStartDay = config.weekStart.calendarDay
            )
        )
    }

    fun resolveTimeFormats(config: DotClockConfig): Pair<String, String> {
        val f12 = if (config.showSeconds) "hh:mm:ss" else "hh:mm"
        val f24 = if (config.showSeconds) "HH:mm:ss" else "HH:mm"
        return when (config.timeFormat) {
            ClockTimeFormat.HOUR_12 -> f12 to f12
            ClockTimeFormat.HOUR_24 -> f24 to f24
            ClockTimeFormat.AUTO -> f12 to f24
        }
    }
}
