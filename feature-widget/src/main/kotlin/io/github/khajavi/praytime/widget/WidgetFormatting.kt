package io.github.khajavi.praytime.widget

import io.github.khajavi.praytime.data.calendar.PersianDigits
import io.github.khajavi.praytime.model.PrayerRow

/**
 * Concise Persian labels and formatting helpers tailored for compact Glance widgets.
 */
object WidgetFormatting {

    fun shortLabel(key: String, fallback: String): String = when (key) {
        "imsak" -> "امساک"
        "fajr" -> "صبح"
        "sobh" -> "نماز صبح"
        "pfsbh" -> "پ.ف صبح"
        "sunrise" -> "طلوع"
        "zohr" -> "ظهر"
        "asr27" -> "۲ قدم"
        "asr47" -> "۴ قدم"
        "asr67" -> "۶ قدم"
        "asr1" -> "مثل"
        "asr2" -> "مثلین"
        "sunset" -> "غروب"
        "maghreb" -> "مغرب"
        "esha" -> "عشاء"
        "pmghrb" -> "پ.ف مسافر"
        "pfesha" -> "پ.ف عشاء"
        "nimshab" -> "نیمه‌شب"
        "doa" -> "دعا"
        else -> fallback
    }

    fun fullWidgetLabel(row: PrayerRow): String = when (row.key) {
        "esha" -> "پایان فضیلت مغرب / عشاء"
        "pmghrb" -> "پایان فضیلت مغرب مسافر"
        "doa" -> "انتهای زمان دعا"
        else -> row.label
    }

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
