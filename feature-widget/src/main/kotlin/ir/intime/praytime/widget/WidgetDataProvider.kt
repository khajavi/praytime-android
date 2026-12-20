package ir.intime.praytime.widget

import ir.intime.praytime.model.CalculationSettings
import ir.intime.praytime.model.GeoLocation

/**
 * Provides persisted user location and calculation settings to Glance widgets
 * without coupling `:feature-widget` to `:app`'s DataStore implementation.
 *
 * The host [android.app.Application] should implement this interface.
 */
interface WidgetDataProvider {
    suspend fun getLocation(): GeoLocation
    suspend fun getSettings(): CalculationSettings
}
