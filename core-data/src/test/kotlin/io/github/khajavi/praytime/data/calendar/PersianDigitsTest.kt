package io.github.khajavi.praytime.data.calendar

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class PersianDigitsTest {

    @Test
    fun `toPersian converts ascii digits to persian numerals`() {
        val input = "0123456789 - Time: 12:45:09"
        val expected = "۰۱۲۳۴۵۶۷۸۹ - Time: ۱۲:۴۵:۰۹"
        assertThat(PersianDigits.toPersian(input)).isEqualTo(expected)
    }

    @Test
    fun `toPersian with number converts properly`() {
        assertThat(PersianDigits.toPersian(1405)).isEqualTo("۱۴۰۵")
        assertThat(PersianDigits.toPersian(42L)).isEqualTo("۴۲")
    }

    @Test
    fun `toAscii converts persian and arabic numerals to ascii`() {
        val persian = "۰۱۲۳۴۵۶۷۸۹"
        val arabic = "٠١٢٣٤٥٦٧٨٩"
        assertThat(PersianDigits.toAscii(persian)).isEqualTo("0123456789")
        assertThat(PersianDigits.toAscii(arabic)).isEqualTo("0123456789")
    }

    @Test
    fun `toAscii converts persian momayyez to ascii dot`() {
        val input = "۱۹٫۵"
        assertThat(PersianDigits.toAscii(input)).isEqualTo("19.5")
    }

    @Test
    fun `formatDecimal formats with persian digits and momayyez`() {
        assertThat(PersianDigits.formatDecimal(19.5)).isEqualTo("۱۹٫۵")
        assertThat(PersianDigits.formatDecimal(4.5)).isEqualTo("۴٫۵")
        // Whole numbers should not have trailing zero
        assertThat(PersianDigits.formatDecimal(15.0)).isEqualTo("۱۵")
        assertThat(PersianDigits.formatDecimal(12.0)).isEqualTo("۱۲")
    }

    @Test
    fun `isolateRtlDegree prefixes with RLM and appends degree sign`() {
        val deg195 = PersianDigits.isolateRtlDegree(19.5)
        assertThat(deg195).isEqualTo("\u200F۱۹٫۵°")

        val deg15 = PersianDigits.isolateRtlDegree(15.0)
        assertThat(deg15).isEqualTo("\u200F۱۵°")

        val degStr = PersianDigits.isolateRtlDegree("17.7")
        assertThat(degStr).isEqualTo("\u200F۱۷٫۷°")
    }
}
