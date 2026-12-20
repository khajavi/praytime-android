package io.github.khajavi.praytime.model

/**
 * Data class representing one prayer row in the 18-row Iranian standard.
 *
 * @property key Unique row identifier (e.g. "imsak", "fajr", "zohr").
 * @property label Persian display label (e.g. "اذان صبح").
 * @property paramDisplay Formatted calculation parameter (e.g. "\u200F۱۹٫۵°", "۲/۷", or null).
 * @property timestamp Epoch timestamp in milliseconds.
 * @property timeFormatted Wall-clock formatted time string (e.g. "۰۴:۴۸:۰۳" or "۰۴:۴۸").
 * @property category Jurisprudential period category ([PrayerCategory]).
 * @property isPrimary Whether this is one of the primary canonical prayers.
 * @property isPassed Whether this prayer event is in the past relative to the evaluation instant.
 * @property isActive Whether this prayer represents the current active period.
 */
data class PrayerRow(
    val key: String,
    val label: String,
    val paramDisplay: String? = null,
    val timestamp: Long,
    val timeFormatted: String,
    val category: PrayerCategory,
    val isPrimary: Boolean = false,
    val isPassed: Boolean = false,
    val isActive: Boolean = false
) {
    companion object {
        /**
         * The standard primary canonical events displayed prominently on widgets and headers.
         */
        val PRIMARY_KEYS: Set<String> = setOf(
            "fajr", "sunrise", "zohr", "sunset", "maghreb", "nimshab"
        )

        /**
         * Resolves the [PrayerCategory] for an astronomical row key.
         */
        fun categoryForKey(key: String): PrayerCategory = when (key) {
            "imsak", "fajr", "sobh", "pfsbh", "sunrise" -> PrayerCategory.DAWN
            "zohr", "asr27", "asr47", "asr67", "asr1", "asr2" -> PrayerCategory.NOON
            "sunset", "maghreb", "esha" -> PrayerCategory.DUSK
            "pmghrb", "pfesha", "nimshab", "doa" -> PrayerCategory.NIGHT
            else -> PrayerCategory.DAWN
        }

        /**
         * Indicates whether the given key is considered a primary canonical prayer event.
         */
        fun isPrimaryKey(key: String): Boolean = key in PRIMARY_KEYS
    }
}
