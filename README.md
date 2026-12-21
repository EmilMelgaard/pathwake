# Pathwake

An alarm clock for tablets and phones that you can only turn off by solving randomly generated line-drawing puzzles,
inspired by the panels in *The Witness*. No snooze.

Pathwake is an independent fan project and is not affiliated with or endorsed by the makers of *The Witness*.

[![CI](https://github.com/EmilMelgaard/pathwake/actions/workflows/ci.yml/badge.svg)](https://github.com/EmilMelgaard/pathwake/actions/workflows/ci.yml)

![A ringing alarm on a tablet: draw a line through the puzzle to stop it](fastlane/metadata/android/en-US/images/tenInchScreenshots/1.png)

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="24%" alt="A ringing alarm on a phone">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="24%" alt="The alarm list">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="24%" alt="An alarm's puzzle settings">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="24%" alt="The puzzle playground">
</p>

Pathwake is in its first releases (0.x), and feedback is welcome. The decisions and roadmap are in the
[development plan](docs/PLAN.md).

## Features

- **Puzzles:** every puzzle is generated on the spot, so you can't memorize your way out. Six difficulties, from
  Trivial (a single straight line) to Brutal, that you can rename, reorder, copy and fine-tune, and 1 to 10 puzzles
  per alarm. Turn off the symbols you don't like. A playground to practice in. Pathwake
  doesn't explain the rules: work them out by experimenting, or learn them by playing *The Witness*.
- **Alarms:** repeat on chosen weekdays, ring once, or ring on a date. Pause an alarm for a vacation, or skip just the
  next one. Test an alarm before you rely on it.
- **Sound:** your own audio files, the device's alarm tones or silence, and vibration. Each alarm can have its own
  volume. The volume can rise gradually and drop while you're drawing, and volume buttons can't turn it down.
- **Reliable:** rings on time with Android's alarm clock API, also after a restart before the device is unlocked. An
  alarm cut off by a restart rings again with the same puzzle, and a phone call only makes it quieter.
- **Tablets first:** big puzzles, with the alarm list and editor side by side. Phones work too.
- **Private:** no ads, accounts or tracking, and no internet permission. See the [privacy policy](PRIVACY.md).

## Install

Pathwake runs on Android 10 and newer. It's coming to Google Play; until then, download the APK from the
[latest release](https://github.com/EmilMelgaard/pathwake/releases) on your phone or tablet and open it. The first
time, Android asks you to allow installing apps from your browser or file manager. To update, install the new APK
over the old one (your alarms are kept).

To check that a download is genuine, see [SECURITY.md](SECURITY.md#verifying-a-download).

## Tech stack

- Kotlin, Jetpack Compose, Material 3, Navigation 3
- Android Gradle Plugin 9 with built-in Kotlin, Gradle version catalog (`gradle/libs.versions.toml`)
- minSdk 29 (Android 10), targetSdk 37 (Android 17)

## Building

Requirements: JDK 21 and the Android SDK (Android Studio installs both).

```sh
./gradlew assembleDebug            # build a debug APK
./gradlew installDebug             # install on a connected device/emulator
./gradlew spotlessApply            # format code (ktlint)
./gradlew spotlessCheck lintDebug testDebugUnitTest :puzzle:test   # what CI checks
./gradlew connectedDebugAndroidTest                   # instrumented tests (needs a device)
```

On Windows use `gradlew.bat`.

## Contributing

Bug reports, ideas and pull requests are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md).

## Releasing

Releases are built and published by GitHub Actions when a `vX.Y.Z` tag is pushed. See [RELEASING.md](RELEASING.md).

## License

[Apache License 2.0](LICENSE)
