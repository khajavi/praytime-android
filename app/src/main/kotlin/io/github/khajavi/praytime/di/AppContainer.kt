package io.github.khajavi.praytime.di

import android.content.Context
import androidx.glance.appwidget.updateAll
import io.github.khajavi.praytime.appfunctions.PrayerTimesAppFunctions
import io.github.khajavi.praytime.appfunctions.SettingsAppFunctions
import io.github.khajavi.praytime.background.DailyMidnightWorker
import io.github.khajavi.praytime.background.ExactAlarmScheduler
import io.github.khajavi.praytime.data.DataStoreSettingsRepository
import io.github.khajavi.praytime.data.PrayerSettingsController
import io.github.khajavi.praytime.data.repository.PrayerTimesRepositoryImpl
import io.github.khajavi.praytime.widget.FullWidgetRemoteViews
import java.time.ZoneId

/**
 * Lightweight manual dependency-injection container owned by [io.github.khajavi.praytime.PrayTimeApplication].
 * Shares a single source of truth across Compose UI, Glance widgets, background workers, and AppFunctions.
 */
class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext

    val settingsRepository: DataStoreSettingsRepository by lazy {
        DataStoreSettingsRepository(appContext)
    }

    val prayerTimesRepository: PrayerTimesRepositoryImpl by lazy {
        PrayerTimesRepositoryImpl()
    }

    val settingsController: PrayerSettingsController by lazy {
        PrayerSettingsController(
            settingsRepository = settingsRepository,
            onAfterMutation = { rescheduleMidnight ->
                notifyWidgetAndScheduler(rescheduleMidnight)
            }
        )
    }

    val prayerTimesAppFunctions: PrayerTimesAppFunctions by lazy {
        PrayerTimesAppFunctions(
            prayerTimesRepository = prayerTimesRepository,
            settingsRepository = settingsRepository
        )
    }

    val settingsAppFunctions: SettingsAppFunctions by lazy {
        SettingsAppFunctions(
            settingsRepository = settingsRepository,
            controller = settingsController
        )
    }

    suspend fun notifyWidgetAndScheduler(rescheduleMidnight: Boolean) {
        val location = settingsRepository.getLocation()
        val settings = settingsRepository.getSettings()
        if (rescheduleMidnight) {
            val zoneId = runCatching { ZoneId.of(location.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
            DailyMidnightWorker.enqueuePeriodicMidnightWork(appContext, zoneId)
        }
        val nextInfo = prayerTimesRepository.getNextPrayerInfo(location, settings)
        ExactAlarmScheduler.scheduleNextPrayerAlarm(
            context = appContext,
            triggerAtMillis = nextInfo.nextPrayer.timestamp
        )
        FullWidgetRemoteViews.updateAll(appContext)
    }
}
