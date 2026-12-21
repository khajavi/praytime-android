package io.github.khajavi.praytime.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.khajavi.praytime.data.settings.SettingsRepository
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "praytime_user_settings")

/**
 * Android Jetpack DataStore implementation of [SettingsRepository].
 */
class DataStoreSettingsRepository(private val context: Context) : SettingsRepository {

    private object Keys {
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val ALTITUDE = doublePreferencesKey("altitude")
        val CITY_NAME = stringPreferencesKey("city_name")
        val TIME_ZONE_ID = stringPreferencesKey("time_zone_id")
        val IS_AUTO_LOCATION = booleanPreferencesKey("is_auto_location")

        val IMSAK_ANGLE = doublePreferencesKey("imsak_angle")
        val FAJR_ANGLE = doublePreferencesKey("fajr_angle")
        val SOBH_ANGLE = doublePreferencesKey("sobh_angle")
        val PFSBH_ANGLE = doublePreferencesKey("pfsbh_angle")
        val MAGHREB_ANGLE = doublePreferencesKey("maghreb_angle")
        val ESHA_ANGLE = doublePreferencesKey("esha_angle")
        val ASR_SHADOW_RATIO = doublePreferencesKey("asr_shadow_ratio")
        val INCLUDE_SECONDS = booleanPreferencesKey("include_seconds")
        val VISIBLE_KEYS = stringSetPreferencesKey("visible_keys")
        val WIDGET_VISIBLE_KEYS = stringSetPreferencesKey("widget_visible_keys")

        fun customLabel(key: String) = stringPreferencesKey("label_$key")
        fun nightStart(key: String) = doublePreferencesKey("night_start_$key")
        fun nightEnd(key: String) = doublePreferencesKey("night_end_$key")
    }

    override val settingsFlow: Flow<CalculationSettings> = context.dataStore.data.map { prefs ->
        val customLabels = buildMap {
            CalculationSettings.ALL_KEYS.forEach { key ->
                prefs[Keys.customLabel(key)]?.takeIf { it.isNotBlank() }?.let { put(key, it) }
            }
        }
        val nightStarts = buildMap {
            CalculationSettings.NIGHT_KEYS.forEach { key ->
                prefs[Keys.nightStart(key)]?.let { put(key, it) }
            }
        }
        val nightEnds = buildMap {
            CalculationSettings.NIGHT_KEYS.forEach { key ->
                prefs[Keys.nightEnd(key)]?.let { put(key, it) }
            }
        }

        CalculationSettings(
            imsakAngle = prefs[Keys.IMSAK_ANGLE] ?: 19.5,
            fajrAngle = prefs[Keys.FAJR_ANGLE] ?: 17.7,
            sobhAngle = prefs[Keys.SOBH_ANGLE] ?: 15.0,
            pfsbhAngle = prefs[Keys.PFSBH_ANGLE] ?: 12.0,
            maghrebAngle = prefs[Keys.MAGHREB_ANGLE] ?: 4.5,
            eshaAngle = prefs[Keys.ESHA_ANGLE] ?: 13.0,
            asrShadowRatio = prefs[Keys.ASR_SHADOW_RATIO] ?: (2.0 / 7.0),
            includeSeconds = prefs[Keys.INCLUDE_SECONDS] ?: false,
            visibleKeys = prefs[Keys.VISIBLE_KEYS] ?: CalculationSettings.ALL_KEYS,
            widgetVisibleKeys = prefs[Keys.WIDGET_VISIBLE_KEYS] ?: CalculationSettings.DEFAULT_WIDGET_KEYS,
            customLabels = customLabels,
            nightStartAngles = nightStarts,
            nightEndAngles = nightEnds
        )
    }

    override val locationFlow: Flow<GeoLocation> = context.dataStore.data.map { prefs ->
        GeoLocation(
            latitude = prefs[Keys.LATITUDE] ?: GeoLocation.TEHRAN.latitude,
            longitude = prefs[Keys.LONGITUDE] ?: GeoLocation.TEHRAN.longitude,
            altitude = prefs[Keys.ALTITUDE] ?: GeoLocation.TEHRAN.altitude,
            cityName = prefs[Keys.CITY_NAME] ?: GeoLocation.TEHRAN.cityName,
            timeZoneId = prefs[Keys.TIME_ZONE_ID] ?: "Asia/Tehran"
        )
    }

    val isAutoLocationFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.IS_AUTO_LOCATION] ?: false
    }

    override suspend fun getSettings(): CalculationSettings = settingsFlow.first()

    override suspend fun updateSettings(settings: CalculationSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IMSAK_ANGLE] = settings.imsakAngle
            prefs[Keys.FAJR_ANGLE] = settings.fajrAngle
            prefs[Keys.SOBH_ANGLE] = settings.sobhAngle
            prefs[Keys.PFSBH_ANGLE] = settings.pfsbhAngle
            prefs[Keys.MAGHREB_ANGLE] = settings.maghrebAngle
            prefs[Keys.ESHA_ANGLE] = settings.eshaAngle
            prefs[Keys.ASR_SHADOW_RATIO] = settings.asrShadowRatio
            prefs[Keys.INCLUDE_SECONDS] = settings.includeSeconds
            prefs[Keys.VISIBLE_KEYS] = settings.visibleKeys
            prefs[Keys.WIDGET_VISIBLE_KEYS] = settings.widgetVisibleKeys

            CalculationSettings.ALL_KEYS.forEach { key ->
                val label = settings.customLabels[key]?.trim().orEmpty()
                val prefKey = Keys.customLabel(key)
                if (label.isNotEmpty()) prefs[prefKey] = label else prefs.remove(prefKey)
            }
            CalculationSettings.NIGHT_KEYS.forEach { key ->
                val startKey = Keys.nightStart(key)
                val endKey = Keys.nightEnd(key)
                val startVal = settings.nightStartAngles[key]
                val endVal = settings.nightEndAngles[key]
                if (startVal != null) prefs[startKey] = startVal else prefs.remove(startKey)
                if (endVal != null) prefs[endKey] = endVal else prefs.remove(endKey)
            }
        }
    }

    override suspend fun getLocation(): GeoLocation = locationFlow.first()

    override suspend fun updateLocation(location: GeoLocation) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LATITUDE] = location.latitude
            prefs[Keys.LONGITUDE] = location.longitude
            prefs[Keys.ALTITUDE] = location.altitude
            prefs[Keys.CITY_NAME] = location.cityName
            prefs[Keys.TIME_ZONE_ID] = location.timeZoneId
        }
    }

    suspend fun setAutoLocation(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_AUTO_LOCATION] = enabled
        }
    }

    override suspend fun resetToDefaults() {
        val locationKeys: Set<Preferences.Key<*>> = setOf(
            Keys.LATITUDE,
            Keys.LONGITUDE,
            Keys.ALTITUDE,
            Keys.CITY_NAME,
            Keys.TIME_ZONE_ID,
            Keys.IS_AUTO_LOCATION
        )
        context.dataStore.edit { prefs ->
            prefs.asMap().keys.toList()
                .filterNot { it in locationKeys }
                .forEach { prefs.remove(it) }
        }
    }
}
