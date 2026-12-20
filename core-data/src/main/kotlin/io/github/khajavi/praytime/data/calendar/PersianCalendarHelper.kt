package io.github.khajavi.praytime.data.calendar

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Represents a date in the Solar Hijri (Jalali) calendar.
 *
 * @property year Jalali year (e.g. 1405).
 * @property month Jalali month (1 to 12).
 * @property dayOfMonth Day of the Jalali month (1 to 31).
 */
data class PersianDate(
    val year: Int,
    val month: Int,
    val dayOfMonth: Int
) : Comparable<PersianDate> {

    init {
        require(month in 1..12) { "Month must be between 1 and 12: $month" }
        require(dayOfMonth in 1..31) { "Day must be between 1 and 31: $dayOfMonth" }
    }

    override fun compareTo(other: PersianDate): Int {
        val yCmp = year.compareTo(other.year)
        if (yCmp != 0) return yCmp
        val mCmp = month.compareTo(other.month)
        if (mCmp != 0) return mCmp
        return dayOfMonth.compareTo(other.dayOfMonth)
    }

    fun isLeapYear(): Boolean = PersianCalendarHelper.isLeapYear(year)
}

/**
 * Helper object providing conversions between Gregorian dates and Solar Hijri (Jalali) calendar dates,
 * month and weekday localization, and date string formatting.
 */
object PersianCalendarHelper {

