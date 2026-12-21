package io.github.khajavi.praytime.appfunctions

import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import io.github.khajavi.praytime.astro.PrayTimeEngine
import io.github.khajavi.praytime.data.PrayerSettingsController
import io.github.khajavi.praytime.data.settings.SettingsRepository
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import io.github.khajavi.praytime.model.IranianCity
import io.github.khajavi.praytime.model.PrayerRow

/**
 * Headless settings read/write operations exposed via Android AppFunctions.
 * Delegates all mutations to [PrayerSettingsController] so validation, DataStore persistence,
 * Glance widget refresh, and alarm/worker rescheduling share a single source of truth.
 */
class SettingsAppFunctions(
    private val settingsRepository: SettingsRepository,
    private val controller: PrayerSettingsController,
    private val invalidArgError: (String) -> Exception = { AppFunctionInvalidArgumentException(it) },
    private val notFoundError: (String) -> Exception = { AppFunctionElementNotFoundException(it) }
) {

    suspend fun getSettings(): SettingsSnapshotResult {
        val location = settingsRepository.getLocation()
        val settings = settingsRepository.getSettings()
        return buildSnapshot(location, settings)
    }

    suspend fun setCityLocation(cityName: String): LocationUpdateResult {
        val city = IranianCity.findByName(cityName)
            ?: throw notFoundError(
                "City '$cityName' was not found. Supported examples: Tehran, Mashhad, Isfahan, Shiraz, Tabriz, Qom. Call listSupportedCities for the full list."
            )
        val saved = controller.selectCity(city)
        return LocationUpdateResult(
            success = true,
            cityName = saved.cityName,
            latitude = saved.latitude,
            longitude = saved.longitude,
            timeZoneId = saved.timeZoneId,
            message = "Location updated to ${city.englishName} (${saved.cityName}), timezone ${saved.timeZoneId}."
        )
    }

    suspend fun setCoordinatesLocation(
        latitude: Double,
        longitude: Double,
        cityName: String? = null,
        timeZoneId: String? = null
    ): LocationUpdateResult {
        val saved = try {
            controller.setCoordinates(cityName, latitude, longitude, timeZoneId)
        } catch (e: IllegalArgumentException) {
            throw invalidArgError(e.message ?: "Invalid coordinates or timezone.")
        }
        return LocationUpdateResult(
            success = true,
            cityName = saved.cityName,
            latitude = saved.latitude,
            longitude = saved.longitude,
            timeZoneId = saved.timeZoneId,
            message = "Location updated to ${saved.cityName} (${saved.latitude}, ${saved.longitude}), timezone ${saved.timeZoneId}."
        )
    }

    suspend fun updatePrayerKeySettings(
        key: String,
        angleDegrees: Double? = null,
        customLabel: String? = null,
        visibleInApp: Boolean? = null,
        visibleInWidget: Boolean? = null,
        nightStartAngle: Double? = null,
        nightEndAngle: Double? = null,
        asrShadowRatio: Double? = null
    ): SettingsUpdateResult {
        val canonicalKey = PrayerKeyAliasResolver.resolve(key)
            ?: throw invalidArgError(
                "Unknown prayer key '$key'. Valid keys: ${PrayerKeyAliasResolver.SUPPORTED_KEYS_CSV}."
            )

        val updated = try {
            controller.updatePrayerKey(
                key = canonicalKey,
                angleDegrees = angleDegrees,
                customLabel = customLabel,
                visibleInApp = visibleInApp,
                visibleInWidget = visibleInWidget,
                nightStartAngle = nightStartAngle,
                nightEndAngle = nightEndAngle,
                asrShadowRatio = asrShadowRatio
            )
        } catch (e: IllegalArgumentException) {
            throw invalidArgError(e.message ?: "Invalid parameter for '$canonicalKey'.")
        }

        val location = settingsRepository.getLocation()
        return SettingsUpdateResult(
            success = true,
            updatedKey = canonicalKey,
            message = "Updated settings for '$canonicalKey'.",
            settings = buildSnapshot(location, updated)
        )
    }

    suspend fun setWidgetRowsPreset(preset: String): SettingsUpdateResult {
        val normalized = preset.trim().uppercase()
        val keys = when (normalized) {
            "DEFAULT", "MAIN", "7" -> CalculationSettings.DEFAULT_WIDGET_KEYS
            "COMPACT", "SUMMARY", "4" -> PrayerSettingsController.COMPACT_WIDGET_KEYS
            "ALL", "18" -> CalculationSettings.ALL_KEYS
            else -> throw invalidArgError(
                "Unknown widget preset '$preset'. Valid presets: DEFAULT (7 rows), COMPACT (4 rows), ALL (18 rows)."
            )
        }
        val updated = controller.setWidgetVisibleRows(keys)
        val location = settingsRepository.getLocation()
        return SettingsUpdateResult(
            success = true,
            updatedKey = "widgetVisibleKeys",
            message = "Applied widget preset '$normalized' (${keys.size} rows).",
            settings = buildSnapshot(location, updated)
        )
    }

    suspend fun setIncludeSeconds(enabled: Boolean): SettingsUpdateResult {
        val updated = controller.setIncludeSeconds(enabled)
        val location = settingsRepository.getLocation()
        return SettingsUpdateResult(
            success = true,
            updatedKey = "includeSeconds",
            message = if (enabled) "Seconds display enabled (HH:mm:ss)." else "Seconds display disabled (HH:mm).",
            settings = buildSnapshot(location, updated)
        )
    }

    suspend fun resetPrayerKeyToDefault(key: String, confirm: Boolean = false): SettingsUpdateResult {
        val canonicalKey = PrayerKeyAliasResolver.resolve(key)
            ?: throw invalidArgError(
                "Unknown prayer key '$key'. Valid keys: ${PrayerKeyAliasResolver.SUPPORTED_KEYS_CSV}."
            )
        if (!confirm) {
            val location = settingsRepository.getLocation()
            val current = settingsRepository.getSettings()
            return SettingsUpdateResult(
                success = false,
                updatedKey = canonicalKey,
                message = "Confirmation required: call resetPrayerKeyToDefault(key = '$canonicalKey', confirm = true) to reset this row to default values.",
                settings = buildSnapshot(location, current)
            )
        }
        val updated = controller.resetRowToDefault(canonicalKey)
        val location = settingsRepository.getLocation()
        return SettingsUpdateResult(
            success = true,
            updatedKey = canonicalKey,
            message = "Reset '$canonicalKey' to default values.",
            settings = buildSnapshot(location, updated)
        )
    }

    suspend fun resetSettings(confirm: Boolean = false): SettingsUpdateResult {
        if (!confirm) {
            val location = settingsRepository.getLocation()
            val current = settingsRepository.getSettings()
            return SettingsUpdateResult(
                success = false,
                updatedKey = null,
                message = "Confirmation required: call resetSettings(confirm = true) to clear all custom angles, labels, night bounds, and visibility settings (your location will be preserved).",
                settings = buildSnapshot(location, current)
            )
        }
        controller.resetAllToDefaults()
        val location = settingsRepository.getLocation()
        val updated = settingsRepository.getSettings()
        return SettingsUpdateResult(
            success = true,
            updatedKey = null,
            message = "All calculation and display settings have been reset to defaults. Location was preserved.",
            settings = buildSnapshot(location, updated)
        )
    }

    private fun buildSnapshot(
        location: GeoLocation,
        settings: CalculationSettings
    ): SettingsSnapshotResult = SettingsSnapshotResult(
        cityName = location.cityName,
        latitude = location.latitude,
        longitude = location.longitude,
        timeZoneId = location.timeZoneId,
        includeSeconds = settings.includeSeconds,
        asrShadowRatio = settings.asrShadowRatio,
        keys = PrayTimeEngine.ROWS.map { def ->
            PrayerKeyConfigDto(
                key = def.key,
                label = settings.customLabels[def.key]?.takeIf { it.isNotBlank() } ?: def.labelFa,
                shortLabel = settings.shortLabelFor(def.key, def.labelFa),
                category = PrayerRow.categoryForKey(def.key).name,
                visibleInApp = def.key in settings.visibleKeys,
                visibleInWidget = def.key in settings.widgetVisibleKeys,
                angleDegrees = when (def.key) {
                    "imsak" -> settings.imsakAngle
                    "fajr" -> settings.fajrAngle
                    "sobh" -> settings.sobhAngle
                    "pfsbh" -> settings.pfsbhAngle
                    "maghreb" -> settings.maghrebAngle
                    "esha" -> settings.eshaAngle
                    else -> null
                },
                nightStartAngle = if (def.key in CalculationSettings.NIGHT_KEYS) settings.nightStartFor(def.key) else null,
                nightEndAngle = if (def.key in CalculationSettings.NIGHT_KEYS) settings.nightEndFor(def.key) else null,
                asrShadowRatio = if (def.key == "asr27") settings.asrShadowRatio else null
            )
        }
    )
}
