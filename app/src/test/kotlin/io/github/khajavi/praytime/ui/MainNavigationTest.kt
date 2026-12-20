package io.github.khajavi.praytime.ui

import com.google.common.truth.Truth.assertThat
import io.github.khajavi.praytime.data.repository.PrayerTimesRepositoryImpl
import io.github.khajavi.praytime.data.settings.InMemorySettingsRepository
import io.github.khajavi.praytime.model.GeoLocation
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class MainNavigationTest {

    @Test
    fun testDayNavigationAndPrayerCalculation() {
        val repository = PrayerTimesRepositoryImpl()
        val settingsRepo = InMemorySettingsRepository(initialLocation = GeoLocation.TEHRAN)
        val zoneId = ZoneId.of("Asia/Tehran")
        val today = LocalDate.of(2026, 10, 28)

        val todayRows = repository.getPrayerTimesForDate(
            date = today,
            location = GeoLocation.TEHRAN,
            settings = settingsRepo.settingsFlow.value
        )

        assertThat(todayRows).hasSize(18)

        // Previous day
        val prevDay = today.minusDays(1)
        val prevRows = repository.getPrayerTimesForDate(
            date = prevDay,
            location = GeoLocation.TEHRAN,
            settings = settingsRepo.settingsFlow.value
        )
        assertThat(prevRows).hasSize(18)

        // Next day
        val nextDay = today.plusDays(1)
        val nextRows = repository.getPrayerTimesForDate(
            date = nextDay,
            location = GeoLocation.TEHRAN,
            settings = settingsRepo.settingsFlow.value
        )
        assertThat(nextRows).hasSize(18)
    }

    @Test
    fun testHeroCountdownComputation() {
        val repository = PrayerTimesRepositoryImpl()
        val zoneId = ZoneId.of("Asia/Tehran")
        val testInstant = LocalDate.of(2026, 10, 28)
            .atTime(10, 0, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()

        val nextInfo = repository.getNextPrayerInfo(
            location = GeoLocation.TEHRAN,
            nowMillis = testInstant
        )

        // At 10:00 AM, the next prayer is Zohr
        assertThat(nextInfo.nextPrayer.key).isEqualTo("zohr")
        assertThat(nextInfo.remainingMillis).isGreaterThan(0L)
        assertThat(nextInfo.progressRatio).isIn(com.google.common.collect.Range.closed(0.0f, 1.0f))
    }
}
