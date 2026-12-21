package io.github.khajavi.praytime.background

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.khajavi.praytime.data.DataStoreSettingsRepository
import io.github.khajavi.praytime.data.repository.PrayerTimesRepositoryImpl
import io.github.khajavi.praytime.widget.FullWidgetRemoteViews
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker executing at midnight rollover to precompute a 48-hour prayer window
 * and update home screen widgets.
 */
class DailyMidnightWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = PrayerTimesRepositoryImpl()
        val settingsRepo = DataStoreSettingsRepository(applicationContext)

        val location = settingsRepo.getLocation()
        val settings = settingsRepo.getSettings()
        val zoneId = ZoneId.of(location.timeZoneId)
        val today = LocalDate.now(zoneId)
        val tomorrow = today.plusDays(1)
        val nowMillis = System.currentTimeMillis()

        // 1. Precompute today & tomorrow prayer times into memory cache
        repository.getPrayerTimesForDate(today, location, settings, nowMillis)
        repository.getPrayerTimesForDate(tomorrow, location, settings, nowMillis)

        // 2. Trigger Glance widgets update
        FullWidgetRemoteViews.updateAll(applicationContext)

        // 3. Schedule next exact prayer boundary
        val nextInfo = repository.getNextPrayerInfo(location, settings, nowMillis)
        ExactAlarmScheduler.scheduleNextPrayerAlarm(
            context = applicationContext,
            triggerAtMillis = nextInfo.nextPrayer.timestamp
        )

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "PrayTimeDailyMidnightWorker"

        /**
         * Schedules a periodic work request aligned with midnight rollover (00:00:05 local time).
         */
        fun enqueuePeriodicMidnightWork(
            context: Context,
            zoneId: ZoneId = ZoneId.systemDefault()
        ) {
            val now = ZonedDateTime.now(zoneId)
            var nextMidnight = now.toLocalDate().plusDays(1).atTime(LocalTime.of(0, 0, 5)).atZone(zoneId)
            if (now.isAfter(nextMidnight)) {
                nextMidnight = nextMidnight.plusDays(1)
            }

            val initialDelayMillis = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(0)

            val workRequest = PeriodicWorkRequestBuilder<DailyMidnightWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
                .setConstraints(Constraints.NONE)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
        }
    }
}
