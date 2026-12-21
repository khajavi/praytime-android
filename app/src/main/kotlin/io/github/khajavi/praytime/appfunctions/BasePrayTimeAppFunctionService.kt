package io.github.khajavi.praytime.appfunctions

import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import io.github.khajavi.praytime.PrayTimeApplication

/**
 * Android AppFunctions service entry point exposing prayer time queries and settings
 * to on-device AI assistants (such as Gemini) on Android 16+ (API 36+).
 *
 * KSP generates the concrete `PrayTimeAppFunctionService` class and
 * `assets/praytime_app_function_service.xml` schema file at compile time.
 */
@RequiresApi(36)
@AppFunctionServiceEntryPoint(
    serviceName = "PrayTimeAppFunctionService",
    appFunctionXmlFileName = "praytime_app_function_service"
)
abstract class BasePrayTimeAppFunctionService : AppFunctionService() {

    private val prayerAppFunctions: PrayerTimesAppFunctions
        get() = (application as PrayTimeApplication).container.prayerTimesAppFunctions

    private val settingsAppFunctions: SettingsAppFunctions
        get() = (application as PrayTimeApplication).container.settingsAppFunctions

    /**
     * Returns the time of a single prayer event for a date and location.
     *
     * Use this function for direct questions like "When is Maghrib?", "What time is Fajr tomorrow?",
     * "When is Maghrib in Mashhad?", "How long until midnight?", or "اذان مغرب کی هست؟".
     * Passing `cityName` or coordinates performs a read-only calculation and does not change the saved location.
     *
     * @param prayerKey Canonical prayer key or English/Persian alias (e.g. `maghrib`, `maghreb`, `fajr`, `sobh`, `zohr`, `dhuhr`, `sunrise`, `sunset`, `isha`, `esha`, `midnight`, `nimshab`, `imsak`, `doa`, `مغرب`, `اذان صبح`, `ظهر`, `نیمه‌شب`).
     * @param dateIso Optional Gregorian ISO date in `YYYY-MM-DD` format. Defaults to today in the effective location's timezone.
     * @param cityName Optional built-in Iranian city name (English or Persian, e.g. `Mashhad`, `مشهد`) for a one-off read-only lookup. Ignored if both `latitude` and `longitude` are provided.
     * @param latitude Optional decimal latitude (`-90` to `90`) for a one-off read-only lookup. Must be provided together with `longitude`.
     * @param longitude Optional decimal longitude (`-180` to `180`) for a one-off read-only lookup. Must be provided together with `latitude`.
     * @param timeZoneId Optional IANA timezone ID (e.g. `Asia/Baghdad`, `Europe/London`) used with custom coordinates. Automatically resolved if omitted.
     * @param includeSeconds Optional override for whether seconds (`HH:mm:ss`) are included. Defaults to the app setting.
     * @return Detailed single prayer time result including both ASCII (`timeAscii`) and Persian (`timeFormatted`) times, Persian date, status flags, and remaining time when upcoming today.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getPrayerTime(
        prayerKey: String,
        dateIso: String? = null,
        cityName: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        timeZoneId: String? = null,
        includeSeconds: Boolean? = null
    ): SinglePrayerTimeResult = prayerAppFunctions.getPrayerTime(
        prayerKey = prayerKey,
        dateIso = dateIso,
        cityName = cityName,
        latitude = latitude,
        longitude = longitude,
        timeZoneId = timeZoneId,
        includeSeconds = includeSeconds
    )

    /**
     * Returns the full-day prayer times table for a date and location.
     *
     * Use this when the user asks for today's or another day's complete prayer schedule.
     *
     * @param dateIso Optional Gregorian ISO date in `YYYY-MM-DD` format. Defaults to today in the effective location's timezone.
     * @param cityName Optional built-in Iranian city name (English or Persian) for a read-only override.
     * @param latitude Optional decimal latitude (`-90` to `90`) for a read-only override. Must be provided with `longitude`.
     * @param longitude Optional decimal longitude (`-180` to `180`) for a read-only override. Must be provided with `latitude`.
     * @param timeZoneId Optional IANA timezone ID used with custom coordinates. Automatically resolved if omitted.
     * @param includeSeconds Optional override for seconds display (`HH:mm:ss` vs `HH:mm`).
     * @param visibleOnly When true, returns only rows currently enabled for display in the app; when false, returns all 18 rows.
     * @return Full-day prayer schedule with ASCII and Persian formatted times and metadata.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getPrayerTimes(
        dateIso: String? = null,
        cityName: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        timeZoneId: String? = null,
        includeSeconds: Boolean? = null,
        visibleOnly: Boolean = true
    ): PrayerTimesResult = prayerAppFunctions.getPrayerTimes(
        dateIso = dateIso,
        cityName = cityName,
        latitude = latitude,
        longitude = longitude,
        timeZoneId = timeZoneId,
        includeSeconds = includeSeconds,
        visibleOnly = visibleOnly
    )

    /**
     * Returns the currently active prayer and next upcoming prayer with countdown duration.
     *
     * Use this for questions like "What is my next prayer?" or "How long until the next prayer?".
     *
     * @param primaryOnly When true, considers only the 6 primary prayer boundaries (`fajr`, `sunrise`, `zohr`, `sunset`, `maghreb`, `nimshab`).
     * @return Active prayer, next prayer, remaining duration, and interval progress ratio.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getNextPrayer(
        primaryOnly: Boolean = false
    ): NextPrayerResult = prayerAppFunctions.getNextPrayer(primaryOnly = primaryOnly)

    /**
     * Lists all 29 built-in Iranian city presets supported by the app.
     *
     * @return List of supported Iranian cities with Persian/English names, coordinates, and altitude.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun listSupportedCities(): CityListResult = prayerAppFunctions.listSupportedCities()

    /**
     * Reads the app's current saved location, display preferences, and per-key settings for all 18 prayer times.
     *
     * @return Complete settings snapshot including coordinates, timezone, angles, night bounds, labels, and visibility flags.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getSettings(): SettingsSnapshotResult = settingsAppFunctions.getSettings()

    /**
     * Updates the saved calculation city to one of the 29 built-in Iranian city presets.
     *
     * Persists the change, updates the companion app reactively, refreshes home-screen widgets, and reschedules boundary alarms.
     *
     * @param cityName City name in English, Persian, or enum code (e.g. `Mashhad`, `مشهد`, `Isfahan`, `Shiraz`, `Tabriz`, `Tehran`).
     * @return Confirmation result with the saved location and timezone.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun setCityLocation(
        cityName: String
    ): LocationUpdateResult = settingsAppFunctions.setCityLocation(cityName = cityName)

    /**
     * Updates the saved calculation location using custom geographic coordinates.
     *
     * Automatically resolves the IANA timezone if `timeZoneId` is omitted.
     *
     * @param latitude Decimal latitude between `-90` and `90`.
     * @param longitude Decimal longitude between `-180` and `180`.
     * @param cityName Optional display name for the custom location (e.g. `Najaf`, `London`).
     * @param timeZoneId Optional IANA timezone ID (e.g. `Asia/Baghdad`, `Europe/London`). Auto-resolved if omitted.
     * @return Confirmation result with the saved coordinates and resolved timezone.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun setCoordinatesLocation(
        latitude: Double,
        longitude: Double,
        cityName: String? = null,
        timeZoneId: String? = null
    ): LocationUpdateResult = settingsAppFunctions.setCoordinatesLocation(
        latitude = latitude,
        longitude = longitude,
        cityName = cityName,
        timeZoneId = timeZoneId
    )

    /**
     * Updates one or more settings for a single prayer key among the 18 supported rows.
     *
     * Only pass parameters applicable to the specified key: depression angle for `imsak`, `fajr`, `sobh`, `pfsbh`, `maghreb`, `esha`;
     * night start/end angles for `pmghrb`, `pfesha`, `nimshab`, `doa`; and `asrShadowRatio` for `asr27`.
     *
     * @param key Canonical prayer key or alias (e.g. `fajr`, `maghreb`, `nimshab`, `asr27`).
     * @param angleDegrees Optional solar depression angle in degrees below horizon (`0.0` to `25.0`).
     * @param customLabel Optional custom short label shown in compact views and widgets. Pass an empty string to restore default.
     * @param visibleInApp Optional visibility toggle for the companion app.
     * @param visibleInWidget Optional visibility toggle for the home-screen widget (at least one widget row must remain visible).
     * @param nightStartAngle Optional night start depression angle (`0.0` = sunset, range `0.0` to `25.0`) for night rows only.
     * @param nightEndAngle Optional night end depression angle (`0.0` = sunrise, range `0.0` to `25.0`) for night rows only.
     * @param asrShadowRatio Optional Asr shadow ratio (`0.1` to `5.0`) for key `asr27` only.
     * @return Confirmation message and updated settings snapshot.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun updatePrayerKeySettings(
        key: String,
        angleDegrees: Double? = null,
        customLabel: String? = null,
        visibleInApp: Boolean? = null,
        visibleInWidget: Boolean? = null,
        nightStartAngle: Double? = null,
        nightEndAngle: Double? = null,
        asrShadowRatio: Double? = null
    ): SettingsUpdateResult = settingsAppFunctions.updatePrayerKeySettings(
        key = key,
        angleDegrees = angleDegrees,
        customLabel = customLabel,
        visibleInApp = visibleInApp,
        visibleInWidget = visibleInWidget,
        nightStartAngle = nightStartAngle,
        nightEndAngle = nightEndAngle,
        asrShadowRatio = asrShadowRatio
    )

    /**
     * Applies a quick visibility preset to the home-screen widget.
     *
     * @param preset Preset name: `DEFAULT` (7 rows: sobh, pfsbh, zohr, asr27, sunset, maghreb, esha), `COMPACT` (4 rows: fajr, sunrise, zohr, maghreb), or `ALL` (all 18 rows).
     * @return Confirmation message and updated settings snapshot.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun setWidgetRowsPreset(
        preset: String
    ): SettingsUpdateResult = settingsAppFunctions.setWidgetRowsPreset(preset = preset)

    /**
     * Enables or disables displaying seconds (`HH:mm:ss` vs `HH:mm`) in the companion app.
     *
     * @param enabled True to display seconds, false for minute-level display.
     * @return Confirmation message and updated settings snapshot.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun setIncludeSeconds(
        enabled: Boolean
    ): SettingsUpdateResult = settingsAppFunctions.setIncludeSeconds(enabled = enabled)

    /**
     * Resets a single prayer key's custom label, angle, shadow ratio, or night boundaries back to default values.
     *
     * Safeguarded: does nothing unless `confirm` is true.
     *
     * @param key Canonical prayer key or alias to reset.
     * @param confirm Must be true to execute the reset. If false, returns a confirmation-required message without modifying settings.
     * @return Result indicating whether the reset ran and the current settings snapshot.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun resetPrayerKeyToDefault(
        key: String,
        confirm: Boolean = false
    ): SettingsUpdateResult = settingsAppFunctions.resetPrayerKeyToDefault(
        key = key,
        confirm = confirm
    )

    /**
     * Resets all calculation settings, custom labels, and visibility preferences back to defaults while preserving the saved location.
     *
     * Safeguarded destructive action: does nothing unless `confirm` is explicitly set to true.
     *
     * @param confirm Must be true to execute the reset. If false, returns a confirmation-required message without wiping settings.
     * @return Result indicating whether the reset ran and the current settings snapshot.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun resetSettings(
        confirm: Boolean = false
    ): SettingsUpdateResult = settingsAppFunctions.resetSettings(confirm = confirm)
}
