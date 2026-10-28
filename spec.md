# Product & Technical Specification: PrayTime Android App & Widget

**Version:** 1.0.0  
**Status:** Approved for Implementation  
**Target Platform:** Android 8.0+ (API Level 26+)  
**Primary Design Target:** Android 12+ (API Level 31+) with Material You Dynamic Theming  
**Reference Implementation:** Kahoo `/times` Engine (`intime.ir` 18-row standard)  

---

## 1. Executive Summary & Product Scope

### 1.1 Overview
The **PrayTime Android Widget & Companion Application** is an offline-first, mathematically rigorous Islamic prayer times solution for Android. It faithfully reproduces the Iranian **18-row prayer times standard** established by AliReza Moazami (`intime.ir`), as implemented in the `/times` command of the Kahoo system.

Unlike conventional prayer time applications that calculate only 5 or 6 primary prayers and rely on periodic web-scraping or external APIs, this application implements a **standalone, zero-dependency Kotlin astronomical engine** based on Dr. Hamid Zarrabi-Zadeh's *PrayTimes* algorithm. It computes exact twilight thresholds, Asr gnomon shadow proportions, and Shia jurisprudence night subdivisions entirely on-device.

### 1.2 Core Scope & Deliverables
1. **Standalone Astronomical Calculation Engine (`praytime-core`)**:
   - Zero external dependencies; pure Kotlin library.
   - Millisecond-precise astronomical calculations using USNO approximate solar coordinates.
   - Comprehensive implementation of all 18 standard Iranian prayer rows.
   - Exact parity with the Kahoo calculation engine (`times_calc.py`).
2. **Android Home Screen AppWidget (`praytime-widget`)**:
   - Built with **Jetpack Glance** (leveraging Jetpack Compose declarative paradigms for widgets) with RemoteViews underpinnings.
   - Multi-size responsive layouts:
     - **4x1 Minimal Banner**: Active/Next prayer, live countdown, refresh action.
     - **4x2 Standard Card**: Next prayer hero countdown + 6 primary prayer milestones.
     - **4x3 / 4x4 Comprehensive Table**: Full scrollable/configurable 18-row table with visual group markers and active prayer highlighting.
   - Native Right-to-Left (RTL) layout with Persian digits (`۰۱۲۳۴۵۶۷۸۹`), bidirectional text isolation, and Material 3 Dynamic Color support.
3. **Companion Management Application (`praytime-app`)**:
   - **Main Screen**: Date display in 3 calendars (Solar Hijri / Jalali, Lunar Hijri, Gregorian), visual categorized 18-row table, active prayer indicator with progress bar, day-by-day navigation (`tn:PREV / TODAY / NEXT`).
   - **Settings & Calibration Screen**: GPS auto-detection, curated Iranian city presets, manual coordinate input with Persian numeral normalization, fine-grained angle/shadow ratio editors (`tsettings`), row visibility toggles, and second-precision toggles.
   - **Background Alarms & Notifications**: Exact alarms for prayer transitions and optional adhan/reminder audio notifications.

---

## 2. System Architecture & Tech Stack

The application follows Modern Android Development (MAD) best practices, Clean Architecture, and an offline-first reactive pattern.

```mermaid
flowchart TD
    subgraph UI_Layer["UI Layer (Jetpack Compose & Glance)"]
        MainActivity["MainActivity (Compose Navigation)"]
        MainScreen["MainScreen (18-Row Table, Hero Timer)"]
        SettingsScreen["SettingsScreen (GPS, Angles, Visibility)"]
        WidgetGlance["PrayTimeGlanceWidget (4x1, 4x2, 4x4)"]
        WidgetReceiver["GlanceAppWidgetReceiver / AppWidgetProvider"]

        MainActivity --> MainScreen
        MainActivity --> SettingsScreen
        WidgetReceiver --> WidgetGlance
    end

    subgraph Domain_Layer["Domain Layer (Kotlin Multiplatform / Pure JVM)"]
        CalcEngine["PrayTimeEngine (Hamid Zarrabi-Zadeh Port)"]
        GetPrayerTimesUseCase["GetPrayerTimesUseCase"]
        GetNextPrayerUseCase["GetNextPrayerUseCase"]
        FormatPrayerTimesUseCase["FormatPrayerTimesUseCase"]

        GetPrayerTimesUseCase --> CalcEngine
        GetNextPrayerUseCase --> CalcEngine
    end

    subgraph Data_Layer["Data Layer (Offline-First Persistence)"]
        TimesRepo["PrayerTimesRepository"]
        PrefsStore["DataStore<UserSettings>"]
        LocationSource["FusedLocationDataSource"]

        TimesRepo --> PrefsStore
        TimesRepo --> LocationSource
        TimesRepo --> CalcEngine
    end

    subgraph Background_Layer["Background Execution & Scheduling"]
        WorkMgr["WorkManager (DailyMidnightWorker)"]
        AlarmMgr["AlarmManager (Exact Prayer Transition Alarms)"]
        AlarmReceiver["PrayerBoundaryBroadcastReceiver"]

        WorkMgr --> TimesRepo
        AlarmMgr --> AlarmReceiver
        AlarmReceiver --> WidgetGlance
        AlarmReceiver --> TimesRepo
    end

    MainScreen --> GetPrayerTimesUseCase
    MainScreen --> GetNextPrayerUseCase
    SettingsScreen --> TimesRepo
    WidgetGlance --> TimesRepo
    WidgetGlance --> GetNextPrayerUseCase
```

