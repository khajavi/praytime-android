package io.github.khajavi.praytime.model

/**
 * State representing the upcoming prayer event and remaining countdown.
 *
 * @property activePrayer The prayer row currently in effect, or null if before the first event of the cycle.
 * @property nextPrayer The upcoming prayer row.
 * @property remainingMillis Milliseconds remaining until the next prayer event.
 * @property formattedCountdown Formatted countdown text (e.g. "۲ ساعت و ۱۵ دقیقه" or "۰۲:۱۵:۳۰").
 * @property progressRatio Fractional progress elapsed in the interval between active prayer and next prayer (0.0f to 1.0f).
 */
data class NextPrayerInfo(
    val activePrayer: PrayerRow?,
    val nextPrayer: PrayerRow,
    val remainingMillis: Long,
    val formattedCountdown: String,
    val progressRatio: Float
)
