# Calculator

A minimal, Google Calculator-style calculator for Android (`com.samfoundsus.calculator`) built with Kotlin, Jetpack Compose, and Material 3, with built-in unit and currency converters and extra calculation tools.

## Features

- Basic calculator with live result preview, cursor editing in the expression display, and memory keys (M+, M-, MR, MC)
- Slide-in scientific keypad with two pages (trig, inverse trig, hyperbolic, powers, roots, factorials, logarithms, combinatorics, constants picker, and fraction toggle)
- Unit and currency converter (Currency, Length, Weight, Temperature, Area, Volume, Speed, Time, Data) with live exchange rates, offline caching, and inline math expressions
- Additional modes: BMI, Date calculator, Age calculator, Percentage / discount / tip, Programmer (BIN, OCT, DEC, HEX and bitwise ops), Statistics, and Complex numbers
- Persistent calculation history stored locally on the device
- Home-screen calculator widget built with Jetpack Glance
- Adaptive vector launcher icon with Android 13+ themed monochrome icon support

## Requirements

- Android 8.0 (API 26) or newer
- Material You dynamic color is used automatically on Android 12 and newer, with a matching fallback palette on Android 8 to 11

## Installation

1. Open the [Releases](https://github.com/samfoundsus/Calculator-/releases) page and download the `Calculator-v*.apk` file from the latest release.
2. Open the downloaded APK on your Android device.
3. If prompted, allow installing apps from unknown sources for your browser or file manager, then confirm the installation.

## Updates

The app checks GitHub Releases (`samfoundsus/Calculator-`) for newer versions. You can trigger a check manually from Settings or keep automatic checks enabled. When a newer release is found, the app downloads the APK from GitHub and hands it to the system package installer.

## Privacy

Calculation history, memory values, settings, and cached currency rates stay on your device. There are no analytics, ads, or accounts. The app only connects to the internet when fetching currency exchange rates or checking GitHub Releases for updates.

## Versioning

Releases use semantic version tags in the form `vMAJOR.MINOR.PATCH` (for example, `v1.3.1`). The Android `versionCode` is computed from the version name using:

```text
versionCode = major * 10000 + minor * 100 + patch
```

For example, `1.3.1` maps to `10301`, and `1.3.2` maps to `10302`.

## Build from source

Requirements: JDK 17+, Android SDK (compileSdk 36.1, minSdk 26), and Gradle 9.3.1.

Build a debug APK locally:

```bash
gradle :app:assembleDebug
```

Build a signed release APK with a custom version:

```bash
KEYSTORE_PATH=/path/to/calculator-release.jks \
SIGNING_PASSWORD=your-keystore-password \
gradle :app:assembleRelease -PversionName=1.3.2
```

If `-PappVersionName` is omitted, the build falls back to the defaults in `app/build.gradle.kts` (`0.1.0` / `1`).

## Automated releases

Every push to `main` automatically bumps the version, builds a release APK, and publishes a new GitHub Release. Include `[skip ci]` in a commit message to skip publishing a release for that push. You can also trigger a release manually from GitHub Actions and choose a `patch`, `minor`, or `major` version bump.