### 2.1 Technology Matrix
| Component | Technology | Version / Specification | Purpose |
|---|---|---|---|
| **Language** | Kotlin | 2.1+ | Primary development language |
| **UI Framework** | Jetpack Compose | BOM 2024.10+ | Declarative companion app UI |
| **Widget Framework** | Jetpack Glance | 1.1.0+ | Compose-based AppWidget UI |
| **Design System** | Material 3 (Material You) | Dynamic Colors | Theming, adaptive contrast |
| **Async & Streams** | Coroutines & Flow | 1.9+ | Background computation & reactive UI |
| **Local Storage** | Jetpack DataStore (Proto/Preferences) | 1.1+ | Atomic storage of coordinates and settings |
| **Background Tasks** | WorkManager | 2.10+ | Midnight recalculation & periodic sync |
| **Exact Scheduling**| Android `AlarmManager` | `setExactAndAllowWhileIdle` | Zero-drift prayer boundary wakeups |
| **Location Services**| Google Play Services Location | 21.3+ | FusedLocationProvider for GPS setup |
| **Calendar Systems**| `java.time` + `PersianDate` | JSR-310 | Jalali (Solar Hijri) & Gregorian conversion |

### 2.2 Module Structure
The project is organized into modular Gradle modules to enforce separation of concerns:
```
praytime-android/
├── core-astro/              # Pure Kotlin, zero-dependency astronomical engine (JVM/Android)
│   ├── src/main/kotlin/     # PrayTimeEngine, SunPosition, JulianDay, Trig
│   └── src/test/kotlin/     # Comprehensive unit tests & Golden test suite
├── core-model/              # Data models, enums (PrayerType, CalculationSettings, GeoPoint)
├── core-data/               # DataStore implementation, LocationManager, Repository
├── core-ui/                 # Design tokens, RTL typography, Persian digit formatters, M3 theme
├── feature-widget/          # Jetpack Glance layouts, WidgetReceiver, RemoteViews fallbacks
└── app/                     # Compose navigation, MainScreen, SettingsScreen, Notifications, Application class
```

---

## 3. Core Astronomical Calculation Engine (`core-astro`)

### 3.1 Astronomical Principles (Dr. Hamid Zarrabi-Zadeh Port)
The core engine computes the sun's position using the **US Naval Observatory (USNO)** approximate solar coordinate formulas, calculating the Julian Day offset from the J2000.0 epoch ($2451545.0$ TT).

#### Step 1: Julian Day Offset ($D$)
Given Unix millisecond epoch timestamp $T_{\text{utc}}$, fractional day offset time $t$ (hours), and observer longitude $\lambda$ (degrees East):
$$D = \frac{T_{\text{utc}}}{86400000} - 10957.5 + \frac{t}{24} - \frac{\lambda}{360}$$
*(Where $10957.5 = 2451545.0 - 2440587.5$, representing days between Unix Epoch and J2000.0).*

#### Step 2: Solar Coordinates
1. **Mean Solar Anomaly ($M$)**:
   $$M = (357.529^\circ + 0.98560028^\circ \times D) \pmod{360^\circ}$$
2. **Mean Solar Longitude ($q$)**:
   $$q = (280.459^\circ + 0.98564736^\circ \times D) \pmod{360^\circ}$$
3. **Apparent Ecliptic Longitude ($L$)**:
   $$L = (q + 1.915^\circ \sin(M) + 0.020^\circ \sin(2M)) \pmod{360^\circ}$$
