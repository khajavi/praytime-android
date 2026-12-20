package io.github.khajavi.praytime.data.calendar

import java.util.Locale

/**
 * Utility for formatting durations and countdowns into human-readable Persian strings
 * and digital clock displays with Persian numerals.
 */
object TimeFormatter {

    /**
     * Formats a remaining duration in milliseconds into natural Persian text.
     * Examples:
     * - `۲ ساعت و ۱۵ دقیقه` (when hours > 0)
     * - `۴۵ دقیقه` (when minutes > 0 and seconds == 0, or includeSeconds is false)
     * - `۴۲ دقیقه و ۱۵ ثانیه` (when hours == 0 and seconds > 0)
     * - `۳۰ ثانیه` (when minutes == 0 and seconds > 0)
     *
     * @param remainingMillis Duration in milliseconds (non-negative).
     * @param includeSecondsInMinutes Whether to append seconds when remaining time is less than 1 hour.
     */
    fun formatRemainingText(
        remainingMillis: Long,
        includeSecondsInMinutes: Boolean = true
    ): String {
        val totalSeconds = (remainingMillis.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L

        return when {
            hours > 0L -> {
                val hStr = PersianDigits.toPersian(hours)
                if (minutes > 0L) {
                    val mStr = PersianDigits.toPersian(minutes)
                    "$hStr ساعت و $mStr دقیقه"
                } else {
                    "$hStr ساعت"
                }
            }
            minutes > 0L -> {
                val mStr = PersianDigits.toPersian(minutes)
                if (includeSecondsInMinutes && seconds > 0L) {
                    val sStr = PersianDigits.toPersian(seconds)
                    "$mStr دقیقه و $sStr ثانیه"
                } else {
                    "$mStr دقیقه"
                }
            }
            seconds > 0L -> {
                val sStr = PersianDigits.toPersian(seconds)
                "$sStr ثانیه"
            }
            else -> {
                "۰ ثانیه"
            }
        }
    }

    /**
     * Formats a remaining duration into digital countdown format (e.g. "۰۲:۱۵:۳۰").
     *
     * @param remainingMillis Duration in milliseconds (non-negative).
     * @param alwaysIncludeHours When true, formats as `HH:mm:ss`. When false and hours == 0, formats as `mm:ss`.
     */
    fun formatDigitalCountdown(
        remainingMillis: Long,
        alwaysIncludeHours: Boolean = true
    ): String {
        val totalSeconds = (remainingMillis.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L

        val ascii = if (alwaysIncludeHours || hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
        return PersianDigits.toPersian(ascii)
    }
}
