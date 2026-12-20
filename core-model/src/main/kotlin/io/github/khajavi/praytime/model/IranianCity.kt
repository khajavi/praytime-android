package io.github.khajavi.praytime.model

/**
 * Curated list of Iranian provincial capitals and major cities with Persian names and
 * precise coordinates.
 */
enum class IranianCity(
    val persianName: String,
    val englishName: String,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double = 0.0
) {
    TEHRAN("تهران", "Tehran", 35.7021, 51.3957, 1200.0),
    MASHHAD("مشهد", "Mashhad", 36.2972, 59.6067, 985.0),
    ISFAHAN("اصفهان", "Isfahan", 32.6546, 51.6680, 1574.0),
    TABRIZ("تبریز", "Tabriz", 38.0800, 46.2919, 1340.0),
    SHIRAZ("شیراز", "Shiraz", 29.5926, 52.5836, 1486.0),
    QOM("قم", "Qom", 34.6401, 50.8764, 930.0),
    AHVAZ("اهواز", "Ahvaz", 31.3183, 48.6706, 20.0),
    KERMANSHAH("کرمانشاه", "Kermanshah", 34.3277, 47.0778, 1420.0),
    RASHT("رشت", "Rasht", 37.2808, 49.5832, 5.0),
    KERMAN("کرمان", "Kerman", 30.2839, 57.0834, 1755.0),
    ZAHEDAN("زاهدان", "Zahedan", 29.4963, 60.8629, 1378.0),
    HAMEDAN("همدان", "Hamedan", 34.7982, 48.5146, 1850.0),
    YAZD("یزد", "Yazd", 31.8974, 54.3569, 1216.0),
    ARDABIL("اردبیل", "Ardabil", 38.2498, 48.2933, 1351.0),
    BANDAR_ABBAS("بندرعباس", "Bandar Abbas", 27.1832, 56.2666, 9.0),
    ZANJAN("زنجان", "Zanjan", 36.6736, 48.4787, 1638.0),
    SANANDAJ("سنندج", "Sanandaj", 35.3219, 46.9862, 1538.0),
    QAZVIN("قزوین", "Qazvin", 36.2797, 50.0049, 1278.0),
    KHORRAMABAD("خرم‌آباد", "Khorramabad", 33.4878, 48.3558, 1147.0),
    GORGAN("گرگان", "Gorgan", 36.8427, 54.4439, 135.0),
    SARI("ساری", "Sari", 36.5659, 53.0586, 50.0),
    SHAHREKORD("شهرکرد", "Shahrekord", 32.3256, 50.8644, 2070.0),
    SEMNAN("سمنان", "Semnan", 35.5769, 53.3970, 1138.0),
    BUSHEHR("بوشهر", "Bushehr", 28.9220, 50.8333, 8.0),
    BIRJAND("بیرجند", "Birjand", 32.8663, 59.2211, 1491.0),
    ILAM("ایلام", "Ilam", 33.6374, 46.4227, 1319.0),
    BOJNURD("بجنورد", "Bojnurd", 37.4747, 57.3290, 1070.0),
    URMIA("ارومیه", "Urmia", 37.5527, 45.0761, 1332.0),
    YASUJ("یاسوج", "Yasuj", 30.6684, 51.5876, 1870.0);

    /**
     * Converts to a [GeoLocation] model.
     */
    fun toGeoLocation(): GeoLocation = GeoLocation(
        latitude = latitude,
        longitude = longitude,
        altitude = altitude,
        cityName = persianName
    )

    companion object {
        /**
         * Finds a city by Persian or English name (case-insensitive).
         */
        fun findByName(name: String): IranianCity? {
            val trimmed = name.trim()
            return entries.firstOrNull {
                it.persianName.equals(trimmed, ignoreCase = true) ||
                    it.englishName.equals(trimmed, ignoreCase = true) ||
                    it.name.equals(trimmed, ignoreCase = true)
            }
        }
    }
}
