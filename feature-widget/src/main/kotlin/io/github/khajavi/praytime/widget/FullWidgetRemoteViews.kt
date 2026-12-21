package io.github.khajavi.praytime.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import androidx.glance.appwidget.GlanceAppWidgetManager
import io.github.khajavi.praytime.data.calendar.PersianCalendarHelper
import io.github.khajavi.praytime.data.repository.PrayerTimesRepositoryImpl
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import io.github.khajavi.praytime.model.PrayerRow
import java.time.LocalDate
import java.time.ZoneId

/**
 * Renders the full-size (>= 170dp) widget directly with a root-level [android.widget.ListView]
 * on Android 12+ (API 31+) so that:
 *  - EVERY enabled prayer row stays in the scrollable list (nothing is trimmed or hidden), AND
 *  - `RemoteViews.setScrollPosition` can auto-scroll directly to the active/next prayer
 *    (which Android forbids on nested `AndroidRemoteViews` inside Glance).
 */
object FullWidgetRemoteViews {

    const val ACTION_REFRESH = "io.github.khajavi.praytime.widget.ACTION_REFRESH"

    fun currentHeightDp(context: Context, options: Bundle?): Int {
        if (options == null) return 0
        val isLandscape =
            context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val primary = if (isLandscape) {
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        } else {
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        }
        if (primary > 0) return primary
        return options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
    }

    fun shouldUseNativeFullList(context: Context, options: Bundle?): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && currentHeightDp(context, options) >= 170

    suspend fun updateIfFull(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        optionsOverride: Bundle? = null
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val options = optionsOverride ?: appWidgetManager.getAppWidgetOptions(appWidgetId)
        if (!shouldUseNativeFullList(context, options)) return false

        val heightDp = currentHeightDp(context, options).toFloat()
        updateFullWidget(context, appWidgetManager, appWidgetId, heightDp)
        return true
    }

    suspend fun updateAll(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, PrayTimeWidgetReceiver::class.java)
        val ids = appWidgetManager.getAppWidgetIds(component)
        if (ids.isEmpty()) return

        val glanceManager = GlanceAppWidgetManager(context)
        val widget = PrayTimeWidget()

