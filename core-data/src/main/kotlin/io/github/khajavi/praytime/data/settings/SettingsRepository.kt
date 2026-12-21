package io.github.khajavi.praytime.data.settings

import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for managing reactive calculation parameters and geographic coordinates.
 */
interface SettingsRepository {

    /**
     * Observable stream of user calculation settings and display preferences.
     */
    val settingsFlow: Flow<CalculationSettings>

    /**
     * Observable stream of current geographic location.
     */
    val locationFlow: Flow<GeoLocation>

    /**
     * Returns the latest [CalculationSettings] snapshot.
     */
    suspend fun getSettings(): CalculationSettings

    /**
     * Updates calculation settings atomically.
     */
    suspend fun updateSettings(settings: CalculationSettings)

    /**
     * Returns the latest [GeoLocation] snapshot.
     */
    suspend fun getLocation(): GeoLocation

    /**
     * Updates geographic coordinates atomically.
     */
    suspend fun updateLocation(location: GeoLocation)

    /**
     * Resets calculation and display settings to defaults while preserving the configured location.
     */
    suspend fun resetToDefaults()
}
