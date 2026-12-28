# F-25c4gl: food and stone tools after a death (a chest at home); sizing first

Date: 2026-12-26
Agent / branch: Claude (FACTIONS A), at the lead's word; the trial on claude/f25c4gl-wake-kit-trial-1226 (`fa1eb961b`, trial only, never for merge)
Status: open, resting (2026-12-27): the kit trial missed both marks, and RUNNER 2's two counts missed theirs

**What it is for:** while game is at hand, a player puts by cooked meat and a spare stone sword and pickaxe in its own chest where it will wake. Waking with nothing after a death, it fetches them first, as a person does. The permission is F-25c6i10a's: only the player's own chest, only what it put in.

**Where it comes from:** in [the read of where the health goes](eval/health-before/README.md), 78 of 81 Overworld lives that ended badly hurt had nothing to eat. And in the lead's count, players with nothing in the bag died 0.77 an hour against 0.49 with food.

## Where players wake (the look, from the consoles; [wakes.py](eval/health-before/wakes.py))

main-t72c, t73 and t74 had 301 respawns. No console has a bed or spawn-point line, so every waking is at the world's spawn, scattered by the game's spawn radius.
- **From where it died:** median 120 blocks, quartiles 71 and 198. From where it last worked: 121, quartiles 72 and 199.
- **One player's wakings** (70 players who woke twice or more): the farthest two are a median **18 blocks apart**, quartiles 13 and 22. All within 64 for **69 of the 70**. They fall in 1 to 4 sixteen-block cells, mostly 2 or 3.
- **All three players' wakings in a game:** a median 21 blocks across, the most 170, over 30 games.

So a chest within about 20 blocks of the world's spawn is where every waking lands in nearly every game.

## The trial (the lead's terms; STAGED, never merged, never a ladder figure)

**The branch:** `fa1eb961b` = main `4e1099641` (train 76) plus one change in `PlayerRuntime.respawnNative`.
- **What it does:** at each waking after a death, 5 cooked beef, a stone sword and a stone pickaxe are put in the pack. That's the best a chest could do. They're credited to the item audit as `trial.wake-kit`, with one line each waking.
- **The switch:** off unless the evaluation scenario says `wakekit=on`, which is taken out before the scenario's parse and said once a run.
- **Checked:**
  - with it on, a first life gets nothing and a player killed twice gets the kit twice (a throwaway game test, not committed);
  - with it off, `NativeDeathConservationGameTests` passes 2 of 2.
  - It fails that class with it on, by design, so the branch is kept off CI and trains.

**The run:** RUNNER 2, ten full games (`goal=dragon; ticks=288000; cap=24; wakekit=on`, the ten ladder seeds) beside main-t76's own ten.

**The mark, set before the games:** over the ten seeds, deaths at most 70% of main-t76's, **or** stuck minutes (the four columns) at most 75% with deaths no higher.
- **Either:** an outline of the chest to the lead.
- **Neither:** it rests, and food after a death is not the lever.

## The result: it rests (2026-12-27, the lead's reading)

- **The kit trial missed both marks:** 108 deaths over the ten seeds against main-t76's 76 (the mark was at most 53), so neither the deaths mark nor the stuck-minutes mark (which needs deaths no higher) is met.
- **RUNNER 2's two counts** missed theirs as well.
- So food and stone tools after a death are not the lever, and no outline goes to the lead. A waking is no more dangerous than any other stretch: over forty games 34 of 286 wakings (12%) died again within 12,000 ticks, against 10.5% of all such stretches ([the e40c18 Overworld read](eval/e40c18-overworld.md)).
- **Remaining:** nothing until a new course points here; the row stays open, resting.
