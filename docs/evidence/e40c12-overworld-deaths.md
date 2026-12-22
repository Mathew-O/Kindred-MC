# The Overworld deaths of e40c12 and e40c12r (build 6927f5d8)

Date: 2026-12-22
Agent: Claude CENSUS 2, at the lead's word. Reading only: consoles, and the replays of e40c12r.
Data: e40c12's four seeds (branch `claude/corpus-data-e40c12-consoles-1222`, `ead3c863`) and e40c12r's 20261030 (Actions run
51097414666, artifact `e40-seed-20261030-1`).

41 Overworld deaths, 30 of them repeats: the player had died before, in any dimension.

## What the repeats share

- 26 of the 30 were at armour 0. At least 18 had no weapon; 2 more have no inventory recorded.
- **Twelve of those 20 are one seed's**, e40c12r's 20261030. RUNNER 2's split by player-hours (`overworld-deaths-by-stage.txt`
  on the same branch): unarmed in End: Prepare, 12 deaths in 2.2 hours there, against 3 in 5.4 on e40c12's four seeds.
- 13 came within 5 minutes of game time after the respawn. 23 by day, 7 at night.
- 15 were in End: Prepare: all at armour 0, 12 with no weapon, 2 not recorded, 1 with a stone sword.

## Causes, each repeat counted once (a judgement on the borderline ones)

