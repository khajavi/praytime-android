package io.github.khajavi.praytime.astro

import org.praytime.Astronomy
import org.praytime.J2000_OFFSET

/**
 * Result of solar position computation: declination angle (degrees) and equation of time (hours).
 */
data class SunPosition(
    val declination: Double,
    val equationOfTime: Double
)

/**
 * Solar coordinate bridge delegating to org.praytime.Astronomy from praytime-kt
 * (https://github.com/khajavi/praytime-kt).
 * Computes solar declination, equation of time, solar transit, hour angle crossings,
 * and Asr shadow geometry with exact double precision.
 */
object SolarCoordinates {

    /** Sunrise/Sunset true horizon depression angle (0.833° for refraction and semi-diameter). */
    const val HORIZON: Double = 0.833

    /** Days between Unix epoch (1970-01-01) and J2000.0 epoch (2000-01-01 12:00 TT). */
    const val J2000_OFFSET_DAYS: Double = J2000_OFFSET

    /** Milliseconds in a solar day. */
    const val MS_PER_DAY: Double = 86_400_000.0

    /**
     * Julian Day offset D from J2000.0 epoch via praytime-kt formula.
     */
    fun julianOffset(utcMidnightMs: Long, localSolarHours: Double, longitude: Double): Double {
        return utcMidnightMs / MS_PER_DAY - J2000_OFFSET_DAYS + localSolarHours / 24.0 - longitude / 360.0
    }

    /**
     * Computes the Sun's declination (in degrees) and equation of time (in hours) via praytime-kt.
     */
    fun sunPosition(utcMidnightMs: Long, localSolarHours: Double, longitude: Double): SunPosition {
        val sp = Astronomy.sunPosition(utcMidnightMs, localSolarHours, longitude)
        return SunPosition(sp.declination, sp.equation)
    }

    /**
     * Computes local solar midday (Dhuhr / solar transit) in local solar hours via praytime-kt.
     */
    fun midDay(utcMidnightMs: Long, localSolarHours: Double, longitude: Double): Double {
        return Astronomy.midDay(utcMidnightMs, localSolarHours, longitude)
    }

    /**
     * Computes the local solar time when the Sun reaches a specific altitude angle relative to the horizon
     * via praytime-kt.
     */
    fun angleTime(
        altitudeAngle: Double,
        localSolarHours: Double,
        direction: Int = 1,
        utcMidnightMs: Long,
        latitude: Double,
        longitude: Double
    ): Double {
        return Astronomy.angleTime(altitudeAngle, localSolarHours, direction, utcMidnightMs, latitude, longitude)
    }

    /**
     * Computes the Sun's altitude angle for a given gnomon shadow ratio via praytime-kt.
     */
    fun asrAngle(
        shadowRatio: Double,
        localSolarHours: Double,
        utcMidnightMs: Long,
        latitude: Double,
        longitude: Double
    ): Double {
        return Astronomy.asrAngle(shadowRatio.toString(), localSolarHours, utcMidnightMs, latitude, longitude)
    }

    /**
     * Converts a local solar hour value into a Unix epoch timestamp in seconds.
     */
    fun toEpochSecond(localSolarHours: Double, utcMidnightMs: Long, longitude: Double): Long {
        val localMs = (localSolarHours - longitude / 15.0) * 3_600_000.0
        val timestampMs = utcMidnightMs + kotlin.math.floor(localMs).toLong()
        return kotlin.math.floor(timestampMs / 1000.0).toLong()
    }
}
