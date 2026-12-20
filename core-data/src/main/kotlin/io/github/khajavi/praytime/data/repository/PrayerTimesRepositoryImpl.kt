package io.github.khajavi.praytime.data.repository

import io.github.khajavi.praytime.astro.PrayTimeEngine
import io.github.khajavi.praytime.data.calendar.PersianDigits
import io.github.khajavi.praytime.data.calendar.TimeFormatter
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import io.github.khajavi.praytime.model.NextPrayerInfo
import io.github.khajavi.praytime.model.PrayerRow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap

/**
 * Concrete implementation of [PrayerTimesRepository] with memory caching and astronomical calculations.
 */
class PrayerTimesRepositoryImpl(
    private val prayTimeEngine: PrayTimeEngine = PrayTimeEngine()
) : PrayerTimesRepository {

    private data class CacheKey(
        val date: LocalDate,
        val location: GeoLocation,
        val settings: CalculationSettings
    )

    private val cache = ConcurrentHashMap<CacheKey, List<PrayerRow>>()

    override fun getPrayerTimesForDate(
        date: LocalDate,
        location: GeoLocation,
        settings: CalculationSettings,
        nowMillis: Long
    ): List<PrayerRow> {
        val baseRows = getRawRows(date, location, settings)
        return applyRuntimeStatus(baseRows, nowMillis)
    }

    override fun getMultiDayWindow(
        centerDate: LocalDate,
        location: GeoLocation,
        settings: CalculationSettings,
        nowMillis: Long
    ): Map<LocalDate, List<PrayerRow>> {
        val yesterday = centerDate.minusDays(1)
        val tomorrow = centerDate.plusDays(1)

        return mapOf(
            yesterday to getPrayerTimesForDate(yesterday, location, settings, nowMillis),
            centerDate to getPrayerTimesForDate(centerDate, location, settings, nowMillis),
            tomorrow to getPrayerTimesForDate(tomorrow, location, settings, nowMillis)
        )
    }

    override fun getNextPrayerInfo(
        location: GeoLocation,
        settings: CalculationSettings,
        nowMillis: Long,
        primaryOnly: Boolean
    ): NextPrayerInfo {
        val zoneId = ZoneId.of(location.timeZoneId)
        val centerDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val yesterday = centerDate.minusDays(1)
        val tomorrow = centerDate.plusDays(1)

        val rowsYesterday = getRawRows(yesterday, location, settings)
        val rowsToday = getRawRows(centerDate, location, settings)
        val rowsTomorrow = getRawRows(tomorrow, location, settings)

        val allCandidates = (rowsYesterday + rowsToday + rowsTomorrow)
            .filter { row ->
                if (primaryOnly) {
                    row.isPrimary
                } else {
                    row.key in settings.visibleKeys
                }
            }
            .sortedBy { it.timestamp }

        val nextIndex = allCandidates.indexOfFirst { it.timestamp > nowMillis }

        val nextPrayer: PrayerRow
        val activePrayer: PrayerRow?

        if (nextIndex != -1) {
            nextPrayer = allCandidates[nextIndex]
            activePrayer = if (nextIndex > 0) allCandidates[nextIndex - 1] else null
        } else {
            // Edge fallback if beyond tomorrow
            nextPrayer = allCandidates.last()
            activePrayer = if (allCandidates.size > 1) allCandidates[allCandidates.size - 2] else null
        }

        val remainingMillis = (nextPrayer.timestamp - nowMillis).coerceAtLeast(0L)
        val formattedCountdown = TimeFormatter.formatRemainingText(remainingMillis)

        val progressRatio = if (activePrayer != null && nextPrayer.timestamp > activePrayer.timestamp) {
            val total = (nextPrayer.timestamp - activePrayer.timestamp).toFloat()
            val elapsed = (nowMillis - activePrayer.timestamp).toFloat()
            (elapsed / total).coerceIn(0f, 1f)
        } else {
            0f
        }

        return NextPrayerInfo(
            activePrayer = activePrayer,
            nextPrayer = nextPrayer,
            remainingMillis = remainingMillis,
            formattedCountdown = formattedCountdown,
            progressRatio = progressRatio
        )
    }

    override fun clearCache() {
        cache.clear()
    }

    private fun getRawRows(
        date: LocalDate,
        location: GeoLocation,
        settings: CalculationSettings
    ): List<PrayerRow> {
        val key = CacheKey(date, location, settings)
        return cache.computeIfAbsent(key) {
            val astroLocation = location.toAstroGeoLocation()
            val astroSettings = settings.toAstroSettings()

            val zoneId = ZoneId.of(location.timeZoneId)
            val results = prayTimeEngine.computeDay(astroLocation, date, astroSettings, zoneId)
            results.map { res ->
                val timeMillis = res.timestampSeconds * 1000L
                val timeFormattedFa = PersianDigits.toPersian(res.formattedTime)
                val customLabel = settings.customLabels[res.key]?.takeIf { it.isNotBlank() }
                PrayerRow(
                    key = res.key,
                    label = customLabel ?: res.labelFa,
                    paramDisplay = res.parameterDisplay,
                    timestamp = timeMillis,
                    timeFormatted = timeFormattedFa,
                    category = PrayerRow.categoryForKey(res.key),
                    isPrimary = PrayerRow.isPrimaryKey(res.key),
                    isPassed = false,
                    isActive = false
                )
            }
        }
    }

    private fun applyRuntimeStatus(rows: List<PrayerRow>, nowMillis: Long): List<PrayerRow> {
        val sorted = rows.sortedBy { it.timestamp }
        val activeIndex = sorted.indexOfLast { it.timestamp <= nowMillis }

        return sorted.mapIndexed { index, row ->
            row.copy(
                isPassed = nowMillis >= row.timestamp,
                isActive = (index == activeIndex)
            )
        }
    }
}
