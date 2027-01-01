# TODO

Open work for GymCompanion. Background is in [CLAUDE.md](CLAUDE.md).

## Bugs

Each was reproduced against 1.0.5. Add a regression test with the fix.

- [ ] **A missing photo file blocks the whole ZIP backup.** `exportTo` in `data/Backup.kt` throws on the first missing file. `readBackup` also rejects archives with missing photos, so handle both sides.
- [ ] **Finishing a day with no exercises erases the routine.** `Logbook.finish` in `model/Workout.kt`.
- [ ] **Importing a newer history day drops photos from the next routine**, even for matching exercise IDs. `withHistory` in `data/HistoryFile.kt`.
- [ ] **Unused photos stay on the phone.** `GymViewModel.commit` only cleans up when a past day is deleted, not when a photo or exercise is removed.

## Planned features

Requested by the owner. They replace some product decisions in [CLAUDE.md](CLAUDE.md), so update that file when building them. Settle the open questions first.

- [ ] **Suggest a weight increase** after finishing a day, when an exercise reaches a certain threshold. Open: what the threshold is (for example, all sets at the target reps), and what to suggest for exercises without a weight step.
- [ ] **Store exercises permanently in the background**, so changes to the name, weight and other settings apply everywhere. Today every day holds its own copy. Open: which fields also change in past days. The weights lifted there should probably stay. Needs a migration for the database, backups and history files.
- [ ] **Count a hidden exercise as 0-0-0 sets** for that day, and offer its last performance as the suggestion on the next day. Today only the weight carries over, and `LiftSet` rejects 0 reps. Open: whether the last performance should also be suggested for exercises that weren't hidden.
- [ ] **Optional default reps per exercise**, suggested instead of always 12 / 12 / 12. Keep 12 when it isn't set.

## Needs a decision

- [ ] Changing only the weight of an untouched exercise also logs 12 / 12 / 12. This follows from the chosen default. Keep it?
- [ ] Warn before deleting the only past day, since that empties the routine?
- [ ] Add a way to discard a workout started by accident, or change its date?
- [ ] Add a backup reminder or automatic backup? Backups are manual and Android's own backup is off.

## Project

- [ ] Check camera, gallery, three-button navigation and launcher icon switching on a real phone.
- [ ] Run build, tests and lint in GitHub Actions.
