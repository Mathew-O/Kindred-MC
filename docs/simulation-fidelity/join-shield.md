# A replayed player can't be hurt for its first three seconds

2027-01-02 · Simulation
Status: the count's rule is written below and committed before any of its runs. Nothing native is changed by this page; the stored labels stand, and both readings are reported.

## Found

The game lets nothing hurt a player for 60 ticks after it joins. The native replay (`ReplayGameTests`) makes its player, sets it in the scene and begins, so that shield is still up. Measured with a throwaway log line in the corpus run, four scenes: **58, 59, 59 and 59 ticks left as the scene began.** A fixture can ask for `dryTicks` to wait it out beside the scene first; a replay as kept doesn't.

So for its first 59 ticks a replayed player takes no blow, no arrow, no fall, no lava and no drowning. The player as it was recorded had no such shield.

**What that means for the native labels:** a death scene passes natively if the player lives on from a start three seconds kinder than its own. The gates compare two sides with the same shield, so they stay fair. But "passes" is not "would have lived".

## The count, written before its first run

**Scenes.** 80 of the 372 death scenes in `tools/corpus/labels-main-a7ef2cc3d.json`, by a fixed draw: `sorted(random.Random(20270102).sample(ids, 80))` over the ids sorted. The list is in [join-shield-sample.json](join-shield-sample.json). 63 of the 80 were recorded as killed by a mob's blow, arrow or blast. None is swapped for another afterwards.

**Runs.** One build: main `a7ef2cc3d`, the code the 28 December labels are from, with a throwaway switch and a log line for every hurt given or taken. Both sides carry both. *Without*: as kept. *With*: `dryTicks` 80, as the staged fixtures use. Six runs of the 80 a side, each from an empty world. The classes' hash is checked to be the same in all twelve.

**Label.** As the stored set: pass in six of six, fail in six of six, otherwise intermittent. A run that made no result is made again once, whole; a scene without six results a side is listed and left out of the count.

**Reported, whatever it is:**
1. How many of the 80 labels differ between the sides, and which way.
2. The same between *without* and the stored 28 December labels: same code, same rule, so that is what chance alone does.
3. Scenes whose passes went down, up, or stayed, with a two-sided sign test, and passes out of 480 a side.
4. All three again for the 63 and the 17 apart.

**One thing it can't separate.** Waiting also gives the scene's blocks 80 more ticks to settle, its mobs held still. That is part of the switch as it would be used.

No limit is set for "too many": whether the labels change meaning is the owner's decision.

## In the simulator

The simulator gives a kept scene's player the same 59 ticks. **It is there to be true to the replay, not to the game:** the simulator is scored against the replay's labels, and a player in a real game gets this shield only as it joins.

It is behind a named switch, `--join-shield replay|none` (`KINDRED_SIM_JOIN_SHIELD`), which Java and Rust both read. `replay` is the default. The report says which was used. A run of the simulator's own, not of a kept scene, has no shield.

Old scenes, not held out, on the simulator as it stands after the play repairs in `play.md`; **417 of 417 strict matches both ways**:

| Death scenes | Failures caught | Passes called pass | Balanced accuracy |
| --- | --- | --- | --- |
| 22 December labels, `none` | 25 of 35 | 111 of 161 | 0.702 |
| 22 December labels, `replay` | 22 of 35 | 115 of 161 | 0.671 |
| 28 December labels, `none` | 18 of 31 | 123 of 174 | 0.644 |
| 28 December labels, `replay` | 17 of 31 | 131 of 174 | 0.651 |

No stuck spell's result changes. So being true here buys no accuracy. It removes one wrong reason for deaths and leaves the larger one, how the simulated fight goes.
