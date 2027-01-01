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
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug          # full check
./gradlew :app:testDebugUnitTest --tests '*WorkoutTest'                     # one class
```

- GitHub Actions runs the full check on every push ([check.yml](.github/workflows/check.yml)). Releases are still built and signed by hand.
- Needs `ANDROID_HOME` with Platform 35 and Build Tools 35.0.0. JDK 17 is the documented version; 21 also works.
- Baseline: 33 tests pass, lint has 0 errors and 7 warnings (6 dependency updates, 1 monochrome icon).
- Cloud sessions must be allowed to reach `dl.google.com` for the SDK. If Maven Central answers 429, use its Google mirror through a Gradle init script outside the repo.

## Where things are

Paths are under `app/src/main/kotlin/dev/gym/companion/`. Tests mirror them.

| File | Holds |
| --- | --- |
| `model/Workout.kt` | All workout rules: `LiftSet`, `Exercise`, `GymDay`, `Logbook` (start, finish, delete, carry-over) |
| `GymViewModel.kt` | The only writer. `commit(next)` saves, then publishes `book` |
| `data/GymDatabase.kt` | One `Snapshot` table of JSON rows: `active`, `routine`, `day:<id>` |
| `data/HistoryFile.kt`, `data/Backup.kt` | JSON history and ZIP backup |
| `ui/GymCompanion.kt` | Navigation (a saved `page` string), Home, History, Settings |
| `ui/DayScreen.kt` | Exercise list for live and past days, drag to reorder |
| `ui/ExerciseEditor.kt`, `ui/EditorDraft.kt` | Editor and keypad UI; its pure, testable state |
| `ui/ExercisePhoto.kt` | Camera, gallery, resizing |
| `ui/GymTheme.kt`, `LauncherIcon.kt` | Themes and glyphs; launcher icon switching |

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
- `Exercise("Cable row LR")` and `"Side plank LR"` become alternating by default for old data. Avoid these names in unrelated tests.

**UI**
- The editor is deliberately an in-window overlay, not a `Dialog`. That fixed buttons hidden behind the three-button navigation bar. Keep the insets in `MainActivity`.
- `BitmapFactory.Options.inSampleSize` starts at 0. Set it to 1 before dividing (this broke all photo imports before 1.0.3).
- Switch launcher aliases only in `onStop`.

**Tests**
- UI tests are Robolectric only. The camera, navigation bar and launcher icon fixes are not confirmed on a real phone.
- A separate UI test for deleting a day timed out at startup and the cause was never found. Extend the flow in `GymFlowTest` instead.
- `click("Save")` there waits for the editor to close. Use `performClick()` directly if a confirmation follows.

## Versions and releases

- Use `major.minor.patch`, continuing from `versionName` in `app/build.gradle`.
- Never change the version unless the owner asks for a release. Then suggest patch (fixes), minor (new features) or major (breaking changes or big redesign) and wait for their OK.
- Increase `versionCode` for every new APK.
- Signed APKs go to GitHub Releases under the tag `v<version>`, with their SHA-256 checksum. Move the Unreleased notes in [CHANGELOG.md](CHANGELOG.md) under the new version. The docs link to the latest release, so they need no version edits.
- Sign with the same key as earlier releases, or the app can't update in place. The key is not in the repo; ask the owner. Never commit it.