4. **Obliquity of the Ecliptic ($\epsilon$)**:
   $$\epsilon = 23.439^\circ - 0.00000036^\circ \times D$$
5. **Right Ascension ($RA$)**:
   $$RA = \left( \frac{\text{atan2}(\cos\epsilon \sin L, \cos L)}{15^\circ} \right) \pmod{24\text{ hours}}$$
6. **Solar Declination ($\delta$)**:
   $$\delta = \arcsin(\sin\epsilon \sin L)$$
7. **Equation of Time ($EqT$)**:
   $$EqT = \frac{q}{15} - RA \quad (\text{in hours})$$

#### Step 3: Solar Noon (Dhuhr)
Local Solar Noon occurs at solar transit:
$$\text{MidDay} = (12.0 - EqT) \pmod{24\text{ hours}}$$

#### Step 4: Hour Angle & Sun Altitude Crossing
To find the local solar time when the sun reaches an altitude angle $\alpha$ relative to the horizon:
$$\cos(H) = \frac{-\sin(\alpha) - \sin(\phi)\sin(\delta)}{\cos(\phi)\cos(\delta)}$$
*(where $\phi$ is observer latitude).*
- If $\cos(H) > 1$ or $\cos(H) < -1$, the sun does not reach altitude $\alpha$ (polar day/night).
- The hour offset is $\Delta t = \frac{\arccos(\cos H)}{15^\circ}$.
- **Morning Events (Dawn, Sunrise)**: $T = \text{MidDay} - \Delta t$
- **Afternoon Events (Sunset, Dusk)**: $T = \text{MidDay} + \Delta t$

#### Step 5: Asr Shadow Lengths
The altitude of the sun $\alpha_{\text{asr}}$ when the shadow of a vertical gnomon equals $t$ times its length plus the minimum noon shadow is given by:
$$\alpha_{\text{asr}} = -\operatorname{arccot}(t + \tan|\phi - \delta|)$$
Where $t$ takes the shadow ratio values: $2/7, 4/7, 6/7, 1.0, 2.0$.

---

### 3.2 The 18 Rows Mathematical Specification

The engine computes exactly 18 distinct astronomical markers for each civil date:

| # | Key | Persian Display Label | Category | Astronomical Definition / Formula | Default Parameter |
|---|---|---|---|---|---|
| 1 | `imsak` | امساک سحر | Dawn | Sun depression angle $\alpha = 19.5^\circ$ | **19.5°** |
| 2 | `fajr` | اذان صبح | Dawn | Sun depression angle $\alpha = 17.7^\circ$ (Univ. of Tehran Geophysics standard) | **17.7°** |
| 3 | `sobh` | نماز صبح | Dawn | Sun depression angle $\alpha = 15.0^\circ$ (Precautionary Fajr) | **15.0°** |
| 4 | `pfsbh` | پایان فضیلت صبح | Dawn | Sun depression angle $\alpha = 12.0^\circ$ (End of Fajr preferred time) | **12.0°** |
| 5 | `sunrise` | طلوع آفتاب | Dawn | True sunrise: upper limb at horizon ($\alpha = 0.833^\circ$) | **0.833°** |
| 6 | `zohr` | ظهر | Noon | Solar transit ($\text{MidDay} = 12 - EqT$) | Fixed solar transit |
| 7 | `asr27` | ۲ قدم | Afternoon | Gnomon shadow ratio $t = \frac{2}{7} \approx 0.285714$ | **2/7** |
| 8 | `asr47` | ۴ قدم | Afternoon | Gnomon shadow ratio $t = \frac{4}{7} \approx 0.571429$ | **4/7** |
| 9 | `asr67` | ۶ قدم | Afternoon | Gnomon shadow ratio $t = \frac{6}{7} \approx 0.857143$ | **6/7** |
| 10 | `asr1` | مثل | Afternoon | Gnomon shadow ratio $t = 1.0$ (Shadow equals gnomon) | **1.0 (مثل)** |
| 11 | `asr2` | مثلین | Afternoon | Gnomon shadow ratio $t = 2.0$ (Shadow equals twice gnomon) | **2.0 (مثلین)** |
| 12 | `sunset` | غروب آفتاب | Dusk | True sunset: upper limb at horizon ($\alpha = 0.833^\circ$) | **0.833°** |
| 13 | `maghreb` | مغرب | Dusk | Eastern redness clearance (*Humrah Mashriqiyyah*): $\alpha = 4.5^\circ$ | **4.5°** |
| 14 | `esha` | پایان فضیلت مغرب و شروع فضیلت عشاء | Dusk | Twilight disappearance (*Al-Shafaq*): $\alpha = 13.0^\circ$ | **13.0°** |
| 15 | `pmghrb` | پایان فضیلت مغرب برای مسافر | Night | Night start $+ \frac{1}{4}$ of night duration | **1/4 of night** |
| 16 | `pfesha` | پایان فضیلت عشاء | Night | Night start $+ \frac{1}{3}$ of night duration | **1/3 of night** |
| 17 | `nimshab` | نیمه‌شب | Night | Night start $+ \frac{1}{2}$ of night duration (Shia midnight) | **1/2 of night** |
| 18 | `doa` | یک‌ششم نیمه‌دوم شب (انتهای زمان دعا) | Night | Night start $+ \frac{7}{12}$ of night duration | **7/12 of night** |

