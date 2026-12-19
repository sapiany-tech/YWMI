package com.example.domain

import java.util.Calendar
import kotlin.math.floor

data class HijriDate(
    val day: Int,
    val month: Int, // 1..12
    val year: Int
) {
    val monthName: String get() = HijriCalendarHelper.monthNames.getOrElse(month - 1) { "" }
    fun formattedArabic(): String = "$day $monthName $year هـ"
}

data class IslamicOccasion(
    val title: String,
    val hijriMonth: Int,
    val hijriDay: Int,
    val note: String
)

/**
 * Pure Kotlin offline Hijri <-> Gregorian converter (Kuwaiti astronomical algorithm)
 * with manual day offset adjustment (-2..+2).
 */
object HijriCalendarHelper {

    val monthNames = listOf(
        "محرم",
        "صفر",
        "ربيع الأول",
        "ربيع الآخر",
        "جمادى الأولى",
        "جمادى الآخرة",
        "رجب",
        "شعبان",
        "رمضان",
        "شوال",
        "ذو القعدة",
        "ذو الحجة"
    )

    val dayNamesArabic = listOf(
        "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )

    val gregorianMonthNames = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    val occasions = listOf(
        IslamicOccasion("رأس السنة الهجرية", 1, 1, "بداية العام الهجري الجديد"),
        IslamicOccasion("يوم عاشوراء", 1, 10, "يستحب صيامه مع تاسوعاء"),
        IslamicOccasion("بداية شهر رمضان المبارك", 9, 1, "شهر الصيام والقرآن والقيام"),
        IslamicOccasion("العشر الأواخر من رمضان", 9, 21, "تحرّي ليلة القدر المباركة"),
        IslamicOccasion("عيد الفطر المبارك", 10, 1, "يوم فرح وشكر بعد إتمام الصيام"),
        IslamicOccasion("بداية عشر ذي الحجة", 12, 1, "أفضل أيام الدنيا للعمل الصالح"),
        IslamicOccasion("يوم عرفة", 12, 9, "يستحب صيامه لغير الحاج"),
        IslamicOccasion("عيد الأضحى المبارك", 12, 10, "يوم النحر والأضحية"),
        IslamicOccasion("أيام التشريق", 12, 11, "أيام أكل وشرب وذكر لله")
    )

    fun gregorianToHijri(calendar: Calendar, dayOffset: Int = 0): HijriDate {
        val cal = (calendar.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, dayOffset)
        }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        return gregorianToHijri(year, month, day)
    }

    fun gregorianToHijri(year: Int, month: Int, day: Int): HijriDate {
        var m = month
        var y = year
        if (m < 3) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        val jd = floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524

        val l0 = jd - 1948440 + 10632
        val n = floor((l0 - 1) / 10631.0)
        var l = l0 - 10631 * n + 354
        val j = floor((10985 - l) / 5316.0) * floor((50 * l) / 17719.0) +
            floor(l / 5670.0) * floor((43 * l) / 15238.0)
        l = l - floor((30 - j) / 15.0) * floor((17719 * j) / 50.0) -
            floor(j / 16.0) * floor((15238 * j) / 43.0) + 29
        val hMonth = floor((24 * l) / 709.0).toInt().coerceIn(1, 12)
        val hDay = (l - floor((709 * hMonth) / 24.0)).toInt().coerceIn(1, 30)
        val hYear = (30 * n + j - 30).toInt()
        return HijriDate(hDay, hMonth, hYear)
    }

    fun formatGregorianArabic(calendar: Calendar): String {
        val dayName = dayNamesArabic.getOrElse(calendar.get(Calendar.DAY_OF_WEEK) - 1) { "" }
        val d = calendar.get(Calendar.DAY_OF_MONTH)
        val m = gregorianMonthNames.getOrElse(calendar.get(Calendar.MONTH)) { "" }
        val y = calendar.get(Calendar.YEAR)
        return "$dayName، $d $m $y م"
    }

    fun daysInHijriMonth(year: Int, month: Int): Int {
        // Odd months 30, even months 29, 12th month 30 in leap year of 30-year cycle
        if (month % 2 == 1) return 30
        if (month == 12 && isHijriLeapYear(year)) return 30
        return 29
    }

    fun isHijriLeapYear(year: Int): Boolean {
        val mod = year % 30
        return mod in listOf(2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29)
    }
}
