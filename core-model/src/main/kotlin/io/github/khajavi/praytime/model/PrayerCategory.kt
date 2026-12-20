package io.github.khajavi.praytime.model

/**
 * Visual and jurisprudential groupings for the 18 Iranian prayer times.
 */
enum class PrayerCategory(val labelFa: String) {
    DAWN("سحر و صبح"),
    NOON("ظهر و عصر"),
    DUSK("غروب و مغرب"),
    NIGHT("شب")
}
