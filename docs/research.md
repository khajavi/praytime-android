# Comprehensive Research: Prayer Times Calculation & Architecture Reference (`/times`)

This document provides a complete technical analysis of the `/times` implementation in the reference Python bot. It serves as the architectural reference and specification for implementing the Android **`praytime-widget`**.

---

## 1. System Overview & Entry Points

In the reference codebase, the `/times` command and related features are partitioned into clean modular layers:

```mermaid
flowchart TD
    User["Telegram User / Client"] -->|Command / Callback / WebApp| Setup["handlers/setup.py<br/>(Handler Registration)"]
    Setup -->|/times, /times_on, /times_off| CalService["services/calendar.py<br/>(cmd_times, cmd_times_on, cmd_times_off)"]
    Setup -->|/location, /setlocation| CalServiceLoc["services/calendar.py<br/>(cmd_location, cmd_setlocation)"]
    Setup -->|/tsettings, ts:*| CalServiceSet["services/calendar.py<br/>(cmd_tsettings, ts_callback)"]
    Setup -->|tn:* (Day Nav)| CalServiceNav["services/calendar.py<br/>(times_nav_callback)"]
    Setup -->|StatusUpdate.WEB_APP_DATA| CalServiceMap["services/calendar.py<br/>(handle_web_app_data)"]
    Setup -->|ForceReply Text (ts:i:*)| Router["handlers/router.py<br/>(handle_youtube pending intercept)"]

    CalService --> Calc["times_calc.py<br/>(Pure Calculation Engine)"]
    CalServiceLoc --> Calc
    CalServiceSet --> Calc
    CalServiceNav --> Calc
    CalServiceMap --> Calc
    Router --> Calc

    Calc --> PrayTimePkg["praytime Package<br/>(Hamid Zarrabi-Zadeh Algorithm Port)"]
    Calc --> Store["~/.praytime_times.json<br/>(Per-chat Coordinates & Settings)"]

    JobQueue["Application JobQueue<br/>(run_daily at 21:00 Tehran)"] --> DailyJob["services/calendar.py<br/>(daily_times)"]
    DailyJob --> Calc
```

### 1.1 Registration in `handlers/setup.py`
Handlers are registered with `python-telegram-bot` (`Application`):
- `CommandHandler("times", _b("cmd_times"))`: Main times command (accepts optional arguments: `"tomorrow"`, `"فردا"`, `"+1"`).
- `CommandHandler("times_on", _b("cmd_times_on"))`: Subscribes chat to daily 21:00 Tehran time broadcast of tomorrow's times.
- `CommandHandler("times_off", _b("cmd_times_off"))`: Unsubscribes chat from daily broadcast.
- `CommandHandler("location", _b("cmd_location"))`: Sets GPS coordinates via text or sends Leaflet Map WebApp button.
- `CommandHandler("setlocation", _b("cmd_setlocation"))`: Sets coordinates via `/setlocation <lat> <long>`.
- `CommandHandler("tsettings", _b("cmd_tsettings"))`: Opens the inline settings menu for tuning angles, shadow ratios, visibility, and precision.
- `MessageHandler(filters.StatusUpdate.WEB_APP_DATA, _b("handle_web_app_data"))`: Receives JSON payload `{lat, lon}` returned from the Telegram Mini App.
- `CallbackQueryHandler(_b("times_nav_callback"), pattern=r"^tn:")`: Handles date navigation (`tn:YYYY-MM-DD`).
- `CallbackQueryHandler(_b("ts_callback"), pattern=r"^ts:")`: Handles settings menu toggles, editor menus, and value nudges.
- Text input hook in `handlers/router.py:handle_youtube`: Checks `_times_pending[chat_id]` for direct numeric keyboard input triggered by `ts:i:<key>` (5-minute TTL).

### 1.2 Bot Initialization & Menu in `bot.py`
In `bot.py:post_init`, commands are registered with Telegram's bot menu:
```python
("times", "نمایش اوقات شرعی"),
("times_on", "دریافت اوقات شرعی فردا هر شب ساعت ۲۱"),
("times_off", "لغو دریافت خودکار اوقات شرعی"),
("location", "تنظیم مکان (عرض و طول جغرافیایی)"),
("tsettings", "تنظیمات اوقات شرعی"),
```
If any recipients are saved or configured via `TIMES_CHAT_ID`, `ensure_daily_times_job(application.job_queue)` initializes the daily report job on startup.

