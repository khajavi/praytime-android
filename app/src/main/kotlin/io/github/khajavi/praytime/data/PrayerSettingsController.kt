package io.github.khajavi.praytime.data

import io.github.khajavi.praytime.data.location.OnlineTimeZoneLookup
import io.github.khajavi.praytime.data.settings.SettingsRepository
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import io.github.khajavi.praytime.model.IranianCity
import java.time.ZoneId

/**
 * Headless, UI-independent controller encapsulating all validation, persistence,
 * and post-mutation notification logic shared by ViewModels and Android AppFunctions.
 */
class PrayerSettingsController(
    private val settingsRepository: SettingsRepository,
    private val timeZoneResolver: suspend (Double, Double) -> String = { lat, lon ->
        OnlineTimeZoneLookup.resolve(lat, lon)
    },
    private val onAfterMutation: suspend (rescheduleMidnight: Boolean) -> Unit = {}
) {

    companion object {
        val ANGLE_KEYS: Set<String> = setOf("imsak", "fajr", "sobh", "pfsbh", "maghreb", "esha")
        val COMPACT_WIDGET_KEYS: Set<String> = setOf("fajr", "sunrise", "zohr", "maghreb")
        const val MIN_ANGLE = 0.0
        const val MAX_ANGLE = 25.0
        const val MIN_ASR_RATIO = 0.1
        const val MAX_ASR_RATIO = 5.0
    }

    suspend fun selectCity(city: IranianCity): GeoLocation {
        val location = city.toGeoLocation()
        settingsRepository.updateLocation(location)
        onAfterMutation(true)
        return location
    }

    suspend fun setCoordinates(
        cityName: String?,
        latitude: Double,
        longitude: Double,
        timeZoneId: String? = null
    ): GeoLocation {
        require(latitude.isFinite() && latitude in -90.0..90.0) {
            "Latitude must be between -90 and 90 degrees (got $latitude)."
        }
        require(longitude.isFinite() && longitude in -180.0..180.0) {
            "Longitude must be between -180 and 180 degrees (got $longitude)."
        }
        val resolvedZoneId = if (!timeZoneId.isNullOrBlank()) {
            try {
                ZoneId.of(timeZoneId.trim()).id
            } catch (_: Exception) {
                throw IllegalArgumentException(
                    "Invalid IANA timezone ID '$timeZoneId'. Examples: Asia/Tehran, Asia/Baghdad, Europe/London."
                )
            }
        } else {
            timeZoneResolver(latitude, longitude)
        }

        val location = GeoLocation(
            latitude = latitude,
            longitude = longitude,
            cityName = cityName?.trim()?.takeIf { it.isNotEmpty() } ?: "موقعیت سفارشی",
            timeZoneId = resolvedZoneId
        )
        settingsRepository.updateLocation(location)
        onAfterMutation(true)
        return location
    }

    suspend fun setIncludeSeconds(enabled: Boolean): CalculationSettings {
        val updated = settingsRepository.getSettings().copy(includeSeconds = enabled)
        settingsRepository.updateSettings(updated)
        onAfterMutation(false)
        return updated
    }

    suspend fun updateAngle(
        imsak: Double? = null,
        fajr: Double? = null,
        sobh: Double? = null,
        pfsbh: Double? = null,
        maghreb: Double? = null,
        esha: Double? = null
    ): CalculationSettings {
        imsak?.let { validateAngle(it, "imsak") }
        fajr?.let { validateAngle(it, "fajr") }
        sobh?.let { validateAngle(it, "sobh") }
        pfsbh?.let { validateAngle(it, "pfsbh") }
        maghreb?.let { validateAngle(it, "maghreb") }
        esha?.let { validateAngle(it, "esha") }

        val current = settingsRepository.getSettings()
        val updated = current.copy(
            imsakAngle = imsak ?: current.imsakAngle,
            fajrAngle = fajr ?: current.fajrAngle,
            sobhAngle = sobh ?: current.sobhAngle,
            pfsbhAngle = pfsbh ?: current.pfsbhAngle,
            maghrebAngle = maghreb ?: current.maghrebAngle,
            eshaAngle = esha ?: current.eshaAngle
        )
        settingsRepository.updateSettings(updated)
        onAfterMutation(false)
        return updated
    }

    suspend fun setAsrShadowRatio(ratio: Double): CalculationSettings {
        require(ratio.isFinite() && ratio in MIN_ASR_RATIO..MAX_ASR_RATIO) {
            "Asr shadow ratio must be between $MIN_ASR_RATIO and $MAX_ASR_RATIO (got $ratio)."
        }
        val updated = settingsRepository.getSettings().copy(asrShadowRatio = ratio)
        settingsRepository.updateSettings(updated)
        onAfterMutation(false)
        return updated
    }

    suspend fun toggleRowVisibility(key: String): CalculationSettings {
        requireKey(key)
        val current = settingsRepository.getSettings()
        val updatedKeys = if (key in current.visibleKeys) {
            current.visibleKeys - key
        } else {
            current.visibleKeys + key
        }
        val updated = current.copy(visibleKeys = updatedKeys)
        settingsRepository.updateSettings(updated)
        onAfterMutation(false)
        return updated
    }

    suspend fun toggleWidgetRowVisibility(key: String): CalculationSettings {
        requireKey(key)
        val current = settingsRepository.getSettings()
        val updatedKeys = if (key in current.widgetVisibleKeys) {
            require(current.widgetVisibleKeys.size > 1) {
                "At least one prayer row must remain visible in the widget."
            }
            current.widgetVisibleKeys - key
        } else {
            current.widgetVisibleKeys + key
        }
        val updated = current.copy(widgetVisibleKeys = updatedKeys)
        settingsRepository.updateSettings(updated)
        onAfterMutation(false)
        return updated
    }

    suspend fun setWidgetVisibleRows(keys: Set<String>): CalculationSettings {
        require(keys.isNotEmpty()) { "At least one prayer row must be selected for the widget." }
        require(keys.all { it in CalculationSettings.ALL_KEYS }) {
            "Unknown prayer key in widget selection: ${keys - CalculationSettings.ALL_KEYS}"
        }
        val updated = settingsRepository.getSettings().copy(widgetVisibleKeys = keys)
        settingsRepository.updateSettings(updated)
        onAfterMutation(false)
        return updated
    }

    suspend fun updateCustomLabel(key: String, label: String): CalculationSettings {
        requireKey(key)
        val current = settingsRepository.getSettings()
        val trimmed = label.trim()
        val defaultShort = CalculationSettings.DEFAULT_SHORT_LABELS[key]
        val updatedLabels = current.customLabels.toMutableMap().apply {
            if (trimmed.isEmpty() || trimmed == defaultShort) {
                remove(key)
            } else {
                put(key, trimmed)
            }
        }
        val updated = current.copy(customLabels = updatedLabels)
        settingsRepository.updateSettings(updated)
        onAfterMutation(false)
        return updated
    }

    suspend fun updateNightBounds(
        key: String,
        startAngle: Double?,
        endAngle: Double?
    ): CalculationSettings {
        require(key in CalculationSettings.NIGHT_KEYS) {
            "Night boundaries are only supported for night keys: ${CalculationSettings.NIGHT_KEYS.joinToString(", ")}."
        }
        startAngle?.let { validateAngle(it, "$key nightStartAngle") }
        endAngle?.let { validateAngle(it, "$key nightEndAngle") }

        val current = settingsRepository.getSettings()
        val updatedStarts = current.nightStartAngles.toMutableMap().apply {
            if (startAngle != null) put(key, startAngle)
        }
        val updatedEnds = current.nightEndAngles.toMutableMap().apply {
            if (endAngle != null) put(key, endAngle)
        }
        val updated = current.copy(
            nightStartAngles = updatedStarts,
            nightEndAngles = updatedEnds
        )
        settingsRepository.updateSettings(updated)
        onAfterMutation(false)
        return updated
    }

    /**
     * Atomically updates one or more properties on a single prayer key.
     * Validates that each provided parameter applies to the targeted key kind.
     */
    suspend fun updatePrayerKey(
        key: String,
        angleDegrees: Double? = null,
        customLabel: String? = null,
        visibleInApp: Boolean? = null,
        visibleInWidget: Boolean? = null,
        nightStartAngle: Double? = null,
        nightEndAngle: Double? = null,
        asrShadowRatio: Double? = null
    ): CalculationSettings {
        requireKey(key)

        if (angleDegrees != null) {
            require(key in ANGLE_KEYS) {
                "Depression angle is only supported for: ${ANGLE_KEYS.joinToString(", ")}."
            }
            validateAngle(angleDegrees, key)
        }
        if (nightStartAngle != null || nightEndAngle != null) {
            require(key in CalculationSettings.NIGHT_KEYS) {
                "Night bounds are only supported for: ${CalculationSettings.NIGHT_KEYS.joinToString(", ")}."
            }
            nightStartAngle?.let { validateAngle(it, "$key nightStartAngle") }
            nightEndAngle?.let { validateAngle(it, "$key nightEndAngle") }
        }
        if (asrShadowRatio != null) {
            require(key == "asr27") {
                "Custom Asr shadow ratio can only be edited on key 'asr27'."
            }
            require(asrShadowRatio.isFinite() && asrShadowRatio in MIN_ASR_RATIO..MAX_ASR_RATIO) {
                "Asr shadow ratio must be between $MIN_ASR_RATIO and $MAX_ASR_RATIO."
            }
        }

        val current = settingsRepository.getSettings()
        var updated = current

        if (angleDegrees != null) {
            updated = when (key) {
                "imsak" -> updated.copy(imsakAngle = angleDegrees)
                "fajr" -> updated.copy(fajrAngle = angleDegrees)
                "sobh" -> updated.copy(sobhAngle = angleDegrees)
                "pfsbh" -> updated.copy(pfsbhAngle = angleDegrees)
                "maghreb" -> updated.copy(maghrebAngle = angleDegrees)
                "esha" -> updated.copy(eshaAngle = angleDegrees)
                else -> updated
            }
        }

        if (customLabel != null) {
            val trimmed = customLabel.trim()
            val defaultShort = CalculationSettings.DEFAULT_SHORT_LABELS[key]
            val labels = updated.customLabels.toMutableMap().apply {
                if (trimmed.isEmpty() || trimmed == defaultShort) remove(key) else put(key, trimmed)
            }
            updated = updated.copy(customLabels = labels)
        }

        if (visibleInApp != null) {
            updated = updated.copy(
                visibleKeys = if (visibleInApp) updated.visibleKeys + key else updated.visibleKeys - key
            )
        }

        if (visibleInWidget != null) {
            val newWidgetKeys = if (visibleInWidget) {
                updated.widgetVisibleKeys + key
            } else {
                val candidate = updated.widgetVisibleKeys - key
                require(candidate.isNotEmpty()) {
                    "At least one prayer row must remain visible in the widget."
                }
                candidate
            }
            updated = updated.copy(widgetVisibleKeys = newWidgetKeys)
        }

        if (nightStartAngle != null || nightEndAngle != null) {
            val starts = updated.nightStartAngles.toMutableMap().apply {
                if (nightStartAngle != null) put(key, nightStartAngle)
            }
            val ends = updated.nightEndAngles.toMutableMap().apply {
                if (nightEndAngle != null) put(key, nightEndAngle)
            }
            updated = updated.copy(nightStartAngles = starts, nightEndAngles = ends)
        }

        if (asrShadowRatio != null) {
            updated = updated.copy(asrShadowRatio = asrShadowRatio)
        }

        settingsRepository.updateSettings(updated)
        onAfterMutation(false)
        return updated
    }

    suspend fun resetRowToDefault(key: String): CalculationSettings {
        requireKey(key)
        val current = settingsRepository.getSettings()
        val updatedLabels = current.customLabels - key
        val updatedStarts = current.nightStartAngles - key
        val updatedEnds = current.nightEndAngles - key
        val updated = when (key) {
            "imsak" -> current.copy(imsakAngle = 19.5, customLabels = updatedLabels)
            "fajr" -> current.copy(fajrAngle = 17.7, customLabels = updatedLabels)
            "sobh" -> current.copy(sobhAngle = 15.0, customLabels = updatedLabels)
            "pfsbh" -> current.copy(pfsbhAngle = 12.0, customLabels = updatedLabels)
            "maghreb" -> current.copy(maghrebAngle = 4.5, customLabels = updatedLabels)
            "esha" -> current.copy(eshaAngle = 13.0, customLabels = updatedLabels)
            "asr27" -> current.copy(asrShadowRatio = 2.0 / 7.0, customLabels = updatedLabels)
            else -> current.copy(
                customLabels = updatedLabels,
                nightStartAngles = updatedStarts,
                nightEndAngles = updatedEnds
            )
        }
        settingsRepository.updateSettings(updated)
        onAfterMutation(false)
        return updated
    }

    suspend fun resetAllToDefaults() {
        settingsRepository.resetToDefaults()
        onAfterMutation(true)
    }

    private fun requireKey(key: String) {
        require(key in CalculationSettings.ALL_KEYS) {
            "Unknown prayer key '$key'. Valid keys: ${CalculationSettings.ALL_KEYS.sorted().joinToString(", ")}."
        }
    }

    private fun validateAngle(value: Double, label: String) {
        require(value.isFinite() && value in MIN_ANGLE..MAX_ANGLE) {
            "Angle for '$label' must be between $MIN_ANGLE and $MAX_ANGLE degrees (got $value)."
        }
    }
}
