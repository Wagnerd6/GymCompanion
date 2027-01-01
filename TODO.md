# TODO

Open work for GymCompanion. Background is in [CLAUDE.md](CLAUDE.md).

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

- [ ] Before the next release, check camera, gallery, three-button navigation and launcher icon switching on a real phone, ideally with Android 17. An Android 8 emulator passed.