---

## 2. Calculation Logic & Astronomical Engine

The reference engine replicates the **18-row prayer times table of intime.ir** (اوقات شرعی ایران), an Iranian standard established by AliReza Moazami based on Dr. Hamid Zarrabi-Zadeh's **PrayTimes** algorithm.

Instead of scraping `intime.ir` over HTTP, It computes all times **locally and offline** using the Python `praytime` library (`praytime>=0.1.0`), supplemented with astronomical formulas for Shia-specific twilight markers, Asr shadow lengths, and night subdivisions.

### 2.1 The Underlying `praytime` Library
The `praytime` package is a faithful Python port of `praytimes.org` (`zarrabi/praytime` v3.2):
- **Solar coordinates algorithm**: Based on US Naval Observatory (USNO) approximate solar coordinates.
  - Mean solar anomaly: $M = 357.529^\circ + 0.98560028^\circ \times D$
  - Mean solar longitude: $q = 280.459^\circ + 0.98564736^\circ \times D$
  - Apparent longitude: $L = q + 1.915^\circ \sin(M) + 0.020^\circ \sin(2M)$
  - Obliquity of ecliptic: $\epsilon = 23.439^\circ - 0.00000036^\circ \times D$
  - Declination: $\delta = \arcsin(\sin\epsilon \sin L)$
  - Equation of Time: $EqT = \frac{q}{15} - \text{RightAscension}$
  - Solar noon (Dhuhr): $\text{MidDay} = 12 - EqT$ (local solar hours)
- **Hour Angle for Sun Altitude $\alpha$**:
  $$\cos(H) = \frac{-\sin(\alpha) - \sin(\text{lat})\sin(\delta)}{\cos(\text{lat})\cos(\delta)}$$
  $$\text{Time} = \text{MidDay} \pm \frac{\arccos(\cos H)}{15^\circ}$$
- **Statefulness Warning**: A fresh instance of `PrayTime("Tehran")` must be instantiated for each calculation because `PrayTime` objects mutate internal state (`_adjusted` flag, settings dictionary).

### 2.2 The 18 Rows & Their Exact Calculation Method

`times_calc.py` calls `PrayTime` with adjusted parameters to produce all 18 markers:

| # | Key | Persian Label | Calculation Type | Parameter / Formula | Default Value |
|---|---|---|---|---|---|
| 1 | `imsak` | امساک سحر | Twilight Angle | `adjust({"fajr": imsak_angle})` | **19.5°** |
| 2 | `fajr` | اذان صبح | Twilight Angle | `adjust({"fajr": fajr_angle})` (Tehran Geophysics standard) | **17.7°** |
| 3 | `sobh` | نماز صبح | Twilight Angle | `adjust({"fajr": sobh_angle})` (precautionary Fajr prayer time) | **15.0°** |
| 4 | `pfsbh` | پایان فضیلت صبح | Twilight Angle | `adjust({"fajr": pfsbh_angle})` (end of preferred dawn window) | **12.0°** |
| 5 | `sunrise` | طلوع آفتاب | Fixed Horizon | True sunrise ($\alpha = 0.833^\circ$ for refraction + semi-diameter) | Base call |
| 6 | `zohr` | ظهر | Fixed Solar Noon | Solar transit ($\text{MidDay}$) | Base call |
| 7 | `asr27` | ۲ قدم | Asr Shadow | Shadow length = $\frac{2}{7}$ gnomon height: `adjust({"asr": 2/7})` | **2/7 (0.2857)** |
| 8 | `asr47` | ۴ قدم | Asr Shadow | Shadow length = $\frac{4}{7}$ gnomon height: `adjust({"asr": 4/7})` | **4/7 (0.5714)** |
| 9 | `asr67` | ۶ قدم | Asr Shadow | Shadow length = $\frac{6}{7}$ gnomon height: `adjust({"asr": 6/7})` | **6/7 (0.8571)** |
| 10 | `asr1` | مثل | Asr Shadow | Shadow length = $1.0 \times$ gnomon height (`adjust({"asr": 1.0})`) | **1.0 (مثل)** |
| 11 | `asr2` | مثلین | Asr Shadow | Shadow length = $2.0 \times$ gnomon height (`adjust({"asr": 2.0})`) | **2.0 (مثلین)** |
| 12 | `sunset` | غروب آفتاب | Fixed Horizon | True sunset ($\alpha = 0.833^\circ$ refraction + semi-diameter) | Base call |
| 13 | `maghreb` | مغرب | Twilight Angle | Redness clearance in east (حُمرَه مَشرِقیّه): `adjust({"maghrib": 4.5})` | **4.5°** |
| 14 | `esha` | پایان فضیلت مغرب و شروع فضیلت عشاء | Twilight Angle | Disappearance of twilight (الشَّفَق): `adjust({"isha": 13.0})` | **13.0°** |
| 15 | `pmghrb` | پایان فضیلت مغرب برای مسافر | Night Fraction | $\text{night\_start} + \frac{1}{4} \times \text{night}$ | **1/4 of night** |
| 16 | `pfesha` | پایان فضیلت عشاء | Night Fraction | $\text{night\_start} + \frac{1}{3} \times \text{night}$ | **1/3 of night** |
| 17 | `nimshab` | نیمه‌شب | Night Fraction | $\text{night\_start} + \frac{1}{2} \times \text{night}$ (Shia Islamic midnight) | **1/2 of night** |
| 18 | `doa` | یک‌ششم نیمه‌دوم شب (انتهای زمان دعا) | Night Fraction | $\text{night\_start} + \frac{1}{2}\text{night} + \frac{1}{12}\text{night} = \text{night\_start} + \frac{7}{12}\text{night}$ | **7/12 of night** |

