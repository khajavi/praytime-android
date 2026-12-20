package io.github.khajavi.praytime.data.location

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class TimeZoneResolverTest {

    @Test
    fun `resolves major iraqi cities to Asia Baghdad`() {
        assertThat(TimeZoneResolver.resolve(33.3152, 44.3661)).isEqualTo("Asia/Baghdad") // Baghdad
        assertThat(TimeZoneResolver.resolve(31.9957, 44.3144)).isEqualTo("Asia/Baghdad") // Najaf
        assertThat(TimeZoneResolver.resolve(32.6160, 44.0249)).isEqualTo("Asia/Baghdad") // Karbala
        assertThat(TimeZoneResolver.resolve(30.5085, 47.7804)).isEqualTo("Asia/Baghdad") // Basra
        assertThat(TimeZoneResolver.resolve(34.1983, 43.8742)).isEqualTo("Asia/Baghdad") // Samarra
        assertThat(TimeZoneResolver.resolve(36.3400, 43.1300)).isEqualTo("Asia/Baghdad") // Mosul
        assertThat(TimeZoneResolver.resolve(36.1911, 44.0092)).isEqualTo("Asia/Baghdad") // Erbil
        assertThat(TimeZoneResolver.resolve(35.5613, 45.4304)).isEqualTo("Asia/Baghdad") // Sulaymaniyah
    }

    @Test
    fun `resolves iranian cities including western border to Asia Tehran`() {
        assertThat(TimeZoneResolver.resolve(35.7021, 51.3957)).isEqualTo("Asia/Tehran") // Tehran
        assertThat(TimeZoneResolver.resolve(36.2972, 59.6067)).isEqualTo("Asia/Tehran") // Mashhad
        assertThat(TimeZoneResolver.resolve(34.6416, 50.8746)).isEqualTo("Asia/Tehran") // Qom
        assertThat(TimeZoneResolver.resolve(31.3183, 48.6706)).isEqualTo("Asia/Tehran") // Ahvaz
        assertThat(TimeZoneResolver.resolve(30.3392, 48.3043)).isEqualTo("Asia/Tehran") // Abadan
        assertThat(TimeZoneResolver.resolve(34.3142, 47.0650)).isEqualTo("Asia/Tehran") // Kermanshah
        assertThat(TimeZoneResolver.resolve(34.5194, 45.5790)).isEqualTo("Asia/Tehran") // Qasr-e Shirin
        assertThat(TimeZoneResolver.resolve(33.6374, 46.4227)).isEqualTo("Asia/Tehran") // Ilam
        assertThat(TimeZoneResolver.resolve(35.5219, 46.1760)).isEqualTo("Asia/Tehran") // Marivan
        assertThat(TimeZoneResolver.resolve(37.5527, 45.0761)).isEqualTo("Asia/Tehran") // Urmia
        assertThat(TimeZoneResolver.resolve(27.1865, 56.2808)).isEqualTo("Asia/Tehran") // Bandar Abbas
        assertThat(TimeZoneResolver.resolve(25.2919, 60.6430)).isEqualTo("Asia/Tehran") // Chabahar
    }

    @Test
    fun `resolves neighboring countries accurately`() {
        assertThat(TimeZoneResolver.resolve(21.4225, 39.8262)).isEqualTo("Asia/Riyadh") // Mecca
        assertThat(TimeZoneResolver.resolve(24.4672, 39.6111)).isEqualTo("Asia/Riyadh") // Medina
        assertThat(TimeZoneResolver.resolve(29.3759, 47.9774)).isEqualTo("Asia/Kuwait") // Kuwait City
        assertThat(TimeZoneResolver.resolve(25.2048, 55.2708)).isEqualTo("Asia/Dubai") // Dubai
        assertThat(TimeZoneResolver.resolve(23.5880, 58.3829)).isEqualTo("Asia/Muscat") // Muscat
        assertThat(TimeZoneResolver.resolve(41.0082, 28.9784)).isEqualTo("Europe/Istanbul") // Istanbul
        assertThat(TimeZoneResolver.resolve(33.5138, 36.2765)).isEqualTo("Asia/Damascus") // Damascus
        assertThat(TimeZoneResolver.resolve(34.5553, 69.2075)).isEqualTo("Asia/Kabul") // Kabul
        assertThat(TimeZoneResolver.resolve(24.8607, 67.0011)).isEqualTo("Asia/Karachi") // Karachi
        assertThat(TimeZoneResolver.resolve(40.4093, 49.8671)).isEqualTo("Asia/Baku") // Baku
    }

    @Test
    fun `falls back to solar UTC offset outside covered regions`() {
        assertThat(TimeZoneResolver.resolve(51.5072, -0.1276)).isEqualTo("UTC") // London
        assertThat(TimeZoneResolver.resolve(40.7128, -74.0060)).isEqualTo("UTC-05:00") // New York
        assertThat(TimeZoneResolver.resolve(35.6762, 139.6503)).isEqualTo("UTC+09:00") // Tokyo
    }

    @Test
    fun `extracts and validates IANA timezone IDs from API JSON`() {
        assertThat(OnlineTimeZoneLookup.extractValidZoneId("""{"timeZone":"Asia/Kolkata","dst":false}"""))
            .isEqualTo("Asia/Kolkata")
        assertThat(OnlineTimeZoneLookup.extractValidZoneId("""{"latitude":51.5,"timezone":"Europe/London"}"""))
            .isEqualTo("Europe/London")
        assertThat(OnlineTimeZoneLookup.extractValidZoneId("""{"timeZone":"Not/A_Real_Zone"}"""))
            .isNull()
        assertThat(OnlineTimeZoneLookup.extractValidZoneId("""{"status":"error"}"""))
            .isNull()
    }
}
