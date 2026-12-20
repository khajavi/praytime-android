package io.github.khajavi.praytime.data.location

import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.roundToInt

/**
 * Offline coordinate-to-IANA timezone resolver tailored for Iran, Iraq, neighboring countries,
 * and a UTC-offset fallback for everywhere else in the world.
 *
 * Zero network calls and zero bundled shapefile bloat; deterministic and instant.
 */
object TimeZoneResolver {

    private data class NamedPolygon(
        val zoneId: String,
        val points: List<Pair<Double, Double>> // (latitude, longitude)
    )

    // Ordered from most specific / border-sensitive regions outward.
    private val POLYGONS = listOf(
        // Iraq (Asia/Baghdad, UTC+03:00) — detailed eastern border with Iran
        NamedPolygon(
            zoneId = "Asia/Baghdad",
            points = listOf(
                29.93 to 48.55, // Shatt al-Arab mouth
                30.45 to 48.15, // Abadan/Basra border
                30.58 to 48.02, // East of Basra
                30.95 to 47.75,
                31.65 to 47.82,
                32.00 to 47.50,
                32.55 to 46.85,
                33.10 to 46.15,
                33.80 to 45.55,
                34.35 to 45.42, // Qasr-e Shirin / Khanaqin
                34.95 to 45.95,
                35.50 to 46.10, // Marivan / Sulaymaniyah
                36.15 to 45.65, // Baneh / Erbil
                36.85 to 45.10,
                37.15 to 44.78, // Tripoint Iran-Iraq-Turkey
                37.38 to 43.35, // Turkey border
                37.10 to 42.36, // Syria tripoint
                36.05 to 41.22,
                34.40 to 40.98,
                33.37 to 38.79, // Jordan tripoint
                32.16 to 39.20, // Saudi border
                29.10 to 44.70,
                29.10 to 46.55, // Kuwait tripoint
                30.10 to 47.70,
                29.90 to 48.45
            )
        ),
        // Iran (Asia/Tehran, UTC+03:30)
        NamedPolygon(
            zoneId = "Asia/Tehran",
            points = listOf(
                29.93 to 48.55, // Shatt al-Arab mouth
                30.45 to 48.15,
                30.58 to 48.02,
                30.95 to 47.75,
                31.65 to 47.82,
                32.00 to 47.50,
                32.55 to 46.85,
                33.10 to 46.15,
                33.80 to 45.55,
                34.35 to 45.42,
                34.95 to 45.95,
                35.50 to 46.10,
                36.15 to 45.65,
                36.85 to 45.10,
                37.15 to 44.78, // Tripoint Iran-Iraq-Turkey
                39.38 to 44.05, // NW Turkey-Armenia
                39.71 to 44.80, // Nakhchivan
                38.85 to 46.50, // Armenia/Azerbaijan
                39.45 to 48.00,
                38.42 to 48.88, // Caspian SW
                37.45 to 49.55,
                36.90 to 50.65,
                36.70 to 53.95,
                37.35 to 53.90, // Turkmenistan border
                37.90 to 55.60,
                38.10 to 57.50,
                36.60 to 61.18, // Tripoint Iran-Turkmenistan-Afghanistan
                35.20 to 61.10,
                33.80 to 60.55,
                31.40 to 61.75,
                29.85 to 60.87, // Tripoint Iran-Afghanistan-Pakistan
                27.20 to 63.10,
                25.15 to 61.60, // Chabahar / Gulf of Oman
                25.30 to 57.50,
                26.40 to 56.20, // Hormuz
                26.45 to 54.00,
                27.70 to 52.30,
                29.00 to 50.70,
                30.00 to 49.90
            )
        ),
        // Kuwait (Asia/Kuwait, UTC+03:00)
        NamedPolygon(
            zoneId = "Asia/Kuwait",
            points = listOf(
                28.52 to 48.43,
                28.52 to 47.45,
                29.10 to 46.55,
                30.10 to 47.70,
                29.90 to 48.45
            )
        ),
        // UAE (Asia/Dubai, UTC+04:00)
        NamedPolygon(
            zoneId = "Asia/Dubai",
            points = listOf(
                22.63 to 51.58,
                24.00 to 51.58,
                24.50 to 52.50,
                25.95 to 56.05,
                24.20 to 56.35,
                24.20 to 55.70,
                22.70 to 55.20
            )
        ),
        // Oman (Asia/Muscat, UTC+04:00)
        NamedPolygon(
            zoneId = "Asia/Muscat",
            points = listOf(
                16.65 to 53.10,
                19.00 to 52.00,
                22.70 to 55.20,
                24.20 to 55.70,
                24.20 to 56.35,
                25.10 to 56.40,
                22.50 to 59.85,
                17.00 to 54.50
            )
        ),
        // Saudi Arabia (Asia/Riyadh, UTC+03:00)
        NamedPolygon(
            zoneId = "Asia/Riyadh",
            points = listOf(
                16.40 to 42.70,
                17.00 to 46.00,
                19.00 to 52.00,
                22.70 to 55.20,
                24.50 to 51.50,
                28.52 to 48.43,
                29.10 to 46.55,
                29.10 to 44.70,
                32.16 to 39.20,
                29.35 to 34.95,
                26.00 to 36.50,
                21.00 to 39.00
            )
        ),
        // Turkey (Europe/Istanbul, UTC+03:00)
        NamedPolygon(
            zoneId = "Europe/Istanbul",
            points = listOf(
                36.00 to 26.00,
                42.10 to 26.50,
                42.10 to 41.60,
                41.00 to 43.50,
                39.38 to 44.05,
                37.15 to 44.78,
                37.38 to 43.35,
                37.10 to 42.36,
                36.70 to 36.00,
                36.10 to 35.80,
                36.00 to 32.00
            )
        ),
        // Syria (Asia/Damascus, UTC+03:00)
        NamedPolygon(
            zoneId = "Asia/Damascus",
            points = listOf(
                32.31 to 35.75,
                33.37 to 38.79,
                34.40 to 40.98,
                36.05 to 41.22,
                37.10 to 42.36,
                36.70 to 36.00,
                35.50 to 35.75,
                33.50 to 35.65
            )
        ),
        // Jordan (Asia/Amman, UTC+03:00)
        NamedPolygon(
            zoneId = "Asia/Amman",
            points = listOf(
                29.18 to 34.95,
                32.31 to 35.55,
                33.37 to 38.79,
                32.16 to 39.20,
                29.35 to 36.00
            )
        ),
        // Afghanistan (Asia/Kabul, UTC+04:30)
        NamedPolygon(
            zoneId = "Asia/Kabul",
            points = listOf(
                29.85 to 60.87,
                31.40 to 61.75,
                33.80 to 60.55,
                35.20 to 61.10,
                36.60 to 61.18,
                37.30 to 65.80,
                37.30 to 71.50,
                38.45 to 74.90,
                36.80 to 74.50,
                34.00 to 71.10,
                31.50 to 69.30,
                29.40 to 66.20
            )
        ),
        // Pakistan (Asia/Karachi, UTC+05:00)
        NamedPolygon(
            zoneId = "Asia/Karachi",
            points = listOf(
                25.15 to 61.60,
                27.20 to 63.10,
                29.85 to 60.87,
                29.40 to 66.20,
                31.50 to 69.30,
                34.00 to 71.10,
                36.80 to 74.50,
                35.50 to 77.80,
                30.00 to 74.00,
                24.00 to 68.50,
                24.80 to 66.50
            )
        ),
        // Azerbaijan (Asia/Baku, UTC+04:00)
        NamedPolygon(
            zoneId = "Asia/Baku",
            points = listOf(
                38.42 to 48.88,
                39.45 to 48.00,
                38.85 to 46.50,
                40.40 to 45.00,
                41.90 to 46.50,
                41.80 to 48.60,
                40.00 to 50.60
            )
        ),
        // Armenia (Asia/Yerevan, UTC+04:00)
        NamedPolygon(
            zoneId = "Asia/Yerevan",
            points = listOf(
                38.85 to 46.50,
                39.71 to 44.80,
                39.38 to 44.05,
                41.10 to 43.50,
                41.30 to 45.00,
                40.40 to 45.00
            )
        )
    )

    /**
     * Resolves an IANA timezone ID (or unambiguous UTC±HH:MM offset outside covered polygons)
     * for the given WGS-84 coordinates.
     */
    fun resolve(latitude: Double, longitude: Double): String {
        for (region in POLYGONS) {
            if (containsPoint(latitude, longitude, region.points)) {
                return region.zoneId
            }
        }
        val offsetHours = (longitude / 15.0).roundToInt().coerceIn(-12, 14)
        return ZoneId.ofOffset("UTC", ZoneOffset.ofHours(offsetHours)).id
    }

    /**
     * Standard ray-casting point-in-polygon check on (lat, lon) vertices.
     */
    internal fun containsPoint(lat: Double, lon: Double, polygon: List<Pair<Double, Double>>): Boolean {
        var inside = false
        var j = polygon.size - 1
        for (i in polygon.indices) {
            val (yi, xi) = polygon[i]
            val (yj, xj) = polygon[j]
            val intersects = ((yi > lat) != (yj > lat)) &&
                (lon < (xj - xi) * (lat - yi) / (yj - yi) + xi)
            if (intersects) inside = !inside
            j = i
        }
        return inside
    }
}
