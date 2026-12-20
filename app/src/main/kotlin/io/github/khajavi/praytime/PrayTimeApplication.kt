package io.github.khajavi.praytime

import android.app.Application
import io.github.khajavi.praytime.background.DailyMidnightWorker
import io.github.khajavi.praytime.background.ExactAlarmScheduler
import io.github.khajavi.praytime.data.DataStoreSettingsRepository
import io.github.khajavi.praytime.data.repository.PrayerTimesRepositoryImpl
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import io.github.khajavi.praytime.widget.WidgetDataProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.ZoneId

/**
 * Main Application class for PrayTime.
 * Initializes daily background workers, schedules exact boundary alarms on startup,
 * and exposes persisted settings to Glance widgets via [WidgetDataProvider].
 */
class PrayTimeApplication : Application(), WidgetDataProvider {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val settingsRepository by lazy { DataStoreSettingsRepository(this) }

    override suspend fun getLocation(): GeoLocation = settingsRepository.getLocation()

    override suspend fun getSettings(): CalculationSettings = settingsRepository.getSettings()

    override fun onCreate() {
        super.onCreate()

        // Load saved location & settings to schedule midnight worker and exact boundary alarm
        applicationScope.launch {
            try {
                val repository = PrayerTimesRepositoryImpl()
                val location = settingsRepository.getLocation()
                val settings = settingsRepository.getSettings()
                val zoneId = runCatching { ZoneId.of(location.timeZoneId) }.getOrDefault(ZoneId.systemDefault())

                // 1. Enqueue midnight rollover background worker for the saved location timezone
                DailyMidnightWorker.enqueuePeriodicMidnightWork(this@PrayTimeApplication, zoneId)

                // 2. Schedule upcoming exact prayer transition alarm
                val nextInfo = repository.getNextPrayerInfo(location, settings)
                ExactAlarmScheduler.scheduleNextPrayerAlarm(
                    context = this@PrayTimeApplication,
                    triggerAtMillis = nextInfo.nextPrayer.timestamp
                )
            } catch (_: Exception) {
                DailyMidnightWorker.enqueuePeriodicMidnightWork(this@PrayTimeApplication)
            }
        }
    }
}