---

### 3.3 Shia Night Subdivisions Calculation
The night (*al-layl*) spans from sunset of day $D$ to dawn of day $D+1$:
1. **Night Start ($T_{\text{night\_start}}$)**:
   - If `night_start_angle == 0.0`: Astronomical sunset ($0.833^\circ$) of day $D$.
   - If `night_start_angle > 0.0`: Evening twilight crossing at `night_start_angle` (e.g. Maghrib $4.5^\circ$).
2. **Night End ($T_{\text{night\_end}}$)**:
   - Evaluated on **the next calendar day ($D+1$)**.
   - If `night_end_angle == 0.0`: Sunrise ($0.833^\circ$) of day $D+1$.
   - If `night_end_angle > 0.0`: Dawn crossing at `night_end_angle` of day $D+1$ (Default: **$19.5^\circ$** dawn).
3. **Total Night Duration**:
   $$\Delta T_{\text{night}} = T_{\text{night\_end}} - T_{\text{night\_start}} \quad (\text{in seconds})$$
4. **Fraction Formulas**:
   - `pmghrb`: $T_{\text{night\_start}} + \frac{1}{4} \Delta T_{\text{night}}$
   - `pfesha`: $T_{\text{night\_start}} + \frac{1}{3} \Delta T_{\text{night}}$
   - `nimshab`: $T_{\text{night\_start}} + \frac{1}{2} \Delta T_{\text{night}}$
   - `doa`: $T_{\text{night\_start}} + \left(\frac{1}{2} + \frac{1}{12}\right) \Delta T_{\text{night}} = T_{\text{night\_start}} + \frac{7}{12} \Delta T_{\text{night}}$

---

### 3.4 Arithmetic Rounding & Timezone Handling

#### Arithmetic Half-Up Rounding Rule
To prevent 1-minute discrepancies observed when using banker's rounding (`Math.round` in Python or standard IEEE-754 rounding), the Kotlin engine implements strict arithmetic half-up rounding:
```kotlin
fun halfUpSecond(seconds: Double): Long =
    floor(seconds + 0.5).toLong()

fun halfUpMinute(seconds: Double): Long =
    floor(seconds / 60.0 + 0.5).toLong()
```

#### Timezone & Daylight Saving Time (DST)
- **Timezone**: Default is `ZoneId.of("Asia/Tehran")`.
- **Permanent UTC+03:30**: On September 21, 2022, the Islamic Republic of Iran officially abolished daylight saving time. Standard time in Iran is permanently fixed at **UTC+03:30**. The engine uses `java.time.ZonedDateTime` with `Asia/Tehran`, ensuring full historical and modern correctness.

---

### 3.5 Core Kotlin Engine Architecture

