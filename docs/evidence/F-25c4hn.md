# F-25c4hn: the furnace stays down for the gold it was set down for

Claude (STRONGHOLD), 2026-12-27, at the lead's word. A child of F-25c4h; from [thirty games' stuck windows](eval/stuck-by-change/README.md).

**In plain terms:** a player puts its furnace down to smelt gold, takes it along again before it has used it, and puts it down again, for minutes on end. Now it smelts the gold first.

## What is seen

- **Thirty games (e40c16's two arms, e40c17): some 1,150 such swaps, 11 players.** 33.0 stuck minutes in nine windows, 7 players, 7 games.
- "Take workstations along" comes before what is taken on the way. It leaves an empty furnace down only for raw iron. The gold's smelting (F-25c6p8) sets the furnace down on one pass, and the next picks it up. F-25c7b closed the same shape for the table.

## Rule

- **An empty furnace is not taken along while the gold's loading is this pass's own to give,** for at most 400 ticks from when it was first held (the lead's change, before any count). One line a hold. Not from its placing: of 22 loads of raw gold in thirty games two went into a furnace iron had been in, 10,020 and 1,705 ticks after it was set down. The hold ends when the furnace is loaded or in the bag again.
- **Only then.** The lead's rule was "while `overworldGold` says smelt". The first play showed its gap: with nothing to burn, the player was held to a furnace it couldn't load, went on with its work and left it behind, 1,655 ticks. The same would come by night, when nothing on the way is given, and with the loading set aside after a refusal.
- **With nothing to burn the furnace isn't set down for gold at all.** Main sets it down, finds no fuel and takes it up, on and on.
- **Taken along with its gold still in the bag, the gold is let be for 6,000 ticks.** Else it is set down again at once.
- Raw iron is as before.

## Criteria (written before any counted run)

`NativeFurnaceStaysForGoldGameTests`, on 303 Sol's kept moment at tick 23,860 of e40c16 A. STAGED in all: the hour is held, stone lies under the recorded ground.

| Case | Role | Met when | Main | With it |
|---|---|---|---|---|
| GOLD | bar | its four gold are in its furnace, raw or smelted, within 1,200 ticks | red in at least 14 of 20 | 40 of 40 |
| NO_GOLD, STAGED | guard | no gold, its furnace beside it: it comes along within 300 | 18 of 20 or more | 40 of 40 |
| NIGHT, STAGED | guard | by night, its furnace beside it: along within 300, not down again for gold in the next 600 | 18 of 20 or more | 40 of 40 |
| LONG, STAGED | bar for the change only | as NIGHT, but by day and held for its gold since over 400 ticks | told | 40 of 40 |
| NO_FUEL, STAGED | bar for the change only | nothing that burns: not set down for gold in 600 ticks | told | 40 of 40 |
| IRON_FIRST, STAGED | bar for the change only | its furnace beside it, empty, as iron left it: the gold in it within 1,200 ticks | told | 40 of 40 |

IRON_FIRST was asked for with the furnace set down 1,000 ticks before. The hold no longer looks at the placing, so there is no age to stage.

LONG is the lead's guard "the smelting never begins". It can't be staged as a wait of 400: whatever keeps the loading from being given now ends the hold at once.

**Measured in the gate, not a bar:** over its six branch runs, how many holds ended without gold in the furnace within 400 ticks, and where the furnace was then. More than 1 in 10: to the lead first.

Then the classes that stand on the furnace, three times each against main, with their times, and a short gate.

**Mark (the lead's), first ten full games:** no player sets it down and takes it up empty more than 3 times with gold in its bag: done. One over 10: back. Golden boots no fewer than in e40c17.

## Tried so far, not counted

Main five times: GOLD red each time, set down 60 or 61 times in 2,400 ticks; LONG, NO_FUEL and IRON_FIRST red as well, the two guards met. With it, in the form that is counted but for one line, three times: all six met, GOLD with one placing. **Before any count the LONG case was changed twice:** it had called a furnace set down for raw iron found meanwhile a miss, and it is staged by the hold's own beginning now.

## The count: every bar met

On `bdc793d5a`, main at `2ba6daad4` with this class put in, two servers side by side.

| Case | Main, 20 | With it, 40 |
|---|---|---|
| GOLD | **0** | **40** |
| NO_GOLD (guard) | 20 | 40 |
| NIGHT (guard) | 20 | 40 |
| LONG | 0 | 40 |
| NO_FUEL | 0 | 40 |
| IRON_FIRST | 0 | 40 |

With it GOLD was met after 10 to 50 ticks, the furnace set down once in every play.

## The classes, three times: clean

130 of 130 each time on both sides. Seconds a class, the least and the most of three rounds:

| Class | Cases | With it | Main |
|---|---|---|---|
| `NativePortalCampaign` | 99 | 355 to 369 | 375 to 400 |
| `NativeOverworldGold` | 6 | 28 to 33 | 30 to 32 |
| `NativeNetherite` | 4 | 17 | 17 to 18 |
| `NativeFoodStock` | 6 | 13 to 14 | 14 |
| `NativeFurnaceTaken` | 4 | 10 to 12 | 11 to 12 |
| `NativeSmelter` | 1 | 10 | 10 |
| `NativeSmelt` | 5 | 4 to 6 | 7 to 9 |
| `NativeFurnaceWait` | 1 | 6 to 7 | 7 |
| `NativeTableLoop` | 3 | 2 to 3 | 3 |
| `NativeCastTable` | 1 | 1 | 1 |

The row's own lines came in none of them: no other class's player comes to the rule.

## The gate: passes, and says nothing of this row

Paired gate 52170101782 on `f7903890a` against main `2ba6daad4`, six runs a side: 118.3 failing scenes a run against 115.8, p 0.243, no death kind and none of the scenes run alone over a threshold.

**The row's line came in none of its branch runs,** so no furnace was held for gold there. The measure asked for (holds that ended without gold in the furnace within 400 ticks) has nothing to count. The ten full games are the first to show it: **read there, each hold's end and where the furnace was.** More than 1 in 10 without its gold: to the lead.

Main `ab824b7d4` (train 87) is merged in; the clash was the tracker's alone, and the change's own lines are as they were counted. The cases weren't played again on that merge here; #1185's CI plays them. A pass of the gate says no broad harm, not that the change helps.
