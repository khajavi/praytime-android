package ir.intime.praytime.widget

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
import ir.intime.praytime.data.repository.PrayerTimesRepositoryImpl
import ir.intime.praytime.model.CalculationSettings
import ir.intime.praytime.model.GeoLocation
import java.time.LocalDate
import java.time.ZoneId

/**
 * Main Jetpack Glance App Widget for PrayTime.
 * Adapts reactively across 3 size classes:
 * 1. Minimal 4x1 Banner
 * 2. Standard 4x2 Card
 * 3. Full 4x4 Comprehensive Table
 */
class PrayTimeWidget : GlanceAppWidget() {

    companion object {
        val MINIMAL_SIZE = DpSize(180.dp, 40.dp)
        val STANDARD_SIZE = DpSize(250.dp, 100.dp)
        val FULL_SIZE = DpSize(250.dp, 200.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(MINIMAL_SIZE, STANDARD_SIZE, FULL_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = PrayerTimesRepositoryImpl()
        val dataProvider = context.applicationContext as? WidgetDataProvider
        val location = dataProvider?.getLocation() ?: GeoLocation.TEHRAN
        val settings = dataProvider?.getSettings() ?: CalculationSettings()
        val zoneId = runCatching { ZoneId.of(location.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        val today = LocalDate.now(zoneId)
        val nowMillis = System.currentTimeMillis()

        val allRows = repository.getPrayerTimesForDate(
            date = today,
            location = location,
            settings = settings,
            nowMillis = nowMillis
        )
        val nextInfo = repository.getNextPrayerInfo(
            location = location,
            settings = settings,
            nowMillis = nowMillis
        )
        val primaryPrayers = allRows.filter { it.isPrimary }

        provideContent {
            val currentContext = LocalContext.current
            val size = LocalSize.current

            when {
                size.height < 85.dp -> {
                    WidgetLayoutMinimal(
                        context = currentContext,
                        nextInfo = nextInfo,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }
                size.height < 170.dp -> {
                    WidgetLayoutStandard(
                        context = currentContext,
                        nextInfo = nextInfo,
                        primaryPrayers = primaryPrayers,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }
                else -> {
                    WidgetLayoutFull(
                        context = currentContext,
                        date = today,
                        location = location,
                        nextInfo = nextInfo,
                        allRows = allRows,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
