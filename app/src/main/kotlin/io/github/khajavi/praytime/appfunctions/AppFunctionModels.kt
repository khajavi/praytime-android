package io.github.khajavi.praytime.appfunctions

import androidx.appfunctions.AppFunctionSerializable

/**
 * A single computed prayer time row returned by [PrayerTimesAppFunctions].
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class PrayerRowDto(
    /** Canonical prayer key (e.g. `imsak`, `fajr`, `sobh`, `pfsbh`, `sunrise`, `zohr`, `asr27`, `sunset`, `maghreb`, `esha`, `nimshab`, `doa`). */
    val key: String,
    /** Display label in Persian (includes user's custom label override if configured). */
    val label: String,
    /** Short label used in compact views and widgets (e.g. `صبح`, `مغرب`, `۲ق`). */
    val shortLabel: String,
    /** Optional astronomical parameter text (e.g. depression angle or shadow ratio). */
    val paramDisplay: String?,
    /** Wall-clock time using ASCII digits (`HH:mm` or `HH:mm:ss`, 24-hour format) in the location's local timezone. */
    val timeAscii: String,
    /** Wall-clock time formatted with Persian digits (`HH:mm` or `HH:mm:ss`, 24-hour format). */
    val timeFormatted: String,
    /** Unix epoch timestamp in milliseconds for this prayer event. */
    val timestampMillis: Long,
    /** Category grouping name (`DAWN`, `NOON`, `DUSK`, or `NIGHT`). */
    val category: String,
    /** Whether this event is one of the primary prayer boundaries. */
    val isPrimary: Boolean,
    /** Whether this prayer event has already passed relative to current time. */
    val isPassed: Boolean,
    /** Whether this prayer event is the currently active window. */
    val isActive: Boolean
)

/**
 * Result for a direct single-prayer query such as "When is Maghrib?".
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class SinglePrayerTimeResult(
    /** Canonical resolved prayer key (e.g. `maghreb`, `fajr`, `zohr`, `nimshab`). */
    val prayerKey: String,
    /** Full Persian label for this prayer time. */
    val label: String,
    /** Short label used in widgets and compact displays. */
    val shortLabel: String,
    /** Optional astronomical parameter display (e.g. depression angle or shadow ratio). */
    val paramDisplay: String?,
    /** Gregorian ISO date (`YYYY-MM-DD`) evaluated in the location's timezone. */
    val dateIso: String,
    /** Persian (Jalali) calendar date string (e.g. `۱۴۰۵/۰۹/۲۹`). */
    val persianDate: String,
    /** City or location display name used for calculation. */
    val cityName: String,
    /** IANA timezone identifier used to format the local time (e.g. `Asia/Tehran`, `Asia/Baghdad`). */
    val timeZoneId: String,
    /** Geographic latitude in decimal degrees. */
    val latitude: Double,
    /** Geographic longitude in decimal degrees. */
    val longitude: Double,
    /** Whether seconds are included in the formatted time. */
    val includeSeconds: Boolean,
    /** Wall-clock time using ASCII digits (`HH:mm` or `HH:mm:ss`, 24-hour format). Prefer this when converting to 12-hour format or speaking aloud. */
    val timeAscii: String,
    /** Wall-clock time formatted with Persian digits. */
    val timeFormatted: String,
    /** Unix epoch timestamp in milliseconds for this prayer event. */
    val timestampMillis: Long,
    /** Whether this prayer time has already passed (meaningful for today's date). */
    val isPassed: Boolean,
    /** Whether this prayer time is the currently active prayer period. */
    val isActive: Boolean,
    /** Milliseconds remaining until this prayer time if it is upcoming today; null otherwise. */
    val remainingMillis: Long?,
    /** Human-readable Persian remaining duration text if upcoming today; null otherwise. */
    val remainingText: String?,
    /** True when the user's saved location was used; false when a read-only city or coordinate override was supplied. */
    val usedSavedLocation: Boolean
)

/**
 * Full-day prayer times response for a date and location.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class PrayerTimesResult(
    /** Gregorian ISO date (`YYYY-MM-DD`). */
    val dateIso: String,
    /** Persian (Jalali) calendar date string. */
    val persianDate: String,
    /** City or location display name. */
    val cityName: String,
    /** IANA timezone identifier used for formatting local times. */
    val timeZoneId: String,
    /** Geographic latitude in decimal degrees. */
    val latitude: Double,
    /** Geographic longitude in decimal degrees. */
    val longitude: Double,
    /** Whether seconds are included in the formatted times. */
    val includeSeconds: Boolean,
    /** True when the user's saved location was used; false when a read-only override was supplied. */
    val usedSavedLocation: Boolean,
    /** Ordered prayer time rows for the requested day. */
    val rows: List<PrayerRowDto>
)

