package io.github.khajavi.praytime.widget

import io.github.khajavi.praytime.data.calendar.PersianDigits
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.PrayerRow

/**
 * Concise Persian labels and formatting helpers tailored for compact Glance widgets.
 */
object WidgetFormatting {

    fun shortLabel(
        key: String,
        fallback: String,
        customLabels: Map<String, String> = emptyMap()
    ): String = customLabels[key]?.takeIf { it.isNotBlank() }
        ?: CalculationSettings.DEFAULT_SHORT_LABELS[key]
        ?: fallback

    fun fullWidgetLabel(
        row: PrayerRow,
        customLabels: Map<String, String> = emptyMap()
    ): String = customLabels[row.key]?.takeIf { it.isNotBlank() }
        ?: when (row.key) {
            "esha" -> "پایان فضیلت مغرب / عشاء"
            "pmghrb" -> "پایان فضیلت مغرب مسافر"
            "doa" -> "انتهای زمان دعا"
            else -> row.label
        }

    /**
     * Wraps text with Unicode Right-to-Left Marks (RLM) so Persian labels that begin with
     * digits (e.g. "۲ قدم") or carry neutral symbols (e.g. "●") stay in proper RTL visual order
     * regardless of the launcher's base text direction.
     */
    fun rtlLabel(label: String, isNext: Boolean = false): String =
        if (isNext) "\u200F$label ●\u200F" else "\u200F$label\u200F"

    /**
     * Rounds remaining time to a concise minute-level Persian string so static widgets
     * do not appear frozen on a stale seconds counter between refreshes.
     */
    fun formatCoarseRemaining(remainingMillis: Long): String {
        val totalMinutes = ((remainingMillis + 30_000L) / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0 && minutes > 0 ->
                "${PersianDigits.toPersian(hours.toString())} ساعت و ${PersianDigits.toPersian(minutes.toString())} دقیقه"
            hours > 0 ->
                "${PersianDigits.toPersian(hours.toString())} ساعت"
            else ->
                "${PersianDigits.toPersian(minutes.toString())} دقیقه"
        }
    }

    /**
     * Conservatively estimates how many rows fit vertically in [WidgetLayoutFull] without scrolling.
     */
    fun estimateFullVisibleRows(availableHeightDp: Float, totalRows: Int): Int {
        val chromeHeightDp = 90f
        val rowHeightDp = when {
            totalRows <= 6 -> 52f
            totalRows <= 10 -> 44f
            else -> 38f
        }
        return ((availableHeightDp - chromeHeightDp) / rowHeightDp).toInt().coerceAtLeast(1)
    }

    /**
     * Computes the scroll position for a full list of [rows] so that when [rows] overflows
     * [maxVisibleRows], the viewport scrolls to the active prayer (when both active and next fit)
     * or directly to the next prayer while keeping every enabled row in the scrollable list.
     * Returns `0` when all rows fit or when no scrolling is needed.
     */
    fun upcomingScrollIndex(
        rows: List<PrayerRow>,
        nextPrayerKey: String,
        maxVisibleRows: Int
    ): Int {
        if (rows.isEmpty() || maxVisibleRows <= 0 || rows.size <= maxVisibleRows) {
            return 0
        }
        val activeIndex = rows.indexOfFirst { it.isActive }
        val nextIndex = rows.indexOfFirst { it.key == nextPrayerKey }
        return computeUpcomingStartIndex(
            totalCount = rows.size,
            activeIndex = activeIndex,
            nextIndex = nextIndex,
            maxVisibleCount = maxVisibleRows
        )
    }

    private fun computeUpcomingStartIndex(
        totalCount: Int,
        activeIndex: Int,
        nextIndex: Int,
        maxVisibleCount: Int
    ): Int {
        val desiredStart = when {
            maxVisibleCount >= 2 &&
                activeIndex >= 0 &&
                nextIndex >= activeIndex &&
                (nextIndex - activeIndex) < maxVisibleCount -> activeIndex
            nextIndex >= 0 -> nextIndex
            activeIndex >= 0 -> activeIndex
            else -> 0
        }
        val maxStart = (totalCount - maxVisibleCount).coerceAtLeast(0)
        return desiredStart.coerceIn(0, maxStart)
    }
}
