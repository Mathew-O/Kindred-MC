# e40c14's 86 deaths, one row each

Claude (RUNNER 2), 2026-12-23, at the lead's word. Build `7e487ead`, ten seeds. **Readings of the log, not replays with a fix in.** "Can't
say" is where the log does not settle it. Cut as [e40c13's](../e40c13-2fc0e75/deaths.md): the same columns and the same rules.

- **Health** is the last the log gives at least a game minute (1,200 ticks) before the death, with how many game seconds before it that
  was; `?` where none is given since the player's last death. **Food** is about a minute before, then at death.
- **Armour, shield** are at the death. **Bag** is what it held that can be eaten; `?` where the death left no replay (11 here, 2 in e40c13).
- **The fixes asked about** are the ones the [card](card.md) lists, none of them in this build.

| | None | Likely | Can't say | All |
| --- | --- | --- | --- | --- |
| Nether | 17 | 4 (F-25c6p3 3, #812 1) | 12 | 33 |
| Overworld | 35 | 1 (Water 2) | 17 | 53 |
| **Both** | **52** | **5** | **29** | **86** |

e40c13: 50, 7 and 20 of 77, against its own list.

## The Nether: 33

| Seed, player, tick | It | Health | Food | Armour, shield | Bag | What it was doing | Would a fix have changed it? | Cause |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 101 Kindred 218482 | tried to swim in lava | ? | 20, 20 | 0, none | beef 2 chicken 1 porkchop 1 | walking west for a fortress; fell about 10 into lava | none | A |
| 101 Kindred 268172 | discovered the floor was lava | 16.2 (340s) | 20, 19 | 0, none | mutton 3 porkchop 4 | the same, 10 blocks off, its next life; fell about 11 onto magma and stayed on it | none | A |
| 303 Echo 103833 | was doomed to fall | ? | ?, 20 | 6, shield | cooked_porkchop 4 porkchop 3 beef 2 cooked_mutton 3 | its bridge ran it into lava; alight, it went off the edge and fell 31 | none | A |
| 404 Echo 268938 | tried to swim in lava | 4.8 (76s) | 1, 0 | 0, none | none | walking home at 4.8 health, food 0; touched lava on its way | can't say (F-25c6n9) | A |
| 606 Echo 52626 | tried to swim in lava | 6.7 (62s) | 6, 6 | 6, shield | none | walking north for a fortress; fell about 11 into lava | none | A |
| 8675309 Kindred 118624 | tried to swim in lava | 20 (1532s) | 19, 10 | 6, shield | rotten_flesh 1 chicken 2 | walking south for a fortress; about 9 down into lava | none | A |
| 101 Kindred 175392 | was slain by Magma Cube | 4.5 (969s) | 9, 4 | 6, shield | none | walking home for food at 2.2 health; a magma cube reached it | none | B |
| 101 Echo 199292 | was slain by Magma Cube | 20 (60s) | 20, 17 | 6, shield | none | three fights with magma cubes in 13 s, each begun with none within 8; 20 to 3.3 | #812, likely | B |
| 606 Kindred 84922 | was slain by Magma Cube | 20 (1722s) | 19, 17 | 6, shield | cooked_chicken 1 | magma cubes, 2 then 4, on the same ground | can't say (#812) | B |
| 606 Echo 101032 | was slain by Magma Cube | 10.5 (90s) | 18, 16 | 0, none | none | magma cubes, 4, on the same ground | can't say (#812) | B |
| 606 Sol 154437 | was slain by Magma Cube | 20 (62s) | 19, 16 | 6, shield | porkchop 3 | magma cubes, 2 then 5, on the same ground | can't say (#812) | B |
| 606 Kindred 176897 | was slain by Enderman | 17 (62s) | 20, 20 | 6, none | beef 1 | on the same ground: cubes to 10.2 health, then an enderman for its pearl | can't say (F-25c6i11, #812) | B |
| 606 Sol 197421 | was slain by Magma Cube | 2.5 (69s) | 6, 6 | 0, none | none | a magma cube at 6.5 health; it followed it to its portal | can't say (#812) | B |
| 606 Echo 203466 | was slain by Magma Cube | 14 (97s) | 2, 2 | 0, shield | none | a magma cube 4 off as it came out of its portal: 14 to 2 | none | B |
| 202 Kindred 280865 | was slain by Piglin | 17 (86s) | 17, 16 | 0, none | rotten_flesh 3 chicken 1 | "Fight piglin" first: 20 to 5 | F-25c6p3, likely | C |
| 20261030 Sol 236193 | was slain by Piglin | 10.4 (2572s) | 13, 12 | 0, none | none | "Fight piglin" first: 13.4 to 3.4, then a back-off | F-25c6p3, likely | C |
| 303 Kindred 131091 | tried to swim in lava to escape Piglin | 20 (1029s) | 20, 11 | 6, shield | spider_eye 1 | "Fight piglin" first on a ledge: 20 to 11.4, then down 7 into lava | can't say (F-25c6p3) | C |
| 303 Echo 207134 | was slain by Piglin | 6 (860s) | 16, 20 | 0, none | mutton 1 porkchop 4 | "Fight piglin" first: 20 to 5, then again | F-25c6p3, likely | C |
| 505 Kindred 185977 | tried to swim in lava | 20 (61s) | 20, 20 | 6, shield | beef 2 cooked_chicken 2 | a pack of piglins at 20 health for a minute; then 10 down into lava | can't say (F-25c6p3) | C |
| 404 Kindred 72777 | was shot by Skeleton | 3.9 (62s) | 1, 0 | 8, shield | none | walking home for food at 3.9 health, food 0; a skeleton | none | D |
| 404 Echo 133904 | was shot by Skeleton | 7.5 (292s) | 20, 16 | 6, none | none | walked in at 20 health; two skeletons, 20 to 4.3 | none | D |
| 707 Echo 257523 | was shot by Skeleton | 4.3 (61s) | 8, 7 | 0, none | spider_eye 1 | walking home for food; skeletons, 9.8 to 4.3 | none | D |
| 202 Echo 184045 | was slain by Hoglin | 7.1 (150s) | 5, 5 | 6, shield | none | 7.1 health, came off its pillar's edge to strike a hoglin (F-25c6f, then E-07e5) | none | E |
| 202 Sol 280354 | tried to swim in lava to escape Piglin | 2.9 (2957s) | 5, 5 | 6, shield | ? | 45 minutes, most of it behind cover from a blaze; a hoglin came, it jumped down 7 into lava | none | E |
| 20261030 Kindred 264449 | was slain by Hoglin | 8.4 (235s) | 6, 5 | 6, shield | none | backing off from a hoglin, two pillars stopped by it | none | E |
| 404 Sol 93289 | tried to swim in lava to escape Hoglin | 8 (160s) | 16, 14 | 6, shield | none | backed off from a hoglin at 1.5 health, off an edge, 11 down into lava | none | E |
| 505 Echo 76520 | was slain by Hoglin | 17.8 (1294s) | 20, 19 | 6, shield | ? | treed by a hoglin for 1,800 ticks, gave that up and set off; the hoglin had it | none | E |
| 303 Sol 142975 | was slain by Wither Skeleton | 10.7 (129s) | 3, 3 | 6, shield | none | fought a blaze at 10.7 health, a wither skeleton beside it | none | F |
| 303 Echo 269090 | withered away while fighting Wither Skeleton | 20 (219s) | 20, 20 | 0, none | beef 1 chicken 2 | walking along the fortress (F-25c6n8); a wither skeleton: 20 to 5.3 in one fight | none | F |
| 20261030 Sol 162701 | burned to death | 6 (90s) | 6, 5 | 6, shield | none | alight at its own portal's edge, stepped in, burned inside it at 3.4 health | can't say (F-25c6n5d): 160 ticks of burn left | G |
| 20261030 Kindred 189232 | burned to death | 9.5 (65s) | 0, 0 | 6, shield | none | alight at the same portal's edge, fire at its south side, 2.7 health | can't say (F-25c6n5d): 160 ticks of burn left | G |
| 20261030 Echo 163734 | tried to swim in lava to escape Ghast | 12.6 (361s) | 6, 6 | 6, shield | none | above the lava sea, a ghast about; went in | can't say |  |
| 8675309 Sol 104953 | was fireballed by Ghast | 5.3 (96s) | 4, 4 | 8, shield | none | lava beside it, then 5.3 health and no food for 20 s; a ghast | can't say (F-25c6i13) |  |

**By cause:**

- **A. Its own walk, over an edge or into lava: 6** (e40c13: 3). Four fell 9 to 11 blocks, three into lava and one onto magma: too deep for
  F-25c6n9, which looks from one block below a jump's landing to two above. 303 Echo bridged into lava, and 404 Echo touched it walking home.
- **B. Magma cubes: 8** (e40c13: 4, all by lava). Seven were slain by them outright, where e40c13 had none. **Six of the eight are on 606,**
  whose portal stands by a basalt pocket at about -4, 78, -37: 4 died in it, among 2 to 6 cubes, and 2 more at or by the portal. **A seventh
  606 death, Echo 52626, is a fall into lava at the same pocket.** Kindred and Echo each died at it twice.
- **C. Piglins, "Fight piglin" first: 5** (e40c13: 7 by piglins). Three slain, two ended in lava. F-25c6p1 stops a walk toward
  a piglin, not a fight.
- **D. Skeletons, two on the walk home: 3** (e40c13: none).
- **E. Hoglins: 5** (e40c13: 2). In 202 Echo's last fight #854's rule acted: it struck from the ground, an edge behind it. The hoglin still won.
- **F. By the fortress, wither skeletons: 2.**
- **G. Alight at their own portal: 2,** both 20261030, both at 22, 38, 11, 26,500 ticks apart. Something burned at that portal's edge.

## The Overworld: 53

**Soon after another:** `yes` if the player had died in the 24,000 ticks (20 game minutes) before, `first` for its first death. 16 yes, 25 no, 12
first (e40c13: 18, 21, 13).

| Seed, player, tick | Soon after another | It | Health | Food | Armour, shield | Bag | Its last errand before the fight | Would a fix have changed it? |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 202 Kindred 207959 | no | was slain by Spider | 8.4 (75s) | 5, 4 | 0, shield | none | looking for food, hurt | none |
| 31102026 Sol 266874 | first | was shot by Skeleton | 6.5 (1020s) | 16, 7 | 6, shield | none | looking for food, hurt | none |
| 404 Kindred 147829 | no | was slain by Zombie | 8.5 (739s) | 17, 15 | 0, none | spider_eye 2 | looking for food, hurt | can't say (#841): no pickaxe, below ground |
| 404 Echo 214741 | no | fell off some vines | 3.1 (111s) | 2, 6 | 6, shield | none | looking for food, hurt | can't say (#874) |
| 404 Sol 219554 | no | was slain by Enderman | 4.2 (1150s) | 6, 4 | 0, none | ? | looking for food, hurt | can't say (#874) |
| 404 Kindred 238228 | no | was shot by Skeleton | 3.7 (1311s) | 1, 0 | 0, shield | none | looking for food, hurt | can't say (#874) |
| 404 Kindred 270960 | no | was blown up by Creeper | 9 (795s) | 13, 12 | 0, none | none | looking for food, hurt | can't say (#841): no pickaxe, below ground |
| 606 Kindred 197869 | yes | was blown up by Creeper | 3 (613s) | 7, 9 | 0, none | none | looking for food, hurt | none |
| 606 Echo 221230 | yes | fell from a high place | 5.8 (376s) | 16, 11 | 0, none | none | looking for food, hurt | can't say (#874) |
| 606 Sol 243986 | no | was shot by Skeleton | 1.1 (1269s) | 14, 10 | 0, none | spider_eye 1 | looking for food, hurt | can't say (#874) |
| 606 Sol 265844 | yes | was shot by Skeleton | 5.5 (816s) | 17, 15 | 0, none | none | looking for food, hurt | can't say (#874) |
| 707 Sol 98491 | no | was slain by Spider | 11.9 (483s) | 11, 9 | 6, shield | none | looking for food, hurt | none |
| 707 Kindred 104186 | no | was shot by Skeleton | 6 (253s) | 3, 1 | 0, shield | spider_eye 2 | looking for food, hurt | none |
| 707 Echo 128277 | first | was killed by Witch using magic | 5.9 (284s) | 15, 12 | 6, shield | none | looking for food, hurt | none |
| 707 Echo 168106 | no | was blown up by Creeper | 11 (453s) | 6, 5 | 0, none | none | looking for food, hurt | none |
| 707 Kindred 202542 | no | was blown up by Creeper | 5.5 (944s) | 9, 4 | 6, shield | none | looking for food, hurt | can't say (#874) |
| 707 Sol 222995 | no | was slain by Spider | 5.1 (929s) | 0, 0 | 6, shield | none | looking for food, hurt | none |
| 707 Sol 244532 | yes | was slain by Zombie | ? | 15, 8 | 0, none | ? | looking for food, hurt | none |
| 8675309 Echo 220043 | no | hit the ground too hard | 9.7 (117s) | 5, 4 | 6, shield | none | looking for food, hurt | can't say (#874) |
| 8675309 Kindred 227724 | no | was shot by Skeleton | 1.9 (1738s) | 12, 2 | 0, none | none | looking for food, hurt | can't say (#874) |
| 8675309 Kindred 243100 | yes | fell from a high place | 20 (63s) | 20, 16 | 0, none | none | looking for food, hurt | none |
| 303 Echo 144685 | no | was shot by Skeleton | 17.5 (1339s) | 20, 20 | 0, none | chicken 3 porkchop 2 | resting, hurt, in the open by its portal | can't say (#867) |
| 202 Echo 224090 | no | was shot by Skeleton | 5.5 (172s) | 11, 10 | 0, none | ? | getting out of the water | none |
| 505 Sol 14926 | first | was slain by Zombie | ? | ?, 17 | 0, none | beef 2 | getting out of the water | none |
| 505 Kindred 41384 | no | was slain by Zombie | ? | ?, 17 | 0, shield | porkchop 4 beef 1 | getting out of the water | none |
| 8675309 Sol 109514 | yes | drowned | 15.8 (67s) | 17, 16 | 0, none | none | getting out of the water: dug upward until it drowned | Water 2 (STRONGHOLD), likely |
| 8675309 Kindred 156157 | no | was shot by Skeleton | 13.5 (248s) | 2, 1 | 0, none | none | getting out of the water | none |
| 8675309 Sol 277290 | no | was doomed to fall by Spider | 5 (67s) | 11, 9 | 0, none | none | getting out of the water | none |
| 404 Sol 123711 | no | was slain by Zombie | 10.2 (634s) | 11, 9 | 0, none | ? | the next Nether trip's kit | none |
| 606 Echo 113644 | yes | was slain by Cave Spider | 17.5 (265s) | 20, 14 | 0, none | spider_eye 3 | the next Nether trip's kit: iron for a shield | can't say (F-25c6k7b) |
| 8675309 Sol 147675 | no | was slain by Zombie | 15.7 (202s) | 12, 11 | 0, none | rotten_flesh 1 potato 1 | the next Nether trip's kit: iron for a shield | can't say (F-25c6k7b) |
| 707 Kindred 21627 | yes | was slain by Zombie | ? | 17, 16 | 0, none | none | the night | can't say (#867) |
| 202 Echo 266175 | no | was slain by Spider | ? | ?, 6 | 0, none | ? | the walk to its portal | none |
| 31102026 Kindred 277344 | first | was shot by Skeleton | 20 (159s) | 20, 16 | 6, shield | none | the walk to its portal: up for logs | can't say (#841): no pickaxe, below ground |
| 505 Kindred 250663 | no | fell from a high place | 9 (445s) | 11, 10 | 0, none | none | the walk to its portal | none |
| 606 Echo 156838 | no | was slain by Zombie | 19.2 (2204s) | 20, 9 | 0, none | ? | the walk to its portal | none |
| 606 Echo 258983 | no | was slain by Zombie | 7.5 (76s) | 7, 6 | 0, none | none | the walk to its portal | none |
| 101 Echo 5409 | first | was slain by Zombie | ? | ?, 17 | 0, none | porkchop 3 | going for iron or coal | none |
| 101 Echo 12445 | yes | was slain by Spider | ? | 17, 16 | 0, none | porkchop 2 rotten_flesh 2 | going for iron or coal | none |
| 202 Kindred 24710 | first | was doomed to fall by Zombie | 16.7 (236s) | 20, 20 | 6, shield | cooked_chicken 1 rotten_flesh 1 | going for iron or coal | none |
| 404 Echo 24051 | first | fell from a high place | ? | ?, 15 | 0, shield | none | going for iron or coal | none |
| 505 Kindred 13326 | first | was shot by Skeleton | 15.8 (368s) | 20, 20 | 0, shield | ? | going for iron or coal | none |
| 707 Kindred 11705 | first | was slain by Zombie | ? | ?, 17 | 0, shield | rotten_flesh 1 | going for iron or coal | none |
| 707 Sol 41065 | first | was slain by Zombie | 7 (130s) | 3, 2 | 6, shield | none | going for iron or coal | none |
| 101 Kindred 15272 | first | was shot by Skeleton | 19 (116s) | 20, 15 | 6, shield | none | flint, or food for the trip | none |
| 202 Kindred 230876 | yes | was slain by Zombie | ? | 4, 17 | 0, none | mutton 1 | flint, or food for the trip | none |
| 505 Kindred 188998 | yes | was doomed to fall by Skeleton | ? | ?, 20 | 0, none | none | flint, or food for the trip | none |
| 707 Sol 229341 | yes | was slain by Zombie Villager | 7.3 (69s) | 16, 15 | 0, none | none | flint, or food for the trip | none |
| 8675309 Echo 81802 | first | was shot by Skeleton | 6 (2210s) | 17, 17 | 6, shield | rotten_flesh 4 potato 1 | the portal's cast | none |
| 707 Echo 141297 | yes | was slain by Spider | 19 (192s) | 14, 14 | 6, shield | ? | picking up its furnace | none |
| 707 Kindred 32232 | yes | suffocated in a wall | 11.3 (61s) | 19, 17 | 0, none | none | dug gravel, buried by it | none |
| 8675309 Kindred 244193 | yes | was slain by Zombie | ? | ?, 14 | 0, none | ? | what it dropped at its death | none |
| 8675309 Sol 149934 | yes | was slain by Zombie | ? | 11, 16 | 0, none | none | a weapon first (F-25c6k11) | can't say (#840): it woke at Y 22 |

- **Looking for food, hurt: 21,** in about 7.7 player-hours of it (e40c13: 15 in about 6.1, counted the same way).
- **Getting out of the water: 6** (e40c13: 11). One drowned digging upward.
- **The next Nether trip's kit: 3,** in about 9.4 player-hours (e40c13: 6 in about 6.2). All three had no armour.
- **Falls: 9 of the 53** (e40c13: 4 of 52); with 303 Echo's in the Nether, 10. Three were short drops at 6 health or less while looking for
  food, three were knocked off by a mob, and three went over an edge in or out of a fight. **None had an edge line of E-07e's in its last
  15 seconds,** so #854 is not shown to have made any.
- **40 of the 53 had no armour.** Zombies 16, skeletons 14, spiders 7, creepers 4.