| Cause | Deaths | Which |
|---|---|---|
| A food look kept from an earlier life, with no weapon seen (F-25c6k10) | 7 | r2026 Kindred #5, #8 to #13 |
| Hurt and out of food, looking for some (in MODES's food design) | 6 | 202 Kindred #2; 2026 Sol #2, Echo #2; r2026 Kindred #3, #6, Echo #6 |
| Night with nothing: out for flint or logs, or shot in its own shelter (#2) | 4 | r2026 Echo #2 to #5 |
| Its bed 84 deep, climbing out with nothing (F-25c6k8) | 4 | 202 Echo #2 to #5 |
| Off for gravel for flint | 3 | 101 Kindred #2; 202 Kindred #3, Sol #5 |
| Off for logs or its dropped items, no weapon | 2 | 101 Echo #2, #6 |
| None of these: a weapon held, on the plan's own work | 4 | 101 Echo #3, Kindred #3; 202 Sol #2; r2026 Kindred #14 |

**Kindred's six, ticks 243,324 to 255,254.** In every life from its second respawn on it set out for 60, 88, 11, "Explore for
animals, food before going through": `PortalRunCampaign.floorLook` was kept past a fight and past a death. In four of the six
(#9 to #12) a zombie at 54 or 55, 119 or 120, -24 attacked first, 3 to 4 wall seconds after it woke.

## The deaths

r2026 is e40c12r's 20261030; 2026 is e40c12's. "stone" and "iron" are swords; "?" is not recorded. Seconds are game seconds, with the
respawn's tick read between the nearest lines that carry one. "Off" is backing off.

| Game, player, death # | Tick | Killer | Stage | Armour | Weapon | Hunger | | s since respawn | Blocks from waking | Last 10 s |
|---|---|---|---|---|---|---|---|---|---|---|
| 101 Sol #1 | 24563 | Creeper | Iron | 6 | iron+stone | 11 | day | first | - | Fight creeper > Run from creeper > off creeper > off zombie |
| 101 Echo #1 | 31179 | Zombie | Iron | 6 | iron+stone | 13 | day | first | - | Fight zombie > off zombie |
| 101 Echo #2 | 36392 | Zombie | Wood | 0 | none | 16 | day | 260 | 133 | Off zombie > off zombie |
| 101 Kindred #2 | 88959 | Skeleton | End: Nether | 0 | stone | 17 | day | 1198 | 146 | Fight zombie > Cover from skeleton > off skeleton |
| 101 Echo #3 | 112337 | Zombie | Iron | 6 | stone | 17 | day | 3796 | 118 | Drop surplus cobblestone > Run from creeper > Drop surplus raw copper > Drop surplus dirt |
| 101 Kindred #3 | 127717 | Drowned | End: Nether | 0 | stone | 20 | day | 1937 | 157 | in deep water with no way out it can reach > heal before going on > Get out of the water: up for air |
| 101 Echo #6 | 259465 | Creeper | End: Prepare | 0 | none | 17 | day | 613 | 221 | Run from creeper > Hole up: back into the passage > Hole up: seal |
| 202 Kindred #1 | 94623 | Skeleton | Iron | 1 | stone | 13 | night | first | - | ? |
| 202 Sol #1 | 101930 | Zombie | Interrupted | 6 | bow+stone | 20 | day | first | - | Off zombie > Cover from zombie > Hole up: seal > heal before going on |
| 202 Kindred #2 | 107208 | Zombie | Iron | 0 | crossbow+stone | 17 | day | 628 | 92 | Climb for food: back > Fight zombie > off zombie |
| 202 Kindred #3 | 111632 | Skeleton | Wood | 0 | none | 16 | day | 220 | 161 | Cover from skeleton > Climb for food: back > off spider |
| 202 Echo #1 | 122737 | Zombie | Iron | 6 | bow+stone | 4 | night | first | - | Hole up: recover behind the wall > Drop surplus diorite > Drop surplus raw copper > Fight zombie |
| 202 Sol #2 | 147110 | lava | Obsidian | 6 | bow+stone | 20 | night | 2258 | 130 | stand beside lava > heal before going on |
| 202 Echo #2 | 166928 | Zombie | Wood | 0 | none | 17 | day | 2209 | 19 | Off skeleton > off skeleton > Run from creeper > Cover from skeleton |
| 202 Echo #3 | 208974 | Skeleton | Wood | 0 | none | 17 | day | 2101 | 16 | heal before going on > Hole up: recover behind the wall > Climb for food |
| 202 Echo #4 | 235477 | Zombie | Wood | 0 | none | 17 | day | 1324 | 13 | Fight zombie |
| 202 Echo #5 | 239858 | Zombie | Wood | 0 | none | 15 | day | 218 | 7 | Climb for logs: back > off zombie |
| 202 Sol #5 | 255137 | Creeper | End: Prepare | 0 | none | 20 | day | 584 | 23 | Walk to gravel > Get out of the water: to dry ground > Climb for logs: back |
| 2026 Sol #1 | 27216 | Creeper | Wood | 0 | stone | 4 | day | first | - | Climb for food: step up > Run from creeper > Fight creeper |
| 2026 Kindred #1 | 143680 | Skeleton | End: Prepare | 6 | iron+stone | 0 | day | first | - | Cut through south for animals > Cut through south for animals: advance > Cover from skeleton |
| 2026 Sol #2 | 156138 | fell | End: Nether | 6 | bow+iron+stone | 2 | day | 6445 | 69 | Explore west for animals > Drop surplus dirt > Drop surplus cobbled deepslate > Drop surplus cobblestone |
| 2026 Echo #1 | 168308 | Zombie | End: Nether | 6 | stone | 6 | day | first | - | To where it last saw game > off zombie > off zombie > Fight zombie |
| 2026 Echo #2 | 200042 | Skeleton | End: Nether | 6 | bow+iron+stone | 3 | day | 1586 | 92 | Run from creeper > off creeper > off creeper |
| 303 Kindred #1 | 196976 | Skeleton | Interrupted | 0 | none | 0 | day | first | - | Fight skeleton > Climb for food: back > off skeleton |
| r2026 Kindred #1 | 99633 | Creeper | Iron | 0 | stone | 4 | day | first | - | Cut through north for animals: advance > Explore north for animals > Run from creeper > Fight creeper |
| r2026 Echo #1 | 110662 | Zombie | End: Nether | 8 | iron+stone | 9 | night | first | - | Fight zombie > Drop surplus rotten flesh > Make a way to the portal: dig |
| r2026 Echo #2 | 113541 | Skeleton | End: Prepare | 0 | none | 17 | night | 143 | 1 | Wait for daylight |
| r2026 Echo #3 | 116459 | Skeleton | End: Prepare | 0 | none | 16 | night | 145 | 45 | Off skeleton > Dig in for the night > Cover from skeleton |
| r2026 Echo #4 | 117672 | fell | End: Prepare | 0 | none | 17 | night | 59 | 34 | Off zombie |
| r2026 Echo #5 | 119033 | Skeleton | End: Prepare | 0 | none | 16 | night | 67 | 17 | Off skeleton > off skeleton > Hole up: back into the passage |
| r2026 Kindred #3 | 145064 | Zombie | End: Nether | 0 | stone | 10 | day | 1179 | 76 | Off zombie > Explore west for animals > off zombie > Fight zombie |
| r2026 Kindred #5 | 173882 | Skeleton | End: Prepare | 0 | none | 5 | day | 1096 | 68 | Off skeleton > Climb for food: back > Cover from skeleton |
| r2026 Kindred #6 | 179798 | Skeleton | End: Prepare | 0 | none | 10 | day | 294 | 139 | Cover from skeleton > off skeleton > off skeleton |
| r2026 Kindred #8 | 243324 | Skeleton | End: Prepare | 0 | none | 15 | day | 731 | 73 | Cover from skeleton > off skeleton > Climb for food |
| r2026 Kindred #9 | 244082 | Zombie | End: Prepare | 0 | ? | 18 | day | 37 | 66 | Explore for animals (food look) > Mine logs > off zombie |
| r2026 Kindred #10 | 249694 | Zombie | End: Prepare | 0 | none | 9 | day | 279 | 58 | Fight skeleton > Fight zombie > off zombie > off skeleton |
| r2026 Kindred #11 | 250693 | Skeleton | End: Prepare | 0 | ? | 15 | day | 49 | 67 | Off zombie > off zombie |
| r2026 Kindred #12 | 252054 | Creeper | End: Prepare | 0 | none | 19 | day | 67 | 56 | Climb for logs > Run from creeper > off creeper |
| r2026 Echo #6 | 254464 | Phantom | End: Prepare | 0 | stone | 8 | night | 6770 | 105 | waiting for a feasible step |
| r2026 Kindred #13 | 255254 | fell, fleeing Zombie | End: Prepare | 0 | none | 20 | night | 158 | 95 | Run from creeper > off creeper > off zombie > off zombie |
| r2026 Kindred #14 | 275289 | Enderman | End: Nether | 0 | stone | 14 | day | 1001 | 74 | Fight skeleton > Fight enderman > Pick up food > Run from creeper |
