# GymCompanion

[![Check](https://github.com/Wagnerd6/GymCompanion/actions/workflows/check.yml/badge.svg?branch=main)](https://github.com/Wagnerd6/GymCompanion/actions/workflows/check.yml)

An offline Android app for people who repeat one strength routine. It grew out of a simple problem with keeping workouts in a notes app. Every week meant copying the exercise list, looking up the last weight on each machine and clearing the old reps.

GymCompanion carries the weights forward and leaves the sets blank. Tap any set to log reps, adjust a single weight or record each side separately. No account or internet permission is required.

**Kotlin · Jetpack Compose · Room · Android 8.0+**

[Download the latest release](https://github.com/Wagnerd6/GymCompanion/releases/latest) · [User guide](docs/guide.md) · [Changelog](CHANGELOG.md) · [Build and test](#build-and-test)

<p align="center">
  <img src="docs/screenshots/demo.gif" width="31%" alt="Adding an exercise, logging reps with a lighter set, and finding the finished workout in History">
  <img src="docs/screenshots/sample-history.png" width="31%" alt="Saved workout with a lighter last set, left and right reps, and a skipped exercise">
  <img src="docs/screenshots/sample-keypad.png" width="31%" alt="Number pad for editing the right side of the second set">
</p>

## Try the sample workout

1. Install the signed APK from the [latest release](https://github.com/Wagnerd6/GymCompanion/releases/latest) or run the app from Android Studio.
2. Save the [sample JSON](app/src/test/resources/sample-history.json) using **Download raw file**. In the app, choose **Settings → Import history** and confirm.
3. Open **History → March 15, 2025**. The leg press starts at 70 kg and drops to 65 kg for the last set. The single-arm row has separate left and right reps.
4. On a fresh install, choose **New Gym Day**. The leg press now starts at 65 kg and the skipped calf raise returns. All four exercises have blank reps.

The [import test](app/src/test/kotlin/dev/gym/companion/data/HistoryFileTest.kt) uses the same synthetic workout. The sample stays out of the installed app.

## How it works

| Design decision | Implementation |
| --- | --- |
| Remember the last weight without changing past workouts | The [workout model](app/src/main/kotlin/dev/gym/companion/model/Workout.kt) keeps the active day, next routine and history separate. Finishing a day uses the last set with recorded reps on either side. |
| Support different machines with the same name | Each exercise has a stable ID. Weights and increments use integer grams so repeated 1.25 kg adjustments stay exact. |
| Resume after closing the app | The [ViewModel](app/src/main/kotlin/dev/gym/companion/GymViewModel.kt) saves confirmed changes through [Room](app/src/main/kotlin/dev/gym/companion/data/GymDatabase.kt). A transaction writes the changed snapshots together. |
| Keep transfers local | [JSON history](app/src/main/kotlin/dev/gym/companion/data/HistoryFile.kt) merges finished days by ID. A [ZIP backup](app/src/main/kotlin/dev/gym/companion/data/Backup.kt) also preserves the open session, routine and photos. |

The [Compose screens](app/src/main/kotlin/dev/gym/companion/ui) share one exercise editor for live workouts and corrections. Leaving a set untouched, clearing its reps and hiding an exercise each have distinct behavior. The [guide](docs/guide.md) covers these cases and what happens when you delete a day.

## Build and test

Use JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Set `ANDROID_HOME` or configure `sdk.dir` in your local `local.properties`. The repository includes the Gradle wrapper.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

On Windows use `gradlew.bat`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The [test suite](app/src/test/kotlin/dev/gym/companion) runs on the JVM with JUnit and Robolectric. It covers workout rules, Room persistence, data transfers, camera and gallery imports, and Compose interactions on simulated Android 14 and 15 screens.

See [development notes](docs/development.md) for the source layout, screenshot generation, release signing and compatibility details.

## About this project

Created by [Dennis Wagner](https://github.com/Wagnerd6) to replace the notes app I used at the gym.

- **My role:** I came up with the product, set the requirements, designed the screens and workout rules, and decide what gets fixed or built next. Using the app on my own phone drives those decisions.
- **AI-assisted development:** I directed OpenAI Codex and Claude Code, which wrote the code and tests. Automated checks build, test and lint every push.
- **Documented decisions:** [CLAUDE.md](CLAUDE.md) records the product decisions and technical pitfalls that guide the AI assistants. [TODO.md](TODO.md) lists planned features and open questions.

## License

[MIT](LICENSE). [DM Sans](app/src/main/assets/dm-sans-license.txt) is bundled under the SIL Open Font License.