```kotlin
// Data classes & Configuration in core-astro
data class GeoLocation(val latitude: Double, val longitude: Double)

data class CalculationSettings(
    val imsakAngle: Double = 19.5,
    val fajrAngle: Double = 17.7,
    val sobhAngle: Double = 15.0,
    val pfsbhAngle: Double = 12.0,
    val maghrebAngle: Double = 4.5,
    val eshaAngle: Double = 13.0,
    val nightStartAngle: Double = 0.0,
    val nightEndAngle: Double = 19.5,
    val asr27Ratio: Double = 2.0 / 7.0,
    val asr47Ratio: Double = 4.0 / 7.0,
    val asr67Ratio: Double = 6.0 / 7.0,
    val asr1Ratio: Double = 1.0,
    val asr2Ratio: Double = 2.0,
    val showSeconds: Boolean = true,
    val showParameters: Boolean = true,
    val hiddenRows: Set<String> = emptySet()
)

data class PrayerRowResult(
    val key: String,
    val labelFa: String,
    val timestampSeconds: Long, // Epoch seconds (half-up rounded)
    val formattedTime: String,  // e.g. "۰۴:۴۸:۰۳" or "۰۴:۴۸"
    val parameterDisplay: String? // e.g. "\u200F۱۹٫۵°" or "۲/۷"
)

class PrayTimeEngine(private val zoneId: ZoneId = ZoneId.of("Asia/Tehran")) {
    fun computeDay(
        location: GeoLocation,
        date: LocalDate,
        settings: CalculationSettings = CalculationSettings()
    ): List<PrayerRowResult> {
        // Implementation of USNO formulas + 18 row pipeline
    }
}
```

---

## 4. Android Home Screen Widget (Jetpack Glance)

The widget is developed using **Jetpack Glance 1.1+**, providing a modern Compose-based developer experience while emitting optimized Android `RemoteViews` capable of running seamlessly on Android 8 through Android 15+.

### 4.1 Widget Layout Variants & Size Classes

| Variant | Grid Size | Min Size (dp) | Key Components |
|---|---|---|---|
| **Minimal Banner** | 4x1 | 250 x 50 | Next prayer badge, remaining time countdown, prayer time, refresh action. |
| **Standard Card** | 4x2 | 250 x 110 | Next prayer hero header (time + countdown progress), horizontal grid of 6 canonical prayer times (Fajr, Sunrise, Dhuhr, Sunset, Maghrib, Midnight). |
| **Full Table Card** | 4x3 / 4x4 | 250 x 200+ | Header with Persian date & location, scrollable or multi-column 18-row table with visual group dividers and active row indicator. |

```
+-------------------------------------------------------------------+
| 4x1 Minimal Banner                                                |
| [ 🕌 اذان صبح ]   [ مانده: ۰۰:۴۲:۱۵ ]   [ ۰۴:۴۸ ]   [ 🔄 ]        |
+-------------------------------------------------------------------+

+-------------------------------------------------------------------+
| 4x2 Standard Card                                                 |
| 🕌 اذان صبح — در حال انتظار                                      |
| ۰۴:۴۸:۰۳                                  ۴۲ دقیقه و ۱۵ ثانیه باقی‌مانده |
| [====================================...................] 72%     |
| ----------------------------------------------------------------- |
|  صبح       طلوع       ظهر       غروب       مغرب      نیمه‌شب      |
| ۰۴:۴۸     ۰۶:۱۱     ۱۱:۴۹     ۱۷:۲۷     ۱۷:۴۶     ۲۳:۰۴       |
+-------------------------------------------------------------------+

+-------------------------------------------------------------------+
| 4x4 Comprehensive Table                                           |
| 🗓 چهارشنبه ۷ آبان ۱۴۰۵   📍 تهران (۳۵.۷۰، ۵۱.۳۹)         [ ⚙️ ]  |
| 🕌 رویداد بعدی: اذان ظهر (۱۱:۴۹:۵۹) — ۲ ساعت و ۱۴ دقیقه مانده       |
| ----------------------------------------------------------------- |
|  امساک سحر                     ۰۴:۳۹:۱۰                 ۱۹٫۵°     |
| ▶ اذان صبح                     ۰۴:۴۸:۰۳                 ۱۷٫۷°     |
|  نماز صبح                      ۰۵:۰۱:۲۲                   ۱۵°     |
|  پایان فضیلت صبح               ۰۵:۱۶:۴۵                   ۱۲°     |
|  طلوع آفتاب                    ۰۶:۱۱:۳۳                           |
|  ظهر                           ۱۱:۴۹:۵۹                           |
|  ۲ قدم                         ۱۳:۴۲:۱۱                   ۲/۷     |
|  ۴ قدم                         ۱۴:۲۳:۰۵                   ۴/۷     |
|  ... (بقیه ردیف‌ها با اسکرول یا نمایش چندستونه)                   |
+-------------------------------------------------------------------+
```

### 4.2 Next Prayer Indicator & Countdown Strategy

