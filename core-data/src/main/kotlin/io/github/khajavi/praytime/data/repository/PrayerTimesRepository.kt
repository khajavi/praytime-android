package io.github.khajavi.praytime.data.repository

import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import io.github.khajavi.praytime.model.NextPrayerInfo
import io.github.khajavi.praytime.model.PrayerRow
import java.time.LocalDate

/**
 * Repository interface providing prayer times calculation, caching, multi-day windows,
 * and upcoming prayer detection.
 */
interface PrayerTimesRepository {

    /**
     * Returns the prayer rows for the specified [date], [location], and [settings].
     * Flags [PrayerRow.isPassed] and [PrayerRow.isActive] are evaluated relative to [nowMillis].
     */
    fun getPrayerTimesForDate(
        date: LocalDate,
        location: GeoLocation,
        settings: CalculationSettings = CalculationSettings(),
        nowMillis: Long = System.currentTimeMillis()
    ): List<PrayerRow>

    /**
     * Returns a 3-day window of prayer times (yesterday, today, tomorrow) centered on [centerDate].
     */
    fun getMultiDayWindow(
        centerDate: LocalDate,
        location: GeoLocation,
        settings: CalculationSettings = CalculationSettings(),
        nowMillis: Long = System.currentTimeMillis()
    ): Map<LocalDate, List<PrayerRow>>

    /**
     * Identifies the current active prayer and upcoming prayer along with countdown and progress ratio.
     *
     * @param primaryOnly When true, evaluates only against primary canonical prayer events (Fajr, Sunrise, Zohr, Sunset, Maghreb, Nimshab).
     */
    fun getNextPrayerInfo(
        location: GeoLocation,
        settings: CalculationSettings = CalculationSettings(),
        nowMillis: Long = System.currentTimeMillis(),
        primaryOnly: Boolean = false
    ): NextPrayerInfo

    /**
     * Clears all cached calculation entries.
     */
    fun clearCache()
}
