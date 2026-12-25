package io.github.khajavi.praytime.widget

import android.content.Context
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.fillMaxSize
import io.github.khajavi.praytime.data.repository.PrayerTimesRepositoryImpl
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import java.time.LocalDate
import java.time.ZoneId

/**
 * Main Jetpack Glance App Widget for PrayTime.
 * Displays the user-selected [CalculationSettings.widgetVisibleKeys] with adaptive
 * typography that scales larger when fewer rows are chosen.
 */
class PrayTimeWidget : GlanceAppWidget() {

    companion object {
        val MINIMAL_SIZE = DpSize(180.dp, 40.dp)
        val STANDARD_SIZE = DpSize(250.dp, 100.dp)
        val FULL_SIZE = DpSize(250.dp, 200.dp)
    }

    // Use Exact so LocalSize.current.height reflects the real launcher widget height
    // (Responsive would cap it at 200.dp and prematurely trim rows on taller widgets).
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = PrayerTimesRepositoryImpl()
        val dataProvider = context.applicationContext as? WidgetDataProvider
        val location = dataProvider?.getLocation() ?: GeoLocation.TEHRAN
        val savedSettings = dataProvider?.getSettings() ?: CalculationSettings()
        val widgetKeys = savedSettings.widgetVisibleKeys.ifEmpty { CalculationSettings.DEFAULT_WIDGET_KEYS }

        // Always render HH:mm on widgets to keep typography clean and prevent wrapping.
        val widgetSettings = savedSettings.copy(
            visibleKeys = widgetKeys,
            includeSeconds = false
        )

        val zoneId = runCatching { ZoneId.of(location.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        val today = LocalDate.now(zoneId)
        val nowMillis = System.currentTimeMillis()

        val widgetRows = repository.getPrayerTimesForDate(
            date = today,
            location = location,
            settings = widgetSettings,
            nowMillis = nowMillis
        )
        val nextInfo = repository.getNextPrayerInfo(
            location = location,
            settings = widgetSettings,
            nowMillis = nowMillis
        )

        provideContent {
            val currentContext = LocalContext.current
            val size = LocalSize.current

            when {
                size.height < 120.dp -> {
                    WidgetLayoutMinimal(
                        context = currentContext,
                        location = location,
                        nextInfo = nextInfo,
                        customLabels = savedSettings.customLabels,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }
                size.height < 170.dp -> {
                    WidgetLayoutStandard(
                        context = currentContext,
                        location = location,
                        nextInfo = nextInfo,
                        rows = widgetRows,
                        customLabels = savedSettings.customLabels,
                        availableHeightDp = size.height.value,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }
                else -> {
                    WidgetLayoutFull(
                        context = currentContext,
                        date = today,
                        location = location,
                        nextInfo = nextInfo,
                        rows = widgetRows,
                        customLabels = savedSettings.customLabels,
                        availableHeightDp = size.height.value,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