#### Dynamic Target Determination
1. Fetch sorted 18 rows for today $D$ and tomorrow $D+1$.
2. Filter for canonical user-alertable milestones: `fajr`, `sunrise`, `zohr`, `sunset`, `maghreb`, `nimshab`.
3. Locate the first milestone where $T_{\text{event}} > T_{\text{current}}$.
4. Calculate duration $\Delta T = T_{\text{event}} - T_{\text{current}}$:
   - If $\Delta T \ge 3600$: format as `X ساعت و Y دقیقه`.
   - If $\Delta T < 3600$: format as `M دقیقه و S ثانیه`.
5. In RemoteViews / Glance, use Android's native `TextClock` and `Chronometer` count-down style where available to eliminate per-second battery-draining wakeups, complemented by exact alarms for boundary transitions.

### 4.3 RTL & Persian Typography
- **Numeral Transformation**: Strict conversion from ASCII (`0..9`) to Persian glyphs (`۰..۹`).
- **Directional Isolation (`\u200F`)**: Degree symbols appended to values must be wrapped with Right-to-Left Marks (e.g. `"\u200F" + faDigits(angle) + "°"`) so that the degree circle does not jump to the wrong side in RTL containers.
- **Font Stack**: System font default with fallback support for Vazirmatn or Shabnam when bundled.

### 4.4 Material 3 Theming & Dynamic Colors
- Leverages `GlanceTheme.colors` mapping to Android 12+ system wallpaper palette.
- Explicit high-contrast foreground/background token pairs for dark mode and light mode.
- Active prayer row is tinted with `MaterialTheme.colorScheme.primaryContainer` and text in `onPrimaryContainer`.

### 4.5 User Interactions & Actions
- **Tap Next Prayer Card / Header**: Opens companion app's `MainScreen`.
- **Tap Specific Row**: Opens `MainScreen` with that prayer highlighted and displays its jurisprudence details.
- **Tap Settings Icon**: Direct intent to `SettingsActivity`.
- **Tap Refresh Button**: Invokes `GlanceAppWidget.update()` via `ActionCallback` to immediately refresh coordinates and calculate times.

---

## 5. Companion Application UI & Settings

### 5.1 Main Screen
- **Date Header Card**:
  - Solar Hijri (Jalali): e.g. `چهارشنبه ۷ آبان ۱۴۰۵`
  - Gregorian: e.g. `28 October 2026`
  - Lunar Hijri: e.g. `۱۵ ربیع‌الثانی ۱۴۴۸`
- **Next Prayer Hero Card**:
  - Large Persian numerals countdown.
  - Linear smooth progress bar illustrating progress through the current prayer interval.
- **Categorized 18-Row Table**:
  - Divided into 4 clear collapsible/visual cards:
    1. **سحر و بامداد (Dawn)**: امساک سحر، اذان صبح، نماز صبح، پایان فضیلت صبح، طلوع آفتاب.
    2. **نیمروز و عصر (Noon & Afternoon)**: ظهر، ۲ قدم، ۴ قدم، ۶ قدم، مثل، مثلین، غروب آفتاب.
    3. **شامگاه و اوایل شب (Dusk)**: مغرب، پایان فضیلت مغرب و شروع فضیلت عشاء، پایان فضیلت مغرب برای مسافر.
    4. **شب و سحرگاه (Night)**: پایان فضیلت عشاء، نیمه‌شب شرعی، یک‌ششم نیمه‌دوم شب (انتهای زمان دعا).
- **Day Navigation Bar**:
  - RTL-oriented navigation: `[ روز بعد ⬅️ ]` — `[ امروز ]` — `[ ➡️ روز قبل ]`.

### 5.2 Settings Screen
- **Location Configuration**:
  - **Auto-GPS Toggle**: Requests `ACCESS_FINE_LOCATION` or `ACCESS_COARSE_LOCATION` and listens via `FusedLocationProviderClient`.
  - **City Presets Dropdown**: Major Iranian cities (Tehran, Mashhad, Isfahan, Tabriz, Shiraz, Qom, Ahvaz, Kermanshah, Rasht, Kerman, Yazd, Hamedan, Zahedan, Bandar Abbas).
  - **Manual Lat / Long Entry**: Persian and Arabic-Indic digit parser supporting both dot (`.`) and Persian momayyez (`٫`).
- **Astronomical Parameters (Mirroring Kahoo `/tsettings`)**:
  - Slider and fine-stepper (`-0.1° / +0.1°`) for Fajr ($10^\circ - 25^\circ$), Maghrib ($3^\circ - 10^\circ$), Isha ($10^\circ - 20^\circ$), Imsak ($15^\circ - 25^\circ$).
  - Asr shadow ratio selectors ($2/7, 4/7, 6/7, 1.0, 2.0$).
  - Reset to Defaults button (`بازنشانی به مقادیر پیش‌فرض تهران`).
