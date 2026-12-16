# App List

A tiny, dependency-free Android app (plain Java, no AndroidX/support libraries)
that lists every installed app on the device and lets you inspect, open, and
share it.

**Runs on Android 4.3+ (API 18).**

## Features

- **List of installed apps** — icon, name, package name, and the app's
  required Android version (`minSdk`) and target API level (`targetSdk`).
- **Filter by required Android / API version** — filter apps by `minSdk` and
  `targetSdk` in either direction (*at least ≥* / *at most ≤*).
- **Hide system apps** — quick toggle in the overflow menu (on by default).
- **Open app** — launch the app's main activity.
- **Open in Settings** — jump straight to the app's system info page.
- **Share APK** — send the installed APK to any app that accepts a file stream,
  through a small built-in read-only content provider (no external storage
  permissions needed).
- Search-free and lightweight: single activity, `ListView`, zero dependencies.

## Building

Requires JDK 17 and the Android SDK (or just let the Gradle wrapper download
Gradle):

```sh
./gradlew assembleDebug assembleRelease
```

Outputs:

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

The release APK is signed with the debug keystore so the CI artifact can be
installed directly. Replace the signing config in `app/build.gradle` for a
production release.

## Continuous integration

Every push triggers the **Build APKs** workflow
(`.github/workflows/build-apks.yml`), which builds both APKs with Gradle and
uploads them as the `apks` workflow artifact (kept for 90 days).

## Notes

- On Android 7.0+ the required/target API levels come from
  `ApplicationInfo`. On older devices they are read directly from each APK's
  binary `AndroidManifest.xml` with a small built-in AXML parser.
- The app declares `QUERY_ALL_PACKAGES`, which is required on Android 11+ to
  see every installed package.
