package io.github.khajavi.praytime.astro

import org.praytime.Astronomy
import org.praytime.PrayTime
import org.praytime.RoundingMode
import org.praytime.TimeFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Geographic coordinates for astronomical calculations.
 */
data class GeoLocation(
    val latitude: Double,
    val longitude: Double
)

/**
 * Custom night start/end depression angles (degrees below horizon) for a night subdivision row.
 * A value of 0.0 represents sunset (for start) or sunrise (for end).
 */
data class NightBounds(
    val startAngle: Double = 0.0,
    val endAngle: Double = 19.5
)

/**
 * Calculation parameters and display options.
 * Matches intime.ir default settings.
 */
data class CalculationSettings(
    val imsakAngle: Double = 19.5,
    val fajrAngle: Double = 17.7,
    val sobhAngle: Double = 15.0,
    val pfsbhAngle: Double = 12.0,
    val maghrebAngle: Double = 4.5,
    val eshaAngle: Double = 13.0,
    val nightStartAngle: Double = 0.0,
    val nightEndAngle: Double = 19.5,
    val nightBounds: Map<String, NightBounds> = emptyMap(),
    val asr27Ratio: Double = 2.0 / 7.0,
    val asr47Ratio: Double = 4.0 / 7.0,
    val asr67Ratio: Double = 6.0 / 7.0,
    val asr1Ratio: Double = 1.0,
    val asr2Ratio: Double = 2.0,
    val showSeconds: Boolean = true,
    val showParameters: Boolean = true,
    val hiddenRows: Set<String> = emptySet()
)

/**
 * Result row for a single prayer event in the 18-row Iranian standard.
 */
data class PrayerRowResult(
    val key: String,
    val labelFa: String,
    val timestampSeconds: Long, // Epoch seconds (half-up rounded)
    val rawSeconds: Double,     // Exact floating-point seconds timestamp
    val formattedTime: String,  // Wall-clock time formatted ("HH:mm:ss" or "HH:mm")
    val parameterDisplay: String? // e.g. "\u200F۱۹٫۵°", "۲/۷", "مثل", "۱/۴"
)

/**
 * Metadata definition for one of the 18 rows.
 */
data class RowDefinition(
    val key: String,
    val labelFa: String,
    val kind: RowKind
)

enum class RowKind {
    ANGLE,
    ASR,
    FIXED,
    NIGHT
}

/**
 * Astronomical Calculation Engine implementing the Iranian 18-row standard (intime.ir),
 * based on Dr. Hamid Zarrabi-Zadeh's PrayTimes algorithm and USNO solar coordinates.
 */
