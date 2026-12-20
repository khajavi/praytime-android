# PrayTime Android (اوقات شرعی)

Android app and home-screen widget implementing the 18-row Iranian prayer times standard, powered by [`praytime-kt`](https://github.com/khajavi/praytime-kt).

- **Website:** https://khajavi.github.io/praytime-android/
- **Releases:** https://github.com/khajavi/praytime-android/releases
- **Package ID:** `io.github.khajavi.praytime`

---

## Disclaimer / بیانیه رفع مسئولیت

> The prayer times displayed by this app and widget are based on approximate astronomical calculations (via [`praytime-kt`](https://github.com/khajavi/praytime-kt)) and are provided for informational purposes only. They may vary from official timings or your accepted religious standards. The developer assumes no liability for any errors, delays, or consequences arising from reliance on these times; please exercise caution for time-sensitive religious observances such as fasting and prayer.

> اوقات شرعی نمایش‌داده‌شده در این برنامه و ویجت صرفاً بر اساس محاسبات نجومی تقریبی (کتابخانه [`praytime-kt`](https://github.com/khajavi/praytime-kt)) و برای اطلاع‌رسانی عمومی ارائه می‌شوند و ممکن است با اوقات رسمی یا معیارهای شرعی مورد پذیرش شما اختلاف داشته باشند. توسعه‌دهنده هیچ‌گونه مسئولیتی در قبال خطا، تأخیر یا هرگونه پیامد ناشی از استناد به این زمان‌ها بر عهده ندارد؛ لطفاً برای اعمال حساس مانند آغاز و پایان روزه و نماز، جانب احتیاط را رعایت فرمایید.

---

## Features

- **18-row Iranian prayer times table:** Imsak, Fajr, Sobh, Fajr fadila, Sunrise, Dhuhr, five Asr shadow ratios (`2/7`, `4/7`, `6/7`, `1`, `2`), Sunset, Maghrib, Isha, traveler Maghrib fadila, Isha fadila, midnight, and last sixth of the second half of the night (Doa time).
- **Customizable Glance home-screen widgets:** Responsive `4×1`, `4×2`, and `4×4` layouts in RTL with adaptive font sizing. Default widget rows: `sobh`, `pfsbh`, `zohr`, `asr27`, `sunset`, `maghreb`, `esha`.
- **Unified per-key settings:** Independently toggle visibility for the app and widget, customize short labels, tune depression angles, adjust Asr shadow ratio, and set per-key night start/end boundaries.
- **Interactive location picker:** Offline Iranian city presets, GPS auto-detection, manual coordinates/IANA timezone input, and a vendored Leaflet OpenStreetMap picker with timezone and place name lookup.
- **Boundary updates:** Uses `AlarmManager` and midnight `WorkManager` scheduling to update widget highlights as prayer times pass.
- **Offline-first & open source:** Core astronomical calculations run locally on the device (Android 8.0+ / API 26+).

## Modules

| Module | Purpose |
|---|---|
| `:core-astro` | Pure-JVM astronomical calculation engine integrating `praytime-kt` |
| `:core-model` | Shared domain models (`CalculationSettings`, `GeoLocation`, `PrayerRow`) |
| `:core-data` | Repository, caching, Persian/Hijri calendars, and timezone resolution |
| `:core-ui` | Material 3 theme and shared Compose components |
| `:feature-widget` | Jetpack Glance home-screen widget layouts and update actions |
| `:app` | Compose UI screens, DataStore persistence, map picker, and schedulers |

## Building

Requires **JDK 21**, Android SDK (compileSdk 35 / minSdk 26), and the local `praytime-kt` composite build configured in `settings.gradle.kts`.

```bash
./gradlew test assembleRelease
```

The release APK is written to `app/build/outputs/apk/release/app-release.apk`.

## Attribution

Inspired by [intime.ir](https://intime.ir) and built with [`praytime-kt`](https://github.com/khajavi/praytime-kt).
