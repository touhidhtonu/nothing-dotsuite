package com.nothing.glassdock.widgets.prayer

import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class PrayerTimesResult(
    val fajrMins: Int,
    val dhuhrMins: Int,
    val asrMins: Int,
    val maghribMins: Int,
    val ishaMins: Int,
    val nextIndex: Int, // 0=Fajr..4=Isha
    val nextName: String,
    val nextTimeFormatted: String,
    val countdownText: String,
    val hijriDate: String
) {
    fun timeAt(index: Int, use24h: Boolean): String {
        val m = when (index) {
            0 -> fajrMins
            1 -> dhuhrMins
            2 -> asrMins
            3 -> maghribMins
            else -> ishaMins
        }
        return PrayerCalculator.formatMinutes(m, use24h)
    }
}

/**
 * Offline solar astronomical prayer time calculator (PrayTimes algorithm) + ICU Hijri date.
 */
object PrayerCalculator {

    private const val D2R = PI / 180.0
    private const val R2D = 180.0 / PI

    fun computeToday(config: PrayerConfig): PrayerTimesResult {
        val tz = if (config.city.zoneId.isNotEmpty()) {
            TimeZone.getTimeZone(config.city.zoneId)
        } else {
            TimeZone.getDefault()
        }
        val cal = Calendar.getInstance(tz)
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val tzOffsetHours = tz.getOffset(cal.timeInMillis) / 3600000.0
        val lat = config.latitude.coerceIn(-65.0, 65.0)
        val lon = config.longitude.coerceIn(-180.0, 180.0)

        val jd = julianDate(year, month, day) - lon / (15.0 * 24.0)

        var fajr = 5.0
        var sunrise = 6.0
        var dhuhr = 12.0
        var asr = 15.0
        var maghrib = 18.0
        var isha = 19.5

        // Two-pass refinement for solar declination accuracy
        repeat(2) {
            fajr = sunAngleTime(jd + fajr / 24.0, config.method.fajrAngle, lat, ccw = true)
            sunrise = sunAngleTime(jd + sunrise / 24.0, 0.833, lat, ccw = true)
            dhuhr = midDay(jd + dhuhr / 24.0)
            asr = asrTime(jd + asr / 24.0, config.asrJuristic.factor, lat)
            maghrib = sunAngleTime(jd + maghrib / 24.0, 0.833, lat, ccw = false)
            isha = if (config.method.ishaMinutes > 0) {
                maghrib + config.method.ishaMinutes / 60.0
            } else {
                sunAngleTime(jd + isha / 24.0, config.method.ishaAngle, lat, ccw = false)
            }
        }

        val shift = tzOffsetHours - lon / 15.0
        val fajrM = toMinutes(fajr + shift)
        val dhuhrM = toMinutes(dhuhr + shift) + 1 // +1 min safety ihtiyat
        val asrM = toMinutes(asr + shift)
        val maghribM = toMinutes(maghrib + shift) + 1
        val ishaM = toMinutes(isha + shift)

        val nowM = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val times = intArrayOf(fajrM, dhuhrM, asrM, maghribM, ishaM)
        val names = arrayOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA")

        var nextIdx = times.indexOfFirst { it > nowM }
        val diffMins = if (nextIdx == -1) {
            nextIdx = 0
            (24 * 60 - nowM) + fajrM
        } else {
            times[nextIdx] - nowM
        }

        val hLeft = diffMins / 60
        val mLeft = diffMins % 60
        val countdown = if (hLeft > 0) "IN ${hLeft}H ${mLeft}M" else "IN ${mLeft}M"

        return PrayerTimesResult(
            fajrMins = fajrM,
            dhuhrMins = dhuhrM,
            asrMins = asrM,
            maghribMins = maghribM,
            ishaMins = ishaM,
            nextIndex = nextIdx,
            nextName = names[nextIdx],
            nextTimeFormatted = formatMinutes(times[nextIdx], config.use24Hour),
            countdownText = countdown,
            hijriDate = getHijriDateString()
        )
    }

    fun nextTransitionEpochMillis(config: PrayerConfig): Long {
        val res = computeToday(config)
        val targetMins = when (res.nextIndex) {
            0 -> res.fajrMins
            1 -> res.dhuhrMins
            2 -> res.asrMins
            3 -> res.maghribMins
            else -> res.ishaMins
        }
        val tz = if (config.city.zoneId.isNotEmpty()) {
            TimeZone.getTimeZone(config.city.zoneId)
        } else {
            TimeZone.getDefault()
        }
        val cal = Calendar.getInstance(tz)
        val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        if (res.nextIndex == 0 && targetMins <= nowMins) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        cal.set(Calendar.HOUR_OF_DAY, targetMins / 60)
        cal.set(Calendar.MINUTE, targetMins % 60)
        cal.set(Calendar.SECOND, 5)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun formatMinutes(totalMins: Int, use24h: Boolean): String {
        val m = ((totalMins % 1440) + 1440) % 1440
        val h24 = m / 60
        val min = m % 60
        if (use24h) {
            return String.format(Locale.ENGLISH, "%02d:%02d", h24, min)
        }
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.ENGLISH, "%d:%02d", h12, min)
    }

    private fun getHijriDateString(): String {
        val hijrah = HijrahDate.now()
        val day = hijrah.get(ChronoField.DAY_OF_MONTH)
        val monthIdx = hijrah.get(ChronoField.MONTH_OF_YEAR) - 1
        val year = hijrah.get(ChronoField.YEAR)
        val months = arrayOf(
            "MUH", "SAF", "RAB I", "RAB II", "JUM I", "JUM II",
            "RAJ", "SHA", "RAM", "SHAW", "DHU Q", "DHU H"
        )
        val mName = months.getOrElse(monthIdx) { "HIJ" }
        return "$day $mName $year"
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(g * D2R) + 0.020 * sin(2 * g * D2R))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2(cos(e * D2R) * sin(l * D2R), cos(l * D2R)) * R2D / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = asin(sin(e * D2R) * sin(l * D2R)) * R2D
        return decl to eqt
    }

    private fun midDay(jd: Double): Double {
        val (_, eqt) = sunPosition(jd)
        return fixHour(12.0 - eqt)
    }

    private fun sunAngleTime(jd: Double, angle: Double, lat: Double, ccw: Boolean): Double {
        val (decl, _) = sunPosition(jd)
        val noon = midDay(jd)
        val cosVal = (-sin(angle * D2R) - sin(decl * D2R) * sin(lat * D2R)) /
            (cos(decl * D2R) * cos(lat * D2R))
        val t = (acos(cosVal.coerceIn(-1.0, 1.0)) * R2D) / 15.0
        return noon + if (ccw) -t else t
    }

    private fun asrTime(jd: Double, factor: Double, lat: Double): Double {
        val (decl, _) = sunPosition(jd)
        val angle = -atan(1.0 / (factor + tan(abs(lat - decl) * D2R))) * R2D
        return sunAngleTime(jd, angle, lat, ccw = false)
    }

    private fun toMinutes(hours: Double): Int {
        val h = fixHour(hours)
        return kotlin.math.round(h * 60.0).toInt() % 1440
    }

    private fun fixAngle(a: Double): Double {
        var v = a - 360.0 * floor(a / 360.0)
        if (v < 0) v += 360.0
        return v
    }

    private fun fixHour(a: Double): Double {
        var v = a - 24.0 * floor(a / 24.0)
        if (v < 0) v += 24.0
        return v
    }
}
