package com.nothing.glassdock.widgets.telemetry

import org.junit.Assert.assertEquals
import org.junit.Test

class TelemetryCalculatorTest {

    @Test
    fun safeRatio_guardsZeroAndBounds() {
        assertEquals(0f, TelemetryCalculator.safeRatio(50L, 0L), 0.0001f)
        assertEquals(0f, TelemetryCalculator.safeRatio(-10L, 100L), 0.0001f)
        assertEquals(1f, TelemetryCalculator.safeRatio(200L, 100L), 0.0001f)
        assertEquals(0.5f, TelemetryCalculator.safeRatio(50L, 100L), 0.0001f)
    }

    @Test
    fun formatBytesGb_formatsSmallAndLargeValues() {
        val gb = 1024L * 1024L * 1024L
        assertEquals("6.5GB", TelemetryCalculator.formatBytesGb((6.5 * gb).toLong()))
        assertEquals("128GB", TelemetryCalculator.formatBytesGb(128L * gb))
    }

    @Test
    fun formatBatteryTemp_supportsCelsiusAndFahrenheit() {
        assertEquals("34.5°C", TelemetryCalculator.formatBatteryTemp(345, useFahrenheit = false))
        assertEquals("95°F", TelemetryCalculator.formatBatteryTemp(350, useFahrenheit = true))
    }

    @Test
    fun clampBatteryPercent_clampsRange() {
        assertEquals(0, TelemetryCalculator.clampBatteryPercent(-5))
        assertEquals(100, TelemetryCalculator.clampBatteryPercent(120))
        assertEquals(78, TelemetryCalculator.clampBatteryPercent(78))
    }
}
