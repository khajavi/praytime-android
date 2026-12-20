package io.github.khajavi.praytime.data.settings

import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Thread-safe in-memory implementation of [SettingsRepository], suitable for testing and non-Android environments.
 */
class InMemorySettingsRepository(
    initialLocation: GeoLocation = GeoLocation.TEHRAN,
    initialSettings: CalculationSettings = CalculationSettings()
) : SettingsRepository {

    private val _settingsFlow = MutableStateFlow(initialSettings)
    override val settingsFlow: StateFlow<CalculationSettings> = _settingsFlow.asStateFlow()

    private val _locationFlow = MutableStateFlow(initialLocation)
    override val locationFlow: StateFlow<GeoLocation> = _locationFlow.asStateFlow()

    override suspend fun getSettings(): CalculationSettings = _settingsFlow.value

    override suspend fun updateSettings(settings: CalculationSettings) {
        _settingsFlow.value = settings
    }

    override suspend fun getLocation(): GeoLocation = _locationFlow.value

    override suspend fun updateLocation(location: GeoLocation) {
        _locationFlow.value = location
    }

    override suspend fun resetToDefaults() {
        _settingsFlow.value = CalculationSettings()
        _locationFlow.value = GeoLocation.TEHRAN
    }
}
