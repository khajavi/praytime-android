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
}
