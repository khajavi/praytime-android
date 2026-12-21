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
 *  - EVERY enabled prayer row stays in the scrollable list (nothing is trimmed or hidden),
 *  - Inline "روز قبل" / "روز بعد" rows and header ‹/› buttons switch the widget's displayed day
 *    and update the header title date, and
 *  - `RemoteViews.setScrollPosition` auto-scrolls today's upcoming prayer to the center.
 */
object FullWidgetRemoteViews {

    const val ACTION_REFRESH = "io.github.khajavi.praytime.widget.ACTION_REFRESH"
    const val ACTION_PREV_DAY = "io.github.khajavi.praytime.widget.ACTION_PREV_DAY"
    const val ACTION_NEXT_DAY = "io.github.khajavi.praytime.widget.ACTION_NEXT_DAY"
    const val ACTION_LIST_ITEM_CLICK = "io.github.khajavi.praytime.widget.ACTION_LIST_ITEM_CLICK"

    const val EXTRA_ROW_ACTION = "extra_row_action"
    const val ROW_ACTION_OPEN_APP = "open_app"
    const val ROW_ACTION_PREV_DAY = "prev_day"
    const val ROW_ACTION_NEXT_DAY = "next_day"

    private const val PREFS_NAME = "praytime_widget_state"
    private const val KEY_DAY_OFFSET_PREFIX = "day_offset_"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getDayOffset(context: Context, appWidgetId: Int): Int =
        prefs(context).getInt(KEY_DAY_OFFSET_PREFIX + appWidgetId, 0)

    fun setDayOffset(context: Context, appWidgetId: Int, offset: Int) {
        prefs(context).edit()
            .putInt(KEY_DAY_OFFSET_PREFIX + appWidgetId, offset.coerceIn(-3650, 3650))
            .apply()
    }

    fun shiftDayOffset(context: Context, appWidgetId: Int, delta: Int): Int {
        val next = (getDayOffset(context, appWidgetId) + delta).coerceIn(-3650, 3650)
        setDayOffset(context, appWidgetId, next)
        return next
    }

    fun clearWidgetState(context: Context, appWidgetIds: IntArray) {
        val editor = prefs(context).edit()
        appWidgetIds.forEach { editor.remove(KEY_DAY_OFFSET_PREFIX + it) }
        editor.apply()
    }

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
        val dayOffset = getDayOffset(context, appWidgetId)
        val targetDate = today.plusDays(dayOffset.toLong())
        val isToday = dayOffset == 0
        val nowMillis = System.currentTimeMillis()

        val rows = repository.getPrayerTimesForDate(
            date = targetDate,
            location = location,
            settings = widgetSettings,
            nowMillis = nowMillis
        )
        val nextPrayerKey = if (isToday) {
            repository.getNextPrayerInfo(
                location = location,
                settings = widgetSettings,
                nowMillis = nowMillis
            ).nextPrayer.key
        } else {
            null
        }

