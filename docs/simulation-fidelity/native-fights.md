# What a native fight looks like, in numbers

2027-01-02 · Simulation · from the join shield's twelve runs (53273411294): 80 kept death scenes, main `a7ef2cc3d`. Old scenes, not held out. Measured before any rule of the simulated fight is changed; none has been.

A throwaway log line told every hurt a player gave or took. The blow that kills isn't in it, so blows given are a little short. "Critical" is the game's own conditions read as the blow lands.

## As the replays are kept (the shield up at the start), six runs

| | |
| --- | --- |
| Blows given | 1,226, **53% critical** |
| Blows taken from mobs | 575 |

| Foe, weapon | Blows | Critical | Damage a blow |
| --- | --- | --- | --- |
| Zombie, stone sword | 469 | 42% | 5.4 |
| Zombie, iron sword | 91 | 2% | 4.7 |
| Zombie, empty hand | 107 | 87% | 1.4 |
| Zombie, a block or item in hand | 183 (dirt, bone) | 74 to 97% | 1.4 |
| Skeleton, stone sword | 84 | 54% | 6.3 |
| Spider, stone sword | 48 | 17% | 4.5 |

| Foe | Blows taken | Damage a blow | Blocked |
| --- | --- | --- | --- |
| Zombie | 340 | 2.4 | 20 |
| Skeleton | 123 | 2.3 | 25 |
| Spider | 56 | 1.7 | 8 |
| Creeper | 17 | 1.5 | 10 |

Between its own blows at one kind of foe: 13 ticks at the median with a sword, 12 with an empty hand.

## With the shield waited out

922 blows given, 49% critical, and 698 taken. The player gives fewer and takes more: it dies sooner.

## Against the simulator

- **It never strikes a critical.** Natively about half are, and a critical is half as much damage again.
- **It swings every 12 ticks with any weapon.** Close to the native 12 to 13: no gap there.
- How the native player's critical share depends on the weapon (42% with a stone sword, 2% with an iron one) isn't explained here.

Blows taken a fight aren't compared yet: the simulator keeps no such count. Script: `docs/evidence/join-shield-scripts/fights.py`.
