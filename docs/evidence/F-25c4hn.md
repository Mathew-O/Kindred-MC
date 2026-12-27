# F-25c4hn: the furnace stays down for the gold it was set down for

Claude (STRONGHOLD), 2026-12-27, at the lead's word. A child of F-25c4h; from [thirty games' stuck windows](eval/stuck-by-change/README.md).

**In plain terms:** a player puts its furnace down to smelt gold, takes it along again before it has used it, and puts it down again, for minutes on end. Now it smelts the gold first.

## What is seen

- **Thirty games (e40c16's two arms, e40c17): some 1,150 such swaps, 11 players.** 33.0 stuck minutes in nine windows, 7 players, 7 games.
- "Take workstations along" comes before what is taken on the way. It leaves an empty furnace down only for raw iron. The gold's smelting (F-25c6p8) sets the furnace down on one pass, and the next picks it up. F-25c7b closed the same shape for the table.

## Rule

- **An empty furnace is not taken along while the gold's loading is this pass's own to give,** for at most 400 ticks from its placing. One line a placing.
- **Only then.** The lead's rule was "while `overworldGold` says smelt". The first play showed its gap: with nothing to burn, the player was held to a furnace it couldn't load, went on with its work and left it behind, 1,655 ticks. The same would come by night, when nothing on the way is given, and with the loading set aside after a refusal.
- **With nothing to burn the furnace isn't set down for gold at all.** Main sets it down, finds no fuel and takes it up, on and on.
- **Taken along with its gold still in the bag, the gold is let be for 6,000 ticks.** Else it is set down again at once.
- Raw iron is as before.

## Criteria (written before any counted run)

`NativeFurnaceStaysForGoldGameTests`, on 303 Sol's kept moment at tick 23,860 of e40c16 A. STAGED in all: the hour is held, stone lies under the recorded ground.

| Case | Met when | Main | With it |
|---|---|---|---|
| GOLD | its four gold are in its furnace, raw or smelted, within 1,200 ticks | red in at least 14 of 20 | 40 of 40 |
| NO_GOLD, STAGED | no gold, its furnace beside it: it comes along within 300 | told | 40 of 40 |
| LONG, STAGED | the furnace set down over 400 ticks ago: along within 300, not down again for gold in the next 600 | told | 40 of 40 |
| NIGHT, STAGED | as LONG, just set down, by night | told | 40 of 40 |
| NO_FUEL, STAGED | nothing that burns: not set down for gold in 600 ticks | told | 40 of 40 |

LONG is the lead's guard "the smelting never begins". It can't be staged as a wait of 400: whatever keeps the loading from being given now ends the hold at once.

Then the classes that stand on the furnace, three times each against main, with their times, and a short gate.

**Mark (the lead's), first ten full games:** no player sets it down and takes it up empty more than 3 times with gold in its bag: done. One over 10: back. Golden boots no fewer than in e40c17.

## Tried so far, not counted

Main three times: GOLD red each time, set down 60 or 61 times in 2,400 ticks; LONG and NO_FUEL red too. With it three times: all five met, GOLD after some 15 ticks, one placing. **Before these plays the LONG case was changed once:** it had called a furnace set down for raw iron found meanwhile a miss.