        val maxVisibleRows = WidgetFormatting.estimateFullVisibleRows(availableHeightDp, rows.size)
        val scrollIndex = if (isToday && nextPrayerKey != null) {
            WidgetFormatting.upcomingScrollIndex(
                rows = rows,
                nextPrayerKey = nextPrayerKey,
                maxVisibleRows = maxVisibleRows,
                leadingItems = 1,
                trailingItems = 1
            )
        } else {
            0
        }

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
            rows.size <= 6 -> 8f
            rows.size <= 10 -> 5f
            else -> 4f
        }

        val root = buildRootRemoteViews(
            context = context,
            appWidgetId = appWidgetId,
            targetDate = targetDate,
            isToday = isToday,
            location = location,
            rows = rows,
            nextPrayerKey = nextPrayerKey,
            customLabels = savedSettings.customLabels,
            labelSp = labelSp,
            timeSp = timeSp,
            rowVerticalPaddingDp = rowVerticalPaddingDp,
            scrollIndex = scrollIndex
        )

        appWidgetManager.updateAppWidget(appWidgetId, root)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun buildRootRemoteViews(
        context: Context,
        appWidgetId: Int,
        targetDate: LocalDate,
        isToday: Boolean,
        location: GeoLocation,
        rows: List<PrayerRow>,
        nextPrayerKey: String?,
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
        val dateHeader = PersianCalendarHelper.formatFullDate(targetDate)
        root.setTextViewText(R.id.widget_header_title, "\u200F$dateHeader · ${location.cityName}\u200F")
        root.setTextColor(
            R.id.widget_header_title,
            if (isToday) 0xFF53DBC9.toInt() else 0xFFFFBA38.toInt()
        )
        root.setTextViewText(
            R.id.widget_footer_hint,
            if (isToday) "مشاهده همه اوقات در برنامه ←" else "بازگشت به امروز: ↻ · مشاهده در برنامه ←"
        )

        // Launch main app when tapping container or footer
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
        }

        // Header buttons: refresh (resets to today), prev day, next day
        root.setOnClickPendingIntent(
            R.id.widget_refresh_button,
            broadcastPendingIntent(context, appWidgetId, ACTION_REFRESH, requestSalt = 1)
        )
        root.setOnClickPendingIntent(
            R.id.widget_prev_day_button,
            broadcastPendingIntent(context, appWidgetId, ACTION_PREV_DAY, requestSalt = 2)
        )
        root.setOnClickPendingIntent(
            R.id.widget_next_day_button,
            broadcastPendingIntent(context, appWidgetId, ACTION_NEXT_DAY, requestSalt = 3)
        )

        // Explicit mutable broadcast template so inline prev/next/open fill-in extras work on API 31+
        val itemTemplateIntent = Intent(context, PrayTimeWidgetReceiver::class.java).apply {
            action = ACTION_LIST_ITEM_CLICK
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val itemTemplatePendingIntent = PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + 4,
            itemTemplateIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        root.setPendingIntentTemplate(R.id.widget_prayer_list, itemTemplatePendingIntent)

        val itemsBuilder = RemoteViews.RemoteCollectionItems.Builder()
            .setHasStableIds(true)
            .setViewTypeCount(2)

        // Top inline row: Previous Day
        val prevDateLabel = PersianCalendarHelper.formatFullDate(targetDate.minusDays(1))
        val prevRow = RemoteViews(context.packageName, R.layout.widget_nav_row).apply {
            setTextViewText(R.id.widget_nav_row_text, "\u200F↑ روز قبل · $prevDateLabel\u200F")
            setOnClickFillInIntent(
                R.id.widget_nav_row_root,
                Intent().putExtra(EXTRA_ROW_ACTION, ROW_ACTION_PREV_DAY)
            )
        }
        itemsBuilder.addItem(0L, prevRow)

        // All enabled prayer rows for targetDate
        rows.forEachIndexed { index, row ->
            val isActive = isToday && row.isActive
            val isNext = isToday && row.key == nextPrayerKey
            val isPassed = isToday && row.isPassed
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
                isPassed -> 0xFF66736F.toInt()
                else -> 0xFFDEE4E1.toInt()
            }
            val labelColor = when {
                isActive -> 0xFF73F8E5.toInt()
                isNext -> 0xFFFFBA38.toInt()
                isPassed -> 0xFF66736F.toInt()
                else -> 0xFFDEE4E1.toInt()
            }

            itemView.setTextViewText(R.id.widget_prayer_time, styledText(row.timeFormatted, isActive || isNext))
            itemView.setTextColor(R.id.widget_prayer_time, timeColor)
            itemView.setTextViewTextSize(R.id.widget_prayer_time, TypedValue.COMPLEX_UNIT_SP, timeSp)

            itemView.setTextViewText(R.id.widget_prayer_label, styledText(label, isActive || isNext))
            itemView.setTextColor(R.id.widget_prayer_label, labelColor)
            itemView.setTextViewTextSize(R.id.widget_prayer_label, TypedValue.COMPLEX_UNIT_SP, labelSp)

            itemView.setOnClickFillInIntent(
                R.id.widget_prayer_row_root,
                Intent().putExtra(EXTRA_ROW_ACTION, ROW_ACTION_OPEN_APP)
            )
            itemsBuilder.addItem((index + 1).toLong(), itemView)
        }

        // Bottom inline row: Next Day
        val nextDateLabel = PersianCalendarHelper.formatFullDate(targetDate.plusDays(1))
        val nextRow = RemoteViews(context.packageName, R.layout.widget_nav_row).apply {
            setTextViewText(R.id.widget_nav_row_text, "\u200F↓ روز بعد · $nextDateLabel\u200F")
            setOnClickFillInIntent(
                R.id.widget_nav_row_root,
                Intent().putExtra(EXTRA_ROW_ACTION, ROW_ACTION_NEXT_DAY)
            )
        }
        itemsBuilder.addItem((rows.size + 1).toLong(), nextRow)

        root.setRemoteAdapter(R.id.widget_prayer_list, itemsBuilder.build())
        root.setScrollPosition(R.id.widget_prayer_list, scrollIndex)
        return root
    }

    private fun broadcastPendingIntent(
        context: Context,
        appWidgetId: Int,
        action: String,
        requestSalt: Int
    ): PendingIntent {
        val intent = Intent(context, PrayTimeWidgetReceiver::class.java).apply {
            this.action = action
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        return PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + requestSalt,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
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
