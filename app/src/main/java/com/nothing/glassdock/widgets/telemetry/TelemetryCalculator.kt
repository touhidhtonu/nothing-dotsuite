package com.nothing.glassdock.widgets.telemetry

import java.util.Locale
import kotlin.math.roundToInt

data class TelemetrySnapshot(
    val batteryPercent: Int,
    val batteryTempTenthsC: Int,
    val isCharging: Boolean,
    val ramUsedBytes: Long,
    val ramTotalBytes: Long,
    val storageUsedBytes: Long,
    val storageTotalBytes: Long
)

/**
 * Pure formatting and ratio calculations for System Telemetry.
 * Free of Android stubs so JVM unit tests verify math directly.
 */
object TelemetryCalculator {

    fun safeRatio(used: Long, total: Long): Float {
        if (total <= 0L) return 0f
        return (used.coerceIn(0L, total).toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    fun formatBytesGb(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        val gb = safe.toDouble() / (1024.0 * 1024.0 * 1024.0)
        return if (gb >= 100.0) {
            String.format(Locale.ENGLISH, "%.0fGB", gb)
        } else {
            String.format(Locale.ENGLISH, "%.1fGB", gb)
        }
    }

    fun formatBatteryTemp(tenthsC: Int, useFahrenheit: Boolean): String {
        val c = tenthsC / 10f
        return if (useFahrenheit) {
            val f = c * 9f / 5f + 32f
            String.format(Locale.ENGLISH, "%.0f°F", f)
        } else {
            String.format(Locale.ENGLISH, "%.1f°C", c)
        }
    }

    fun clampBatteryPercent(pct: Int): Int = pct.coerceIn(0, 100)

    fun formatPercent(ratio: Float): String = "${(ratio.coerceIn(0f, 1f) * 100f).roundToInt()}%"
}
