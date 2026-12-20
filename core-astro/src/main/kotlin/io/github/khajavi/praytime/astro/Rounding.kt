package io.github.khajavi.praytime.astro

import kotlin.math.floor

/**
 * Strict arithmetic half-up rounding utilities.
 *
 * JavaScript `Math.round` and integer arithmetic rounding round 0.5 towards +infinity.
 * Standard IEEE-754 / Java banker's rounding rounds to nearest even, which introduces
 * 1-second / 1-minute discrepancies when converting astronomical timestamps.
 */
object Rounding {

    /**
     * Rounds seconds (or a floating-point Unix timestamp) to the nearest whole second (half-up).
     */
    fun halfUpSecond(seconds: Double): Long = floor(seconds + 0.5).toLong()

    /**
     * Rounds seconds to the nearest whole minute (half-up).
     * e.g., 4h 48m 29s -> 288 minutes; 4h 48m 30s -> 289 minutes.
     */
    fun halfUpMinute(seconds: Double): Long = floor(seconds / 60.0 + 0.5).toLong()
}
