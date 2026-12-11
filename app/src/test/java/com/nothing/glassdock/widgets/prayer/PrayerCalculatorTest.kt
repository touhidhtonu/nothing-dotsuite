package com.nothing.glassdock.widgets.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerCalculatorTest {

    @Test
    fun formatMinutes_handles12hAnd24h() {
        assertEquals("00:05", PrayerCalculator.formatMinutes(5, use24h = true))
        assertEquals("12:05", PrayerCalculator.formatMinutes(5, use24h = false))
        assertEquals("17:30", PrayerCalculator.formatMinutes(17 * 60 + 30, use24h = true))
        assertEquals("5:30", PrayerCalculator.formatMinutes(17 * 60 + 30, use24h = false))
    }

    @Test
    fun computeToday_dhakaOrderIsMonotonicAndSafe() {
        val cfg = PrayerConfig(
            city = PrayerCity.DHAKA,
            latitude = PrayerCity.DHAKA.lat,
            longitude = PrayerCity.DHAKA.lon
        )
        val res = PrayerCalculator.computeToday(cfg)
        assertTrue("Fajr < Dhuhr", res.fajrMins < res.dhuhrMins)
        assertTrue("Dhuhr < Asr", res.dhuhrMins < res.asrMins)
        assertTrue("Asr < Maghrib", res.asrMins < res.maghribMins)
        assertTrue("Maghrib < Isha", res.maghribMins < res.ishaMins)
    }

    @Test
    fun computeToday_extremeLatitudesDoNotCrash() {
        val cfg = PrayerConfig(
            city = PrayerCity.CUSTOM,
            latitude = 90.0,
            longitude = 180.0
        )
        val res = PrayerCalculator.computeToday(cfg)
        assertTrue(res.fajrMins in 0..1439)
        assertTrue(res.ishaMins in 0..1439)
    }
}
