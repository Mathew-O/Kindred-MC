# Thirty games: every stuck window put to a cause

Claude (STRONGHOLD), 2026-12-27, at the lead's word. e40c16's two arms (`claude/corpus-data-e40c16-1227`) and [e40c17](e40c17-spells.md), ten games each: 2,439 stuck minutes, 81.3 a game. A read; no code, nothing played. [Every window as CSV](thirty-games.csv), [the sums](thirty_games.py).

**With every row in hand working wholly, 17 of 30 games are under 24 minutes; by half, 5 of 30.** Now it is 3. By batch, wholly: e40c16 A 5 of 10, B 7, e40c17 5. **The four causes proposed below bring it to 22 of 30 wholly (A 8, B 8, e40c17 6), and to no more than 5 by half.** So the bar of 7 in 10 needs nearly all of it to work nearly wholly.

"Reached" is as on e40c17's page: the row's rule held in that window, and the whole window is then taken as gone. An upper bound; a freed player may be held by the next thing.

## By game

| Batch | Seed | Now | All rows, wholly | By half | Wholly, and the four below |
|---|---|---|---|---|---|
| e40c16 A | 20261030 | **12.0** | **3.0** | **7.5** | **3.0** |
| e40c16 A | 606 | 47.2 | **19.6** | 33.4 | **9.4** |
| e40c16 A | 707 | 48.5 | **21.0** | 34.8 | **21.0** |
| e40c16 A | 404 | 51.3 | **19.2** | 35.2 | **8.5** |
| e40c16 A | 8675309 | 51.7 | 29.3 | 40.5 | **12.2** |
| e40c16 A | 31102026 | 61.9 | 41.2 | 51.5 | **17.8** |
| e40c16 A | 101 | 65.1 | 42.6 | 53.8 | 42.6 |
| e40c16 A | 303 | 71.3 | **22.3** | 46.8 | **16.3** |
| e40c16 A | 202 | 207.0 | 38.4 | 122.7 | 35.4 |
| e40c16 A | 505 | 430.5 | 69.3 | 249.9 | **19.0** |
| e40c16 B | 31102026 | 27.1 | **3.1** | **15.1** | **3.1** |
| e40c16 B | 606 | 35.7 | **23.7** | 29.7 | **23.7** |
| e40c16 B | 303 | 36.3 | **9.3** | **22.8** | **6.3** |
| e40c16 B | 20261030 | 39.0 | **13.2** | 26.1 | **13.2** |
| e40c16 B | 101 | 59.3 | **3.4** | 31.3 | **3.4** |
| e40c16 B | 707 | 59.3 | **13.3** | 36.3 | **7.3** |
| e40c16 B | 404 | 78.8 | 42.7 | 60.8 | 39.4 |
| e40c16 B | 202 | 98.1 | 64.5 | 81.3 | 64.5 |
| e40c16 B | 505 | 115.9 | 32.6 | 74.2 | **11.6** |
| e40c16 B | 8675309 | 164.3 | **21.1** | 92.7 | **21.1** |
| e40c17 | 303 | **17.2** | **3.0** | **10.1** | **3.0** |
| e40c17 | 101 | **19.1** | **10.1** | **14.6** | **6.3** |
| e40c17 | 707 | 33.0 | 27.0 | 30.0 | 27.0 |
| e40c17 | 31102026 | 38.2 | **23.2** | 30.7 | **19.2** |
| e40c17 | 404 | 44.4 | **11.4** | 27.9 | **11.4** |
| e40c17 | 202 | 44.7 | 26.6 | 35.7 | **17.6** |
| e40c17 | 8675309 | 57.6 | **22.0** | 39.8 | **18.0** |
| e40c17 | 20261030 | 63.3 | 27.3 | 45.3 | 27.3 |
| e40c17 | 505 | 81.3 | 35.7 | 58.5 | 35.7 |
| e40c17 | 606 | 279.8 | 42.2 | 161.0 | 38.3 |
| **A game** | | **81.3** | **25.4** | **53.3** | **19.4** |
| **Under 24** | | **3** | **17** | **5** | **22** |

Several stand within 3 minutes of the line: e40c16 A 303 (22.3) and 707 (21.1), B 606 (23.7) and 8675309 (21.0), e40c17 31102026 (23.2) and 8675309 (22.0). One more stay puts any of them over.

## What the rows in hand reach: 1,678 minutes

| Row | Minutes | | Row | Minutes |
|---|---|---|---|---|
| F-25c4eo6 | 267.5 | | F-25c4eo5 | 46.6 |
| F-25c4fp | 252.2 | | F-25c4hc | 43.0 |
| F-22c228 | 200.4 | | F-25c6k48 | 36.0 |
| F-22c233 | 189.6 | | F-25c6k40 | 26.4 |
| F-25c4ea5 | 162.0 | | F-25c6k35 | 11.1 |
| F-25c4gz | 151.9 | | F-25c4gb | 6.0 |
| F-25c6k45 | 144.7 | | F-25c4gc | 3.0 |
| F-25c4bi2 | 78.0 | | F-25c6k33 | 3.0 |
| F-25c6k24c | 56.2 | | | |