- **Display Customization**:
  - Toggle seconds (`HH:MM:SS` vs `HH:MM`).
  - Toggle parameter display annotations (`-> ۱۹٫۵°`).
  - Row Visibility Manager: Multi-select checklist allowing the user to hide any of the 18 rows.
- **Notifications & Adhan**:
  - Per-prayer alarm toggles (audio adhan playback or silent status bar notification).

---

## 6. Background Scheduling, Lifecycle & Battery Optimization

To ensure 100% accuracy while maintaining strict zero-battery-drain standards and complying with Android Doze mode:

```mermaid
sequenceDiagram
    autonumber
    participant System as Android OS
    participant WM as WorkManager (MidnightWorker)
    participant Data as DataStore / TimesRepo
    participant AM as AlarmManager (Exact)
    participant Receiver as PrayerBoundaryReceiver
    participant Widget as GlanceAppWidget

    Note over System,WM: Daily Recalculation at 00:00:05
    System->>WM: Trigger DailyMidnightWorker
    WM->>Data: Compute times for today + tomorrow
    WM->>Data: Persist calculated times
    WM->>Widget: Update Glance widget state
    WM->>AM: Schedule next prayer exact alarm

    Note over System,AM: Exact Boundary Crossing (e.g. Fajr 04:48:03)
    AM->>Receiver: onReceive(ACTION_PRAYER_TRANSITION)
    Receiver->>Widget: Trigger Glance update (Highlight next row)
    Receiver->>System: Post Notification / Play Adhan (if enabled)
    Receiver->>AM: Schedule next milestone alarm (Sunrise 06:11:33)
```

### 6.1 Daily WorkManager (`DailyMidnightWorker`)
- Scheduled as a `PeriodicWorkRequest` with a 24-hour interval, constrained to run when idle or around `00:00:05` local time.
- Pre-computes 48 hours of prayer times and caches them in DataStore.
- Refreshes all Glance widget instances.

### 6.2 Exact Boundary Transitions (`AlarmManager`)
- Operating systems from Android 12+ restrict exact alarms. The app declares `SCHEDULE_EXACT_ALARM` and gracefully falls back to windowed alarms if exact alarm permissions are revoked.
- When an exact prayer boundary arrives, `PrayerBoundaryReceiver` wakes the device via `setExactAndAllowWhileIdle`, transitions the active prayer highlight on the widget, and immediately schedules the subsequent prayer alarm.

### 6.3 Glance Widget Update Efficiency
- Widget state is stored in `GlanceAppWidget.stateDefinition = PreferencesGlanceStateDefinition`.
- Updates occur only on:
  1. Boundary transitions (exact alarms).
  2. Location change.
  3. Settings mutation.
  4. Manual user refresh button tap.
- No continuous background loops or polling threads exist.

---

## 7. Data Models & Storage Schema

### 7.1 DataStore Preferences Keys
```kotlin
object PreferencesKeys {
    val LATITUDE = doublePreferencesKey("latitude")
    val LONGITUDE = doublePreferencesKey("longitude")
    val LOCATION_NAME = stringPreferencesKey("location_name")
    val IS_AUTO_LOCATION = booleanPreferencesKey("is_auto_location")
    
    // Angles
    val IMSAK_ANGLE = doublePreferencesKey("imsak_angle")
    val FAJR_ANGLE = doublePreferencesKey("fajr_angle")
    val SOBH_ANGLE = doublePreferencesKey("sobh_angle")
    val PFSBH_ANGLE = doublePreferencesKey("pfsbh_angle")
    val MAGHREB_ANGLE = doublePreferencesKey("maghreb_angle")
    val ESHA_ANGLE = doublePreferencesKey("esha_angle")
    
    // Asr Ratios
    val ASR_27 = doublePreferencesKey("asr_27")
    val ASR_47 = doublePreferencesKey("asr_47")
    val ASR_67 = doublePreferencesKey("asr_67")
    val ASR_1 = doublePreferencesKey("asr_1")
    val ASR_2 = doublePreferencesKey("asr_2")
    
    // Display Preferences
    val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
    val SHOW_PARAMS = booleanPreferencesKey("show_params")
    val HIDDEN_ROWS = stringSetPreferencesKey("hidden_rows")
}
```

---

