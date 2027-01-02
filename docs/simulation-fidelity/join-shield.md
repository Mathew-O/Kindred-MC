# A replayed player can't be hurt for its first three seconds

2027-01-02 · Simulation
Status: counted. **Waiting the shield out changed 22 of 80 labels; chance alone changed 19. None went from always passing to always dying.** The count's rule was committed before any of its runs. Nothing native is changed by this page; the stored labels stand, and both readings are reported.

## The size of it: all 372 death scenes

Every death scene in the corpus is captured at the moment of death, its mobs where they stood then. So each replay begins with the recorded player at tick 0 from its death, and its first three seconds are the ones in which nothing can hurt it. **The shield can touch every one of the 372, not a part of them.** How many labels it does change is what the count below is for.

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
5. Asked for by the Engineering lead before any pair of sides was read: passes that turn into deaths without the shield and deaths that turn into passes, apart; and how often two shielded sets of six disagree with each other, which is item 2.

**One thing it can't separate.** Waiting also gives the scene's blocks 80 more ticks to settle, its mobs held still. That is part of the switch as it would be used.

No limit is set for "too many": whether the labels change meaning is the owner's decision.

## The result

Run [53273411294](https://github.com/Mathew-O/Kindred-MC/actions/runs/53273411294): twelve runs, one build (one hash), no run made twice, no scene left out. The wait took effect: the player came into its scene a median of 122 ticks after it was begun, 42 without.

| | All 80 | Killed by a blow, 63 | The rest, 17 |
| --- | --- | --- | --- |
| Labels that differ, without to with | **22** | 21 | 1 |
| Labels that differ by chance, 28 December to *without* | **19** | 17 | 2 |
| Always passes, then always dies | 0 | 0 | 0 |
| Always dies, then always passes | 0 | 0 | 0 |
| Passes less surely, then | 16 | 15 | 1 |
| Passes more surely, then | 6 | 6 | 0 |
| By chance: less surely, more surely, always dies to always passes | 8, 10, 1 | 8, 8, 1 | 0, 2, 0 |
| Passes without, with | 371, 341 of 480 | 269, 242 of 378 | 102, 99 of 102 |
| Scenes down, up, same | 20, 11, 49 | 19, 11, 33 | 1, 0, 16 |
| Sign test | p = 0.15 | p = 0.20 | p = 1.0 |

**What it says.**
- **As many labels move as move by chance.** Two shielded sets of six runs disagree on 19 of these 80, nearly a quarter. All but one of the 19 are moves into or out of "intermittent", so this is a warning about the scenes the game is unsure of. On the scenes the simulator is scored on, where six runs all agree, one native run still scores 0.92 to 0.98 for deaths.
- **The direction leans one way.** Without the shield 16 labels get worse and 6 better; by chance it was 8 and 11. Passes fall from 77% to 71%. The test named beforehand doesn't show it (p = 0.15). A bootstrap over the scenes, chosen after seeing the data, gives a fall of 2 to 11 points. So a small real effect is likely and isn't shown.
- **No scene's meaning turns over**: none goes from six passes to six deaths, or back. The largest single fall is `e40c4-b23acc0-303-kindred-194201`, 5 of 6 to 0.

The stored labels stand. Whether native replays should wait the shield out is the owner's decision. The blocks' extra 80 ticks to settle are part of this result and can't be told from the shield.

## The staged fixtures

They have the same shield unless they wait it out. This list is from reading the source of the fixtures changed on main since 26 December, not from runs. About 70 of 195 set a mob, a blow or a replay on the player. Most wait past it (`age > 80`, a walk through a portal), or set a mob that can't act, or judge something a blow doesn't change.

In **11 classes, and 15 cases of `NativePortalCampaignGameTests`**, the shield may still be up when the first blow could land, and the pass could gain by it: it asks that the player is alive, or unhurt, or did its work in time. Bars counted on 26 December or later that rest on such a case:

| Page | Cases | What the shield could have spared |
| --- | --- | --- |
| F-25c6n34 | `echo-77521`, `LAVARIM` | The kept moment starts in lava and passes once out, at tick 12 to 15: wholly inside the shield. The rim: its first blows |
| F-25c6n32 | The three edge cases, `Hogcost`, `Hogopen`, `LavaFooting`'s three | The first blows, from a hoglin or cube 2 to 10 blocks off |
| F-22c254 | `oneZombie…`, `twoZombies…` | The first blow, about tick 40 to 55; the second fails on any hurt |
| F-25c4ia | `KEPT`, `CARPET`, `SOUL` | Lava or magma at the start; each judges the health it kept |
| F-25c6i33 | `Armzombie` | The first blow |
| F-25c6n40 | `Creeperstep` | The blast, about tick 35 to 40 |
| F-25c6p19 | `AFTER` | The first blow on a player at 5 health |
| F-22c197 | `AIMED` and the ledges | The first arrows; the deaths without the change came at tick 330 and later |
| F-25c6p24 | The baby hoglin's spell | Weak: the pass isn't about health |
| F-25c4dh12 | The open shaft, within a class total | The first blows, cut to 1 |

Three more can't be told from the source: `StairLandsFirst`'s `HIT` (F-25c6l2), whose own blow would be lost without a word; `HungryCrossing`'s `COMES` (F-25c4ea2); and two of `BedLeft`'s.

**"Could have" is all this table says.** Where a page also counted main, both sides had the shield, so their difference stands. The first-blow ticks are estimates from distance and walking pace. What the shield did spare them is measured next.

### Ranked, from one run of each

2027-01-02. Fifteen of these classes, 75 tests, were run once on main `c8967efe3` with a throwaway line for every blow the shield took (all 75 passed). One run each: a case with no blow in this run may have one in another.

| Rank | Page and case | What the run showed | How much of the claim rests on it | Count needed |
| --- | --- | --- | --- | --- |
| 1 | F-25c6l2, "struck for two as well" | The blow it stages came at tick 26 and **was taken by the shield. The player was never struck** | All of this case: it repeats the skeleton case. The page's other four cases don't rest on it | 40 with the change, 10 without, the blow checked to have landed |
| 2 | F-25c6n32: Hogcost, Hogopen, Gap, Cubeopen, Cubecost | Every blow in all five was taken: 2, 2, 9, 6 and 6. **Each fight ended with 0 blows taken** | All of these five guards, "median damage 0" with them. Ledge (20 blows landed) and Frame (no blow is meant to fall) stand, and they are what the row mends. Of the page's three older edge cases one had a blow land, one had both its blows taken and one had none | By the page's own bars: Hogcost, Hogopen and Cubecost 20 a side, Gap and Cubeopen 40 and 20: 240 |
| 3 | F-25c6n34, LAVANOWAY | 56 ticks of lava taken; the first burn landed at tick 60 | Little: it asks that a fight be given, and one was on its first tick | None of its own; it can go with the recount its row waits for |
| 4 | F-25c6i33 `Armzombie`; F-25c6n40 `Creeperstep` | No blow or blast came. Each was over by tick 60, so one in another run would be taken | Little | None now |
| 5 | F-22c254, two zombies | No blow came before its seal | Little: any hurt fails it, and a first blow could fall inside the 60 ticks in another run | None now |
| 6 | F-22c197 `AIMED`; F-25c4dh12's open shaft; F-22c254, one zombie; F-25c4ia `SOUL` | One blow each of 3, 1 and 3 health; `SOUL` four touches of magma within one blow's pause, so 1 health | None that decides it: each had more to spare than that | None |
| 7 | F-25c6p19 `AFTER`, F-25c4ia `CARPET`, F-25c6p24, F-25c4ea2 `COMES`, F-25c6k8's two | No blow was taken by the shield | None seen | None |

**So two more pages have cases that could fall, and neither on its main claim.** F-25c6n34's moment fell when counted again and F-25c4ia's `KEPT` stood. Ranks 1 and 2 are 290 plays. The 15 cases of `NativePortalCampaignGameTests` weren't run; their bars are older.

Hogcost shows why rank 2 matters: its one failure in 20 was a player struck once in its own jump and carried 5.7 blocks into the lava. Its median damage was 0, so in at least half of its plays no blow hurt it.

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

Native play in the simulator's place, by the 28 December labels: 0.92 to 0.98. No stuck spell's result changes. So being true here buys no accuracy. It removes one wrong reason for deaths and leaves the larger one, how the simulated fight goes.
