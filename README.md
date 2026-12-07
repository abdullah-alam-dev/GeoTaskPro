<p align="center"><a href="https://github.com/abdullah-alam-dev/GeoTaskPro/releases/latest"><img src="docs/assets/card.svg" width="100%" alt="GeoTaskPro — download the APK"/></a></p>

<p align="center"><a href="https://github.com/abdullah-alam-dev/GeoTaskPro/releases/latest"><img src="https://img.shields.io/badge/%F0%9F%93%B2_Download_the_APK_%E2%80%94_v1.0.0-1d6b5a?style=for-the-badge" alt="Download the APK"/></a></p>

<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.webp" width="110" alt="GeoTaskPro logo"/>

# GeoTaskPro

### Reminders that know *where* you are, not just *when*.

Pin a task to any place on the map. GeoTaskPro tracks your location in the background and notifies you when you get close.

[![Android CI](https://github.com/abdullah-alam-dev/GeoTaskPro/actions/workflows/android.yml/badge.svg)](https://github.com/abdullah-alam-dev/GeoTaskPro/actions/workflows/android.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84?logo=android&logoColor=white)
![Target SDK](https://img.shields.io/badge/Target%20SDK-34-1a73e8)
![Architecture](https://img.shields.io/badge/Architecture-MVVM-ff6f00)
![Google Maps](https://img.shields.io/badge/Google%20Maps-SDK-4285F4?logo=googlemaps&logoColor=white)

<a href="https://github.com/abdullah-alam-dev/GeoTaskPro/releases/latest">
  <img src="https://img.shields.io/badge/⬇%20Download%20APK-Latest%20Release-1a237e?style=for-the-badge" alt="Download APK"/>
</a>

### 🔗 Live link: [**Download GeoTaskPro APK**](https://github.com/abdullah-alam-dev/GeoTaskPro/releases/latest)

</div>

---

## ✨ Highlights

| | Feature | What it does |
|:-:|---|---|
| 🗺️ | **Drop a task anywhere** | Long-press any point on the map to add a task with a title, description and status |
| 🔔 | **Proximity alerts** | A foreground location service notifies you when you're within **2.5 km** of an incomplete task |
| 🧠 | **No duplicate alerts** | Two radii (hysteresis) stop GPS jitter at the boundary from triggering the same reminder again and again |
| 🎯 | **Notification → map** | Tap a reminder to fly the camera to the task, highlighted with a red radius circle and an info card |
| 🔍 | **Place search** | Search by name with the platform Geocoder and jump straight to the result |
| 📋 | **Task manager** | View on map, edit or delete tasks, or swipe to delete, in a Material card list |
| 💾 | **Offline-first** | Tasks are stored on the device in Room/SQLite and the UI updates through LiveData |

---

## 🏗️ Architecture

GeoTaskPro follows **MVVM** with a single source of truth: the Room database.

```mermaid
flowchart LR
    subgraph UI["UI layer"]
        MA["MainActivity<br/>(Map + Search)"]
        TLA["TaskListActivity<br/>(RecyclerView)"]
    end

    subgraph VM["ViewModel"]
        TVM["TaskViewModel<br/>LiveData + Coroutines"]
    end

    subgraph DATA["Data layer"]
        DAO["TaskDao"]
        DB[("Room<br/>task_database")]
    end

    subgraph BG["Background"]
        SVC["LocationReminderService<br/>(Foreground, type=location)"]
        RP["ReminderPolicy<br/>(pure Kotlin, unit-tested)"]
        NH["NotificationHelper"]
    end

    MA --> TVM
    TLA --> TVM
    TVM --> DAO --> DB
    SVC -- "Fused Location<br/>every 10 s / 5 m" --> RP
    SVC --> DAO
    RP -- NOTIFY --> NH
    NH -- "PendingIntent<br/>(LAT, LON)" --> MA
```

### How a reminder fires

```mermaid
stateDiagram-v2
    [*] --> Armed
    Armed --> Notified: distance ≤ 2,500 m<br/>🔔 send notification
    Notified --> Notified: distance ≤ 3,000 m<br/>(stay silent)
    Notified --> Armed: distance > 3,000 m<br/>re-arm
```

The 500 m gap between the notify radius and the reset radius is deliberate. GPS readings jump around by tens of metres, so with a single radius a user standing near 2,500 m would get notified over and over. This rule lives in [`ReminderPolicy`](app/src/main/java/com/example/geotaskpro/service/ReminderPolicy.kt), separate from Android code, so it can be fully unit-tested.

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| Language | **Kotlin 2.0** with Coroutines |
| UI | XML layouts, Material Components, ConstraintLayout, CoordinatorLayout, RecyclerView, CardView |
| Architecture | MVVM with `AndroidViewModel`, `LiveData` and `viewModelScope` |
| Persistence | **Room 2.6** (KSP code generation), suspend DAO functions |
| Maps & location | **Google Maps SDK** (custom info windows, circles, markers), **Fused Location Provider** |
| Background work | Foreground `Service` with `foregroundServiceType="location"` (Android 14 compliant) |
| Notifications | Notification channels, `PendingIntent.FLAG_IMMUTABLE`, deep link to the map |
| Testing | JUnit 4 |
| CI/CD | GitHub Actions runs the tests, builds the APK and uploads it as an artifact |

---

## 🛡️ Engineering Details

- **Runtime permissions on Android 13 and 14:** requests location, `POST_NOTIFICATIONS` and `FOREGROUND_SERVICE_LOCATION`, and degrades gracefully if the user denies them.
- **Crash-safe service:** the sticky service checks its permissions again when the system restarts it and stops cleanly if permission has been revoked.
- **Thread-safe state:** `ConcurrentHashMap.newKeySet()` keeps location checks on parallel IO coroutines from racing each other.
- **Lifecycle-aware UI:** tasks are rendered only once the map is ready, and markers are diffed by ID rather than redrawn.
- **Unique notifications:** each task gets its own notification and `PendingIntent` (keyed by location), so tapping one opens the right task.
- **No secrets in git:** the Maps API key is injected at build time from `local.properties` through a manifest placeholder.

---

## 📂 Project Structure

```
app/src/main/java/com/example/geotaskpro/
├── MainActivity.kt                # Map, search, add-task dialog, permission flow
├── data/
│   ├── Task.kt                    # @Entity
│   ├── TaskDao.kt                 # LiveData + suspend queries
│   └── TaskDatabase.kt            # Thread-safe Room singleton
├── viewmodel/
│   └── TaskViewModel.kt           # Insert / update / delete on Dispatchers.IO
├── ui/
│   ├── TaskListActivity.kt        # Manage, edit, swipe-to-delete, empty state
│   └── TaskAdapter.kt
├── service/
│   ├── LocationReminderService.kt # Foreground location service
│   └── ReminderPolicy.kt          # Pure decision logic (unit-tested)
└── utils/
    └── NotificationHelper.kt      # Channels + deep-link notifications
```

---

## 🚀 Getting Started

### Option 1: Install the APK
1. Download the latest APK from [**Releases**](https://github.com/abdullah-alam-dev/GeoTaskPro/releases/latest).
2. Open it on an Android 7.0+ device and allow installs from unknown sources if asked.
3. Grant location and notification permissions. Set location to *Allow all the time* for the best reminders.

### Option 2: Build from source
```bash
git clone https://github.com/abdullah-alam-dev/GeoTaskPro.git
cd GeoTaskPro
```
Create `local.properties` in the project root:
```properties
sdk.dir=/path/to/Android/sdk
MAPS_API_KEY=your_google_maps_android_api_key
```
> Get a free key from the [Google Cloud Console](https://console.cloud.google.com/google/maps-apis) by enabling the **Maps SDK for Android**.

```bash
./gradlew assembleDebug        # build → app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # run unit tests
```

---

## 🧪 Testing

`ReminderPolicyTest` covers every branch of the reminder rule:

| Scenario | Expected |
|---|---|
| Inside 2,500 m, not yet notified | 🔔 `NOTIFY` |
| Exactly at the 2,500 m boundary | 🔔 `NOTIFY` |
| Inside radius, already notified | 🤫 `NONE` (no spam) |
| Between 2,500 m and 3,000 m | 🤫 `NONE` (hysteresis band) |
| Beyond 3,000 m, previously notified | 🔄 `RESET` |
| Far away, never notified | 🤫 `NONE` |

All tests run on every push via GitHub Actions.

---

## 🗺️ Roadmap

- [ ] Choose a reminder radius per task
- [ ] Restart the service after the device reboots (`BOOT_COMPLETED`)
- [ ] Battery-optimised mode using the Geofencing API
- [ ] Dark map theme
- [ ] Room instrumentation tests and Espresso UI tests

---

<div align="center">

**Built by [Abdullah](https://github.com/abdullah-alam-dev)**

If you found this project interesting, consider giving it a ⭐

</div>
