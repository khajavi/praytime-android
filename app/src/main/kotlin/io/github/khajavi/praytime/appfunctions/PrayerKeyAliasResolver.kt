package io.github.khajavi.praytime.appfunctions

import io.github.khajavi.praytime.data.calendar.PersianDigits
import io.github.khajavi.praytime.model.CalculationSettings

/**
 * Resolves canonical prayer keys and common English, transliterated, and Persian aliases
 * into one of the 18 keys in [CalculationSettings.ALL_KEYS].
 *
 * Pure JVM helper with zero Android framework dependencies.
 */
object PrayerKeyAliasResolver {

    private val ALIAS_TO_KEY: Map<String, String> = mapOf(
        // imsak
        "imsak" to "imsak",
        "emsak" to "imsak",
        "امساک" to "imsak",
        "امساک سحر" to "imsak",
        "سحر" to "imsak",

        // fajr (azan sobh)
        "fajr" to "fajr",
        "fajar" to "fajr",
        "dawn" to "fajr",
        "azan sobh" to "fajr",
        "adhan sobh" to "fajr",
        "adhan fajr" to "fajr",
        "azan fajr" to "fajr",
        "fajr adhan" to "fajr",
        "اذان صبح" to "fajr",
        "فجر" to "fajr",

        // sobh (namaz sobh)
        "sobh" to "sobh",
        "subh" to "sobh",
        "namaz sobh" to "sobh",
        "salat sobh" to "sobh",
        "morning prayer" to "sobh",
        "نماز صبح" to "sobh",
        "صبح" to "sobh",

        // pfsbh
        "pfsbh" to "pfsbh",
        "fajr fadila" to "pfsbh",
        "fajr fadila end" to "pfsbh",
        "end of fajr" to "pfsbh",
        "end of sobh" to "pfsbh",
        "پ.ف صبح" to "pfsbh",
        "پف صبح" to "pfsbh",
        "پایان فضیلت صبح" to "pfsbh",

        // sunrise
        "sunrise" to "sunrise",
        "tolu" to "sunrise",
        "tolou" to "sunrise",
        "shuruq" to "sunrise",
        "طلوع" to "sunrise",
        "طلوع افتاب" to "sunrise",
        "طلوع آفتاب" to "sunrise",

        // zohr
        "zohr" to "zohr",
        "zuhr" to "zohr",
        "dhuhr" to "zohr",
        "duhr" to "zohr",
        "noon" to "zohr",
        "solar noon" to "zohr",
        "midday" to "zohr",
        "ظهر" to "zohr",
        "اذان ظهر" to "zohr",
        "نماز ظهر" to "zohr",

        // asr27
        "asr" to "asr27",
        "asr27" to "asr27",
        "asr 2/7" to "asr27",
        "2/7" to "asr27",
        "2 qadam" to "asr27",
        "2q" to "asr27",
        "2 قدم" to "asr27",
        "2ق" to "asr27",
        "عصر" to "asr27",

        // asr47
        "asr47" to "asr47",
        "asr 4/7" to "asr47",
        "4/7" to "asr47",
        "4 qadam" to "asr47",
        "4q" to "asr47",
        "4 قدم" to "asr47",
        "4ق" to "asr47",

        // asr67
        "asr67" to "asr67",
        "asr 6/7" to "asr67",
        "6/7" to "asr67",
        "6 qadam" to "asr67",
        "6q" to "asr67",
        "6 قدم" to "asr67",
        "6ق" to "asr67",

        // asr1
        "asr1" to "asr1",
        "mesl" to "asr1",
        "mithl" to "asr1",
        "asr shadow 1" to "asr1",
        "shafii asr" to "asr1",
        "مثل" to "asr1",

        // asr2
        "asr2" to "asr2",
        "meslin" to "asr2",
        "mithlayn" to "asr2",
        "asr shadow 2" to "asr2",
        "hanafi asr" to "asr2",
        "مثلین" to "asr2",

        // sunset
        "sunset" to "sunset",
        "ghorub" to "sunset",
        "ghoroob" to "sunset",
        "ghurub" to "sunset",
        "غروب" to "sunset",
        "غروب افتاب" to "sunset",
        "غروب آفتاب" to "sunset",

        // maghreb
        "maghreb" to "maghreb",
        "maghrib" to "maghreb",
        "magrib" to "maghreb",
        "maghreb adhan" to "maghreb",
        "maghrib adhan" to "maghreb",
        "azan maghreb" to "maghreb",
        "azan maghrib" to "maghreb",
        "dusk" to "maghreb",
        "مغرب" to "maghreb",
        "اذان مغرب" to "maghreb",
        "نماز مغرب" to "maghreb",

        // esha
        "esha" to "esha",
        "isha" to "esha",
        "ishaa" to "esha",
        "esha adhan" to "esha",
        "isha adhan" to "esha",
        "نماز عشاء" to "esha",
        "عشا" to "esha",
        "عشاء" to "esha",
        "پایان فضیلت مغرب و شروع فضیلت عشاء" to "esha",
        "پایان فضیلت مغرب و شروع فضیلت عشا" to "esha",

        // pmghrb
        "pmghrb" to "pmghrb",
        "traveler maghrib" to "pmghrb",
        "traveler maghreb" to "pmghrb",
        "maghrib traveler" to "pmghrb",
        "پ.ف.م مسافر" to "pmghrb",
        "پفم مسافر" to "pmghrb",
        "پایان فضیلت مغرب برای مسافر" to "pmghrb",

        // pfesha
        "pfesha" to "pfesha",
        "isha fadila" to "pfesha",
        "isha fadila end" to "pfesha",
        "end of isha" to "pfesha",
        "end of esha" to "pfesha",
        "پ.ف عشاء" to "pfesha",
        "پف عشاء" to "pfesha",
        "پ.ف عشا" to "pfesha",
        "پایان فضیلت عشاء" to "pfesha",
        "پایان فضیلت عشا" to "pfesha",

        // nimshab
        "nimshab" to "nimshab",
        "midnight" to "nimshab",
        "shia midnight" to "nimshab",
        "islamic midnight" to "nimshab",
        "nime shab" to "nimshab",
        "nimeshab" to "nimshab",
        "نیمه شب" to "nimshab",
        "نیمه شب شرعی" to "nimshab",

        // doa
        "doa" to "doa",
        "dua" to "doa",
        "end of doa" to "doa",
        "end of dua" to "doa",
        "doa time" to "doa",
        "last sixth of night" to "doa",
        "انتهای زمان دعا" to "doa",
        "زمان دعا" to "doa",
        "یک ششم نیمه دوم شب" to "doa",
        "یک ششم نیمه دوم شب (انتهای زمان دعا)" to "doa"
    )

    val SUPPORTED_KEYS_CSV: String = listOf(
        "imsak", "fajr", "sobh", "pfsbh", "sunrise",
        "zohr", "asr27", "asr47", "asr67", "asr1", "asr2",
        "sunset", "maghreb", "esha",
        "pmghrb", "pfesha", "nimshab", "doa"
    ).joinToString(", ")

    internal fun allTargets(): Set<String> = ALIAS_TO_KEY.values.toSet()

    fun resolve(raw: String): String? {
        val normalized = normalize(raw)
        if (normalized.isEmpty()) return null
        if (normalized in CalculationSettings.ALL_KEYS) return normalized
        return ALIAS_TO_KEY[normalized]
    }

    private fun normalize(raw: String): String {
        val asciiDigits = PersianDigits.toAscii(raw)
        return asciiDigits
            .lowercase()
            .replace('\u200C', ' ') // ZWNJ -> space
            .replace('\u200F', ' ') // RLM -> space
            .replace('آ', 'آ')
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