### 2.3 Mathematical Definition of Night-Derived Times
In Shia jurisprudence, the canonical "night" (*al-layl*) runs from **sunset** to **dawn of the next day**.
In `times_calc.py`:
1. **Night Start**:
   - If `settings["night_start_angle"] == 0.0`: $\text{night\_start} = \text{sunset}$ (astronomical sunset at 0.833° horizon).
   - If `settings["night_start_angle"] > 0`: Evening twilight at specified depression angle (e.g., Maghrib 4.5°).
2. **Night End**:
   - Evaluated on **the next calendar day** ($\text{date} + 1\text{ day}$).
   - If `settings["night_end_angle"] == 0.0`: Next day's astronomical $\text{sunrise}$.
   - If `settings["night_end_angle"] > 0`: Next day's dawn at depression angle (default is **19.5°** dawn).
3. **Night Duration**:
   $$\text{night} = \text{night\_end} - \text{night\_start} \quad (\text{in seconds})$$
4. **Subdivisions**:
   - **End of Maghrib window for travelers (`pmghrb`)**: $\text{night\_start} + \frac{\text{night}}{4}$
   - **End of Isha preferred window (`pfesha`)**: $\text{night\_start} + \frac{\text{night}}{3}$
   - **Islamic Midnight (`nimshab`)**: $\text{night\_start} + \frac{\text{night}}{2}$
   - **End of 1st Sixth of 2nd Half of Night (`doa`)**: Based on narrations in *Al-Kafi* regarding the optimal window for night prayers (*Salat al-Layl*) and supplication:
     $$\text{doa} = \text{night\_start} + \frac{\text{night}}{2} + \frac{\text{night}/2}{6} = \text{night\_start} + \frac{7}{12} \times \text{night}$$