/**
 * Upcoming prayer countdown information based on the user's saved location and settings.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class NextPrayerResult(
    /** Currently active prayer event, if available. */
    val activePrayer: PrayerRowDto?,
    /** Next upcoming prayer event. */
    val nextPrayer: PrayerRowDto,
    /** Milliseconds remaining until [nextPrayer]. */
    val remainingMillis: Long,
    /** Human-readable Persian remaining duration string. */
    val remainingText: String,
    /** Progress ratio between 0.0 and 1.0 from [activePrayer] to [nextPrayer]. */
    val progressRatio: Double
)

/**
 * Built-in Iranian city metadata entry.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class CityInfoDto(
    /** Enum code (e.g. `TEHRAN`, `MASHHAD`). */
    val code: String,
    /** Persian city name (e.g. `تهران`). */
    val persianName: String,
    /** English city name (e.g. `Tehran`). */
    val englishName: String,
    /** Geographic latitude in decimal degrees. */
    val latitude: Double,
    /** Geographic longitude in decimal degrees. */
    val longitude: Double,
    /** Elevation in meters above sea level. */
    val altitude: Double
)

/**
 * Result containing all built-in Iranian city presets.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class CityListResult(
    /** Supported Iranian city presets. */
    val cities: List<CityInfoDto>
)

/**
 * Configuration snapshot for a single prayer key among the 18 supported rows.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class PrayerKeyConfigDto(
    /** Canonical prayer key. */
    val key: String,
    /** Full Persian label. */
    val label: String,
    /** Effective short label used in widgets/headers (custom label or default). */
    val shortLabel: String,
    /** Category grouping name (`DAWN`, `NOON`, `DUSK`, or `NIGHT`). */
    val category: String,
    /** Whether this row is visible inside the companion app. */
    val visibleInApp: Boolean,
    /** Whether this row is visible on the home-screen widget. */
    val visibleInWidget: Boolean,
    /** Depression angle in degrees below horizon for angle-based rows; null otherwise. */
    val angleDegrees: Double?,
    /** Night start depression angle (`0.0` = sunset) for night rows; null otherwise. */
    val nightStartAngle: Double?,
    /** Night end depression angle (`0.0` = sunrise) for night rows; null otherwise. */
    val nightEndAngle: Double?,
    /** Shadow ratio for editable key `asr27`; null for other keys. */
    val asrShadowRatio: Double?
)

/**
 * Complete snapshot of saved location and calculation settings.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class SettingsSnapshotResult(
    /** Saved location display name. */
    val cityName: String,
    /** Saved latitude in decimal degrees. */
    val latitude: Double,
    /** Saved longitude in decimal degrees. */
    val longitude: Double,
    /** Saved IANA timezone ID. */
    val timeZoneId: String,
    /** Whether seconds (`HH:mm:ss`) are shown in the app. */
    val includeSeconds: Boolean,
    /** Asr shadow ratio configured for `asr27`. */
    val asrShadowRatio: Double,
    /** Per-key configuration for all 18 prayer times. */
    val keys: List<PrayerKeyConfigDto>
)

/**
 * Structured result returned after updating the saved location.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class LocationUpdateResult(
    /** Whether the location was updated successfully. */
    val success: Boolean,
    /** Saved city or custom location name. */
    val cityName: String,
    /** Saved latitude in decimal degrees. */
    val latitude: Double,
    /** Saved longitude in decimal degrees. */
    val longitude: Double,
    /** Resolved IANA timezone ID. */
    val timeZoneId: String,
    /** Confirmation message describing the updated location. */
    val message: String
)

/**
 * Structured result returned after updating or resetting calculation settings.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class SettingsUpdateResult(
    /** Whether the requested change was applied. */
    val success: Boolean,
    /** Updated prayer key or setting identifier, if applicable. */
    val updatedKey: String?,
    /** Human-readable confirmation or safeguard explanation. */
    val message: String,
    /** Updated settings snapshot. */
    val settings: SettingsSnapshotResult
)
