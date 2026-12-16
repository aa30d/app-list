# App List

Lightweight Android app that lists installed apps.

- **Min SDK 18 (Android 4.3)** — runs on very old devices
- No AndroidX / AppCompat — framework only + `support-core-utils` for `FileProvider`
- Tiny APK, fast startup

## Features

- Show installed apps in an adaptive grid (icon, name, package, version, size)
- **Filter by required Android / API version**
  - Spinner: All / Compatible (≤ device) / Incompatible (> device) / Requires API ≤ X / Requires API ≥ X
  - Each row shows `minSdk`, Android version name, `targetSdk`, size
  - `Incompatible only` checkbox
- **Hide system apps** checkbox
- Search by name or package
- Sort: Name, Package, Min API ↑/↓, Target API, Size, Recently updated
- Per-app Actions menu:
  - **Open** — launch the app
  - **Settings** — open its page in Settings (`ACTION_APPLICATION_DETAILS_SETTINGS`)
  - **Share APK** — copy APK to cache and share via `FileProvider` (`ACTION_SEND`)
- Tap a grid tile to open the app

## Languages

English and Persian (فارسی) are included. The app follows the device language automatically, with right-to-left layout for Persian.

## Build

```bash
./gradlew assembleDebug
./gradlew assembleRelease
```

Outputs:
- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

### Release signing

By default CI signs release with the debug key so `assembleRelease` works without secrets.
For production, add `keystore.properties` (git-ignored):

```properties
storeFile=../release.keystore
storePassword=...
keyAlias=...
keyPassword=...
```

## CI

GitHub Actions (`.github/workflows/build.yml`) builds debug + release on push/PR and uploads them as artifacts:
- `app-debug-apk`
- `app-release-apk`
- `app-apks-all`

## Tech notes

- `QUERY_ALL_PACKAGES` permission for Android 11+ package visibility
- `minSdkVersion` read via `ApplicationInfo.minSdkVersion` on API 24+, via the APK manifest on older APIs (including 4.3)
- Java 8 source, no lambdas/streams for max compatibility
