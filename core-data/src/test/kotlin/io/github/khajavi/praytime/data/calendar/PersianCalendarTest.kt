package io.github.khajavi.praytime.data.calendar

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDate

class PersianCalendarTest {

    @Test
    fun `converts Gregorian dates to Solar Hijri across seasons`() {
        // Spring (Nowruz)
        assertThat(PersianCalendarHelper.fromGregorian(LocalDate.of(2024, 3, 20)))
            .isEqualTo(PersianDate(1403, 1, 1))
        assertThat(PersianCalendarHelper.fromGregorian(LocalDate.of(2025, 3, 21)))
            .isEqualTo(PersianDate(1404, 1, 1))
        assertThat(PersianCalendarHelper.fromGregorian(LocalDate.of(2026, 3, 21)))
            .isEqualTo(PersianDate(1405, 1, 1))

        // Summer (Tir)
        assertThat(PersianCalendarHelper.fromGregorian(LocalDate.of(2026, 7, 22)))
            .isEqualTo(PersianDate(1405, 4, 31))

        // Autumn (Mehr & Aban)
        assertThat(PersianCalendarHelper.fromGregorian(LocalDate.of(2026, 10, 16)))
            .isEqualTo(PersianDate(1405, 7, 24))
        assertThat(PersianCalendarHelper.fromGregorian(LocalDate.of(2026, 10, 28)))
            .isEqualTo(PersianDate(1405, 8, 6))

        // Winter (Dey & Bahman)
        assertThat(PersianCalendarHelper.fromGregorian(LocalDate.of(2024, 1, 1)))
            .isEqualTo(PersianDate(1402, 10, 11))
        assertThat(PersianCalendarHelper.fromGregorian(LocalDate.of(2025, 2, 11)))
            .isEqualTo(PersianDate(1403, 11, 23))
    }

    @Test
    fun `bidirectional conversion returns original Gregorian date`() {
        val testDates = listOf(
            LocalDate.of(2024, 1, 1),
            LocalDate.of(2024, 3, 20),
            LocalDate.of(2024, 8, 15),
            LocalDate.of(2025, 3, 21),
            LocalDate.of(2026, 10, 16),
            LocalDate.of(2026, 10, 28),
            LocalDate.of(2027, 3, 21)
        )

        for (gDate in testDates) {
            val jDate = PersianCalendarHelper.fromGregorian(gDate)
            val convertedBack = PersianCalendarHelper.toGregorian(jDate)
            assertThat(convertedBack).isEqualTo(gDate)
        }
    }

    @Test
    fun `identifies leap years accurately in 33-year cycle`() {
        assertThat(PersianCalendarHelper.isLeapYear(1399)).isTrue()
        assertThat(PersianCalendarHelper.isLeapYear(1400)).isFalse()
        assertThat(PersianCalendarHelper.isLeapYear(1401)).isFalse()
        assertThat(PersianCalendarHelper.isLeapYear(1402)).isFalse()
        assertThat(PersianCalendarHelper.isLeapYear(1403)).isTrue()
        assertThat(PersianCalendarHelper.isLeapYear(1404)).isFalse()
        assertThat(PersianCalendarHelper.isLeapYear(1405)).isFalse()
        assertThat(PersianCalendarHelper.isLeapYear(1408)).isTrue()
    }

    @Test
    fun `returns correct number of days per month`() {
        // First 6 months have 31 days
        for (m in 1..6) {
            assertThat(PersianCalendarHelper.getDaysInMonth(1405, m)).isEqualTo(31)
        }
        // Months 7-11 have 30 days
        for (m in 7..11) {
            assertThat(PersianCalendarHelper.getDaysInMonth(1405, m)).isEqualTo(30)
        }
        // Month 12 (Esfand): 30 in leap year 1403, 29 in non-leap year 1405
        assertThat(PersianCalendarHelper.getDaysInMonth(1403, 12)).isEqualTo(30)
        assertThat(PersianCalendarHelper.getDaysInMonth(1405, 12)).isEqualTo(29)
    }

    @Test
    fun `verifies all Persian weekday names`() {
        assertThat(PersianCalendarHelper.getPersianWeekdayName(DayOfWeek.SATURDAY)).isEqualTo("شنبه")
        assertThat(PersianCalendarHelper.getPersianWeekdayName(DayOfWeek.SUNDAY)).isEqualTo("یکشنبه")
        assertThat(PersianCalendarHelper.getPersianWeekdayName(DayOfWeek.MONDAY)).isEqualTo("دوشنبه")
        assertThat(PersianCalendarHelper.getPersianWeekdayName(DayOfWeek.TUESDAY)).isEqualTo("سه‌شنبه")
        assertThat(PersianCalendarHelper.getPersianWeekdayName(DayOfWeek.WEDNESDAY)).isEqualTo("چهارشنبه")
        assertThat(PersianCalendarHelper.getPersianWeekdayName(DayOfWeek.THURSDAY)).isEqualTo("پنج‌شنبه")
        assertThat(PersianCalendarHelper.getPersianWeekdayName(DayOfWeek.FRIDAY)).isEqualTo("جمعه")
    }

    @Test
    fun `formats full Persian date strings`() {
        val date28Oct = LocalDate.of(2026, 10, 28) // Wednesday
        assertThat(PersianCalendarHelper.formatFullDate(date28Oct))
            .isEqualTo("چهارشنبه ۶ آبان ۱۴۰۵")

        val date16Oct = LocalDate.of(2026, 10, 16) // Friday
        assertThat(PersianCalendarHelper.formatFullDate(date16Oct))
            .isEqualTo("جمعه ۲۴ مهر ۱۴۰۵")

        // Explicit PersianDate formatting
        val customPersianDate = PersianDate(1405, 7, 25)
        assertThat(PersianCalendarHelper.formatFullDate(customPersianDate, DayOfWeek.FRIDAY))
            .isEqualTo("جمعه ۲۵ مهر ۱۴۰۵")
    }
}
