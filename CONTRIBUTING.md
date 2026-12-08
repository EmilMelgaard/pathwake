# Contributing to Pathwake

Thanks for helping! Bug reports, ideas and pull requests are all welcome.

## Reporting bugs and ideas

- Search the [issues](https://github.com/EmilMelgaard/pathwake/issues) first, then open a new one with the bug report
  or feature request template.
- Report **security problems** privately instead, see [SECURITY.md](SECURITY.md).
- Some things are on purpose: Pathwake has no snooze, and it doesn't explain the puzzle rules (players find them out,
  or learn them in *The Witness*). The decisions behind the app are in [docs/PLAN.md](docs/PLAN.md).

## Before you start

For anything bigger than a small fix, open an issue first so we can agree on the approach before you put in the work.

## Setting up

You need JDK 21 and the Android SDK; Android Studio installs both. Then:

```sh
./gradlew assembleDebug    # build a debug APK
./gradlew installDebug     # install it on a connected device or emulator
```

On Windows use `gradlew.bat`. [AGENTS.md](AGENTS.md) describes the modules, packages and conventions. It's written for
AI coding agents, but it's just as useful for people.

## Making a change

- Keep a pull request to one change, without unrelated refactoring.
- Format the code with `./gradlew spotlessApply` (ktlint, 120 columns).
- Add unit tests for logic (`app/src/test`, `puzzle/src/test`) and Compose UI tests for UI (`app/src/androidTest`).
- Put user-facing text in `app/src/main/res/values/strings.xml`, and dependency versions in
  `gradle/libs.versions.toml`. Kotlin stays within the versions CodeQL supports, or code scanning fails.
- Fix lint warnings rather than suppressing them.
- Check UI changes on a tablet and a phone, in portrait and landscape.
- Database changes need a Room migration and a `MigrationTest` case. The exported schemas in `app/schemas` are
  committed.
- The alarm engine runs before the first unlock after a reboot, so it may only use device-protected storage.
- The puzzle generator must stay deterministic for a seed: a ringing alarm regenerates the same puzzle after a restart.
- Workflow actions are pinned in `.github/workflows/actions.lock`. If you change a `uses:` line, run `gh actions-lock`
  (install it with `gh extension install github/gh-actions-lock`) and commit the lockfile, or CI fails.

Before you push, run what CI runs:

```sh
./gradlew spotlessCheck lintDebug testDebugUnitTest :puzzle:test assembleDebug assembleRelease
./gradlew connectedDebugAndroidTest    # with a device or emulator connected
```

## Pull requests

- Open the pull request against `main` and fill in the template. For UI changes, add screenshots.
- CI checks formatting, lint and tests, and builds a debug APK that is attached to the run, so reviewers can try it.
  On your first pull request, CI starts once a maintainer approves the run.
- Pull requests are squash-merged once CI passes and they've been reviewed.

## License

Pathwake is licensed under the [Apache License 2.0](LICENSE). By contributing, you agree that your contributions are
licensed under it too.
