package io.github.khajavi.praytime.astro

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.time.LocalDate

class PrayTimeEngineGoldenTest {

    private val engine = PrayTimeEngine()
    private val tehran = GeoLocation(latitude = 35.7021, longitude = 51.3957)

    @Test
    fun testTrigCalculations() {
        assertEquals(0.0, Trig.sinDeg(0.0), 1e-9)
        assertEquals(1.0, Trig.sinDeg(90.0), 1e-9)
        assertEquals(1.0, Trig.cosDeg(0.0), 1e-9)
        assertEquals(0.0, Trig.cosDeg(90.0), 1e-9)
        assertEquals(1.0, Trig.tanDeg(45.0), 1e-9)

        assertEquals(45.0, Trig.acotDeg(1.0), 1e-9)
        assertEquals(90.0, Trig.acotDeg(0.0), 1e-9)

        assertEquals(10.0, Trig.fixAngle(370.0), 1e-9)
        assertEquals(350.0, Trig.fixAngle(-10.0), 1e-9)

        assertEquals(1.0, Trig.fixHour(25.0), 1e-9)
        assertEquals(23.0, Trig.fixHour(-1.0), 1e-9)
    }

    @Test
    fun testRoundingRules() {
        assertEquals(100L, Rounding.halfUpSecond(100.4))
        assertEquals(101L, Rounding.halfUpSecond(100.5))
        assertEquals(101L, Rounding.halfUpSecond(100.6))

        // 4h 48m 29s = 17309s -> 17309 / 60 = 288.4833 -> 288 minutes
        assertEquals(288L, Rounding.halfUpMinute(4.0 * 3600 + 48.0 * 60 + 29.0))
        // 4h 48m 30s = 17310s -> 17310 / 60 = 288.5000 -> 289 minutes
        assertEquals(289L, Rounding.halfUpMinute(4.0 * 3600 + 48.0 * 60 + 30.0))
    }

    @Test
    fun testTehranGoldenVector20261016WithSeconds() {
        val date = LocalDate.of(2026, 10, 16)
        val settings = CalculationSettings(showSeconds = true)
        val rows = engine.computeDay(tehran, date, settings).associateBy { it.key }

        assertEquals("04:39:10", rows["imsak"]?.formattedTime)
        assertEquals("04:48:03", rows["fajr"]?.formattedTime)
        assertEquals("05:01:21", rows["sobh"]?.formattedTime)
        assertEquals("05:16:08", rows["pfsbh"]?.formattedTime)
        assertEquals("06:11:33", rows["sunrise"]?.formattedTime)
        assertEquals("11:49:59", rows["zohr"]?.formattedTime)
        assertEquals("13:41:57", rows["asr27"]?.formattedTime)
        assertEquals("14:22:40", rows["asr47"]?.formattedTime)
        assertEquals("14:49:57", rows["asr67"]?.formattedTime)
        assertEquals("15:00:40", rows["asr1"]?.formattedTime)
        assertEquals("15:47:38", rows["asr2"]?.formattedTime)
        assertEquals("17:27:53", rows["sunset"]?.formattedTime)
        assertEquals("17:46:11", rows["maghreb"]?.formattedTime)
        assertEquals("18:28:13", rows["esha"]?.formattedTime)
        assertEquals("20:15:55", rows["pmghrb"]?.formattedTime)
        assertEquals("21:11:55", rows["pfesha"]?.formattedTime)
        assertEquals("23:03:57", rows["nimshab"]?.formattedTime)
        assertEquals("23:59:57", rows["doa"]?.formattedTime)
    }

    @Test
    fun testTehranGoldenVector20261016WithoutSeconds() {
        val date = LocalDate.of(2026, 10, 16)
        val settings = CalculationSettings(showSeconds = false)
        val rows = engine.computeDay(tehran, date, settings).associateBy { it.key }

        assertEquals("04:39", rows["imsak"]?.formattedTime)
        assertEquals("04:48", rows["fajr"]?.formattedTime)
        assertEquals("05:01", rows["sobh"]?.formattedTime)
        assertEquals("05:16", rows["pfsbh"]?.formattedTime)
        assertEquals("06:12", rows["sunrise"]?.formattedTime)
        assertEquals("11:50", rows["zohr"]?.formattedTime)
        assertEquals("13:42", rows["asr27"]?.formattedTime)
        assertEquals("14:23", rows["asr47"]?.formattedTime)
        assertEquals("14:50", rows["asr67"]?.formattedTime)
        assertEquals("15:01", rows["asr1"]?.formattedTime)
        assertEquals("15:48", rows["asr2"]?.formattedTime)
        assertEquals("17:28", rows["sunset"]?.formattedTime)
        assertEquals("17:46", rows["maghreb"]?.formattedTime)
        assertEquals("18:28", rows["esha"]?.formattedTime)
        assertEquals("20:16", rows["pmghrb"]?.formattedTime)
        assertEquals("21:12", rows["pfesha"]?.formattedTime)
        assertEquals("23:04", rows["nimshab"]?.formattedTime)
        // 23:59:57 rounds half-up to next minute (24:00:00 -> 00:00)
        assertEquals("00:00", rows["doa"]?.formattedTime)
    }

