package io.github.khajavi.praytime.data.repository

import com.google.common.truth.Truth.assertThat
import io.github.khajavi.praytime.astro.PrayTimeEngine
import io.github.khajavi.praytime.data.calendar.TimeFormatter
import io.github.khajavi.praytime.data.settings.InMemorySettingsRepository
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import io.github.khajavi.praytime.model.PrayerCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class PrayerTimesRepositoryTest {

    private lateinit var repository: PrayerTimesRepositoryImpl
    private val tehranLocation = GeoLocation.TEHRAN
    private val testDate = LocalDate.of(2026, 10, 16)
    private val tehranZone = ZoneId.of("Asia/Tehran")

    @BeforeEach
    fun setup() {
        repository = PrayerTimesRepositoryImpl(PrayTimeEngine(tehranZone))
    }

    @Test
    fun `computes 18 rows with correct metadata and Persian formatting`() {
        val settings = CalculationSettings(includeSeconds = true)
        val rows = repository.getPrayerTimesForDate(testDate, tehranLocation, settings)

        assertThat(rows).hasSize(18)

        // Verify keys order
        val keys = rows.map { it.key }
        assertThat(keys).containsExactly(
            "imsak", "fajr", "sobh", "pfsbh", "sunrise",
            "zohr", "asr27", "asr47", "asr67", "asr1", "asr2",
            "sunset", "maghreb", "esha",
            "pmghrb", "pfesha", "nimshab", "doa"
        ).inOrder()

        // Verify categories
        assertThat(rows.first { it.key == "fajr" }.category).isEqualTo(PrayerCategory.DAWN)
        assertThat(rows.first { it.key == "zohr" }.category).isEqualTo(PrayerCategory.NOON)
        assertThat(rows.first { it.key == "maghreb" }.category).isEqualTo(PrayerCategory.DUSK)
        assertThat(rows.first { it.key == "nimshab" }.category).isEqualTo(PrayerCategory.NIGHT)

        // Verify primary flags
        val primaryKeys = rows.filter { it.isPrimary }.map { it.key }
        assertThat(primaryKeys).containsExactly(
            "fajr", "sunrise", "zohr", "sunset", "maghreb", "nimshab"
        )

        // Verify Persian formatted times against golden vector
        val fajrRow = rows.first { it.key == "fajr" }
        assertThat(fajrRow.timeFormatted).isEqualTo("۰۴:۴۸:۰۳")
        assertThat(fajrRow.label).isEqualTo("اذان صبح")
        assertThat(fajrRow.paramDisplay).isEqualTo("\u200F۱۷٫۷°")

        val zohrRow = rows.first { it.key == "zohr" }
        assertThat(zohrRow.timeFormatted).isEqualTo("۱۱:۴۹:۵۹")

        val maghrebRow = rows.first { it.key == "maghreb" }
        assertThat(maghrebRow.timeFormatted).isEqualTo("۱۷:۴۶:۱۱")
    }

    @Test
    fun `detects active and next prayer accurately during daytime`() {
        val settings = CalculationSettings(includeSeconds = true)
        val rows = repository.getPrayerTimesForDate(testDate, tehranLocation, settings)

        val sunriseRow = rows.first { it.key == "sunrise" }
        val zohrRow = rows.first { it.key == "zohr" }

        // Evaluate at 10:00 AM Tehran time (between sunrise and zohr)
        val testInstant = ZonedDateTime.of(2026, 10, 16, 10, 0, 0, 0, tehranZone).toInstant()
        val nowMillis = testInstant.toEpochMilli()

        val nextInfo = repository.getNextPrayerInfo(
            location = tehranLocation,
            settings = settings,
            nowMillis = nowMillis,
            primaryOnly = true
        )

        assertThat(nextInfo.nextPrayer.key).isEqualTo("zohr")
        assertThat(nextInfo.activePrayer?.key).isEqualTo("sunrise")

        val expectedRemaining = zohrRow.timestamp - nowMillis
        assertThat(nextInfo.remainingMillis).isEqualTo(expectedRemaining)
        assertThat(nextInfo.progressRatio).isGreaterThan(0.0f)
        assertThat(nextInfo.progressRatio).isLessThan(1.0f)

        // Progress ratio formula check
        val expectedProgress = (nowMillis - sunriseRow.timestamp).toFloat() /
            (zohrRow.timestamp - sunriseRow.timestamp).toFloat()
        assertThat(nextInfo.progressRatio).isWithin(0.001f).of(expectedProgress)
    }

    @Test
    fun `detects next prayer across midnight before and after 00 00`() {
        val settings = CalculationSettings(includeSeconds = true)

        // Scenario 1: Late night at 23:30 Tehran time (after Nimshab at 23:04, before midnight)
        val lateNightInstant = ZonedDateTime.of(2026, 10, 16, 23, 30, 0, 0, tehranZone).toInstant()
        val lateNightMillis = lateNightInstant.toEpochMilli()

        val lateNightInfo = repository.getNextPrayerInfo(
            location = tehranLocation,
            settings = settings,
            nowMillis = lateNightMillis,
            primaryOnly = true
        )

        // For primary prayers: after Nimshab today, next prayer is Fajr tomorrow!
        assertThat(lateNightInfo.activePrayer?.key).isEqualTo("nimshab")
        assertThat(lateNightInfo.nextPrayer.key).isEqualTo("fajr")
        assertThat(lateNightInfo.remainingMillis).isGreaterThan(0L)
        assertThat(lateNightInfo.progressRatio).isGreaterThan(0.0f)
        assertThat(lateNightInfo.progressRatio).isLessThan(1.0f)

        // Scenario 2: Early morning after midnight at 02:00 AM on next day (2026-10-17)
        val earlyMorningInstant = ZonedDateTime.of(2026, 10, 17, 2, 0, 0, 0, tehranZone).toInstant()
        val earlyMorningMillis = earlyMorningInstant.toEpochMilli()

        val earlyMorningInfo = repository.getNextPrayerInfo(
            location = tehranLocation,
            settings = settings,
            nowMillis = earlyMorningMillis,
            primaryOnly = true
        )

        // Active prayer was yesterday's Nimshab, next prayer is today's Fajr
        assertThat(earlyMorningInfo.activePrayer?.key).isEqualTo("nimshab")
        assertThat(earlyMorningInfo.nextPrayer.key).isEqualTo("fajr")
        assertThat(earlyMorningInfo.remainingMillis).isGreaterThan(0L)
        assertThat(earlyMorningInfo.progressRatio).isGreaterThan(0.0f)
        assertThat(earlyMorningInfo.progressRatio).isLessThan(1.0f)
    }

    @Test
    fun `multi-day window returns yesterday today and tomorrow`() {
        val window = repository.getMultiDayWindow(testDate, tehranLocation)

        val yesterday = testDate.minusDays(1)
        val tomorrow = testDate.plusDays(1)

        assertThat(window.keys).containsExactly(yesterday, testDate, tomorrow)
        assertThat(window[yesterday]).hasSize(18)
        assertThat(window[testDate]).hasSize(18)
        assertThat(window[tomorrow]).hasSize(18)
    }

    @Test
    fun `caching prevents redundant astronomical recalculations`() {
        val rows1 = repository.getPrayerTimesForDate(testDate, tehranLocation)
        val rows2 = repository.getPrayerTimesForDate(testDate, tehranLocation)

        // Identical timestamps and keys
        assertThat(rows1.map { it.timestamp }).isEqualTo(rows2.map { it.timestamp })

        repository.clearCache()
        val rows3 = repository.getPrayerTimesForDate(testDate, tehranLocation)
        assertThat(rows3).hasSize(18)
    }

    @Test
    fun `time formatter formats natural Persian text and digital countdown`() {
        // 2 hours and 15 minutes = 8,100,000 ms
        val millis2h15m = (2 * 3600 + 15 * 60) * 1000L
        assertThat(TimeFormatter.formatRemainingText(millis2h15m))
            .isEqualTo("۲ ساعت و ۱۵ دقیقه")
        assertThat(TimeFormatter.formatDigitalCountdown(millis2h15m))
            .isEqualTo("۰۲:۱۵:۰۰")

        // 45 minutes = 2,700,000 ms
        val millis45m = 45 * 60 * 1000L
        assertThat(TimeFormatter.formatRemainingText(millis45m, includeSecondsInMinutes = false))
            .isEqualTo("۴۵ دقیقه")
        assertThat(TimeFormatter.formatDigitalCountdown(millis45m))
            .isEqualTo("۰۰:۴۵:۰۰")

        // 30 seconds = 30,000 ms
        val millis30s = 30 * 1000L
        assertThat(TimeFormatter.formatRemainingText(millis30s))
            .isEqualTo("۳۰ ثانیه")
        assertThat(TimeFormatter.formatDigitalCountdown(millis30s, alwaysIncludeHours = false))
            .isEqualTo("۰۰:۳۰")
    }

    @Test
    fun `in-memory settings repository reads and updates reactive state`() = runTest {
        val settingsRepo = InMemorySettingsRepository()

        // Check defaults
        val defaultLoc = settingsRepo.getLocation()
        assertThat(defaultLoc.cityName).isEqualTo("تهران")
        assertThat(settingsRepo.locationFlow.first().cityName).isEqualTo("تهران")

        val defaultSettings = settingsRepo.getSettings()
        assertThat(defaultSettings.fajrAngle).isEqualTo(17.7)

        // Update location
        val mashhad = GeoLocation(36.2972, 59.6067, 985.0, "مشهد")
        settingsRepo.updateLocation(mashhad)
        assertThat(settingsRepo.getLocation().cityName).isEqualTo("مشهد")
        assertThat(settingsRepo.locationFlow.first().cityName).isEqualTo("مشهد")

        // Update settings
        val customSettings = defaultSettings.copy(fajrAngle = 18.0, includeSeconds = true)
        settingsRepo.updateSettings(customSettings)
        assertThat(settingsRepo.getSettings().fajrAngle).isEqualTo(18.0)
        assertThat(settingsRepo.getSettings().includeSeconds).isTrue()

        // Reset to defaults (preserves location, resets calculation settings)
        settingsRepo.resetToDefaults()
        assertThat(settingsRepo.getLocation().cityName).isEqualTo("مشهد")
        assertThat(settingsRepo.getSettings().fajrAngle).isEqualTo(17.7)
        assertThat(settingsRepo.getSettings().includeSeconds).isFalse()
    }

    @Test
    fun `najaf iraq uses location timeZoneId instead of Asia Tehran`() {
        val najaf = GeoLocation(
            latitude = 31.9957,
            longitude = 44.3144,
            cityName = "نجف",
            timeZoneId = "Asia/Baghdad"
        )
        val date = LocalDate.of(2026, 12, 20)
        val rows = repository.getPrayerTimesForDate(
            date = date,
            location = najaf,
            settings = CalculationSettings(includeSeconds = false)
        ).associateBy { it.key }

        // Verified against intime.ir (tz=180, UTC+03:00) for Najaf 2026-12-20
        assertThat(rows["imsak"]?.timeFormatted).isEqualTo("۰۵:۲۴")
        assertThat(rows["fajr"]?.timeFormatted).isEqualTo("۰۵:۳۳")
        assertThat(rows["sobh"]?.timeFormatted).isEqualTo("۰۵:۴۶")
        assertThat(rows["pfsbh"]?.timeFormatted).isEqualTo("۰۶:۰۱")
        assertThat(rows["sunrise"]?.timeFormatted).isEqualTo("۰۶:۵۹")
        assertThat(rows["zohr"]?.timeFormatted).isEqualTo("۱۲:۰۰")
        assertThat(rows["sunset"]?.timeFormatted).isEqualTo("۱۷:۰۲")
        assertThat(rows["maghreb"]?.timeFormatted).isEqualTo("۱۷:۲۱")
        assertThat(rows["esha"]?.timeFormatted).isEqualTo("۱۸:۰۵")
        assertThat(rows["pfesha"]?.timeFormatted).isEqualTo("۲۱:۰۹")
        assertThat(rows["nimshab"]?.timeFormatted).isEqualTo("۲۳:۱۳")
        assertThat(rows["doa"]?.timeFormatted).isEqualTo("۰۰:۱۵")
    }

    @Test
    fun `customLabels override row labels while blank values fall back to default`() {
        val settings = CalculationSettings(
            customLabels = mapOf(
                "fajr" to "سحر سفارشی",
                "maghreb" to "   "
            )
        )
        val rows = repository.getPrayerTimesForDate(testDate, tehranLocation, settings)
            .associateBy { it.key }

        assertThat(rows["fajr"]?.label).isEqualTo("سحر سفارشی")
        assertThat(rows["maghreb"]?.label).isEqualTo("مغرب")
        assertThat(rows["zohr"]?.label).isEqualTo("ظهر")
    }

    @Test
    fun `per-key nightEndAngles shift only targeted night row`() {
        val defaultRows = repository.getPrayerTimesForDate(
            testDate, tehranLocation, CalculationSettings(includeSeconds = true)
        ).associateBy { it.key }

        val customRows = repository.getPrayerTimesForDate(
            testDate, tehranLocation,
            CalculationSettings(
                includeSeconds = true,
                nightEndAngles = mapOf("nimshab" to 0.0)
            )
        ).associateBy { it.key }

        assertThat(customRows["nimshab"]?.timestamp).isNotEqualTo(defaultRows["nimshab"]?.timestamp)
        assertThat(customRows["pfesha"]?.timestamp).isEqualTo(defaultRows["pfesha"]?.timestamp)
        assertThat(customRows["doa"]?.timestamp).isEqualTo(defaultRows["doa"]?.timestamp)
    }
}
