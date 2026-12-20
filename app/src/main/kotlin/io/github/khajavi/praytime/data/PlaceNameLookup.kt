package io.github.khajavi.praytime.data

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Resolves a human-readable Persian city/place name for a coordinate using
 * Android's [Geocoder] first, falling back to OpenStreetMap Nominatim when needed.
 */
object PlaceNameLookup {

    private const val TIMEOUT_MS = 3000
    private val NOMINATIM_NAME_REGEX = Regex(
        """"(?:city|town|village|municipality|county|state)"\s*:\s*"([^"]+)""""
    )

    suspend fun resolveCityName(context: Context, latitude: Double, longitude: Double): String? {
        fromAndroidGeocoder(context, latitude, longitude)?.let { return it }
        return fromNominatim(latitude, longitude)
    }

    private suspend fun fromAndroidGeocoder(
        context: Context,
        latitude: Double,
        longitude: Double
    ): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale("fa"))
        return try {
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine<List<Address>> { cont ->
                    geocoder.getFromLocation(
                        latitude,
                        longitude,
                        1,
                        object : Geocoder.GeocodeListener {
                            override fun onGeocode(results: MutableList<Address>) {
                                if (cont.isActive) cont.resume(results)
                            }

                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(emptyList())
                            }
                        }
                    )
                }
            } else {
                withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1).orEmpty()
                }
            }
            val addr = addresses.firstOrNull() ?: return null
            (addr.locality ?: addr.subAdminArea ?: addr.adminArea)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun fromNominatim(latitude: Double, longitude: Double): String? =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = String.format(
                    Locale.US,
                    "https://nominatim.openstreetmap.org/reverse?lat=%.6f&lon=%.6f&format=jsonv2&accept-language=fa&zoom=10",
                    latitude,
                    longitude
                )
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "PrayTimeWidget/1.0")
                }
                if (connection.responseCode !in 200..299) return@withContext null
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                NOMINATIM_NAME_REGEX.find(body)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
            } catch (_: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }
}