- **Two of these are one player each:** F-22c228's 200.4 are e40c16 A's 505 Sol, F-22c233's 189.6 e40c17's 606 Sol, each lost to its game.
- **e40c16 is an older build** (train 80 with #1058). A row landed since counts as in hand there.
- **e40c16 B is the trial that holds a player for its kit** (F-25c4gt), so its minutes before the Nether are more than main's.
- F-25c4ea5 is taken whole; on e40c17 some 78 % really went, the rest is waiting near the sky.
- **F-25c6k40** acts at 14 health or more, with a weapon and a shield. A 202 Kindred and B 404 Sol had both; their health in those windows is in no line. If it was lower, these 26.4 go back to the walled causes below.

## What nobody has: 710 minutes

The other 51 of the 2,439 are circles too short to be a window; they count as left.

| Cause | Minutes | Windows | Players | Games | Games more under 24, wholly / by half |
|---|---|---|---|---|---|
| Slow work, or many short things: no one fault | 142.4 | 44 | 33 | 23 | 3 / 0 |
| **1. Its dig down to its own portal given up, no way there left** | **77.9** | 7 | 5 | 4 | 2 / 0 |
| About the fortress or on its way home for food, no way that holds: several faults | 61.3 | 12 | 8 | 6 | 1 / 0 |
| Looks round for a way on, in the Nether | 50.1 | 4 | 4 | 4 | 0 / 0 |
| In the water and out again (F-25c4eo7/8's kind, no code yet) | 38.6 | 9 | 7 | 6 | 0 / 2 |
| **2. Waits above a hoglin, again and again for the same one** | **36.0** | 7 | 4 | 3 | 2 / 0 |
| **3. Sets a furnace down and takes it along again** | **33.0** | 9 | 7 | 7 | 1 / 0 |
| **4. Recovers behind its own wall, where it can't heal** | **31.8** | 7 | 7 | 7 | 1 / 0 |
| Behind its wall, a mob outside | 28.5 | 4 | 2 | 2 | 1 / 0 |
| Looks about and turns back on its own ground | 27.0 | 8 | 7 | 5 | 1 / 0 |
| Held for food, near the surface or by day | 27.0 | 6 | 5 | 5 | 2 / 0 |
| Its look for food and its way back take turns (F-25c4hh, rests) | 24.0 | 8 | 4 | 2 | 2 / 0 |
| Waits for the team's portal | 24.0 | 5 | 4 | 4 | 0 / 0 |
| Digs itself in for the night, on and on | 20.6 | 4 | 4 | 4 | 0 / 0 |
| A block it can't set, its edge underfoot | 18.0 | 3 | 1 | 1 | 1 / 0 |
| On its own long way back, begun again and again | 15.0 | 5 | 4 | 4 | 0 / 0 |
| Fishes | 15.0 | 5 | 3 | 3 | 0 / 0 |
| At the fortress: hoglin, piglin and no step by turns | 14.7 | 1 | 1 | 1 | 1 / 0 |
| Five smaller ones | 25.6 | 7 | | | |

Each cause's last column is alone, on top of all rows.

**A row is 30 minutes in at least 3 games** (the lead). Eight lines meet the number. Four are not proposed: slow work and the fortress line are many faults under one name; the water has its rows; and of "looks round" 30.0 of the 50.1 are one player, B's 202 Kindred at tick 249400, by the fortress' deck. The other three had other grounds (the lava sea; every heading seen out).

**The four asked for by name:**

- **Shut in by a zombie at 1 health, nothing to eat, 23.2:** no second player in thirty games. Proposal 4 speaks to its cause, not to its window.
- **Out of a hoglin's reach, its edge underfoot, 18.0:** 505 Sol alone; none in e40c16's twenty games.
- **Recovers behind its own wall, 15.7:** now 31.8 in 7 games. Proposal 4.
- **Its own long way back begun again and again, 15.0:** none in e40c16's twenty games.

## 1. A portal it can no longer get down to is no goal any more

- **What happens.** Its lit portal is some 90 to 110 below. The dig down is out, and what is left is "Walk to the portal", "Make a way to the portal" and "Climb to find another way", in turn, for good. A's 505 Kindred did it for 46 minutes on end.
- **Two reasons it is out.** Refused over water and every farther start failed: A 505 Kindred 50.3, A 404 Sol 3.9. No pickaxe: A 31102026 Echo 14.4 and Kindred 6.1, their packs in the kept moments hold none. B 404 Kindred's 3.3 are a third thing: the dig is left at 12.1 blocks across and begun again at 11.7. **Neither of the two alone is in 3 games.** What they share is that nothing ends the walk.
- **The spot.** `StrongholdLeg.descentRefused` and the farther starts' "given up for the portal" set the dig aside, not the portal. With no pickaxe `descentRefused` doesn't count at all (F-25c6k6). The climb is `PortalRunCampaign`'s last resort, "no way on from here".
- **Proposal.** With the dig out by either reason and three such rounds with nothing gained, that portal is no goal for this life. Its plan then goes on as for a player with no portal: a pickaxe first if it has none, then a teammate's portal or a new one.
- **Risk.** A new portal takes long where one more dig might have done. F-25c6k24c comes first and takes the drops (56.2 minutes); this is for what it leaves.
- **Kept moment:** e40c16 A, 505, `Kindred-199800`; with no pickaxe, 31102026, `Echo-259400`.

## 2. A hoglin given up is not climbed from again

- **What happens.** It pillars out of a hoglin's reach and waits 1,800 ticks with the hoglin near and out of its strike. It gives that up and goes on; 1,800 ticks later the same hoglin sends it up again. "Treed spell given up" 40 times in thirty games, 20 of them B's 505 Sol, who had no weapon for some.
- **The spot.** `PortalRunCampaign`, "treed spell given up": `ignoredFoes.put(hoglin, lastTick + TREED_GIVE_UP)`. The hoglin is let be for as long as the wait was, and then it is new.
- **Proposal.** Given up once, the same hoglin sends it up again only if it has hit the player since or comes within its strike. **This is F-25c6p9's commit 2, which rests; I'd bring that back, not file another.**
- **Risk.** A hoglin that does come after all hits hard. Hits and deaths by a hoglin once given up are counted beside it.
- **Kept moment:** e40c16 B, 505, `Sol-97640`.

## 3. The furnace stays while there is gold to smelt in it

- **What happens.** With four raw gold or more it sets its furnace down to smelt them, for golden boots (F-25c6p8). On the next pass it takes the furnace along again, still empty, and then sets it down again. Some 1,150 times in thirty games, 11 players: A 908, B 93, e40c17 151. About 41 minutes of it in all; the stuck clock shows 33.
- **The spot.** `PortalRunCampaign.pickUpWorkstation` leaves a furnace only for `RAW_IRON`. It is asked before `followUps.onTheWay`, which wants the smelting (`FollowUps`, "smelt"). It is the shape F-25c7b closed for the table.
- **Proposal.** The furnace is not taken along while that same rule says "smelt": the four gold's worth in the pack, no more. Bounded as the table's is, at 400 ticks.
- **Risk.** Small. A furnace left behind where the smelting never begins; the bound is for that.
- **Kept moment:** e40c16 A, 303, `Sol-23860` (raw gold, furnace and iron pickaxe in its pack). The cheapest of the four, and the plainest fault.

## 4. No rest behind the wall where a rest heals nothing

- **What happens.** Walled in, the mob gone, it waits "to recover", up to 2,400 ticks. Under 18 food nobody heals. By the nearest lines and moments, six of the seven windows were under 18; e40c17's 101 Kindred ate and went from 19 to 17.
- **The kept moments show it.** 23 of them have such a rest just behind them; 19 are under 18 food, none of the 19 with anything to eat. Three players were kept twice with their health not moved: A's 606 Kindred 11.9 and 11.9 after 7,180 ticks, B's 505 Echo 10.8 after 7,540, B's 8675309 Echo 12.8 after 5,060.
- **More than the clock shows.** 2,245 such rests of 4 seconds in thirty games, 150 minutes. In 69 of those its food was said within five minutes before and was under 18; for most of the others no line says.
- **The spot.** `PortalRunCampaign`, "Hole up: recover behind the wall". The same method already refuses a rest in the open for this very reason (`unhealing`, F-22c134a1); behind a wall it doesn't ask.
- **Proposal.** Nothing after it, under 18 food and nothing to eat: no rest. It goes on with its plan, whose next step is then its errand for food. With something to eat it eats first, and rests as now.
- **Risk.** It leaves its wall hurt, and the mob may not be far. So only once none is after it and none within 16; deaths within a minute of it are counted against main's.
- **Kept moment:** e40c16 A, 606, `Kindred-232260`.

## Which first

3, then 4: small, plain in the code, seven games each. Then 2, which has its row. 1 has the most minutes, but 46 of its 78 are one stay; I'd wait for F-25c6k24c and look at what is left.

## How far to trust it

- One cause a window, by its longest part. The causes are my reading of the goal lines and what the console says beside them; 29 windows with no clear shape are in "slow work".
- e40c16 was sorted by e40c17's rules, and every window left over by them was read by hand.
- **Corrections to e40c17's page, taken in here:** 202 Sol's "two steps undo each other" (98560 and 114800, 6.0 minutes) is F-25c4gb's row, so 202 ends at 26.6 and not 32.6. "Its climb by hand and its own way back" is F-25c6k48 now and F-25c4ea5 is a row in hand, so more is reached here than there.
- A moment kept in a window is not a fixture: a scene cut from one is STAGED and says so.
