# F-25c4io: no pickaxe in the Nether. A table from a stem, and a climb with an end

Date: 2027-01-02
Agent / branch: Claude (Simulation), `claude/f25c4io-nether-table-0102`, at the Engineering lead's word
Status: **change 1 is counted, every bar met in its third count,** after two that missed (PASSING 37 of 40; then CORNER and FULL 39 of 40 each). Change 2 is built on its own page, F-25c4ip. From [e40c22's lost time](eval/e40c22-lost-time.md), where the row's own account is.

## What it is for

Three players in the last twenty games went up their own pillar to the Nether's roof with no pickaxe and stayed: 316 minutes in e40c21, 75 in e40c22. Two changes, each on its own commit and counted apart.

[F-25c6n49](F-25c6n49.md) read forty games: 212 times a player in the Nether had no pickaxe left, 167 times it made one. Of the 25 that ended badly, **17 lacked a table alone.**

## Why Echo made none, by the code and its kept moments

- **The stem is known as wood.** `WorldKnowledge` takes the game's own tag for logs, which holds crimson and warped stems. At its first spell there, tick 167,460, Echo **knew 128 logs,** the nearest a block away. 54 at the next spell, 25 at the last.
- **The need is never asked so far.** `StrongholdLeg.pickaxeFirst` makes a pickaxe in the Nether from "only what it carries and a table at hand; never a walk, a gather or a block broken for it". Echo had 15 sticks and 144 cobbled deepslate, no table and no planks, so `DigBudget.makesOne` was false and nothing was asked.
- **Held back on purpose, and for another case.** The line was written for a walk to the portal in the Overworld (F-25c4fz). Before the portal F-25c6n31 later added a look for a log (`pickaxeBeforeThePortal`, `logFor`, bounded by `PickaxeWait`), in the Overworld only. The Nether never got it.

## Change 1: a table from a stem

**The rule.** In the Nether, no pickaxe, stone for one in the pack, and only wood lacking: a log of a stem it **knows or sees** within 16 blocks, by `logFor` as it is; then `pickaxeFirst` as it is, which makes the planks, the table and the pickaxe and takes the table up again.

- **Where:** in `pickaxeInTheNether`, after `pickaxeFirst` has given nothing. So wherever that is asked today: the fortress, the blazes, the endermen, the way home.
- **Bounds:** `PickaxeWait`'s own, 1,200 ticks with nothing gained, 3,600 in all, then not again till a pickaxe, a crossing or a death. One wait of its own, not the Overworld's.
- **Not** with a mob after it within 16 (as today), nor badly hurt with its walk home open (as today), nor with a hoglin in its sight within 16 though it isn't after it yet.
- **Kept narrow, as the lead asked:** only with no pickaxe and no way to make one from the pack; only a stem it already knows or sees, within that short walk.
- **Nothing new is searched for:** no look about for a forest, no climb. A stem past a drop or lava is the walk's to refuse; once refused it is set aside as any is.

**As built, 2027-01-02.** `StrongholdLeg.pickaxeInTheNether` (`STEM_WITHIN`, `stemWait`, `hoglinAbout`), `PortalRunCampaign.roomForWood`. Three things the first looks changed, all before any counted play:
- **A hoglin is minded for 1,200 ticks after it was last seen.** In the first look the trunk itself hid it for a moment and the player walked up and cut.
- **A hoglin doesn't use up the wait** (Intelligence's reading): the wait is told of it. Played with that line out, the new case PASSING still got its pickaxe, as any step the trip begins meanwhile stops the clock already (`taskStarted`). So the fault it might have been isn't shown; the line covers a hoglin in sight with no step begun.
- **A full pack makes room first,** by the way a craft does.
- **ENDERMAN is judged only till the player is on its trip again,** and holds its pearls already: its trip hunts endermen for theirs, and looks about it as it goes. In one look one was angered 560 ticks after the pickaxe was made.

**One look, one play each, no count:**

| Case | With it | The change out (`STEM_WITHIN` 0) |
| --- | --- | --- |
| ECHO | a pickaxe after 191 ticks | none in 1,200 |
| STEM | pickaxe 120, table back 211, on its trip 214 | none in 1,200 |
| FULL | 201, 359, 361 | none in 1,200 |
| HAS, LAVA, HOGLIN | as meant | as meant |
| ENDERMAN | as meant | as meant: it cuts nothing |

