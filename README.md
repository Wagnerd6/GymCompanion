# GymCompanion

[![Check](https://github.com/Wagnerd6/GymCompanion/actions/workflows/check.yml/badge.svg?branch=main)](https://github.com/Wagnerd6/GymCompanion/actions/workflows/check.yml)

An offline Android workout log that remembers your weights. Finish a gym day, and the next one starts with the same exercises, the last weight you used on each machine and blank sets.

**Kotlin · Jetpack Compose · Room · Android 8.0+ · no internet permission**

[Download](https://github.com/Wagnerd6/GymCompanion/releases/latest) · [User guide](docs/guide.md) · [Development notes](docs/development.md) · [Changelog](CHANGELOG.md)

<p align="center">
  <img src="docs/screenshots/demo.gif" width="31%" alt="Logging a lighter last set, finishing the day, and starting the next day with that weight and blank sets">
  <img src="docs/screenshots/sample-history.png" width="31%" alt="Saved workout with a lighter last set, left and right reps, and a skipped exercise">
  <img src="docs/screenshots/sample-keypad.png" width="31%" alt="Number pad for editing the right side of the second set">
</p>

## About this project

I'm [Dennis Wagner](https://github.com/Wagnerd6). I used to track my training in a notes app. Every week I copied the exercise list, looked up the last weight for each machine and deleted the old reps. GymCompanion replaces that note.

- **My role:** I came up with the product, wrote the requirements, and decided how the screens and workout rules behave, such as what happens to the routine when a past day is corrected or deleted.
- **Tested in use:** On my own phone I found buttons hidden behind Android's navigation bar and photo imports that always failed. Both were fixed in the next releases and are covered by regression tests.
- **AI-assisted:** I directed OpenAI Codex and Claude Code, which wrote the code and tests. [CLAUDE.md](CLAUDE.md) holds the product decisions and pitfalls they work from, and [TODO.md](TODO.md) the open questions.

## How it works

| Design decision | Implementation |
| --- | --- |
| Remember the last weight without changing past workouts | The [workout model](app/src/main/kotlin/dev/gym/companion/model/Workout.kt) keeps the active day, next routine and history separate. Finishing a day uses the last set with recorded reps on either side. |
| Support different machines with the same name | Each exercise has a stable ID. Weights and increments use integer grams so repeated 1.25 kg adjustments stay exact. |
| Resume after closing the app | The [ViewModel](app/src/main/kotlin/dev/gym/companion/GymViewModel.kt) saves confirmed changes through [Room](app/src/main/kotlin/dev/gym/companion/data/GymDatabase.kt). A transaction writes the changed snapshots together. |
| Keep transfers local | [JSON history](app/src/main/kotlin/dev/gym/companion/data/HistoryFile.kt) merges finished days by ID. A [ZIP backup](app/src/main/kotlin/dev/gym/companion/data/Backup.kt) also preserves the open session, routine and photos. |

The [Compose screens](app/src/main/kotlin/dev/gym/companion/ui) share one exercise editor for live workouts and corrections. Leaving a set untouched, clearing its reps and hiding an exercise each have distinct behavior. The [guide](docs/guide.md) covers these cases and what happens when you delete a day.

## Trade-offs

- **JSON rows in Room.** The app always reads and writes whole days, so each day is one row. That keeps saving simple, but statistics across individual sets would need a different schema.
- **One routine, three sets, kilograms.** Logging should be as fast as editing a note. Accounts, charts and training plans are left out on purpose.
- **Manual backups.** Data never leaves the phone unless you export it, so saving a backup is up to the user.

## Build and test

Use JDK 21 and the Android SDK with Platform 37.1. Set `ANDROID_HOME` or `sdk.dir` in `local.properties`.

```sh
./gradlew :app:assembleDebug :app:ktlintCheck :app:testDebugUnitTest :app:lintDebug
```

[GitHub Actions](.github/workflows/check.yml) runs the same command on every push. The [tests](app/src/test/kotlin/dev/gym/companion) run without a phone or emulator. They cover the workout rules, storage, file transfers and photo imports, and drive the full app on simulated Android 8 and Android 17 devices.

To see the app with data, import the [sample workout](docs/guide.md#try-the-sample-workout).

## License

[MIT](LICENSE). [DM Sans](app/src/main/assets/dm-sans-license.txt) is bundled under the SIL Open Font License.
