package io.github.khajavi.praytime.background

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import io.github.khajavi.praytime.data.DataStoreSettingsRepository
import io.github.khajavi.praytime.data.repository.PrayerTimesRepositoryImpl
import io.github.khajavi.praytime.widget.FullWidgetRemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * BroadcastReceiver invoked at exact prayer transition moments to advance
 * the active prayer highlight on Glance widgets and schedule the next transition.
 */
class PrayerBoundaryReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        scope.launch {
            try {
                // 1. Refresh all Glance widgets immediately to reflect the new active prayer
                FullWidgetRemoteViews.updateAll(context)

                // 2. Compute the subsequent prayer boundary and schedule the alarm
                val repository = PrayerTimesRepositoryImpl()
                val settingsRepo = DataStoreSettingsRepository(context.applicationContext)
                val location = settingsRepo.getLocation()
                val settings = settingsRepo.getSettings()

                val nowMillis = System.currentTimeMillis()
                val nextInfo = repository.getNextPrayerInfo(
                    location = location,
                    settings = settings,
                    nowMillis = nowMillis
                )

                ExactAlarmScheduler.scheduleNextPrayerAlarm(
                    context = context,
                    triggerAtMillis = nextInfo.nextPrayer.timestamp
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
