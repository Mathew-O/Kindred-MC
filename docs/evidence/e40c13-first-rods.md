# The first blaze rods, and why neither came home (e40c13, seed 303)

Date: 2026-12-22
Agent / branch: Claude (MODES on MOVEMENT), `claude/movement-1222-first-rods`, at the lead's word
Read: run 51159588607 (main `2fc0e752`), seed 303's console and the two death replays. **A read: no code, no test.**

**On times:** the console's clock runs about four times slower than the game's here. In game time Echo died 51 seconds after its rod; Sol died 112 seconds after its first and 32 after its third. Times below are game seconds, "0" the first rod.

## In short

- **One rule is missing before all others: do not stay by a blaze spawner when not fit to fight.** Sol stood by one for 28 seconds at 7.5 health and food 6, unable to heal, with three rods. Echo walked back to one the moment its hurt spell ended.
- **Nothing in the plan could have sent either home with its rods.** In the Nether it goes home when it has six rods *and* its pearls (or its pearl hunt has stalled), or when hurt and unfed. "Hurt" begins under 6 health; Sol was at 7.5.
- **F-25c6i3f3 would have changed neither.**
- **For Echo a second thing had to go wrong, and it is known:** on fire, its cover is cancelled over and over. 58 times in its last 19 seconds.

## 1 and 2. What happened, and by which rule

"Near" is blazes within 8 blocks, which the console gives at a fight's start and end. How many each could *see* is not logged. The replays give every blaze's place at the death only.

**Echo.** Armour 2 (a gold helmet), a stone sword, **no shield**, golden carrots. 217 blocks from its portal, at a spawner it knew.

| Time | Health / food | Near | What it did, and why |
|---|---|---|---|
| -37 | 20 / 20 | 0 | "A blaze in sight: its rod", fights; loses sight |
| -33 to -29 | 20 to 11 | 2, then 1 | Fights again and kills one. No rod picked up |
| -28 to -25 | 11 to 5.6, burning | 1 | Fights on; "Badly hurt" breaks it off under 6. **The hurt spell begins** |
| -25 to -19 | 5.6 | 1 | Cover (F-25c6i3), cancelled 18 times by the fire alarm; then backs off, down to Y 67 |
| -18 to -3 | up to 8.2 / 20 | 0 | **Works:** cover, rest, a meal. A blaze comes in to it |
| -3 to 0 | 8.2 | 1 | "Fight back", kills it unhurt. **Picks up 1 rod** |
| 0 to 14 | 8.2 to 16.8 | 0 | **Works:** rests behind cover and eats. The spell ends at 16 |
| 15 | about 17 | ? | **"Walk to the blaze spawner", at once** |
| 16 to 29 | 18.3 to 7.7 | 1, then 2 | Fights 255 ticks for one hit. Nothing breaks it off, as health is over 6 |
| 30 to 32 | 7.7 to 5.7 | 2 | Starts another fight at once; "Badly hurt". Second hurt spell |
| 32 to 51 | 5.7, 2.3, 4.2 | 1 at the start | Cover refused twice ("no effect or was obstructed"); rests in the open by the spawner; the alarm cancels it 58 times; one meal. **Dead** |

At its death three blazes were 5.2, 5.6 and 6.6 blocks off, and two fireballs in the air.

**Sol.** Armour 0, a stone sword, **a shield in its off hand**, nothing to eat. It came in at food 12 with an empty bag, 139 seconds before its first rod.