    @Test
    fun testChronologicalOrdering() {
        val date = LocalDate.of(2026, 10, 16)
        val rows = engine.computeDay(tehran, date, CalculationSettings())

        for (i in 0 until rows.size - 1) {
            val current = rows[i]
            val next = rows[i + 1]
            assertTrue(
                current.timestampSeconds < next.timestampSeconds,
                "Row ${current.key} (${current.formattedTime}) must be before ${next.key} (${next.formattedTime})"
            )
        }
    }

    @Test
    fun testParameterDisplayFormatting() {
        val date = LocalDate.of(2026, 10, 16)
        val rows = engine.computeDay(tehran, date, CalculationSettings(showParameters = true)).associateBy { it.key }

        assertEquals("\u200F۱۹٫۵°", rows["imsak"]?.parameterDisplay)
        assertEquals("\u200F۱۷٫۷°", rows["fajr"]?.parameterDisplay)
        assertEquals("\u200F۱۵°", rows["sobh"]?.parameterDisplay)
        assertEquals("\u200F۱۲°", rows["pfsbh"]?.parameterDisplay)
        assertNull(rows["sunrise"]?.parameterDisplay)
        assertNull(rows["zohr"]?.parameterDisplay)
        assertEquals("۲/۷", rows["asr27"]?.parameterDisplay)
        assertEquals("۴/۷", rows["asr47"]?.parameterDisplay)
        assertEquals("۶/۷", rows["asr67"]?.parameterDisplay)
        assertEquals("مثل", rows["asr1"]?.parameterDisplay)
        assertEquals("مثلین", rows["asr2"]?.parameterDisplay)
        assertNull(rows["sunset"]?.parameterDisplay)
        assertEquals("\u200F۴٫۵°", rows["maghreb"]?.parameterDisplay)
        assertEquals("\u200F۱۳°", rows["esha"]?.parameterDisplay)
        assertEquals("۱/۴", rows["pmghrb"]?.parameterDisplay)
        assertEquals("۱/۳", rows["pfesha"]?.parameterDisplay)
        assertEquals("۱/۲", rows["nimshab"]?.parameterDisplay)
        assertEquals("۷/۱۲", rows["doa"]?.parameterDisplay)
    }

    @Test
    fun testSummerSolstice20260621() {
        val date = LocalDate.of(2026, 6, 21)
        val rows = engine.computeDay(tehran, date, CalculationSettings(showSeconds = true)).associateBy { it.key }

        assertEquals("02:48:27", rows["imsak"]?.formattedTime)
        assertEquals("03:02:04", rows["fajr"]?.formattedTime)
        assertEquals("03:21:17", rows["sobh"]?.formattedTime)
        assertEquals("03:41:21", rows["pfsbh"]?.formattedTime)
        assertEquals("04:48:50", rows["sunrise"]?.formattedTime)
        assertEquals("12:06:12", rows["zohr"]?.formattedTime)
        assertEquals("13:56:00", rows["asr27"]?.formattedTime)
        assertEquals("14:54:31", rows["asr47"]?.formattedTime)
        assertEquals("15:37:55", rows["asr67"]?.formattedTime)
        assertEquals("15:55:22", rows["asr1"]?.formattedTime)
        assertEquals("17:10:36", rows["asr2"]?.formattedTime)
        assertEquals("19:23:35", rows["sunset"]?.formattedTime)
        assertEquals("19:44:48", rows["maghreb"]?.formattedTime)
        assertEquals("20:37:36", rows["esha"]?.formattedTime)
        assertEquals("21:14:52", rows["pmghrb"]?.formattedTime)
        assertEquals("21:51:57", rows["pfesha"]?.formattedTime)
        assertEquals("23:06:08", rows["nimshab"]?.formattedTime)
        assertEquals("23:43:14", rows["doa"]?.formattedTime)
    }