class PrayTimeEngine(
    val zoneId: ZoneId = ZoneId.of("Asia/Tehran")
) {

    companion object {
        val DEFAULT_LOCATION = GeoLocation(latitude = 35.7021, longitude = 51.3957)

        val ROWS: List<RowDefinition> = listOf(
            RowDefinition("imsak", "امساک سحر", RowKind.ANGLE),
            RowDefinition("fajr", "اذان صبح", RowKind.ANGLE),
            RowDefinition("sobh", "نماز صبح", RowKind.ANGLE),
            RowDefinition("pfsbh", "پایان فضیلت صبح", RowKind.ANGLE),
            RowDefinition("sunrise", "طلوع آفتاب", RowKind.FIXED),
            RowDefinition("zohr", "ظهر", RowKind.FIXED),
            RowDefinition("asr27", "۲ قدم", RowKind.ASR),
            RowDefinition("asr47", "۴ قدم", RowKind.ASR),
            RowDefinition("asr67", "۶ قدم", RowKind.ASR),
            RowDefinition("asr1", "مثل", RowKind.ASR),
            RowDefinition("asr2", "مثلین", RowKind.ASR),
            RowDefinition("sunset", "غروب آفتاب", RowKind.FIXED),
            RowDefinition("maghreb", "مغرب", RowKind.ANGLE),
            RowDefinition("esha", "پایان فضیلت مغرب و شروع فضیلت عشاء", RowKind.ANGLE),
            RowDefinition("pmghrb", "پایان فضیلت مغرب برای مسافر", RowKind.NIGHT),
            RowDefinition("pfesha", "پایان فضیلت عشاء", RowKind.NIGHT),
            RowDefinition("nimshab", "نیمه‌شب", RowKind.NIGHT),
            RowDefinition("doa", "یک‌ششم نیمه‌دوم شب (انتهای زمان دعا)", RowKind.NIGHT)
        )

        private fun toPersianDigits(text: String): String {
            val builder = java.lang.StringBuilder(text.length)
            for (ch in text) {
                if (ch in '0'..'9') {
                    builder.append(('۰'.code + (ch - '0')).toChar())
                } else {
                    builder.append(ch)
                }
            }
            return builder.toString()
        }

        fun formatRowParam(key: String, kind: RowKind, settings: CalculationSettings): String? {
            return when (kind) {
                RowKind.ANGLE -> {
                    val angle = when (key) {
                        "imsak" -> settings.imsakAngle
                        "fajr" -> settings.fajrAngle
                        "sobh" -> settings.sobhAngle
                        "pfsbh" -> settings.pfsbhAngle
                        "maghreb" -> settings.maghrebAngle
                        "esha" -> settings.eshaAngle
                        else -> null
                    }
                    if (angle != null) {
                        val formatted = if (angle % 1.0 == 0.0) {
                            angle.toLong().toString()
                        } else {
                            angle.toString().replace('.', '٫')
                        }
                        "\u200F${toPersianDigits(formatted)}°"
                    } else null
                }
                RowKind.ASR -> {
                    when (key) {
                        "asr27" -> "۲/۷"
                        "asr47" -> "۴/۷"
                        "asr67" -> "۶/۷"
                        "asr1" -> "مثل"
                        "asr2" -> "مثلین"
                        else -> null
                    }
                }
                RowKind.NIGHT -> {
                    when (key) {
                        "pmghrb" -> "۱/۴"
                        "pfesha" -> "۱/۳"
                        "nimshab" -> "۱/۲"
                        "doa" -> "۷/۱۲"
                        else -> null
                    }
                }
                RowKind.FIXED -> null
            }
        }
    }

    /**
     * Instantiates a preconfigured [PrayTime] instance from the praytime-kt library
     * (https://github.com/khajavi/praytime-kt) preconfigured for the Tehran method.
     */
    fun createPrayTime(
        location: GeoLocation,
        adjust: Map<String, Any>? = null
    ): PrayTime {
        val pt = PrayTime("Tehran")
            .location(location.latitude, location.longitude)
            .timezone(zoneId.id)
            .round(RoundingMode.NONE)
            .format(TimeFormat.FormatSec)
        if (adjust != null) {
            pt.adjust(adjust)
        }
        return pt
    }

    /**
     * Computes raw floating-point epoch second timestamps for all 18 rows.
     */
    fun computeRawSeconds(
        location: GeoLocation,
        date: LocalDate,
        settings: CalculationSettings = CalculationSettings()
    ): Map<String, Double> {
        val lat = location.latitude
        val lon = location.longitude

        val utcMidnightMs = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val nextDate = date.plusDays(1)
        val nextUtcMidnightMs = nextDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        fun toSec(localSolarHours: Double, midnightMs: Long): Double {
            return SolarCoordinates.toEpochSecond(localSolarHours, midnightMs, lon).toDouble()
        }

        val raw = mutableMapOf<String, Double>()

        // 1. Dawn twilight rows (direction = -1, seed = 5.0 hours)
        raw["imsak"] = toSec(
            SolarCoordinates.angleTime(settings.imsakAngle, 5.0, -1, utcMidnightMs, lat, lon),
            utcMidnightMs
        )
        raw["fajr"] = toSec(
            SolarCoordinates.angleTime(settings.fajrAngle, 5.0, -1, utcMidnightMs, lat, lon),
            utcMidnightMs
        )
        raw["sobh"] = toSec(
            SolarCoordinates.angleTime(settings.sobhAngle, 5.0, -1, utcMidnightMs, lat, lon),
            utcMidnightMs
        )
        raw["pfsbh"] = toSec(
            SolarCoordinates.angleTime(settings.pfsbhAngle, 5.0, -1, utcMidnightMs, lat, lon),
            utcMidnightMs
        )

        // 2. Sunrise (direction = -1, seed = 6.0 hours, horizon = 0.833°)
        raw["sunrise"] = toSec(
            SolarCoordinates.angleTime(SolarCoordinates.HORIZON, 6.0, -1, utcMidnightMs, lat, lon),
            utcMidnightMs
        )

        // 3. Solar Transit / Dhuhr (seed = 12.0 hours)
        raw["zohr"] = toSec(
            SolarCoordinates.midDay(utcMidnightMs, 12.0, lon),
            utcMidnightMs
        )

        // 4. Asr shadow ratio events (direction = +1, seed = 13.0 hours)
        raw["asr27"] = toSec(
            SolarCoordinates.angleTime(
                SolarCoordinates.asrAngle(settings.asr27Ratio, 13.0, utcMidnightMs, lat, lon),
                13.0, 1, utcMidnightMs, lat, lon
            ),
            utcMidnightMs
        )
        raw["asr47"] = toSec(
            SolarCoordinates.angleTime(
                SolarCoordinates.asrAngle(settings.asr47Ratio, 13.0, utcMidnightMs, lat, lon),
                13.0, 1, utcMidnightMs, lat, lon
            ),
            utcMidnightMs
        )
        raw["asr67"] = toSec(
            SolarCoordinates.angleTime(
                SolarCoordinates.asrAngle(settings.asr67Ratio, 13.0, utcMidnightMs, lat, lon),
                13.0, 1, utcMidnightMs, lat, lon
            ),
            utcMidnightMs
        )
        raw["asr1"] = toSec(
            SolarCoordinates.angleTime(
                SolarCoordinates.asrAngle(settings.asr1Ratio, 13.0, utcMidnightMs, lat, lon),
                13.0, 1, utcMidnightMs, lat, lon
            ),
            utcMidnightMs
        )
        raw["asr2"] = toSec(
            SolarCoordinates.angleTime(
                SolarCoordinates.asrAngle(settings.asr2Ratio, 13.0, utcMidnightMs, lat, lon),
                13.0, 1, utcMidnightMs, lat, lon
            ),
            utcMidnightMs
        )

        // 5. Sunset (direction = +1, seed = 18.0 hours, horizon = 0.833°)
        val sunsetSec = toSec(
            SolarCoordinates.angleTime(SolarCoordinates.HORIZON, 18.0, 1, utcMidnightMs, lat, lon),
            utcMidnightMs
        )
        raw["sunset"] = sunsetSec

        // 6. Dusk twilight rows (direction = +1, seed = 18.0 hours)
        raw["maghreb"] = toSec(
            SolarCoordinates.angleTime(settings.maghrebAngle, 18.0, 1, utcMidnightMs, lat, lon),
            utcMidnightMs
        )
        raw["esha"] = toSec(
            SolarCoordinates.angleTime(settings.eshaAngle, 18.0, 1, utcMidnightMs, lat, lon),
            utcMidnightMs
        )

        // 7. Shia Night Subdivisions (supports per-row start/end depression angles)
        val nightStartCache = mutableMapOf<Double, Double>()
        val nightEndCache = mutableMapOf<Double, Double>()

        fun resolveNightStart(angle: Double): Double = nightStartCache.getOrPut(angle) {
            if (angle == 0.0) {
                sunsetSec
            } else {
                toSec(
                    SolarCoordinates.angleTime(angle, 18.0, 1, utcMidnightMs, lat, lon),
                    utcMidnightMs
                )
            }
        }

        fun resolveNightEnd(angle: Double): Double = nightEndCache.getOrPut(angle) {
            if (angle == 0.0) {
                toSec(
                    SolarCoordinates.angleTime(SolarCoordinates.HORIZON, 6.0, -1, nextUtcMidnightMs, lat, lon),
                    nextUtcMidnightMs
                )
            } else {
                toSec(
                    SolarCoordinates.angleTime(angle, 5.0, -1, nextUtcMidnightMs, lat, lon),
                    nextUtcMidnightMs
                )
            }
        }

        fun computeNightFraction(key: String, fraction: Double): Double {
            val bounds = settings.nightBounds[key]
                ?: NightBounds(settings.nightStartAngle, settings.nightEndAngle)
            val start = resolveNightStart(bounds.startAngle)
            val end = resolveNightEnd(bounds.endAngle)
            return start + (end - start) * fraction
        }

        raw["pmghrb"] = computeNightFraction("pmghrb", 0.25)
        raw["pfesha"] = computeNightFraction("pfesha", 1.0 / 3.0)
        raw["nimshab"] = computeNightFraction("nimshab", 0.5)
        raw["doa"] = computeNightFraction("doa", 7.0 / 12.0)

        return raw
    }

    /**
     * Formats an epoch timestamp in seconds to wall-clock time in the given [zoneId]
     * (defaults to the engine's configured [PrayTimeEngine.zoneId]).
     * When [withSeconds] is true: "HH:mm:ss" using half-up rounded second.
     * When [withSeconds] is false: "HH:mm" using half-up rounded minute.
     */
    fun formatWallClockTime(
        seconds: Double,
        withSeconds: Boolean,
        zoneId: ZoneId = this.zoneId
    ): String {
        return if (withSeconds) {
            val roundedSec = Rounding.halfUpSecond(seconds)
            val dt = Instant.ofEpochSecond(roundedSec).atZone(zoneId)
            dt.format(DateTimeFormatter.ofPattern("HH:mm:ss"))
        } else {
            val roundedMin = Rounding.halfUpMinute(seconds)
            val dt = Instant.ofEpochSecond(roundedMin * 60L).atZone(zoneId)
            dt.format(DateTimeFormatter.ofPattern("HH:mm"))
        }
    }

    /**
     * Formats all 18 rows into a map of key -> wall-clock string (e.g. "04:48:03" or "04:48").
     */
    fun computeFormattedMap(
        location: GeoLocation,
        date: LocalDate,
        settings: CalculationSettings = CalculationSettings(),
        withSeconds: Boolean = settings.showSeconds,
        zoneId: ZoneId = this.zoneId
    ): Map<String, String> {
        val raw = computeRawSeconds(location, date, settings)
        return raw.mapValues { (_, sec) -> formatWallClockTime(sec, withSeconds, zoneId) }
    }

    /**
     * Computes the complete 18-row results in display order with metadata, formatted strings,
     * and parameter representations.
     */
    fun computeDay(
        location: GeoLocation = DEFAULT_LOCATION,
        date: LocalDate = LocalDate.now(this.zoneId),
        settings: CalculationSettings = CalculationSettings(),
        zoneId: ZoneId = this.zoneId
    ): List<PrayerRowResult> {
        val raw = computeRawSeconds(location, date, settings)
        val withSeconds = settings.showSeconds

        return ROWS
            .filter { it.key !in settings.hiddenRows }
            .map { rowDef ->
                val rawSec = raw[rowDef.key] ?: 0.0
                val roundedSec = Rounding.halfUpSecond(rawSec)
                val formattedTime = formatWallClockTime(rawSec, withSeconds, zoneId)
                val param = if (settings.showParameters) {
                    formatRowParam(rowDef.key, rowDef.kind, settings)
                } else null

                PrayerRowResult(
                    key = rowDef.key,
                    labelFa = rowDef.labelFa,
                    timestampSeconds = roundedSec,
                    rawSeconds = rawSec,
                    formattedTime = formattedTime,
                    parameterDisplay = param
                )
            }
    }
}
