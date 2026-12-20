package io.github.khajavi.praytime.data.location

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.time.ZoneId
import java.util.Locale

/**
 * Resolves the exact IANA timezone ID for any coordinate worldwide using free,
 * no-key HTTPS endpoints (`timeapi.io`, fallback `open-meteo.com`), and falls
 * back to the offline [TimeZoneResolver] if the device is offline or unreachable.
 */
object OnlineTimeZoneLookup {

    private const val TIMEOUT_MS = 3500
    private val TIMEZONE_JSON_REGEX = Regex(""""(?:timeZone|timezone)"\s*:\s*"([^"]+)"""")

    /**
     * Returns the exact IANA timezone ID (e.g. "Europe/London", "Asia/Baghdad", "Asia/Kolkata",
     * "America/New_York") for ([latitude], [longitude]). Always succeeds by falling back to
     * [TimeZoneResolver.resolve] when offline.
     */
    suspend fun resolve(latitude: Double, longitude: Double): String = withContext(Dispatchers.IO) {
        val urls = listOf(
            String.format(
                Locale.US,
                "https://timeapi.io/api/TimeZone/coordinate?latitude=%.6f&longitude=%.6f",
                latitude,
                longitude
            ),
            String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.6f&longitude=%.6f&timezone=auto&forecast_days=1",
                latitude,
                longitude
            )
        )

        for (endpoint in urls) {
            fetchZoneId(endpoint)?.let { return@withContext it }
        }

        TimeZoneResolver.resolve(latitude, longitude)
    }

    private fun fetchZoneId(endpoint: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "PrayTimeWidget/1.0")
            }
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            extractValidZoneId(body)
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    internal fun extractValidZoneId(json: String): String? {
        val candidate = TIMEZONE_JSON_REGEX.find(json)?.groupValues?.getOrNull(1)?.trim() ?: return null
        return runCatching { ZoneId.of(candidate).id }.getOrNull()
    }
}
