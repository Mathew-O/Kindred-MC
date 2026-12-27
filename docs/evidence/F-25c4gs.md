# F-25c4gs: level with a tree it knows, it climbs on past it

Claude (LOOPS), 2026-12-27, at the lead's word. Filed and counted; no code for F-25c4gs yet. F-25c4gs1, its log line, is at the end.

## What happens

An AI player under the ground that is after logs climbs to the open sky first. When the ground over it is high, it goes past trees it has already seen from the hillside, and on up. In e40c15's seed 20261030, Echo was level with trees it knew from Y 62 to 74 and climbed on to Y 104, by hand.

## The count: main-t76 and e40c15, twenty whole games

Counted from the first moment a player climbing for logs under cover was within 32 blocks of a log it knew and at most 6 above or below it, until it had a log, died or the game ended. "Known" is a log the player's own goal lines had named by then, not one read from the world.

| | Players | Minutes of game time |
| --- | --- | --- |
| All of that time | 26 | 429 |
| Of it, with a goal about logs | 10 with 3 or more | 168 |
| Of it, in the climb itself | 7 with 3 or more | 63 |

- **429 overstates it:** it runs on through the Nether and hunting where no log is got.
- **Much of it is no fault:** most of the 26 had a few blocks left to daylight, and climbing on was right. **Eight went 12 or more up past the tree:** 39, 28, 23, 21, 14, 14, 13 and 12 blocks.

The lead's mark for a row was two players and 30 minutes.

## The outline, accepted by the lead; last in LOOPS' order

- **It digs level toward the tree when that is the cheaper way.** A step across takes two blocks and a step up three. It digs level only if two for each block across comes to at most two thirds of three for each block up. 25 across under 30 of rock is 50 against 90: it digs. 20 across with the sky 12 up is 40 against 36: it climbs.
- **Where it knows of no open sky above,** only within 16 across.
- **Only toward a tree at most 6 above or below it,** and never over water, lava or a drop it has seen on that line.
- **Refused, or 32 blocks dug, it climbs as before.** One tree a climb.
- **A STAGED case:** at the bottom of its shaft in a hill, a tree it has seen some 20 off at its own height beyond the rock, 30 of rock above. Main must fail it 7 of 10. Two guards: the sky 6 up, it climbs; the tree 20 off and the sky 12 up, it climbs.

## F-25c4gs1: up, and asking for none of the trees it knows (log only)

F-25c4cr3 holds a tree whose walk was refused from under the player's own roof, and lets it go once the player is up. In the same twenty games it did so 123 times. Of the 121 that could be followed for some 600 ticks:

| Then | Climbs |
| --- | --- |
| Asked for a log or got one | 92 |
| Had another goal by then | 16 |
| **Still after logs, asked for none of those trees, and climbed on or explored** | **13** |

The hold is gone by then, so another of the gather's rules keeps those trees out, and the logs don't say which.

**The line,** once a climb: up, after logs, with its held trees let go and its gather empty, the rule that keeps out each of the three nearest trees it knows (`keptOut`, by the nearest log it knows of each).

**What it doesn't touch:** `upAndAsked` hands the gather's answer back as it came. `treesLetGoAt` is private, and read only there. It judges "under cover" without `logCovered`, which keeps where the player last stood up and so would move something the hold reads. No decision changes, so no count and no gate, by the lead's word.

**When it speaks:** at the end of the climb, not at the pass that lets the trees go. A stair opens to the sky a step or two before its top, and there the player is still "stranded" and climbing on. The first version spoke at once, and in F-25c4cr3's own case it was wrong: three trees "stranded", and the player asked for one of them 40 ticks later. So it waits while the player is under cover, stranded or its climb is held, and after 600 ticks, the window the 13 were counted in, it says so from where it is ("still climbing").

**What it doesn't say:** a tree asked for once and refused up there, as that climb did ask.

**Cases** (`NativeCoveredWalkGameTests`, STAGED):

| Case | Asks |
| --- | --- |
| Planks set against all three trunks once it climbs, so all three are "built in" at the top | the line once, with that rule three times |
| F-25c4cr3's own case, its trees free to take | no line |

Both, with `NativeKnownLogsKeptOutGameTests` and `NativeLogsKeptOutGameTests`: 4 of 4 tests in each of five plays, on main `2dd9f2885`. The line came 15 to 20 ticks after the trees were let go.

**Read (2026-12-27): twenty whole games of ten seeds, ten of e40c16 and ten of a trial of STRONGHOLD's (runs 52068583141 and 52070287297), all with this line.** Held trees were let go after 139 climbs. The line came four times:

| Player | Where, and when after the trees were let go | The nearest three trees it knew (of 11, 160, 83 and 98) | Rule |
| --- | --- | --- | --- |
| Sol | -42, 102, 82, 98 ticks | 108 to 110 blocks off, at y 4 and 5 | beyond 64 |
| Sol, in the other run | -34, 90, 64, 10 ticks | 90 to 93 off, the same trees | beyond 64 |
| Kindred | 115, 66, -222, 808 ticks, still climbing | 8, 21 and 46 off | stranded after three refused walks, twice; built in |
| Echo | 110, 97, 1, 10 ticks | 54 to 57 off | no landing under it; no trunk foot; no longer a log |

So no one rule keeps them out. Twice the trees were too far away and rightly not asked for. It is also rarer than the count had it: 4 of 139 climbs, not 13 of 121. Why the count, made from outside by the logs, had more was not looked into. **No mend comes of it, and F-25c4gs1 is closed.** F-25c4gs is not to be built on these four.
