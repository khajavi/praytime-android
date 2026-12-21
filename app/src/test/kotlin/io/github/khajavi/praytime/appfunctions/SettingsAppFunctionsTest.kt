package io.github.khajavi.praytime.appfunctions

import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import com.google.common.truth.Truth.assertThat
import io.github.khajavi.praytime.data.PrayerSettingsController
import io.github.khajavi.praytime.data.settings.InMemorySettingsRepository
import io.github.khajavi.praytime.model.CalculationSettings
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class SettingsAppFunctionsTest {

    private lateinit var settingsRepo: InMemorySettingsRepository
    private lateinit var controller: PrayerSettingsController
    private lateinit var functions: SettingsAppFunctions
    private var mutationCount = 0
    private var lastRescheduleMidnight: Boolean? = null

    @Before
    fun setUp() {
        mutationCount = 0
        lastRescheduleMidnight = null
        settingsRepo = InMemorySettingsRepository()
        controller = PrayerSettingsController(
            settingsRepository = settingsRepo,
            timeZoneResolver = { _, _ -> "Asia/Baghdad" },
            onAfterMutation = { reschedule ->
                mutationCount++
                lastRescheduleMidnight = reschedule
            }
        )
        functions = SettingsAppFunctions(
            settingsRepository = settingsRepo,
            controller = controller,
            invalidArgError = { IllegalArgumentException(it) },
            notFoundError = { NoSuchElementException(it) }
        )
    }

    @Test
    fun `setCityLocation updates repository and triggers midnight reschedule`() = runTest {
        val res = functions.setCityLocation("Mashhad")
        assertThat(res.success).isTrue()
        assertThat(res.cityName).isEqualTo("مشهد")
        assertThat(settingsRepo.getLocation().cityName).isEqualTo("مشهد")
        assertThat(mutationCount).isEqualTo(1)
        assertThat(lastRescheduleMidnight).isTrue()
    }

    @Test(expected = NoSuchElementException::class)
    fun `setCityLocation rejects unknown city`() = runTest {
        functions.setCityLocation("Atlantis")
    }

    @Test
    fun `setCoordinatesLocation auto-resolves timezone when omitted`() = runTest {
        val res = functions.setCoordinatesLocation(
            latitude = 31.9957,
            longitude = 44.3144,
            cityName = "Najaf"
        )
        assertThat(res.timeZoneId).isEqualTo("Asia/Baghdad")
        assertThat(settingsRepo.getLocation().timeZoneId).isEqualTo("Asia/Baghdad")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `setCoordinatesLocation rejects invalid latitude`() = runTest {
        functions.setCoordinatesLocation(latitude = 120.0, longitude = 44.0)
    }

    @Test
    fun `updatePrayerKeySettings updates angle and custom label atomically`() = runTest {
        val res = functions.updatePrayerKeySettings(
            key = "fajr",
            angleDegrees = 18.0,
            customLabel = "سحر",
            visibleInWidget = true
        )
        assertThat(res.success).isTrue()
        assertThat(res.updatedKey).isEqualTo("fajr")
        assertThat(settingsRepo.getSettings().fajrAngle).isEqualTo(18.0)
        assertThat(settingsRepo.getSettings().customLabels["fajr"]).isEqualTo("سحر")
        assertThat("fajr" in settingsRepo.getSettings().widgetVisibleKeys).isTrue()
    }

    @Test(expected = IllegalArgumentException::class)
    fun `updatePrayerKeySettings rejects night bounds on non-night key`() = runTest {
        functions.updatePrayerKeySettings(key = "zohr", nightEndAngle = 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `updatePrayerKeySettings protects last remaining widget row`() = runTest {
        settingsRepo.updateSettings(
            settingsRepo.getSettings().copy(widgetVisibleKeys = setOf("maghreb"))
        )
        functions.updatePrayerKeySettings(key = "maghreb", visibleInWidget = false)
    }

    @Test
    fun `setWidgetRowsPreset applies DEFAULT COMPACT and ALL`() = runTest {
        functions.setWidgetRowsPreset("COMPACT")
        assertThat(settingsRepo.getSettings().widgetVisibleKeys).hasSize(4)

        functions.setWidgetRowsPreset("DEFAULT")
        assertThat(settingsRepo.getSettings().widgetVisibleKeys).isEqualTo(CalculationSettings.DEFAULT_WIDGET_KEYS)

        functions.setWidgetRowsPreset("ALL")
        assertThat(settingsRepo.getSettings().widgetVisibleKeys).hasSize(18)
    }

    @Test
    fun `resetSettings requires explicit confirmation and preserves location`() = runTest {
        functions.setCityLocation("Shiraz")
        functions.setIncludeSeconds(true)

        val unconfirmed = functions.resetSettings(confirm = false)
        assertThat(unconfirmed.success).isFalse()
        assertThat(settingsRepo.getLocation().cityName).isEqualTo("شیراز")
        assertThat(settingsRepo.getSettings().includeSeconds).isTrue()

        val confirmed = functions.resetSettings(confirm = true)
        assertThat(confirmed.success).isTrue()
        assertThat(settingsRepo.getLocation().cityName).isEqualTo("شیراز")
        assertThat(settingsRepo.getSettings().includeSeconds).isFalse()
    }
}
