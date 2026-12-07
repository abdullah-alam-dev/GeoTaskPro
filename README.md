# GeoTaskPro

[![Android CI](https://github.com/abdullah-alam-dev/GeoTaskPro/actions/workflows/android.yml/badge.svg)](https://github.com/abdullah-alam-dev/GeoTaskPro/actions/workflows/android.yml)

An Android app for location-based task reminders. Pin tasks on a Google Map, and get a notification when you come within 2.5 km of a task you haven't finished.

## Features
- **Map:** long-press anywhere to add a task with a title, a description and a "Completed" checkbox.
- **Search:** find a place by name (searches within Pakistan).
- **Task list:** tap a task to view it on the map, edit it or delete it, or swipe to delete.
- **Background reminders:** a foreground service checks your location and notifies you when you're within 2,500 m of an incomplete task. It won't remind you about the same task again until you've gone more than 3,000 m away.
- **Tap a notification** to open the map, zoomed in on that task and highlighted.

## Tech stack
Kotlin, AndroidX, Material Components, Room, LiveData/ViewModel, Coroutines, Google Maps SDK, Fused Location Provider.
minSdk 24, targetSdk/compileSdk 34.

## Testing
The reminder-radius logic (`ReminderPolicy`) is covered by JVM unit tests:
```
./gradlew testDebugUnitTest
```

## Setup
1. Clone the repo and open it in Android Studio, or build from the command line.
2. Create `local.properties` in the project root:
   ```properties
   sdk.dir=<path to your Android SDK>
   MAPS_API_KEY=<your Google Maps Android API key>
   ```
3. Build the APK:
   ```
   gradlew assembleDebug
   ```
   The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Permissions
- **Location (fine, coarse, background):** decides when to send reminders.
- **Foreground service (location):** keeps location checks running while the app is closed.
- **Notifications:** shows the reminders.
- **Internet and network state:** loads the map tiles.