### 2.4 Precision & Rounding Rules
- **Internal Calculations**: Performed in raw float Unix timestamps (`format("X")`, `round("none")`).
- **Half-Up Rounding**: Banker's rounding (`Python's round()`, which rounds to nearest even) is **not** used because JavaScript's `Math.round()` uses arithmetic half-up ($x \ge 0.5 \to \lceil x \rceil$).
  ```python
  def half_up_second(seconds: float) -> int:
      return int(math.floor(seconds + 0.5))

  def half_up_minute(seconds: float) -> int:
      return int(math.floor(seconds / 60.0 + 0.5))
  ```
- **Precision Modes**:
  - `seconds = True` (Default): `HH:MM:SS` (e.g., `۰۴:۴۸:۰۳`).
  - `seconds = False`: `HH:MM` (e.g., `۰۴:۴۸`), matching `intime.ir`.

---

## 3. Location, Storage & Timezone Architecture

### 3.1 Coordinates & Defaults
- **Default Location**: Central Tehran:
  - Latitude: `35.7021` N
  - Longitude: `51.3957` E
- **Coordinate Parser (`parse_coord`)**: Accepts Persian (`۰۱۲۳۴۵۶۷۸۹`), Arabic-Indic (`٠١٢٣٤٥٦٧٨٩`), and ASCII digits, with either dot (`.`) or Persian momayyez (`٫`) and comma (`,`) as decimals.
- **Valid Bounds**: Latitude $[-90.0, +90.0]$, Longitude $[-180.0, +180.0]$.

### 3.2 Timezone Handling
- Fixed to **`Asia/Tehran`** (`ZoneInfo("Asia/Tehran")`).
- **Abolition of Daylight Saving Time**: Under Iranian law passed in 2022, **Iran permanently abolished DST on September 21, 2022**. `Asia/Tehran` is now permanently **UTC+03:30** without summer clock shifts.

### 3.3 Storage Model (`~/.praytime_times.json`)
Per-chat locations and setting overrides are saved in a local JSON document:
```json
{
  "123456789": {
    "lat": 35.7021,
    "lon": 51.3957,
    "settings": {
      "fajr": 17.7,
      "seconds": true,
      "show_params": true,
      "hidden": ["asr47", "asr67"]
    }
  }
}
```
- **Atomic File Writes**: `save_store()` writes to a temporary file via `tempfile.mkstemp`, sets `0o600` permissions (protecting user coordinates), and renames it atomically via `os.replace()`.
- **Fault-Tolerant Reads**: Corrupt or missing files return an empty dictionary and seamlessly fallback to `DEFAULT_LOCATION` and `DEFAULT_TIMES_SETTINGS`.

### 3.4 Interactive Map Picker (Mini App)
The reference app hosts a standalone Leaflet-based Telegram Mini App in `webapp/index.html` (served via Cloudflare Pages at `MAP_APP_URL`):
- Uses OpenStreetMap tiles with Esri World Imagery satellite layer option.
- Draggable pin and map click events track coordinates to 6 decimal places.
- Incorporates Telegram WebApp Haptic Feedback and geolocation (`navigator.geolocation` or `tg.LocationManager`).
- When "✅ ثبت این مکان" is tapped, sends `{lat, lon}` back to the bot via `Telegram.WebApp.sendData()`.

---

## 4. UI/UX & Output Formatting

### 4.1 Message Structure
The `/times` response is structured with HTML formatting and RTL Persian text:

```html
🕌 <b>اوقات شرعی — امروز</b>
🗓 <b>هجری شمسی:</b> چهارشنبه ۷ آبان ۱۴۰۵
🌍 <b>میلادی:</b> 28 October 2026
📍 <a href="https://example.com/map/?lat=35.702100&lon=51.395700">۳۵.۷۰۲۱، ۵۱.۳۹۵۷</a>

<b>امساک سحر</b>: ۰۴:۳۹:۱۰   -> ‏۱۹٫۵°
<b>اذان صبح</b>: ۰۴:۴۸:۰۳   -> ‏۱۷٫۷°
<b>نماز صبح</b>: ۰۵:۰۱:۲۲   -> ‏۱۵°
<b>پایان فضیلت صبح</b>: ۰۵:۱۶:۴۵   -> ‏۱۲°
<b>طلوع آفتاب</b>: ۰۶:۱۱:۳۳
<b>ظهر</b>: ۱۱:۴۹:۵۹
<b>۲ قدم</b>: ۱۳:۴۲:۱۱   -> ۲/۷
<b>۴ قدم</b>: ۱۴:۲۳:۰۵   -> ۴/۷
<b>۶ قدم</b>: ۱۴:۵۰:۱۹   -> ۶/۷
<b>مثل</b>: ۱۵:۰۱:۴۴   -> مثل
<b>مثلین</b>: ۱۵:۴۸:۳۲   -> مثلین
<b>غروب آفتاب</b>: ۱۷:۲۷:۵۳
<b>مغرب</b>: ۱۷:۴۶:۱۱   -> ‏۴٫۵°
<b>پایان فضیلت مغرب و شروع فضیلت عشاء</b>: ۱۸:۲۸:۴۰   -> ‏۱۳°
<b>پایان فضیلت مغرب برای مسافر</b>: ۲۰:۱۶:۵۴   -> ۱/۴
<b>پایان فضیلت عشاء</b>: ۲۱:۱۲:۳۰   -> ۱/۳
<b>نیمه‌شب</b>: ۲۳:۰۴:۴۱   -> ۱/۲
<b>یک‌ششم نیمه‌دوم شب (انتهای زمان دعا)</b>: ۲۳:۵۹:۵۷   -> ۷/۱۲

