package ir.intime.praytime.astro

/**
 * Result of solar position computation: declination angle (degrees) and equation of time (hours).
 */
data class SunPosition(
    val declination: Double,
    val equationOfTime: Double
)

/**
 * US Naval Observatory (USNO) approximate solar coordinate engine.
 * Computes solar declination, equation of time, solar transit, hour angle crossings,
 * and Asr shadow geometry with exact double precision.
 */
object SolarCoordinates {

    /** Sunrise/Sunset true horizon depression angle (0.833° for refraction and semi-diameter). */
    const val HORIZON: Double = 0.833

    /** Days between Unix epoch (1970-01-01) and J2000.0 epoch (2000-01-01 12:00 TT). */
    const val J2000_OFFSET: Double = 10957.5 // 2451545.0 - 2440587.5

    /** Milliseconds in a solar day. */
    const val MS_PER_DAY: Double = 86_400_000.0

    /**
     * Julian Day offset D from J2000.0 epoch.
     *
     * D = utcMidnightMs / 86400000.0 - 10957.5 + localSolarHours / 24.0 - longitude / 360.0
     *
     * @param utcMidnightMs UTC midnight of the target day in epoch milliseconds.
     * @param localSolarHours Fractional local solar time in hours (e.g. 12.0 for noon).
     * @param longitude Observer longitude in decimal degrees East.
     */
    fun julianOffset(utcMidnightMs: Long, localSolarHours: Double, longitude: Double): Double {
        return utcMidnightMs / MS_PER_DAY - J2000_OFFSET + localSolarHours / 24.0 - longitude / 360.0
    }

    /**
     * Computes the Sun's declination (in degrees) and equation of time (in hours).
     *
     * @param utcMidnightMs UTC midnight of the target day in epoch milliseconds.
     * @param localSolarHours Seed local solar time in hours.
     * @param longitude Observer longitude in decimal degrees East.
     */
    fun sunPosition(utcMidnightMs: Long, localSolarHours: Double, longitude: Double): SunPosition {
        val d = julianOffset(utcMidnightMs, localSolarHours, longitude)

        val g = Trig.mod(357.529 + 0.98560028 * d, 360.0) // Mean solar anomaly M
        val q = Trig.mod(280.459 + 0.98564736 * d, 360.0) // Mean solar longitude q
        val l = Trig.mod(q + 1.915 * Trig.sinDeg(g) + 0.020 * Trig.sinDeg(2.0 * g), 360.0) // Apparent ecliptic longitude L
        val e = 23.439 - 0.00000036 * d // Obliquity of ecliptic epsilon
        val ra = Trig.mod(Trig.atan2Deg(Trig.cosDeg(e) * Trig.sinDeg(l), Trig.cosDeg(l)) / 15.0, 24.0) // Right ascension (hours)

        val declination = Trig.asinDeg(Trig.sinDeg(e) * Trig.sinDeg(l))
        val equationOfTime = q / 15.0 - ra

        return SunPosition(declination, equationOfTime)
    }

    /**
     * Computes local solar midday (Dhuhr / solar transit) in local solar hours.
     *
     * MidDay = mod(12.0 - EqT, 24.0)
     */
    fun midDay(utcMidnightMs: Long, localSolarHours: Double, longitude: Double): Double {
        val eqt = sunPosition(utcMidnightMs, localSolarHours, longitude).equationOfTime
        return Trig.mod(12.0 - eqt, 24.0)
    }

    /**
     * Computes the local solar time when the Sun reaches a specific altitude angle relative to the horizon.
     *
     * cos(H) = (-sin(altitudeAngle) - sin(lat) * sin(decl)) / (cos(lat) * cos(decl))
     * Time = MidDay + (acos(cos(H)) / 15.0) * direction
     *
     * @param altitudeAngle Angle in degrees (e.g. 0.833 for sunrise/sunset, 17.7 for Fajr).
     * @param localSolarHours Seed time in solar hours.
     * @param direction -1 for morning events (before noon), +1 for evening events (after noon).
     * @param utcMidnightMs UTC midnight epoch milliseconds.
     * @param latitude Observer latitude in decimal degrees North.
     * @param longitude Observer longitude in decimal degrees East.
     */
    fun angleTime(
        altitudeAngle: Double,
        localSolarHours: Double,
        direction: Int = 1,
        utcMidnightMs: Long,
        latitude: Double,
        longitude: Double
    ): Double {
        val decl = sunPosition(utcMidnightMs, localSolarHours, longitude).declination
        val numerator = -Trig.sinDeg(altitudeAngle) - Trig.sinDeg(latitude) * Trig.sinDeg(decl)
        val denominator = Trig.cosDeg(latitude) * Trig.cosDeg(decl)
        val diff = Trig.acosDeg(numerator / denominator) / 15.0
        return midDay(utcMidnightMs, localSolarHours, longitude) + diff * direction
    }

    /**
     * Computes the Asr sun altitude angle for a given gnomon shadow ratio t.
     *
     * α_asr = -arccot(t + tan|lat - decl|)
     *
     * @param shadowRatio Shadow length multiplier t (e.g. 2/7, 4/7, 6/7, 1.0, 2.0).
     * @param localSolarHours Seed time in solar hours.
     * @param utcMidnightMs UTC midnight epoch milliseconds.
     * @param latitude Observer latitude in decimal degrees North.
     * @param longitude Observer longitude in decimal degrees East.
     */
    fun asrAngle(
        shadowRatio: Double,
        localSolarHours: Double,
        utcMidnightMs: Long,
        latitude: Double,
        longitude: Double
    ): Double {
        val decl = sunPosition(utcMidnightMs, localSolarHours, longitude).declination
        return -Trig.acotDeg(shadowRatio + Trig.tanDeg(kotlin.math.abs(latitude - decl)))
    }

    /**
     * Converts a local solar hour value into a Unix epoch timestamp in seconds.
     *
     * local_ms = (localSolarHours - longitude / 15.0) * 3,600,000.0
     * epoch_ms = utcMidnightMs + floor(local_ms)
     * epoch_sec = floor(epoch_ms / 1000.0)
     */
    fun toEpochSecond(localSolarHours: Double, utcMidnightMs: Long, longitude: Double): Long {
        val localMs = (localSolarHours - longitude / 15.0) * 3_600_000.0
        val timestampMs = utcMidnightMs + kotlin.math.floor(localMs).toLong()
        return kotlin.math.floor(timestampMs / 1000.0).toLong()
    }
}
