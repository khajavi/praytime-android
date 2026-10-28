package ir.intime.praytime

import android.app.Application
import ir.intime.praytime.background.DailyMidnightWorker
import ir.intime.praytime.background.ExactAlarmScheduler
import ir.intime.praytime.data.DataStoreSettingsRepository
import ir.intime.praytime.data.repository.PrayerTimesRepositoryImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Main Application class for PrayTime.
 * Initializes daily background workers and schedules exact boundary alarms on startup.
 */
class PrayTimeApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()

        // 1. Enqueue midnight rollover background worker
        DailyMidnightWorker.enqueuePeriodicMidnightWork(this)

        // 2. Schedule upcoming exact prayer transition alarm
        applicationScope.launch {
            try {
                val repository = PrayerTimesRepositoryImpl()
                val settingsRepo = DataStoreSettingsRepository(this@PrayTimeApplication)
                val location = settingsRepo.getLocation()
                val settings = settingsRepo.getSettings()

                val nextInfo = repository.getNextPrayerInfo(location, settings)
                ExactAlarmScheduler.scheduleNextPrayerAlarm(
                    context = this@PrayTimeApplication,
                    triggerAtMillis = nextInfo.nextPrayer.timestamp
                )
            } catch (_: Exception) {
                // Safeguard against early initialization issues
            }
        }
    }
}
