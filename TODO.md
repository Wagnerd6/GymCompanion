# TODO

Open work for GymCompanion. Background is in [CLAUDE.md](CLAUDE.md).

## Bugs

Each was reproduced against 1.0.5. Add a regression test with the fix.

- [ ] **A missing photo file blocks the whole ZIP backup.** `exportTo` in `data/Backup.kt` throws on the first missing file. `readBackup` also rejects archives with missing photos, so handle both sides.
- [ ] **Finishing a day with no exercises erases the routine.** `Logbook.finish` in `model/Workout.kt`.
- [ ] **Importing a newer history day drops photos from the next routine**, even for matching exercise IDs. `withHistory` in `data/HistoryFile.kt`.
- [ ] **Unused photos stay on the phone.** `GymViewModel.commit` only cleans up when a past day is deleted, not when a photo or exercise is removed.

## Needs a decision

- [ ] Changing only the weight of an untouched exercise also logs 12 / 12 / 12. This follows from the chosen default. Keep it?
- [ ] Warn before deleting the only past day, since that empties the routine?
- [ ] Add a way to discard a workout started by accident, or change its date?
- [ ] Add a backup reminder or automatic backup? Backups are manual and Android's own backup is off.

## Project

- [ ] Check camera, gallery, three-button navigation and launcher icon switching on a real phone.
- [ ] Run build, tests and lint in GitHub Actions.