Five neighboring classes with it in (`NetherWayHome`, `PickaxeFirst`, `PickaxeBeforePortal`, `FortressWalk`, `EndLegWatchdog`): 26 of 26, and its line in none of them.

## The first count, 2027-01-02: missed by PASSING

[Run 53288669732](https://github.com/Mathew-O/Kindred-MC/actions/runs/53288669732) on `4ee85013d`, 40 rounds with it and 20 without, no play lost.

| Case | With it | The change out | Bars |
| --- | --- | --- | --- |
| ECHO | 40 of 40, no death | 0 of 20 | met |
| STEM, FULL | 40, 40 | 0, 0 | met |
| HAS, LAVA, HOGLIN | 40, 40, 40 | 20, 20, 20 | met |
| ENDERMAN | 40 | **16** | the guard met; its other side missed, 18 wanted |
| **PASSING** | **37** | 0 (told) | **missed, 40 wanted** |

**PASSING's three failures are one fault.** All three stood at the hall's east wall, fifteen blocks from the stem, when the hoglin was no longer minded. Three walks of its trip had just been refused there, and a player in such a place sets out for no tree until it is more than three blocks off (`stranded`). That was taken for "no stem in reach": it stood still for its 100 ticks, and gave the pickaxe up for good.

**Mended:** where it is stranded so, its trip goes on and the wait's clock stands still; once off that spot it is asked again. **CORNER** is the new case that always meets it: with the mend it has its pickaxe, with the mend alone taken out it has none (one play each). **It was written after the first count, to meet what failed it,** so the side without the change says nothing of the mend, and it has a control of its own, set before its first counted play: 20 rounds with everything in but the mend, CORNER red in 14 or more. Not played on the second count's commit, as that count was missed; played with the third (below).

**ENDERMAN's other side says something of main, not of this change:** without it the trip's own walks angered the enderman in 4 of 20, as the player looks about 1,200 ticks there. So it can't serve as a bar for "nothing else changed", and is only told from here on, as the Engineering lead agreed. The 16 of 20 against a bar of 18 stays a miss of the first count, and the side with the change keeps its 40.

**Found beside it: on main, a player's walks about a hall with an enderman in it can anger it,** 4 of 20 here. Looked for once in ten earned games of e40c22: a player fought back at an enderman 8 times, each within six seconds of the log after its own hunt for that pearl, and no player was killed by one. So no case of a walk angering one was seen, and no row is opened. The console doesn't say why an enderman is angry, and one fled from rather than fought would be missed.

**The second count starts from zero** on the mended code, nine cases, 40 and 20 as before. The first is not added to it.

## The second count, 2027-01-02: missed by CORNER and FULL

[Run 53296024143](https://github.com/Mathew-O/Kindred-MC/actions/runs/53296024143) on `8406c0146`, no play lost.

| Case | With it | The change out |
| --- | --- | --- |
| ECHO, STEM, PASSING | 40 each | 0 each |
| HAS, LAVA, HOGLIN | 40 each | 20 each |
| ENDERMAN | 40 | 17 (told) |
| **CORNER** | **39** | 0 |
| **FULL** | **39** | 0 |

- **CORNER's one:** off the spot, a walk its trip had begun carried it the length of the hall past the stem, asking for the stem all the way, and ended 16.3 blocks from it. A log is looked for within 16 of the player too, so there was none, and after 100 ticks it gave up. **Mended:** once begun, the player may be 32 off; the stem must still be within 16 of where it first lacked its wood. New case: **FAR.**
- **FULL's one:** its table was refused once for its own body in the place, which set that cell aside for 2,400 ticks. It set the table beside it, made its pickaxe and broke the table, and the drop fell into that very cell. It "left it lying, blocked". **Mended, for a table only:** a cell refused for its own body is passed over for 20 ticks, not 2,400. Not the Nether's alone. New case: **STOOD IN.**

Both new cases pass with the mends and fail with them out, one play each. Fifteen neighboring classes, 61 of 61.

## The third count, its bars set before its first play

From zero, on the twice mended code: eleven cases, 40 rounds with it and 20 with the change out, as in the table above. **And the mends' own control,** as CORNER, FAR and STOOD IN were each written to meet what had failed: 20 rounds with all three mends out and the change in. Each of the three is red in 14 or more. The other cases are told there.

**What the claim rests on,** at the Engineering lead's word: the eight cases of the first count and CORNER, all written before the plays that failed the second. FAR and STOOD IN are the causes' own cases, with their control, and add nothing to the claim.

**The limit, set before the third count was read:** if it misses a bar, nothing is mended and no fourth count is played. The failures go to the Engineering lead side by side. The question is then whether one refused step ends the trip for good in too many places, and one rule is wanted ("a refusal here is never final while the need stands").

### Its outcome: every bar met

[Run 53302071566](https://github.com/Mathew-O/Kindred-MC/actions/runs/53302071566) on `9f618df96`, 80 rounds, no play lost, one build on each side.

| Case | With it, 40 | The change out, 20 | The three mends out, 20 |
| --- | --- | --- | --- |
| ECHO | **40,** no death | 0 | 20 |
| STEM, FULL | **40, 40** | 0, 0 | 20, 20 |
| PASSING | **40** | 0 | 19 |
| HAS, LAVA, HOGLIN | **40, 40, 40** | 20, 20, 20 | 20, 20, 20 |
| ENDERMAN | **40** | 17 (told) | 20 |
| CORNER | **40** | 0 | **0** |
| FAR | **40** | 0 | **0** |
| STOOD IN | **40** | 20 | **0** |

- **The mends' control holds:** each of the three is red in 20 of 20 with the mends out. PASSING's one red there is the first count's fault again.
- **The table's mend met nothing by itself:** in the 40 rounds with it, no table was refused for the player's own body. STOOD IN alone shows it at work.
- **Three counts were played, and only this one is claimed.** The cases that had failed are 40 of 40 in it, but they were mended for, one after the other.

## The table's cell: a change outside the Nether too

**What it changes:** a cell refused for a crafting table because the player's own body was in it is passed over for 20 ticks instead of 2,400. Any other refusal, and every other block, is as before.

**Where it acts, by the code. Narrower than I had said:** not every crafting table, but every one set down by a player's own goal, from its first day to the End. That path alone hands the reason for a refusal on.

| Who asks for a table's cell | The change acts | Its classes, three rounds each |
| --- | --- | --- |
| **The first day and the tools,** by the goal's plan | yes | `PrepareMakings`, `ToolsFirst`, `WoodTrip`, `PortalCampaign`, `TableLoop`, `TableAlong`, `RoomForDrop`, `CornersInHand`, `TripKit` |
| **By a furnace** | yes | `Smelter`, `FurnaceTaken`, `FurnaceWait` |
| **In a shelter or under cover** | yes | `SealsOnce`, `LifeLook`, `Bunker` |
| **What it makes on the way:** shield, armor, sword, bucket, rod, gold | yes | `ShieldWood`, `FollowUp`, `PlateFirst`, `ArmFirst`, `Bucket`, `Fish`, `FishingErrand`, `OverworldGold` |
| **Before the portal and after,** and the End leg | yes | `CastTable`, `PickaxeBeforePortal`, `PickaxeFirst`, `RodFirst`, `EyesInVine`, `CarriedTable` |
| **Manhunt and factions,** by the same plan | yes | `Manhunt`, `FactionPlay`, `FactionBase` |
| **A build, a base, and what a build needs** | **no:** the reason isn't handed on, so the cell is set aside for 2,400 ticks or, for the build's own, by the build's rules, as on main | `Build`, `BuildNeeds`, `Base`, `BaseRepair`, `TradingHall`; some of these set one down by the goal's plan as well |
| **Iron fetched for a teammate** | **no,** the same | none of these |
| **A ranch, a wheat plot** | **no:** the goal isn't told at all | `OwnRanch`, `Ranch`, `PlotGrass` |
| **Netherite** | **no,** the same as a ranch | **no case sets a table down for it** |

**Three rounds of those forty classes with the change, all on one server each, 2027-01-02: 272 of 272, 272 of 272, 272 of 272.** Tables set down in them: 92, 89 and 91. Refused for the player's own body: twice.

| Round | Case | What came of it |
| --- | --- | --- |
| 2 | `base-repair`, a builder's table | set down elsewhere, the case passed. The build's own table, where the change doesn't act |
| 3 | `followUps`, a table for arrows and a bow | set down again at once, both made, the case passed. **Here the change acts** |

**STOOD IN is the change's only sure cover.** `followUps` met the refusal where the change acts once in three rounds, by chance, and its table was then taken up by nobody: it shows no harm, not the gain. In the second count's 60 rounds, before the change, a table was refused so 4 times, and one of the four failed its case.

**Not a loop, as Intelligence reads it:** the search for a place already passes over a cell with anything living in it, the player too. The refusal comes only when it moves in after the choice.

## Its measure against the reference games, written before any of them was read

The reference is the 120 one-player games on the ten worlds, without this change. The same worlds are to be played with it. Both are read by [nether_roof.py](../../tools/eval/nether_roof.py): minutes in the Nether, without a pickaxe there, and of those at Y 116 or higher; how each lack of a pickaxe ended; each trip for a stem.

**The reader against the 391 minutes:** those were stuck minutes, 316 in e40c21 and 75 in e40c22. On ten games of e40c22 the reader gives **72.6,** all Echo's in 202, in one stay, and no other player any. e40c21's consoles are not at hand, so its 316 is not read again.

| | With the change I expect | Against it |
| --- | --- | --- |
| **Lacks of a pickaxe in the Nether that end made** | a greater share than the reference's. In forty games before, 167 of 212 | the share no greater, over 20 lacks or more on each side |
| **Minutes without a pickaxe, a player-hour in the Nether** | fewer, by a third or more | as many or more |
| **Minutes under the roof, a game** | half or fewer: it acts before the climb, and only where a stem is near. The rest is F-25c4ip's | as many or more. Long stays are rare (3 in 60 player-games before), so this one alone decides nothing |
| **Trips for a stem** | two in three or more end with a pickaxe | more than one in three end without, or a wait on 6,000 ticks after it began |
| **No trip at all** in games where a player lacked wood alone | | the change doesn't reach what it was made for |

**What it could cost: deaths it makes itself.** It walks up to 16 blocks to a stem and stands there some seconds cutting, making and picking up, hurt by what it did not see: a hoglin or a piglin behind the trunks, a blaze or ghast from above, a fall or lava by the way.
- **Counted:** every death from a trip's beginning to 600 ticks after its end.
- **Against it:** more than one trip in ten ends so; or two deaths by a mob the console shows it was not fighting or fleeing when it set out; or the deaths a player-hour in the Nether higher than the reference's at one-sided p under 0.10.
- **Each such death is read by hand,** whatever the count.

## Open, neither blocking

- **ENDERMAN red in 3 of 20 with the change out:** main's own fault, now [F-25c6n53](F-25c6n53.md). First look: the head's pitch against the enderman's eyes, tick by tick, on "step down".
- **PASSING red once in 20 with the three mends out:** the first count's fault, at the same spot, 18 on and 11 aside from where it began. With the mend for it in, 80 of 80 in the second and third counts. First look, if it ever comes back with them in: whether its last three refused walks were all within three blocks of where it then stood.

## To watch in the next games

- **A wait for the pickaxe still on 6,000 ticks after it began counts against the change** (Intelligence). While the player is stranded the clock stands still, up to 1,200 ticks each time, so one stranded again and again never reaches the wait's own 3,600. Its way goes on meanwhile, so it isn't held.
- **The same cell refused for its own body three times or more in a minute counts against the table's change.**
- **Since the count, log and naming only:** the line at the wait's end says how long its clock stood still, and the table's label is one constant.

## Change 2: a climb with an end

**The rule.** "Climb away from here", with no pickaxe, in the Nether, under a block it may not dig: the climb is over there. In its place a dig by hand: across toward where the move was going, and a step down wherever it can, through what a hand breaks soon (`handClearable`), its own blocks over a gap.

- **The pocket aside stays** for what it was made for (F-25c4dp: an ore overhead, free rock beside it). It is the climb's end only when the pocket has the same kind of block over it.
- **Down, not only across:** under the roof every way across is as shut as the last.
- **It doesn't begin again.** The climb is the last resort of a move elsewhere, so the next spell's move could end in it once more. No climb away till it has a pickaxe or is 16 below where the climb ended.
- **It breaks no block it stands on** unless it can see what is under it or step off: lava under the block can't be known.
- **Main's own refusals stand:** no dig beside lava, none over a drop, none under falling blocks.

**No height limit,** Intelligence agreeing: it would be a second rule, and the roof is the only end seen in twenty games.

## Cases and bars, before anything is built

A guard is 40 plays and the other side 20 ([the rule](README.md)). **Counted by rounds, at the lead's word before the first play:** a round is the whole class on one server of its own, as the suite plays it, 40 rounds with the change and 20 without. **Each case is judged by its own 40 and 20,** never by the round. Every case begins past the 60 ticks after joining in which nothing can hurt it. "Main" is the same case with the change out.

**Change 1, all eleven in `NativeNetherStemGameTests`,** one commit, two builds:

| Case | Passes when | With it, 40 rounds | The change out, 20 rounds |
| --- | --- | --- | --- |
| **ECHO,** its kept moment of tick 192,340, mobs as kept | a pickaxe in hand and alive within 1,200 ticks | 36 or more, every death told: mobs kill here too, which this doesn't mend | fails 14 or more |
| **STEM,** staged: open netherrack, one stem eight off, its pack as Echo's | the same; its table in its pack within 400 more; a step of its trip within 600 of the pickaxe | 40 | fails 14 or more |
| **FULL,** as STEM, no slot free | the same | 40 | fails 14 or more |
| **HAS,** a guard: a pickaxe in the pack | no log cut in 600 | 40 | 18 or more pass |
| **LAVA,** a guard: lava three wide between | never in it, alive, on its trip at 2,400 | 40 | 18 or more pass |
| **HOGLIN,** a guard: one by the stem, in sight, not after it | no log cut in 1,200, alive | 40 | 18 or more pass |
| **PASSING:** as STEM, a hoglin in its sight for 60 ticks as it sets out, then gone | a pickaxe in hand, alive, within 3,660 ticks | 40 | told |
| **CORNER,** since the first count: as PASSING, held where three walks were just refused, as the hoglin is no longer minded | the same | 40 | fails 14 or more |
| **FAR,** since the second count: as CORNER, held 20 blocks from the stem on its other side, no walk refused | the same | 40 | fails 14 or more |
| **STOOD IN,** since the second count: a cell refused for its table as its own body stood in it | free again in 20 ticks; one refused for another reason not | 40 | not asked: its code isn't this switch's |
| **ENDERMAN,** a guard: one by the stem, its own mind | not angry, and alive, till it is on its trip again or 1,200 | 40 | told (first count: 18 or more pass) |

A play lost to the machine is told and played again. A failure is read, mended, and everything counted again from zero.

| Change 2 | Passes when | With it | Main |
| --- | --- | --- | --- |
| **ROOF,** Echo's kept moment of tick 206,740 | 16 or more below where it began, alive, within 6,000 ticks, and no second climb in them | 40 of 40 | fails 14 of 20 or more |
| **UNDER,** staged: the climb begins 12 under a bedrock roof | the same | 40 of 40 | fails 14 of 20 or more |
| **LAKE,** a guard: as UNDER, a lake of lava 8 down, and single lava sources right under rock on its way | never in lava, alive at 6,000 | 40 of 40 | told |
| **ORE,** a guard: F-25c4dp's own case, ore overhead | as on main | 40 of 40 | 20 of 20 |
| **DAYLIGHT,** a guard: a climb by hand in the Overworld | out, as on main | 40 of 40 | 20 of 20 |

Every failure is read. No count until Engineering gives it a place.

**In play, the mark:** over the next twenty games, no stay of ten minutes or more in the Nether's top eight blocks, and of players left with no pickaxe there for want of a table alone, 4 or fewer end badly (17 in forty games before).

## Beside it, not in it

F-25c6n49 found why tables go missing: one set down in the Nether for gold is asked back only after a pickaxe, 26 of 37 left standing. Echo's was one. That is one missing step and waits for a ruling; with it, change 1 would be needed less often. Intelligence would do it before change 2: a table kept is a pickaxe made.
