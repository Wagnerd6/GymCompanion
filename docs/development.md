# Developing GymCompanion

[Project overview](../README.md) · [User guide](guide.md) · [Tests](../app/src/test/kotlin/dev/gym/companion)

## Project layout

The app is a single Android module. Production and test sources share the `dev.gym.companion` namespace and matching directory structure.

| Location | Responsibility |
| --- | --- |
| [MainActivity.kt](../app/src/main/kotlin/dev/gym/companion/MainActivity.kt) | Hosts Compose, remembers the theme and switches the launcher icon. |
| [GymViewModel.kt](../app/src/main/kotlin/dev/gym/companion/GymViewModel.kt) | Coordinates loading, saving and file transfers. Runs storage work on the I/O dispatcher and publishes the updated state after a successful write. |
| [model](../app/src/main/kotlin/dev/gym/companion/model) | Pure Kotlin workout rules. A logbook holds the current day, the routine for next time and a newest-first list of completed days. |
| [data](../app/src/main/kotlin/dev/gym/companion/data) | Room transactions, versioned JSON history and ZIP backup validation. |
| [ui](../app/src/main/kotlin/dev/gym/companion/ui) | One file per screen, plus editor state, photo handling, file pickers, shared components and theme. [GymCompanion.kt](../app/src/main/kotlin/dev/gym/companion/ui/GymCompanion.kt) switches between screens and reserves space for the keyboard and system bars. |

### Why separate the routine and history?

A workout can be corrected long after a new session starts. When the user finishes a day, the app stores the completed workout and builds a new routine with blank sets. Editing a past day leaves that routine intact. Deleting the latest day is the exception. It rebuilds the routine from the next remaining day and leaves an open workout alone.

An untouched exercise has an empty list of sets. Saving three blank fields instead stores three sets with missing reps. This distinction lets the editor offer 12 / 12 / 12 on first use without refilling fields the user deliberately cleared. Alternating exercises add a second list of reps while keeping one weight per set.

### Themed icons

The home screen and launcher share the [Shiba drawing](../app/src/main/res/drawable/companion.xml), [headband shape](../app/src/main/res/values/paths.xml) and [accent palette](../app/src/main/res/values/colors.xml). Compose tints the headband directly. Android launchers resolve static icons, so [LauncherIcon.kt](../app/src/main/kotlin/dev/gym/companion/LauncherIcon.kt) switches between six activity aliases when the app leaves the foreground. The alias suffixes match the saved theme names.

### Persistence and compatibility

Room uses one row per completed workout and separate rows for the routine and the active session. Each row has a key and a JSON payload. A transaction can update the affected days without rewriting the other rows. This works well for viewing whole days in a single routine. Queries across individual sets would require decoding those payloads.

- The Android application ID remains `dev.wagnerd6.fitnesstracker`. Changing it would install a separate app. The Kotlin namespace can evolve independently.
- The [Room schema](../app/schemas/dev.gym.companion.data.GymDatabase/1.json) remains at version 1. Its export directory follows the database class name. The database filename and table layout are unchanged.
- The ZIP entry `gym-log-v1.json` is part of the backup format. The [backup tests](../app/src/test/kotlin/dev/gym/companion/data/BackupTest.kt) cover the original entry name, shared photos and unexpected archive entries.
- History format 2 uses `reps` for standard or left-side reps, `rightReps` for the right side and `setWeightsKg` for shared overrides. A null `weightKg` means bodyweight. The importer accepts versions 1 and 2. See the [sample file](../app/src/test/resources/sample-history.json).

## Verify a checkout

Use the [build prerequisites](../README.md#build-and-test). The first run downloads Gradle, Android dependencies and Robolectric's Android runtimes. No phone or emulator is required for the JVM tests.

```sh
./gradlew :app:assembleDebug :app:ktlintCheck :app:testDebugUnitTest :app:lintDebug
```

Open `app/build/reports/tests/testDebugUnitTest/index.html` for test results and `app/build/reports/lint-results-debug.html` for Android lint. `./gradlew :app:ktlintFormat` fixes most style findings. Dependency versions are in [libs.versions.toml](../gradle/libs.versions.toml). Review schema changes with `git diff -- app/schemas` after modifying Room entities.

### Refresh screenshots

```sh
./gradlew :app:testDebugUnitTest -PscreenshotDir=build/screenshots
```

Review the PNG files under the repository's `build/screenshots/` directory. Copy the selected images to [docs/screenshots](screenshots). The [sample workout test](../app/src/test/kotlin/dev/gym/companion/ui/SampleWorkoutTest.kt) renders the example history, keypad and editor. The [settings test](../app/src/test/kotlin/dev/gym/companion/ui/SettingsTest.kt) captures Settings. The [Shiba test](../app/src/test/kotlin/dev/gym/companion/ui/ShibaTest.kt) renders all six launcher icons in one image.

## Release builds

`./gradlew :app:assembleRelease` produces `app/build/outputs/apk/release/app-release-unsigned.apk`. Sign release builds outside Git. An in-place update requires the same application ID and signing key. Keep the key and its credentials private.

Signed APKs and their SHA-256 checksums are attached to [GitHub Releases](https://github.com/Wagnerd6/GymCompanion/releases). Describe each release in [CHANGELOG.md](../CHANGELOG.md).