ℹ️ مکان پیش‌فرض (تهران) استفاده شد. برای تغییر از /location استفاده کنید.
```

### 4.2 Formatting Details
1. **Persian Digits**: All numbers (hours, minutes, seconds, coordinates, angles, and ratios) are translated to Persian numerals (`۰۱۲۳۴۵۶۷۸۹`).
2. **Directional Isolation (`\u200f`)**: Angles include the Right-to-Left Mark (`\u200f`) before the number so the degree symbol (`°`) renders cleanly to the right side of the Persian numeral in RTL text: `f"\u200f{fa_digits(formatted)}°"`.
3. **Fixed Astronomical Events**: `طلوع آفتاب`, `ظهر`, and `غروب آفتاب` omit the parameter arrow (`->`) because they are based on standard solar geometry rather than arbitrary twilight/shadow parameters.
4. **Day-by-Day Inline Keyboard**:
   - `[روز بعد ⬅️ (tn:NEXT)]` | `[امروز (tn:TODAY)]` | `[➡️ روز قبل (tn:PREV)]`
   - `[⚙️ تنظیمات (ts:menu)]`
   *(Order follows Persian RTL visual expectation: "Previous Day" on right, "Next Day" on left).*

### 4.3 Settings Menu (`/tsettings`)
A dynamic inline keyboard allows fine-grained customization:
- Checkbox toggles (`✅` / `⬜`) to show or hide any of the 18 rows.
- Precision toggle between `HH:MM:SS` and `HH:MM`.
- Parameter display toggle (`show_params`).
- Nudge editor buttons (`-0.5`, `-0.1`, `+0.1`, `+0.5`) or "ورود دقیق" for entering manual angles via chat message.
- "🔁 بازیابی پیش‌فرض" (Reset to defaults) and "❌ بستن" (Close).

---

## 5. Auxiliary Calendar Services

The reference implementation contains two auxiliary calendar engines that complement prayer times in the `/today` command:

### 5.1 `day_events.py` — Hijri Calendar & Religious Observances
- Reads `ghamari-1448.json` (scraped from Grand Ayatollah Makarem Shirazi's official calendar at `makarem.ir`).
- Keyed by `(hijri_month, hijri_day)`.
- Returns three canonical sections:
  1. 📜 **وقایع روز** (Historical Islamic events of the day)
  2. ☀️ **اعمال روز** (Recommended daytime prayers and supplications)
  3. 🌙 **اعمال شب** (Recommended night prayers and observances)

### 5.2 `ghamar.py` — Moon in Scorpio (قمر در عقرب)
- In Islamic tradition, certain major actions (e.g., weddings, travel, contracts) are traditionally avoided while the moon traverses the constellation of Scorpio.
- Reads `ghamar_scorpio.tsv` (ephemeris data spanning 1404 through 1500 Solar Hijri).
- Computes both **Burj al-Aqrab** (Zodiac Sign) entry and **Surat al-Aqrab** (Constellation) exit times for the current Jalali month.

---

## 6. Implementation Guide for Android Widget (`praytime-widget`)

The target repository `/home/milad/sources/android/praytime-widget` will be an Android application with an App Widget (Glance or RemoteViews). The following recommendations bridge the Python findings to Kotlin/Android:

### 6.1 Architectural Recommendations for Android

```mermaid
flowchart TD
    subgraph Data & Calc Layer
        Astro[Astronomical Calc Core<br/>USNO Algorithms in Kotlin]
        Prefs[EncryptedSharedPreferences / DataStore<br/>Coords, Preferences, Custom Angles]
        Astro --> CalcRepo[PrayerTimesRepository]
        Prefs --> CalcRepo
    end

    subgraph Background Services
        AlarmMgr[AlarmManager / WorkManager<br/>Midnight recalculation & prayer alarms]
        AlarmMgr --> CalcRepo
    end

    subgraph Widget & UI
        WidgetProvider[GlanceAppWidget / AppWidgetProvider<br/>Homescreen Widget]
        Activity[MainActivity / SettingsActivity<br/>Location Picker & Preferences]
        CalcRepo --> WidgetProvider
        CalcRepo --> Activity
    end
