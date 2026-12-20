package io.github.khajavi.praytime.model

import io.github.khajavi.praytime.astro.CalculationSettings as AstroCalculationSettings

/**
 * User-configurable calculation angles and display preferences.
 * Defaults correspond to the Iranian standard (intime.ir / Institute of Geophysics, University of Tehran).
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
    val widgetVisibleKeys: Set<String> = DEFAULT_WIDGET_KEYS
) {
    companion object {
        val ALL_KEYS: Set<String> = setOf(
            "imsak", "fajr", "sobh", "pfsbh", "sunrise",
            "zohr", "asr27", "asr47", "asr67", "asr1", "asr2",
            "sunset", "maghreb", "esha",
            "pmghrb", "pfesha", "nimshab", "doa"
        )

        val DEFAULT_WIDGET_KEYS: Set<String> = setOf(
            "fajr", "sunrise", "zohr", "sunset", "maghreb", "nimshab"
        )
    }

    /**
     * Converts to the underlying astronomical engine settings model in `core-astro`.
     */
    fun toAstroSettings(): AstroCalculationSettings {
        return AstroCalculationSettings(
            imsakAngle = imsakAngle,
            fajrAngle = fajrAngle,
            sobhAngle = sobhAngle,
            pfsbhAngle = pfsbhAngle,
            maghrebAngle = maghrebAngle,
            eshaAngle = eshaAngle,
            asr27Ratio = asrShadowRatio,
            showSeconds = includeSeconds,
            hiddenRows = ALL_KEYS - visibleKeys
        )
    }
}
