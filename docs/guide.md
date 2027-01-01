# Using GymCompanion

[Project overview](../README.md) · [Android installer](https://github.com/Wagnerd6/GymCompanion/releases/latest) · [Sample workout](../app/src/test/resources/sample-history.json)

## Install or update

Use Android 8.0 or later. Download the APK from the [latest release](https://github.com/Wagnerd6/GymCompanion/releases/latest) and open it. Android may ask you to allow installation from that browser or file manager.

If GymCompanion is already installed, choose **Update**. Signed releases can update earlier signed versions in place. Before uninstalling, clearing storage or changing phones, save a ZIP backup outside the app. A local debug build uses a different signing key.

Open the gear on the home screen for **Settings**. Choose Lime, Sky blue, Lavender, Tangerine, Rose or Mint. The Shiba’s headband matches the selected accent. The launcher icon switches when you leave the app. On Android 13 or later, themed icons use the phone's own colors instead. Some launchers cache icons briefly or move the shortcut back to the app drawer. **Current version** appears at the bottom.

<img src="screenshots/headbands.png" width="520" alt="Shiba headbands in Lime, Sky blue, Lavender, Tangerine, Rose and Mint">

## Try the sample workout

1. Save the [sample JSON](../app/src/test/resources/sample-history.json) with **Download raw file**. In the app, choose **Settings → Import history** and confirm.
2. Open **History → Sat, Mar 15, 2025**. The leg press starts at 70 kg and drops to 65 kg for the last set. The single-arm row has separate left and right reps.
3. On a fresh install, go back and choose **New Gym Day**. The leg press starts at 65 kg, the skipped calf raise returns and all sets are blank.

## Log a workout

1. Tap **New Gym Day**. The first list starts empty unless you have imported history. The phone's local date when you start the workout becomes its history date.
2. Tap **+** and name the exercise. Enter a weight in kilograms or check **Bodyweight** below the weight field. **Weight step** is optional. For example, enter 2.5 to adjust that machine in 2.5 kg increments with the minus and plus buttons. You can always tap the weight for keypad entry.
3. To add a photo, tap the camera icon and choose **Take photo** or **Choose from gallery**. Wait for the thumbnail, then choose **Add exercise**. Tap the thumbnail in the list to view the photo. The editor also lets you replace or remove it.
4. Tap a set to open the keypad directly, or tap the exercise name to edit its details. Untouched sets start at 12 / 12 / 12 in the editor. The first digit replaces the selected number. Use backspace to leave a set blank or **Different weight** to override a single set.
5. Tap **Save** to log the row. Closing the editor discards unconfirmed changes. Saved rows remain available through **Continue Gym Day**.
6. Hold and drag an exercise to change the order. Leave an exercise blank to skip it, or use the crossed-out eye to hide it. Expand **Hidden** to restore it. Deleting an exercise in the current workout removes it from future workouts when you finish the day.
7. Tap **Finish** and confirm. The next workout keeps the order, restores hidden exercises and clears the reps. Each exercise uses the weight of the last set with recorded reps. Skipped exercises retain their main weight. Finishing a day without any exercises keeps the previous list.

## Train both sides

Check **Alternating sides** to get three sets each for left and right. Tap any of the six cells. **Next side** moves from left to right, then **Next set** advances to the left side of the next set. Both sides share the main weight and any override for that set. History counts each filled cell as one set.

<p>
  <img src="screenshots/sample-editor.png" width="36%" alt="Editing left and right sets with one shared weight">
  <img src="screenshots/settings.png" width="36%" alt="Settings showing color themes, transfer options and the installed version">
</p>

When you turn the option off and the reps differ, the app asks before keeping only the left row. In data from before version 1.0.4, exercises whose name ends in **LR** open with the same reps on both sides.

## Correct or delete a past day

Open **History** and choose a date. Tap a set or exercise to edit it. These changes apply only to the selected workout. The trash icon inside the exercise editor removes that row. The trash icon at the top of **Past Gym Day** deletes the entire workout after you confirm the date.

Deleting the latest workout makes the next new day use the newest remaining workout. If history is empty, the next new day starts empty. A workout already in progress stays intact.

## Transfer or restore data

| Settings action | What happens |
| --- | --- |
| **Export history** | Writes finished days to a JSON file with exercise IDs, names, weights, increments, reps, sides and skipped rows. |
| **Import history** | Adds new days by ID and keeps local copies of existing days. Machines you already have keep their photos. If the newest day comes from the file, it supplies the next routine and populates an empty open session. A session with exercises stays intact. |
| **Save backup** | Writes a ZIP containing the history, next routine, open day and referenced photos. Photos missing from the phone are left out. |
| **Restore backup** | Replaces the workout data after confirmation. The selected color theme stays on this device. |

GymCompanion reads history formats 1 and 2 and exports format 2. History files omit photos and unfinished workouts. Both file formats are unencrypted. Store them somewhere private.
