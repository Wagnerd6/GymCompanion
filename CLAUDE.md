# GymCompanion

Offline Android app for logging one repeating strength routine. Kotlin, Jetpack Compose, Room. Single module, single activity, no internet permission.

Read only what the task needs:
- [README.md](README.md): overview and build prerequisites
- [docs/guide.md](docs/guide.md): exact user-facing behavior
- [docs/development.md](docs/development.md): source layout, persistence, file formats, screenshots, release builds
- [TODO.md](TODO.md): open work and known bugs. Update it when you finish or find something.
- [CHANGELOG.md](CHANGELOG.md): released and unreleased changes

## Commands

```sh
./gradlew :app:assembleDebug :app:ktlintCheck :app:testDebugUnitTest :app:lintDebug   # full check
./gradlew :app:ktlintFormat                                                 # fix style
./gradlew :app:testDebugUnitTest --tests '*WorkoutTest'                     # one class
```

- GitHub Actions runs the full check on every push ([check.yml](.github/workflows/check.yml)). Releases are still built and signed by hand.
- Needs JDK 21 (Robolectric requires it for Android 17) and `ANDROID_HOME` with Platform 37.1. Library versions are in `gradle/libs.versions.toml`.
- Baseline: 48 test runs pass, and lint and ktlint report nothing except newer library versions over time.
- Cloud sessions must be allowed to reach `dl.google.com` for the SDK. If Maven Central answers 429, use its Google mirror through a Gradle init script outside the repo.

## Where things are

Paths are under `app/src/main/kotlin/dev/gym/companion/`. Tests mirror them.

| File | Holds |
| --- | --- |
| `model/Workout.kt` | All workout rules: `LiftSet`, `Exercise`, `GymDay`, `Logbook` (start, finish, delete, carry-over) |
| `GymViewModel.kt` | The only writer. `commit(next)` saves, then publishes `book` |
| `data/GymDatabase.kt` | One `Snapshot` table of JSON rows: `active`, `routine`, `day:<id>` |
| `data/HistoryFile.kt`, `data/Backup.kt` | JSON history and ZIP backup |
| `ui/GymCompanion.kt` | Space for system bars, storage errors, navigation (a saved `page` string) |
| `ui/HomeScreen.kt`, `ui/HistoryScreen.kt`, `ui/SettingsScreen.kt`, `ui/TransferActions.kt` | The smaller screens; import, export and backup buttons |
| `ui/DayScreen.kt` | Exercise list for live and past days, drag to reorder |
| `ui/ExerciseEditor.kt`, `ui/EditorDraft.kt` | Editor and keypad UI; its pure, testable state |
| `ui/ExercisePhoto.kt` | Camera, gallery, resizing |
| `ui/GymTheme.kt`, `ui/Symbols.kt`, `ui/Components.kt`, `LauncherIcon.kt` | Themes; icons; shared UI parts; launcher icon switching |

UI texts are in `app/src/main/res/values/strings.xml`.

## Product decisions

The owner chose these. Don't "fix" them without asking.

- Simple and minimal, as fast as editing a note. Tracking the current weight comes first, history second. No accounts, statistics or weight recommendations.
- One routine, exactly three sets, kilograms, dark mode only, English UI.
- An untouched exercise opens as 12 / 12 / 12, and **Save** records all three sets. A cleared field means the set wasn't done.
- The next day uses the weight of the last set with reps, including a per-set override (30 kg, then 25 kg on the last set, gives 25 kg).
- Weight steps are per exercise and optional, with no default. Without a step there are no +/- buttons.
- Hide skips an exercise for one day. Delete removes it from the routine but never from past days.
- Editing a past day never changes the routine. Deleting the newest day rebuilds it from the next newest, or empties it if none is left. An open workout is never affected.
- Past days have a trash icon instead of a "Done" button, because edits save immediately.
- Same-named exercises can be different machines. Match by `id`, never by name.
- The mascot is the Shiba with a theme-colored headband. Keep it small on the home screen.

## Pitfalls

**Compatibility with installed copies**
- Keep `applicationId` `dev.wagnerd6.fitnesstracker`, the database name `gym.db` and the ZIP entry `gym-log-v1.json`, even though they look outdated.
- `Theme` enum names are saved in preferences and used in the manifest alias names. Don't rename them. A new theme also needs a color, a `companion_*` mipmap and an alias.
- New serialized fields need defaults so old rows and backups still load. `logJson` must keep `encodeDefaults = true`, otherwise dates and IDs are lost.
- The JSON parsers reject unknown keys, so older app versions can't read files with new fields.
- `init` checks in the model also run when loading. A stricter rule can make existing data unreadable.

**Data**
- `LogDao.save` detects changes by reference (`===`). Always produce changed objects with `copy`.
- History order is row insertion order, not date. To insert older days, use `replace`, as the import does.
- `commit` and the other ViewModel actions silently do nothing while `busy`.
- Weights are integer grams. Use `grams()` and `kg()`, never floating-point math.
- `sets` is empty (untouched) or has three entries (saved, possibly blank). `rightReps` null means one-sided; empty means alternating but untouched.
- `Exercise("… LR")` becomes alternating by default, for data from before 1.0.4. Avoid such names in unrelated tests.

**UI**
- The editor is deliberately an in-window overlay, not a `Dialog`. That fixed buttons hidden behind the three-button navigation bar. Keep the insets in `ui/GymCompanion.kt`.
- `BitmapFactory.Options.inSampleSize` starts at 0. Set it to 1 before dividing (this broke all photo imports before 1.0.3).
- Switch launcher aliases only in `onStop`.

**Tests**
- UI tests are Robolectric only. Camera, gallery, navigation bar, icon switching, process death, backup and an in-place update were also checked by hand on an Android 8 emulator, but not yet on Android 17 or a real phone.
- Extend `AppTest` to drive the whole app. `open(book)` starts from prepared data, `submit("Save")` waits for the editor to close.
- Keep the explicit `GymViewModel.Factory`. Android's default one holds on to the first test's `Application`, so later tests would read its database.
- When polling in a test, read state inside `ui.runOnIdle`, otherwise the main thread never runs.

## Versions and releases

- Use `major.minor.patch`, continuing from `versionName` in `app/build.gradle.kts`.
- Never change the version unless the owner asks for a release. Then suggest patch (fixes), minor (new features) or major (breaking changes or big redesign) and wait for their OK.
- Increase `versionCode` for every new APK.
- Signed APKs go to GitHub Releases under the tag `v<version>`, with their SHA-256 checksum. Move the Unreleased notes in [CHANGELOG.md](CHANGELOG.md) under the new version. The docs link to the latest release, so they need no version edits.
- Sign with the same key as earlier releases, or the app can't update in place. The key is not in the repo; ask the owner. Never commit it.
