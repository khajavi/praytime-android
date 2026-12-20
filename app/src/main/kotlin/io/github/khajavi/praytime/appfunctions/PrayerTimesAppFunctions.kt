package io.github.khajavi.praytime.appfunctions

import androidx.appfunctions.AppFunctionInvalidArgumentException
import io.github.khajavi.praytime.data.calendar.PersianCalendarHelper
import io.github.khajavi.praytime.data.calendar.PersianDigits
import io.github.khajavi.praytime.data.calendar.TimeFormatter
import io.github.khajavi.praytime.data.location.OnlineTimeZoneLookup
import io.github.khajavi.praytime.data.repository.PrayerTimesRepository
import io.github.khajavi.praytime.data.settings.SettingsRepository
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import io.github.khajavi.praytime.model.IranianCity
import io.github.khajavi.praytime.model.PrayerRow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException

/**
 * Read-only headless prayer time query operations exposed via Android AppFunctions.
 * Never mutates persisted DataStore settings or location.
 */
class PrayerTimesAppFunctions(
    private val prayerTimesRepository: PrayerTimesRepository,
    private val settingsRepository: SettingsRepository,
    private val timeZoneResolver: suspend (Double, Double) -> String = { lat, lon ->
        OnlineTimeZoneLookup.resolve(lat, lon)
    },
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val invalidArgError: (String) -> Exception = { AppFunctionInvalidArgumentException(it) }
) {

    suspend fun getPrayerTime(
        prayerKey: String,
        dateIso: String? = null,
        cityName: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        timeZoneId: String? = null,
        includeSeconds: Boolean? = null
    ): SinglePrayerTimeResult {
        val canonicalKey = PrayerKeyAliasResolver.resolve(prayerKey)
            ?: throw invalidArgError(
                "Unknown prayer name '$prayerKey'. Supported keys: ${PrayerKeyAliasResolver.SUPPORTED_KEYS_CSV}."
            )

        val savedSettings = settingsRepository.getSettings()
        val (location, usedSaved) = resolveLocation(cityName, latitude, longitude, timeZoneId)
        val zoneId = safeZoneId(location.timeZoneId)
        val nowMillis = clockMillis()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val date = parseDateOrDefault(dateIso, today)
        val effectiveSeconds = includeSeconds ?: savedSettings.includeSeconds

        // Always include all 18 rows so querying a hidden row (e.g. imsak/doa) still succeeds.
        val querySettings = savedSettings.copy(
            visibleKeys = CalculationSettings.ALL_KEYS,
            includeSeconds = effectiveSeconds
        )

        val rows = prayerTimesRepository.getPrayerTimesForDate(
            date = date,
            location = location,
            settings = querySettings,
            nowMillis = nowMillis
        )
        val row = rows.firstOrNull { it.key == canonicalKey }
            ?: throw invalidArgError("Could not compute prayer '$canonicalKey'.")

        val isToday = (date == today)
        val isPassed = if (isToday) row.isPassed else date.isBefore(today)
        val isActive = isToday && row.isActive
        val remainingMillis = if (isToday && row.timestamp > nowMillis) row.timestamp - nowMillis else null
        val remainingText = remainingMillis?.let { TimeFormatter.formatRemainingText(it) }

        return SinglePrayerTimeResult(
            prayerKey = row.key,
            label = row.label,
            shortLabel = savedSettings.shortLabelFor(row.key, row.label),
            paramDisplay = row.paramDisplay,
            dateIso = date.toString(),
            persianDate = formatPersianNumericDate(date),
            cityName = location.cityName,
            timeZoneId = location.timeZoneId,
            latitude = location.latitude,
            longitude = location.longitude,
            includeSeconds = effectiveSeconds,
            timeAscii = PersianDigits.toAscii(row.timeFormatted),
            timeFormatted = row.timeFormatted,
            timestampMillis = row.timestamp,
            isPassed = isPassed,
            isActive = isActive,
            remainingMillis = remainingMillis,
            remainingText = remainingText,
            usedSavedLocation = usedSaved
        )
    }

    suspend fun getPrayerTimes(
        dateIso: String? = null,
        cityName: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        timeZoneId: String? = null,
        includeSeconds: Boolean? = null,
        visibleOnly: Boolean = true
    ): PrayerTimesResult {
        val savedSettings = settingsRepository.getSettings()
        val (location, usedSaved) = resolveLocation(cityName, latitude, longitude, timeZoneId)
        val zoneId = safeZoneId(location.timeZoneId)
        val nowMillis = clockMillis()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val date = parseDateOrDefault(dateIso, today)
        val effectiveSeconds = includeSeconds ?: savedSettings.includeSeconds

        val querySettings = savedSettings.copy(
            visibleKeys = if (visibleOnly) savedSettings.visibleKeys else CalculationSettings.ALL_KEYS,
            includeSeconds = effectiveSeconds
        )

        val rows = prayerTimesRepository.getPrayerTimesForDate(
            date = date,
            location = location,
            settings = querySettings,
            nowMillis = nowMillis
        )

        return PrayerTimesResult(
            dateIso = date.toString(),
            persianDate = formatPersianNumericDate(date),
            cityName = location.cityName,
            timeZoneId = location.timeZoneId,
            latitude = location.latitude,
            longitude = location.longitude,
            includeSeconds = effectiveSeconds,
            usedSavedLocation = usedSaved,
            rows = rows.map { it.toDto(savedSettings) }
        )
    }

    suspend fun getNextPrayer(primaryOnly: Boolean = false): NextPrayerResult {
        val location = settingsRepository.getLocation()
        val settings = settingsRepository.getSettings()
        val nowMillis = clockMillis()

        val info = prayerTimesRepository.getNextPrayerInfo(
            location = location,
            settings = settings,
            nowMillis = nowMillis,
            primaryOnly = primaryOnly
        )

        return NextPrayerResult(
            activePrayer = info.activePrayer?.toDto(settings),
            nextPrayer = info.nextPrayer.toDto(settings),
            remainingMillis = info.remainingMillis,
            remainingText = info.formattedCountdown,
            progressRatio = info.progressRatio.toDouble()
        )
    }

    fun listSupportedCities(): CityListResult = CityListResult(
        cities = IranianCity.entries.map { city ->
            CityInfoDto(
                code = city.name,
                persianName = city.persianName,
                englishName = city.englishName,
                latitude = city.latitude,
                longitude = city.longitude,
                altitude = city.altitude
            )
        }
    )

    private suspend fun resolveLocation(
        cityName: String?,
        latitude: Double?,
        longitude: Double?,
        timeZoneId: String?
    ): Pair<GeoLocation, Boolean> {
        val hasLat = latitude != null
        val hasLon = longitude != null
        if (hasLat != hasLon) {
            throw invalidArgError(
                "Both latitude and longitude must be provided together for coordinate lookup."
            )
        }

        if (latitude != null && longitude != null) {
            if (!latitude.isFinite() || latitude !in -90.0..90.0) {
                throw invalidArgError("Latitude must be between -90 and 90 degrees.")
            }
            if (!longitude.isFinite() || longitude !in -180.0..180.0) {
                throw invalidArgError("Longitude must be between -180 and 180 degrees.")
            }
            val resolvedTz = if (!timeZoneId.isNullOrBlank()) {
                try {
                    ZoneId.of(timeZoneId.trim()).id
                } catch (_: Exception) {
                    throw invalidArgError("Invalid IANA timezone ID '$timeZoneId'.")
                }
            } else {
                timeZoneResolver(latitude, longitude)
            }
            return GeoLocation(
                latitude = latitude,
                longitude = longitude,
                cityName = cityName?.trim()?.takeIf { it.isNotEmpty() } ?: "موقعیت سفارشی",
                timeZoneId = resolvedTz
            ) to false
        }

        if (!cityName.isNullOrBlank()) {
            val matched = IranianCity.findByName(cityName)
                ?: throw invalidArgError(
                    "City '$cityName' was not found in the built-in city list. Call listSupportedCities or pass latitude and longitude."
                )
            return matched.toGeoLocation() to false
        }

        return settingsRepository.getLocation() to true
    }

    private fun parseDateOrDefault(dateIso: String?, defaultDate: LocalDate): LocalDate {
        if (dateIso.isNullOrBlank()) return defaultDate
        return try {
            LocalDate.parse(dateIso.trim())
        } catch (_: DateTimeParseException) {
            throw invalidArgError(
                "Invalid dateIso '$dateIso'. Expected ISO-8601 format YYYY-MM-DD (e.g. 2026-12-20)."
            )
        }
    }

    private fun safeZoneId(id: String): ZoneId =
        runCatching { ZoneId.of(id) }.getOrDefault(ZoneId.systemDefault())

    private fun formatPersianNumericDate(date: LocalDate): String {
        val pd = PersianCalendarHelper.fromGregorian(date)
        return PersianDigits.toPersian(
            "%04d/%02d/%02d".format(pd.year, pd.month, pd.dayOfMonth)
        )
    }

    private fun PrayerRow.toDto(settings: CalculationSettings): PrayerRowDto = PrayerRowDto(
        key = key,
        label = label,
        shortLabel = settings.shortLabelFor(key, label),
        paramDisplay = paramDisplay,
        timeAscii = PersianDigits.toAscii(timeFormatted),
        timeFormatted = timeFormatted,
        timestampMillis = timestamp,
        category = category.name,
        isPrimary = isPrimary,
        isPassed = isPassed,
        isActive = isActive
    )
}
