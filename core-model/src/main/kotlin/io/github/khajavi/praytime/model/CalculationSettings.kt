package io.github.khajavi.praytime.model

import io.github.khajavi.praytime.astro.CalculationSettings as AstroCalculationSettings
import io.github.khajavi.praytime.astro.NightBounds

/**
 * User-configurable calculation angles, per-key night bounds, custom short labels,
 * and independent App / Widget visibility preferences.
 * Defaults correspond to the Iranian standard (Institute of Geophysics, University of Tehran).
 */
data class CalculationSettings(
    val imsakAngle: Double = 19.5,
    val fajrAngle: Double = 17.7,
    val sobhAngle: Double = 15.0,
    val pfsbhAngle: Double = 12.0,
    val maghrebAngle: Double = 4.5,
    val eshaAngle: Double = 13.0,
    val asrShadowRatio: Double = 2.0 / 7.0,
    val includeSeconds: Boolean = false,
    val visibleKeys: Set<String> = ALL_KEYS,
    val widgetVisibleKeys: Set<String> = DEFAULT_WIDGET_KEYS,
    val customLabels: Map<String, String> = emptyMap(),
    val nightStartAngles: Map<String, Double> = emptyMap(),
    val nightEndAngles: Map<String, Double> = emptyMap()
) {
    companion object {
        val ALL_KEYS: Set<String> = setOf(
            "imsak", "fajr", "sobh", "pfsbh", "sunrise",
            "zohr", "asr27", "asr47", "asr67", "asr1", "asr2",
            "sunset", "maghreb", "esha",
            "pmghrb", "pfesha", "nimshab", "doa"
        )

        val NIGHT_KEYS: Set<String> = setOf("pmghrb", "pfesha", "nimshab", "doa")

        val DEFAULT_WIDGET_KEYS: Set<String> = setOf(
            "sobh", "pfsbh", "zohr", "asr27", "sunset", "maghreb", "esha"
        )

        val DEFAULT_SHORT_LABELS: Map<String, String> = mapOf(
            "imsak" to "امساک",
            "fajr" to "صبح",
            "sobh" to "نماز صبح",
            "pfsbh" to "پ.ف صبح",
            "sunrise" to "طلوع",
            "zohr" to "ظهر",
            "asr27" to "۲ق",
            "asr47" to "۴ق",
            "asr67" to "۶ق",
            "asr1" to "مثل",
            "asr2" to "مثلین",
            "sunset" to "غروب",
            "maghreb" to "مغرب",
            "esha" to "عشاء",
            "pmghrb" to "پ.ف.م مسافر",
            "pfesha" to "پ.ف عشاء",
            "nimshab" to "نیمه‌شب",
            "doa" to "انتهای زمان دعا"
        )

        const val DEFAULT_NIGHT_START_ANGLE: Double = 0.0
        const val DEFAULT_NIGHT_END_ANGLE: Double = 19.5
    }

    fun shortLabelFor(key: String, fallback: String = key): String =
        customLabels[key]?.takeIf { it.isNotBlank() }
            ?: DEFAULT_SHORT_LABELS[key]
            ?: fallback

    fun nightStartFor(key: String): Double =
        nightStartAngles[key] ?: DEFAULT_NIGHT_START_ANGLE

    fun nightEndFor(key: String): Double =
        nightEndAngles[key] ?: DEFAULT_NIGHT_END_ANGLE

    /**
     * Converts to the underlying astronomical engine settings model in `core-astro`.
     */
    fun toAstroSettings(): AstroCalculationSettings {
        val bounds = NIGHT_KEYS.associateWith { key ->
            NightBounds(
                startAngle = nightStartFor(key),
                endAngle = nightEndFor(key)
            )
        }
        return AstroCalculationSettings(
            imsakAngle = imsakAngle,
            fajrAngle = fajrAngle,
            sobhAngle = sobhAngle,
            pfsbhAngle = pfsbhAngle,
            maghrebAngle = maghrebAngle,
            eshaAngle = eshaAngle,
            nightBounds = bounds,
            asr27Ratio = asrShadowRatio,
            showSeconds = includeSeconds,
            hiddenRows = ALL_KEYS - visibleKeys
        )
    }
}
