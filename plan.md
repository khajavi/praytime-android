# Implementation Plan: PrayTime Android App & Widget

**Project:** PrayTime Android Widget & Companion Application  
**Root Path:** `/home/milad/sources/android/praytime-widget`  
**Reference Specification:** [`spec.md`](file:///home/milad/sources/android/praytime-widget/spec.md)  
**Research Reference:** [`docs/research.md`](file:///home/milad/sources/android/praytime-widget/docs/research.md)  
**Reference Engine:** Kahoo `/times` Engine (`times_calc.py` & `praytime` package)  
**Target Environment:** Android 8.0+ (API 26+) / Target API 35 / Kotlin 2.1+ / Jetpack Compose BOM 2024.10+ / Glance 1.1+  

---

## Architecture Overview & Modular Structure

The project implements Modern Android Development (MAD) guidelines using Clean Architecture, Unidirectional Data Flow (UDF), and strict separation of concerns across multi-module Gradle subprojects:

```
praytime-widget/
├── gradle/
│   └── libs.versions.toml             # Centralized Version Catalog
├── build.gradle.kts                   # Root build script
├── settings.gradle.kts                # Subproject registrations
├── core-astro/                        # Pure Kotlin JVM astronomical calculation library (zero Android dependencies)
│   ├── src/main/kotlin/ir/intime/praytime/astro/
│   │   ├── Trig.kt                    # Trigonometric helpers (degree/radian, mod, acot)
│   │   ├── SolarCoordinates.kt       # USNO solar calculations (anomaly, obliquity, EqT, declination)
│   │   ├── PrayTimeEngine.kt          # Hamid Zarrabi-Zadeh algorithm & 18-row intime.ir calculator
│   │   └── Rounding.kt                # Half-up rounding logic
│   └── src/test/kotlin/ir/intime/praytime/astro/
│       ├── PrayTimeEngineGoldenTest.kt# Golden test suite for Tehran 2026-10-16
│       └── EdgeDatesAstronomicalTest.kt # Solstice, equinox, leap year, polar boundary tests
├── core-model/                        # Shared Kotlin data models & enums
│   └── src/main/kotlin/ir/intime/praytime/model/
│       ├── PrayerRow.kt               # Key, label, category, timestamp, display strings
│       ├── PrayerCategory.kt          # Dawn, Noon, Dusk, Night categories
│       ├── CalculationSettings.kt     # Angles, Asr ratios, visibility, seconds flag
│       ├── GeoLocation.kt             # Latitude, longitude, city name
│       ├── IranianCity.kt             # Curated presets (Tehran, Mashhad, Isfahan, etc.)
│       └── NextPrayerInfo.kt          # Active/next prayer, countdown duration, progress ratio
├── core-data/                         # Persistence, repository, location, & calendar helpers
│   ├── src/main/kotlin/ir/intime/praytime/data/
│   │   ├── datastore/
│   │   │   ├── UserSettingsDataStore.kt # DataStore preferences implementation
│   │   │   └── PreferencesKeys.kt     # Atomic Preference keys
│   │   ├── repository/
│   │   │   ├── PrayerTimesRepository.kt # Reactive prayer computation & caching
│   │   │   └── PrayerTimesRepositoryImpl.kt
│   │   ├── location/
│   │   │   └── FusedLocationClientWrapper.kt # GPS coordinates resolver
│   │   └── calendar/
│   │       ├── PersianCalendarHelper.kt # Jalali date conversion & Persian weekday names
│   │       ├── HijriCalendarHelper.kt   # Lunar Hijri approximation / lookup
│   │       ├── PersianDigits.kt         # ASCII to Persian digits (`۰-۹`) & RTL marks (`\u200F`)
│   │       └── TimeFormatter.kt         # Countdown & wall-clock formatter
│   └── src/test/kotlin/ir/intime/praytime/data/
│       ├── PersianCalendarTest.kt
│       └── PersianDigitsTest.kt
├── core-ui/                           # Jetpack Compose UI tokens, theme, typography, & RTL layout
│   └── src/main/kotlin/ir/intime/praytime/ui/
│       ├── theme/
│       │   ├── Color.kt               # M3 light/dark palettes & dynamic color mapping
│       │   ├── Theme.kt               # Material 3 dynamic theme wrapper
│       │   └── Type.kt                # Persian typography hierarchy
│       └── components/
│           ├── PersianText.kt         # RTL-isolated Persian text composable
│           └── CountdownProgress.kt   # Linear smooth progress indicator
├── feature-widget/                    # Jetpack Glance Home Screen Widgets
│   ├── src/main/kotlin/ir/intime/praytime/widget/
│   │   ├── PrayTimeWidget.kt          # GlanceAppWidget implementation (4x1, 4x2, 4x4 layouts)
│   │   ├── PrayTimeWidgetReceiver.kt  # GlanceAppWidgetReceiver lifecycle handler
│   │   ├── WidgetLayoutMinimal.kt     # 4x1 Minimal Banner
│   │   ├── WidgetLayoutStandard.kt    # 4x2 Standard Card (Hero + 6 primary prayers)
│   │   ├── WidgetLayoutFull.kt        # 4x4 Comprehensive Table (Categorized 18 rows)
│   │   └── WidgetUpdateAction.kt      # Manual refresh & deep-link actions
│   └── src/main/res/
│       ├── xml/praytime_widget_info.xml
│       └── values/strings.xml
└── app/                               # Android Application, Compose Navigation, Alarms, Workers
    ├── src/main/kotlin/ir/intime/praytime/
    │   ├── PrayTimeApplication.kt     # Application class, WorkManager init
    │   ├── MainActivity.kt            # Compose entry point
    │   ├── ui/
    │   │   ├── MainScreen.kt          # Header, Hero Card, 18-row categorized cards, Day Nav
    │   │   ├── SettingsScreen.kt      # GPS, City Presets, Manual Lat/Lon, Angles, Visibility
    │   │   ├── MainViewModel.kt       # StateFlow architecture
    │   │   └── SettingsViewModel.kt
    │   ├── background/
    │   │   ├── DailyMidnightWorker.kt # 24h periodic work for precomputing 48h window
    │   │   ├── PrayerBoundaryReceiver.kt # BroadcastReceiver for exact AlarmManager transitions
    │   │   ├── ExactAlarmScheduler.kt # AlarmManager helper with `setExactAndAllowWhileIdle`
    │   │   └── NotificationHelper.kt  # Channel creation & prayer alerts
    └── src/main/res/
        ├── mipmap-*/ic_launcher.png
        └── values/themes.xml
```

---

## Phase 0: Project Setup & Build Infrastructure

### Task 0.1: Version Catalog (`gradle/libs.versions.toml`)
- **Objective**: Create centralized dependency management with fixed, modern library versions.
- **Components**:
  - Kotlin `2.1.0`
  - Android Gradle Plugin (AGP) `8.7.2`
  - Compose BOM `2024.10.01` (Compose Compiler bundled in Kotlin 2.0+)
  - Glance `1.1.1`
  - DataStore Preferences `1.1.1`
  - WorkManager `2.10.0`
  - Coroutines `1.9.0`
  - Material 3 `1.3.1`
  - Google Play Services Location `21.3.0`
  - JUnit 5 / JUnit 4 & Truth / Mockk for testing
- **Verification**: Ensure Gradle parses the version catalog without syntax errors.

### Task 0.2: Root & Submodule Gradle Configurations
- **Objective**: Configure `settings.gradle.kts` and root `build.gradle.kts`.
- **Details**:
  - Declare repositories (`google()`, `mavenCentral()`).
  - Configure subproject defaults: Java 17 toolchain, Kotlin JVM target 17, `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`.
  - Enable Compose in `app`, `core-ui`, and `feature-widget`.
  - Maintain `core-astro` as pure Kotlin JVM (`plugins { kotlin("jvm") }`) for zero-overhead, blazing fast unit testing on any host.
- **Verification**: Run `./gradlew projects` and verify all 6 modules are recognized.

---

## Phase 1: Pure Kotlin Astronomical Calculation Engine (`core-astro`)

### Task 1.1: Mathematical & Trigonometric Foundations (`Trig.kt`, `Rounding.kt`)
- **Objective**: Port mathematical functions with exact IEEE-754 double precision matching Python's `math` / JS `Math`.
- **Details**:
  - Degree/radian conversions: `degToRad(deg: Double)`, `radToDeg(rad: Double)`.
  - Safe trigonometric functions operating on degrees: `sinDeg(d)`, `cosDeg(d)`, `tanDeg(d)`, `asinDeg(x)`, `acosDeg(x)`, `atan2Deg(y, x)`.
  - Inverse cotangent: `acotDeg(x: Double) = radToDeg(atan(1.0 / x))`.
  - Degree and hour normalization:
    - `fixAngle(deg: Double): Double = (deg % 360.0 + 360.0) % 360.0`
    - `fixHour(hour: Double): Double = (hour % 24.0 + 24.0) % 24.0`
  - Strict Half-Up rounding functions:
    ```kotlin
    fun halfUpSecond(seconds: Double): Long = floor(seconds + 0.5).toLong()
    fun halfUpMinute(seconds: Double): Long = floor(seconds / 60.0 + 0.5).toLong()
    ```
- **Verification**: Unit tests verifying `halfUpSecond(100.4) == 100L`, `halfUpSecond(100.5) == 101L`, `halfUpMinute(4*3600 + 48*60 + 29) == 288L`, `halfUpMinute(4*3600 + 48*60 + 30) == 289L`.

### Task 1.2: USNO Solar Coordinate Engine (`SolarCoordinates.kt`)
- **Objective**: Implement US Naval Observatory approximate solar coordinates.
- **Formulas**:
  - Julian Day offset $D$:
    $$D = \frac{T_{\text{utc}}}{86400000} - 10957.5 + \frac{t}{24} - \frac{\lambda}{360}$$
  - Mean solar anomaly: $M = (357.529 + 0.98560028 \times D) \pmod{360}$
  - Mean solar longitude: $q = (280.459 + 0.98564736 \times D) \pmod{360}$
  - Apparent ecliptic longitude: $L = (q + 1.915 \sin(M) + 0.020 \sin(2M)) \pmod{360}$
  - Obliquity of the ecliptic: $\epsilon = 23.439 - 0.00000036 \times D$
  - Solar declination: $\delta = \arcsin(\sin\epsilon \sin L)$
  - Equation of time: $EqT = \frac{q}{15} - RA \quad (\text{hours})$
  - Solar transit (Local Solar Noon): $\text{MidDay} = (12.0 - EqT) \pmod{24}$
  - Hour angle crossing:
    $$\cos(H) = \frac{-\sin(\alpha) - \sin(\phi)\sin(\delta)}{\cos(\phi)\cos(\delta)}$$
    $$\Delta t = \frac{\arccos(\cos H)}{15^\circ}$$
- **Verification**: Compare declination, equation of time, and solar transit against USNO ephemeris tables and Python `praytime.astro.sun_position` outputs.

### Task 1.3: Asr Shadow Geometry & Twilight Solvers (`PrayTimeEngine.kt`)
- **Objective**: Implement Asr shadow angle calculation and twilight depression solver.
- **Formulas**:
  - Asr shadow altitude:
    $$\alpha_{\text{asr}} = -\operatorname{arccot}(t + \tan|\phi - \delta|)$$
    Where $t \in \{2/7, 4/7, 6/7, 1.0, 2.0\}$.
  - Morning events: $T = \text{MidDay} - \Delta t$
  - Afternoon/evening events: $T = \text{MidDay} + \Delta t$
- **Verification**: Verify Asr angle calculations for standard ($t=1.0$) and shadow ratios ($2/7, 4/7, 6/7, 2.0$) at latitude $35.7021^\circ$.

### Task 1.4: Shia Jurisprudence Night Subdivisions (`PrayTimeEngine.kt`)
- **Objective**: Calculate the 4 Shia night subdivisions spanning across civil midnight.
- **Details**:
  - Window calculation:
    - $\text{night\_start}$: Sunset ($0.833^\circ$) or twilight if `night_start_angle > 0`.
    - $\text{night\_end}$: Next day's dawn at depression angle (default: $19.5^\circ$) evaluated on date $D+1$.
    - $\Delta T_{\text{night}} = \text{night\_end} - \text{night\_start}$
  - Row calculations:
    - `pmghrb`: $\text{night\_start} + \frac{1}{4} \Delta T_{\text{night}}$
    - `pfesha`: $\text{night\_start} + \frac{1}{3} \Delta T_{\text{night}}$
    - `nimshab`: $\text{night\_start} + \frac{1}{2} \Delta T_{\text{night}}$
    - `doa`: $\text{night\_start} + \frac{7}{12} \Delta T_{\text{night}}$
- **Verification**: Verify night length and fraction bounds ($T_{\text{sunset}} < T_{\text{pmghrb}} < T_{\text{pfesha}} < T_{\text{nimshab}} < T_{\text{doa}} < T_{\text{dawn}(D+1)}$).

### Task 1.5: 18-Row Assembly Pipeline & Golden Test Suite
- **Objective**: Integrate all 18 rows into `PrayTimeEngine.computeDay(location, date, settings)` and assert against golden test vectors.
- **Golden Test Assertions (Tehran `35.7021, 51.3957`, 2026-10-16)**:
  - `imsak`: `04:39:10` / `04:39`
  - `fajr`: `04:48:03` / `04:48`
  - `sobh`: `05:01:21` (or `05:01:22` within 1s tolerance) / `05:01`
  - `pfsbh`: `05:16:08` / `05:16`
  - `sunrise`: `06:11:33` / `06:12`
  - `zohr`: `11:49:59` / `11:50`
  - `asr27`: `13:41:57` / `13:42`
  - `asr47`: `14:22:40` / `14:23`
  - `asr67`: `14:49:57` / `14:50`
  - `asr1`: `15:00:40` / `15:01`
  - `asr2`: `15:47:38` / `15:48`
  - `sunset`: `17:27:53` / `17:28`
  - `maghreb`: `17:46:11` / `17:46`
  - `esha`: `18:28:13` / `18:28`
  - `pmghrb`: `20:15:55` / `20:16`
  - `pfesha`: `21:11:55` / `21:12`
  - `nimshab`: `23:03:57` / `23:04`
  - `doa`: `23:59:57` / `23:59`
- **Verification**: Run `./gradlew :core-astro:test` and ensure 100% passing tests.

---

## Phase 2: Data Models & Persistence (`core-model` & `core-data`)

### Task 2.1: Data Models (`core-model`)
- **Objective**: Define immutable data contracts for prayer times and application state.
- **Classes**:
  - `PrayerKey`: Enum representing all 18 rows (`IMSAK`, `FAJR`, `SOBH`, `PFSBH`, `SUNRISE`, `ZOHR`, `ASR_27`, `ASR_47`, `ASR_67`, `ASR_1`, `ASR_2`, `SUNSET`, `MAGHREB`, `ESHA`, `PMGHRB`, `PFESHA`, `NIMSHAB`, `DOA`).
  - `PrayerCategory`: `DAWN` (سحر و بامداد), `NOON` (نیمروز و عصر), `DUSK` (شامگاه و اوایل شب), `NIGHT` (شب و سحرگاه).
  - `PrayerRow`: `key: PrayerKey`, `labelFa: String`, `category: PrayerCategory`, `epochSeconds: Long`, `formattedTime: String`, `parameterDisplay: String?`.
  - `PrayerCalculationParams`: Immutable settings with defaults (`imsakAngle = 19.5`, `fajrAngle = 17.7`, `sobhAngle = 15.0`, `pfsbhAngle = 12.0`, `maghrebAngle = 4.5`, `eshaAngle = 13.0`, `asr27 = 2.0/7.0`, `asr47 = 4.0/7.0`, `asr67 = 6.0/7.0`, `asr1 = 1.0`, `asr2 = 2.0`, `showSeconds = true`, `showParams = true`, `hiddenKeys = setOf()`).
  - `GeoLocation`: `latitude: Double`, `longitude: Double`, `cityName: String`, `isAutoGps: Boolean`.
  - `IranianCity`: Enum of presets (Tehran, Mashhad, Isfahan, Tabriz, Shiraz, Qom, Ahvaz, Kermanshah, Rasht, Kerman, Yazd, Hamedan, Zahedan, Bandar Abbas, Sanandaj, Sari, Urmia).
  - `NextPrayerInfo`: `activePrayer: PrayerRow?`, `nextPrayer: PrayerRow`, `remainingSeconds: Long`, `progressPercent: Float`.
- **Verification**: Validate data model immutability and serialization.

### Task 2.2: DataStore Preferences Implementation (`core-data`)
- **Objective**: Implement thread-safe, atomic reactive persistence for coordinates, custom angles, and display preferences.
- **Keys**:
  - `LATITUDE`, `LONGITUDE`, `LOCATION_NAME`, `IS_AUTO_LOCATION`
  - `IMSAK_ANGLE`, `FAJR_ANGLE`, `SOBH_ANGLE`, `PFSBH_ANGLE`, `MAGHREB_ANGLE`, `ESHA_ANGLE`
  - `SHOW_SECONDS`, `SHOW_PARAMS`, `HIDDEN_KEYS`
- **Classes**:
  - `UserSettingsDataStore`: Exposes `val userSettingsFlow: Flow<UserSettings>`, suspend functions `updateLocation(...)`, `updateAngles(...)`, `toggleRowVisibility(...)`, `resetToDefaults()`.
- **Verification**: DataStore test verifying reading, writing, and fallback to Tehran defaults.

### Task 2.3: Persian Typography, Digits & Calendar Helpers (`core-data`)
- **Objective**: Create locale formatters and calendar conversion logic.
- **Details**:
  - `PersianDigits.toPersianDigits(input: String): String`: Maps `0-9` to `۰-۹`.
  - `PersianDigits.isolateRtlAngle(angle: Double): String`: Produces `"\u200F" + toPersianDigits(formatted) + "°"`.
  - `PersianCalendarHelper`: Converts Gregorian `LocalDate` to Solar Hijri (Jalali) date:
    - Calculates Jalali year, month, day.
    - Resolves Persian weekday names (`شنبه`, `یکشنبه`, `دوشنبه`, `سه‌شنبه`, `چهارشنبه`, `پنج‌شنبه`, `جمعه`).
    - Resolves Persian month names (`فروردین`, `اردیبهشت`, `خرداد`, `تیر`, `مرداد`, `شهریور`, `مهر`, `آبان`, `آذر`, `دی`, `بهمن`, `اسفند`).
  - `CountdownFormatter`: Formats remaining duration into Persian:
    - If $\ge 3600$: `X ساعت و Y دقیقه`
    - If $< 3600$: `M دقیقه و S ثانیه`
- **Verification**: Unit tests verifying `2026-10-28` converts to `چهارشنبه ۷ آبان ۱۴۰۵`.

### Task 2.4: Prayer Times Repository (`PrayerTimesRepository.kt`)
- **Objective**: Manage cached 48-hour calculation windows and expose reactive Flows to UI and widgets.
- **Methods**:
  - `fun getPrayerTimesForDate(date: LocalDate): Flow<List<PrayerRow>>`
  - `fun getNextPrayerInfo(now: Instant): Flow<NextPrayerInfo>`
  - `suspend fun refreshLocation()`
- **Verification**: Repository tests asserting emission of sorted prayer rows and calculation of next prayer.

---

## Phase 3: Companion Application UI (`Jetpack Compose`)

### Task 3.1: Material 3 Theming & RTL Layout Support (`core-ui`)
- **Objective**: Implement Iranian RTL design system with dynamic Material You theming.
- **Components**:
  - `PrayTimeTheme`: Dynamic color palette on Android 12+ (`dynamicDarkColorScheme` / `dynamicLightColorScheme`), fallback modern Islamic teal/emerald palettes for older Android versions.
  - Directionality: Enforce `CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl)`.
  - Persian typography typography styles (Headline, Title, Body, Label) tuned for clean rendering.
- **Verification**: Preview UI screens in both light and dark mode in RTL layout.

### Task 3.2: Main Screen Implementation (`MainScreen.kt`, `MainViewModel.kt`)
- **Objective**: Build the primary companion app screen.
- **Components**:
  - **Date Header Bar**:
    - Triple calendar card: Solar Hijri (e.g., `چهارشنبه ۷ آبان ۱۴۰۵`), Gregorian (`28 October 2026`), Lunar Hijri (`۱۵ ربیع‌الثانی ۱۴۴۸`).
    - Location badge with clickable link to Google Maps / OpenStreetMap.
  - **Hero Next Prayer Card**:
    - Prominent display of the upcoming prayer name (e.g., `اذان ظهر`).
    - Exact event time (e.g., `۱۱:۴۹:۵۹`).
    - Live countdown timer with smooth linear progress bar.
  - **Categorized 18-Row Prayer Cards**:
    - 4 collapsible/styled cards: Dawn (سحر و بامداد), Noon/Afternoon (نیمروز و عصر), Dusk (شامگاه و اوایل شب), Night (شب و سحرگاه).
    - Distinct visual highlight (e.g. `primaryContainer` background tint) for the currently active prayer row.
    - Each row displays: Persian title, time with Persian numerals, parameter tag (e.g., `-> ۱۹٫۵°` or `-> ۲/۷`).
  - **Day Navigation Bar**:
    - RTL-ordered bottom bar: `[ روز بعد ⬅️ ]` — `[ امروز ]` — `[ ➡️ روز قبل ]`.
    - Fast navigation between dates with instantaneous recalculation.
- **Verification**: Compose Preview and UI tests verifying interaction and day changing.

### Task 3.3: Settings Screen Implementation (`SettingsScreen.kt`, `SettingsViewModel.kt`)
- **Objective**: Complete user configuration interface matching Kahoo's `/tsettings` and `/location`.
- **Components**:
  - **Location Configuration Section**:
    - GPS auto-location toggle (with runtime permission handler for `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION`).
    - Preset dropdown for 17 major Iranian cities.
    - Manual latitude/longitude text fields with Persian digit and Persian decimal (`٫`) input tolerance.
  - **Astronomical Angle Tuning Section**:
    - Fajr, Imsak, Maghrib, Isha sliders and fine-steppers (`-0.1°` / `+0.1°`).
    - Asr shadow ratio selector ($2/7, 4/7, 6/7, 1.0, 2.0$).
    - "بازنشانی به مقادیر پیش‌فرض تهران" (Reset to defaults) button.
  - **Display Customization Section**:
    - Show seconds toggle (`HH:MM:SS` vs `HH:MM`).
    - Show parameters toggle (`show_params`).
    - Row Visibility Checklist: 18 checkboxes allowing users to show/hide any row.
- **Verification**: Validate that changing settings immediately mutates DataStore and updates prayer times.

---

## Phase 4: Home Screen Widgets (`Jetpack Glance`)

### Task 4.1: Glance Widget Setup & Provider (`feature-widget`)
- **Objective**: Setup `GlanceAppWidget` and `GlanceAppWidgetReceiver`.
- **Classes**:
  - `PrayTimeWidget: GlanceAppWidget()`: Uses `SizeMode.Responsive(setOf(MINIMAL_1X1, STANDARD_2X1, FULL_4X4))`.
  - `PrayTimeWidgetReceiver: GlanceAppWidgetReceiver()`: Handles system broadcasts, widget addition, and refresh requests.
  - `res/xml/praytime_widget_info.xml`: AppWidgetProviderInfo declaring min widths/heights, update periods, and preview layouts.
- **Verification**: Register widget in manifest and verify launcher widget picker shows correct preview.

### Task 4.2: 4x1 Minimal Banner Layout (`WidgetLayoutMinimal.kt`)
- **Objective**: Create compact banner widget for single-row home screen placement.
- **Elements**:
  - Next prayer badge (e.g., `🕌 اذان صبح`).
  - Live countdown label (e.g., `مانده: ۰۰:۴۲:۱۵`).
  - Event time in Persian digits (`۰۴:۴۸`).
  - Refresh button invoking `WidgetUpdateAction`.
- **Verification**: Validate layout rendering at $250 \times 50\text{ dp}$.

### Task 4.3: 4x2 Standard Card Layout (`WidgetLayoutStandard.kt`)
- **Objective**: Create medium-sized widget showing Hero countdown and canonical prayer milestones.
- **Elements**:
  - Top header: Active/Next prayer, remaining time, linear progress bar.
  - Bottom grid: 6 canonical prayer times (صبح, طلوع, ظهر, غروب, مغرب, نیمه‌شب) with active prayer highlighted.
  - Tap action: Deep link to `MainActivity`.
- **Verification**: Validate layout rendering at $250 \times 110\text{ dp}$.

### Task 4.4: 4x4 Comprehensive Table Layout (`WidgetLayoutFull.kt`)
- **Objective**: Create full-size table widget displaying Persian date header, city location, and all 18 rows.
- **Elements**:
  - Header: Persian date (e.g., `🗓 چهارشنبه ۷ آبان ۱۴۰۵`), location name, settings shortcut icon.
  - Hero banner with countdown.
  - Scrollable `LazyColumn` or responsive multi-column layout showing all non-hidden prayer rows with active indicator tint.
- **Verification**: Validate layout rendering at $250 \times 200+\text{ dp}$.

---

## Phase 5: Background Scheduling & Lifecycle Synchronization

### Task 5.1: Daily WorkManager Recalculation (`DailyMidnightWorker.kt`)
- **Objective**: Precompute 48 hours of prayer times at local midnight rollover.
- **Details**:
  - Scheduled as periodic work (`PeriodicWorkRequestBuilder<DailyMidnightWorker>(24, TimeUnit.HOURS)`), with initial delay set to target `00:00:05` Tehran time.
  - Computes prayer times for $D$ and $D+1$.
  - Triggers `PrayTimeWidget().updateAll(context)` to refresh all active widget instances.
  - Reschedules the upcoming exact prayer transition alarm.
- **Verification**: Test worker execution via `WorkManagerTestInitHelper`.

### Task 5.2: Exact Prayer Boundary Transitions (`PrayerBoundaryReceiver.kt`, `AlarmManager`)
- **Objective**: Zero-battery-drain, exact boundary updates when a prayer time arrives.
- **Details**:
  - `ExactAlarmScheduler.scheduleNextPrayerAlarm(context, nextPrayerTime)`:
    - Uses `alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)` on API 26-30.
    - On Android 12+ (API 31+), verifies `canScheduleExactAlarms()` before setting exact alarm; falls back to windowed alarm if permission revoked.
  - `PrayerBoundaryReceiver`:
    - Receives `ACTION_PRAYER_BOUNDARY`.
    - Signals `PrayTimeWidget().updateAll(context)` to advance active prayer highlight.
    - Posts optional notification / adhan sound if user enabled alerts.
    - Immediately schedules the alarm for the subsequent prayer boundary.
- **Verification**: Send mock broadcast and verify widget state advances.

---

## Phase 6: Verification, Testing & Build Verification

### Task 6.1: Full Astronomical Unit Test Suite
- **Objective**: Verify mathematical correctness and equivalence to `times_calc.py`.
- **Execution**: Run `./gradlew :core-astro:test` to verify:
  1. Golden Tehran test for 2026-10-16.
  2. Four seasonal astronomical boundary tests (Vernal Equinox, Summer Solstice, Autumnal Equinox, Winter Solstice).
  3. Leap year tests (Esfand 30 / February 29).
  4. Coordinate extremes (Parsabad Moghan 39.6° N, Chabahar 25.3° N).
- **Success Criteria**: 100% test pass with zero failures.

### Task 6.2: Data & Formatting Tests
- **Objective**: Verify Persian numeral conversions, Jalali date math, and DataStore serialization.
- **Execution**: Run `./gradlew :core-data:test`.
- **Success Criteria**: All date formats match `چهارشنبه ۷ آبان ۱۴۰۵` format, all digits are strictly Persian `۰-۹`, all degree symbols are preceded by `\u200F`.

### Task 6.3: Android Project Build & Assembly Check
- **Objective**: Ensure whole multi-module project compiles and packages cleanly.
- **Execution**: Run `./gradlew assembleDebug`.
- **Success Criteria**: Clean APK build with zero compiler warnings or lint errors.

---

## Detailed Task Checklist

| Phase | Task ID | Task Description | Target File(s) | Status |
|:---:|:---:|:---|:---|:---:|
| **0** | 0.1 | Create Version Catalog (`libs.versions.toml`) | `gradle/libs.versions.toml` | Pending |
| **0** | 0.2 | Create Root & Submodule Gradle Build Scripts | `build.gradle.kts`, `settings.gradle.kts` | Pending |
| **1** | 1.1 | Trigonometric & Math Foundation Helpers | `core-astro/.../Trig.kt`, `Rounding.kt` | Pending |
| **1** | 1.2 | USNO Solar Coordinates Algorithm | `core-astro/.../SolarCoordinates.kt` | Pending |
| **1** | 1.3 | Asr Shadow Geometry & Twilight Solver | `core-astro/.../PrayTimeEngine.kt` | Pending |
| **1** | 1.4 | Shia Night Subdivisions Implementation | `core-astro/.../PrayTimeEngine.kt` | Pending |
| **1** | 1.5 | 18 Rows Engine Assembly & Golden Test Suite | `core-astro/src/test/.../GoldenTest.kt` | Pending |
| **2** | 2.1 | Core Data Models (`PrayerRow`, `Settings`) | `core-model/.../PrayerRow.kt` | Pending |
| **2** | 2.2 | DataStore Persistence Implementation | `core-data/.../UserSettingsDataStore.kt` | Pending |
| **2** | 2.3 | Persian Calendar & Digits Helpers | `core-data/.../PersianCalendarHelper.kt` | Pending |
| **2** | 2.4 | Prayer Times Repository | `core-data/.../PrayerTimesRepository.kt` | Pending |
| **3** | 3.1 | Material 3 Theme, Typography & RTL tokens | `core-ui/.../Theme.kt`, `Type.kt` | Pending |
| **3** | 3.2 | Main Screen UI & ViewModels | `app/.../MainScreen.kt`, `MainViewModel.kt` | Pending |
| **3** | 3.3 | Settings Screen UI & ViewModels | `app/.../SettingsScreen.kt` | Pending |
| **4** | 4.1 | Glance Widget Provider & Info Metadata | `feature-widget/.../PrayTimeWidget.kt` | Pending |
| **4** | 4.2 | 4x1 Minimal Banner Widget Layout | `feature-widget/.../WidgetLayoutMinimal.kt` | Pending |
| **4** | 4.3 | 4x2 Standard Card Widget Layout | `feature-widget/.../WidgetLayoutStandard.kt` | Pending |
| **4** | 4.4 | 4x4 Comprehensive Table Widget Layout | `feature-widget/.../WidgetLayoutFull.kt` | Pending |
| **5** | 5.1 | Daily Midnight WorkManager Worker | `app/.../DailyMidnightWorker.kt` | Pending |
| **5** | 5.2 | AlarmManager Exact Prayer Boundary Receiver | `app/.../PrayerBoundaryReceiver.kt` | Pending |
| **6** | 6.1 | Pure Astro Unit Testing Execution | `./gradlew :core-astro:test` | Pending |
| **6** | 6.2 | Data & Formatting Unit Tests | `./gradlew :core-data:test` | Pending |
| **6** | 6.3 | Complete Debug APK Build Verification | `./gradlew assembleDebug` | Pending |

---

## Verification & Acceptance Milestones

1. **Milestone 1 (Astro Engine Parity)**:
   - Command: `./gradlew :core-astro:test`
   - Gate: All 18 rows for Tehran 2026-10-16 must match `times_calc.py` down to the exact second.
2. **Milestone 2 (Companion App Functionality)**:
   - Dynamic switching of Iranian city presets updates all 18 rows in real-time.
   - Day navigation (`tn:PREV / TODAY / NEXT`) computes consecutive days without UI stutter.
   - Manual coordinate input properly parses Persian digits and momayyez.
3. **Milestone 3 (Home Screen Widget Experience)**:
   - Responsive layouts cleanly adapt to 4x1, 4x2, and 4x4 launcher grid dimensions.
   - RTL text rendering is correct (degree signs render to the right of Persian numbers without glyph flipping).
   - Exact alarm triggers boundary change without background battery drain.
4. **Milestone 4 (Build Verification)**:
   - Command: `./gradlew assembleDebug` succeeds with zero errors.
