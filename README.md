<p align="center">
  <a href="https://github.com/abdullah-alam-dev/GeoTaskPro/releases/latest">
    <img src="docs/readme/hero-geofence.svg" width="100%" alt="GeoTaskPro animated hero: dark map, pharmacy pin dropping inside glowing 2,500 m notify and 3,000 m re-arm rings, your location dot travelling the route in, reminder card popping at 1,840 m"/>
  </a>
</p>

<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.webp" width="96" alt="GeoTaskPro app icon"/>

# 📍 GeoTaskPro

### Reminders that know *where* you are, not just *when*.

**Pin a task to a place. Walk away. Forget it completely.**
GeoTaskPro watches your location in the background and taps you on the shoulder
the moment you come within **2.5 km** of something you meant to do there.

> 📌 *Long-press the pharmacy on the map → “Pick up prescription” → close the app.*
> *Two days later, passing through that neighbourhood:*
> **🔔 Task Reminder — “Your pending task is about 1,840 m away.”**
> *One tap flies the map straight to the pin.*

[![Android CI](https://github.com/abdullah-alam-dev/GeoTaskPro/actions/workflows/android.yml/badge.svg)](https://github.com/abdullah-alam-dev/GeoTaskPro/actions/workflows/android.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-3DDC84?logo=android&logoColor=white)
![Target SDK](https://img.shields.io/badge/Target%20SDK-34-1a73e8)
![Room](https://img.shields.io/badge/Room-2.6.1-ff6f00)
![Google Maps](https://img.shields.io/badge/Google%20Maps-SDK%2018.2-4285F4?logo=googlemaps&logoColor=white)
![Release](https://img.shields.io/github/v/release/abdullah-alam-dev/GeoTaskPro?color=1d6b5a)

<a href="https://github.com/abdullah-alam-dev/GeoTaskPro/releases/latest">
  <img src="https://img.shields.io/badge/%F0%9F%93%B2_Download_the_APK_%E2%80%94_v1.0.0-1d6b5a?style=for-the-badge" alt="Download the GeoTaskPro APK, v1.0.0"/>
</a>

### ⬇️ [**Download GeoTaskPro v1.0.0 APK**](https://github.com/abdullah-alam-dev/GeoTaskPro/releases/latest) · 6.7 MB · Android 7.0+

| 📍 2.5 km | 🔁 2 radii | 🧪 6 tests | 🗂️ 10 Kotlin files | 📴 Offline-first |
|:---:|:---:|:---:|:---:|:---:|
| proximity alerts | hysteresis, zero spam | every branch of the rule | 883 lines, MVVM | tasks live in Room on-device |

<img src="docs/readme/proof-strip.svg" width="100%" alt="GeoTaskPro proof strip: Kotlin 2.0.21, Room 2.6.1, Google Maps SDK 18.2, notify at or under 2,500 m, re-arm beyond 3,000 m, 6 tests, APK v1.0.0 6.7 MB"/>

**[🚀 First 60 seconds](#-your-first-60-seconds) · [✨ Features](#-features) · [🧠 How it works](#-how-it-works) · [🧱 Architecture](#-architecture) · [🔧 Tech stack](#-tech-stack) · [🧪 Testing](#-testing) · [🚧 Limitations](#-honest-limitations) · [🧭 Roadmap](#-roadmap)**

</div>

---

<div align="center">
<img src="docs/readme/phone-hysteresis.svg" width="100%" alt="GeoTaskPro animated phone: map with geofence rings, location dot entering the zone, reminder firing at 1,840 m, beside the hysteresis band — notify, quiet zone, re-arm"/>
</div>

## 🚀 Your first 60 seconds

1. **Install** — download [`GeoTaskPro-v1.0.0.apk`](https://github.com/abdullah-alam-dev/GeoTaskPro/releases/latest) and open it on an Android 7.0+ (API 24+) phone. Allow “install unknown apps” for your browser/file manager if Android asks.
2. **Grant permissions** — location (fine or coarse) is what makes reminders possible; notifications (asked on Android 13+) are how they reach you. Deny notifications and reminders still run — just silently.
3. **Pin your first task** — the map opens with one instruction: *“Long press on map to add task.”* Long-press any spot, give it a title and description, hit **Save**. A red marker appears. That's it — you're armed. 🎯
4. **Or search instead** — type a place name in the search bar and the camera jumps there (search is currently biased to Pakistan — see [Limitations](#-honest-limitations)), then long-press to pin.
5. **Go live your life** — a persistent “GeoTaskPro is Active — Scanning for nearby tasks…” notification means the foreground service is watching. Come within 2.5 km of an incomplete task and you get one — exactly one — reminder.
6. **Tap the reminder** — the map flies to the task at street-level zoom, ringed by a red highlight circle with its title and description.

No account. No sign-up. No server. Your tasks never leave the phone.

---

## ✨ Features

| | Feature | The detail that matters |
|:-:|---|---|
| 🗺️ | **Drop a task anywhere** | Long-press any point on the Google Map → Material dialog with title, description and a completed checkbox |
| 🔔 | **Proximity alerts** | Foreground location service checks every incomplete task against your position and notifies inside **2,500 m**, telling you the actual distance |
| 🧠 | **No duplicate alerts** | Two radii (notify at 2.5 km, re-arm beyond 3.0 km) mean GPS jitter at the boundary can't spam you — see [How it works](#-how-it-works) |
| 🎯 | **Notification → map** | Each reminder deep-links to its own task: camera animates to zoom 17, a 60 m red circle highlights the pin, the info card opens |
| 🔍 | **Place search** | Search by name via the platform Geocoder and jump straight to the result |
| 📋 | **Task manager** | “View Tasks” opens a Material card list — view on map, edit, delete with confirmation, or swipe to delete; friendly empty state included |
| ✅ | **Completed means quiet** | Mark a task done and the service skips it entirely |
| 💾 | **Offline-first** | Tasks persist in Room/SQLite (`task_database`); the UI observes `LiveData`, so map markers and the list stay in sync automatically |
| 🛡️ | **Android 14-ready** | `foregroundServiceType="location"`, runtime permission handling for API 33/34, and graceful degradation when permissions are denied or revoked |

---

## 🧠 How it works

Most reminder apps ask *“what time?”* GeoTaskPro asks *“what place?”* — and the interesting engineering is in **not** reminding you.

A naive geofence with a single radius has a nasty failure mode: stand near the boundary and every GPS wobble — readings routinely jump by tens of metres — fires another notification. GeoTaskPro solves it with **hysteresis**, the same trick thermostats use: two different thresholds for turning on and off.

```mermaid
stateDiagram-v2
    [*] --> Armed
    Armed --> Notified: distance ≤ 2,500 m<br/>🔔 send one notification
    Notified --> Notified: distance ≤ 3,000 m<br/>🤫 stay silent (hysteresis band)
    Notified --> Armed: distance > 3,000 m<br/>🔄 re-arm for next visit
```

- **≤ 2,500 m, not yet notified → `NOTIFY`** — you get one reminder with the live distance.
- **2,500–3,000 m → `NONE`** — the 500 m dead band absorbs GPS jitter; nothing fires, nothing resets.
- **> 3,000 m, previously notified → `RESET`** — the task re-arms, so your *next* trip past that place reminds you again.

That entire rule is a 22-line, dependency-free Kotlin object — [`ReminderPolicy`](app/src/main/java/com/example/geotaskpro/service/ReminderPolicy.kt) — deliberately separated from Android so every branch is unit-testable on the JVM (see [Testing](#-testing)).

Around it, the machinery:

- **Fused Location Provider** delivers high-accuracy updates every **10 s** or **5 m** of movement to [`LocationReminderService`](app/src/main/java/com/example/geotaskpro/service/LocationReminderService.kt), a sticky foreground service (`type=location`, Android 14 compliant).
- Each fix loads all tasks from Room on an IO coroutine, skips completed ones, computes `distanceTo()` per task, and asks `ReminderPolicy` what to do.
- Notified task IDs live in a `ConcurrentHashMap.newKeySet()` — thread-safe, and its atomic `add()` doubles as a claim check so parallel location checks can't double-notify.
- **Crash-safe by design:** if the system restarts the sticky service after location permission was revoked, it checks permission first and stops cleanly instead of crashing.
- Notifications are keyed per task location (`PendingIntent.FLAG_IMMUTABLE`), so tapping one always opens *that* task, never a neighbour.

---

## 🧱 Architecture

Clean **MVVM** with a single source of truth — the Room database. The UI never talks to the service; both read the same data, so they can never disagree.

```mermaid
flowchart LR
    subgraph UI["🖥️ UI layer"]
        MA["MainActivity<br/>map · search · add-task dialog"]
        TLA["TaskListActivity<br/>RecyclerView · swipe-to-delete"]
    end

    subgraph VM["🧩 ViewModel"]
        TVM["TaskViewModel<br/>AndroidViewModel · LiveData"]
    end

    subgraph DATA["💾 Data layer"]
        DAO["TaskDao<br/>suspend writes · LiveData reads"]
        DB[("Room<br/>task_database")]
    end

    subgraph BG["📡 Background"]
        SVC["LocationReminderService<br/>foreground · type=location"]
        RP["ReminderPolicy<br/>pure Kotlin · unit-tested"]
        NH["NotificationHelper<br/>channels · deep links"]
    end

    MA --> TVM
    TLA --> TVM
    TVM --> DAO --> DB
    SVC -- "Fused Location<br/>10 s / 5 m" --> RP
    SVC --> DAO
    RP -- NOTIFY --> NH
    NH -- "PendingIntent<br/>LAT · LON" --> MA
```

Engineering choices worth stealing:

- **Markers are diffed, not redrawn** — task observation starts only once the map is ready, and markers are added/updated/removed by task ID as `LiveData` emits.
- **No secrets in git** — the Google Maps API key is read from `local.properties` and injected through a manifest placeholder at build time.
- **Permission flows that degrade, not die** — location granted but notifications denied? The service still starts and the app tells you what you're missing.
- **Thread-safe Room singleton** with double-checked locking (`@Volatile` + `synchronized`).

---

## 🔧 Tech stack

| Layer | Technology |
|---|---|
| Language | **Kotlin 2.0.21** + Coroutines 1.8.1 |
| Build | Android Gradle Plugin 8.2.2 · Gradle 8.7 · compile/target SDK **34** · min SDK **24** (Android 7.0) |
| UI | XML layouts · Material Components 1.11 · ConstraintLayout · RecyclerView · CardView · custom map info windows |
| Architecture | MVVM — `AndroidViewModel`, `LiveData`, `viewModelScope`, writes on `Dispatchers.IO` |
| Persistence | **Room 2.6.1** with KSP code generation, suspend DAO functions |
| Maps & location | **Google Maps SDK 18.2.0** (markers, circles, camera animation) · **Fused Location Provider 21.1.0** · platform Geocoder for search |
| Background work | Foreground `Service`, `foregroundServiceType="location"`, sticky restart with permission re-check |
| Notifications | Notification channels (high-importance alerts + low-importance service), `FLAG_IMMUTABLE` deep-link intents |
| Testing | JUnit 4.13.2 — 6 unit tests covering the reminder rule |
| CI | GitHub Actions (JDK 17): unit tests → debug APK build → APK artifact upload, on every push/PR to `main` |

---

## 📂 Repository map

```
GeoTaskPro/
├── app/src/main/java/com/example/geotaskpro/
│   ├── MainActivity.kt                 # Map, search, add-task dialog, permission flow, highlight-on-tap
│   ├── data/
│   │   ├── Task.kt                     # Room @Entity — title, description, lat/lon, isCompleted
│   │   ├── TaskDao.kt                  # LiveData reads + suspend insert/update/delete
│   │   └── TaskDatabase.kt             # Thread-safe Room singleton (task_database)
│   ├── viewmodel/
│   │   └── TaskViewModel.kt            # All writes on Dispatchers.IO
│   ├── ui/
│   │   ├── TaskListActivity.kt         # Manage / edit / swipe-to-delete / empty state
│   │   └── TaskAdapter.kt              # RecyclerView adapter
│   ├── service/
│   │   ├── LocationReminderService.kt  # Foreground location service, proximity checks
│   │   └── ReminderPolicy.kt           # ⭐ Pure hysteresis rule — the heart of the app
│   └── utils/
│       └── NotificationHelper.kt       # Channels + per-task deep-link notifications
├── app/src/test/…/ReminderPolicyTest.kt  # 6 JVM unit tests, every branch
├── app/src/main/AndroidManifest.xml    # Permissions, Maps key placeholder, service declaration
├── .github/workflows/android.yml       # CI: test → build APK → upload artifact
├── docs/assets/card.svg                # Original hero card
└── docs/readme/*.svg                   # Animated hero, phone scene, proof strip, divider
```

---

## 🔨 Build from source

> Just want to use it? Skip this — grab the [APK from Releases](https://github.com/abdullah-alam-dev/GeoTaskPro/releases/latest).

**Prerequisites:** Android Studio (or JDK 17 + Android SDK 34), and a Google Maps API key.

```bash
git clone https://github.com/abdullah-alam-dev/GeoTaskPro.git
cd GeoTaskPro
```

Create `local.properties` in the project root (it's git-ignored — your key stays yours):

```properties
sdk.dir=/path/to/Android/sdk
MAPS_API_KEY=YOUR_KEY_HERE
```

> 🔑 Get a free key from the [Google Cloud Console](https://console.cloud.google.com/google/maps-apis): create a project, enable **Maps SDK for Android**, and create an API key. Without it the app builds and runs, but the map stays blank — the key is injected into the manifest as `${MAPS_API_KEY}` at build time. Android Studio writes `sdk.dir` for you on first open; you only need to add the `MAPS_API_KEY` line.

```bash
./gradlew assembleDebug        # → app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # run the 6 unit tests
./gradlew installDebug         # install on a connected device/emulator
```

Then grant location + notification permissions on first launch, long-press the map, and pin something. 📍

---

## 🧪 Testing

The one piece of logic that *must* be right — when to remind, when to stay silent, when to re-arm — is pure Kotlin with zero Android dependencies, so it's fully covered by fast JVM tests in [`ReminderPolicyTest`](app/src/test/java/com/example/geotaskpro/service/ReminderPolicyTest.kt):

| Scenario | Distance | Expected |
|---|---:|:---:|
| Inside radius, not yet notified | 100 m | 🔔 `NOTIFY` |
| Exactly at the notify boundary | 2,500 m | 🔔 `NOTIFY` |
| Inside radius, already notified | 100 m | 🤫 `NONE` — no spam |
| In the hysteresis band (either state) | 2,800 m | 🤫 `NONE` |
| Beyond reset radius, previously notified | 3,001 m | 🔄 `RESET` |
| Far away, never notified | 10,000 m | 🤫 `NONE` |

**6 tests, every branch of the rule.** They run on every push and pull request via [GitHub Actions](https://github.com/abdullah-alam-dev/GeoTaskPro/actions/workflows/android.yml), which then builds the APK and uploads it as an artifact. There are no instrumentation/UI tests yet — that's on the [roadmap](#-roadmap), stated plainly rather than hidden.

---

<div align="center">
<img src="docs/readme/divider.svg" alt="Animated route divider: your to-do list, pinned to the planet" width="100%">
</div>

## 🚧 Honest limitations

Real software has edges. Here are GeoTaskPro's, up front:

- **Fixed radius** — every task alerts at 2.5 km and re-arms at 3.0 km. Per-task radii aren't configurable yet.
- **Battery cost** — high-accuracy location every 10 s / 5 m is responsive but not frugal; there's no Geofencing-API low-power mode yet.
- **No reboot restart** — the service is sticky while running, but nothing relaunches it after a device reboot (`BOOT_COMPLETED` is on the roadmap). Reopen the app to resume scanning.
- **Background location isn't requested at runtime** — it's declared in the manifest, but the permission flow asks for fine/coarse location, notifications and the foreground-service permission. Depending on your Android version and OEM battery policies, aggressive background restrictions may pause scanning when the app is swiped away.
- **Search is Pakistan-biased** — place search appends “, Pakistan” to your query and the map opens centred on Pakistan. Pinning tasks works anywhere on Earth; *searching* for places outside Pakistan may disappoint.
- **Single-device, no sync** — tasks live only in on-device Room storage. No account, no cloud backup, no sharing.
- **Release build isn't minified** — `isMinifyEnabled = false` for the release type; fine for a v1.0.0, worth revisiting before a Play Store launch.
- **Test coverage is focused, not broad** — the reminder policy is fully branch-tested; Room, UI and the service itself have no automated tests yet.

---

## 🧭 Roadmap

- [ ] Per-task reminder radius
- [ ] Restart scanning after reboot (`BOOT_COMPLETED`)
- [ ] Battery-optimised mode using the Geofencing API
- [ ] Request background location properly, with an in-app explainer
- [ ] Unbiased place search (drop the hardcoded country bias)
- [ ] Dark map theme
- [ ] Room instrumentation tests + Espresso UI tests
- [ ] Minified, signed release build

---

## 📜 License

No license file is present in this repository yet, so default copyright applies — the code is public to read and learn from, but not licensed for reuse. If you'd like to build on it, open an issue and ask.

---

<div align="center">

### 📍 *Your to-do list, pinned to the planet.*

**Built by [Abdullah Alam](https://github.com/abdullah-alam-dev)** · Kotlin · Room · Google Maps · MVVM

If GeoTaskPro saved you a forgotten errand, a ⭐ is the nicest way to say thanks.

</div>