    @Test
    fun testWinterSolstice20261221() {
        val date = LocalDate.of(2026, 12, 21)
        val rows = engine.computeDay(tehran, date, CalculationSettings(showSeconds = true)).associateBy { it.key }

        assertEquals("05:30:52", rows["imsak"]?.formattedTime)
        assertEquals("05:40:05", rows["fajr"]?.formattedTime)
        assertEquals("05:54:02", rows["sobh"]?.formattedTime)
        assertEquals("06:09:41", rows["pfsbh"]?.formattedTime)
        assertEquals("07:10:11", rows["sunrise"]?.formattedTime)
        assertEquals("12:02:24", rows["zohr"]?.formattedTime)
        assertEquals("13:33:43", rows["asr27"]?.formattedTime)
        assertEquals("14:06:12", rows["asr47"]?.formattedTime)
        assertEquals("14:28:04", rows["asr67"]?.formattedTime)
        assertEquals("14:36:45", rows["asr1"]?.formattedTime)
        assertEquals("15:15:59", rows["asr2"]?.formattedTime)
        assertEquals("16:54:37", rows["sunset"]?.formattedTime)
        assertEquals("17:14:56", rows["maghreb"]?.formattedTime)
        assertEquals("18:00:20", rows["esha"]?.formattedTime)
        assertEquals("20:03:48", rows["pmghrb"]?.formattedTime)
        assertEquals("21:06:52", rows["pfesha"]?.formattedTime)
        assertEquals("23:13:00", rows["nimshab"]?.formattedTime)
        assertEquals("00:16:03", rows["doa"]?.formattedTime)
    }

    @Test
    fun testSpringEquinox20260320() {
        val date = LocalDate.of(2026, 3, 20)
        val rows = engine.computeDay(tehran, date, CalculationSettings(showSeconds = true)).associateBy { it.key }

        assertEquals("04:35:36", rows["imsak"]?.formattedTime)
        assertEquals("04:44:43", rows["fajr"]?.formattedTime)
        assertEquals("04:58:19", rows["sobh"]?.formattedTime)
        assertEquals("05:13:18", rows["pfsbh"]?.formattedTime)
        assertEquals("06:08:28", rows["sunrise"]?.formattedTime)
        assertEquals("12:11:55", rows["zohr"]?.formattedTime)
        assertEquals("14:10:33", rows["asr27"]?.formattedTime)
        assertEquals("14:55:55", rows["asr47"]?.formattedTime)
        assertEquals("15:26:38", rows["asr67"]?.formattedTime)
        assertEquals("15:38:42", rows["asr1"]?.formattedTime)
        assertEquals("16:31:05", rows["asr2"]?.formattedTime)
        assertEquals("18:15:56", rows["sunset"]?.formattedTime)
        assertEquals("18:34:01", rows["maghreb"]?.formattedTime)
        assertEquals("19:16:10", rows["esha"]?.formattedTime)
        assertEquals("20:50:28", rows["pmghrb"]?.formattedTime)
        assertEquals("21:41:58", rows["pfesha"]?.formattedTime)
        assertEquals("23:25:00", rows["nimshab"]?.formattedTime)
        assertEquals("00:16:30", rows["doa"]?.formattedTime)
    }

    @Test
    fun testAutumnEquinox20260922() {
        val date = LocalDate.of(2026, 9, 22)
        val rows = engine.computeDay(tehran, date, CalculationSettings(showSeconds = true)).associateBy { it.key }

        assertEquals("04:19:01", rows["imsak"]?.formattedTime)
        assertEquals("04:28:10", rows["fajr"]?.formattedTime)
        assertEquals("04:41:48", rows["sobh"]?.formattedTime)
        assertEquals("04:56:50", rows["pfsbh"]?.formattedTime)
        assertEquals("05:52:08", rows["sunrise"]?.formattedTime)
        assertEquals("11:57:10", rows["zohr"]?.formattedTime)
        assertEquals("13:55:57", rows["asr27"]?.formattedTime)
        assertEquals("14:41:29", rows["asr47"]?.formattedTime)
        assertEquals("15:12:20", rows["asr67"]?.formattedTime)
        assertEquals("15:24:28", rows["asr1"]?.formattedTime)
        assertEquals("16:17:03", rows["asr2"]?.formattedTime)
        assertEquals("18:01:38", rows["sunset"]?.formattedTime)
        assertEquals("18:19:43", rows["maghreb"]?.formattedTime)
        assertEquals("19:01:53", rows["esha"]?.formattedTime)
        assertEquals("20:36:12", rows["pmghrb"]?.formattedTime)
        assertEquals("21:27:43", rows["pfesha"]?.formattedTime)
        assertEquals("23:10:46", rows["nimshab"]?.formattedTime)
        assertEquals("00:02:17", rows["doa"]?.formattedTime)
    }

    @Test
    fun testHiddenRowsFiltering() {
        val date = LocalDate.of(2026, 10, 16)
        val settings = CalculationSettings(hiddenRows = setOf("asr47", "asr67"))
        val rows = engine.computeDay(tehran, date, settings)

        assertEquals(16, rows.size)
        assertFalse(rows.any { it.key == "asr47" })
        assertFalse(rows.any { it.key == "asr67" })
    }
}
