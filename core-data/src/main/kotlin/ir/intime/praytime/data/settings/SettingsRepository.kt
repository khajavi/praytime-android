package ir.intime.praytime.data.settings

import ir.intime.praytime.model.CalculationSettings
import ir.intime.praytime.model.GeoLocation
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
     * Resets location to Tehran and angles to Iranian standards.
     */
    suspend fun resetToDefaults()
}
