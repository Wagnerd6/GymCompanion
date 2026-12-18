# GymCompanion

A single-routine workout log for Android 8.0 and up. The app runs offline, has no account, and requests no internet permission. Each machine has its own weight and optional step size, even if two machines have the same name.

<p>
  <img src="docs/home.png" width="30%" alt="GymCompanion home screen">
  <img src="docs/workout.png" width="30%" alt="Bodyweight and weighted rows with a set-specific weight">
  <img src="docs/reps.png" width="30%" alt="Repetition keypad">
</p>

## First workout

1. Open **New Gym Day**. The first list is empty unless you have imported history.
2. Tap **+** and enter a name. Select **Bodyweight** or enter the weight in kilograms. Leave **Weight step** empty for keypad entry, or set it to the machine's increment to enable the minus and plus buttons. To attach a machine photo, tap the camera icon and choose **Take photo** or **Choose from gallery**. Wait for the thumbnail before saving. Tap the thumbnail in your workout list to see the full photo.
3. Tap the row to edit it or tap a set to jump straight to its keypad. The first edit starts at 12 / 12 / 12. A digit replaces the selected number. Backspace clears the selection, and a blank set stays unlogged. Use **Different weight** to override one set.
4. Choose **Save** to log the row. The close icon discards unconfirmed edits. Saved changes persist on the device, so you can leave and return via **Continue Gym Day**.
5. Hold and drag a row to reorder it. Leave a row empty to skip it, or use the crossed-out eye to hide it. Expand **Hidden** to restore it. The trash icon removes an exercise from the current and future routine.
6. **Finish** records the day using the phone's date at the start of the workout. The next day keeps the order, restores skipped exercises and clears all reps. Each exercise starts at the weight of the last set with reps. If there was no such set, it keeps its main weight.

### Alternating sides

Check **Alternating sides** below **Bodyweight** to log three sets per side. Tap any left or right cell to edit its reps. **Next side** moves from left to right, and **Next set** moves to the next left cell. The main weight and any weight override for a given set apply to both sides. Each filled cell counts as a set in History.

<img src="docs/alternating.png" width="300" alt="Exercise editor showing separate left and right reps and a shared set weight">

GymCompanion 1.0.4 recognizes **Cable row LR** and **Side plank LR** in older saved workouts, routines, history files and backups. For these exercises it copies the original reps to both sides. You can edit each side separately or turn off the option. If you have already imported the December workout, just install the update.

### History

**History** opens a dated list of workouts. Edits to a saved workout only affect that entry.

To permanently delete a workout, open it in **History**, tap the trash icon, check the date and confirm **Delete**. Choose **Cancel** to keep it. Deleting the latest workout makes **New Gym Day** use the exercises and last weights from the newest remaining workout. If history is empty, the next day starts empty. **Continue Gym Day** always keeps your current session, including any reps and weight changes you have logged.

## Installation and data

Sign in to GitHub on your phone and [download the signed APK](https://github.com/Wagnerd6/GymCompanion/raw/refs/heads/apk/GymCompanion-1.0.4.apk). You can also use **Download raw file** on the [APK file page](https://github.com/Wagnerd6/GymCompanion/blob/apk/GymCompanion-1.0.4.apk). Open it on Android and allow installation from the browser or file manager if prompted.

Install 1.0.4 directly over any earlier version to keep your data. Open the gear on the main menu for six dark themes and file transfer. **Current version** appears at the bottom of Settings.

### History files

1. Choose **Export history** on a device with saved gym days.
2. Open **Settings → Import history**, select the JSON file, and confirm **Import**.
3. **History** shows the finished days. When the newest day comes from the file, its exercises and last weights populate the next routine. An already open empty day gets the same list. Sessions with exercises stay intact. Importing the same day again keeps local changes and avoids duplicates.

Version 1.0.4 reads both versions of the history format and writes version 2. The JSON contains finished sessions, exercise names, weights in kilograms, increments, reps, optional per-set weights and skipped rows. Photos and unfinished sessions are included in ZIP backups only. Both formats are unencrypted.

### Full backup

**Save backup** exports the routine, active session, history and referenced photos as an unencrypted ZIP. Keep it somewhere private. **Restore backup** replaces the entire log after confirmation.

Android requires the same signing key for in-place updates. Before uninstalling, clearing storage, switching phones or installing a differently signed build, save a backup outside the app. You can restore it from Settings after installation.

## Development

Use Android Studio or JDK 17 with Android SDK Platform 35 and Build Tools 35.0.0. Set `ANDROID_HOME` or specify `sdk.dir` in an untracked `local.properties`.

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The tests cover workout transitions, decimal entry, Room persistence, backup validation, and Compose interactions using Robolectric.

`./gradlew assembleRelease` produces an unsigned APK. Sign it using Android Studio or `apksigner`. Keep the signing key and passwords out of Git.

The app uses Kotlin, Jetpack Compose and Room. [DM Sans](app/src/main/assets/dm-sans-license.txt) is bundled under the SIL Open Font License.
