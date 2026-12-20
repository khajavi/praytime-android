package io.github.khajavi.praytime.astro

import kotlin.math.*

/**
 * Mathematical and degree-based trigonometric utilities for astronomical calculations.
 * Exact precision matching standard USNO and Hamid Zarrabi-Zadeh formulas.
 */
object Trig {

    /** Converts degrees to radians. */
    fun degToRad(deg: Double): Double = deg * (PI / 180.0)

    /** Converts radians to degrees. */
    fun radToDeg(rad: Double): Double = rad * (180.0 / PI)

    /** Degree-based sine. */
    fun sinDeg(d: Double): Double = sin(degToRad(d))

    /** Degree-based cosine. */
    fun cosDeg(d: Double): Double = cos(degToRad(d))

    /** Degree-based tangent. */
    fun tanDeg(d: Double): Double = tan(degToRad(d))

    /** Degree-based arcsine (returns degrees in [-90, 90], or NaN if out of range). */
    fun asinDeg(x: Double): Double = radToDeg(asin(x))

    /** Degree-based arccosine (returns degrees in [0, 180], or NaN if out of range). */
    fun acosDeg(x: Double): Double = radToDeg(acos(x))

    /** Degree-based arctangent (returns degrees in [-90, 90]). */
    fun atanDeg(x: Double): Double = radToDeg(atan(x))

    /** Degree-based two-argument arctangent (returns degrees in (-180, 180]). */
    fun atan2Deg(y: Double, x: Double): Double = radToDeg(atan2(y, x))

    /**
     * Degree-based arccotangent: radToDeg(atan(1.0 / x)).
     * When x == 0.0, 1.0 / 0.0 is Infinity and atan(Infinity) is PI/2 (90.0 degrees).
     */
    fun acotDeg(x: Double): Double {
        return if (x == 0.0) {
            90.0
        } else {
            radToDeg(atan(1.0 / x))
        }
    }

    /**
     * Computes the floored positive modulo ((a % b) + b) % b.
     * Always returns a non-negative result in [0, b) for b > 0.
     */
    fun mod(a: Double, b: Double): Double = ((a % b) + b) % b

    /**
     * Normalizes an angle into the range [0.0, 360.0).
     */
    fun fixAngle(deg: Double): Double = mod(deg, 360.0)

    /**
     * Normalizes an hour into the range [0.0, 24.0).
     */
    fun fixHour(hour: Double): Double = mod(hour, 24.0)
}
