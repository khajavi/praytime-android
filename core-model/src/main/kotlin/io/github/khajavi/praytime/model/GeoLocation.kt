package io.github.khajavi.praytime.model

import io.github.khajavi.praytime.astro.GeoLocation as AstroGeoLocation

/**
 * Geographical coordinate and location data model.
 *
 * @property latitude North latitude in degrees.
 * @property longitude East longitude in degrees.
 * @property altitude Altitude in meters above sea level.
 * @property cityName Persian name of the city or locality.
 * @property timeZoneId IANA Timezone identifier (default "Asia/Tehran").
 */
data class GeoLocation(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double = 0.0,
    val cityName: String = "تهران",
    val timeZoneId: String = "Asia/Tehran"
) {
    /**
     * Converts to the astronomical calculation coordinate object in `core-astro`.
     */
    fun toAstroGeoLocation(): AstroGeoLocation =
        AstroGeoLocation(latitude = latitude, longitude = longitude)

    companion object {
        val TEHRAN = GeoLocation(
            latitude = 35.7021,
            longitude = 51.3957,
            altitude = 1200.0,
            cityName = "تهران"
        )
    }
}
