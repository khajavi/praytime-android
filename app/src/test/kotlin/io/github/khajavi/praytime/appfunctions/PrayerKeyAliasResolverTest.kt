package io.github.khajavi.praytime.appfunctions

import com.google.common.truth.Truth.assertThat
import io.github.khajavi.praytime.model.CalculationSettings
import org.junit.Test

class PrayerKeyAliasResolverTest {

    @Test
    fun `every alias maps to a canonical key in ALL_KEYS`() {
        assertThat(CalculationSettings.ALL_KEYS).containsAtLeastElementsIn(PrayerKeyAliasResolver.allTargets())
        assertThat(PrayerKeyAliasResolver.allTargets()).containsExactlyElementsIn(CalculationSettings.ALL_KEYS)
    }

    @Test
    fun `resolves canonical keys and case-insensitive English aliases`() {
        assertThat(PrayerKeyAliasResolver.resolve("maghrib")).isEqualTo("maghreb")
        assertThat(PrayerKeyAliasResolver.resolve("Maghreb")).isEqualTo("maghreb")
        assertThat(PrayerKeyAliasResolver.resolve("dhuhr")).isEqualTo("zohr")
        assertThat(PrayerKeyAliasResolver.resolve("Zuhr")).isEqualTo("zohr")
        assertThat(PrayerKeyAliasResolver.resolve("noon")).isEqualTo("zohr")
        assertThat(PrayerKeyAliasResolver.resolve("isha")).isEqualTo("esha")
        assertThat(PrayerKeyAliasResolver.resolve("midnight")).isEqualTo("nimshab")
        assertThat(PrayerKeyAliasResolver.resolve("fajr")).isEqualTo("fajr")
        assertThat(PrayerKeyAliasResolver.resolve("sobh")).isEqualTo("sobh")
        assertThat(PrayerKeyAliasResolver.resolve("asr")).isEqualTo("asr27")
        assertThat(PrayerKeyAliasResolver.resolve("2 qadam")).isEqualTo("asr27")
        assertThat(PrayerKeyAliasResolver.resolve("dua")).isEqualTo("doa")
    }

    @Test
    fun `resolves Persian aliases with ZWNJ and Persian digits`() {
        assertThat(PrayerKeyAliasResolver.resolve("مغرب")).isEqualTo("maghreb")
        assertThat(PrayerKeyAliasResolver.resolve("اذان مغرب")).isEqualTo("maghreb")
        assertThat(PrayerKeyAliasResolver.resolve("اذان صبح")).isEqualTo("fajr")
        assertThat(PrayerKeyAliasResolver.resolve("نماز صبح")).isEqualTo("sobh")
        assertThat(PrayerKeyAliasResolver.resolve("نیمه‌شب")).isEqualTo("nimshab")
        assertThat(PrayerKeyAliasResolver.resolve("نیمه شب")).isEqualTo("nimshab")
        assertThat(PrayerKeyAliasResolver.resolve("۲ قدم")).isEqualTo("asr27")
        assertThat(PrayerKeyAliasResolver.resolve("۴ق")).isEqualTo("asr47")
        assertThat(PrayerKeyAliasResolver.resolve("انتهای زمان دعا")).isEqualTo("doa")
    }

    @Test
    fun `returns null for unknown or blank names`() {
        assertThat(PrayerKeyAliasResolver.resolve("")).isNull()
        assertThat(PrayerKeyAliasResolver.resolve("   ")).isNull()
        assertThat(PrayerKeyAliasResolver.resolve("tahajjud_unknown")).isNull()
    }
}
