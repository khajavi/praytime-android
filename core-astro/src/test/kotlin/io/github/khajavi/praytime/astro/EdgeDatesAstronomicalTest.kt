package io.github.khajavi.praytime.astro

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.time.LocalDate

class EdgeDatesAstronomicalTest {

    private val engine = PrayTimeEngine()

    @Test
    fun testLeapYearDates() {
        val tehran = GeoLocation(latitude = 35.7021, longitude = 51.3957)
        // Leap day 2024-02-29
        val leapDate = LocalDate.of(2024, 2, 29)
        val rows = engine.computeDay(tehran, leapDate)
        assertEquals(18, rows.size)

        // Ensure chronological ordering across midnight
        for (i in 0 until rows.size - 1) {
            assertTrue(
                rows[i].timestampSeconds < rows[i + 1].timestampSeconds,
                "In leap year, row ${rows[i].key} must precede ${rows[i + 1].key}"
            )
        }
    }

    @Test
    fun testMultipleCitiesOnReferenceDate() {
        val date = LocalDate.of(2026, 10, 16)

        // Mashhad (36.2972, 59.6067)
        val mashhad = GeoLocation(latitude = 36.2972, longitude = 59.6067)
        val mashhadRows = engine.computeDay(mashhad, date, CalculationSettings(showSeconds = true)).associateBy { it.key }
        assertEquals("04:15:05", mashhadRows["fajr"]?.formattedTime)
        assertEquals("05:39:13", mashhadRows["sunrise"]?.formattedTime)
        assertEquals("11:17:09", mashhadRows["zohr"]?.formattedTime)
        assertEquals("16:54:31", mashhadRows["sunset"]?.formattedTime)
        assertEquals("17:12:58", mashhadRows["maghreb"]?.formattedTime)
        assertEquals("22:30:45", mashhadRows["nimshab"]?.formattedTime)

        // Tabriz (38.0800, 46.2919)
        val tabriz = GeoLocation(latitude = 38.0800, longitude = 46.2919)
        val tabrizRows = engine.computeDay(tabriz, date, CalculationSettings(showSeconds = true)).associateBy { it.key }
        assertEquals("05:08:01", tabrizRows["fajr"]?.formattedTime)
        assertEquals("06:34:10", tabrizRows["sunrise"]?.formattedTime)
        assertEquals("12:10:24", tabrizRows["zohr"]?.formattedTime)
        assertEquals("17:46:02", tabrizRows["sunset"]?.formattedTime)
        assertEquals("18:04:56", tabrizRows["maghreb"]?.formattedTime)
        assertEquals("23:22:55", tabrizRows["nimshab"]?.formattedTime)
    }

    @Test
    fun testCustomAngles() {
        val tehran = GeoLocation(latitude = 35.7021, longitude = 51.3957)
        val date = LocalDate.of(2026, 10, 16)
        // Custom Fajr 19.5 (equal to Imsak)
        val customSettings = CalculationSettings(fajrAngle = 19.5, showSeconds = true)
        val rows = engine.computeDay(tehran, date, customSettings).associateBy { it.key }

        assertEquals(rows["imsak"]?.formattedTime, rows["fajr"]?.formattedTime)
    }

    @Test
    fun testPerKeyNightBoundsIsolation() {
        val tehran = GeoLocation(latitude = 35.7021, longitude = 51.3957)
        val date = LocalDate.of(2026, 10, 16)

        val defaultRows = engine.computeDay(tehran, date, CalculationSettings(showSeconds = true)).associateBy { it.key }
        val customSettings = CalculationSettings(
            showSeconds = true,
            nightBounds = mapOf(
                "nimshab" to NightBounds(startAngle = 0.0, endAngle = 0.0)
            )
        )
        val customRows = engine.computeDay(tehran, date, customSettings).associateBy { it.key }

        // nimshab should shift significantly when endAngle changes from 19.5 (imsak) to 0.0 (sunrise)
        assertNotEquals(defaultRows["nimshab"]?.timestampSeconds, customRows["nimshab"]?.timestampSeconds)
        // Other night keys must remain unchanged
        assertEquals(defaultRows["pfesha"]?.timestampSeconds, customRows["pfesha"]?.timestampSeconds)
        assertEquals(defaultRows["pmghrb"]?.timestampSeconds, customRows["pmghrb"]?.timestampSeconds)
        assertEquals(defaultRows["doa"]?.timestampSeconds, customRows["doa"]?.timestampSeconds)
    }
}
