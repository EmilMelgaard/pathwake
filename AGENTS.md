# Agent instructions

Pathwake: open-source Android alarm clock (Apache-2.0) that is dismissed by solving randomly generated line-drawing
puzzles. No snooze. Tablet-first, phones supported. Hosted at github.com/EmilMelgaard/pathwake, published on Google Play.

Read [docs/PLAN.md](docs/PLAN.md) first: it holds the decisions, architecture and chunked roadmap. Work is delivered
one chunk per branch + pull request; keep the plan updated when decisions change.

## Project facts

- Modules:
  - `:app`: Kotlin + Jetpack Compose + Material 3 + Navigation 3. AGP 9 built-in Kotlin
    (do **not** add the `org.jetbrains.kotlin.android` plugin). Packages:
    - `alarm`: the `Alarm` model, `AlarmSchedule` (pure next-occurrence logic) and `AlarmScheduler` (keeps the
      platform alarm set, rings due alarms, catches up after reboots/clock changes). Pure Kotlin behind small
      interfaces (`ExactAlarms`, `SchedulerState`, `Ringer`), unit-tested with fakes.
    - `ring`: `RingingSession` / `RingingController`: the alarm that is ringing and its puzzle progress, and
      `RingVolume` (gradual volume, volume while solving). All pure.
    - `system`: the Android side: `setAlarmClock` (`AndroidExactAlarms`), receivers, `RingingService` (sound,
      vibration, volume, auto-silence), `AlarmPlayer`, `SoundLibrary` (custom files, device tones, fallbacks),
      notifications, permissions, SharedPreferences stores.
    - `settings`: app-wide `Settings` in DataStore (`SettingsRepository`), including the defaults for new alarms,
      the puzzle kinds that are turned off (passed to `Generator.generate` as `excluded`) and the difficulties
      (`Difficulty`: an id, an optional name and recipe; stored as JSON only once changed). Alarms, the ringing
      session and the puzzle progress refer to difficulties by id; built-in ones use their `Preset` name, which is
      what alarms stored before difficulties could change. Unknown ids resolve with `find` (Medium).
    - `data`: Room 2.8 (KSP, exported schemas in `app/schemas`, migrations tested in `MigrationTest`) behind
      `AlarmRepository`. The UI gets a `SchedulingAlarmRepository` that reschedules after every change.
    - `ui`: one package per screen with a ViewModel; `ui/common` has formatting, the app-wide `Messenger`
      (snackbars) and the `UnsavedChangesGuard`. `Navigation.kt` uses the Material 3 list-detail scene strategy.
      `ui/difficulties` has the difficulty list and editor; `RecipeEdits` maps recipes to what the editor shows.
    - `ui/ringing`: `RingingActivity` (shows over the lock screen) with the puzzles that stop the alarm.
    - `PathwakeApplication` holds the `AppContainer` (manual DI). ViewModels take the repository and a `now` clock.
  - Everything the alarm engine touches is direct-boot aware and lives in device-protected storage, so alarms ring
    after a reboot before the first unlock. Don't read credential-protected storage (or shared media) from it.
    Build paths from `createDeviceProtectedStorageContext()` directly: helpers like `preferencesDataStoreFile()` go
    through the application context and silently end up in credential-protected storage.
  - Backup rules (`res/xml/backup_rules.xml`, `data_extraction_rules.xml`) list what is backed up; new files are
    left out unless added there. `RestoreAgent` sets restored alarms; it can't use `appContainer` (no Application
    during a restore). Test with `adb shell bmgr` (local transport, `backupnow`, then uninstall and reinstall).
  - The app's minSdk is 29 without core library desugaring: avoid `java.time`/JDK APIs newer than Java 8 + API 29
    (lint's NewApi check catches them, e.g. `Duration.toHoursPart()`).
  - `:puzzle`: pure Kotlin/JVM puzzle engine (model, `Validator`, `Solver`, `Generator`, `PathTracer`, and
    `PuzzleRecipe`/`Preset`: how a difficulty makes puzzles, serializable with kotlinx.serialization).
    No Android dependencies. It compiles against the JDK 17 API so nothing JDK 21-only reaches Android.
- Puzzle positions use a doubled grid (`Pos`): even/even = nodes, odd/odd = cells, mixed = edges. All rule logic lives
  in `Board`, which the validator, solver and generator share. The generator must stay deterministic per seed, so
  budgets count solver steps, not time. Steps include `Board.work` (fitting blocks), and the generator checks lines
  through its budget, so any recipe (users can edit them) makes a puzzle in bounded time, falling back to a simple
  stand-in (`GeneratedPuzzle.fallback`) when it runs out.
- `applicationId` / `namespace`: `io.github.emilmelgaard.pathwake` (permanent once on Play, never change).
- `minSdk` 29, `targetSdk` 37, `compileSdk` 37.2 (minor API level, set via `compileSdk { version = release(37) { ... } }`).
- All dependency and plugin versions live in `gradle/libs.versions.toml`; never hard-code versions in build files.
  Kotlin stays within the versions CodeQL supports, or code scanning fails: `.github/dependabot.yml` caps it and
  `lint.xml` keeps lint from asking for a newer one. Update both when CodeQL supports a newer Kotlin.
- JDK 21: Gradle daemon pinned by `gradle/gradle-daemon-jvm.properties`, compilation by `kotlin { jvmToolchain(21) }`.
- Code style: ktlint (`android_studio` style, 120 cols) via Spotless; rules in root `build.gradle.kts` and `.editorconfig`.
- Release: R8 minify + resource shrinking. Signing config only exists when `RELEASE_KEYSTORE_FILE` is provided (see RELEASING.md).
- Every release needs release notes in `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (at most 500
  characters, written for users) on the tagged commit: the release workflow fails without them, and uses them as
  Play's "What's new" and at the top of the GitHub release.
- GitHub Actions are pinned in `.github/workflows/actions.lock`: after changing any `uses:`, run `gh actions-lock`.
  Release signing secrets live in the `release` environment; in workflows only the `sign` job may use them (no
  Gradle, no third-party actions there). The `play` job uploads to Google Play keylessly (workload identity
  federation, Google Cloud project `pathwake-play`; see RELEASING.md); never create a service-account key.

## Commands (Windows: `.\gradlew.bat`)

```sh
./gradlew spotlessApply                                                          # format
./gradlew spotlessCheck lintDebug testDebugUnitTest :puzzle:test assembleDebug assembleRelease  # same as CI
./gradlew connectedDebugAndroidTest                                              # instrumented tests on device/emulator
```

## Running and inspecting the app (Android CLI, `android`)

```sh
android emulator start api37_tablet        # AVDs: api37_tablet, api37_phone (Android 17), medium_phone (Android 16)
android run --apks=app/build/outputs/apk/debug/app-debug.apk
android layout                              # JSON UI tree of the current screen
android screen capture -o screen.png        # screenshot; always look at it
android docs search "<query>"               # official Android knowledge base
```

## Testing alarms on an emulator

- Set an alarm 2 minutes ahead (time picker keyboard mode: delete, then type `hhmm`; `adb shell settings put system
  time_12_24 24` avoids AM/PM, and the keyboard moves the dialog's OK button, so find it with `android layout`), lock
  with `adb shell input keyevent 26` and wait. `adb shell dumpsys alarm | grep pathwake` shows the scheduled
  `setAlarmClock` alarm.
- Puzzles are seeded: read `seed` and `puzzle_number` with `adb shell run-as io.github.emilmelgaard.pathwake cat
  /data/user_de/0/io.github.emilmelgaard.pathwake/shared_prefs/ringing.xml`; `Generator.generate(recipe,
  seed + puzzleNumber).solution` (e.g. `Preset.HARD.recipe`) is the line to draw (doubled coordinates: node = pos / 2).
- Direct boot: `adb shell locksettings set-pin 1234`, then `adb reboot`; clear with `locksettings clear --old 1234`.
  `run-as` doesn't work before the first unlock.
- `adb shell dumpsys audio` shows the alarm's player and any `AudioHardening` (Android 17) messages; the player's own
  volume (gradual volume, lower while drawing) is the `L dB` column of its track in `dumpsys media.audio_flinger`.
- Custom sounds: `adb push` an audio file to `/sdcard/Download/` and add it from the sound picker.
- Phone calls: `adb emu gsm call 5551234`, `adb emu gsm accept 5551234`, `adb emu gsm cancel 5551234`.
- Accessibility: `adb shell settings put system font_scale 2.0` (reset to `1.0`) for large text.

## Rules

- CONTRIBUTING.md has the same conventions for human contributors: keep it in sync when they change.
- Fix lint warnings rather than suppressing them; keep the lint report clean.
- Add unit tests for logic in `app/src/test` or `puzzle/src/test`, Compose UI tests in `app/src/androidTest`.
- Check UI changes on both the tablet and the phone emulator (landscape and portrait).
- Nothing reaches Google Play testers (the closed test, or any other track) without the user's explicit approval for
  that release: don't create, roll out or send Play Console releases for review, approve `play` environment
  deployments (approving one releases to the testers), or change the Play upload setup and `PLAY_*` variables
  unasked. A pushed tag's `play` job waits for approval; the GitHub release doesn't reach Play.
- Before merging a dependency update (including Dependabot's), check that every check passed, not just the required
  `build`: CodeQL's `Analyze (java-kotlin)` must pass too. CodeQL doesn't run on Dependabot's pull requests (their
  `CodeQL` check is "neutral": configurations not found), so cherry-pick Dependabot's commits onto an own branch and
  merge that pull request instead; Dependabot then closes its own. Check the Gradle wrapper checksum against
  `https://services.gradle.org/distributions/gradle-X.Y.Z-bin.zip.sha256`.
- Never commit keystores, passwords, or Play service-account JSON (see `.gitignore`, RELEASING.md).
- Keep Play policy in mind for permissions (exact alarms, foreground services, notifications, etc.); declare only what
  is used and document why.