| Time | Health / food | Near | What it did, and why |
|---|---|---|---|
| -30 to -1 | 15 to 7.5 / 7 | 1 | Three fights with one blaze; kills it |
| 0 | 7.5 / 7 | 0 | **Picks up 1 rod** |
| 1 to 4 | 7.5 | 0 | "An enderman in sight: its pearl", fights it |
| 4 to 57 | 7.5 / 6 | 0, 1 | **Looks for more blazes** along the fortress; kills one unhurt |
| 57 to 63 | 7.5 | 1, 1 | Kills two more, at a spawner. One rod falls below, no walkable route to it |
| 64 to 80 | 7.5 | 0, 1 | **"Wait by the blaze spawner"**; kills a fifth. **Picks up 2 rods, three in all** |
| 81 to 109 | 7.5 | 0 | **"Wait by the blaze spawner"**, eight waits |
| 109 | 7.5 to 3.5 | **3** | Three come at once. One hit; "Badly hurt"; the hurt spell begins |
| 110 to 112 | 3.5 | 3 | Backs off, then "Withdraw out of the blaze's sight", 12 off, blazes 2.3 to 2.9 off all the way. **Dead** |

At its death three blazes at full health were 2.8 to 2.9 off. Its shield is not shown to have stopped anything.

**Did the withdraw and cover steps fire?** Yes, for both, each time health went under 6. Echo's first spell shows they can work. For Sol they came 2 seconds before the end, with three blazes in reach: no step from there was likely to save it.

## 3. Would F-25c6i3f3 have changed it?

**No.** It stops other work under way when the player is in a hurt spell with a blaze in sight and has decided to get away.
- **Echo:** once hurt, what ran was already cover or rest.
- **Sol:** its fight broke off by itself and the withdraw was running about half a second later. Its 110 seconds at 7.5 health were in no hurt spell.
- **The rods were not enough to turn either home.** One or three make no difference to the plan: it stays for six. So its other half, going home, never came up.

**F-25c4eq's outline would have,** in a way worth knowing: Sol came in at 12 with nothing, so it would not have been let in. It would have lived, and there would have been no three rods.

## 4. What a careful player would have done

- **Echo, with 1 rod at 8.2 health:** what it did, down out of sight, eat and heal. **Then not back to a spawner** with armour 2 and no shield, two fights having taken 9 and 5 health there. Away from the spawner for a lone blaze, or home for a shield and armour.
- **Echo at 7.7 with two near:** leave then, not start another fight.
- **Sol, with 1 rod at 7.5 health, food 7 and nothing to eat:** go home. Below 18 food it does not heal, so it is never going to be fitter than this.
- **Sol, with 3 rods:** go home without a doubt. Three rods make six eyes, which the plan's own `EYES_MIN` calls enough to find the stronghold. It had 28 quiet seconds to leave in.

## One rule missing, or several?

**One first, then two smaller.** In the order I would take them:

1. **Fit, or not by a spawner.** No walk to a spawner, wait by one, or look for more blazes unless health is 16 or more (where a hurt spell already ends). Below that: if it can heal (food in the bag, or 18 and over), it heals out of sight first; **if it cannot, it goes home, with whatever rods it has.** This is all of Sol's death. It would not have held Echo at 16.8.
2. **Rods in the bag are carried home sooner.** With three or more, home after the fight in hand; with one or two, home once a hurt spell has begun. This is what Echo's return to the spawner lacked. It costs a second trip, 217 to 315 blocks each way here.
3. **A fight with more than one blaze near breaks off well before 6 health.** Echo went from 18.3 to 7.7 in one fight for one hit.

**Known already, not new rules:** the fire alarm cancelling cover (reported from e40c10; an exemption was tried then and failed), and going in unarmoured and without a shield.

**What rule 1 would cost (read 2026-12-23): it is not built,** the lead agreeing. Fights with blazes in e40c12r and e40c13, by the health each was begun at; one player's starts under 600 ticks apart are one fight, rods are those picked up until 1,200 ticks after its last start, deaths within 2,400:

| Health as it began | Fights | Rods | Deaths |
|---|---|---|---|
| Under 16 | 6 | 3 | 3 |
| 16 or more | 8 | 1 | 3 (2 of them falls) |

The hurt fights won no fewer rods, and one of the six was the player's own choice: the others were fighting back, which the rule would not stop. 14 fights, all on seed 303; e40c14 adds two and no rod.

## Limits

Two deaths, one seed. Ticks between the lines that carry one are drawn straight, good to a second or two.