    private val G_DAYS_IN_MONTH = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    private val J_DAYS_IN_MONTH = intArrayOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30, 29)

    val PERSIAN_MONTH_NAMES = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    /**
     * Determines whether the given Jalali year is a leap year using the standard 33-year cycle.
     */
    fun isLeapYear(year: Int): Boolean {
        val rem = ((year % 33) + 33) % 33
        return rem in intArrayOf(1, 5, 9, 13, 17, 22, 26, 30)
    }

    /**
     * Returns the number of days in the specified Jalali month of the given year.
     */
    fun getDaysInMonth(year: Int, month: Int): Int {
        require(month in 1..12) { "Invalid month: $month" }
        return if (month == 12 && isLeapYear(year)) {
            30
        } else {
            J_DAYS_IN_MONTH[month - 1]
        }
    }

    /**
     * Converts a Gregorian [LocalDate] to [PersianDate].
     */
    fun fromGregorian(date: LocalDate): PersianDate {
        return gregorianToJalali(date.year, date.monthValue, date.dayOfMonth)
    }

    /**
     * Converts an epoch timestamp in milliseconds to [PersianDate] in the specified [ZoneId].
     */
    fun fromEpochMillis(epochMillis: Long, zoneId: ZoneId = ZoneId.of("Asia/Tehran")): PersianDate {
        val localDate = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        return fromGregorian(localDate)
    }

    /**
     * Converts Gregorian year, month, day to Jalali [PersianDate] using the Roozbeh Pournader
     * and Mohammad Toossi algorithm (FarsiWeb).
     */
    fun gregorianToJalali(gyear: Int, gmonth: Int, gday: Int): PersianDate {
        val gy = gyear - 1600
        val gm = gmonth - 1

        var jDayNo = 365L * gy + (gy + 3) / 4 - (gy + 99) / 100 + (gy + 399) / 400 + gday - 1 - 79
        for (i in 0 until gm) {
            jDayNo += G_DAYS_IN_MONTH[i]
        }
        if (gm > 1 && ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0))) {
            jDayNo += 1
        }

        val jNp = jDayNo / 12053
        jDayNo %= 12053
        var jy = 979 + 33 * jNp + 4 * (jDayNo / 1461)

        jDayNo %= 1461

        if (jDayNo >= 366) {
            jDayNo -= 1
            jy += jDayNo / 365
            jDayNo %= 365
        }

        var month = 1
        for (m in 0 until 11) {
            if (jDayNo < J_DAYS_IN_MONTH[m]) {
                break
            }
            jDayNo -= J_DAYS_IN_MONTH[m]
            month++
        }
        val day = (jDayNo + 1).toInt()
        return PersianDate(jy.toInt(), month, day)
    }

    /**
     * Converts a [PersianDate] to Gregorian [LocalDate].
     */
    fun toGregorian(persianDate: PersianDate): LocalDate {
        return jalaliToGregorian(persianDate.year, persianDate.month, persianDate.dayOfMonth)
    }

    /**
     * Converts Jalali year, month, day to Gregorian [LocalDate].
     */
    fun jalaliToGregorian(jyear: Int, jmonth: Int, jday: Int): LocalDate {
        val jy = jyear - 979
        var gDayNo = 365L * jy + (jy / 33) * 8 + (jy % 33 + 3) / 4 + jday - 1 + 79
        for (i in 0 until jmonth - 1) {
            gDayNo += J_DAYS_IN_MONTH[i]
        }

        var gy = 1600 + 400 * (gDayNo / 146097)
        gDayNo %= 146097

        var leap = 1
        if (gDayNo >= 36525) {
            gDayNo -= 1
            gy += 100 * (gDayNo / 36524)
            gDayNo %= 36524

            if (gDayNo >= 365) {
                gDayNo += 1
            } else {
                leap = 0
            }
        }

        gy += 4 * (gDayNo / 1461)
        gDayNo %= 1461

        if (gDayNo >= 366) {
            leap = 0
            gDayNo -= 1
            gy += gDayNo / 365
            gDayNo %= 365
        }

        var i = 0
        while (gDayNo >= G_DAYS_IN_MONTH[i] + (if (i == 1 && leap == 1) 1 else 0)) {
            gDayNo -= G_DAYS_IN_MONTH[i] + (if (i == 1 && leap == 1) 1 else 0)
            i += 1
        }
        val gmonth = i + 1
        val gday = (gDayNo + 1).toInt()
        return LocalDate.of(gy.toInt(), gmonth, gday)
    }

    /**
     * Returns the Persian weekday name for a Gregorian [LocalDate].
     */
    fun getPersianWeekdayName(date: LocalDate): String = getPersianWeekdayName(date.dayOfWeek)

    /**
     * Returns the Persian weekday name for a Java [DayOfWeek].
     */
    fun getPersianWeekdayName(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.SATURDAY -> "شنبه"
        DayOfWeek.SUNDAY -> "یکشنبه"
        DayOfWeek.MONDAY -> "دوشنبه"
        DayOfWeek.TUESDAY -> "سه‌شنبه"
        DayOfWeek.WEDNESDAY -> "چهارشنبه"
        DayOfWeek.THURSDAY -> "پنج‌شنبه"
        DayOfWeek.FRIDAY -> "جمعه"
    }

    /**
     * Returns the Persian month name (1 = "فروردین", ..., 12 = "اسفند").
     */
    fun getPersianMonthName(month: Int): String {
        require(month in 1..12) { "Invalid month: $month" }
        return PERSIAN_MONTH_NAMES[month - 1]
    }

    /**
     * Formats a Gregorian [LocalDate] into a full Persian date string:
     * e.g. "چهارشنبه ۶ آبان ۱۴۰۵" or "جمعه ۲۴ مهر ۱۴۰۵".
     */
    fun formatFullDate(date: LocalDate): String {
        val persianDate = fromGregorian(date)
        val weekday = getPersianWeekdayName(date)
        val monthName = getPersianMonthName(persianDate.month)
        val dayFa = PersianDigits.toPersian(persianDate.dayOfMonth)
        val yearFa = PersianDigits.toPersian(persianDate.year)
        return "$weekday $dayFa $monthName $yearFa"
    }

    /**
     * Formats an explicit [PersianDate] and [dayOfWeek] into a full Persian date string.
     */
    fun formatFullDate(persianDate: PersianDate, dayOfWeek: DayOfWeek): String {
        val weekday = getPersianWeekdayName(dayOfWeek)
        val monthName = getPersianMonthName(persianDate.month)
        val dayFa = PersianDigits.toPersian(persianDate.dayOfMonth)
        val yearFa = PersianDigits.toPersian(persianDate.year)
        return "$weekday $dayFa $monthName $yearFa"
    }
}
