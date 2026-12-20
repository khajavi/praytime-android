package io.github.khajavi.praytime.data.calendar

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import java.time.LocalDate

class HijriCalendarTest {

    @Test
    fun `converts Gregorian date to Islamic Hijri date`() {
        val date = LocalDate.of(2026, 10, 28)
        val hijriDate = HijriCalendarHelper.fromGregorian(date)

        // Year 1448 AH, Month 5 (Jumada al-Ula), day ~17 (Umm al-Qura)
        assertThat(hijriDate.year).isEqualTo(1448)
        assertThat(hijriDate.month).isEqualTo(5)
        assertThat(hijriDate.dayOfMonth).isAtLeast(15)
        assertThat(hijriDate.dayOfMonth).isAtMost(18)
    }

    @Test
    fun `tabular Islamic algorithm computes consistent Islamic dates`() {
        val date = LocalDate.of(2026, 10, 28)
        val tabular = HijriCalendarHelper.fromGregorianTabular(date.year, date.monthValue, date.dayOfMonth)

        assertThat(tabular.year).isEqualTo(1448)
        assertThat(tabular.month).isEqualTo(5)
        assertThat(tabular.dayOfMonth).isEqualTo(16)
    }

    @Test
    fun `verifies all 12 Islamic month names in Persian`() {
        val expected = listOf(
            "محرم", "صفر", "ربیع‌الاول", "ربیع‌الثانی",
            "جمادی‌الاول", "جمادی‌الثانی", "رجب", "شعبان",
            "رمضان", "شوال", "ذیقعده", "ذیحجه"
        )
        for (i in 1..12) {
            assertThat(HijriCalendarHelper.getIslamicMonthName(i)).isEqualTo(expected[i - 1])
        }
    }

    @Test
    fun `formats full Islamic date string with Persian numerals`() {
        val date = LocalDate.of(2026, 10, 28)
        val formatted = HijriCalendarHelper.formatFullDate(date)

        assertThat(formatted).contains("جمادی‌الاول")
        assertThat(formatted).contains("۱۴۴۸")
    }
}
