# Desk Assistant

**A phone turned into a calm, always-on desk companion.**

Desk Assistant is an Android app built for a phone that sits on a desk in landscape. At a glance, it shows the time, the weather, today's prayer times, your next meeting and a focus timer. At night it dims to a quiet clock. It is made for Dhaka, Bangladesh, and the app avoids the network wherever it can.

---

## Features

### Home
- **Clock and status line**: a dim line above the clock shows battery level, charging state and whether you are on Wi-Fi.
- **Prayer strip**: the five daily prayers, with the next one highlighted. Dhuhr becomes *Jumu'ah* on Fridays.
- **Now and forecast**: current conditions, plus a saved multi-day forecast.
- **Sun and moon card**: sunrise, sunset, daylight hours, moonrise, moonset and the current moon phase, drawn on one shared arc.
- **Next meeting card**: shows the next event from your phone's calendar. It is calm most of the day. Within 10 minutes of the start it gets an orange border and larger text.
- **Focus buttons**: start a 25 or 50 minute focus session straight from Home.

### Office page
- **Focus timer**: a ring that empties as the session runs. The end time and the length of the break are shown below it. Sessions can be paused, resumed and stopped.
- **Month calendar**: weeks start on Sunday, Friday and Saturday are shown as the weekend, and today is highlighted. Tap ‹ and › to browse months. Tap the title, or wait 30 seconds, to jump back to the current month.

### Night view
From 22:00 until Fajr, the screen drops to a muted, warm clock on black. It shows only the time, the next prayer and the next meeting. Tap anywhere to bring Home back.

---

## How it works

| Concern | Approach |
| --- | --- |
| **Prayer times** | Calculated on the phone with the [PrayTimes.org](http://praytimes.org) algorithm, so no network is needed. Settings follow Bangladesh practice: Karachi method (Fajr and Isha at 18° below the horizon) and Hanafi Asr. |
| **Moon phase** | Computed from the date alone, with no network. |
| **Weather** | Fetched from the free [Open-Meteo](https://open-meteo.com) API (no API key). The last good response is cached, so the screen has weather immediately after a restart. A warning shows when the data can't be refreshed. |
| **Focus timer** | Stores only moments in time (epoch milliseconds), never a counter. The time left is derived from the end time, so it never drifts and survives restarts. |
| **Meetings** | Read from the phone's calendar provider. All-day events and meetings you declined are ignored. |

---

## Tech stack

- **Kotlin** with **Jetpack Compose** and **Material 3**
- Single-activity app, landscape only (`sensorLandscape`)
- `HttpURLConnection` and `org.json` for networking, so there are no networking libraries
- `SharedPreferences` for the weather cache and the focus session
- Android Gradle Plugin 9.5, Kotlin 2.2, Compose BOM 2026.02.01
- **minSdk 30**, **targetSdk 37**

---

## Getting started

### Prerequisites
- Android Studio, recent enough to support AGP 9.5
- JDK 11 or newer (Android Studio's bundled JDK works)
- An Android 11 (API 30) or newer phone or emulator

### Build and run
```bash
git clone https://github.com/nazmuldipu/DeskAssistant.git
cd DeskAssistant
./gradlew installDebug
```
Or open the project in Android Studio and press **Run**.

### Run the tests
```bash
./gradlew test                   # unit tests (for example the prayer-time calculation)
./gradlew connectedAndroidTest   # instrumented tests, needs a device or emulator
```

---

## Permissions

| Permission | Why | When it is asked |
| --- | --- | --- |
| `INTERNET` | Download the weather forecast | Install time |
| `ACCESS_NETWORK_STATE` | Show whether you are on Wi-Fi | Install time (no dialog) |
| `READ_CALENDAR` | Show your next meeting | At runtime, the first time you tap the meeting card |

Nothing is uploaded. Your calendar is read on the device and never leaves it.

---

## Project structure

```
app/src/main/java/com/monerbari/deskassistant/
├── MainActivity.kt        Entry point, page layout and navigation
├── Prayer.kt              Prayer time calculation
├── PrayerCard.kt          Prayer strip UI
├── Weather.kt             Open-Meteo client and models
├── WeatherCache.kt        Saved forecast
├── NowWeather.kt          Current conditions
├── ForecastCard.kt        Multi-day forecast
├── Moon.kt                Moon phase maths
├── SunMoonCard.kt         Sun and moon arc card
├── Meetings.kt            Calendar provider queries
├── NextMeetingCard.kt     Next meeting card
├── FocusSession.kt        Focus session model and persistence
├── FocusButtons.kt        Start, pause and stop buttons
├── TimerCard.kt           Ring timer
├── OfficePage.kt          Office page
├── CalendarCard.kt        Month calendar
├── StatusLine.kt          Battery and Wi-Fi line
├── NightScreen.kt         Night view
└── ui/theme/              Colours, typography, theme
design/
└── focus-timer.excalidraw Design sketch for the focus timer
```

---

## Customising the location

The app is set up for Dhaka. Prayer times, the weather request and the moon all read their coordinates from the `Dhaka` object in `Weather.kt`:

```kotlin
object Dhaka {
    const val LAT = 23.81
    const val LON = 90.41
}
```

To use another city, change these values. The prayer calculation settings live in `Prayer.kt`.

---

## Acknowledgements

- Weather data from [Open-Meteo](https://open-meteo.com)
- Prayer time algorithm from [PrayTimes.org](http://praytimes.org)

---

## License

Released under the [MIT License](LICENSE).
