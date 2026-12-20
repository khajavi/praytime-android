package io.github.khajavi.praytime.appfunctions

import androidx.appfunctions.AppFunctionInvalidArgumentException
import com.google.common.truth.Truth.assertThat
import io.github.khajavi.praytime.data.repository.PrayerTimesRepositoryImpl
import io.github.khajavi.praytime.data.settings.InMemorySettingsRepository
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class PrayerTimesAppFunctionsTest {

    private lateinit var settingsRepo: InMemorySettingsRepository
    private lateinit var prayerRepo: PrayerTimesRepositoryImpl
    private lateinit var functions: PrayerTimesAppFunctions

    private val tehranZone = ZoneId.of("Asia/Tehran")
    private val fixedNowMillis = ZonedDateTime.of(2026, 10, 16, 14, 0, 0, 0, tehranZone)
        .toInstant()
        .toEpochMilli()

    @Before
    fun setUp() {
        settingsRepo = InMemorySettingsRepository()
        prayerRepo = PrayerTimesRepositoryImpl()
        functions = PrayerTimesAppFunctions(
            prayerTimesRepository = prayerRepo,
            settingsRepository = settingsRepo,
            timeZoneResolver = { lat, lon -> if (lat in 30.0..34.0 && lon in 43.0..46.0) "Asia/Baghdad" else "Asia/Tehran" },
            clockMillis = { fixedNowMillis },
            invalidArgError = { IllegalArgumentException(it) }
        )
    }

    @Test
    fun `getPrayerTime answers when is maghrib using saved location`() = runTest {
        val result = functions.getPrayerTime(
            prayerKey = "maghrib",
            dateIso = "2026-10-16",
            includeSeconds = true
        )

        assertThat(result.prayerKey).isEqualTo("maghreb")
        assertThat(result.cityName).isEqualTo("تهران")
        assertThat(result.timeAscii).isEqualTo("17:46:11")
        assertThat(result.timeFormatted).isEqualTo("۱۷:۴۶:۱۱")
        assertThat(result.isPassed).isFalse()
        assertThat(result.remainingMillis).isGreaterThan(0L)
        assertThat(result.remainingText).isNotEmpty()
        assertThat(result.usedSavedLocation).isTrue()
    }

    @Test
    fun `getPrayerTime still resolves hidden prayer rows`() = runTest {
        val current = settingsRepo.getSettings()
        settingsRepo.updateSettings(current.copy(visibleKeys = current.visibleKeys - "imsak"))

        val result = functions.getPrayerTime(prayerKey = "imsak", dateIso = "2026-10-16")
        assertThat(result.prayerKey).isEqualTo("imsak")
        assertThat(result.timeAscii).isNotEmpty()
    }

    @Test
    fun `getPrayerTime cityName override does not mutate saved location`() = runTest {
        val result = functions.getPrayerTime(
            prayerKey = "fajr",
            dateIso = "2026-10-16",
            cityName = "Mashhad",
            includeSeconds = true
        )

        assertThat(result.cityName).isEqualTo("مشهد")
        assertThat(result.timeAscii).isEqualTo("04:15:05")
        assertThat(result.usedSavedLocation).isFalse()
        assertThat(settingsRepo.getLocation().cityName).isEqualTo("تهران")
    }

    @Test
    fun `getPrayerTime coordinate override resolves Najaf timezone`() = runTest {
        val result = functions.getPrayerTime(
            prayerKey = "maghrib",
            dateIso = "2026-12-20",
            cityName = "Najaf",
            latitude = 31.9957,
            longitude = 44.3144,
            includeSeconds = false
        )

        assertThat(result.timeZoneId).isEqualTo("Asia/Baghdad")
        assertThat(result.timeAscii).isEqualTo("17:21")
        assertThat(result.usedSavedLocation).isFalse()
    }

    @Test(expected = IllegalArgumentException::class)
    fun `getPrayerTime rejects unknown prayer key`() = runTest {
        functions.getPrayerTime(prayerKey = "not_a_prayer")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `getPrayerTime rejects malformed date`() = runTest {
        functions.getPrayerTime(prayerKey = "maghreb", dateIso = "20-12-2026")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `getPrayerTime rejects partial coordinates`() = runTest {
        functions.getPrayerTime(prayerKey = "maghreb", latitude = 35.7)
    }

    @Test
    fun `getPrayerTimes returns 18 rows with ASCII and Persian times`() = runTest {
        val result = functions.getPrayerTimes(
            dateIso = "2026-10-16",
            includeSeconds = false,
            visibleOnly = false
        )

        assertThat(result.rows).hasSize(18)
        assertThat(result.rows.first { it.key == "zohr" }.timeAscii).isEqualTo("11:50")
    }

    @Test
    fun `getNextPrayer returns upcoming primary boundary`() = runTest {
        val result = functions.getNextPrayer(primaryOnly = true)
        assertThat(result.nextPrayer.key).isEqualTo("sunset")
        assertThat(result.remainingMillis).isGreaterThan(0L)
    }

    @Test
    fun `listSupportedCities includes major Iranian cities`() {
        val result = functions.listSupportedCities()
        assertThat(result.cities.size).isEqualTo(29)
        assertThat(result.cities.any { it.englishName == "Mashhad" }).isTrue()
    }
}
