package com.nothing.glassdock.widgets.telemetry

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import androidx.core.content.res.ResourcesCompat
import com.nothing.glassdock.R
import kotlin.math.roundToInt

/**
 * Reads device hardware metrics (Battery, RAM, Internal Storage) without invasive permissions
 * and renders a clean Nothing OS LED dot-matrix telemetry dashboard onto a transparent Bitmap.
 */
object TelemetryRenderer {

    private data class MetricRow(
        val label: String,
        val valueText: String,
        val detailText: String,
        val ratio: Float
    )

    fun readDeviceSnapshot(context: Context): TelemetrySnapshot {
        val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val rawPct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?: batIntent?.let {
                val lvl = it.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
                val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                (lvl * 100f / scale).roundToInt()
            } ?: 0
        val tempTenths = batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300) ?: 300
        val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = bm?.isCharging == true ||
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val actMgr = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actMgr?.getMemoryInfo(memInfo)
        val ramTotal = memInfo.totalMem.coerceAtLeast(1L)
        val ramUsed = (ramTotal - memInfo.availMem).coerceIn(0L, ramTotal)

        val stat = StatFs(Environment.getDataDirectory().path)
        val diskTotal = stat.totalBytes.coerceAtLeast(1L)
        val diskUsed = (diskTotal - stat.availableBytes).coerceIn(0L, diskTotal)

        return TelemetrySnapshot(
            batteryPercent = TelemetryCalculator.clampBatteryPercent(rawPct),
            batteryTempTenthsC = tempTenths,
            isCharging = isCharging,
            ramUsedBytes = ramUsed,
            ramTotalBytes = ramTotal,
            storageUsedBytes = diskUsed,
            storageTotalBytes = diskTotal
        )
    }

    fun renderTelemetryBitmap(
        context: Context,
        config: TelemetryConfig,
        widthPx: Int = 640,
        heightPx: Int = 300,
        snapshot: TelemetrySnapshot = readDeviceSnapshot(context)
    ): Bitmap {
        val w = widthPx.coerceIn(360, 960)
        val h = heightPx.coerceIn(170, 520)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val ndot = runCatching { ResourcesCompat.getFont(context, R.font.ndot) }.getOrNull()
            ?: Typeface.MONOSPACE

        val primary = config.visual.resolvedPrimaryTextColor()
        val secondary = config.visual.resolvedSecondaryTextColor()
        val accent = config.visual.accent.colorInt
        val isLightText = Color.red(primary) > 180
        val emptyDotColor = if (isLightText) Color.argb(46, 255, 255, 255) else Color.argb(42, 20, 20, 24)

        val padX = w * 0.056f
        val usableW = w - padX * 2f

        // Header line
        val headerY = h * 0.16f
        val dotR = h * 0.02f
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawCircle(padX + dotR, headerY - h * 0.025f, dotR, dotPaint)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondary
            typeface = ndot
            textSize = h * 0.072f
        }
        val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            typeface = ndot
            textSize = h * 0.068f
            textAlign = Paint.Align.RIGHT
        }

        val tempStr = TelemetryCalculator.formatBatteryTemp(snapshot.batteryTempTenthsC, config.useFahrenheit)
        val batState = if (snapshot.isCharging) "CHARGING" else "IDLE"
        canvas.drawText("TELEMETRY", padX + dotR * 2.9f, headerY, headerPaint)
        canvas.drawText("$tempStr · $batState", w - padX - h * 0.085f, headerY, statusPaint)

        // Metric rows
        val batRatio = snapshot.batteryPercent / 100f
        val ramRatio = TelemetryCalculator.safeRatio(snapshot.ramUsedBytes, snapshot.ramTotalBytes)
        val diskRatio = TelemetryCalculator.safeRatio(snapshot.storageUsedBytes, snapshot.storageTotalBytes)

        val rows = buildList {
            add(
                MetricRow(
                    label = "BATTERY",
                    valueText = "${snapshot.batteryPercent}%",
                    detailText = tempStr,
                    ratio = batRatio
                )
            )
            add(
                MetricRow(
                    label = "RAM",
                    valueText = TelemetryCalculator.formatPercent(ramRatio),
                    detailText = "${TelemetryCalculator.formatBytesGb(snapshot.ramUsedBytes)}/${TelemetryCalculator.formatBytesGb(snapshot.ramTotalBytes)}",
                    ratio = ramRatio
                )
            )
            if (config.mode == TelemetryMode.FULL_3) {
                add(
                    MetricRow(
                        label = "DISK",
                        valueText = TelemetryCalculator.formatPercent(diskRatio),
                        detailText = "${TelemetryCalculator.formatBytesGb(snapshot.storageUsedBytes)}/${TelemetryCalculator.formatBytesGb(snapshot.storageTotalBytes)}",
                        ratio = diskRatio
                    )
                )
            }
        }

        val rowsTop = h * 0.25f
        val rowsBottom = h * 0.92f
        val slotH = (rowsBottom - rowsTop) / rows.size
        val dotCount = config.dotCount.coerceIn(12, 26)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            typeface = ndot
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = ndot
        }
        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondary
            typeface = ndot
            textAlign = Paint.Align.RIGHT
        }
        val filledDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        val emptyDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emptyDotColor }

        val baseLabelSize = if (rows.size == 2) h * 0.098f else h * 0.082f
        val baseDetailSize = if (rows.size == 2) h * 0.082f else h * 0.068f

        rows.forEachIndexed { idx, row ->
            val top = rowsTop + idx * slotH
            val textY = top + slotH * 0.38f

            var scale = 1f
            val minGap = w * 0.04f
            while (scale > 0.55f) {
                labelPaint.textSize = baseLabelSize * scale
                valPaint.textSize = baseLabelSize * scale
                detailPaint.textSize = baseDetailSize * scale
                val leftW = labelPaint.measureText(row.label) + valPaint.measureText(" ${row.valueText}")
                val rightW = detailPaint.measureText(row.detailText)
                if (leftW + rightW + minGap <= usableW) break
                scale -= 0.05f
            }

            canvas.drawText(row.label, padX, textY, labelPaint)
            val lw = labelPaint.measureText(row.label)
            canvas.drawText(" ${row.valueText}", padX + lw, textY, valPaint)
            canvas.drawText(row.detailText, w - padX, textY, detailPaint)

            val barY = top + slotH * 0.72f
            val step = usableW / dotCount.toFloat()
            val dotRadius = minOf(step * 0.32f, slotH * 0.145f)
            val filled = (row.ratio * dotCount).roundToInt().coerceIn(0, dotCount)
            for (d in 0 until dotCount) {
                val cx = padX + step * (d + 0.5f)
                canvas.drawCircle(cx, barY, dotRadius, if (d < filled) filledDot else emptyDot)
            }
        }

        return bmp
    }
}
