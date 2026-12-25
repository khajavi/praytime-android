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
        val chromeHeightDp = 76f
        val rowHeightDp = when {
            totalRows <= 6 -> 44f
            totalRows <= 10 -> 36f
            else -> 32f
        }
        return ((availableHeightDp - chromeHeightDp) / rowHeightDp).toInt().coerceAtLeast(1)
    }

    /**
     * Computes the `RemoteViews.setScrollPosition` target index so the upcoming [nextPrayerKey]
     * lands near the vertical **center** of a [maxVisibleRows]-row `ListView` while keeping every
     * enabled row in the scrollable list.
     *
     * Note: Android's `AbsListView.smoothScrollToPosition(pos)` (invoked by `setScrollPosition`)
     * scrolls down until `pos` is visible at the **bottom** edge of the viewport, so we target
     * `nextIndex + ((maxVisibleRows - 1) / 2)` (clamped to the last row) to center it without
     * overshooting. Returns `0` when all rows fit or no scrolling is needed.
     */
    fun upcomingScrollIndex(
        rows: List<PrayerRow>,
        nextPrayerKey: String,
        maxVisibleRows: Int
    ): Int {
        if (rows.isEmpty() || maxVisibleRows <= 0 || rows.size <= maxVisibleRows) {
            return 0
        }
        val nextIndex = rows.indexOfFirst { it.key == nextPrayerKey }
            .takeIf { it >= 0 }
            ?: rows.indexOfFirst { it.isActive }.takeIf { it >= 0 }
            ?: return 0

        val bottomOffset = ((maxVisibleRows - 1) / 2).coerceAtLeast(0)
        val targetBottom = (nextIndex + bottomOffset).coerceIn(0, rows.lastIndex)
        return if (targetBottom < maxVisibleRows) 0 else targetBottom
    }

    /**
     * Selects a contiguous horizontal window of at most [maxItems] rows centered on [nextPrayerKey]
     * for compact short-height widget banners so tiles stay large, legible, and unclipped.
     */
    fun compactRowWindow(
        rows: List<PrayerRow>,
        nextPrayerKey: String,
        maxItems: Int = 4
    ): List<PrayerRow> {
        if (rows.isEmpty() || maxItems <= 0 || rows.size <= maxItems) {
            return rows
        }
        val nextIndex = rows.indexOfFirst { it.key == nextPrayerKey }
            .takeIf { it >= 0 }
            ?: rows.indexOfFirst { it.isActive }.takeIf { it >= 0 }
            ?: 0
        val desiredStart = nextIndex - (maxItems / 2)
        val maxStart = (rows.size - maxItems).coerceAtLeast(0)
        val start = desiredStart.coerceIn(0, maxStart)
        return rows.subList(start, start + maxItems)
    }
}