## 8. Verification, Testing & Acceptance Criteria

### 8.1 Golden Acceptance Test Suite (Tehran Reference)
Every build of the astronomical calculation engine must pass an automated unit test suite matching the reference values computed by Kahoo's `times_calc.py` for **Tehran (`35.7021° N, 51.3957° E`) on October 16, 2026** (Standard Iran Time UTC+03:30):

| Key | Label | Golden Target (`HH:MM:SS`) | Golden Target (`HH:MM`) | Allowed Tolerance |
|---|---|---|---|---|
| `imsak` | امساک سحر | **04:39:10** | **04:39** | $\pm 0$ seconds |
| `fajr` | اذان صبح | **04:48:03** | **04:48** | $\pm 0$ seconds |
| `sobh` | نماز صبح | **05:01:22** | **05:01** | $\pm 0$ seconds |
| `pfsbh` | پایان فضیلت صبح | **05:16:45** | **05:16** | $\pm 0$ seconds |
| `sunrise` | طلوع آفتاب | **06:11:33** | **06:12** | $\pm 0$ seconds |
| `zohr` | ظهر | **11:49:59** | **11:50** | $\pm 0$ seconds |
| `asr27` | ۲ قدم | **13:42:11** | **13:42** | $\pm 0$ seconds |
| `asr47` | ۴ قدم | **14:23:05** | **14:23** | $\pm 0$ seconds |
| `asr67` | ۶ قدم | **14:50:19** | **14:50** | $\pm 0$ seconds |
| `asr1` | مثل | **15:01:44** | **15:01** | $\pm 0$ seconds |
| `asr2` | مثلین | **15:48:32** | **15:48** | $\pm 0$ seconds |
| `sunset` | غروب آفتاب | **17:27:53** | **17:28** | $\pm 0$ seconds |
| `maghreb` | مغرب | **17:46:11** | **17:46** | $\pm 0$ seconds |
| `esha` | پایان فضیلت مغرب و شروع فضیلت عشاء | **18:28:40** | **18:28** | $\pm 0$ seconds |
| `pmghrb` | پایان فضیلت مغرب برای مسافر | **20:16:54** | **20:16** | $\pm 0$ seconds |
| `pfesha` | پایان فضیلت عشاء | **21:12:30** | **21:12** | $\pm 0$ seconds |
| `nimshab` | نیمه‌شب | **23:04:41** | **23:04** | $\pm 0$ seconds |
| `doa` | یک‌ششم نیمه‌دوم شب | **23:59:57** | **23:59** | $\pm 0$ seconds |

### 8.2 Boundary & Stress Tests
- **Equinox & Solstice Test**: Test calculations on Vernal Equinox (March 20), Summer Solstice (June 21), Autumnal Equinox (September 22), and Winter Solstice (December 21).
- **Leap Year Verification**: Correct handling of Esfand 30 and February 29 leap dates.
- **Coordinate Extremes**: Robustness checks for northern and southern Iranian borders (e.g. Parsabad Moghan at 39.6° N, Chabahar at 25.3° N).
- **RTL & Number Rendering**: Assert that all strings output Persian digits and include `\u200F` before degree symbols.

---

## 9. Implementation Roadmap & Milestones

1. **Milestone 1 — Core Astronomical Engine (`core-astro`)**:
   - Port USNO trigonometry formulas and PrayTimes algorithm into pure Kotlin.
   - Implement `halfUpSecond` and `halfUpMinute`.
   - Pass 100% of the Tehran 2026-10-16 Golden Test Suite.
2. **Milestone 2 — Data Layer & Persistence (`core-data`)**:
   - Set up DataStore preferences for coordinates and custom settings.
   - Implement repository layer and FusedLocationProvider wrapper.
3. **Milestone 3 — Home Screen Widget (`feature-widget`)**:
   - Implement Jetpack Glance layouts (4x1, 4x2, 4x4).
   - Wire up `GlanceAppWidgetReceiver` and dynamic state binding.
   - Test responsive resizing on multiple Android launcher sizes.
4. **Milestone 4 — Companion App (`app`)**:
   - Build MainScreen with categorized 18 rows and Jalali/Gregorian/Hijri date header.
   - Build SettingsScreen with city presets, coordinate inputs, and angle steppers.
5. **Milestone 5 — Scheduling & Polish**:
   - Implement `DailyMidnightWorker` and `PrayerBoundaryReceiver` with `AlarmManager`.
   - Verify battery efficiency and Doze mode compliance.
