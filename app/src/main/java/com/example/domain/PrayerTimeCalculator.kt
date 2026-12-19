package com.example.domain

import java.util.Calendar
import java.util.Locale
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

data class CalculationMethod(
    val id: String,
    val nameArabic: String,
    val fajrAngle: Double,
    val ishaAngle: Double = 0.0,
    val ishaMinutesAfterMaghrib: Int = 0
)

data class PrayerSchedule(
    val dateKey: String,
    val fajrMinutes: Int,
    val sunriseMinutes: Int,
    val dhuhrMinutes: Int,
    val asrMinutes: Int,
    val maghribMinutes: Int,
    val ishaMinutes: Int
) {
    fun formatTime12h(totalMinutes: Int): String {
        val m = ((totalMinutes % 1440) + 1440) % 1440
        val h24 = m / 60
        val min = m % 60
        val period = if (h24 < 12) "ص" else "م"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, min, period)
    }

    fun formatTime24h(totalMinutes: Int): String {
        val m = ((totalMinutes % 1440) + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", m / 60, m % 60)
    }

    fun nextPrayer(currentMinuteOfDay: Int): NextPrayerInfo {
        val list = listOf(
            PrayerEntry("fajr", "الفجر", fajrMinutes),
            PrayerEntry("sunrise", "الشروق", sunriseMinutes),
            PrayerEntry("dhuhr", "الظهر", dhuhrMinutes),
            PrayerEntry("asr", "العصر", asrMinutes),
            PrayerEntry("maghrib", "المغرب", maghribMinutes),
            PrayerEntry("isha", "العشاء", ishaMinutes)
        )
        for (p in list) {
            if (p.minutesFromMidnight > currentMinuteOfDay && p.key != "sunrise") {
                return NextPrayerInfo(p.key, p.nameArabic, p.minutesFromMidnight, p.minutesFromMidnight - currentMinuteOfDay)
            }
        }
        // After Isha -> next is tomorrow's Fajr
        val remaining = (1440 - currentMinuteOfDay) + fajrMinutes
        return NextPrayerInfo("fajr", "الفجر", fajrMinutes, remaining)
    }
}

data class PrayerEntry(val key: String, val nameArabic: String, val minutesFromMidnight: Int)

data class NextPrayerInfo(
    val key: String,
    val nameArabic: String,
    val targetMinutes: Int,
    val remainingMinutes: Int
)

/**
 * Pure Kotlin astronomical prayer time calculator based on standard solar equations (PrayTimes / Jean Meeus).
 * Works 100% offline with zero network dependency.
 */
object PrayerTimeCalculator {

    val methods: List<CalculationMethod> = listOf(
        CalculationMethod("umm_al_qura", "أم القرى (مكة المكرمة / اليمن)", fajrAngle = 18.5, ishaMinutesAfterMaghrib = 90),
        CalculationMethod("mwl", "رابطة العالم الإسلامي", fajrAngle = 18.0, ishaAngle = 17.0),
        CalculationMethod("egypt", "الهيئة العامة المصرية للمساحة", fajrAngle = 19.5, ishaAngle = 17.5),
        CalculationMethod("karachi", "جامعة العلوم الإسلامية بكراتشي", fajrAngle = 18.0, ishaAngle = 18.0),
        CalculationMethod("isna", "الجمعية الإسلامية لأمريكا الشمالية (ISNA)", fajrAngle = 15.0, ishaAngle = 15.0)
    )

    fun methodById(id: String): CalculationMethod = methods.firstOrNull { it.id == id } ?: methods.first()

    fun calculate(
        year: Int,
        month: Int, // 1..12
        day: Int,
        latitude: Double,
        longitude: Double,
        timezoneHours: Double,
        methodId: String = "umm_al_qura",
        asrJuristic: String = "shafi" // "shafi" (shadow=1) or "hanafi" (shadow=2)
    ): PrayerSchedule {
        val method = methodById(methodId)
        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)

        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2.0 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = darcsin(dsin(e) * dsin(l))

        val midDay = fixHour(12.0 - eqt)
        val dhuhr = midDay + timezoneHours - longitude / 15.0

        val sunriseAngle = 0.833
        val sunriseOffset = hourAngle(latitude, decl, -sunriseAngle)
        val sunrise = dhuhr - sunriseOffset
        val sunset = dhuhr + sunriseOffset

        val fajrOffset = hourAngle(latitude, decl, -method.fajrAngle)
        val fajr = dhuhr - fajrOffset

        val shadowFactor = if (asrJuristic == "hanafi") 2.0 else 1.0
        val asrAlt = -darccot(shadowFactor + dtan(abs(latitude - decl)))
        val asrOffset = hourAngle(latitude, decl, -asrAlt)
        val asr = dhuhr + asrOffset

        val maghrib = sunset
        val isha = if (method.ishaMinutesAfterMaghrib > 0) {
            maghrib + method.ishaMinutesAfterMaghrib / 60.0
        } else {
            dhuhr + hourAngle(latitude, decl, -method.ishaAngle)
        }

        val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        return PrayerSchedule(
            dateKey = dateKey,
            fajrMinutes = toMinutes(fajr),
            sunriseMinutes = toMinutes(sunrise),
            dhuhrMinutes = toMinutes(dhuhr),
            asrMinutes = toMinutes(asr),
            maghribMinutes = toMinutes(maghrib),
            ishaMinutes = toMinutes(isha)
        )
    }

    fun calculateForCalendar(
        calendar: Calendar,
        latitude: Double,
        longitude: Double,
        timezoneHours: Double,
        methodId: String,
        asrJuristic: String
    ): PrayerSchedule = calculate(
        year = calendar.get(Calendar.YEAR),
        month = calendar.get(Calendar.MONTH) + 1,
        day = calendar.get(Calendar.DAY_OF_MONTH),
        latitude = latitude,
        longitude = longitude,
        timezoneHours = timezoneHours,
        methodId = methodId,
        asrJuristic = asrJuristic
    )

    private fun toMinutes(hours: Double): Int {
        val h = fixHour(hours)
        return ((h * 60.0) + 0.5).toInt() % 1440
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

    private fun hourAngle(lat: Double, decl: Double, alt: Double): Double {
        val num = dsin(alt) - dsin(lat) * dsin(decl)
        val den = dcos(lat) * dcos(decl)
        val ratio = (num / den).coerceIn(-1.0, 1.0)
        return darccos(ratio) / 15.0
    }

    private fun fixAngle(a: Double): Double = a - 360.0 * floor(a / 360.0)
    private fun fixHour(a: Double): Double = a - 24.0 * floor(a / 24.0)

    private fun dsin(d: Double): Double = sin(d * PI / 180.0)
    private fun dcos(d: Double): Double = cos(d * PI / 180.0)
    private fun dtan(d: Double): Double = tan(d * PI / 180.0)
    private fun darcsin(x: Double): Double = asin(x.coerceIn(-1.0, 1.0)) * 180.0 / PI
    private fun darccos(x: Double): Double = acos(x.coerceIn(-1.0, 1.0)) * 180.0 / PI
    private fun darctan2(y: Double, x: Double): Double = atan2(y, x) * 180.0 / PI
    private fun darccot(x: Double): Double = atan(1.0 / x) * 180.0 / PI
}