```

### 6.2 Next Prayer & Countdown Algorithm
While the reference Telegram bot prints a static table for a day, an Android home-screen widget requires a **live next prayer indicator and countdown**.

#### Algorithm:
1. At the current instant $T_{\text{now}}$ (Unix timestamp in seconds), compute today's 18 rows $R_{\text{today}}$ and tomorrow's 18 rows $R_{\text{tomorrow}}$.
2. Filter the canonical audible/primary prayer events:
   - Fajr (`fajr`)
   - Sunrise (`sunrise`)
   - Dhuhr (`zohr`)
   - Sunset (`sunset`)
   - Maghrib (`maghreb`)
   - Midnight (`nimshab`)
3. Find the first event $P$ whose Unix timestamp $T_P > T_{\text{now}}$.
   - If all today's events have passed ($T_{\text{now}} \ge T_{\text{nimshab}}$), select tomorrow's `fajr`.
4. Calculate remaining duration:
   $$\Delta T = T_P - T_{\text{now}}$$
5. Format countdown:
   - If $\Delta T \ge 3600$: `fa_digits("%d ساعت و %d دقیقه", hours, minutes)`
   - If $\Delta T < 3600$: `fa_digits("%d دقیقه و %d ثانیه", minutes, seconds)`
6. For widget efficiency, schedule the next widget refresh at exactly $T_P$ (plus periodic updates every minute, or use Android's `TextClock` / `Chronometer` count-down style if supported by RemoteViews).

### 6.3 Golden Acceptance Test Data (Tehran)
Use these exact reference timestamps (computed for **Tehran `35.7021, 51.3957` on 2026-10-16**) for Kotlin unit test assertions:

| Row Key | Display Label | Exact Seconds | Rounded Minute (`seconds=False`) |
|---|---|---|---|
| `imsak` | امساک سحر | `04:39:10` | `04:39` |
| `fajr` | اذان صبح | `04:48:03` | `04:48` |
| `sobh` | نماز صبح | `05:01:22` | `05:01` |
| `pfsbh` | پایان فضیلت صبح | `05:16:45` | `05:16` |
| `sunrise` | طلوع آفتاب | `06:11:33` | `06:12` |
| `zohr` | ظهر | `11:49:59` | `11:50` |
| `asr27` | ۲ قدم | `13:42:11` | `13:42` |
| `asr47` | ۴ قدم | `14:23:05` | `14:23` |
| `asr67` | ۶ قدم | `14:50:19` | `14:50` |
| `asr1` | مثل | `15:01:44` | `15:01` |
| `asr2` | مثلین | `15:48:32` | `15:48` |
| `sunset` | غروب آفتاب | `17:27:53` | `17:28` |
| `maghreb` | مغرب | `17:46:11` | `17:46` |
| `esha` | پایان فضیلت مغرب و شروع فضیلت عشاء | `18:28:40` | `18:28` |
| `pmghrb` | پایان فضیلت مغرب برای مسافر | `20:16:54` | `20:16` |
| `pfesha` | پایان فضیلت عشاء | `21:12:30` | `21:12` |
| `nimshab` | نیمه‌شب | `23:04:41` | `23:04` |
| `doa` | یک‌ششم نیمه‌دوم شب | `23:59:57` | `23:59` (allow `00:00` ±1m) |

---

## 7. Summary Checklist for Widget Port
- [ ] Port `PrayTime` astronomical formulas (USNO solar position, hour angle, Asr shadow angle) to pure Kotlin.
- [ ] Implement half-up rounding (`math.floor(x + 0.5)`) rather than round-half-even.
- [ ] Implement the 4 night subdivisions using tomorrow's dawn angle (`19.5°`).
- [ ] Support both GPS Location Provider and manual coordinate input.
- [ ] Provide Persian numeral translation and RTL-isolated degree symbols (`\u200f`).
- [ ] Build a next-prayer calculation engine with accurate countdown calculation.
- [ ] Implement power-efficient widget update strategy using Android WorkManager / AlarmManager.
