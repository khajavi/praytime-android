package io.github.khajavi.praytime.data.calendar

import java.util.Locale

/**
 * Utility for converting and formatting numbers with Persian numerals, decimal separators,
 * and RTL marks.
 */
object PersianDigits {

    private const val PERSIAN_ZERO_CODE = '۰'.code
    private const val ASCII_ZERO_CODE = '0'.code

    /**
     * Unicode Right-to-Left Mark (RLM) used to anchor trailing degree symbols and directional text.
     */
    const val RLM = "\u200F"

    /**
     * Persian decimal separator (momayyez).
     */
    const val MOMAYYEZ = '٫'

    /**
     * Translates all ASCII digits (0-9) in the given string to Persian numerals (۰-۹).
     */
    fun toPersian(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append((PERSIAN_ZERO_CODE + (ch - '0')).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Converts a numeric value to a string with Persian numerals.
     */
    fun toPersian(number: Number): String = toPersian(number.toString())

    /**
     * Translates all Persian numerals (۰-۹) and Arabic numerals to ASCII digits (0-9).
     * Also replaces Persian momayyez ('٫') with standard ASCII period ('.').
     */
    fun toAscii(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append((ASCII_ZERO_CODE + (ch - '۰')).toChar())
                in '٠'..'٩' -> sb.append((ASCII_ZERO_CODE + (ch - '٠')).toChar())
                MOMAYYEZ -> sb.append('.')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Formats a floating-point number into Persian digits with Persian momayyez ('٫').
     * If the value is an integer (e.g. 15.0), trailing zeroes are omitted (producing "۱۵").
     */
    fun formatDecimal(value: Double, fractionDigits: Int = 1): String {
        val formatted = if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.${fractionDigits}f", value).replace('.', MOMAYYEZ)
        }
        return toPersian(formatted)
    }

    /**
     * Formats an angle with a degree sign and anchors it with an RTL mark to prevent layout flipping:
     * `\u200F${deg}°`.
     */
    fun isolateRtlDegree(deg: Double): String {
        val formatted = if (deg % 1.0 == 0.0) {
            deg.toLong().toString()
        } else {
            deg.toString().replace('.', MOMAYYEZ)
        }
        return "$RLM${toPersian(formatted)}°"
    }

    /**
     * Wraps a string degree value with RTL mark and degree symbol.
     */
    fun isolateRtlDegree(degText: String): String {
        val converted = toPersian(degText.replace('.', MOMAYYEZ))
        return "$RLM$converted°"
    }
}
