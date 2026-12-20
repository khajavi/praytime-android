package io.github.khajavi.praytime.data.calendar

import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * Represents a date in the Islamic Lunar Hijri calendar.
 *
 * @property year Hijri year (e.g. 1448).
 * @property month Hijri month (1 to 12).
 * @property dayOfMonth Day of the Hijri month (1 to 30).
 */
data class HijriDate(
    val year: Int,
    val month: Int,
    val dayOfMonth: Int
) : Comparable<HijriDate> {

    init {
        require(month in 1..12) { "Month must be between 1 and 12: $month" }
        require(dayOfMonth in 1..30) { "Day must be between 1 and 30: $dayOfMonth" }
    }

    override fun compareTo(other: HijriDate): Int {
        val yCmp = year.compareTo(other.year)
        if (yCmp != 0) return yCmp
        val mCmp = month.compareTo(other.month)
        if (mCmp != 0) return mCmp
        return dayOfMonth.compareTo(other.dayOfMonth)
    }
}

/**
 * Helper object providing conversions from Gregorian dates to Islamic Lunar Hijri calendar dates
 * using both standard Java Hijrah (Umm al-Qura) and Tabular Islamic Calendar algorithm.
 */
object HijriCalendarHelper {

    /**
     * Persian transliterated names of the 12 Islamic lunar months.
     */
    val HIJRI_MONTH_NAMES = listOf(
        "محرم",
        "صفر",
        "ربیع‌الاول",
        "ربیع‌الثانی",
        "جمادی‌الاول",
        "جمادی‌الثانی",
        "رجب",
        "شعبان",
        "رمضان",
        "شوال",
        "ذیقعده",
        "ذیحجه"
    )

    /**
     * Converts a Gregorian [LocalDate] to [HijriDate].
     * Defaults to Umm al-Qura (JSR-310 [HijrahDate]), falling back to Tabular Islamic Calendar.
     */
    fun fromGregorian(date: LocalDate, useUmmAlQura: Boolean = true): HijriDate {
        if (useUmmAlQura) {
            try {
                val hijrahDate = HijrahChronology.INSTANCE.date(date)
                val y = hijrahDate.get(ChronoField.YEAR)
                val m = hijrahDate.get(ChronoField.MONTH_OF_YEAR)
                val d = hijrahDate.get(ChronoField.DAY_OF_MONTH)
                return HijriDate(y, m, d)
            } catch (_: Exception) {
                // Fallback to tabular conversion if Umm al-Qura range exceeded
            }
        }
        return fromGregorianTabular(date.year, date.monthValue, date.dayOfMonth)
    }

    /**
     * Converts Gregorian date to Islamic Lunar date using the standard Tabular Islamic Calendar formula
     * (30-year astronomical cycle, epoch 16 July 622 CE).
     */
    fun fromGregorianTabular(gyear: Int, gmonth: Int, gday: Int): HijriDate {
        val a = (14 - gmonth) / 12
        val y = gyear + 4800 - a
        val m = gmonth + 12 * a - 3
        val jdn = gday + (153 * m + 2) / 5 + 365L * y + y / 4 - y / 100 + y / 400 - 32045

        var l = jdn - 1948440 + 10632
        val n = (l - 1) / 10631
        l = l - 10631 * n + 354
        val j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238)
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val month = (24 * l) / 709
        val day = l - (709 * month) / 24
        val year = 30 * n + j - 30

        return HijriDate(year.toInt(), month.toInt(), day.toInt())
    }

    /**
     * Returns the Persian name of the Islamic month (1 = "محرم", ..., 12 = "ذیحجه").
     */
    fun getIslamicMonthName(month: Int): String {
        require(month in 1..12) { "Invalid Hijri month: $month" }
        return HIJRI_MONTH_NAMES[month - 1]
    }

    /**
     * Formats a [HijriDate] into a Persian string: e.g. "۱۷ جمادی‌الاول ۱۴۴۸".
     */
    fun formatFullDate(hijriDate: HijriDate): String {
        val dayFa = PersianDigits.toPersian(hijriDate.dayOfMonth)
        val monthName = getIslamicMonthName(hijriDate.month)
        val yearFa = PersianDigits.toPersian(hijriDate.year)
        return "$dayFa $monthName $yearFa"
    }

    /**
     * Formats a Gregorian [LocalDate] into a Persian Islamic Hijri date string.
     */
    fun formatFullDate(date: LocalDate, useUmmAlQura: Boolean = true): String {
        val hijriDate = fromGregorian(date, useUmmAlQura)
        return formatFullDate(hijriDate)
    }
}