        ids.forEach { appWidgetId ->
            val handledNatively = updateIfFull(context, appWidgetManager, appWidgetId)
            if (!handledNatively) {
                runCatching {
                    val glanceId = glanceManager.getGlanceIdBy(appWidgetId)
                    widget.update(context, glanceId)
                }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private suspend fun updateFullWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        availableHeightDp: Float
    ) {
        val repository = PrayerTimesRepositoryImpl()
        val dataProvider = context.applicationContext as? WidgetDataProvider
        val location = dataProvider?.getLocation() ?: GeoLocation.TEHRAN
        val savedSettings = dataProvider?.getSettings() ?: CalculationSettings()
        val widgetKeys = savedSettings.widgetVisibleKeys.ifEmpty { CalculationSettings.DEFAULT_WIDGET_KEYS }
        val widgetSettings = savedSettings.copy(
            visibleKeys = widgetKeys,
            includeSeconds = false
        )

        val zoneId = runCatching { ZoneId.of(location.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        val today = LocalDate.now(zoneId)
        val nowMillis = System.currentTimeMillis()

        val rows = repository.getPrayerTimesForDate(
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

        val maxVisibleRows = WidgetFormatting.estimateFullVisibleRows(availableHeightDp, rows.size)
        val scrollIndex = WidgetFormatting.upcomingScrollIndex(
            rows = rows,
            nextPrayerKey = nextInfo.nextPrayer.key,
            maxVisibleRows = maxVisibleRows
        )

        val labelSp = when {
            rows.size <= 6 -> 16f
            rows.size <= 10 -> 14f
            else -> 13f
        }
        val timeSp = when {
            rows.size <= 6 -> 18f
            rows.size <= 10 -> 16f
            else -> 14f
        }
        val rowVerticalPaddingDp = when {
            rows.size <= 6 -> 9f
            rows.size <= 10 -> 6f
            else -> 4f
        }

        val root = buildRootRemoteViews(
            context = context,
            appWidgetId = appWidgetId,
            date = today,
            location = location,
            rows = rows,
            nextPrayerKey = nextInfo.nextPrayer.key,
            customLabels = savedSettings.customLabels,
            labelSp = labelSp,
            timeSp = timeSp,
            rowVerticalPaddingDp = rowVerticalPaddingDp,
            scrollIndex = scrollIndex
        )

        appWidgetManager.updateAppWidget(appWidgetId, root)

        if (scrollIndex > 0) {
            val scrollOnly = RemoteViews(context.packageName, R.layout.widget_full_root)
            scrollOnly.setScrollPosition(R.id.widget_prayer_list, scrollIndex)
            appWidgetManager.partiallyUpdateAppWidget(appWidgetId, scrollOnly)
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun buildRootRemoteViews(
        context: Context,
        appWidgetId: Int,
        date: LocalDate,
        location: GeoLocation,
        rows: List<PrayerRow>,
        nextPrayerKey: String,
        customLabels: Map<String, String>,
        labelSp: Float,
        timeSp: Float,
        rowVerticalPaddingDp: Float,
        scrollIndex: Int
    ): RemoteViews {
        val density = context.resources.displayMetrics.density
        val horizPadPx = (10f * density).toInt()
        val vertPadPx = (rowVerticalPaddingDp * density).toInt()

        val root = RemoteViews(context.packageName, R.layout.widget_full_root)
        val dateHeader = PersianCalendarHelper.formatFullDate(date)
        root.setTextViewText(R.id.widget_header_title, "\u200F$dateHeader · ${location.cityName}\u200F")

        // Launch main app when tapping container, footer, or any list row
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        if (launchIntent != null) {
            val launchPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            root.setOnClickPendingIntent(R.id.widget_full_root, launchPendingIntent)
            root.setOnClickPendingIntent(R.id.widget_footer_hint, launchPendingIntent)
            root.setPendingIntentTemplate(R.id.widget_prayer_list, launchPendingIntent)
        }

        // Refresh button broadcast
        val refreshIntent = Intent(context, PrayTimeWidgetReceiver::class.java).apply {
            action = ACTION_REFRESH
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context,
            appWidgetId,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        root.setOnClickPendingIntent(R.id.widget_refresh_button, refreshPendingIntent)

        val itemsBuilder = RemoteViews.RemoteCollectionItems.Builder()
            .setHasStableIds(true)
            .setViewTypeCount(1)

        rows.forEachIndexed { index, row ->
            val isActive = row.isActive
            val isNext = row.key == nextPrayerKey
            val label = WidgetFormatting.rtlLabel(
                WidgetFormatting.fullWidgetLabel(row, customLabels),
                isNext = isNext
            )
            val itemView = RemoteViews(context.packageName, R.layout.widget_prayer_row)
            val bgRes = when {
                isActive -> R.drawable.widget_row_bg_active
                isNext -> R.drawable.widget_row_bg_next
                else -> 0
            }
            itemView.setInt(R.id.widget_prayer_row_root, "setBackgroundResource", bgRes)
            itemView.setViewPadding(
                R.id.widget_prayer_row_root,
                horizPadPx,
                vertPadPx,
                horizPadPx,
                vertPadPx
            )

            val timeColor = when {
                isActive || isNext -> 0xFFFFFFFF.toInt()
                row.isPassed -> 0xFF66736F.toInt()
                else -> 0xFFDEE4E1.toInt()
            }
            val labelColor = when {
                isActive -> 0xFF73F8E5.toInt()
                isNext -> 0xFFFFBA38.toInt()
                row.isPassed -> 0xFF66736F.toInt()
                else -> 0xFFDEE4E1.toInt()
            }

            itemView.setTextViewText(R.id.widget_prayer_time, styledText(row.timeFormatted, isActive || isNext))
            itemView.setTextColor(R.id.widget_prayer_time, timeColor)
            itemView.setTextViewTextSize(R.id.widget_prayer_time, TypedValue.COMPLEX_UNIT_SP, timeSp)

            itemView.setTextViewText(R.id.widget_prayer_label, styledText(label, isActive || isNext))
            itemView.setTextColor(R.id.widget_prayer_label, labelColor)
            itemView.setTextViewTextSize(R.id.widget_prayer_label, TypedValue.COMPLEX_UNIT_SP, labelSp)

            itemView.setOnClickFillInIntent(R.id.widget_prayer_row_root, Intent())
            itemsBuilder.addItem(index.toLong(), itemView)
        }

        root.setRemoteAdapter(R.id.widget_prayer_list, itemsBuilder.build())
        if (scrollIndex > 0) {
            root.setScrollPosition(R.id.widget_prayer_list, scrollIndex)
        }
        return root
    }

    private fun styledText(text: String, bold: Boolean): CharSequence =
        SpannableString(text).apply {
            setSpan(
                StyleSpan(if (bold) Typeface.BOLD else Typeface.NORMAL),
                0,
                length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
}
